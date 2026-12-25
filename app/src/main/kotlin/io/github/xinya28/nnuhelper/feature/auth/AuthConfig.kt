package io.github.xinya28.nnuhelper.feature.auth

import android.content.Context
import android.net.Uri
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.config.ApiFeature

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

    /** 从 URL 中取 host（失败返回空串）。 */
    fun hostOf(url: String): String = runCatching {
        java.net.URI(url).host.orEmpty()
    }.getOrDefault("")
}
