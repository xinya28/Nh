package io.github.xinya28.nnuhelper.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.net.DirectCheckResult
import io.github.xinya28.nnuhelper.net.DirectNetwork
import io.github.xinya28.nnuhelper.net.NetworkDiagnostics
import io.github.xinya28.nnuhelper.net.NetworkMode
import io.github.xinya28.nnuhelper.net.VpnCheckResult
import io.github.xinya28.nnuhelper.ui.components.AnimatedNotice
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.RotatingRefreshIcon
import io.github.xinya28.nnuhelper.ui.components.WarningCard
import io.github.xinya28.nnuhelper.ui.components.WarningLevel
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.PageStyleBackdrop
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.xinya28.nnuhelper.ui.components.StyleBasicComponent as BasicComponent
import io.github.xinya28.nnuhelper.ui.components.StyleButton as Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import io.github.xinya28.nnuhelper.ui.theme.StyledCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import io.github.xinya28.nnuhelper.ui.components.StyleSectionTitle as SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import io.github.xinya28.nnuhelper.ui.components.StyleTextButton as TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import io.github.xinya28.nnuhelper.ui.components.StyleArrowPreference as ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private const val EASYCONNECT_PKG = "com.sangfor.vpn.client.phone"
private const val VPN_PORTAL = "https://vpn.nnu.edu.cn"
private const val VPN_DEEPLINK = "sangfor://easyconnect/https://vpn.nnu.edu.cn"

private fun isEasyConnectInstalled(context: Context): Boolean = runCatching {
    context.packageManager.getPackageInfo(EASYCONNECT_PKG, 0)
    true
}.getOrDefault(false)

private fun launchVpn(context: Context): String {
    val deep = Intent(Intent.ACTION_VIEW, Uri.parse(VPN_DEEPLINK)).apply {
        setPackage(EASYCONNECT_PKG)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(deep) }.onSuccess { return "OK" }
    val launch = context.packageManager.getLaunchIntentForPackage(EASYCONNECT_PKG)
    if (launch != null) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(launch) }.onSuccess { return "OK" }
    }
    return "FAILED"
}

private fun openStore(context: Context) {
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$EASYCONNECT_PKG"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(market) }.onFailure {
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("$VPN_PORTAL/portal/"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(web) }
    }
}

/** 校园 VPN 二级页：SmallTitle + Card / BasicComponent / ArrowPreference 行，millet 排版。 */
@Composable
fun VpnScreen(
    state: AppState,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var overview by remember { mutableStateOf(runCatching { DirectNetwork(context).overview() }.getOrNull()) }
    var installed by remember { mutableStateOf(isEasyConnectInstalled(context)) }
    var directResult by remember { mutableStateOf<DirectCheckResult?>(null) }
    var vpnResult by remember { mutableStateOf<VpnCheckResult?>(null) }
    var checking by remember { mutableStateOf(false) }
    var launchedVpn by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(NetworkMode.load(context)) }
    var showVpnConfirm by remember { mutableStateOf(false) }
    var showSelfVpn by remember { mutableStateOf(false) }
    if (showSelfVpn) {
        SelfVpnScreen(onBack = { showSelfVpn = false })
        return
    }

    fun refreshOverview() {
        overview = runCatching { DirectNetwork(context).overview() }.getOrNull()
        installed = isEasyConnectInstalled(context)
        mode = NetworkMode.load(context)
    }

    fun runChecks() {
        if (checking) return
        checking = true
        refreshOverview()
        scope.launch {
            directResult = runCatching { NetworkDiagnostics.checkDirect(context) }.getOrNull()
            vpnResult = runCatching { NetworkDiagnostics.checkVpn(context) }.getOrNull()
            refreshOverview()
            checking = false
        }
    }

    LaunchedEffect(Unit) { runChecks() }

    DisposableEffect(lifecycleOwner, launchedVpn) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && launchedVpn) {
                launchedVpn = false
                hint = "已返回 NNU Helper，正在自动检测校园 VPN 与校园内网可达性…"
                scope.launch {
                    delay(1200)
                    runChecks()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    PageStyleBackdrop()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface
    Box(modifier = Modifier.fillMaxSize()) {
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
                    // ---------- 当前状态 ----------
                    item(key = "status") {
                        val ov = overview
                        SmallTitle(text = "当前状态", modifier = Modifier.padding(top = 6.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Privacy) },
                                title = "校园网直连（非 VPN）",
                                summary = when {
                                    ov == null -> "无法读取网络状态"
                                    ov.directAvailable -> "可用 · ${ov.directStatus?.interfaceName ?: "?"}（${ov.directStatus?.transport ?: "?"}）"
                                    else -> "不可用（未连接校园网 Wi-Fi / 蜂窝）"
                                },
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Privacy) },
                                title = "是否有非 VPN 网络",
                                summary = if (ov?.directAvailable == true) "有" else "无",
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.AuthCheck) },
                                title = "系统 VPN（默认网络）",
                                summary = when {
                                    ov == null -> "未知"
                                    ov.vpnActive -> "已接管 · ${ov.defaultStatus?.interfaceName ?: "?"}（${ov.defaultStatus?.transport ?: "?"}）"
                                    else -> "未开启 · 默认 ${ov.defaultStatus?.interfaceName ?: "无"}"
                                },
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Info) },
                                title = "EasyConnect 客户端",
                                summary = if (installed) "已安装（$EASYCONNECT_PKG）"
                                else "未检测到（受系统包可见性限制；如已安装请直接尝试唤起）",
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Theme) },
                                title = "当前网络模式",
                                summary = "${mode.label}（${mode.summary}）",
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.Check) },
                                title = "校园网直连检测",
                                summary = when {
                                    checking && directResult == null -> "检测中…"
                                    directResult?.reachable == true -> "可达 · ${directResult!!.summary}"
                                    directResult != null -> "不可达 · ${directResult!!.summary}"
                                    else -> "尚未检测"
                                },
                            )
                            BasicComponent(
                                startAction = { RowIcon(AppSymbol.AuthCheck) },
                                title = "VPN 内网检测（getLevel）",
                                summary = when {
                                    checking && vpnResult == null -> "检测中…"
                                    vpnResult?.reachable == true -> "可达 · ${vpnResult!!.summary}"
                                    vpnResult != null -> "不可达 · ${vpnResult!!.summary}"
                                    else -> "尚未检测"
                                },
                            )
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Button(
                                    onClick = { runChecks() },
                                    enabled = !checking,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    RotatingRefreshIcon(
                                        refreshing = checking,
                                        modifier = Modifier.size(16.dp),
                                        tint = colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    AnimatedContent(
                                        targetState = checking,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "vpnCheckLabel",
                                    ) { c ->
                                        Text(text = if (c) "检测中…" else "重新检测状态")
                                    }
                                }
                            }
                        }
                    }

                    // ---------- 自建 VPN ----------
                    item(key = "selfvpn") {
                        SmallTitle(text = "自建 VPN")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            ArrowPreference(
                                title = "自建校园 VPN",
                                summary = "实验功能：门户登录 + 自实现 L3IP TLS 隧道",
                                startAction = { RowIcon(AppSymbol.Privacy) },
                                onClick = { showSelfVpn = true },
                            )
                        }
                    }

                    // ---------- 连接校园 VPN ----------
                    item(key = "easyconnect") {
                        SmallTitle(text = "连接校园 VPN")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WarningCard(
                                message = "Android 同时只能有一个 VPN。连接校园 VPN（EasyConnect）会断开其它 VPN（如 yumebox），连接后如需上网请关闭校园 VPN 再开启原 VPN。",
                                level = WarningLevel.Notice,
                            )
                        }
                        Spacer(Modifier.size(8.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            ArrowPreference(
                                title = "连接校园 VPN",
                                summary = "唤起 EasyConnect，账号已记住，只需输入图形验证码",
                                startAction = { RowIcon(AppSymbol.Privacy) },
                                onClick = { showVpnConfirm = true },
                            )
                            ArrowPreference(
                                title = if (installed) "打开 EasyConnect 应用商店页" else "获取 EasyConnect",
                                summary = if (installed) "在应用商店查看 EasyConnect"
                                else "也可在 EasyConnect 门户下载：$VPN_PORTAL",
                                startAction = { RowIcon(AppSymbol.Info) },
                                onClick = { openStore(context) },
                            )
                        }
                        if (hint != null) {
                            AnimatedNotice(visible = true) {
                                Text(
                                    text = hint.orEmpty(),
                                    fontSize = 13.sp,
                                    color = colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = 12.dp),
                                )
                            }
                        }
                    }

                    // ---------- 使用说明 ----------
                    item(key = "help") {
                        SmallTitle(text = "使用说明")
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            Text(
                                text = "1. EasyConnect 已记住你的账号和密码，连接时只需输入 4 位图形验证码。\n" +
                                    "2. 点击「连接校园 VPN」会打开 EasyConnect 并带上服务器地址 $VPN_PORTAL，点击「连接」即可。\n" +
                                    "3. 连接成功后系统 VPN（tun0）接管全部流量，本应用的接口请求会走 VPN 通道访问校内服务。\n" +
                                    "4. 网络模式保持「自动」即可：有非 VPN 直连时优先直连校园网，否则退回默认 VPN 网络；也可在设置 → 网络 中手动切换为「校园 VPN」。\n" +
                                    "5. 断开校园 VPN 后，其它 VPN（如 yumebox）需要手动重新连接。",
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = colorScheme.onSurfaceContainerVariant,
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                            )
                            ArrowPreference(
                                title = "打开系统 VPN 设置",
                                summary = "在系统设置中查看与管理 VPN 配置",
                                startAction = { RowIcon(AppSymbol.Settings) },
                                onClick = {
                                    runCatching {
                                        val i = Intent(Settings.ACTION_VPN_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(i)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        if (showVpnConfirm) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showVpnConfirm = false },
                contentAlignment = Alignment.Center,
            ) {
                StyledCard(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "连接前请确认",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = "连接校园 VPN 会顶掉当前正在使用的 VPN（如 yumebox），依赖它上网的应用（包括本应用访问 GitHub 等）在校园 VPN 连接期间将无法联网。连接完成后如需恢复，请先断开校园 VPN 再重新开启原 VPN。",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = "取消",
                                onClick = { showVpnConfirm = false },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "继续连接",
                                onClick = {
                                    showVpnConfirm = false
                                    val result = launchVpn(context)
                                    when (result) {
                                        "OK" -> {
                                            launchedVpn = true
                                            hint = "已唤起 EasyConnect：账号已记住，只需输入图形验证码并点击「连接」。连接完成后返回本页会自动检测。"
                                        }
                                        "NOT_INSTALLED" -> {
                                            hint = "未安装 EasyConnect。请先安装深信服 EasyConnect（vpn.nnu.edu.cn 门户或应用商店）。"
                                        }
                                        else -> {
                                            hint = "无法唤起 EasyConnect，请手动打开 EasyConnect 并连接 $VPN_PORTAL。"
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                primary = true,
                            )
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
