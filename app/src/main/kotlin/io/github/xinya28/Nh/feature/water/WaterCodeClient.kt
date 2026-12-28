package io.github.xinya28.Nh.feature.water

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.feature.card.EasytongClient
import io.github.xinya28.Nh.feature.card.ci
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.feature.config.WaterEndpoint
import io.github.xinya28.Nh.net.DirectHttpClient
import io.github.xinya28.Nh.net.DirectNetwork
import io.github.xinya28.Nh.net.DirectNetworkError
import io.github.xinya28.Nh.net.DirectNetworkException
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 用水码可区分错误。 */
sealed class WaterCodeException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NotConfigured(message: String) : WaterCodeException(message)
    class NotLoggedIn(message: String) : WaterCodeException(message)
    class SessionExpired(message: String) : WaterCodeException(message)
    class Network(message: String, cause: Throwable? = null) : WaterCodeException(message, cause)
    class Api(val code: Int, message: String) : WaterCodeException(message)
}

/**
 * 用水码查询结果。
 * - [code] 为空表示当前没有有效用水码（需用户到官方「生活用水」页面点击获取），不是错误。
 * - [expireAtMillis] 仅在 [code] 非空时有意义。
 */
data class WaterCodeResult(
    val code: String?,
    val expireAtMillis: Long?,
    /** ranValidTime（分钟）：每个用水码的有效时间。 */
    val validMinutes: Int? = null,
    /** ranIntervalTime（秒）：两次获取的最小间隔。 */
    val intervalSeconds: Int? = null,
    /** ranGetTimes：今日剩余获取次数（还能获取/重新获取新码几次）。 */
    val remainTimes: Int? = null,
    /** ranValidTimes：当前用水码的可用次数。 */
    val usableTimes: Int? = null,
)

/**
 * 用水码客户端：
 * - 默认走生活用水 UWC WebApp 协议（`/uwc_web_app/randomWaterCodeApp/queryRanCode`，见 [UwcClient]），**只查不取**；
 * - 若配置的 path 仍指向旧 easytong 接口（如 `/getH5QRCode`），保留旧的 easytong 签名实现作为兼容回退。
 * [createRanCode] 会扣减当日获取次数，任何情况下都不自动调用。
 */
class WaterCodeClient(context: Context, private val timeoutMs: Int = 10000) {
    private val appContext = context.applicationContext
    private val direct = DirectNetwork(appContext)
    private val cardStore = CardStore(appContext)

    private fun cfg(): WaterEndpoint = ApiConfigStore.resolve(appContext, ApiFeature.WATER).water

    suspend fun fetch(): WaterCodeResult = withContext(Dispatchers.IO) {
        val cfg = cfg()
        if (!cfg.isConfigured()) {
            throw WaterCodeException.NotConfigured(AppStrings.get(R.string.water_api_not_configured))
        }
        val accNum = cardStore.accNum()
        val epid = cardStore.epid().orEmpty()
        val token = if (cfg.useCardSession) cardStore.token() else ""
        if (cfg.useCardSession && token.isBlank()) {
            throw WaterCodeException.NotLoggedIn(AppStrings.get(R.string.water_not_logged_in_card))
        }
        if (cfg.path.contains("randomWaterCodeApp")) {
            fetchUwc(cfg, accNum, epid, token)
        } else {
            fetchLegacy(cfg, accNum, epid, token)
        }
    }

    // ---------------- UWC WebApp（生活用水）----------------

    private suspend fun fetchUwc(cfg: WaterEndpoint, accNum: String, epid: String, token: String): WaterCodeResult {
        if (accNum.isBlank()) {
            throw WaterCodeException.NotLoggedIn(AppStrings.get(R.string.water_missing_accnum))
        }
        val params = parseJsonObject(cfg.paramsJson, AppStrings.get(R.string.water_label_request_params))
            .let { resolvePlaceholders(it, accNum, epid, token) }
        if (!params.has("accNum") || params.optString("accNum").isBlank()) {
            params.put("accNum", accNum)
        }
        val body = UwcClient.buildRequestBody(params)
        val headers = LinkedHashMap<String, String>()
        headers["Content-Type"] = "application/x-www-form-urlencoded; charset=UTF-8"
        headers["Accept"] = "application/json"
        headers["User-Agent"] = "Mozilla/5.0 (Linux; Android) NJNU-Helper-UWC/1.0"
        parseJsonObject(cfg.headersJson, AppStrings.get(R.string.water_label_request_headers)).let { h ->
            val keys = h.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!h.isNull(k)) headers[k] = resolveString(h.opt(k).toString(), accNum, epid, token)
            }
        }
        val client = awaitClient()
        val method = cfg.method.trim().uppercase().ifBlank { "POST" }
        val url = joinUrl(cfg.baseUrl.ifBlank { UwcClient.BASE_URL }, resolveString(cfg.path, accNum, epid, token))
        val resp = try {
            if (method == "GET") {
                val sep = if (url.contains('?')) "&" else "?"
                client.request(url + sep + body, "GET", headers, null)
            } else {
                client.request(url, method, headers, body.toByteArray(Charsets.UTF_8))
            }
        } catch (e: DirectNetworkException) {
            throw mapDirectError(e)
        }
        if (resp.code == 401) throw WaterCodeException.SessionExpired(AppStrings.get(R.string.water_session_expired_http))
        if (resp.code !in 200..299) {
            if (resp.body.contains("login", ignoreCase = true)) {
                throw WaterCodeException.SessionExpired(AppStrings.get(R.string.water_session_expired))
            }
            throw WaterCodeException.Network("HTTP ${resp.code}")
        }
        val envelope = UwcClient.parseEnvelope(resp.body)
        return parseUwcResult(envelope, cfg)
    }

    /**
     * 取新用水码（`createRanCode`）：会扣减当日获取次数，**不要自动调用**，仅保留能力供用户明确操作时使用。
     */
    suspend fun createRanCode(): WaterCodeResult = withContext(Dispatchers.IO) {
        val cfg = cfg()
        if (!cfg.isConfigured()) throw WaterCodeException.NotConfigured(AppStrings.get(R.string.water_api_not_configured))
        val accNum = cardStore.accNum()
        if (accNum.isBlank()) throw WaterCodeException.NotLoggedIn(AppStrings.get(R.string.water_missing_accnum))
        val body = UwcClient.buildRequestBody(JSONObject().put("accNum", accNum))
        val headers = linkedMapOf(
            "Content-Type" to "application/x-www-form-urlencoded; charset=UTF-8",
            "Accept" to "application/json",
            "User-Agent" to "Mozilla/5.0 (Linux; Android) NJNU-Helper-UWC/1.0",
        )
        val client = awaitClient()
        val url = joinUrl(cfg.baseUrl.ifBlank { UwcClient.BASE_URL }, UwcClient.CREATE_PATH)
        val resp = try {
            client.request(url, "POST", headers, body.toByteArray(Charsets.UTF_8))
        } catch (e: DirectNetworkException) {
            throw mapDirectError(e)
        }
        if (resp.code == 401) throw WaterCodeException.SessionExpired(AppStrings.get(R.string.water_session_expired_http))
        if (resp.code !in 200..299) throw WaterCodeException.Network("HTTP ${resp.code}")
        val envelope = UwcClient.parseEnvelope(resp.body)
        parseUwcResult(envelope, cfg)
    }

    /** UWC 信封 `{code,sign,data}` → 结构化结果（code=="1" 成功；data 无 ranCode 表示当前没有有效码）。 */
    private fun parseUwcResult(envelope: JSONObject, cfg: WaterEndpoint): WaterCodeResult {
        val codeStr = envelope.optString("code", "").trim()
        if (codeStr != "1") {
            val msg = envelope.optString("msg", "").trim()
                .ifBlank { AppStrings.get(R.string.water_request_failed_code, codeStr) }
            val expired = codeStr == "-2" || codeStr == "401" || codeStr == "40004" ||
                msg.contains("登录", true) || msg.contains("token", true) ||
                msg.contains("过期", true) || msg.contains("会话", true)
            if (expired) throw WaterCodeException.SessionExpired(msg)
            throw WaterCodeException.Api(codeStr.toIntOrNull() ?: -1, msg)
        }
        val d = UwcClient.parseRanCodeData(UwcClient.parseData(envelope))
        val now = System.currentTimeMillis()
        val expireAt: Long? = if (d.ranCode == null) {
            null
        } else {
            val applyMs = parseDateMillis(d.ranApplyTime)
            val serverMs = parseDateMillis(d.serverTime)
            val validMs = (d.ranValidTime ?: 0) * 60_000L
            when {
                // 与前端一致：剩余有效 = ranValidTime 分钟 - (serverTime - ranApplyTime)
                applyMs != null && serverMs != null && validMs > 0L -> {
                    val remain = validMs - (serverMs - applyMs)
                    if (remain > 0L) now + remain else now
                }
                validMs > 0L -> now + validMs
                else -> now + cfg.ttlSecondsSafe() * 1000L
            }
        }
        return WaterCodeResult(
            code = d.ranCode,
            expireAtMillis = expireAt,
            validMinutes = d.ranValidTime,
            intervalSeconds = d.ranIntervalTime,
            remainTimes = d.ranGetTimes,
            usableTimes = d.ranValidTimes,
        )
    }

    /** 优先非 VPN 直连，VPN 处于活动状态且无直连时回退默认网络。 */
    private suspend fun awaitClient(): DirectHttpClient = try {
        direct.awaitHttpClient(4000).let {
            DirectHttpClient(it.network, timeoutMs, timeoutMs)
        }
    } catch (e: DirectNetworkException) {
        throw mapDirectError(e)
    }

    // ---------------- 旧 easytong 兼容实现 ----------------

    private suspend fun fetchLegacy(cfg: WaterEndpoint, accNum: String, epid: String, token: String): WaterCodeResult {
        val params = parseJsonObject(cfg.paramsJson, AppStrings.get(R.string.water_label_request_params))
            .let { resolvePlaceholders(it, accNum, epid, token) }
        val fields = LinkedHashMap<String, String?>()
        val it = params.keys()
        while (it.hasNext()) {
            val k = it.next()
            if (params.isNull(k)) continue
            fields[k] = params.opt(k)?.toString()
        }
        val path = resolveString(cfg.path, accNum, epid, token)
        val cardCfg = ApiConfigStore.resolve(appContext, ApiFeature.CARD).card
        // 复用 easytong 表单签名：非匿名接口拼 etToken 后 MD5。
        val form = EasytongClient.buildForm(path, fields, token.takeIf { it.isNotBlank() }, cardCfg)
        val body = EasytongClient.encodeForm(form)
        val headers = LinkedHashMap<String, String>()
        headers["h5Req"] = "Y"
        headers["Content-Type"] = "application/x-www-form-urlencoded; charset=UTF-8"
        headers["Accept"] = "application/json"
        if (cfg.useCardSession && token.isNotBlank()) headers["Authorization"] = token
        parseJsonObject(cfg.headersJson, AppStrings.get(R.string.water_label_request_headers)).let { h ->
            val keys = h.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!h.isNull(k)) headers[k] = resolveString(h.opt(k).toString(), accNum, epid, token)
            }
        }
        val client = awaitClient()
        val method = cfg.method.trim().uppercase().ifBlank { "POST" }
        val url = joinUrl(cfg.baseUrl, path)
        val resp = try {
            when (method) {
                "GET" -> {
                    val sep = if (url.contains('?')) "&" else "?"
                    client.request(url + sep + body, "GET", headers, null)
                }
                else -> client.request(url, method, headers, body.toByteArray(Charsets.UTF_8))
            }
        } catch (e: DirectNetworkException) {
            throw mapDirectError(e)
        }
        if (resp.code == 401) throw WaterCodeException.SessionExpired(AppStrings.get(R.string.water_session_expired_http))
        if (resp.code !in 200..299) throw WaterCodeException.Network("HTTP ${resp.code}")
        val json = try {
            JSONObject(resp.body)
        } catch (e: Exception) {
            if (resp.body.contains("login", ignoreCase = true)) {
                throw WaterCodeException.SessionExpired(AppStrings.get(R.string.water_session_expired))
            }
            throw WaterCodeException.Network(AppStrings.get(R.string.water_response_parse_failed), e)
        }
        val codeNum = json.ci("code")?.toIntOrNull()
        if (codeNum != null && codeNum != 1) {
            val msg = json.ci("msg") ?: AppStrings.get(R.string.water_request_failed_code, codeNum)
            val expired = codeNum == 401 || codeNum == 40004 || msg.contains("token", true) ||
                msg.contains("登录") || msg.contains("过期") || msg.contains("会话")
            if (expired) throw WaterCodeException.SessionExpired(msg)
            throw WaterCodeException.Api(codeNum, msg)
        }
        val code = extractCode(json, cfg.codeField)
            ?: throw WaterCodeException.Api(codeNum ?: -1, AppStrings.get(R.string.water_code_field_missing))
        val now = System.currentTimeMillis()
        val expireAt = extractExpireAt(json, cfg, now)
        return WaterCodeResult(code = code, expireAtMillis = expireAt)
    }

    private fun mapDirectError(e: DirectNetworkException): WaterCodeException =
        when (e.error) {
            DirectNetworkError.NO_DIRECT_NETWORK, DirectNetworkError.TIMEOUT ->
                WaterCodeException.Network(AppStrings.get(R.string.water_cannot_connect_campus, e.message.orEmpty()))
            DirectNetworkError.IO ->
                WaterCodeException.Network(AppStrings.get(R.string.water_network_request_failed, e.message.orEmpty()), e)
        }

    private fun joinUrl(baseUrl: String, path: String): String {
        val base = baseUrl.trim().trimEnd('/')
        val p = path.trim()
        if (p.startsWith("http://") || p.startsWith("https://")) return p
        return base + (if (p.startsWith("/")) p else "/$p")
    }

    private fun resolveString(tpl: String, accNum: String, epid: String, token: String): String =
        tpl.replace("{AccNum}", accNum).replace("{EPID}", epid).replace("{Token}", token)

    private fun resolvePlaceholders(obj: JSONObject, accNum: String, epid: String, token: String): JSONObject {
        val out = JSONObject()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            out.put(
                k,
                when (v) {
                    is String -> resolveString(v, accNum, epid, token)
                    is JSONObject -> resolvePlaceholders(v, accNum, epid, token)
                    else -> v
                },
            )
        }
        return out
    }

    private fun parseJsonObject(raw: String, label: String): JSONObject {
        val t = raw.trim()
        if (t.isEmpty()) return JSONObject()
        return runCatching { JSONObject(t) }.getOrElse {
            throw WaterCodeException.Network(AppStrings.get(R.string.water_invalid_json_object, label))
        }
    }

    /** 按配置的字段路径（a.b.c）取码；为空时自动探测常见字段（旧接口兼容）。 */
    private fun extractCode(json: JSONObject, field: String): String? {
        val f = field.trim()
        if (f.isNotEmpty()) {
            val v = pathValue(json, f)
            if (v != null && v.toString().isNotBlank()) return v.toString()
        }
        val preferred = listOf(
            "qrcode", "qrCode", "QRCode", "qr_code", "qrcodeUrl", "qrCodeUrl",
            "waterCode", "waterCodeUrl", "h5QRCode", "qrContent", "qrText",
            "dynamicCode", "twoCode", "barCode", "barcode", "strCode", "codeValue", "qrStr",
        )
        findFirstDeep(json, preferred)?.let { return it }
        return findFuzzyDeep(json, depth = 0)
    }

    private fun findFirstDeep(obj: Any?, names: List<String>, depth: Int = 0): String? {
        if (obj == null || depth > 6) return null
        when (obj) {
            is JSONObject -> {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (names.any { it.equals(k, ignoreCase = true) }) {
                        val v = obj.opt(k)
                        val s = valueText(v)
                        if (!s.isNullOrBlank()) return s
                    }
                }
                val keys2 = obj.keys()
                while (keys2.hasNext()) {
                    val k = keys2.next()
                    findFirstDeep(obj.opt(k), names, depth + 1)?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until obj.length()) {
                    findFirstDeep(obj.opt(i), names, depth + 1)?.let { return it }
                }
            }
        }
        return null
    }

    private fun findFuzzyDeep(obj: Any?, depth: Int): String? {
        if (obj == null || depth > 4) return null
        when (obj) {
            is JSONObject -> {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (depth == 0 && k.equals("code", true)) continue
                    val lower = k.lowercase()
                    if (lower.contains("qr") || lower.contains("water") || lower.contains("code")) {
                        val s = valueText(obj.opt(k))
                        if (!s.isNullOrBlank() && s.length >= 4) return s
                    }
                }
                val keys2 = obj.keys()
                while (keys2.hasNext()) {
                    val k = keys2.next()
                    findFuzzyDeep(obj.opt(k), depth + 1)?.let { return it }
                }
            }
            is JSONArray -> {
                for (i in 0 until obj.length()) {
                    findFuzzyDeep(obj.opt(i), depth + 1)?.let { return it }
                }
            }
        }
        return null
    }

    private fun valueText(v: Any?): String? = when (v) {
        null, JSONObject.NULL -> null
        is String -> v.takeIf { it.isNotBlank() }
        is Number -> v.toString()
        is JSONObject, is JSONArray -> null
        else -> v.toString().takeIf { it.isNotBlank() }
    }

    private fun extractExpireAt(json: JSONObject, cfg: WaterEndpoint, now: Long): Long {
        val f = cfg.expireField.trim()
        if (f.isNotEmpty()) {
            val raw = pathValue(json, f)?.toString()?.trim()
            val num = raw?.toDoubleOrNull()
            if (num != null && num > 0) return normalizeExpire(num, now)
            if (!raw.isNullOrBlank()) parseDateMillis(raw)?.let { return it }
        }
        return now + cfg.ttlSecondsSafe() * 1000L
    }

    private fun normalizeExpire(value: Double, now: Long): Long {
        val v = value.toLong()
        return when {
            v > 1_000_000_000_000L -> v          // 毫秒时间戳
            v > 1_000_000_000L -> v * 1000L      // 秒时间戳
            else -> now + v * 1000L              // 相对秒数
        }
    }

    private fun parseDateMillis(text: String?): Long? {
        val t = text?.trim().orEmpty()
        if (t.isEmpty()) return null
        val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy/MM/dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyyMMddHHmmss")
        for (p in patterns) {
            val r = runCatching {
                java.text.SimpleDateFormat(p, java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
                }.parse(t)?.time
            }.getOrNull()
            if (r != null) return r
        }
        return null
    }

    private fun pathValue(root: JSONObject, path: String): Any? {
        var cur: Any? = root
        for (seg in path.split('.')) {
            when (cur) {
                is JSONObject -> {
                    var found: Any? = null
                    if (cur.has(seg)) found = cur.opt(seg) else {
                        val keys = cur.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            if (k.equals(seg, ignoreCase = true)) { found = cur.opt(k); break }
                        }
                    }
                    cur = found
                }
                is JSONArray -> cur = seg.toIntOrNull()?.let { cur.opt(it) }
                else -> return null
            }
            if (cur == null || cur == JSONObject.NULL) return null
        }
        return cur
    }
}
