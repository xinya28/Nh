package io.github.xinya28.Nh.feature.auth

import android.content.Context
import android.webkit.CookieManager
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
        prefs.migrateSecrets(
            KEY_SCHEDULE_COOKIES,
            KEY_CAS_USER,
            KEY_CAS_TICKET,
            KEY_CAS_ATTRS,
            KEY_CAS_SSO_COOKIES,
            KEY_CAS_SSO_AUTH_COOKIES,
        )
    }

    fun scheduleCookies(): String = prefs.getSecretString(KEY_SCHEDULE_COOKIES, "").orEmpty()
    fun casUser(): String = prefs.getSecretString(KEY_CAS_USER, "").orEmpty()
    fun casTicket(): String = prefs.getSecretString(KEY_CAS_TICKET, "").orEmpty()

    /** 统一认证 CAS 域（authserver）根路径（path=/）SSO Cookie，如 CASTGC，用于会话过期时静默换票续期。 */
    fun casSsoCookies(): String = prefs.getSecretString(KEY_CAS_SSO_COOKIES, "").orEmpty()

    /** 统一认证 authserver 子路径（path=/authserver）Cookie，如 JSESSIONID/route（与根路径 Cookie 分开保存与回灌）。 */
    fun casSsoAuthCookies(): String = prefs.getSecretString(KEY_CAS_SSO_AUTH_COOKIES, "").orEmpty()
    fun casAttributes(): Map<String, String> = runCatching {
        val json = JSONObject(prefs.getSecretString(KEY_CAS_ATTRS, "{}").orEmpty())
        json.keys().asSequence().associateWith { json.optString(it) }
    }.getOrDefault(emptyMap())

    fun scheduleLoggedIn(): Boolean =
        scheduleCookies().isNotBlank() || casTicket().isNotBlank() ||
            casSsoCookies().isNotBlank() || casSsoAuthCookies().isNotBlank()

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

    /**
     * 合并 CAS SSO 域 Cookie 头（WebView CookieManager 读回）。同名替换、新名追加；
     * 不删除 header 中不存在的旧 cookie（可能只是某 path 子集）。不输出任何 cookie 值。
     */
    fun mergeCasSsoCookieHeader(header: String): Int {
        if (header.isBlank()) return 0
        synchronized(COOKIE_LOCK) {
            val current = prefs.getSecretString(KEY_CAS_SSO_COOKIES, "").orEmpty()
            val map = parseCookieHeader(current)
            var changed = false
            header.split(';').forEach { part ->
                val kv = part.trim()
                val idx = kv.indexOf('=')
                if (idx <= 0) return@forEach
                val name = kv.substring(0, idx).trim()
                val value = kv.substring(idx + 1).trim()
                if (name.isEmpty() || value.isEmpty()) return@forEach
                if (map[name] != value) {
                    map[name] = value
                    changed = true
                }
            }
            if (!changed) return 0
            val merged = map.entries.joinToString("; ") { "${it.key}=${it.value}" }
            prefs.edit()
                .putSecretString(KEY_CAS_SSO_COOKIES, merged)
                .putLong(KEY_CAS_SSO_SAVED_AT, System.currentTimeMillis())
                .apply()
            return map.size
        }
    }

    /**
     * 合并 authserver 子路径（path=/authserver）CAS Cookie 头（WebView CookieManager 读回）。
     * 结构与 [mergeCasSsoCookieHeader] 一致：同名替换新名追加、不删除旧名、不改已有同名非空值。
     * 与根路径 Cookie 分开保存，回灌时只写到 /authserver 目标地址。不输出任何 cookie 值。
     */
    fun mergeCasSsoAuthCookieHeader(header: String): Int {
        if (header.isBlank()) return 0
        synchronized(COOKIE_LOCK) {
            val current = prefs.getSecretString(KEY_CAS_SSO_AUTH_COOKIES, "").orEmpty()
            val map = parseCookieHeader(current)
            var changed = false
            header.split(';').forEach { part ->
                val kv = part.trim()
                val idx = kv.indexOf('=')
                if (idx <= 0) return@forEach
                val name = kv.substring(0, idx).trim()
                val value = kv.substring(idx + 1).trim()
                if (name.isEmpty() || value.isEmpty()) return@forEach
                if (map[name] != value) {
                    map[name] = value
                    changed = true
                }
            }
            if (!changed) return 0
            val merged = map.entries.joinToString("; ") { "${it.key}=${it.value}" }
            prefs.edit()
                .putSecretString(KEY_CAS_SSO_AUTH_COOKIES, merged)
                .putLong(KEY_CAS_SSO_SAVED_AT, System.currentTimeMillis())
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
                .remove(KEY_CAS_SSO_COOKIES)
                .remove(KEY_CAS_SSO_AUTH_COOKIES)
                .remove(KEY_CAS_SSO_SAVED_AT)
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
        private const val KEY_CAS_SSO_COOKIES = "cas_sso_cookies"
        private const val KEY_CAS_SSO_AUTH_COOKIES = "cas_sso_auth_cookies"
        private const val KEY_CAS_SSO_SAVED_AT = "cas_sso_saved_at"
        private const val KEY_SAVED_AT = "saved_at"
    }
}

/**
 * CAS SSO Cookie 持久化辅助：把 authserver 域 Cookie（如 CASTGC）加密保存到 [AuthSessionStore]，
 * 后台 WebView 静默换票前回灌到 CookieManager，避免进程重启或 WebView 会话 Cookie 丢失后无法免登。
 * 任何日志或返回值都不包含 cookie 值。
 */
object CasSsoCookies {
    fun authHost(context: Context): String {
        val login = runCatching { AuthConfig.resolve(context).authLoginUrl }.getOrDefault("")
        return AuthConfig.hostOf(login).lowercase().removePrefix("www.")
    }

    fun isAuthUrl(context: Context, url: String): Boolean {
        val host = AuthConfig.hostOf(url).lowercase().removePrefix("www.")
        if (host.isBlank()) return false
        val configured = authHost(context)
        return (configured.isNotBlank() && host == configured) ||
            host.contains("authserver") ||
            url.contains("authserver", ignoreCase = true)
    }

    private fun authHostForCookie(context: Context): String {
        val login = runCatching { AuthConfig.resolve(context).authLoginUrl }.getOrDefault("").trim()
        return AuthConfig.hostOf(login).lowercase().removePrefix("www.")
    }

    /** 根路径（path=/）Cookie 目标地址，如 happyVoyage/CASTGC。 */
    private fun rootCookieUrls(host: String): List<String> =
        if (host.isBlank()) emptyList() else listOf("https://$host/", "http://$host/")

    /** authserver 子路径（path=/authserver）Cookie 目标地址，如 JSESSIONID/route。 */
    private fun authCookieUrls(host: String): List<String> =
        if (host.isBlank()) emptyList() else listOf("https://$host/authserver/login", "http://$host/authserver/login")

    private fun parseCookieHeader(raw: String?): LinkedHashMap<String, String> {
        val map = LinkedHashMap<String, String>()
        raw.orEmpty().split(';').forEach { part ->
            val kv = part.trim()
            val idx = kv.indexOf('=')
            if (idx <= 0) return@forEach
            val name = kv.substring(0, idx).trim()
            val value = kv.substring(idx + 1).trim()
            if (name.isNotEmpty() && value.isNotEmpty()) map[name] = value
        }
        return map
    }

    private fun countCookies(raw: String): Int = parseCookieHeader(raw).size

    private fun headerHasName(raw: String, name: String): Boolean {
        raw.split(';').forEach { part ->
            val kv = part.trim()
            val idx = kv.indexOf('=')
            if (idx > 0 && kv.substring(0, idx).trim() == name) return true
        }
        return false
    }

    /**
     * 从 CookieManager 抓取 CAS 域 Cookie 并加密合并保存。
     * - 根路径 Cookie 存入 [AuthSessionStore.casSsoCookies] 对应存储（cas_sso_cookies）；
     * - 仅 /authserver 路径的 Cookie 存入 cas_sso_auth_cookies；
     * - 返回值：本次合并后已存储的 CAS Cookie 总数量（根路径 + auth 子路径），无任何 Cookie 返回 0。
     * 不输出任何 cookie 名值。
     */
    fun capture(context: Context, store: AuthSessionStore): Int {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return 0
        val host = authHostForCookie(context)
        if (host.isBlank()) return 0
        // (a) 根路径 Cookie：同名先到先得
        val root = LinkedHashMap<String, String>()
        rootCookieUrls(host).forEach { u ->
            parseCookieHeader(runCatching { cm.getCookie(u) }.getOrNull()).forEach { (k, v) ->
                if (!root.containsKey(k)) root[k] = v
            }
        }
        // (b) /authserver/login 会同时返回根路径与 /authserver 子路径 Cookie，减去根路径已有名字后仅剩子路径 Cookie
        val authOnly = LinkedHashMap<String, String>()
        authCookieUrls(host).forEach { u ->
            parseCookieHeader(runCatching { cm.getCookie(u) }.getOrNull()).forEach { (k, v) ->
                if (!root.containsKey(k) && !authOnly.containsKey(k)) authOnly[k] = v
            }
        }
        if (root.isEmpty() && authOnly.isEmpty()) return 0
        if (root.isNotEmpty()) {
            val header = root.entries.joinToString("; ") { "${it.key}=${it.value}" }
            runCatching { store.mergeCasSsoCookieHeader(header) }
        }
        if (authOnly.isNotEmpty()) {
            val header = authOnly.entries.joinToString("; ") { "${it.key}=${it.value}" }
            runCatching { store.mergeCasSsoAuthCookieHeader(header) }
        }
        val rootStored = runCatching { countCookies(store.casSsoCookies()) }.getOrDefault(0)
        val authStored = runCatching { countCookies(store.casSsoAuthCookies()) }.getOrDefault(0)
        return rootStored + authStored
    }

    /**
     * 将加密保存的 CAS 域 Cookie 回灌到 CookieManager（只补缺失名称，不覆盖现有更新值）。
     * 根路径 Cookie 仅写根 URL；/authserver 子路径 Cookie 仅写 authserver 登录 URL，避免路径错位后产生重复 Cookie。
     * 返回注入的 Cookie 条数。
     */
    fun restore(context: Context, store: AuthSessionStore): Int {
        val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return 0
        val host = authHostForCookie(context)
        if (host.isBlank()) return 0
        var injected = 0

        fun inject(savedRaw: String, targets: List<String>) {
            val saved = savedRaw.trim()
            if (saved.isBlank() || targets.isEmpty()) return
            saved.split(';').forEach { part ->
                val kv = part.trim()
                val idx = kv.indexOf('=')
                if (kv.isBlank() || idx <= 0) return@forEach
                val name = kv.substring(0, idx).trim()
                if (name.isEmpty()) return@forEach
                var wrote = false
                targets.forEach { target ->
                    val existing = runCatching { cm.getCookie(target) }.getOrNull().orEmpty()
                    if (!headerHasName(existing, name)) {
                        if (runCatching { cm.setCookie(target, kv) }.isSuccess) wrote = true
                    }
                }
                if (wrote) injected++
            }
        }

        inject(runCatching { store.casSsoCookies() }.getOrDefault(""), rootCookieUrls(host))
        inject(runCatching { store.casSsoAuthCookies() }.getOrDefault(""), authCookieUrls(host))
        runCatching { cm.flush() }
        return injected
    }
}
