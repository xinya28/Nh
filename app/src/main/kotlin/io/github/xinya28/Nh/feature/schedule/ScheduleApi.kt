package io.github.xinya28.Nh.feature.schedule

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.feature.auth.AuthConfig
import io.github.xinya28.Nh.feature.auth.AuthSessionStore
import io.github.xinya28.Nh.feature.auth.CasSsoCookies
import io.github.xinya28.Nh.feature.auth.UnifiedAuth
import io.github.xinya28.Nh.feature.config.ScheduleEndpoint
import io.github.xinya28.Nh.net.DirectHttpClient
import io.github.xinya28.Nh.net.DirectHttpResponse
import io.github.xinya28.Nh.net.DirectNetwork
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.URLEncoder

/** 由于会话失效 / 网络失败导致的取数异常。 */
class ScheduleFetchException(
    val sessionExpired: Boolean,
    message: String,
) : Exception(message)

/** 一次直连尝试的分类结果。 */
private data class DirectOutcome(
    val body: String,
    val httpCode: Int,
    val finalUrl: String,
    val kind: ScheduleResponseKind,
)

/**
 * ehallapp wdkbMobile 课表接口客户端。
 *
 * 优先直连 GET（带已保存 Cookie，先非 VPN 直连，再默认网络），每次响应中的 Set-Cookie
 * 会合并回 [AuthSessionStore]；直连失败/认证过期/网络异常时回退到后台 WebView 同源 fetch
 * （可借助 CAS SSO 静默续期并回写新 Cookie）。只有明确认证过期才抛 sessionExpired=true。
 */
class ScheduleApi(context: Context) {
    private val appContext = context.applicationContext
    private val sessionStore = AuthSessionStore(appContext)

    private fun buildUrl(ep: ScheduleEndpoint, path: String, params: Map<String, String>): String {
        val base = ep.baseUrl.trim().trimEnd('/')
        val p = if (path.startsWith("/")) path else "/$path"
        val query = params.entries.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
        return if (query.isEmpty()) base + p else "$base$p?$query"
    }

    private fun headers(ep: ScheduleEndpoint): Map<String, String> {
        val cookie = sessionStore.scheduleCookies().trim()
        val base = ep.baseUrl.trim().trimEnd('/')
        val out = LinkedHashMap<String, String>()
        out["Accept"] = "application/json, text/javascript, */*; q=0.01"
        out["X-Requested-With"] = "XMLHttpRequest"
        out["Referer"] = "$base/jwapp/sys/wdkbMobile/"
        out["User-Agent"] =
            "Mozilla/5.0 (Linux; Android 17; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        if (cookie.isNotBlank()) out["Cookie"] = cookie
        return out
    }

    private fun fileName(path: String): String =
        path.substringBefore('?').substringAfterLast('/').ifBlank { path.take(40) }

    private suspend fun requestDirect(ep: ScheduleEndpoint, url: String, path: String, timeoutMs: Int): DirectOutcome? {
        val authLogin = runCatching { AuthConfig.resolve(appContext).authLoginUrl }.getOrDefault("")
        val baseHost = AuthConfig.hostOf(ep.baseUrl).lowercase().removePrefix("www.")
        val outcomes = ArrayList<DirectOutcome>()
        val file = fileName(path)

        suspend fun attempt(client: DirectHttpClient, tag: String): DirectOutcome? {
            val resp: DirectHttpResponse = withContext(Dispatchers.IO) {
                client.requestFollowing(url, headers(ep))
            }
            val finalHost = AuthConfig.hostOf(resp.finalUrl).lowercase().removePrefix("www.")
            var mergedCount = 0
            if (baseHost.isNotBlank() && finalHost == baseHost && resp.setCookies.isNotEmpty()) {
                mergedCount = withContext(Dispatchers.IO) {
                    runCatching { sessionStore.mergeSetCookies(resp.setCookies) }.getOrDefault(0)
                }
            }
            val kind = ScheduleParser.classifyResponse(resp.body, resp.code, resp.finalUrl, authLogin)
            val waf = ScheduleParser.looksLikeWafChallenge(resp.body)
            AppLogger.i(
                "Schedule",
                "direct[$tag] api=$file code=${resp.code} finalHost=$finalHost bodyLen=${resp.body.length} " +
                    "kind=$kind waf=$waf setCookies=${resp.setCookies.size} merged=$mergedCount",
            )
            return DirectOutcome(resp.body, resp.code, resp.finalUrl, kind)
        }

        // 1) 优先非 VPN 直连
        val first = runCatching {
            val client = DirectNetwork(appContext).awaitHttpClient(4000)
            attempt(client, "direct")
        }.onFailure {
            AppLogger.w("Schedule", "direct[direct] api=$file error=${it::class.simpleName}")
        }.getOrNull()
        if (first != null && (first.kind == ScheduleResponseKind.OK || first.kind == ScheduleResponseKind.API_ERROR)) {
            return first
        }
        if (first != null) outcomes.add(first)

        // 2) 默认网络（可能是校园 Wi-Fi / VPN）
        val second = runCatching {
            val client = DirectHttpClient(null, timeoutMs, timeoutMs)
            attempt(client, "default")
        }.onFailure {
            AppLogger.w("Schedule", "direct[default] api=$file error=${it::class.simpleName}")
        }.getOrNull()
        if (second != null && (second.kind == ScheduleResponseKind.OK || second.kind == ScheduleResponseKind.API_ERROR)) {
            return second
        }
        if (second != null) outcomes.add(second)

        if (outcomes.isEmpty()) return null
        return outcomes.firstOrNull { it.kind == ScheduleResponseKind.OK }
            ?: outcomes.firstOrNull { it.kind == ScheduleResponseKind.AUTH_EXPIRED }
            ?: outcomes.firstOrNull { it.kind == ScheduleResponseKind.API_ERROR }
            ?: outcomes.first()
    }

    /**
     * 统一获取可解析为 JSON 且分类为 OK 的课表文本；失败抛 [ScheduleFetchException]。
     * 只有直连或 WebView 明确确认认证过期才抛 sessionExpired=true。
     */
    private suspend fun fetchJsonText(
        ep: ScheduleEndpoint,
        path: String,
        params: Map<String, String>,
        timeoutMs: Int,
    ): String {
        val url = buildUrl(ep, path, params)
        val file = fileName(path)
        val authLogin = runCatching { AuthConfig.resolve(appContext).authLoginUrl }.getOrDefault("")

        val direct = runCatching { requestDirect(ep, url, path, timeoutMs) }.getOrNull()
        val directKind = direct?.kind
        var directApiCode: String? = null
        if (direct != null) {
            if (directKind == ScheduleResponseKind.OK) return direct.body
            if (directKind == ScheduleResponseKind.API_ERROR) {
                // 直连 API 错误也允许 WebView 兜底（WebView 内可能携带不同会话/参数）
                directApiCode = runCatching { JSONObject(direct.body).optString("code", "") }.getOrDefault("")
                AppLogger.w("Schedule", "api=$file API_ERROR direct code=$directApiCode, fallback webview")
            }
        }

        // 直连失败 / AUTH_EXPIRED / TRANSIENT / API_ERROR → WebView 同源 fetch 兜底
        // 若直连明确认证过期，直接从 CAS 登录入口开始，利用 WebView 保留的 CAS SSO Cookie
        // 静默换票并回跳课表域（避免只开 serviceUrl 返回 200 壳页/403 而不触发 CAS 重定向）。
        val viaCas = directKind == ScheduleResponseKind.AUTH_EXPIRED
        val casStartUrl = if (viaCas) {
            runCatching { UnifiedAuth.scheduleLoginUrl(appContext) }.getOrDefault("").trim().ifBlank { null }
        } else {
            null
        }
        AppLogger.i("Schedule", "webview api=$file viaCas=$viaCas casStart=${casStartUrl != null}")
        val web = runCatching {
            ScheduleWebViewFetcher.fetch(
                context = appContext,
                ep = ep,
                url = url,
                timeoutMs = timeoutMs,
                startUrlOverride = casStartUrl,
            )
        }.getOrNull()
        var webKind: ScheduleResponseKind? = null
        var webApiCode: String? = null
        if (web != null) {
            val finalHost = web.finalHost.lowercase().removePrefix("www.")
            if (web.text != null) {
                val finalUrlGuess = if (web.finalHost.isNotBlank()) "http://${web.finalHost}/" else url
                webKind = if (web.authPage) ScheduleResponseKind.AUTH_EXPIRED
                else ScheduleParser.classifyResponse(web.text, 200, finalUrlGuess, authLogin)
                AppLogger.i(
                    "Schedule",
                    "webview api=$file finalHost=$finalHost bodyLen=${web.text.length} " +
                        "authPage=${web.authPage} kind=$webKind waf=${ScheduleParser.looksLikeWafChallenge(web.text)}",
                )
                if (webKind == ScheduleResponseKind.OK && !web.authPage) return web.text
                if (webKind == ScheduleResponseKind.API_ERROR && !web.authPage) {
                    webApiCode = runCatching { JSONObject(web.text).optString("code", "") }.getOrDefault("")
                }
            } else {
                if (web.authPage) webKind = ScheduleResponseKind.AUTH_EXPIRED
                AppLogger.w(
                    "Schedule",
                    "webview api=$file finalHost=$finalHost empty authPage=${web.authPage}",
                )
            }
        } else {
            AppLogger.w("Schedule", "webview api=$file failed")
        }

        // 只有 WebView 明确确认停在认证页（静默续期尝试也失败）才标记过期；
        // WebView 超时/网络失败（web == null）按普通失败处理，避免把网络抖动误判为已过期。
        val expired = web != null && (web.authPage || webKind == ScheduleResponseKind.AUTH_EXPIRED)
        if (directKind == ScheduleResponseKind.AUTH_EXPIRED && web == null) {
            AppLogger.w("Schedule", "api=$file direct AUTH_EXPIRED but webview renewal unavailable, treat as transient")
        }
        if (expired) throw ScheduleFetchException(true, ScheduleSource.MSG_SESSION_EXPIRED)
        val apiCode = directApiCode ?: webApiCode
        if (apiCode != null) {
            throw ScheduleFetchException(
                false,
                AppStrings.get(R.string.sched_error_api_code, apiCode),
            )
        }
        throw ScheduleFetchException(false, AppStrings.get(R.string.sched_error_api_request))
    }

    /**
     * 请求一个 wdkb .do 接口，返回解析后的行数据或抛 [ScheduleFetchException]。
     */
    suspend fun fetchRows(
        ep: ScheduleEndpoint,
        path: String,
        params: Map<String, String> = emptyMap(),
        timeoutMs: Int = 10000,
    ): List<JSONObject> {
        if (path.isBlank()) throw ScheduleFetchException(false, AppStrings.get(R.string.sched_error_api_path))
        val text = fetchJsonText(ep, path, params, timeoutMs)
        val root = runCatching { JSONObject(text) }.getOrNull()
            ?: throw ScheduleFetchException(false, AppStrings.get(R.string.sched_error_api_unparseable))
        val key = path.substringBefore('?').substringAfterLast('/').removeSuffix(".do")
        val arr = root.optJSONObject("datas")?.optJSONObject(key)?.optJSONArray("rows")
        val out = ArrayList<JSONObject>()
        if (arr != null) {
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(it) }
            return out
        }
        val code = root.optString("code", "")
        if (code.isEmpty() || code == "0" || code == "1") return out
        throw ScheduleFetchException(false, AppStrings.get(R.string.sched_error_api_code, code))
    }

    /** 同时返回原始 JSON 文本（供需要读非 rows 字段的场景）。 */
    suspend fun fetchText(
        ep: ScheduleEndpoint,
        path: String,
        params: Map<String, String> = emptyMap(),
        timeoutMs: Int = 10000,
    ): String {
        if (path.isBlank()) throw ScheduleFetchException(false, AppStrings.get(R.string.sched_error_api_path))
        return fetchJsonText(ep, path, params, timeoutMs)
    }
}

/** WebView 兜底取数结果：文本、是否停在认证页、最终 host（不含 query）。 */
data class ScheduleWebFetchResult(
    val text: String?,
    val authPage: Boolean,
    val finalHost: String,
)

/**
 * B 方案：在后台 WebView 中打开 ehallapp 课表 H5，再用同源 fetch 取接口 JSON
 * （自动携带 WebView Cookie，等价浏览器内请求，绕过直连可能遇到的参数/签名校验）。
 * 若会话失效，WebView 会按 CAS SSO 自动跳转认证服务器并静默回跳（如仍有 SSO Cookie），
 * 取数完成或超时后会把 CookieManager 中的最新课表 Cookie 合并回 [AuthSessionStore]。
 */
object ScheduleWebViewFetcher {
    private const val TAG = "ScheduleWebView"

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetch(
        context: Context,
        ep: ScheduleEndpoint,
        url: String,
        timeoutMs: Int = 10000,
        startUrlOverride: String? = null,
    ): ScheduleWebFetchResult = withContext(Dispatchers.Main) {
        val appCtx = context.applicationContext
        val result = CompletableDeferred<ScheduleWebFetchResult>()
        val main = Handler(Looper.getMainLooper())
        val webView = WebView(appCtx)
        val sessionStore = AuthSessionStore(appCtx)
        val baseHost = AuthConfig.hostOf(ep.baseUrl).lowercase().removePrefix("www.")
        val serviceHost = AuthConfig.hostOf(ep.serviceUrl).lowercase().removePrefix("www.")
        val defaultStartUrl = ep.serviceUrl.trim().ifBlank {
            ep.baseUrl.trim().trimEnd('/') + "/jwapp/sys/wdkbMobile/*default/index.do"
        }
        val override = startUrlOverride?.trim().orEmpty()
        val viaCas = override.isNotBlank()
        val startUrl = if (viaCas) override else defaultStartUrl
        val cookieHost = baseHost.ifBlank { serviceHost }.ifBlank { AuthConfig.hostOf(defaultStartUrl).lowercase() }
        val startHost = AuthConfig.hostOf(startUrl).lowercase().removePrefix("www.")

        var finished = false
        var capturedCookies = ""
        var finalHost = ""
        var sawAuthPage = false
        var lastPageIsAuth = viaCas
        var fetchAttempts = 0
        var fetchInFlight = false
        var fetchGeneration = 0
        val maxFetchAttempts = 4

        fun hostOf(u: String): String =
            AuthConfig.hostOf(u).lowercase().removePrefix("www.")

        val casHost = if (viaCas && startHost.isNotBlank() && startHost != baseHost && startHost != serviceHost) {
            startHost
        } else {
            ""
        }

        fun isAuthUrl(u: String): Boolean {
            val h = hostOf(u)
            return (casHost.isNotBlank() && h == casHost) ||
                h.contains("authserver") || u.contains("authserver", ignoreCase = true) ||
                u.contains("/cas/login", ignoreCase = true)
        }

        fun collectCookies(): String {
            val cm = CookieManager.getInstance()
            val merged = LinkedHashMap<String, String>()
            fun add(raw: String?) {
                raw.orEmpty().split(';').forEach { part ->
                    val kv = part.trim()
                    val idx = kv.indexOf('=')
                    if (idx <= 0) return@forEach
                    val name = kv.substring(0, idx).trim()
                    val value = kv.substring(idx + 1).trim()
                    if (name.isNotEmpty() && value.isNotEmpty() && !merged.containsKey(name)) {
                        merged[name] = value
                    }
                }
            }
            add(runCatching { cm.getCookie(defaultStartUrl) }.getOrNull())
            if (ep.baseUrl.trim().isNotBlank()) {
                add(runCatching { cm.getCookie(ep.baseUrl.trim()) }.getOrNull())
            }
            if (cookieHost.isNotBlank()) {
                add(runCatching { cm.getCookie("http://$cookieHost/") }.getOrNull())
                add(runCatching { cm.getCookie("https://$cookieHost/") }.getOrNull())
            }
            return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
        }

        fun finish(value: String?) {
            if (finished) return
            finished = true
            capturedCookies = runCatching { collectCookies() }.getOrDefault("")
            runCatching { CookieManager.getInstance().flush() }
            // 只有真正观察到过认证页且当前仍停留在认证页才视为确认过期；
            // viaCas 起点未加载/网络超时时 sawAuthPage=false，不应误判为会话过期。
            val finalAuthPage = value == null && sawAuthPage && lastPageIsAuth
            AppLogger.i(
                TAG,
                "finish viaCas=$viaCas host=$finalHost sawAuthPage=$sawAuthPage finalAuthPage=$finalAuthPage " +
                    "hasText=${value != null} cookieCount=${capturedCookies.split(';').count { it.contains('=') }}",
            )
            result.complete(ScheduleWebFetchResult(value, finalAuthPage, finalHost))
            runCatching { webView.stopLoading() }
            runCatching { webView.destroy() }
        }

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        webView.settings.userAgentString =
            "Mozilla/5.0 (Linux; Android 17; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        // Cookie 注入策略：
        // - viaCas 模式不注入任何旧课表 Cookie，CAS 登录入口会重新种 Cookie；
        //   旧 Cookie 若带错误 Path 以根路径再种一份，会导致 ehallapp 往返重定向环(-9)。
        // - 非 viaCas 兜底只补缺失 Cookie 名，不覆盖 CookieManager 已有同名 Cookie（尊重其 path/新值）。
        // 不打印 Cookie 名称/值，只记录数量。
        val savedCookie = sessionStore.scheduleCookies().trim()
        var injectedCount = 0
        var skippedCount = 0
        var clearedCount = 0
        var clearNameCount = 0
        if (viaCas) {
            skippedCount = savedCookie.split(';').count { it.trim().let { kv -> kv.indexOf('=') > 0 } }
            // 历史版本曾把保存的课表 Cookie 以根路径/当前页路径重复写入 ehallapp，且正常路径(/jwapp)下
            // 可能残留旧会话 Cookie（如旧 JSESSIONID），CAS 回跳后新会话建立异常/重定向环(-9)。
            // 这里在加载 CAS 登录入口前，枚举 ehallapp 域现有 Cookie 名并清除 ehallapp 域所有可能 Path
            // 的旧副本；只操作课表 host，绝不触碰 authserver 的 CAS SSO Cookie。
            if (cookieHost.isNotBlank()) {
                val cm = CookieManager.getInstance()
                val cookieUrls = buildList {
                    if (ep.baseUrl.trim().isNotBlank()) add(ep.baseUrl.trim())
                    add("http://$cookieHost/")
                    add("https://$cookieHost/")
                    add("http://$cookieHost/jwapp/")
                    add("https://$cookieHost/jwapp/")
                    add("http://$cookieHost/jwapp/sys/wdkbMobile/")
                    add("https://$cookieHost/jwapp/sys/wdkbMobile/")
                    if (defaultStartUrl.isNotBlank() && hostOf(defaultStartUrl) == cookieHost) {
                        add(defaultStartUrl)
                    }
                }.distinct()
                val names = LinkedHashSet<String>()
                fun addNames(raw: String?) {
                    raw.orEmpty().split(';').forEach { part ->
                        val kv = part.trim()
                        val idx = kv.indexOf('=')
                        if (idx > 0) {
                            val name = kv.substring(0, idx).trim()
                            if (name.isNotEmpty()) names.add(name)
                        }
                    }
                }
                cookieUrls.forEach { u -> addNames(runCatching { cm.getCookie(u) }.getOrNull()) }
                savedCookie.split(';').forEach { pair ->
                    val kv = pair.trim()
                    val idx = kv.indexOf('=')
                    if (idx > 0) {
                        val name = kv.substring(0, idx).trim()
                        if (name.isNotEmpty()) names.add(name)
                    }
                }
                val pathTargets = LinkedHashSet<String>().apply {
                    add("/")
                    add("/jwapp")
                    add("/jwapp/")
                    if (defaultStartUrl.isNotBlank() && hostOf(defaultStartUrl) == cookieHost) {
                        val p = runCatching { java.net.URI(defaultStartUrl).path }.getOrNull().orEmpty()
                        if (p.isNotBlank()) {
                            val dir = p.substringBeforeLast('/', "")
                            if (dir.isNotBlank()) {
                                add(dir)
                                add("$dir/")
                            }
                        }
                    }
                }
                val schemeTargets = listOf("http://$cookieHost/jwapp/", "https://$cookieHost/jwapp/")
                names.forEach { name ->
                    pathTargets.forEach { path ->
                        val expired = "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=$path"
                        schemeTargets.forEach { target ->
                            if (runCatching { cm.setCookie(target, expired) }.isSuccess) {
                                clearedCount++
                            }
                        }
                    }
                }
                clearNameCount = names.size
                runCatching { cm.flush() }
                AppLogger.i(
                    TAG,
                    "cookie clear viaCas=$viaCas names=$clearNameCount cleared=$clearedCount",
                )
            }
        } else if (savedCookie.isNotBlank() && cookieHost.isNotBlank()) {
            val cm = CookieManager.getInstance()
            val existingNames = HashSet<String>()
            fun addNames(raw: String?) {
                raw.orEmpty().split(';').forEach { part ->
                    val kv = part.trim()
                    val idx = kv.indexOf('=')
                    if (idx > 0) {
                        val name = kv.substring(0, idx).trim()
                        if (name.isNotEmpty()) existingNames.add(name)
                    }
                }
            }
            addNames(runCatching { cm.getCookie(defaultStartUrl) }.getOrNull())
            if (ep.baseUrl.trim().isNotBlank()) {
                addNames(runCatching { cm.getCookie(ep.baseUrl.trim()) }.getOrNull())
            }
            addNames(runCatching { cm.getCookie("http://$cookieHost/") }.getOrNull())
            addNames(runCatching { cm.getCookie("https://$cookieHost/") }.getOrNull())
            // 只写到课表域（defaultStartUrl / ep.baseUrl），不要写到 CAS host
            val injectUrls = listOf(
                defaultStartUrl.trim().takeIf { it.isNotBlank() },
                ep.baseUrl.trim().takeIf { it.isNotBlank() },
            ).filterNotNull().distinct()
            savedCookie.split(';').forEach { pair ->
                val kv = pair.trim()
                val idx = kv.indexOf('=')
                if (kv.isNotBlank() && idx > 0) {
                    val name = kv.substring(0, idx).trim()
                    if (name.isNotEmpty() && name !in existingNames) {
                        var wrote = false
                        injectUrls.forEach { target ->
                            val ok = runCatching { cm.setCookie(target, kv) }.isSuccess
                            if (ok) wrote = true
                        }
                        if (wrote) injectedCount++ else skippedCount++
                    } else {
                        skippedCount++
                    }
                }
            }
        }
        AppLogger.i(
            TAG,
            "cookie inject viaCas=$viaCas injected=$injectedCount skipped=$skippedCount staleCleared=$clearedCount",
        )

        fun isUsableJson(text: String?): Boolean {
            val s = text.orEmpty().trim()
            if (s.isEmpty()) return false
            if (!s.startsWith("{") && !s.startsWith("[")) return false
            if (runCatching { JSONObject(s) }.isSuccess) return true
            if (s.startsWith("[") && runCatching { org.json.JSONArray(s) }.isSuccess) return true
            return false
        }

        fun retryAfterChallenge(view: WebView?, gen: Int, attemptNo: Int, reason: String) {
            if (finished || gen != fetchGeneration) return
            fetchInFlight = false
            fetchGeneration++
            val reloadGen = fetchGeneration
            AppLogger.i(TAG, "fetch attempt=$attemptNo unusable reason=$reason; schedule reload")
            if (fetchAttempts >= maxFetchAttempts) {
                AppLogger.w(TAG, "fetch attempts exhausted attempts=$fetchAttempts/$maxFetchAttempts")
                finish(null)
                return
            }
            main.postDelayed({
                if (!finished && fetchGeneration == reloadGen) {
                    val cur = view?.url.orEmpty()
                    val curHost = hostOf(cur)
                    val curIsService = curHost.isNotBlank() && (curHost == baseHost || curHost == serviceHost)
                    if (cur.isEmpty() || !curIsService) {
                        AppLogger.w(TAG, "reload skipped host=$curHost")
                        finish(null)
                    } else {
                        AppLogger.i(TAG, "reload after WAF challenge attempt=$attemptNo host=$curHost")
                        view?.reload()
                    }
                }
            }, 700L)
        }

        fun startFetchAttempt(view: WebView?, h: String) {
            if (finished) return
            if (fetchAttempts >= maxFetchAttempts) return
            fetchAttempts++
            fetchInFlight = true
            val gen = ++fetchGeneration
            val attemptNo = fetchAttempts
            AppLogger.i(TAG, "fetch attempt=$attemptNo/$maxFetchAttempts host=$h viaCas=$viaCas")
            val js = """
                (function(){
                  window.__etaSchedDone=false; window.__etaSchedResult=''; window.__etaSchedErr='';
                  fetch(${JSONObject.quote(url)}, {credentials:'include', headers:{'Accept':'application/json, */*','X-Requested-With':'XMLHttpRequest'}})
                    .then(function(r){return r.text();})
                    .then(function(t){window.__etaSchedResult=t; window.__etaSchedDone=true;})
                    .catch(function(e){window.__etaSchedErr=(e&&e.message)||''+e; window.__etaSchedDone=true;});
                })();
            """.trimIndent()
            view?.evaluateJavascript(js, null)
            val startAt = System.currentTimeMillis()
            val attemptTimeout = minOf(timeoutMs.toLong(), 5000L)
            val poll = object : Runnable {
                override fun run() {
                    if (finished || gen != fetchGeneration || !fetchInFlight) return
                    if (System.currentTimeMillis() - startAt > attemptTimeout) {
                        retryAfterChallenge(view, gen, attemptNo, "pollTimeout")
                        return
                    }
                    view?.evaluateJavascript(
                        "(window.__etaSchedDone? JSON.stringify({ok:true,text:window.__etaSchedResult||''}) : JSON.stringify({ok:false}))",
                    ) { raw ->
                        if (finished || gen != fetchGeneration || !fetchInFlight) return@evaluateJavascript
                        val unquoted = runCatching {
                            org.json.JSONTokener(raw).nextValue() as? String ?: ""
                        }.getOrDefault("")
                        val obj = runCatching { JSONObject(unquoted) }.getOrNull()
                        if (obj?.optBoolean("ok") == true) {
                            val text = obj.optString("text")
                            if (isUsableJson(text)) {
                                AppLogger.i(TAG, "fetch attempt=$attemptNo json len=${text.length}")
                                finish(text)
                            } else {
                                retryAfterChallenge(
                                    view,
                                    gen,
                                    attemptNo,
                                    "nonJson len=${text.length} waf=${ScheduleParser.looksLikeWafChallenge(text)}",
                                )
                            }
                        } else {
                            main.postDelayed(this, 200)
                        }
                    }
                }
            }
            main.postDelayed(poll, 150)
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, u: String?, favicon: Bitmap?) {
                val cur = u.orEmpty()
                val h = hostOf(cur)
                if (h.isNotBlank()) finalHost = h
                if (isAuthUrl(cur)) {
                    sawAuthPage = true
                    lastPageIsAuth = true
                    fetchInFlight = false
                    fetchGeneration++
                } else if (h.isNotBlank() && (h == baseHost || h == serviceHost)) {
                    lastPageIsAuth = false
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    val code = error?.errorCode ?: 0
                    if (code != -3) { // 非 ERR_ABORTED/CANCELED
                        AppLogger.w(
                            TAG,
                            "main frame error code=$code host=${hostOf(request.url?.toString().orEmpty())}",
                        )
                        finish(null)
                    }
                }
            }

            override fun onPageFinished(view: WebView?, u: String?) {
                if (finished) return
                val cur = u.orEmpty()
                val h = hostOf(cur)
                if (h.isNotBlank()) finalHost = h
                if (isAuthUrl(cur)) {
                    // 认证页不注入 fetch，等待 CAS 自动 SSO 跳回课表域；
                    // 顺便保存 CAS 域 SSO Cookie（如 CASTGC），供后续静默续期回灌。
                    val casSaved = runCatching { CasSsoCookies.capture(appCtx, sessionStore) }.getOrDefault(0)
                    sawAuthPage = true
                    lastPageIsAuth = true
                    fetchInFlight = false
                    fetchGeneration++
                    AppLogger.i(TAG, "auth page host=$h waiting sso casCaptured=$casSaved")
                    return
                }
                val isServiceHost = h.isNotBlank() && (h == baseHost || h == serviceHost)
                if (isServiceHost) lastPageIsAuth = false
                if (!isServiceHost) return
                // WAF 挑战页会自动 reload 或由 retryAfterChallenge 定时 reload，
                // 每次课表域页面加载完成后都发起新的 fetch attempt，直到拿到可用 JSON 或次数耗尽。
                startFetchAttempt(view, h)
            }
        }

        if (viaCas) {
            // 先把加密保存的 CAS SSO Cookie 回灌到 CookieManager，再走 CAS 登录入口静默换票。
            val restored = runCatching { CasSsoCookies.restore(appCtx, sessionStore) }.getOrDefault(0)
            AppLogger.i(TAG, "cas sso restore count=$restored")
        }
        AppLogger.i(
            TAG,
            "start viaCas=$viaCas host=$startHost apiFile=${url.substringBefore('?').substringAfterLast('/').ifBlank { "api" }}",
        )
        webView.loadUrl(startUrl)
        // CAS SSO 可能包含多跳重定向；WAF 挑战重试需要额外余量，给更宽裕但有限的等待时间
        val guardMs = timeoutMs + 15000L
        val first = withTimeoutOrNull(guardMs) { result.await() }
        if (first == null) finish(null)
        val finalResult = first ?: result.await()
        // viaCas 失败停留在认证页时，CookieManager 中可能是新种下的未认证会话 Cookie，
        // 不能写回覆盖本地已保存的有效课表 Cookie；仅在取数成功或非认证失败时写回。
        if (capturedCookies.isNotBlank() && !(viaCas && finalResult.authPage)) {
            val merged = withContext(Dispatchers.IO) {
                runCatching { sessionStore.mergeCookieHeader(capturedCookies) }.getOrDefault(0)
            }
            AppLogger.i(TAG, "cookie writeback merged=$merged")
        }
        if (!finalResult.authPage) {
            val casCaptured = runCatching { CasSsoCookies.capture(appCtx, sessionStore) }.getOrDefault(0)
            AppLogger.i(TAG, "cas sso capture count=$casCaptured")
        }
        finalResult
    }
}
