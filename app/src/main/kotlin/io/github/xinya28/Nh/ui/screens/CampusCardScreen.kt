package io.github.xinya28.Nh.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import io.github.xinya28.Nh.ui.util.SecureScreenWhenSettled
import io.github.xinya28.Nh.ui.util.rememberSettledOnPage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.feature.auth.AuthWebMode
import io.github.xinya28.Nh.feature.auth.UnifiedAuthWebViewDialog
import io.github.xinya28.Nh.feature.card.CardController
import io.github.xinya28.Nh.feature.card.DealRecord
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.ui.component.ListLoadingIndicator
import io.github.xinya28.Nh.ui.component.MiuixSettingsCard
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import io.github.xinya28.Nh.ui.util.RotatingRefreshIcon
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberAnimatedFloat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 校园卡页：
 * - 未登录：统一身份认证登录入口；余额/卡信息/交易记录区块灰显（不隐藏，标注「登录后可用」）。
 * - 已登录：余额、卡片信息、最近交易、刷新、退出。
 * 校园卡只保存 WebView 统一认证后拿到的 etToken 会话，不保存查询密码。
 *
 * pagerState/pagerPage 用于识别页面是否真正停留在本页：路过（滚动经过）时不加 FLAG_SECURE、
 * 不启动二维码轮询，避免 Pager 动画帧中的窗口重排与网络/状态更新导致的掉帧。
 */
@Composable
fun CampusCardScreen(
    scrollBehavior: ScrollBehavior,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 24.dp,
    pagerState: PagerState? = null,
    pagerPage: Int = 2,
) {
    SecureScreenWhenSettled(pagerState, pagerPage)
    val context = LocalContext.current
    val appContext = context.applicationContext
    ApiConfigStore.bind(appContext)
    val apiConfig by ApiConfigStore.state.collectAsState()
    val configured = remember(apiConfig) {
        ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.CARD)
    }
    val controller = remember { CardController.shared(context) }
    val scope = rememberCoroutineScope()
    val state = controller.state
    var showAuth by remember { mutableStateOf(false) }

    // 仅当已配置、已登录且真正停在校园卡页时才轮询二维码：
    // 进入/回到前台立即刷新，离页、切后台或 Pager 滚动途中自动取消。
    CampusSettledEffects(
        controller = controller,
        configured = configured,
        loggedIn = state.loggedIn,
        pagerState = pagerState,
        pagerPage = pagerPage,
    )

    if (!configured) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(top = topContentPadding)
                .padding(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            MiuixSettingsGroup(title = "校园卡接口") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "校园卡接口未配置",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "未找到南师大校园卡接口配置，请重新安装应用或清除应用数据后重试。",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollTopAppBar(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding),
        overscrollEffect = null,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        if (state.loggedIn) {
            item(key = "qr") {
                MiuixSettingsGroup(title = "校园码") {
                    CampusQrSection(controller = controller)
                }
            }
            if (state.loading) {
                item(key = "loading") {
                    Column {
                        MiuixSettingsCard {
                            ListLoadingIndicator(label = "正在加载校园卡信息…")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
            item(key = "balance") {
                MiuixSettingsGroup(title = "主钱包余额") {
                    BalanceCard(controller = controller, scope = scope)
                }
            }
            item(key = "card_info") {
                MiuixSettingsGroup(title = "卡片信息") {
                    CardInfoCard(
                        accName = state.accName,
                        studentId = state.studentId,
                        cardNum = state.cardNum,
                        accNum = state.accNum,
                    )
                }
            }
            item(key = "deals") {
                MiuixSettingsGroup(title = "最近交易") {
                    DealsCard(deals = state.deals, refreshing = state.refreshing)
                }
            }
            if (state.error != null) {
                item(key = "error") {
                    WarningCard(
                        message = state.error ?: "",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        level = WarningLevel.Error,
                    )
                }
            }
            if (state.notice != null) {
                item(key = "notice") {
                    Text(
                        text = state.notice ?: "",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
            }
            item(key = "session") {
                MiuixSettingsGroup(title = "登录会话") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val lastUpdatedText = remember(state.lastUpdatedMs) {
                            state.lastUpdatedMs?.let { ts ->
                                "最近更新：${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ts))}"
                            } ?: "尚未更新"
                        }
                        Text(
                            text = lastUpdatedText,
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "退出登录",
                            onClick = { controller.logout() },
                        )
                    }
                }
            }
        } else {
            item(key = "auth") {
                MiuixSettingsGroup(title = "统一身份认证") {
                    UnifiedAuthLoginCard(
                        loading = state.loading,
                        error = state.error,
                        notice = state.notice,
                        onLogin = { showAuth = true },
                    )
                }
            }
            item(key = "balance_disabled") {
                MiuixSettingsGroup(title = "主钱包余额") {
                    DisabledSection(
                        lines = listOf("¥ --.--", "余额与流水来自校园卡服务"),
                    )
                }
            }
            item(key = "card_disabled") {
                MiuixSettingsGroup(title = "卡片信息") {
                    DisabledSection(
                        lines = listOf("姓名  --", "账号  --", "卡号  --"),
                    )
                }
            }
            item(key = "deals_disabled") {
                MiuixSettingsGroup(title = "最近交易") {
                    DisabledSection(lines = listOf("暂无交易记录"))
                }
            }
            item(key = "tip") {
                Text(
                    text = "登录后可查看余额、卡片信息与交易记录；电费查询无需登录，可直接使用。",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }

    if (showAuth) {
        UnifiedAuthWebViewDialog(
            mode = AuthWebMode.Card,
            onResult = { result ->
                scope.launch {
                    controller.loginWithWebToken(result.etToken, result.accNum, result.epid)
                    if (controller.state.loggedIn) showAuth = false
                }
            },
            onDismiss = { showAuth = false },
        )
    }
}

/**
 * 校园卡页停留在本页时才执行的副作用：
 * - Pager 稳定停在校园卡页后才初始化状态（路过时不触发 controller.start()）；
 * - 已配置、已登录且停在本页时才轮询二维码：进入/回到前台立即刷新，离页、切后台
 *   或 Pager 滚动途中自动取消。路过校园卡页不启动、不发请求。
 */
@Composable
private fun CampusSettledEffects(
    controller: CardController,
    configured: Boolean,
    loggedIn: Boolean,
    pagerState: PagerState?,
    pagerPage: Int,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val settled by rememberSettledOnPage(pagerState, pagerPage)
    LaunchedEffect(configured, settled) {
        if (!settled) return@LaunchedEffect
        controller.refreshConfig()
        if (configured) controller.start()
    }
    LaunchedEffect(configured, loggedIn, settled, lifecycleOwner) {
        if (!configured || !loggedIn || !settled) return@LaunchedEffect
        // 仅在前台 STARTED 且已登录时轮询；进入 / 回到前台立即刷新，离页或切后台自动取消。
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                controller.refreshQr()
                delay(60_000L)
            }
        }
    }
}

/** 仅该区块读取 [CardController.qrState]，二维码每分钟刷新不会触发整个校园卡页重组。 */
@Composable
private fun CampusQrSection(controller: CardController) {
    val qr = controller.qrState
    val scope = rememberCoroutineScope()
    CampusQrCard(
        code = qr.code,
        loading = qr.loading,
        error = qr.error,
        onRefresh = { scope.launch { controller.refreshQr(force = true) } },
    )
}

@Composable
private fun UnifiedAuthLoginCard(
    loading: Boolean,
    error: String?,
    notice: String?,
    onLogin: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "统一身份认证登录",
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Text(
            text = "通过学校统一身份认证登录校园卡服务，本应用不保存统一认证密码。点击后在内嵌页面完成登录，检测到会话（etToken）后自动返回。",
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        if (error != null) {
            Text(
                text = error,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.error,
            )
        }
        if (notice != null) {
            Text(
                text = notice,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.primary,
            )
        }
        Button(
            onClick = onLogin,
            enabled = !loading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = if (loading) "正在获取校园卡信息…" else "统一认证登录")
        }
        Text(
            text = "登录接口走校园网直连（非 VPN）；若未连接校园网会提示无法直连。",
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

/** 未登录时的灰色禁用区块：保留布局，不显示真实数据。 */
@Composable
private fun DisabledSection(
    lines: List<String>,
) {
    val mutedBody = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        lines.forEachIndexed { index, line ->
            Text(
                text = line,
                fontSize = if (index == 0) 20.sp else 14.sp,
                color = mutedBody,
            )
        }
        Text(
            text = "登录后可用",
            fontSize = 12.sp,
            color = mutedBody,
        )
    }
}

@Composable
private fun BalanceCard(
    controller: CardController,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val state = controller.state
    val animatedBalance = rememberAnimatedFloat(if (state.hasWallet) state.balance.toFloat() else 0f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "主钱包余额",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                if (state.accName.isNotBlank()) {
                    Text(
                        text = state.accName,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            Button(
                onClick = { scope.launch { controller.refresh() } },
                enabled = !state.refreshing,
            ) {
                RotatingRefreshIcon(
                    refreshing = state.refreshing,
                    modifier = Modifier.size(16.dp),
                    tint = MiuixTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                AnimatedContent(
                    targetState = state.refreshing,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "refreshLabel",
                ) { refreshing ->
                    Text(text = if (refreshing) "刷新中" else "刷新")
                }
            }
        }
        Text(
            text = if (state.hasWallet) formatMoney(animatedBalance.toDouble()) else "¥ --.--",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Text(
            text = if (state.refreshing) "刷新中…" else "余额与流水来自校园卡服务",
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun CardInfoCard(
    accName: String,
    studentId: String,
    cardNum: String?,
    accNum: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val rows = remember(accName, studentId, cardNum, accNum) {
            listOf(
                "姓名" to accName.ifBlank { "--" },
                "账号" to maskStudent(studentId.ifBlank { accNum }),
                "卡号" to maskCard(cardNum),
            )
        }
        rows.forEach { (label, value) ->
            InfoRow(label = label, value = value)
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    BasicComponent(title = label, summary = value)
}

@Composable
private fun DealsCard(deals: List<DealRecord>, refreshing: Boolean) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (deals.isEmpty()) {
            if (refreshing) {
                ListLoadingIndicator(label = "正在加载交易记录…")
            } else {
                AnimatedContent(
                    targetState = refreshing,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "dealEmpty",
                ) { loading ->
                    Text(
                        text = if (loading) "加载中…" else "暂无交易记录",
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            deals.forEach { deal ->
                DealRow(deal)
            }
        }
    }
}

@Composable
private fun DealRow(deal: DealRecord) {
    BasicComponent(
        title = deal.displayTitle,
        summary = deal.displaySubtitle,
        endActions = {
            Text(
                text = deal.amountText,
                fontSize = 15.sp,
                color = if (deal.isIncome) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
            )
        },
    )
}

private fun formatMoney(value: Double): String = "¥%.2f".format(Locale.US, value)

private fun maskCard(cardNum: String?): String {
    val s = cardNum?.trim().orEmpty()
    if (s.isEmpty()) return "--"
    if (s.length <= 4) return "****"
    return s.take(4) + "****" + s.takeLast(4)
}

private fun maskStudent(id: String): String {
    val s = id.trim()
    if (s.isEmpty()) return "--"
    if (s.length <= 4) return s
    return s.take(2) + "****" + s.takeLast(2)
}
