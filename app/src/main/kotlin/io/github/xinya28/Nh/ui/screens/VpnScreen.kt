package io.github.xinya28.Nh.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.VpnService
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.xinya28.Nh.feature.vpn.CampusVpnService
import io.github.xinya28.Nh.feature.vpn.VpnCertPinning
import io.github.xinya28.Nh.feature.vpn.VpnLoginClient
import io.github.xinya28.Nh.feature.vpn.VpnPhase
import io.github.xinya28.Nh.feature.vpn.VpnRuntime
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.SmallTitle as SmallTitle
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.basic.TextField as TextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 校园 VPN：深信服门户登录 + 自实现 L3IP TLS 客户端 + 本应用 VpnService。
 * 界面排版沿用 Miuix 组件范式（SmallTitle + TextField + Card + 底部 TextButton/Button 行）。
 * 账号密码只保存在当前 Compose 内存状态，不落盘、不写日志。
 */
@Composable
fun VpnScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val userState = rememberTextFieldState()
    val codeState = rememberTextFieldState()
    var password by remember { mutableStateOf("") }
    var radiusPassword by remember { mutableStateOf("") }

    val loginClient = remember(appContext) { VpnLoginClient(appContext) }

    var captchaBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var needRadius by remember { mutableStateOf(false) }
    var loggedIn by remember { mutableStateOf(false) }
    var twfid by remember { mutableStateOf("") }
    var pendingStart by remember { mutableStateOf<Intent?>(null) }

    val host = VpnLoginClient.DEFAULT_HOST
    var pinnedFp by remember { mutableStateOf(VpnCertPinning.pinned(host)) }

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
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onSuccess { message = "已获得系统 VPN 授权，正在连接…" }
                .onFailure { message = "启动 VPN 服务失败：${it.message}" }
        } else {
            message = "未授予系统 VPN 授权，连接取消"
        }
    }

    fun refreshCaptcha(prompt: Boolean = true) {
        if (busy) return
        scope.launch {
            busy = true
            if (prompt) message = "获取图形验证码…"
            val r = withContext(Dispatchers.IO) { runCatching { loginClient.fetchCaptcha() } }
            r.onSuccess { c ->
                val bmp = withContext(Dispatchers.Default) {
                    runCatching {
                        BitmapFactory.decodeByteArray(c.gif, 0, c.gif.size)?.asImageBitmap()
                    }.getOrNull()
                }
                captchaBitmap = bmp
                twfid = c.twfid
                pinnedFp = VpnCertPinning.pinned(host)
                if (bmp == null) {
                    message = "图形验证码解码失败，请点击换一张"
                } else if (prompt) {
                    message = "请输入图形验证码后登录"
                }
            }.onFailure { message = "获取验证码失败：${it.message}" }
            busy = false
        }
    }

    LaunchedEffect(Unit) { refreshCaptcha() }

    fun doLogin() {
        if (busy) return
        val user = userState.text.toString().trim()
        val pwd = password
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
            var captchaAfter = false
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    loginClient.fetchPswConfig()
                    loginClient.loginPsw(user, pwd, code)
                }
            }
            r.onSuccess { res ->
                twfid = res.twfid
                needRadius = res.needsRadius
                loggedIn = res.ok
                if (res.ok) {
                    needRadius = false
                    message = "门户登录成功，可以连接校园 VPN 了"
                } else if (res.needsRadius) {
                    message = "需要二次认证，请输入二次认证密码"
                } else if (res.needsSms) {
                    message = res.summary + "（短信认证暂未实现）"
                } else {
                    message = res.summary
                    captchaAfter = true
                }
            }.onFailure { message = "登录请求失败：${it.message}" }
            busy = false
            if (captchaAfter) refreshCaptcha(prompt = false)
        }
    }

    fun doRadius() {
        if (busy) return
        val pwd = radiusPassword.ifEmpty { password }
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
                loggedIn = res.ok
                if (res.ok) {
                    needRadius = false
                    message = "二次认证成功，可以连接校园 VPN 了"
                } else {
                    message = res.summary
                }
            }.onFailure { message = "二次认证失败：${it.message}" }
            busy = false
        }
    }

    fun connect() {
        if (busy) return
        if (!loggedIn || twfid.isEmpty()) {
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
                val startIntent = CampusVpnService.startIntent(
                    context = appContext,
                    twfid = twfid,
                    token = token,
                )
                val prepared = VpnService.prepare(context)
                if (prepared != null) {
                    pendingStart = startIntent
                    message = "需要系统 VPN 授权，请在弹窗中允许…"
                    runCatching { prepareLauncher.launch(prepared) }.onFailure {
                        pendingStart = null
                        message = "无法打开系统授权页：${it.message}"
                    }
                } else {
                    runCatching { ContextCompat.startForegroundService(context, startIntent) }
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
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface

    val phaseText = when (phase) {
        VpnPhase.DISCONNECTED -> "未连接"
        VpnPhase.CONNECTING -> "连接中…"
        VpnPhase.CONNECTED -> "已连接"
        VpnPhase.STOPPING -> "断开中…"
        VpnPhase.ERROR -> "出错"
    }
    val canConnect = !busy && loggedIn && twfid.isNotEmpty() &&
        phase != VpnPhase.CONNECTED && phase != VpnPhase.CONNECTING
    val canDisconnect = phase == VpnPhase.CONNECTED ||
        phase == VpnPhase.CONNECTING || phase == VpnPhase.ERROR

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "校园 VPN",
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { listState.canScrollBackward },
                    navigationIcon = {
                        BarIconButton(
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
                    bottom = bottomInset + 28.dp,
                ),
                overscrollEffect = null,
            ) {
                // ---------- 门户登录 ----------
                item(key = "login") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SmallTitle(text = "门户登录", modifier = Modifier.padding(top = 6.dp))
                        TextField(
                            state = userState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            label = "账号",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                        )
                        TextField(
                            value = password,
                            onValueChange = { password = it },
                            label = "密码（不保存）",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        )
                        TextField(
                            state = codeState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            label = "图形验证码",
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            trailingIcon = {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                        .size(width = 104.dp, height = 38.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val bmp = captchaBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "图形验证码，点击刷新",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit,
                                        )
                                    } else {
                                        Text(
                                            text = if (busy) "加载中…" else "未加载",
                                            fontSize = 12.sp,
                                            color = colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            },
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = "换一张",
                                onClick = { refreshCaptcha() },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = if (busy) "处理中…" else "登录门户",
                                onClick = { doLogin() },
                                enabled = !busy,
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (!message.isNullOrBlank()) {
                            Text(
                                text = message.orEmpty(),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .padding(bottom = 12.dp),
                            )
                        }
                    }
                }

                // ---------- 二次认证 ----------
                if (needRadius) {
                    item(key = "radius") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SmallTitle(text = "二次认证")
                            TextField(
                                value = radiusPassword,
                                onValueChange = { radiusPassword = it },
                                label = "二次认证密码（留空沿用登录密码）",
                                useLabelAsPlaceholder = true,
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            )
                            Button(
                                onClick = { doRadius() },
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp)
                                    .height(52.dp),
                            ) {
                                Text(
                                    text = if (busy) "处理中…" else "提交二次认证",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // ---------- 连接状态 ----------
                item(key = "status") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SmallTitle(text = "连接状态")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Privacy) },
                                title = "连接状态",
                                summary = phaseText + (clientIp?.let { " · 内网 IP $it" } ?: ""),
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Info) },
                                title = "门户登录",
                                summary = if (loggedIn) "已登录" else "未登录",
                            )
                        }
                        WarningCard(
                            message = "连接校园 VPN 会调用系统 VPN 授权，并断开当前正在使用的其它 VPN。",
                            level = WarningLevel.Notice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        )
                        if (!lastError.isNullOrBlank()) {
                            WarningCard(
                                message = "连接错误：${lastError.orEmpty()}",
                                level = WarningLevel.Error,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = "断开",
                                onClick = { disconnect() },
                                enabled = canDisconnect,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = { connect() },
                                enabled = canConnect,
                                colors = ButtonDefaults.buttonColorsPrimary(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (phase == VpnPhase.CONNECTING) "连接中…" else "连接",
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // ---------- 服务器证书 ----------
                item(key = "cert") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SmallTitle(text = "服务器证书")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.AuthCheck) },
                                title = "证书指纹（SHA-256）",
                                summary = pinnedFp ?: "首次连接时自动固定",
                            )
                            ArrowPreference(
                                title = "重置证书信任",
                                summary = "学校更换服务器证书后重新固定指纹",
                                startAction = { RowIcon(AppSymbol.Refresh) },
                                onClick = {
                                    VpnCertPinning.reset(host)
                                    pinnedFp = null
                                },
                            )
                        }
                    }
                }

                // ---------- 运行日志 ----------
                if (logs.isNotEmpty()) {
                    item(key = "logs") {
                        Column(modifier = Modifier.fillMaxWidth()) {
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
}

@Composable
private fun RowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.padding(end = 8.dp).size(24.dp),
        tint = colorScheme.onBackground,
    )
}
