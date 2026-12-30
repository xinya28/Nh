package io.github.xinya28.Nh.debug

/**
 * 日志脱敏：在 AppLogger 统一入口对日志文本做敏感信息打码，保证环形缓冲、文件日志、
 * 导出与分享内容不出现明文账号/密码/令牌等。
 *
 * 设计要点：
 * - 全部规则为纯文本正则 + 少量 URL 解析，幂等（重复脱敏结果不变）、不抛异常、开销低；
 * - 保留时间戳、日志级别、TAG、错误类型与堆栈结构，只替换敏感值；
 * - 不使用宽泛的中文姓名正则，仅对 `姓名=` / `name=` 等明确键值打码，避免误伤正常日志。
 */
object LogRedactor {

    private const val MASK = "***"

    /** URL query/fragment 中需要打码的参数名（小写比较）。 */
    private val SENSITIVE_URL_KEYS = setOf(
        "token", "etToken", "et_token", "access_token", "refresh_token", "id_token",
        "ticket", "st", "serviceticket", "service_ticket", "tgc", "castgc",
        "jsessionid", "sessionid", "session_id", "session", "sid", "auth",
        "authorization", "password", "passwd", "pwd", "pass", "secret",
        "accnum", "account", "studentid", "student_id", "cardnum", "card_no",
        "code", "key", "sign", "signature",
        "twfid", "epid", "svpn_password", "svpn_name", "svpn_inputradius", "randcode", "csrf",
        "ecagent", "eagent", "agenttoken", "castgc", "sessid", "phpsessid",
    ).map { it.lowercase() }.toSet()

    private val URL_RE = Regex("""https?://[^\s"'<>]+""")

    /** Cookie / Set-Cookie 头：值一直到行尾都打码。 */
    private val COOKIE_RE = Regex("""(?i)\b((?:set-)?cookie\s*[:=]\s*)([^\r\n]+)""")

    /** Authorization 方案：Bearer / Basic 后面的凭据。 */
    private val AUTH_SCHEME_RE = Regex("""(?i)\b(Bearer|Basic)\s+[A-Za-z0-9._~+/=-]{4,}""")

    /** 令牌/会话类键值（兼容 key=value、key: value、JSON "key":"value"）。 */
    private val TOKEN_KEY_RE = keyValueRegex(
        "token", "etToken", "et_token", "access_token", "refresh_token", "id_token",
        "jsessionid", "sessionid", "session_id", "tgc", "castgc", "ticket",
        "authorization", "cookie", "set-cookie", "secret", "appkey", "app_key", "st",
        "twfid", "epid", "svpn_password", "svpn_name", "svpn_inputradius", "randcode", "csrf",
        "ecagent", "eagent", "agenttoken", "sessid", "phpsessid",
    )

    /** 密码/口令类键值。 */
    private val SECRET_KEY_RE = keyValueRegex(
        "password", "passwd", "pwd", "pass", "passcode", "pin", "secret",
        "svpn_password", "randcode", "csrf",
    )

    /** 学号/账号/卡号类键值。 */
    private val ID_KEY_RE = keyValueRegex(
        "studentId", "student_id", "学号", "accNum", "AccNum", "accnum", "acc_num",
        "account", "账号", "帐号", "cardNum", "cardnum", "card_no", "cardNo", "cardNumber",
        "userName", "username", "loginName",
    )

    /** 姓名类键值（只匹配明确键名）。 */
    private val NAME_KEY_RE = keyValueRegex(
        "姓名", "name", "accName", "realName", "real_name", "studentName", "student_name",
    )

    private val EMAIL_RE = Regex("""(?<![\w.+-])([A-Za-z0-9._%+-]{1,64})@([A-Za-z0-9.-]+\.[A-Za-z]{2,})""")

    private val ID_CARD_RE = Regex("""(?<!\d)([1-9]\d{5}(?:19|20)\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\d|3[01])\d{3}[\dXx])(?!\d)""")

    private val PHONE_RE = Regex("""(?<!\d)(1[3-9]\d{9})(?!\d)""")

    /** 独立长数字串（学号常见 10 位等，8–12 位）。 */
    private val LONG_DIGITS_RE = Regex("""(?<!\d)(\d{8,12})(?!\d)""")

    private fun keyValueRegex(vararg keys: String): Regex {
        val keyAlt = keys.joinToString("|") { Regex.escape(it) }
        // group1=键名+分隔符前缀，group2=值引号，group3=值；兼容 JSON 与 key=value
        return Regex("""(?i)(?<![A-Za-z0-9_-])("?(?:$keyAlt)"?\s*[:=]\s*)("?)([^"'\s,&;}\]]+)\2""")
    }

    fun redact(input: String): String {
        if (input.isEmpty()) return input
        return try {
            var out = input
            // 便宜字符预检：大部分普通日志不含 URL/键值/邮箱/数字，跳过对应正则可明显降低每日志开销。
            if (out.contains("http", ignoreCase = true)) out = redactUrls(out)
            if (out.indexOf('=') >= 0 || out.indexOf(':') >= 0) {
                out = COOKIE_RE.replace(out) { m -> m.groupValues[1] + MASK }
                out = redactKeyValues(out, TOKEN_KEY_RE) { MASK }
                out = redactKeyValues(out, SECRET_KEY_RE) { MASK }
                out = redactKeyValues(out, ID_KEY_RE, ::maskId)
                out = redactKeyValues(out, NAME_KEY_RE, ::maskName)
            }
            if (out.indexOf(' ') >= 0) {
                out = AUTH_SCHEME_RE.replace(out) { m -> m.groupValues[1] + " $MASK" }
            }
            if (out.indexOf('@') >= 0) {
                out = EMAIL_RE.replace(out) { m ->
                    val local = m.groupValues[1]
                    val prefix = if (local.length <= 2) local.take(1) else local.take(2)
                    "$prefix$MASK@${m.groupValues[2]}"
                }
            }
            if (out.any { it in '0'..'9' }) {
                out = ID_CARD_RE.replace(out) { m -> maskIdCard(m.groupValues[1]) }
                out = PHONE_RE.replace(out) { m -> maskPhone(m.groupValues[1]) }
                if (out.length >= 8) {
                    out = LONG_DIGITS_RE.replace(out) { m -> maskId(m.groupValues[1]) }
                }
            }
            out
        } catch (_: Throwable) {
            // 极端情况下宁可返回原文本也不让日志调用崩溃；正常不会走到这里
            input
        }
    }

    private fun redactKeyValues(
        input: String,
        regex: Regex,
        mask: (String) -> String,
    ): String = regex.replace(input) { m ->
        val prefix = m.groupValues[1]
        val quote = m.groupValues[2]
        val value = m.groupValues[3]
        if (value == MASK) {
            m.value
        } else {
            prefix + quote + mask(value) + quote
        }
    }

    /** 处理 URL：统一认证/一卡通等校内域名整段 query/fragment 打码，其它域名仅打码敏感参数。 */
    private fun redactUrls(input: String): String = URL_RE.replace(input) { m ->
        val raw = m.value
        val hashIdx = raw.indexOf('#')
        val queryIdx = raw.indexOf('?')
        val baseEnd = listOf(hashIdx, queryIdx).filter { it >= 0 }.minOrNull() ?: raw.length
        val base = raw.substring(0, baseEnd)
        val host = base.substringAfter("://", "").substringBefore('/').substringBefore(':').lowercase()
        val isCampusHost = host == "nnu.edu.cn" || host.endsWith(".nnu.edu.cn") ||
            host == "njnu.edu.cn" || host.endsWith(".njnu.edu.cn") ||
            host == "202.119.107.126"
        val query = if (queryIdx >= 0) {
            val end = if (hashIdx > queryIdx) hashIdx else raw.length
            raw.substring(queryIdx + 1, end)
        } else null
        val fragment = if (hashIdx >= 0) raw.substring(hashIdx + 1) else null

        val sb = StringBuilder(base)
        if (query != null) {
            sb.append('?')
            sb.append(if (isCampusHost) MASK else redactParams(query))
        }
        if (fragment != null) {
            sb.append('#')
            sb.append(if (isCampusHost) MASK else redactParams(fragment))
        }
        sb.toString()
    }

    private fun redactParams(params: String): String {
        if (params.isEmpty()) return params
        return params.split('&').joinToString("&") { pair ->
            val eq = pair.indexOf('=')
            if (eq <= 0) {
                pair
            } else {
                val key = pair.substring(0, eq)
                if (key.lowercase() in SENSITIVE_URL_KEYS) "$key=$MASK" else pair
            }
        }
    }

    private fun maskId(value: String): String {
        val v = value.trim('"')
        if (v.contains('*')) return value
        if (v.length <= 2) return MASK
        if (v.length <= 4) return v.take(1) + MASK
        return v.take(2) + "****" + v.takeLast(2)
    }

    private fun maskPhone(value: String): String {
        if (value.length != 11) return maskId(value)
        return value.take(3) + "****" + value.takeLast(4)
    }

    private fun maskIdCard(value: String): String {
        if (value.length != 18) return maskId(value)
        return value.take(4) + "**********" + value.takeLast(2)
    }

    private fun maskName(value: String): String {
        val v = value.trim('"')
        if (v.isEmpty()) return MASK
        if (v.contains('*')) return value
        return v.take(1) + MASK
    }
}
