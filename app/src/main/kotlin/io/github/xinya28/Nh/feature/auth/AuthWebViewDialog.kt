package io.github.xinya28.Nh.feature.auth

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.debug.AppLogger as Log
import android.view.WindowManager
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.http.SslError
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.component.DialogBackHandler
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton as IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class AuthWebMode { Card, Schedule, Combined }

data class AuthWebResult(
    val etToken: String = "",
    val accNum: String = "",
    val epid: String = "",
    val cookies: String = "",
)

private const val TAG = "AuthWebView"

/** 日志脱敏：去掉 URL 的 query 与 fragment，避免把 ticket / token / 学号等写进 logcat。 */
private fun sanitizeUrl(url: String?): String {
    val raw = url.orEmpty()
    val cut = raw.indexOfFirst { it == '?' || it == '#' }
    return if (cut >= 0) raw.substring(0, cut) + "?…" else raw
}

/**
 * 修复多因子认证页 CSS：页面根节点高度塌陷（html/body 仅 44px、主容器高度 0 导致白屏），
 * 通过 <style> + 内联 style 强制撑开容器并显示。可重复执行（幂等）。
 */
private const val LAYOUT_FIX_JS = """
(function(){try{
/* 仅针对多因子认证页（含 .mobile-page-content-box）；普通登录页依赖 html/body height:100%，绝不能改 */
window.__layoutFixOk=(window.__layoutFixOk||0)+1;
window.__layoutFixStart=Date.now();
var css='.mobile-page-center-box{height:auto!important;min-height:430px!important;max-height:none!important;overflow:visible!important}'+
'.mobile-page-content-box{height:430px!important;min-height:430px!important;max-height:none!important;overflow:visible!important}';
function force(el,props){if(!el)return;for(var k in props){el.style.setProperty(k,props[k],'important');}}
function apply(){
  var cbs=document.querySelectorAll('.mobile-page-content-box');
  if(!cbs.length){window.__layoutFixState='no-target';return -1;}
  var s=document.getElementById('__layout_fix');
  if(!s){s=document.createElement('style');s.id='__layout_fix';(document.documentElement||document).appendChild(s);}
  if(s.textContent!==css){s.textContent=css;}
  force(document.documentElement,{height:'auto','min-height':'100%','max-height':'none',overflow:'visible',visibility:'visible',opacity:'1'});
  force(document.body,{height:'auto','min-height':'100%','max-height':'none',overflow:'visible',visibility:'visible',opacity:'1'});
  var c=document.querySelector('.mobile-page-center-box');
  force(c,{height:'auto','min-height':'430px','max-height':'none',overflow:'visible'});
  for(var i=0;i<cbs.length;i++){
    var e=cbs[i];
    e.style.cssText='height:430px !important;min-height:430px !important;max-height:none !important;overflow:visible !important;';
    force(e,{height:'430px','min-height':'430px','max-height':'none',overflow:'visible'});
  }
  return cbs[0].offsetHeight;
}
function tick(){
  var h=apply();
  window.__layoutFixLastH=h;
  if(h>=400){window.__layoutFixState='ok';if(window.__layoutFixTimer){clearInterval(window.__layoutFixTimer);window.__layoutFixTimer=0;}return;}
  if(Date.now()-window.__layoutFixStart>12000){
    window.__layoutFixState='timeout';
    if(window.__layoutFixTimer){clearInterval(window.__layoutFixTimer);window.__layoutFixTimer=0;}
  }
}
window.__layoutFixApply=apply;
tick();
if(window.__layoutFixLastH<400 && !window.__layoutFixTimer){
  window.__layoutFixTimer=setInterval(tick,400);
}
}catch(e){window.__layoutFixErr=(e&&e.message)||(''+e);}})()
""".trimIndent()

/**
 * 学校登录页删掉了「记住我」复选框，导致 CAS TGT 只是 session Cookie；
 * 登录前向密码登录表单注入 rememberMe=true 与 rmShown=1 隐藏字段（Wisedu CAS 勾选记住我后 POST 这两个字段），
 * 获得 7 天持久 SSO。幂等、try/catch 包裹，只对 auth 页注入。
 */
private const val REMEMBER_ME_JS = """
(function(){try{
var forms=(document.querySelectorAll('form#pwdFromId,input[name="username"],input[name="passwordText"]'));
var seen=[];
for(var i=0;i<forms.length;i++){
  var el=forms[i];
  var f=(el.tagName==='FORM')?el:(el.form||el.closest('form'));
  if(!f||seen.indexOf(f)>=0)continue;
  seen.push(f);
  var hasUser=f.querySelector('input[name="username"]')||f.id==='pwdFromId';
  if(!hasUser)continue;
  if(!f.querySelector('input[name="rememberMe"]')){
    var r=document.createElement('input');
    r.type='hidden';r.name='rememberMe';r.value='true';r.id='nhRememberMe';
    f.appendChild(r);
  }
  if(!f.querySelector('input[name="rmShown"]')){
    var s=document.createElement('input');
    s.type='hidden';s.name='rmShown';s.value='1';s.id='nhRmShown';
    f.appendChild(s);
  }
}
window.__nhRememberMeDone=(window.__nhRememberMeDone||0)+1;
}catch(e){}})()
""".trimIndent()

/** 在系统浏览器（默认浏览器 / Chrome Custom Tabs）打开统一身份认证登录页。 */
private fun openInBrowser(context: Context, url: String): Boolean = runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
}.getOrDefault(false)

/** 去除 WebView 默认 UA 中的 "; wv" 标记，避免登录页误判为内嵌浏览器而拒绝人机验证。 */
private fun standardUserAgent(context: Context, configured: String): String {
    val raw = configured.trim().ifBlank {
        runCatching { WebSettings.getDefaultUserAgent(context) }.getOrDefault("").ifBlank {
            "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
    }
    val ua = raw.replace(Regex(";\\s*wv\\b"), "").replace(Regex("Version/\\d+(\\.\\d+)*\\s*"), "")
    return ua
}

private fun hostOf(url: String): String = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")

/**
 * 清洗从 Cookie / localStorage 抓到的 etToken、AccNum、Epid：
 * 去掉首尾空白与成对引号（JSON 字符串或 Cookie 带引号场景），并尝试一次 URL decode。
 * 保留字面 '+'（先用 %2B 占位，避免 decode 把 '+' 当空格）。
 */
private fun sanitizeWebValue(raw: String?): String {
    var v = raw.orEmpty().trim()
    if (v.equals("null", ignoreCase = true) || v.equals("undefined", ignoreCase = true)) return ""
    fun stripQuotes(input: String): String {
        var s = input.trim()
        if (s.length >= 2 &&
            ((s.startsWith("\"") && s.endsWith("\"")) || (s.startsWith("'") && s.endsWith("'")))
        ) {
            s = s.substring(1, s.length - 1).trim()
        }
        return s
    }
    v = stripQuotes(v)
    if (v.contains('%')) {
        val decoded = runCatching {
            java.net.URLDecoder.decode(v.replace("+", "%2B"), "UTF-8")
        }.getOrNull()
        if (decoded != null) v = stripQuotes(decoded)
    }
    return v
}
@Suppress("DEPRECATION")
private fun applySecureWebSettings(webView: WebView, userAgent: String) {
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        allowFileAccessFromFileURLs = false
        allowUniversalAccessFromFileURLs = false
        setSupportMultipleWindows(false)
        javaScriptCanOpenWindowsAutomatically = false
        useWideViewPort = true
        loadWithOverviewMode = true
        builtInZoomControls = true
        displayZoomControls = false
        // 学校认证页可能包含 HTTP 资源；兼容模式会拦截不安全的主动混合内容，同时避免直接破坏登录。
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        mediaPlaybackRequiresUserGesture = false
        if (userAgent.isNotBlank()) userAgentString = userAgent
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = true
        }
    }
}

private fun configurePopupWebView(main: WebView, popup: WebView, onForward: (String) -> Unit) {
    applySecureWebSettings(popup, main.settings.userAgentString.orEmpty())
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(popup, true)
    popup.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(pv: WebView, request: WebResourceRequest): Boolean {
            return handle(pv, request.url.toString())
        }

        @Deprecated("Deprecated in Java")
        override fun shouldOverrideUrlLoading(pv: WebView, url: String): Boolean = handle(pv, url)

        private fun handle(pv: WebView, url: String): Boolean {
            val scheme = runCatching { Uri.parse(url).scheme }.getOrNull()?.lowercase()
            val allowed = scheme == "http" || scheme == "https" || scheme == "about"
            if (allowed) {
                onForward(url)
            }
            pv.destroy()
            return true
        }

        override fun onReceivedSslError(v: WebView, handler: SslErrorHandler, error: SslError) {
            handler.cancel()
            v.destroy()
        }
    }
}


/**
 * 统一身份认证登录入口（加载学校真实身份认证页，不提供自绘账号密码表单）。
 *
 * - Schedule：用系统浏览器 / Custom Tabs 打开统一身份认证地址，本机回环回调接收 CAS ticket。
 * - Card：全屏 Miuix 弹窗内 WebView 加载学校真实认证页（含多因子认证：短信 / APP 确认），
 *   进入校园卡业务域后从 localStorage / Cookie 抓取 etToken + AccNum，回调 loginWithWebToken。
 */
/**
 * 统一认证登录统一入口：未读过登录说明时先展示前置说明弹窗，确认写入已读后立即进入 WebView；
 * 已读（OOBE 读完勾选或应用内确认过）则直接进入 WebView。
 */
@Composable
fun UnifiedAuthWebViewDialog(
    mode: AuthWebMode,
    onResult: (AuthWebResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var noticeRead by remember {
        mutableStateOf(AuthLoginNoticeStore.isRead(context))
    }
    if (!noticeRead) {
        AuthLoginNoticeDialog(
            onConfirm = {
                AuthLoginNoticeStore.markRead(context)
                noticeRead = true
            },
            onDismiss = onDismiss,
        )
        return
    }
    UnifiedAuthWebViewDialogImpl(
        mode = mode,
        onResult = onResult,
        onDismiss = onDismiss,
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun UnifiedAuthWebViewDialogImpl(
    mode: AuthWebMode,
    onResult: (AuthWebResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val endpoints = remember { AuthConfig.resolve(context) }
    val configured = endpoints.authLoginUrl.isNotBlank()
    val scope = rememberCoroutineScope()
    val authSessionStore = remember { AuthSessionStore(context.applicationContext) }

    var status by remember {
        mutableStateOf(
            if (!configured) UnifiedAuth.MSG_NOT_CONFIGURED
            else AppStrings.get(R.string.auth_status_loading_unified)
        )
    }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var completed by remember { mutableStateOf(false) }
    var pageTitle by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf("") }
    var progress by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var showInput by remember { mutableStateOf(false) }

    // 校园卡完成判定域：SSO2H5 入口域（如 202.119.107.126）与一卡通业务域（apppay.njnu.edu.cn）都接受。
    val cardHosts = remember {
        listOf(
            endpoints.cardServiceUrl,
            endpoints.cardBaseUrl,
            "http://202.119.107.126/",
            "http://apppay.njnu.edu.cn:81/",
        ).map { hostOf(it).lowercase().removePrefix("www.") }
            .filter { it.isNotBlank() && !it.contains("authserver") }
            .distinct()
    }
    val cardServiceHost = remember {
        hostOf(endpoints.cardServiceUrl).lowercase().removePrefix("www.")
    }
    // SSO 回跳 SSO2H5 后，若当前页面拿不到 etToken，再导航一次一卡通 H5 首页尝试 cookie 免登。
    val cardFollowUrl = remember {
        val base = endpoints.cardBaseUrl.trim()
        when {
            base.contains("easytong_app") ->
                base.replace("easytong_app", "easytong_webapp").let { if (it.endsWith("/")) it else "$it/" }
            else -> "http://apppay.njnu.edu.cn:81/easytong_webapp/"
        }
    }
    val cardFollowTried = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val cardConfigured = endpoints.cardServiceUrl.isNotBlank()
    val scheduleConfigured = endpoints.scheduleServiceUrl.isNotBlank()
    val cardLoginUrl = remember { UnifiedAuth.cardLoginUrl(context) }
    val scheduleLoginUrl = remember { UnifiedAuth.scheduleLoginUrl(context) }
    val initialUrl = remember(mode, cardConfigured, scheduleConfigured) {
        when {
            !configured -> ""
            mode == AuthWebMode.Card -> cardLoginUrl
            mode == AuthWebMode.Schedule -> scheduleLoginUrl
            else -> when {
                cardConfigured -> cardLoginUrl
                scheduleConfigured -> scheduleLoginUrl
                else -> cardLoginUrl
            }
        }
    }
    var combinedStage by remember(mode, cardConfigured, scheduleConfigured) {
        mutableStateOf(if (mode == AuthWebMode.Combined && !cardConfigured && scheduleConfigured) 1 else 0)
    }
    var combinedCardResult by remember { mutableStateOf<AuthWebResult?>(null) }
    var combinedScheduleStartedAt by remember { mutableStateOf(0L) }
    var cardTokenMissingShown by remember { mutableStateOf(false) }
    val scheduleHost = remember {
        hostOf(endpoints.scheduleServiceUrl).ifBlank { hostOf(initialUrl) }.lowercase().removePrefix("www.")
    }
    val scheduleCookieUrl = remember {
        val u = endpoints.scheduleServiceUrl.trim().ifBlank { initialUrl }
        val scheme = if (u.startsWith("https://")) "https" else "http"
        "$scheme://$scheduleHost"
    }

    val probeScript = remember(mode) {
        """
        (function(){
          try{
            var out={href:location.href,host:location.hostname,title:document.title,ready:document.readyState,
              bodyText:(document.body?document.body.innerText:'').slice(0,300),
              bodyChildren:(document.body?document.body.children.length:0),
              vue:(typeof Vue),ls:{}};
            var keys=['etToken','AccNum','Epid'];
            for(var i=0;i<keys.length;i++){
              try{ var k=keys[i]; out.ls[k]=(localStorage.getItem(k)||sessionStorage.getItem(k)||''); }catch(e){}
            }
            var c=document.cookie||'';
            var m=c.match(/(?:^|;\s*)etToken=([^;]*)/);
            try{out.cookieToken=m?decodeURIComponent(m[1]):'';}catch(e){out.cookieToken=m?m[1]:'';}
            try{
              var html=document.documentElement,body=document.body;
              var ch=html?getComputedStyle(html):null, cb=body?getComputedStyle(body):null;
              out.htmlStyle=html?{h:html.offsetHeight,disp:ch.display,vis:ch.visibility,op:ch.opacity}:null;
              out.bodyStyle=body?{h:body.offsetHeight,disp:cb.display,vis:cb.visibility,op:cb.opacity}:null;
              var c=document.querySelector('.mobile-page-center-box');out.centerH=c?c.offsetHeight:0;
              var wb=document.querySelector('.mobile-page-white-box');out.white=wb?{w:wb.offsetWidth,h:wb.offsetHeight,r:wb.getBoundingClientRect().top,pos:getComputedStyle(wb).position,disp:getComputedStyle(wb).display,vis:getComputedStyle(wb).visibility}:null;
              var cbx=document.querySelector('.mobile-page-content-box');
              out.layout={cbH:cbx?cbx.offsetHeight:0,cbOv:cbx?getComputedStyle(cbx).overflow:'',hasBox:document.querySelectorAll('.mobile-page-content-box').length,state:window.__layoutFixState||'',ok:window.__layoutFixOk||0,err:window.__layoutFixErr||''};
            }catch(e){}
            return JSON.stringify(out);
          }catch(e){return '';}
        })()
        """.trimIndent()
    }

    fun applyLayoutFix(wv: WebView) {
        wv.evaluateJavascript(LAYOUT_FIX_JS, null)
    }

    fun cardCookie(): String {
        val cm = CookieManager.getInstance()
        return cardHosts.joinToString("; ") { h ->
            val c = runCatching { cm.getCookie("http://$h/") }.getOrNull().orEmpty()
            val secure = runCatching { cm.getCookie("https://$h/") }.getOrNull().orEmpty()
            listOf(c, secure).filter { it.isNotBlank() }.joinToString("; ")
        }.split("; ").map { it.trim() }.filter { it.contains("=") }.distinct().joinToString("; ")
    }

    fun makeWebViewResult(href: String, token: String, acc: String, ep: String): AuthWebResult? {
        val host = hostOf(href).lowercase().removePrefix("www.")
        if (host.isBlank() || host.contains("authserver") || href.contains("authserver")) return null
        val inBusiness = cardHosts.any { h -> h.isNotBlank() && (host == h || host.endsWith(".$h")) }
        if (!inBusiness) return null
        val cookie = cardCookie()
        val cookieToken = sanitizeWebValue(
            Regex("(?:^|;\\s*)etToken=([^;]+)", RegexOption.IGNORE_CASE)
                .find(cookie)?.groupValues?.getOrNull(1).orEmpty()
        )
        val cookieAcc = sanitizeWebValue(
            Regex("(?:^|;\\s*)AccNum=([^;]+)", RegexOption.IGNORE_CASE)
                .find(cookie)?.groupValues?.getOrNull(1).orEmpty()
        )
        val finalToken = sanitizeWebValue(token).ifBlank { cookieToken }
        val finalAcc = sanitizeWebValue(acc).ifBlank { cookieAcc }
        if (finalToken.isBlank()) return null
        return AuthWebResult(
            etToken = finalToken,
            accNum = finalAcc,
            epid = sanitizeWebValue(ep),
            cookies = cookie,
        )
    }

    fun maybeFollowCardH5(v: WebView, url: String) {
        if (completed) return
        if (mode != AuthWebMode.Card && !(mode == AuthWebMode.Combined && combinedStage == 0)) return
        val host = hostOf(url).lowercase().removePrefix("www.")
        if (host.isBlank() || host.contains("authserver") || url.contains("authserver")) return
        // 仅在 SSO 回跳到 SSO2H5 入口域（非一卡通业务域）时，补跳一次一卡通 H5 首页。
        if (cardServiceHost.isBlank() || host != cardServiceHost) return
        val alreadyBiz = cardHosts.any { h -> h != cardServiceHost && (host == h || host.endsWith(".$h")) }
        if (alreadyBiz) return
        v.postDelayed({
            if (completed) return@postDelayed
            // 合并登录已进入课表阶段（或已完成校园卡阶段）时不要再补跳校园卡 H5。
            if (mode == AuthWebMode.Combined && combinedStage != 0) return@postDelayed
            if (currentUrl.contains("authserver")) return@postDelayed
            if (cardFollowTried.compareAndSet(false, true)) {
                Log.i(TAG, "card sso landed on ${sanitizeUrl(url)}, follow ${sanitizeUrl(cardFollowUrl)}")
                v.loadUrl(cardFollowUrl)
            }
        }, 2000L)
    }

    fun completeCombined(card: AuthWebResult?, cookie: String) {
        if (completed) return
        // 已配置校园卡但未拿到 etToken：绝不静默当成成功跳过校园卡登录。
        if (cardConfigured && card?.etToken.isNullOrBlank()) {
            if (!cardTokenMissingShown) {
                cardTokenMissingShown = true
                val msg = AppStrings.get(R.string.auth_status_card_token_missing)
                loadError = msg
                status = msg
                loading = false
            }
            return
        }
        completed = true
        status = AppStrings.get(
            if (cookie.isNotBlank()) R.string.auth_status_schedule_session_ok
            else R.string.auth_status_card_session_ok
        )
        onResult(
            AuthWebResult(
                etToken = card?.etToken.orEmpty(),
                accNum = card?.accNum.orEmpty(),
                epid = card?.epid.orEmpty(),
                cookies = cookie,
            )
        )
    }

    fun finishScheduleIfReady(href: String, wv: WebView) {
        if (completed) return
        if (mode != AuthWebMode.Schedule && !(mode == AuthWebMode.Combined && combinedStage == 1)) return
        val host = hostOf(href).lowercase().removePrefix("www.")
        if (scheduleHost.isBlank() || host != scheduleHost) return
        if (host.contains("authserver") || href.contains("authserver")) return
        // 课表域已通过 CAS SSO 换票成功：先持久化 CAS 域 SSO Cookie（如 CASTGC），供后续静默续期。
        val casCaptured = runCatching { CasSsoCookies.capture(context.applicationContext, authSessionStore) }.getOrDefault(0)
        Log.i(TAG, "cas sso cookies captured after login count=$casCaptured")
        val cm = CookieManager.getInstance()
        val serviceUrl = endpoints.scheduleServiceUrl.trim().ifBlank { scheduleCookieUrl }
        val merged = LinkedHashMap<String, String>()
        fun addCookies(raw: String?) {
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
        // 优先完整 serviceUrl（匹配 jwapp path 的会话 Cookie），再补根路径的其它名字。
        addCookies(runCatching { cm.getCookie(serviceUrl) }.getOrNull())
        addCookies(runCatching { cm.getCookie("http://$scheduleHost/") }.getOrNull())
        addCookies(runCatching { cm.getCookie("https://$scheduleHost/") }.getOrNull())
        runCatching { cm.flush() }
        if (merged.isEmpty()) return
        val cookie = merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
        Log.i(TAG, "schedule cookies ready count=${merged.size}")
        if (mode == AuthWebMode.Combined) {
            completeCombined(combinedCardResult, cookie)
        } else {
            completed = true
            status = AppStrings.get(R.string.auth_status_schedule_session_ok)
            onResult(AuthWebResult(cookies = cookie))
        }
    }


    fun runProbe(wv: WebView) {
        if (completed) return
        if (mode == AuthWebMode.Combined && combinedStage != 0) return
        wv.evaluateJavascript(probeScript) { raw ->
            val text = runCatching { JSONTokener(raw).nextValue() as? String ?: "" }.getOrDefault("")
            if (text.isBlank()) return@evaluateJavascript
            runCatching {
                val o = JSONObject(text)
                val href = o.optString("href")
                val ls = o.optJSONObject("ls")
                val token = sanitizeWebValue(o.optString("cookieToken")).ifBlank {
                    sanitizeWebValue(ls?.optString("etToken"))
                }
                val acc = sanitizeWebValue(ls?.optString("AccNum"))
                val ep = sanitizeWebValue(ls?.optString("Epid"))
                val result = makeWebViewResult(href, token, acc, ep) ?: return@runCatching
                if (mode == AuthWebMode.Combined) {
                    if (completed || combinedStage != 0) return@runCatching
                    combinedCardResult = result
                    if (scheduleConfigured) {
                        combinedStage = 1
                        combinedScheduleStartedAt = System.currentTimeMillis()
                        status = AppStrings.get(R.string.auth_status_loading)
                        val casCaptured = runCatching { CasSsoCookies.capture(context.applicationContext, authSessionStore) }.getOrDefault(0)
                        Log.i(TAG, "cas sso cookies captured after card count=$casCaptured")
                        runCatching { CasSsoCookies.restore(context.applicationContext, authSessionStore) }
                        webView?.loadUrl(scheduleLoginUrl)
                    } else {
                        completeCombined(result, "")
                    }
                } else {
                    completed = true
                    status = AppStrings.get(R.string.auth_status_card_session_ok)
                    onResult(result)
                }
            }
        }
    }

    fun showError(message: String) {
        loadError = message
        status = message
        loading = false
    }

    DisposableEffect(mode) {
        onDispose {
            webView?.destroy()
            webView = null
        }
    }

    // Card：轮询抓取 etToken / AccNum / Epid；Schedule：轮询确认已回到 ehallapp 域并抓 Cookie
    LaunchedEffect(webView, mode, configured) {
        if (!configured) return@LaunchedEffect
        while (!completed) {
            delay(if (mode == AuthWebMode.Card) 1200 else 800)
            webView?.let { wv ->
                withContext(Dispatchers.Main) {
                    when {
                        mode == AuthWebMode.Card -> runProbe(wv)
                        mode == AuthWebMode.Schedule -> finishScheduleIfReady(currentUrl, wv)
                        else -> {
                            if (combinedStage == 0) {
                                runProbe(wv)
                            } else {
                                finishScheduleIfReady(currentUrl, wv)
                                if (!completed && combinedCardResult != null &&
                                    combinedScheduleStartedAt > 0L &&
                                    System.currentTimeMillis() - combinedScheduleStartedAt > 15000L
                                ) {
                                    completeCombined(combinedCardResult, "")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        onDispose {}
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // 平台 Dialog 独立窗口返回兜底（与 onDismissRequest 等价，兼容预测性返回开启时的返回路由）。
        DialogBackHandler { onDismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 极简顶栏：关闭 + 标题 + 刷新 + 外部浏览器
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = AppSymbol.Back,
                            contentDescription = stringResource(R.string.auth_action_close),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = if (pageTitle.isNotBlank() && pageTitle != "about:blank") pageTitle else stringResource(R.string.auth_title_unified),
                        fontSize = 17.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    )
                    IconButton(onClick = {
                        if (!configured) return@IconButton
                        loadError = null
                        val wv = webView ?: return@IconButton
                        if (currentUrl.startsWith("http")) wv.reload() else wv.loadUrl(initialUrl)
                    }) {
                        Icon(
                            imageVector = AppSymbol.Refresh,
                            contentDescription = stringResource(R.string.auth_action_refresh),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    TextButton(
                        text = stringResource(R.string.auth_action_browser),
                        onClick = {
                            val u = currentUrl.ifBlank { initialUrl }
                            if (u.isNotBlank()) openInBrowser(context, u)
                        },
                    )
                }

                if (configured) {
                    // 顶部进度条
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(MiuixTheme.colorScheme.surfaceVariant),
                    ) {
                        val p = (progress.coerceIn(0, 100)) / 100f
                        if (p > 0f && p < 1f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(p)
                                    .fillMaxHeight()
                                    .background(MiuixTheme.colorScheme.primary),
                            )
                        }
                    }
                }

                if (!configured) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = UnifiedAuth.MSG_NOT_CONFIGURED,
                            fontSize = 15.sp,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                val appCtx = ctx.applicationContext
                                if (BuildConfig.DEBUG) {
                                    WebView.setWebContentsDebuggingEnabled(true)
                                }
                                WebView(appCtx).apply {
                                    applySecureWebSettings(this, standardUserAgent(appCtx, endpoints.userAgent))
                                    settings.setSupportMultipleWindows(true)
                                    settings.javaScriptCanOpenWindowsAutomatically = true
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    setBackgroundColor(android.graphics.Color.WHITE)
                                    requestFocus()

                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            v: WebView,
                                            request: WebResourceRequest,
                                        ): Boolean {
                                            val u = request.url.toString()
                                            return handleUrl(u)
                                        }

                                        @Deprecated("Deprecated in Java")
                                        override fun shouldOverrideUrlLoading(v: WebView, url: String): Boolean {
                                            return handleUrl(url)
                                        }

                                        fun handleUrl(u: String): Boolean {
                                            val scheme = runCatching { Uri.parse(u).scheme }.getOrNull()?.lowercase()
                                            if (scheme == "http" || scheme == "https" || scheme == "about") {
                                                return false
                                            }
                                            // intent:// / alipays:// 等交给外部应用
                                            return openInBrowser(appCtx, u)
                                        }

                                        override fun onPageStarted(v: WebView, url: String?, favicon: Bitmap?) {
                                            super.onPageStarted(v, url, favicon)
                                            currentUrl = url.orEmpty()
                                            loading = true
                                            loadError = null
                                            status = when {
                                                url?.contains("authserver") == true -> AppStrings.get(R.string.auth_status_complete_unified)
                                                else -> AppStrings.get(R.string.auth_status_loading)
                                            }
                                            Log.i(TAG, "onPageStarted ${sanitizeUrl(url)}")
                                            applyLayoutFix(v)
                                        }

                                        override fun onPageCommitVisible(v: WebView, url: String?) {
                                            super.onPageCommitVisible(v, url)
                                            Log.i(TAG, "onPageCommitVisible ${sanitizeUrl(url)}")
                                            applyLayoutFix(v)
                                        }

                                        override fun onPageFinished(v: WebView, url: String?) {
                                            super.onPageFinished(v, url)
                                            currentUrl = url.orEmpty()
                                            loading = false
                                            progress = 100
                                            Log.i(TAG, "onPageFinished ${sanitizeUrl(url)}")
                                            applyLayoutFix(v)
                                            if (CasSsoCookies.isAuthUrl(appCtx, url.orEmpty())) {
                                                // 统一认证 CAS 域页面加载完成后，及时持久化新种下的 SSO Cookie（如 CASTGC）。
                                                val saved = runCatching { CasSsoCookies.capture(appCtx, authSessionStore) }.getOrDefault(0)
                                                Log.i(TAG, "cas sso cookies captured count=$saved")
                                                // 登录页自动注入 rememberMe=true / rmShown=1，让 CAS 种下 7 天持久 SSO Cookie。
                                                v.evaluateJavascript(REMEMBER_ME_JS, null)
                                            }
                                            for (delayMs in longArrayOf(300L, 1000L, 2500L)) {
                                                v.postDelayed({ applyLayoutFix(v) }, delayMs)
                                            }
                                            if (mode == AuthWebMode.Schedule ||
                                                (mode == AuthWebMode.Combined && combinedStage == 1)
                                            ) {
                                                finishScheduleIfReady(url.orEmpty(), v)
                                            } else {
                                                runProbe(v)
                                                maybeFollowCardH5(v, url.orEmpty())
                                            }
                                        }

                                        override fun onReceivedError(
                                            v: WebView,
                                            request: WebResourceRequest,
                                            error: WebResourceError,
                                        ) {
                                            super.onReceivedError(v, request, error)
                                            if (request.isForMainFrame) {
                                                val desc = error.description?.toString().orEmpty()
                                                Log.w(TAG, "onReceivedError ${sanitizeUrl(request.url.toString())} $desc")
                                                showError(AppStrings.get(R.string.auth_error_load_failed, desc.ifBlank { AppStrings.get(R.string.auth_error_network) }))
                                            }
                                        }

                                        override fun onReceivedSslError(
                                            v: WebView,
                                            handler: SslErrorHandler,
                                            error: SslError,
                                        ) {
                                            Log.w(TAG, "onReceivedSslError ${sanitizeUrl(error.url)} ${error.primaryError}")
                                            handler.cancel()
                                            showError(AppStrings.get(R.string.auth_error_ssl))
                                        }
                                    }

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                                            // 页面 console 可能输出账号/密码/token，只记录级别与脱敏来源，不记录正文。
                                            Log.w(
                                                TAG,
                                                "console[${msg.messageLevel()}] ${sanitizeUrl(msg.sourceId())}:${msg.lineNumber()}",
                                            )
                                            return true
                                        }

                                        override fun onProgressChanged(v: WebView?, newProgress: Int) {
                                            super.onProgressChanged(v, newProgress)
                                            progress = newProgress
                                        }

                                        override fun onReceivedTitle(v: WebView?, title: String?) {
                                            super.onReceivedTitle(v, title)
                                            pageTitle = title.orEmpty()
                                        }

                                        override fun onJsAlert(
                                            v: WebView?,
                                            url: String?,
                                            message: String?,
                                            result: android.webkit.JsResult?,
                                        ): Boolean {
                                            Log.i(TAG, "jsAlert url=${sanitizeUrl(url)}")
                                            return false
                                        }

                                        override fun onJsConfirm(
                                            v: WebView?,
                                            url: String?,
                                            message: String?,
                                            result: android.webkit.JsResult?,
                                        ): Boolean {
                                            Log.i(TAG, "jsConfirm url=${sanitizeUrl(url)}")
                                            return false
                                        }

                                        override fun onCreateWindow(
                                            v: WebView?,
                                            isDialog: Boolean,
                                            isUserGesture: Boolean,
                                            resultMsg: Message?,
                                        ): Boolean {
                                            val main = v ?: return false
                                            val popup = WebView(main.context.applicationContext)
                                            configurePopupWebView(main, popup) { url -> main.loadUrl(url) }
                                            val transport = resultMsg?.obj as? WebView.WebViewTransport
                                            if (transport != null) {
                                                transport.webView = popup
                                                resultMsg.sendToTarget()
                                                return true
                                            }
                                            popup.destroy()
                                            return false
                                        }
                                    }

                                    // 先把加密保存的 CAS SSO Cookie 回灌到 CookieManager，进程重启 / 会话 Cookie 丢失后仍可免登。
                                    val restoredCas = runCatching { CasSsoCookies.restore(appCtx, authSessionStore) }.getOrDefault(0)
                                    Log.i(TAG, "cas sso cookies restored count=$restoredCas")
                                    loadUrl(initialUrl)
                                    webView = this
                                }
                            },
                        )

                        if (loading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xCCFFFFFF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = status.ifBlank { stringResource(R.string.auth_status_loading) },
                                    fontSize = 14.sp,
                                    color = Color(0xFF333333),
                                )
                            }
                        }

                        loadError?.let { err ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MiuixTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(24.dp),
                                ) {
                                    Text(
                                        text = err,
                                        fontSize = 15.sp,
                                        color = MiuixTheme.colorScheme.onSurface,
                                    )
                                    TextButton(
                                        text = stringResource(R.string.auth_action_retry),
                                        onClick = {
                                            loadError = null
                                            loading = true
                                            status = AppStrings.get(R.string.auth_status_reloading)
                                            val wv = webView
                                            if (wv == null) {
                                                // WebView 尚未创建完成，交给后续重试
                                            } else if (currentUrl.startsWith("http")) {
                                                wv.reload()
                                            } else {
                                                wv.loadUrl(initialUrl)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (completed) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (mode == AuthWebMode.Card || (mode == AuthWebMode.Combined && combinedStage == 0)) stringResource(R.string.auth_status_card_logging_in) else stringResource(R.string.auth_status_schedule_session_ok_dots),
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MiuixTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
