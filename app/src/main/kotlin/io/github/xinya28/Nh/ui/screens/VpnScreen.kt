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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.xinya28.Nh.R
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
fun VpnScreen(
    onBack: () -> Unit,
    embedded: Boolean = false,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
) {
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
                .onSuccess { message = context.getString(R.string.vpn_authorized_connecting) }
                .onFailure { message = context.getString(R.string.vpn_start_service_failed, it.message ?: "") }
        } else {
            message = context.getString(R.string.vpn_permission_denied_cancelled)
        }
    }

    fun refreshCaptcha(prompt: Boolean = true) {
        if (busy) return
        scope.launch {
            busy = true
            if (prompt) message = context.getString(R.string.vpn_fetching_captcha)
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
                    message = context.getString(R.string.vpn_captcha_decode_failed)
                } else if (prompt) {
                    message = context.getString(R.string.vpn_enter_captcha_to_login)
                }
            }.onFailure { message = context.getString(R.string.vpn_fetch_captcha_failed, it.message ?: "") }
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
            message = context.getString(R.string.vpn_enter_account_password)
            return
        }
        if (code.isEmpty()) {
            message = context.getString(R.string.vpn_enter_captcha)
            return
        }
        scope.launch {
            busy = true
            message = context.getString(R.string.vpn_signing_in_portal)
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
                    message = context.getString(R.string.vpn_portal_login_success)
                } else if (res.needsRadius) {
                    message = context.getString(R.string.vpn_radius_required)
                } else if (res.needsSms) {
                    message = context.getString(R.string.vpn_sms_not_supported_suffix, res.summary)
                } else {
                    message = res.summary
                    captchaAfter = true
                }
            }.onFailure { message = context.getString(R.string.vpn_login_request_failed, it.message ?: "") }
            busy = false
            if (captchaAfter) refreshCaptcha(prompt = false)
        }
    }

    fun doRadius() {
        if (busy) return
        val pwd = radiusPassword.ifEmpty { password }
        if (pwd.isEmpty()) {
            message = context.getString(R.string.vpn_enter_radius_password)
            return
        }
        scope.launch {
            busy = true
            message = context.getString(R.string.vpn_submitting_radius)
            val r = withContext(Dispatchers.IO) { runCatching { loginClient.loginRadius(pwd) } }
            r.onSuccess { res ->
                twfid = res.twfid
                loggedIn = res.ok
                if (res.ok) {
                    needRadius = false
                    message = context.getString(R.string.vpn_radius_success)
                } else {
                    message = res.summary
                }
            }.onFailure { message = context.getString(R.string.vpn_radius_failed, it.message ?: "") }
            busy = false
        }
    }

    fun connect() {
        if (busy) return
        if (!loggedIn || twfid.isEmpty()) {
            message = context.getString(R.string.vpn_portal_login_required)
            return
        }
        scope.launch {
            busy = true
            message = context.getString(R.string.vpn_fetching_ecagent_token)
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
                    message = context.getString(R.string.vpn_vpn_permission_prompt)
                    runCatching { prepareLauncher.launch(prepared) }.onFailure {
                        pendingStart = null
                        message = context.getString(R.string.vpn_cannot_open_permission_page, it.message ?: "")
                    }
                } else {
                    runCatching { ContextCompat.startForegroundService(context, startIntent) }
                        .onSuccess { message = context.getString(R.string.vpn_connecting_campus) }
                        .onFailure { message = context.getString(R.string.vpn_start_service_failed, it.message ?: "") }
                }
            }.onFailure { message = context.getString(R.string.vpn_fetch_ecagent_failed, it.message ?: "") }
            busy = false
        }
    }

    fun disconnect() {
        runCatching { context.startService(CampusVpnService.stopIntent(context)) }
        message = context.getString(R.string.vpn_disconnect_requested)
    }

    if (!embedded) {
        BackHandler(enabled = true) { onBack() }
    }

    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur && !embedded)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface

    val phaseText = when (phase) {
        VpnPhase.DISCONNECTED -> stringResource(R.string.vpn_phase_disconnected)
        VpnPhase.CONNECTING -> stringResource(R.string.vpn_phase_connecting)
        VpnPhase.CONNECTED -> stringResource(R.string.vpn_phase_connected)
        VpnPhase.STOPPING -> stringResource(R.string.vpn_phase_stopping)
        VpnPhase.ERROR -> stringResource(R.string.vpn_phase_error)
    }
    val canConnect = !busy && loggedIn && twfid.isNotEmpty() &&
        phase != VpnPhase.CONNECTED && phase != VpnPhase.CONNECTING
    val canDisconnect = phase == VpnPhase.CONNECTED ||
        phase == VpnPhase.CONNECTING || phase == VpnPhase.ERROR

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) {
            WindowInsets(0, 0, 0, 0)
        } else {
            WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
        },
        topBar = {
            if (!embedded) {
                BlurredBar(backdrop, blurActive) {
                    MilletTopAppBar(
                        color = barColor,
                        title = stringResource(R.string.vpn_title),
                        scrollBehavior = scrollBehavior,
                        contentScrolledSignal = { listState.canScrollBackward },
                        navigationIcon = {
                            BarIconButton(
                                icon = AppSymbol.Back,
                                contentDescription = stringResource(R.string.vpn_back),
                                onClick = onBack,
                            )
                        },
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!embedded && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            val listTopPadding = if (embedded) topContentPadding else padding.calculateTopPadding()
            val listBottomPadding = if (embedded) bottomContentPadding + 28.dp else bottomInset + 28.dp
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = listTopPadding,
                    bottom = listBottomPadding,
                ),
                overscrollEffect = null,
            ) {
                // ---------- 门户登录 ----------
                item(key = "login") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SmallTitle(text = stringResource(R.string.vpn_section_portal_login), modifier = Modifier.padding(top = 6.dp))
                        TextField(
                            state = userState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            label = stringResource(R.string.vpn_label_account),
                            useLabelAsPlaceholder = true,
                            lineLimits = TextFieldLineLimits.SingleLine,
                        )
                        TextField(
                            value = password,
                            onValueChange = { password = it },
                            label = stringResource(R.string.vpn_label_password_not_saved),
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
                            label = stringResource(R.string.vpn_label_captcha),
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
                                            contentDescription = stringResource(R.string.vpn_captcha_desc_refresh),
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit,
                                        )
                                    } else {
                                        Text(
                                            text = if (busy) stringResource(R.string.vpn_loading) else stringResource(R.string.vpn_not_loaded),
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
                                text = stringResource(R.string.vpn_captcha_new_code),
                                onClick = { refreshCaptcha() },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = if (busy) stringResource(R.string.vpn_processing) else stringResource(R.string.vpn_login_portal),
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
                            SmallTitle(text = stringResource(R.string.vpn_section_radius))
                            TextField(
                                value = radiusPassword,
                                onValueChange = { radiusPassword = it },
                                label = stringResource(R.string.vpn_label_radius_password),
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
                                    text = if (busy) stringResource(R.string.vpn_processing) else stringResource(R.string.vpn_submit_radius),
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
                        SmallTitle(text = stringResource(R.string.vpn_section_connection_status))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Privacy) },
                                title = stringResource(R.string.vpn_section_connection_status),
                                summary = phaseText + (clientIp?.let { stringResource(R.string.vpn_internal_ip_suffix, it) } ?: ""),
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Info) },
                                title = stringResource(R.string.vpn_section_portal_login),
                                summary = if (loggedIn) stringResource(R.string.vpn_logged_in) else stringResource(R.string.vpn_not_logged_in),
                            )
                        }
                        WarningCard(
                            message = stringResource(R.string.vpn_vpn_warning),
                            level = WarningLevel.Notice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        )
                        if (!lastError.isNullOrBlank()) {
                            WarningCard(
                                message = stringResource(R.string.vpn_connection_error, lastError.orEmpty()),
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
                                text = stringResource(R.string.vpn_disconnect),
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
                                    text = if (phase == VpnPhase.CONNECTING) stringResource(R.string.vpn_phase_connecting) else stringResource(R.string.vpn_connect),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }

                // ---------- 服务器证书 ----------
                item(key = "cert") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SmallTitle(text = stringResource(R.string.vpn_section_server_cert))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.AuthCheck) },
                                title = stringResource(R.string.vpn_cert_fingerprint),
                                summary = pinnedFp ?: stringResource(R.string.vpn_cert_pinned_on_first),
                            )
                            ArrowPreference(
                                title = stringResource(R.string.vpn_reset_cert_trust),
                                summary = stringResource(R.string.vpn_reset_cert_trust_summary),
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
                            SmallTitle(text = stringResource(R.string.vpn_section_logs))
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
