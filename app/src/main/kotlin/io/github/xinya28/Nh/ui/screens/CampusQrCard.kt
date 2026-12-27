package io.github.xinya28.Nh.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 校园码查询页：ehallapp 轻服务「校园卡 → 校园码」。
 *
 * ehallapp 有动态 WAF 参数 ua6R2Qbf，外部用 Cookie 直连会 403，
 * 必须经已加载页面上下文的 XHR 获取，因此在隐藏 WebView 中加载页面，
 * 再 hook XMLHttpRequest 捕获 queryCommonQrCode.do 的 data.QRCODE。
 * 二维码文本属于敏感付款码，禁止打印到日志或写入文件。
 */
private sealed interface CampusQrState {
    data object Loading : CampusQrState
    data class Ready(val code: String) : CampusQrState
    data object NeedLogin : CampusQrState
    data class Error(val message: String) : CampusQrState
}

/**
 * 注入到页面中的 XHR hook（幂等）：
 * 拦截 queryCommonQrCode 的响应并回调原生的 NhCampusQr 桥。
 */
private const val QR_HOOK_JS = """
(function(){
try{
  if(window.__nhCampusQrHooked) return;
  window.__nhCampusQrHooked = true;
  var open = XMLHttpRequest.prototype.open;
  var send = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.open = function(m, u){ this.__nhUrl = (u || '') + ''; return open.apply(this, arguments); };
  XMLHttpRequest.prototype.send = function(){
    var x = this;
    x.addEventListener('loadend', function(){
      try{
        var u = x.__nhUrl || '';
        if(u.indexOf('queryCommonQrCode') >= 0){
          var t = '';
          try{ t = x.responseText || ''; }catch(e){}
          if(!t){ try{ t = (typeof x.response === 'string') ? x.response : JSON.stringify(x.response); }catch(e){} }
          var j = JSON.parse(t || '{}');
          if(j && j.code === '0' && j.data && j.data.QRCODE){
            window.NhCampusQr.onCode(String(j.data.QRCODE));
          }else{
            window.NhCampusQr.onError((j && j.msg) ? String(j.msg) : '获取校园码失败');
          }
        }
      }catch(e){
        try{ window.NhCampusQr.onError('校园码响应解析失败'); }catch(e2){}
      }
    });
    return send.apply(this, arguments);
  };
}catch(e){}
})()
"""

internal class CampusQrBridge(
    private val trusted: AtomicBoolean,
    private val codeCallback: (String) -> Unit,
    private val errorCallback: (String) -> Unit,
) {
    @JavascriptInterface
    fun onCode(code: String) {
        if (!trusted.get()) return
        if (code.isBlank()) return
        codeCallback(code)
    }

    @JavascriptInterface
    fun onError(msg: String) {
        if (!trusted.get()) return
        errorCallback(msg.ifBlank { "获取校园码失败" })
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun CampusQrCard(
    modifier: Modifier = Modifier,
    reloadKey: Int = 0,
    onRequestLogin: () -> Unit = {},
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val baseUrl = remember {
        val raw = ApiConfigStore.resolve(appContext, ApiFeature.SCHEDULE).schedule.baseUrl.trim()
            .trimEnd('/')
        raw.ifBlank { "http://ehallapp.nnu.edu.cn" }
    }
    val pageUrl = remember(baseUrl) { "$baseUrl/qljfw/sys/lwPsXykApp/qrcode.do" }
    val trustedHost = remember(baseUrl) { Uri.parse(baseUrl).host.orEmpty() }

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val trusted = remember { AtomicBoolean(false) }
    val disposed = remember { AtomicBoolean(false) }

    var state by remember { mutableStateOf<CampusQrState>(CampusQrState.Loading) }
    var loadGeneration by remember { mutableIntStateOf(0) }

    val bridge = remember {
        CampusQrBridge(
            trusted = trusted,
            codeCallback = { code ->
                mainHandler.post { if (!disposed.get()) state = CampusQrState.Ready(code) }
            },
            errorCallback = { msg ->
                mainHandler.post { if (!disposed.get()) state = CampusQrState.Error(msg) }
            },
        )
    }

    val webView = remember {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            @Suppress("DEPRECATION")
            settings.databaseEnabled = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(msg: ConsoleMessage?): Boolean = true
            }
            addJavascriptInterface(bridge, "NhCampusQr")
        }
    }

    fun injectHook() {
        runCatching { webView.evaluateJavascript(QR_HOOK_JS, null) }
    }

    DisposableEffect(Unit) {
        val client = object : WebViewClient() {
            private fun updateTrusted(url: String?) {
                val host = url?.let { runCatching { Uri.parse(it).host }.getOrNull() }
                trusted.set(
                    !host.isNullOrBlank() && trustedHost.isNotBlank() &&
                        host.equals(trustedHost, ignoreCase = true),
                )
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                updateTrusted(url)
            }

            override fun onPageCommitVisible(view: WebView?, url: String?) {
                super.onPageCommitVisible(view, url)
                if (trusted.get()) injectHook()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                updateTrusted(url)
                val u = url.orEmpty()
                if (u.contains("authserver", ignoreCase = true)) {
                    if (!disposed.get()) state = CampusQrState.NeedLogin
                } else if (u.contains("lwPsXykApp", ignoreCase = true)) {
                    trusted.set(true)
                    injectHook()
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true && !disposed.get()) {
                    state = CampusQrState.Error("网络错误：${error?.description ?: "无法连接校园网"}")
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?,
            ) {
                handler?.cancel()
                if (!disposed.get()) state = CampusQrState.Error("证书校验失败，无法加载校园码")
            }
        }

        webView.webViewClient = client
        webView.loadUrl(pageUrl)

        onDispose {
            disposed.set(true)
            runCatching {
                webView.stopLoading()
                webView.removeJavascriptInterface("NhCampusQr")
                webView.destroy()
            }
        }
    }

    // 外部登录成功后刷新。
    LaunchedEffect(reloadKey) {
        if (reloadKey > 0) {
            state = CampusQrState.Loading
            loadGeneration++
            runCatching { webView.loadUrl(pageUrl) }
        }
    }

    // 超时保护。
    LaunchedEffect(reloadKey, loadGeneration) {
        delay(15000)
        if (state is CampusQrState.Loading) {
            state = CampusQrState.Error("校园码加载超时，请检查校园网连接")
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            when (val s = state) {
                is CampusQrState.Loading -> {
                    Text(
                        text = "正在加载校园码…",
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }

                is CampusQrState.Ready -> {
                    val qrSizePx = with(LocalDensity.current) { 224.dp.roundToPx() }
                    val qrBitmap = remember(s.code, qrSizePx) { generateQrBitmap(s.code, qrSizePx) }
                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .background(Color.White, RoundedCornerShape(16.dp))
                                .padding(12.dp)
                                .clickable {
                                    runCatching {
                                        webView.evaluateJavascript(
                                            "document.getElementById('codeForm')&&document.getElementById('codeForm').click()",
                                            null,
                                        )
                                    }
                                },
                        ) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "校园码",
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.None,
                                modifier = Modifier.size(224.dp),
                            )
                        }
                        Text(
                            text = "每分钟自动刷新 · 点击二维码立即刷新",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text(
                            text = "校园码生成失败，请点击重试",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        TextButton(
                            text = "重试",
                            onClick = {
                                state = CampusQrState.Loading
                                loadGeneration++
                                runCatching { webView.loadUrl(pageUrl) }
                            },
                        )
                    }
                }

                is CampusQrState.NeedLogin -> {
                    Text(
                        text = "需要统一认证登录后显示校园码",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    Button(
                        onClick = onRequestLogin,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = "统一认证登录")
                    }
                }

                is CampusQrState.Error -> {
                    Text(
                        text = s.message,
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    TextButton(
                        text = "重试",
                        onClick = {
                            state = CampusQrState.Loading
                            loadGeneration++
                            runCatching { webView.loadUrl(pageUrl) }
                        },
                    )
                }
            }
        }

        // 隐藏 WebView：仅用于在页面上下文中执行 XHR，不参与布局展示。
        AndroidView(
            factory = { webView },
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(1.dp),
        )
    }
}

private fun generateQrBitmap(code: String, requestedSize: Int): ImageBitmap? {
    return runCatching {
        val size = requestedSize.coerceAtLeast(128)
        val matrix = QRCodeWriter().encode(
            code,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            ),
        )
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val rowOffset = y * size
            for (x in 0 until size) {
                pixels[rowOffset + x] = if (matrix[x, y]) {
                    android.graphics.Color.BLACK
                } else {
                    android.graphics.Color.WHITE
                }
            }
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }.getOrNull()
}
