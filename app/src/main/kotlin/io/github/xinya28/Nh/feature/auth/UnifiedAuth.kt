package io.github.xinya28.Nh.feature.auth

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.net.DirectHttpClient
import io.github.xinya28.Nh.net.DirectNetwork
import io.github.xinya28.Nh.security.WebSessionCleaner
import io.github.xinya28.Nh.security.getSecretString
import io.github.xinya28.Nh.security.migrateSecrets
import io.github.xinya28.Nh.security.putSecretString
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 统一身份认证（CAS）解析出的用户信息。 */
data class CasIdentity(
    val user: String,
    val attributes: Map<String, String> = emptyMap(),
)

/**
 * 统一身份认证（CAS）通用入口。
 *
 * 认证页地址与 service 全部从「设置 → 接口设置」读取（[AuthConfig]），
 * 未配置时由界面提示「请先在设置→接口设置中配置统一认证地址」。
 * 本应用不保存统一认证密码，仅保存登录会话（ticket / 账号 / 域 Cookie）。
 */
object UnifiedAuth {
    val MSG_NOT_CONFIGURED: String get() = AppStrings.get(R.string.auth_msg_not_configured)

    fun endpoints(context: Context): AuthEndpoints = AuthConfig.resolve(context)

    fun isConfigured(context: Context): Boolean =
        AuthConfig.isConfigured(endpoints(context))

    fun loginUrl(context: Context, service: String): String {
        val ep = endpoints(context)
        return AuthConfig.buildLoginUrl(ep.authLoginUrl, service)
    }

    fun cardLoginUrl(context: Context): String =
        loginUrl(context, endpoints(context).cardServiceUrl)

    fun scheduleLoginUrl(context: Context): String =
        loginUrl(context, endpoints(context).scheduleServiceUrl)

    /**
     * 校验 CAS 票据（p3/serviceValidate，JSON），返回用户账号与属性。
     * 校验请求优先走非 VPN 直连，失败时退回系统默认连接。
     */
    suspend fun validateTicket(
        context: Context,
        loginUrl: String,
        service: String,
        ticket: String,
        timeoutMs: Int = 10000,
    ): Result<CasIdentity> = withContext(Dispatchers.IO) {
        runCatching {
            val url = AuthConfig.serviceValidateUrl(loginUrl, service, ticket)
            val headers = mapOf("Accept" to "application/json, text/plain, */*")
            val body = try {
                val network = DirectNetwork(context.applicationContext).awaitDirectNetwork(4000)
                DirectHttpClient(network, timeoutMs, timeoutMs).get(url, headers).body
            } catch (e: Exception) {
                DirectHttpClient(null, timeoutMs, timeoutMs).get(url, headers).body
            }
            parseServiceValidate(body)
        }
    }

    internal fun parseServiceValidate(body: String): CasIdentity {
        runCatching {
            val json = JSONObject(body)
            val resp = json.optJSONObject("serviceResponse")
            val ok = resp?.optJSONObject("authenticationSuccess")
            if (ok != null) {
                val user = ok.optString("user").trim()
                val attrs = mutableMapOf<String, String>()
                ok.optJSONObject("attributes")?.let { a ->
                    for (key in a.keys()) {
                        when (val v = a.opt(key)) {
                            is JSONArray -> attrs[key] = v.optString(0)
                            is JSONObject -> attrs[key] = v.optString(v.keys().asSequence().firstOrNull().orEmpty())
                            null -> Unit
                            else -> attrs[key] = v.toString()
                        }
                    }
                }
                if (user.isNotBlank()) return CasIdentity(user, attrs)
            }
            val failure = resp?.optJSONObject("authenticationFailure")
            val desc = failure?.optString("description").orEmpty()
            if (desc.isNotBlank()) error(desc)
        }
        // 兼容 XML 文本响应
        val userXml = Regex("<cas:user>([^<]+)</cas:user>").find(body)?.groupValues?.getOrNull(1)
            ?: Regex("<user>([^<]+)</user>").find(body)?.groupValues?.getOrNull(1)
        if (!userXml.isNullOrBlank()) return CasIdentity(userXml.trim())
        val failXml = Regex("authenticationFailure[^>]*>([^<]+)<").find(body)?.groupValues?.getOrNull(1)
        error(failXml?.takeIf { it.isNotBlank() } ?: AppStrings.get(R.string.auth_error_ticket_invalid))
    }
}

/**
 * 统一认证会话存储（仅保存登录会话：CAS 账号 / ticket / 校园服务域 Cookie，不含统一认证密码）。
 */
class AuthSessionStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("unified_auth_prefs", Context.MODE_PRIVATE)

    init {
        prefs.migrateSecrets(KEY_SCHEDULE_COOKIES, KEY_CAS_USER, KEY_CAS_TICKET, KEY_CAS_ATTRS)
    }

    fun scheduleCookies(): String = prefs.getSecretString(KEY_SCHEDULE_COOKIES, "").orEmpty()
    fun casUser(): String = prefs.getSecretString(KEY_CAS_USER, "").orEmpty()
    fun casTicket(): String = prefs.getSecretString(KEY_CAS_TICKET, "").orEmpty()
    fun casAttributes(): Map<String, String> = runCatching {
        val json = JSONObject(prefs.getSecretString(KEY_CAS_ATTRS, "{}").orEmpty())
        json.keys().asSequence().associateWith { json.optString(it) }
    }.getOrDefault(emptyMap())

    fun scheduleLoggedIn(): Boolean =
        scheduleCookies().isNotBlank() || casTicket().isNotBlank()

    fun saveScheduleSession(cookies: String) {
        synchronized(COOKIE_LOCK) {
            prefs.edit()
                .putSecretString(KEY_SCHEDULE_COOKIES, cookies)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply()
        }
    }

    /**
     * 合并响应头 Set-Cookie（每项是一行 "name=value; Path=/; Max-Age=..."）。
     * - Max-Age <= 0 或 Expires 已过期：删除同名；
     * - 同名替换、新名追加；忽略格式非法行；
     * - 保留原有 cookie 顺序与整体字符串格式（name=value; name2=value2）。
     * 不输出任何 cookie 值。
     */
    fun mergeSetCookies(setCookies: List<String>): Int {
        if (setCookies.isEmpty()) return 0
        synchronized(COOKIE_LOCK) {
            val current = prefs.getSecretString(KEY_SCHEDULE_COOKIES, "").orEmpty()
            val map = parseCookieHeader(current)
            val before = map.size
            var changed = false
            for (line in setCookies) {
                val parts = line.split(';')
                val first = parts.firstOrNull()?.trim().orEmpty()
                val idx = first.indexOf('=')
                if (idx <= 0) continue
                val name = first.substring(0, idx).trim()
                val value = first.substring(idx + 1).trim()
                if (name.isEmpty()) continue
                var deleted = false
                var expired = false
                for (attr in parts.drop(1)) {
                    val a = attr.trim()
                    if (a.startsWith("Max-Age=", ignoreCase = true)) {
                        val secs = a.substringAfter('=').trim().toLongOrNull()
                        if (secs != null && secs <= 0) deleted = true
                    } else if (a.startsWith("Expires=", ignoreCase = true)) {
                        val exp = parseExpiry(a.substringAfter('=').trim())
                        if (exp != null && exp < System.currentTimeMillis()) expired = true
                    }
                }
                if (deleted || expired) {
                    if (map.remove(name) != null) changed = true
                } else if (value.isNotEmpty()) {
                    val old = map[name]
                    if (old == null) {
                        map[name] = value
                        changed = true
                    } else if (old != value) {
                        map[name] = value
                        changed = true
                    }
                } else {
                    // 空值无法直接使用，移除同名旧值
                    if (map.remove(name) != null) changed = true
                }
            }
            if (!changed && map.size == before) return 0
            val merged = map.entries.joinToString("; ") { "${it.key}=${it.value}" }
            prefs.edit()
                .putSecretString(KEY_SCHEDULE_COOKIES, merged)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply()
            return map.size
        }
    }

    /**
     * 合并 Cookie 头字符串（WebView CookieManager 读回）。
     * 同名替换、新名追加；不删除 header 中不存在的旧 cookie（可能只是某 path 子集）；
     * 忽略空值与非法片段，不覆盖已有同名非空值。
     */
    fun mergeCookieHeader(header: String): Int {
        if (header.isBlank()) return 0
        synchronized(COOKIE_LOCK) {
            val current = prefs.getSecretString(KEY_SCHEDULE_COOKIES, "").orEmpty()
            val map = parseCookieHeader(current)
            var changed = false
            header.split(';').forEach { part ->
                val kv = part.trim()
                val idx = kv.indexOf('=')
                if (idx <= 0) return@forEach
                val name = kv.substring(0, idx).trim()
                val value = kv.substring(idx + 1).trim()
                if (name.isEmpty() || value.isEmpty()) return@forEach
                val old = map[name]
                if (old != value) {
                    map[name] = value
                    changed = true
                }
            }
            if (!changed) return 0
            val merged = map.entries.joinToString("; ") { "${it.key}=${it.value}" }
            prefs.edit()
                .putSecretString(KEY_SCHEDULE_COOKIES, merged)
                .putLong(KEY_SAVED_AT, System.currentTimeMillis())
                .apply()
            return map.size
        }
    }

    private fun parseCookieHeader(raw: String): LinkedHashMap<String, String> {
        val map = LinkedHashMap<String, String>()
        if (raw.isBlank()) return map
        raw.split(';').forEach { part ->
            val kv = part.trim()
            val idx = kv.indexOf('=')
            if (idx <= 0) return@forEach
            val name = kv.substring(0, idx).trim()
            val value = kv.substring(idx + 1).trim()
            if (name.isNotEmpty() && value.isNotEmpty()) map[name] = value
        }
        return map
    }

    private fun parseExpiry(raw: String): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val formatters = listOf(
            java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME,
            java.time.format.DateTimeFormatter.ofPattern("EEE, dd-MMM-yyyy HH:mm:ss zzz", java.util.Locale.ENGLISH),
            java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss zzz", java.util.Locale.ENGLISH),
            java.time.format.DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", java.util.Locale.ENGLISH),
            java.time.format.DateTimeFormatter.ofPattern("EEE, dd-MMM-yy HH:mm:ss zzz", java.util.Locale.ENGLISH),
        )
        for (f in formatters) {
            val t = runCatching { java.time.ZonedDateTime.parse(text, f).toInstant().toEpochMilli() }.getOrNull()
            if (t != null) return t
        }
        return null
    }

    /** 保存 CAS 登录得到的账号信息（ticket 可用于后续票据校验 / 会话标识）。 */
    fun saveCasSession(identity: CasIdentity, ticket: String) {
        val attrs = JSONObject()
        identity.attributes.forEach { (k, v) -> attrs.put(k, v) }
        prefs.edit()
            .putSecretString(KEY_CAS_USER, identity.user)
            .putSecretString(KEY_CAS_TICKET, ticket)
            .putSecretString(KEY_CAS_ATTRS, attrs.toString())
            .putLong(KEY_SAVED_AT, System.currentTimeMillis())
            .apply()
    }

    fun clearScheduleSession() {
        synchronized(COOKIE_LOCK) {
            prefs.edit()
                .remove(KEY_SCHEDULE_COOKIES)
                .remove(KEY_CAS_USER)
                .remove(KEY_CAS_TICKET)
                .remove(KEY_CAS_ATTRS)
                .remove(KEY_SAVED_AT)
                .apply()
        }
        // 同时清掉 WebView 里残留的 CAS Cookie / localStorage，避免退出后仍可用旧会话。
        WebSessionCleaner.clearAll()
    }

    companion object {
        /** 同一进程内多个 AuthSessionStore 实例共享的合并锁，避免并发读改写覆盖。 */
        private val COOKIE_LOCK = Any()
        private const val KEY_SCHEDULE_COOKIES = "campusphere_cookies"
        private const val KEY_CAS_USER = "cas_user"
        private const val KEY_CAS_TICKET = "cas_ticket"
        private const val KEY_CAS_ATTRS = "cas_attrs"
        private const val KEY_SAVED_AT = "saved_at"
    }
}
