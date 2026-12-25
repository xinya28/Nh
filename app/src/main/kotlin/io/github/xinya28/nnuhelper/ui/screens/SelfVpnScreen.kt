package io.github.xinya28.nnuhelper.ui.screens

import android.app.Activity
import android.graphics.BitmapFactory
import android.net.VpnService
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.feature.vpn.CampusVpnService
import io.github.xinya28.nnuhelper.feature.vpn.VpnCertPinning
import io.github.xinya28.nnuhelper.feature.vpn.VpnLoginClient
import io.github.xinya28.nnuhelper.feature.vpn.VpnPhase
import io.github.xinya28.nnuhelper.feature.vpn.VpnRuntime
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.PageStyleBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.xinya28.nnuhelper.ui.components.StyleBasicComponent as BasicComponent
import io.github.xinya28.nnuhelper.ui.components.StyleButton as Button
import io.github.xinya28.nnuhelper.ui.theme.StyledCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import io.github.xinya28.nnuhelper.ui.components.StyleSectionTitle as SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import io.github.xinya28.nnuhelper.ui.components.StyleTextButton as TextButton
import io.github.xinya28.nnuhelper.ui.components.StyleTextField as TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 自建校园 VPN（实验）：深信服门户登录 + 自实现 L3IP TLS 客户端 + 本应用 VpnService。
 * 约定签名：@Composable fun SelfVpnScreen(onBack: () -> Unit)
 * 账号密码只保存在当前 Compose 内存状态，不落盘、不写日志。
 */
@Composable
fun SelfVpnScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val userState = rememberTextFieldState()
    val pwdState = rememberTextFieldState()
    val codeState = rememberTextFieldState()
    val radiusState = rememberTextFieldState()

    val loginClient = remember { VpnLoginClient(context) }

    var captchaBytes by remember { mutableStateOf<ByteArray?>(null) }
    var captchaBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var needRadius by remember { mutableStateOf(false) }
    var needSms by remember { mutableStateOf(false) }
    var twfid by remember { mutableStateOf("") }
    var l3ipToken by remember { mutableStateOf<ByteArray?>(null) }
    var pendingStart by remember { mutableStateOf<android.content.Intent?>(null) }

    val phase by VpnRuntime.phase.collectAsState()
    val clientIp by VpnRuntime.clientIp.collectAsState()
    val lastError by VpnRuntime.lastError.collectAsState()
    val logs by VpnRuntime.logs.collectAsState()

    val prepareLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        val intent = pendingStart
        pendingStart = null
        if (res.resultCode == Activity.RESULT_OK && intent != null) {
            runCatching { context.startService(intent) }
                .onSuccess { message = "已获得系统 VPN 授权，正在连接…" }
                .onFailure { message = "启动 VPN 服务失败：${it.message}" }
        } else {
            message = "未授予系统 VPN 授权，连接取消"
        }
    }

    fun refreshCaptcha() {
        if (busy) return
        scope.launch {
            busy = true
            message = "获取图形验证码…"
            val r = withContext(Dispatchers.IO) { runCatching { loginClient.fetchCaptcha() } }
            r.onSuccess { c ->
                captchaBytes = c.gif
                captchaBitmap = withContext(Dispatchers.Default) {
                    runCatching {
                        BitmapFactory.decodeByteArray(c.gif, 0, c.gif.size)?.asImageBitmap()
                    }.getOrNull()
                }
                twfid = c.twfid
                message = if (captchaBitmap == null) "图形验证码解码失败，请点击刷新" else "请输入图形验证码后登录"
            }.onFailure { message = "获取验证码失败：${it.message}" }
            busy = false
        }
    }

    LaunchedEffect(Unit) { refreshCaptcha() }

    fun doLogin() {
        if (busy) return
        val user = userState.text.toString().trim()
        val pwd = pwdState.text.toString()
        val code = codeState.text.toString().trim()
        if (user.isEmpty() || pwd.isEmpty()) {
            message = "请输入账号和密码"
            return
        }
        if (code.isEmpty()) {
            message = "请输入图形验证码"
            return
        }
        scope.launch {
            busy = true
            message = "正在登录门户…"
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    loginClient.fetchPswConfig()
                    loginClient.loginPsw(user, pwd, code)
                }
            }
            r.onSuccess { res ->
                twfid = res.twfid
                needRadius = res.needsRadius
                needSms = res.needsSms
                if (res.ok) {
                    message = "门户登录成功，TWFID=${twfid.take(6)}…"
                } else if (res.needsRadius) {
                    message = "需要二次认证，请输入二次认证密码"
                } else if (res.needsSms) {
                    message = res.summary + "（短信认证暂未实现）"
                } else {
                    message = res.summary
                    refreshCaptcha()
                }
            }.onFailure { message = "登录请求失败：${it.message}" }
            busy = false
        }
    }

    fun doRadius() {
        if (busy) return
        val pwd = radiusState.text.toString().ifEmpty { pwdState.text.toString() }
        if (pwd.isEmpty()) {
            message = "请输入二次认证密码"
            return
        }
        scope.launch {
            busy = true
            message = "提交二次认证…"
            val r = withContext(Dispatchers.IO) { runCatching { loginClient.loginRadius(pwd) } }
            r.onSuccess { res ->
                twfid = res.twfid
                if (res.ok) {
                    needRadius = false
                    message = "二次认证成功，可以连接 VPN 了"
                } else {
                    message = res.summary
                }
            }.onFailure { message = "二次认证失败：${it.message}" }
            busy = false
        }
    }

    fun connect() {
        if (busy) return
        if (twfid.isEmpty()) {
            message = "请先完成门户登录"
            return
        }
        scope.launch {
            busy = true
            message = "获取 ECAgent token…"
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val agent = loginClient.fetchEagentToken()
                    loginClient.buildL3ipToken(agent)
                }
            }
            r.onSuccess { token ->
                l3ipToken = token
                val startIntent = CampusVpnService.startIntent(
                    context = context,
                    twfid = twfid,
                    token = token,
                )
                val prepared = VpnService.prepare(context)
                if (prepared != null) {
                    pendingStart = startIntent
                    message = "需要系统 VPN 授权，请在弹窗中允许…"
                    runCatching { prepareLauncher.launch(prepared) }
                        .onFailure {
                            pendingStart = null
                            message = "无法打开系统授权页：${it.message}"
                        }
                } else {
                    runCatching { context.startService(startIntent) }
                        .onSuccess { message = "正在连接校园 VPN…" }
                        .onFailure { message = "启动 VPN 服务失败：${it.message}" }
                }
            }.onFailure { message = "获取 ECAgent token 失败：${it.message}" }
            busy = false
        }
    }

    fun disconnect() {
        runCatching { context.startService(CampusVpnService.stopIntent(context)) }
        message = "已请求断开"
    }

    BackHandler(enabled = true) { onBack() }

    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    PageStyleBackdrop()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface
    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "自建校园 VPN",
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { listState.canScrollBackward },
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = 28.dp,
                ),
                overscrollEffect = null,
            ) {
                // ---------- 门户登录 ----------
                item(key = "login") {
                    SmallTitle(text = "门户登录", modifier = Modifier.padding(top = 6.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextField(
                                state = userState,
                                modifier = Modifier.fillMaxWidth(),
                                label = "学号 / 账号",
                                useLabelAsPlaceholder = true,
                                lineLimits = TextFieldLineLimits.SingleLine,
                            )
                            TextField(
                                state = pwdState,
                                modifier = Modifier.fillMaxWidth(),
                                label = "密码（不保存）",
                                useLabelAsPlaceholder = true,
                                lineLimits = TextFieldLineLimits.SingleLine,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.width(130.dp)) {
                                    val bmp = captchaBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "图形验证码",
                                            modifier = Modifier.fillMaxWidth().height(44.dp),
                                            contentScale = ContentScale.Fit,
                                        )
                                    } else {
                                        Text(
                                            text = "验证码未加载",
                                            fontSize = 12.sp,
                                            color = colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                                TextButton(
                                    text = "换一张",
                                    onClick = { refreshCaptcha() },
                                    enabled = !busy,
                                )
                            }
                            TextField(
                                state = codeState,
                                modifier = Modifier.fillMaxWidth(),
                                label = "图形验证码",
                                useLabelAsPlaceholder = true,
                                lineLimits = TextFieldLineLimits.SingleLine,
                            )
                            Button(
                                onClick = { doLogin() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = if (busy) "处理中…" else "登录门户")
                            }
                            if (!message.isNullOrBlank()) {
                                Text(
                                    text = message.orEmpty(),
                                    fontSize = 13.sp,
                                    color = colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }

                // ---------- 二次认证 ----------
                if (needRadius) {
                    item(key = "radius") {
                        SmallTitle(text = "二次认证（Radius）")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                TextField(
                                    state = radiusState,
                                    modifier = Modifier.fillMaxWidth(),
                                    label = "二次认证密码（留空则沿用登录密码）",
                                    useLabelAsPlaceholder = true,
                                    lineLimits = TextFieldLineLimits.SingleLine,
                                )
                                Button(
                                    onClick = { doRadius() },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(text = "提交二次认证")
                                }
                            }
                        }
                    }
                }

                // ---------- 连接隧道 ----------
                item(key = "tunnel") {
                    SmallTitle(text = "连接隧道")
                    val phaseText = when (phase) {
                        VpnPhase.DISCONNECTED -> "未连接"
                        VpnPhase.CONNECTING -> "连接中…"
                        VpnPhase.CONNECTED -> "已连接"
                        VpnPhase.STOPPING -> "断开中…"
                        VpnPhase.ERROR -> "出错"
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.Privacy,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "连接状态",
                            summary = phaseText + (clientIp?.let { " · 内网 IP $it" } ?: ""),
                        )
                        BasicComponent(
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.Info,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "门户登录",
                            summary = if (twfid.isEmpty()) "未登录" else "已登录（TWFID=${twfid.take(6)}…）",
                        )
                        if (!lastError.isNullOrBlank()) {
                            Text(
                                text = "错误：${lastError.orEmpty()}",
                                fontSize = 13.sp,
                                color = colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { connect() },
                                    enabled = !busy && twfid.isNotEmpty() && phase != VpnPhase.CONNECTED && phase != VpnPhase.CONNECTING,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(text = "连接")
                                }
                                Button(
                                    onClick = { disconnect() },
                                    enabled = phase == VpnPhase.CONNECTED || phase == VpnPhase.CONNECTING || phase == VpnPhase.ERROR,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(text = "断开")
                                }
                            }
                            Text(
                                text = "提示：连接会调用系统 VPN 授权并顶掉当前其它 VPN（如 yumebox）；测试阶段请确认后再点。",
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }

                item(key = "cert_pin") {
                    val host = VpnLoginClient.DEFAULT_HOST
                    var pinnedFp by remember { mutableStateOf(VpnCertPinning.pinned(host)) }
                    SmallTitle(text = "服务器证书信任")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "已固定指纹：" + (pinnedFp ?: "尚未连接（首次连接时自动固定）"),
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontFamily = FontFamily.Monospace,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                            TextButton(
                                text = "重置证书信任",
                                onClick = {
                                    VpnCertPinning.reset(host)
                                    pinnedFp = null
                                },
                            )
                        }
                    }
                }

                if (logs.isNotEmpty()) {
                    item(key = "logs") {
                        SmallTitle(text = "运行日志")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            Text(
                                text = logs.takeLast(12).joinToString("\n"),
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontFamily = FontFamily.Monospace,
                                color = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
