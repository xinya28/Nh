package io.github.xinya28.Nh.feature.vpn

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.net.DirectNetwork
import io.github.xinya28.Nh.debug.AppLogger
import java.io.IOException
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.security.spec.RSAPublicKeySpec
import javax.crypto.Cipher
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * 深信服 SSL VPN 门户（EasyConnect 7.6.x）网页登录客户端。
 *
 * 流程（依据 REPORT.md 实测 + auth_psw.js + EasierConnect core/web_login.go）：
 * 1. GET /por/rand_code.csp?rnd=  → 4 位图形验证码 gif + Set-Cookie TWFID
 * 2. GET /public/psw_config       → USE_RAND_CODE / RSA_ENCRYPT_KEY(hex 模) / RSA_ENCRYPT_EXP / CSRF_RAND_CODE
 * 3. POST /por/login_psw.csp?anti_replay=1&encrypt=1
 *      svpn_name, svpn_password = hex(RSA_PKCS1v15(密码 + "_" + CSRF_RAND_CODE)),
 *      svpn_req_randcode = CSRF_RAND_CODE, svpn_rand_code = 原始图形码（非 MITM 路径）,
 *      mitm_result = ""
 *    说明：auth_psw.js 中 md5(图形码) 仅在 Windows + ECAgent + enableMidAtkCheck 的 MITM 分支
 *    使用；非 MITM 分支（Android 走这里）提交原始图形验证码字符串。
 *    响应 XML：<Result> / <NextAuth> / <NextService> / <TwfID> / <ErrorCode> / <Message>
 * 4. 二次认证：POST /por/login_radius.csp  svpn_inputradius=密码
 * 5. ECAgent token：新建普通 TLS 连接（非 L3IP SessionId），发 GET /por/conf.csp + /por/rclist.csp
 *      （带 Cookie TWFID），取该 TLS 连接 ServerHello 的 SessionId：
 *      agentToken = hex(ServerHello.SessionId)[:31] + "\u0000"（32 字节），最终 token = agentToken + TWFID（48 字节）。
 *      实测 vpn.nnu.edu.cn 在普通 ClientHello（随机 32 字节 SessionId）下会回一个非空 32 字节
 *      ServerHello SessionId（见 vpn_recon/REPORT 测试），与 EasierConnect 的假设一致。
 *
 * 注意：门户 https://vpn.nnu.edu.cn 使用深信服自签名证书（CN=sslvpn），无法用系统 CA 校验；
 * 门户 HTTPS 与 [L3ipTlsClient] 共用 [VpnCertPinning] 的 TOFU 指纹固定（首次连接记录叶证书
 * SHA-256 指纹，之后必须一致）。门户在公网，HTTP 请求经 DirectNetwork（非 VPN 直连优先，
 * 无直连且 VPN 接管时退回默认连接）。
 */
class VpnLoginClient(
    private val context: Context,
    val host: String = DEFAULT_HOST,
    val port: Int = 443,
) {
    @Volatile var twfid: String = ""
        private set
    @Volatile var config: PswConfig? = null
        private set

    init {
        // 确保门户登录路径也加载持久化证书指纹（不经 MainActivity 创建时同样生效）。
        VpnCertPinning.bind(context)
    }
    /** 最近一次从 Set-Cookie 解析到的 TWFID 长度（用于诊断 XML TwfID 异常覆盖）。 */
    private var headerTwfidLength: Int = 0

    /** 门户 HTTPS 的 TLS 工厂：自定义信任管理器按 [VpnCertPinning] 做 TOFU 校验，绕过系统 CA 校验。 */
    private val sslSocketFactory: SSLSocketFactory by lazy {
        val trust = object : X509TrustManager {
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                if (chain.isEmpty()) throw CertificateException(context.getString(R.string.vpn_tls_no_server_cert))
                val leaf = chain[0]
                val fp = VpnCertPinning.fingerprint(leaf)
                val pinned = VpnCertPinning.pinned(host)
                if (pinned == null) {
                    VpnCertPinning.pin(host, fp)
                } else if (!pinned.equals(fp, ignoreCase = true)) {
                    throw CertificateException(context.getString(R.string.vpn_cert_fingerprint_mismatch))
                }
            }

            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = Unit

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trust), SecureRandom())
        }.socketFactory
    }

    data class Captcha(
        val gif: ByteArray,
        val twfid: String,
    )

    data class PswConfig(
        val rsaKeyHex: String,
        val rsaExp: Int,
        val csrfRandCode: String,
        val useRandCode: Boolean,
        val raw: String,
    )

    data class LoginResult(
        val ok: Boolean,
        val twfid: String,
        val nextAuth: String,
        val nextService: String,
        val result: String,
        val errorCode: String?,
        val message: String?,
        val raw: String,
        val summary: String,
    ) {
        val needsRadius: Boolean
            get() = !ok && (nextService.contains("radius", true) || nextAuth == "1" || raw.contains("inputradius", true))
        val needsSms: Boolean
            get() = !ok && nextService.contains("sms", true)
    }

    /* ---------------- 门户 HTTP ---------------- */

    private fun openConnection(url: String, method: String, cookie: String? = null): HttpURLConnection {
        val conn = runCatching {
            DirectNetwork(context).createHttpClient(timeoutMs = 12000)
                .newUrlConnection(URL(url))
        }.getOrElse { URL(url).openConnection() as HttpURLConnection }
        if (conn is HttpsURLConnection) {
            conn.sslSocketFactory = sslSocketFactory
            conn.hostnameVerifier = HostnameVerifier { _, _ -> true }
        }
        conn.requestMethod = method
        conn.connectTimeout = 12000
        conn.readTimeout = 15000
        conn.instanceFollowRedirects = false
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) EasyConnect/7.6.9")
        conn.setRequestProperty("Accept", "*/*")
        conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
        conn.setRequestProperty("Referer", "https://$host/portal/")
        if (cookie != null) conn.setRequestProperty("Cookie", "TWFID=$cookie")
        return conn
    }

    private fun extractTwfidFromHeaders(conn: HttpURLConnection) {
        val cookies = conn.headerFields.filterKeys { it?.equals("Set-Cookie", ignoreCase = true) == true }
            .values.flatten()
        for (c in cookies) {
            val m = Regex("""TWFID=([^;\s]+)""").find(c)
            if (m != null) {
                twfid = m.groupValues[1]
                headerTwfidLength = twfid.length
                return
            }
        }
    }

    fun fetchCaptcha(): Captcha {
        val url = "https://$host/por/rand_code.csp?rnd=${System.currentTimeMillis()}"
        val conn = openConnection(url, "GET")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw VpnLoginException(context.getString(R.string.vpn_login_fetch_captcha_http, code))
            extractTwfidFromHeaders(conn)
            val bytes = conn.inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) throw VpnLoginException(context.getString(R.string.vpn_login_captcha_empty))
            if (twfid.isEmpty()) throw VpnLoginException(context.getString(R.string.vpn_login_no_twfid_cookie))
            return Captcha(bytes, twfid)
        } finally {
            conn.disconnect()
        }
    }

    fun fetchPswConfig(): PswConfig {
        val url = "https://$host/public/psw_config"
        val conn = openConnection(url, "GET", twfid.ifEmpty { null })
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val xml = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            extractTwfidFromHeaders(conn)
            if (code !in 200..299) throw VpnLoginException(context.getString(R.string.vpn_login_fetch_config_failed, code, xml.take(120)))
            val key = xmlTag(xml, "RSA_ENCRYPT_KEY")
            val exp = xmlTag(xml, "RSA_ENCRYPT_EXP")?.toIntOrNull() ?: 65537
            val csrf = xmlTag(xml, "CSRF_RAND_CODE") ?: ""
            val useRand = (xmlTag(xml, "USE_RAND_CODE") ?: "1") != "0"
            if (key.isNullOrBlank()) {
                val err = xmlTag(xml, "ErrorCode") ?: xmlTag(xml, "errorCode")
                throw VpnLoginException(context.getString(R.string.vpn_login_psw_config_missing_key, err ?: "?", xml.take(160)))
            }
            return PswConfig(key, exp, csrf, useRand, xml).also { config = it }
        } finally {
            conn.disconnect()
        }
    }

    /** RSA PKCS#1 v1.5 加密 hex(密码 + "_" + csrf)，与 auth_psw.js encryptID 一致。 */
    fun encryptPassword(password: String, cfg: PswConfig): String {
        val plain = (password + "_" + cfg.csrfRandCode).toByteArray(Charsets.UTF_8)
        val hex = if (cfg.rsaKeyHex.length % 2 == 1) "0" + cfg.rsaKeyHex else cfg.rsaKeyHex
        val modulus = BigInteger(hex, 16)
        val pub = KeyFactory.getInstance("RSA")
            .generatePublic(RSAPublicKeySpec(modulus, BigInteger.valueOf(cfg.rsaExp.toLong())))
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, pub)
        return cipher.doFinal(plain).joinToString("") { "%02x".format(it) }
    }

    fun loginPsw(username: String, password: String, randCode: String): LoginResult {
        val cfg = config ?: fetchPswConfig()
        val enc = encryptPassword(password, cfg)
        // 非 MITM 路径（Android 无 ECAgent）与 auth_psw.js 一致：提交原始图形验证码，而非 md5。
        val rawCode = randCode.trim()
        val form = buildString {
            append("svpn_rand_code=").append(URLEncoder.encode(rawCode, "UTF-8"))
            append("&mitm_result=")
            append("&svpn_req_randcode=").append(URLEncoder.encode(cfg.csrfRandCode, "UTF-8"))
            append("&svpn_name=").append(URLEncoder.encode(username, "UTF-8"))
            append("&svpn_password=").append(URLEncoder.encode(enc, "UTF-8"))
        }
        val url = "https://$host/por/login_psw.csp?anti_replay=1&encrypt=1"
        val conn = openConnection(url, "POST", twfid.ifEmpty { null })
        try {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            val body = form.toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(body.size)
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val xml = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            extractTwfidFromHeaders(conn)
            return parseLoginResult(xml, code, isRadius = false)
        } finally {
            conn.disconnect()
        }
    }

    fun loginRadius(password: String): LoginResult {
        val url = "https://$host/por/login_radius.csp"
        val conn = openConnection(url, "POST", twfid.ifEmpty { null })
        try {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            val body = ("svpn_inputradius=" + URLEncoder.encode(password, "UTF-8")).toByteArray(Charsets.UTF_8)
            conn.setFixedLengthStreamingMode(body.size)
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val xml = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            extractTwfidFromHeaders(conn)
            return parseLoginResult(xml, code, isRadius = true)
        } finally {
            conn.disconnect()
        }
    }

    private fun parseLoginResult(xml: String, httpCode: Int, isRadius: Boolean): LoginResult {
        val result = xmlTag(xml, "Result") ?: ""
        val nextAuth = xmlTag(xml, "NextAuth") ?: "-1"
        val nextService = xmlTag(xml, "NextService") ?: ""
        val errorCode = xmlTag(xml, "ErrorCode") ?: xmlTag(xml, "errorCode")
        val rawMessage = xmlTag(xml, "Message") ?: xmlTag(xml, "message")
        val message = rawMessage
            ?.replace("<![CDATA[", "")
            ?.replace("]]>", "")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val xmlTwfid = xmlTag(xml, "TwfID")
        // TwfID 合法长度为 16；只有合法时才覆盖 Set-Cookie 中的 TWFID，避免被异常值覆盖
        if (!xmlTwfid.isNullOrBlank() && xmlTwfid.length == 16) twfid = xmlTwfid
        val succText = xml.contains("radius auth succ", true) || xml.contains("Auth suc", true)
        val ok = result == "1" || succText
        val summary = when {
            ok -> if (isRadius) context.getString(R.string.vpn_login_success_radius) else context.getString(R.string.vpn_login_success)
            nextService.contains("sms", true) -> context.getString(R.string.vpn_login_need_sms, nextService)
            nextService.contains("radius", true) || nextAuth == "1" -> context.getString(R.string.vpn_login_need_radius, nextService)
            !errorCode.isNullOrBlank() -> context.getString(
                R.string.vpn_login_failed_with_code,
                errorCodeMessage(errorCode, message),
                errorCode,
                message ?: "",
            )
            else -> context.getString(R.string.vpn_login_failed_http, httpCode, xml.take(120).replace('\n', ' '))
        }
        return LoginResult(
            ok = ok,
            twfid = twfid,
            nextAuth = nextAuth,
            nextService = nextService,
            result = result,
            errorCode = errorCode,
            message = message,
            raw = xml,
            summary = summary,
        )
    }

    /**
     * 取 ECAgent token：普通 TLS 连接（非 L3IP SessionId）发两个 HTTP GET，
     * 然后取 ServerHello SessionId 的 hex 前 31 位 + \u0000。
     * 依据 EasierConnect core/web_login.go ECAgentToken()：
     *   hex.EncodeToString(conn.HandshakeState.ServerHello.SessionId)[:31] + "\x00"
     */
    fun fetchEagentToken(): String {
        if (twfid.isEmpty()) throw VpnLoginException(context.getString(R.string.vpn_login_not_signed_in))
        var lastError: Throwable? = null
        // 失败重试一次（每次新建 TLS 连接）
        repeat(2) { attempt ->
            var tls: L3ipTlsClient? = null
            try {
                val conn = L3ipTlsClient(
                    host = host,
                    port = port,
                    connectTimeoutMs = 10000,
                    readTimeoutMs = 8000,
                    useL3ipSessionId = false,
                )
                tls = conn
                val req = "GET /por/conf.csp HTTP/1.1\r\nHost: $host\r\nCookie: TWFID=$twfid\r\nConnection: keep-alive\r\n\r\n" +
                    "GET /por/rclist.csp HTTP/1.1\r\nHost: $host\r\nCookie: TWFID=$twfid\r\nConnection: close\r\n\r\n"
                conn.write(req.toByteArray(Charsets.US_ASCII))
                val resp = readHttpResponse(conn)
                val text = String(resp, Charsets.ISO_8859_1)
                val firstLine = text.substringBefore("\r\n")
                val status = firstLine.split(' ').getOrNull(1)?.toIntOrNull()
                if (!text.startsWith("HTTP/") || status == null || status !in 200..399) {
                    throw VpnLoginException(context.getString(
                        R.string.vpn_login_ecagent_http_failed,
                        firstLine.take(80).ifEmpty { "empty" },
                    ))
                }
                val sid = conn.serverSessionId
                if (sid.size < 16 || sid.size > 48) {
                    throw VpnLoginException(context.getString(R.string.vpn_login_ecagent_bad_session, sid.size))
                }
                val sidHex = sid.joinToString("") { "%02x".format(it) }
                if (sidHex.length < 31) {
                    throw VpnLoginException(context.getString(R.string.vpn_login_ecagent_no_session))
                }
                return sidHex.substring(0, 31) + "\u0000"
            } catch (e: Exception) {
                lastError = e
                if (attempt == 1) {
                    if (e is VpnLoginException) throw e
                    throw VpnLoginException(context.getString(
                        R.string.vpn_login_ecagent_http_failed,
                        e.message ?: e.javaClass.simpleName,
                    ))
                }
            } finally {
                tls?.close()
            }
        }
        throw VpnLoginException(context.getString(
            R.string.vpn_login_ecagent_http_failed,
            lastError?.message ?: "unknown",
        ))
    }

    /**
     * 获取服务端下发的 VPN 配置（路由 CIDR、DNS 服务器、域名过滤规则与静态 hosts）。
     * 用普通 TLS 连接（非 L3IP SessionId）携带 Cookie TWFID 请求 `/por/conf.csp?type=cs` 与
     * `/por/rclist.csp?type=cs`，完整读取 HTTP 响应正文；总超时约 8 秒，失败返回 null 不阻塞连接。
     * 不打印 XML 正文、token 或 Cookie，只记录条目数量。
     */
    fun fetchServerConfig(): VpnServerConfig? {
        if (twfid.isEmpty()) return null
        val deadline = System.nanoTime() + 8_000_000_000L
        val confXml = runCatching { httpGetBody("/por/conf.csp?type=cs", deadline) }
            .onFailure { AppLogger.i(TAG, "conf.csp fetch failed: ${it.javaClass.simpleName}") }
            .getOrNull()
        val rclistXml = runCatching { httpGetBody("/por/rclist.csp?type=cs", deadline) }
            .onFailure { AppLogger.i(TAG, "rclist.csp fetch failed: ${it.javaClass.simpleName}") }
            .getOrNull()
        val config = if (!rclistXml.isNullOrBlank()) {
            VpnServerConfigParser.parseRclist(rclistXml, confXml, source = "rclist.csp")
        } else {
            val confDns = confXml?.let { VpnServerConfigParser.parseConfDns(it) }.orEmpty()
            if (confDns.isEmpty()) {
                AppLogger.i(TAG, "server config unavailable")
                return null
            }
            VpnServerConfig(
                routes = emptyList(),
                dnsServers = confDns,
                dnsFilter = listOf("*"),
                dnsHosts = emptyMap(),
                source = "conf.csp",
            )
        }
        AppLogger.i(
            TAG,
            "server config: routes=${config.routes.size} dns=${config.dnsServers.size} " +
                "filter=${config.dnsFilter.size} hosts=${config.dnsHosts.size} source=${config.source}",
        )
        return config
    }

    private fun httpGetBody(pathAndQuery: String, deadlineNanos: Long): String {
        if (System.nanoTime() > deadlineNanos) throw IOException("server config timeout")
        var tls: L3ipTlsClient? = null
        try {
            val conn = L3ipTlsClient(
                host = host,
                port = port,
                connectTimeoutMs = 6000,
                readTimeoutMs = 4000,
                useL3ipSessionId = false,
            )
            tls = conn
            val req = "GET $pathAndQuery HTTP/1.1\r\nHost: $host\r\nCookie: TWFID=$twfid\r\nConnection: close\r\n\r\n"
            conn.write(req.toByteArray(Charsets.US_ASCII))
            val raw = readHttpAll(conn, deadlineNanos)
            return parseHttpBody(raw)
        } finally {
            tls?.close()
        }
    }

    /** 完整读取 HTTP 响应（头 + 正文），支持 Content-Length、chunked 与 Connection: close。 */
    private fun readHttpAll(tls: L3ipTlsClient, deadlineNanos: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        var bodyStart = -1
        var contentLength = -1
        var chunked = false
        while (true) {
            if (bodyStart >= 0) {
                val total = out.size()
                if (!chunked && contentLength >= 0 && total - bodyStart >= contentLength) break
                if (chunked && chunkedComplete(out.toByteArray(), bodyStart)) break
            }
            if (System.nanoTime() > deadlineNanos) break
            val chunk = try {
                tls.read()
            } catch (e: java.io.EOFException) {
                break
            } catch (e: java.net.SocketTimeoutException) {
                break
            }
            if (chunk.isNotEmpty()) out.write(chunk)
            if (bodyStart < 0) {
                val bytes = out.toByteArray()
                val headEnd = indexOfHeaderEnd(bytes)
                if (headEnd >= 0) {
                    bodyStart = headEnd + 4
                    val head = String(bytes, 0, headEnd, Charsets.ISO_8859_1)
                    val lines = head.split("\r\n")
                    val status = lines.firstOrNull()?.split(' ')?.getOrNull(1)?.toIntOrNull()
                    if (status == null || status !in 200..399) {
                        throw VpnLoginException(context.getString(
                            R.string.vpn_login_ecagent_http_failed,
                            lines.firstOrNull()?.take(80)?.ifEmpty { "empty" } ?: "empty",
                        ))
                    }
                    for (line in lines.drop(1)) {
                        val colon = line.indexOf(':')
                        if (colon <= 0) continue
                        val key = line.substring(0, colon).trim().lowercase()
                        val value = line.substring(colon + 1).trim()
                        if (key == "content-length") contentLength = value.toIntOrNull() ?: -1
                        if (key == "transfer-encoding" && value.contains("chunked", true)) chunked = true
                    }
                }
            }
        }
        return out.toByteArray()
    }

    private fun parseHttpBody(raw: ByteArray): String {
        val headEnd = indexOfHeaderEnd(raw)
        if (headEnd < 0) return String(raw, Charsets.UTF_8)
        val lines = String(raw, 0, headEnd, Charsets.ISO_8859_1).split("\r\n")
        val status = lines.firstOrNull()?.split(' ')?.getOrNull(1)?.toIntOrNull()
        if (status == null || status !in 200..399) {
            throw VpnLoginException(context.getString(
                R.string.vpn_login_ecagent_http_failed,
                lines.firstOrNull()?.take(80)?.ifEmpty { "empty" } ?: "empty",
            ))
        }
        var chunked = false
        var contentLength = -1
        for (line in lines.drop(1)) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val key = line.substring(0, colon).trim().lowercase()
            val value = line.substring(colon + 1).trim()
            if (key == "content-length") contentLength = value.toIntOrNull() ?: -1
            if (key == "transfer-encoding" && value.contains("chunked", true)) chunked = true
        }
        var body = raw.copyOfRange(headEnd + 4, raw.size)
        if (contentLength >= 0 && body.size > contentLength) body = body.copyOfRange(0, contentLength)
        if (chunked) body = decodeChunked(body)
        return String(body, Charsets.UTF_8)
    }

    private fun decodeChunked(body: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        var pos = 0
        while (pos < body.size) {
            val lineEnd = indexOfCrlf(body, pos)
            if (lineEnd < 0) break
            val sizeLine = String(body, pos, lineEnd - pos, Charsets.ISO_8859_1).trim().substringBefore(';')
            val size = sizeLine.toIntOrNull(16) ?: break
            pos = lineEnd + 2
            if (size == 0) break
            if (pos + size > body.size) {
                out.write(body, pos, body.size - pos)
                break
            }
            out.write(body, pos, size)
            pos += size
            if (pos + 2 <= body.size && body[pos] == '\r'.code.toByte() && body[pos + 1] == '\n'.code.toByte()) pos += 2
        }
        return out.toByteArray()
    }

    private fun chunkedComplete(bytes: ByteArray, bodyStart: Int): Boolean {
        var pos = bodyStart
        while (pos < bytes.size) {
            val lineEnd = indexOfCrlf(bytes, pos)
            if (lineEnd < 0) return false
            val sizeLine = String(bytes, pos, lineEnd - pos, Charsets.ISO_8859_1).trim().substringBefore(';')
            val size = sizeLine.toIntOrNull(16) ?: return false
            pos = lineEnd + 2
            if (size == 0) return true
            if (pos + size + 2 > bytes.size) return false
            pos += size + 2
        }
        return false
    }

    private fun indexOfHeaderEnd(bytes: ByteArray): Int {
        for (i in 0..bytes.size - 4) {
            if (bytes[i] == '\r'.code.toByte() && bytes[i + 1] == '\n'.code.toByte() &&
                bytes[i + 2] == '\r'.code.toByte() && bytes[i + 3] == '\n'.code.toByte()) return i
        }
        return -1
    }

    private fun indexOfCrlf(bytes: ByteArray, start: Int): Int {
        var i = start
        while (i + 1 < bytes.size) {
            if (bytes[i] == '\r'.code.toByte() && bytes[i + 1] == '\n'.code.toByte()) return i
            i++
        }
        return -1
    }

    /** 读取至少一段 HTTP 响应（读到响应头结束即返回，避免 keep-alive 等待耗时）。 */
    private fun readHttpResponse(tls: L3ipTlsClient): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        repeat(8) {
            val chunk = tls.read()
            if (chunk.isNotEmpty()) {
                out.write(chunk)
                if (String(out.toByteArray(), Charsets.ISO_8859_1).contains("\r\n\r\n")) {
                    return out.toByteArray()
                }
            }
        }
        val bytes = out.toByteArray()
        if (bytes.isEmpty()) {
            throw VpnLoginException(context.getString(R.string.vpn_login_ecagent_http_failed, "empty response"))
        }
        return bytes
    }

    /** 完整 token = agentToken(32 字节) + TWFID(16 字符) = 48 字节；长度不符直接报错。 */
    fun buildL3ipToken(agentToken: String): ByteArray {
        val agentBytes = agentToken.toByteArray(Charsets.ISO_8859_1)
        val twfidBytes = twfid.toByteArray(Charsets.ISO_8859_1)
        if (agentBytes.size != 32 || twfidBytes.size != 16) {
            throw VpnLoginException(context.getString(
                R.string.vpn_login_token_invalid, agentBytes.size, twfidBytes.size,
            ))
        }
        return agentBytes + twfidBytes
    }

    companion object {
        private const val TAG = "VpnConfig"
        const val DEFAULT_HOST = "vpn.nnu.edu.cn"

        fun md5Hex(text: String): String =
            MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }

        fun xmlTag(xml: String, tag: String): String? =
            Regex("<$tag>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL).find(xml)?.groupValues?.get(1)?.trim()

        fun errorCodeMessage(code: String, message: String? = null): String {
            val msg = message.orEmpty()
            return when {
                code == "20026" -> AppStrings.get(R.string.vpn_err_session_timeout)
                code == "20049" -> AppStrings.get(R.string.vpn_err_missing_params)
                // 实测南师大门户：20023 的 Message 为 CAPTCHA incorrect（验证码错误）。
                code == "20023" -> AppStrings.get(R.string.vpn_err_bad_captcha)
                code == "20010" -> AppStrings.get(R.string.vpn_err_bad_credentials)
                code == "20001" -> AppStrings.get(R.string.vpn_err_account_disabled)
                msg.contains("captcha", true) || msg.contains("验证码") ->
                    AppStrings.get(R.string.vpn_err_bad_captcha)
                msg.contains("password", true) || msg.contains("user", true) ||
                    msg.contains("密码") || msg.contains("用户名") ->
                    AppStrings.get(R.string.vpn_err_bad_credentials)
                else -> AppStrings.get(R.string.vpn_err_server)
            }
        }
    }
}

class VpnLoginException(message: String) : java.io.IOException(message)
