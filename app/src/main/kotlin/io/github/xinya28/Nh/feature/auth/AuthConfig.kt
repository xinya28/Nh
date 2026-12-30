package io.github.xinya28.Nh.feature.auth

import android.content.Context
import android.net.Uri
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature

/**
 * 统一身份认证相关配置（全部来自「设置 → 接口设置」的 [ApiConfigStore]，不在代码里写死学校地址）。
 *
 * - `authLoginUrl`：全局统一认证登录页（可含 `{service}` 占位符；不含时自动追加 `?service=`）
 * - `cardServiceUrl` / `scheduleServiceUrl`：各功能配置的 CAS service 回调地址
 * - `userAgent` / `timeoutMs`：全局 WebView UA 与超时
 */
data class AuthEndpoints(
    val authLoginUrl: String = "",
    val cardServiceUrl: String = "",
    val scheduleServiceUrl: String = "",
    val cardBaseUrl: String = "",
    val userAgent: String = "",
    val timeoutMs: Int = 10000,
)

object AuthConfig {
    /** 允许外部测试 / 覆盖注入解析结果。 */
    @Volatile
    var override: AuthEndpoints? = null

    fun resolve(context: Context): AuthEndpoints {
        override?.let { return it }
        val cardResolved = ApiConfigStore.resolve(context, ApiFeature.CARD)
        val scheduleResolved = ApiConfigStore.resolve(context, ApiFeature.SCHEDULE)
        return AuthEndpoints(
            authLoginUrl = cardResolved.authLoginUrl.ifBlank { scheduleResolved.authLoginUrl },
            cardServiceUrl = cardResolved.card.serviceUrl,
            scheduleServiceUrl = scheduleResolved.schedule.serviceUrl,
            cardBaseUrl = cardResolved.card.baseUrl,
            userAgent = cardResolved.userAgent,
            timeoutMs = cardResolved.timeoutMs,
        )
    }

    fun isConfigured(endpoints: AuthEndpoints): Boolean = endpoints.authLoginUrl.isNotBlank()

    /** 把 CAS 登录页地址与 service 拼成完整登录 URL（支持 `{service}` 占位符模板）。 */
    fun buildLoginUrl(loginUrl: String, service: String): String {
        val base = loginUrl.trim()
        if (base.isBlank()) return ""
        val svc = service.trim()
        if (base.contains("{service}")) {
            return base.replace("{service}", Uri.encode(svc))
        }
        if (svc.isBlank()) return base
        val sep = if (base.contains('?')) "&" else "?"
        return base + sep + "service=" + Uri.encode(svc)
    }

    /** 由登录页地址推导 CAS 票据校验地址（p3/serviceValidate）。 */
    fun serviceValidateUrl(loginUrl: String, service: String, ticket: String): String {
        val trimmed = loginUrl.trim().substringBefore('?')
        val base = when {
            trimmed.contains("/login") -> trimmed.substringBefore("/login") + "/p3/serviceValidate"
            else -> trimmed.trimEnd('/') + "/p3/serviceValidate"
        }
        return base +
            "?service=" + Uri.encode(service.trim()) +
            "&ticket=" + Uri.encode(ticket.trim()) +
            "&format=JSON"
    }

    /**
     * 从 URL 中取 host（手工解析 authority，失败返回空串）。
     * 不用 [java.net.URI]：登录页模板 `...?service={service}` 的花括号会让 URI 构造抛异常，
     * 导致之前 host 恒为空、CAS SSO Cookie 抓取/回灌始终为 0。
     */
    fun hostOf(url: String): String {
        val raw = url.trim()
        val schemeIdx = raw.indexOf("://")
        if (schemeIdx < 0) return ""
        var rest = raw.substring(schemeIdx + 3)
        val cut = rest.indexOfFirst { it == '/' || it == '?' || it == '#' }
        if (cut >= 0) rest = rest.substring(0, cut)
        val at = rest.lastIndexOf('@')
        if (at >= 0) rest = rest.substring(at + 1)
        if (rest.isBlank()) return ""
        return if (rest.startsWith("[")) {
            // IPv6 字面量：[::1]:8443
            val close = rest.indexOf(']')
            if (close <= 1) "" else rest.substring(1, close)
        } else {
            val colon = rest.indexOf(':')
            if (colon >= 0) rest.substring(0, colon) else rest
        }.trim()
    }
}
