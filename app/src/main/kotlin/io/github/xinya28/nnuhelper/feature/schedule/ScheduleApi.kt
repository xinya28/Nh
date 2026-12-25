package io.github.xinya28.nnuhelper.feature.schedule

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import io.github.xinya28.nnuhelper.feature.auth.AuthSessionStore
import io.github.xinya28.nnuhelper.feature.config.ScheduleEndpoint
import io.github.xinya28.nnuhelper.net.DirectHttpClient
import io.github.xinya28.nnuhelper.net.DirectNetwork
import io.github.xinya28.nnuhelper.net.NetworkMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLEncoder

/** 由于会话失效 / 网络失败导致的取数异常。 */
class ScheduleFetchException(
    val sessionExpired: Boolean,
    message: String,
) : Exception(message)

/**
 * ehallapp wdkbMobile 课表接口客户端。
 *
 * 优先直连 GET（带已保存 Cookie，经 [DirectNetwork] 按网络模式选择直连/VPN）；
 * 若直连返回不可解析（可能被网关参数校验拦截），退回到 WebView 内同源 fetch 取数。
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

    /** 直连（经 DirectNetwork 模式）GET 文本；失败返回 null。 */
    private suspend fun requestDirect(ep: ScheduleEndpoint, url: String, timeoutMs: Int): String? {
        val headers = headers(ep)
        // 1) 按网络模式（AUTO 优先非 VPN 直连，失败且 VPN 活跃则回退默认网络）
        runCatching {
            val client = DirectNetwork(appContext).awaitHttpClient(4000, NetworkMode.load(appContext))
            val resp = withContext(Dispatchers.IO) { client.get(url, headers) }
            if (resp.code in 200..299) return resp.body
        }
        // 2) 兜底：系统默认连接（可能是校园 Wi-Fi / VPN）
        runCatching {
            val client = DirectHttpClient(null, timeoutMs, timeoutMs)
            val resp = withContext(Dispatchers.IO) { client.get(url, headers) }
            if (resp.code in 200..299) return resp.body
        }
        return null
    }

    /**
     * 请求一个 wdkb .do 接口，返回解析后的行数据或抛 [ScheduleFetchException]。
     */
    suspend fun fetchRows(
        ep: ScheduleEndpoint,
        path: String,
        params: Map<String, String> = emptyMap(),
        timeoutMs: Int = 10000,
    ): List<org.json.JSONObject> {
        if (path.isBlank()) throw ScheduleFetchException(false, "未配置课表接口路径")
        val url = buildUrl(ep, path, params)
        val direct = requestDirect(ep, url, timeoutMs)
        if (direct != null && !ScheduleParser.looksLikeSessionExpired(direct)) {
            val root = runCatching { org.json.JSONObject(direct) }.getOrNull()
            if (root != null) {
                val key = path.substringAfterLast('/').removeSuffix(".do")
                val block = root.optJSONObject("datas")?.optJSONObject(key)
                val arr = block?.optJSONArray("rows")
                val out = ArrayList<org.json.JSONObject>()
                if (arr != null) {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(it) }
                    return out
                }
            }
        }
        // 直连不可用 / 返回登录页：改用 WebView 同源 fetch 重试一次
        val web = ScheduleWebViewFetcher.fetch(appContext, ep, url, timeoutMs)
        if (web != null) {
            if (ScheduleParser.looksLikeSessionExpired(web)) {
                throw ScheduleFetchException(true, ScheduleSource.MSG_SESSION_EXPIRED)
            }
            val root = runCatching { org.json.JSONObject(web) }.getOrNull()
            if (root != null) {
                val key = path.substringAfterLast('/').removeSuffix(".do")
                val arr = root.optJSONObject("datas")?.optJSONObject(key)?.optJSONArray("rows")
                val out = ArrayList<org.json.JSONObject>()
                if (arr != null) {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(it) }
                    return out
                }
                if (root.optString("code", "") == "0") return out
                throw ScheduleFetchException(false, "课表接口返回异常（code=${root.optString("code")}）")
            }
        }
        if (direct != null && ScheduleParser.looksLikeSessionExpired(direct)) {
            throw ScheduleFetchException(true, ScheduleSource.MSG_SESSION_EXPIRED)
        }
        throw ScheduleFetchException(false, "课表接口请求失败，请检查网络后重试")
    }

    /** 同时返回原始 JSON 文本（供需要读非 rows 字段的场景）。 */
    suspend fun fetchText(
        ep: ScheduleEndpoint,
        path: String,
        params: Map<String, String> = emptyMap(),
        timeoutMs: Int = 10000,
    ): String {
        if (path.isBlank()) throw ScheduleFetchException(false, "未配置课表接口路径")
        val url = buildUrl(ep, path, params)
        val direct = requestDirect(ep, url, timeoutMs)
        if (direct != null && !ScheduleParser.looksLikeSessionExpired(direct)) return direct
        val web = ScheduleWebViewFetcher.fetch(appContext, ep, url, timeoutMs)
        if (web != null) {
            if (ScheduleParser.looksLikeSessionExpired(web)) {
                throw ScheduleFetchException(true, ScheduleSource.MSG_SESSION_EXPIRED)
            }
            return web
        }
        if (direct != null) throw ScheduleFetchException(true, ScheduleSource.MSG_SESSION_EXPIRED)
        throw ScheduleFetchException(false, "课表接口请求失败，请检查网络后重试")
    }
}

/**
 * B 方案：在后台 WebView 中打开 ehallapp 课表 H5，再用同源 fetch 取接口 JSON
 * （自动携带 WebView Cookie，等价浏览器内请求，绕过直连可能遇到的参数/签名校验）。
 */
object ScheduleWebViewFetcher {
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun fetch(
        context: Context,
        ep: ScheduleEndpoint,
        url: String,
        timeoutMs: Int = 10000,
    ): String? = withContext(Dispatchers.Main) {
        val result = CompletableDeferred<String?>()
        val main = Handler(Looper.getMainLooper())
        val webView = WebView(context)
        var finished = false
        fun finish(value: String?) {
            if (finished) return
            finished = true
            result.complete(value)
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
        val savedCookie = AuthSessionStore(context).scheduleCookies().trim()
        if (savedCookie.isNotBlank()) {
            val host = runCatching { Uri.parse(ep.baseUrl).host }.getOrNull().orEmpty()
            if (host.isNotBlank()) {
                savedCookie.split(';').forEach { pair ->
                    val kv = pair.trim()
                    if (kv.isNotBlank()) runCatching { CookieManager.getInstance().setCookie(ep.baseUrl, kv) }
                }
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, u: String?, favicon: Bitmap?) = Unit
            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) finish(null)
            }

            override fun onPageFinished(view: WebView?, u: String?) {
                val js = """
                    (function(){
                      fetch(${org.json.JSONObject.quote(url)}, {credentials:'include', headers:{'Accept':'application/json, */*','X-Requested-With':'XMLHttpRequest'}})
                        .then(function(r){return r.text();})
                        .then(function(t){window.__etaSchedResult=t; window.__etaSchedDone=true;})
                        .catch(function(e){window.__etaSchedErr=(e&&e.message)||''+e; window.__etaSchedDone=true;});
                    })();
                """.trimIndent()
                view?.evaluateJavascript(js, null)
                val startAt = System.currentTimeMillis()
                val poll = object : Runnable {
                    override fun run() {
                        if (finished) return
                        if (System.currentTimeMillis() - startAt > timeoutMs) {
                            finish(null)
                            return
                        }
                        view?.evaluateJavascript(
                            "(window.__etaSchedDone? JSON.stringify({ok:true,text:window.__etaSchedResult||''}) : JSON.stringify({ok:false}))"
                        ) { raw ->
                            if (finished) return@evaluateJavascript
                            val unquoted = runCatching {
                                org.json.JSONTokener(raw).nextValue() as? String ?: ""
                            }.getOrDefault("")
                            val obj = runCatching { org.json.JSONObject(unquoted) }.getOrNull()
                            if (obj?.optBoolean("ok") == true) {
                                finish(obj.optString("text"))
                            } else {
                                main.postDelayed(this, 200)
                            }
                        }
                    }
                }
                main.postDelayed(poll, 150)
            }
        }
        val startUrl = ep.serviceUrl.trim().ifBlank {
            ep.baseUrl.trim().trimEnd('/') + "/jwapp/sys/wdkbMobile/*default/index.do"
        }
        webView.loadUrl(startUrl)
        val out = withTimeoutOrNull(timeoutMs + 8000L) { result.await() }
        finish(null)
        out
    }
}
