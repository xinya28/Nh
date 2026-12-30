package io.github.xinya28.Nh.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import io.github.xinya28.Nh.feature.vpn.VpnPrefs
import io.github.xinya28.Nh.feature.vpn.VpnRuntime
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.rememberPredictiveDismissState
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.ResetScrollOnInactive
import io.github.xinya28.Nh.ui.util.SecureScreen
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.SmallTitle as SmallTitle
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.basic.TextField as TextField
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 校园 VPN：深信服门户登录 + 自实现 L3IP TLS 客户端 + 本应用 VpnService。
 * 界面排版沿用 Miuix 组件范式（SmallTitle + SwitchPreference + TextField + Card + TextButton/Button 行）。
 *
 * 页面顺序：第一项为 VPN 手动总开关（唯一连接/断开入口），第二项为门户登录。
 * 「保存密码 / 自动登录」只作用于门户登录：密码经 SecureStrings（Android Keystore AES/GCM）加密保存，
 * 自动登录只会在填写完图形验证码后自动提交门户登录，不会自动连接 VPN。
 */
@Composable
fun VpnScreen(
    onBack: () -> Unit,
    embedded: Boolean = false,
    scrollBehavior: ScrollBehavior? = null,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 0.dp,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    // 独立页面时开启防截屏；嵌入 ComponentsScreen 时由其统一控制 FLAG_SECURE，避免重复切换。
    SecureScreen(enabled = !embedded)

    val prefs = remember(appContext) { VpnPrefs.get(appContext) }
    val savedCredentials = remember(prefs) {
        runCatching { VpnPrefs.loadCredentials(prefs) }.getOrNull()
    }
    var savePassword by remember { mutableStateOf(VpnPrefs.isSavePasswordEnabled(prefs)) }
    var autoLogin by remember { mutableStateOf(VpnPrefs.isAutoLoginEnabled(prefs)) }

    val userState = rememberTextFieldState(initialText = savedCredentials?.account.orEmpty())
    val codeState = rememberTextFieldState()
    val passwordState = rememberTextFieldState(initialText = savedCredentials?.password.orEmpty())
    val radiusPasswordState = rememberTextFieldState()
    val password = passwordState.text.toString()
    var lastAutoCode by remember { mutableStateOf("") }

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

    fun persistCredentialsIfPossible() {
        if (!savePassword) return
        val u = userState.text.toString().trim()
        val pwd = passwordState.text.toString()
        if (u.isEmpty() || pwd.isEmpty()) return
        runCatching { VpnPrefs.saveCredentials(prefs, u, pwd) }
    }

    fun doLogin() {
        if (busy) return
        val user = userState.text.toString().trim()
        val pwd = passwordState.text.toString()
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
                    if (savePassword) runCatching { VpnPrefs.saveCredentials(prefs, user, pwd) }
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

    // 自动登录：仅在已开启「保存密码 + 自动登录」且有已保存的账号密码时，
    // 等用户手动输入满 4 位图形验证码后自动提交一次门户登录；绝不自动调用 connect()。
    val codeText = codeState.text.toString().trim()
    LaunchedEffect(
        autoLogin,
        savePassword,
        codeText,
        captchaBitmap,
        twfid,
        busy,
        loggedIn,
        needRadius,
        password,
    ) {
        if (!autoLogin || !savePassword || busy || loggedIn || needRadius) return@LaunchedEffect
        val u = userState.text.toString().trim()
        if (u.isEmpty() || password.isEmpty()) return@LaunchedEffect
        if (captchaBitmap == null || twfid.isEmpty()) return@LaunchedEffect
        if (codeText.length == 4 && codeText != lastAutoCode) {
            lastAutoCode = codeText
            doLogin()
        }
    }

    fun doRadius() {
        if (busy) return
        val pwd = radiusPasswordState.text.toString().ifEmpty { passwordState.text.toString() }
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
                    val token = loginClient.buildL3ipToken(agent)
                    val serverConfig = runCatching { loginClient.fetchServerConfig() }.getOrNull()
                    Pair(token, serverConfig)
                }
            }
            r.onSuccess { (token, serverConfig) ->
                val startIntent = CampusVpnService.startIntent(
                    context = appContext,
                    twfid = twfid,
                    token = token,
                    config = serverConfig,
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

    // 独立页面使用预测性返回跟手预览（嵌入组件页时由外层组件二级页统一处理，避免重复抢占）。
    val reduceMotion = LocalReduceMotion.current
    val pageDismiss = rememberPredictiveDismissState(enabled = !embedded) { onBack() }
    val pagePresence: () -> Float = {
        if (embedded || reduceMotion) 1f else pageDismiss.presence.coerceIn(0f, 1f)
    }

    // 嵌入组件 Tab 时必须复用 ComponentsScreen 顶栏使用的 ScrollBehavior：
    // 否则孤儿 ScrollBehavior 的 nestedScroll 会让 LazyColumn 无法滚动，顶栏也无法折叠。
    val fallbackScrollBehavior = MiuixScrollBehavior()
    val activeScrollBehavior = scrollBehavior ?: fallbackScrollBehavior
    val listState = rememberLazyListState()
    // 退出组件二级页后不保留上次滚动位置，下次进入从顶部开始。
    ResetScrollOnInactive(
        activeState = LocalScreenActive.current,
        scrollBehavior = activeScrollBehavior,
        lazyListState = listState,
    )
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
    val switchTransitioning = phase == VpnPhase.CONNECTING || phase == VpnPhase.STOPPING
    val switchChecked = phase == VpnPhase.CONNECTED || phase == VpnPhase.CONNECTING
    val switchSummary = buildString {
        append(phaseText)
        clientIp?.let { append(stringResource(R.string.vpn_internal_ip_suffix, it)) }
        if (!loggedIn && !switchTransitioning) {
            append(" · ")
            append(stringResource(R.string.vpn_switch_login_required_hint))
        }
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = pagePresence()
                alpha = 0.35f + 0.65f * p
                translationX = (1f - p) * size.width * 0.14f
                val scale = 0.96f + 0.04f * p
                scaleX = scale
                scaleY = scale
            },
    ) {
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
                        scrollBehavior = activeScrollBehavior,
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
                    .overScrollTopAppBar(activeScrollBehavior)
                    .nestedScroll(activeScrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = listTopPadding,
                    bottom = listBottomPadding,
                ),
                overscrollEffect = null,
            ) {
                // ---------- VPN 开关（第一项，唯一连接/断开入口） ----------
                item(key = "vpn") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SmallTitle(text = stringResource(R.string.vpn_section_vpn_switch), modifier = Modifier.padding(top = 6.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            SwitchPreference(
                                startAction = { RowIcon(AppSymbol.Privacy) },
                                title = stringResource(R.string.vpn_switch_title),
                                summary = switchSummary,
                                checked = switchChecked,
                                enabled = !busy && !switchTransitioning,
                                onCheckedChange = { want ->
                                    if (want) connect() else disconnect()
                                },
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
                    }
                }

                // ---------- 门户登录（第二项） ----------
                item(key = "login") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SmallTitle(text = stringResource(R.string.vpn_section_portal_login))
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
                        VpnSecureField(
                            state = passwordState,
                            label = stringResource(R.string.vpn_label_password),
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
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            SwitchPreference(
                                startAction = { RowIcon(AppSymbol.AuthCheck) },
                                title = stringResource(R.string.vpn_save_password),
                                summary = stringResource(R.string.vpn_save_password_summary),
                                checked = savePassword,
                                onCheckedChange = { want ->
                                    savePassword = want
                                    runCatching { VpnPrefs.setSavePasswordEnabled(prefs, want) }
                                    if (want) {
                                        persistCredentialsIfPossible()
                                    } else {
                                        autoLogin = false
                                        lastAutoCode = ""
                                    }
                                },
                            )
                            SwitchPreference(
                                startAction = { RowIcon(AppSymbol.Refresh) },
                                title = stringResource(R.string.vpn_auto_login),
                                summary = if (savePassword) {
                                    stringResource(R.string.vpn_auto_login_summary)
                                } else {
                                    stringResource(R.string.vpn_auto_login_requires_save)
                                },
                                checked = autoLogin && savePassword,
                                enabled = savePassword,
                                onCheckedChange = { want ->
                                    if (!savePassword) {
                                        autoLogin = false
                                        runCatching { VpnPrefs.setAutoLoginEnabled(prefs, false) }
                                        message = context.getString(R.string.vpn_auto_login_requires_save)
                                    } else {
                                        autoLogin = want
                                        lastAutoCode = ""
                                        runCatching { VpnPrefs.setAutoLoginEnabled(prefs, want) }
                                        if (want) persistCredentialsIfPossible()
                                    }
                                },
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
                            VpnSecureField(
                                state = radiusPasswordState,
                                label = stringResource(R.string.vpn_label_radius_password),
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
                            Text(
                                text = stringResource(R.string.vpn_cert_explanation),
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 4.dp, bottom = 16.dp),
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

@Composable
private fun VpnSecureField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colorScheme.surfaceContainer)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicSecureTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
                fontSize = 16.sp,
                color = colorScheme.onSurface,
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            cursorBrush = SolidColor(colorScheme.primary),
            decorator = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty()) {
                        Text(
                            text = label,
                            fontSize = 16.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}
