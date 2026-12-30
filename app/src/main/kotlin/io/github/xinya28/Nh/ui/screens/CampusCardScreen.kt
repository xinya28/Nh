package io.github.xinya28.Nh.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.SecureScreenWhenSettled
import io.github.xinya28.Nh.ui.util.rememberSettledOnPage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.feature.card.CardController
import io.github.xinya28.Nh.feature.card.DealRecord
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.ui.component.ListLoadingIndicator
import io.github.xinya28.Nh.ui.component.MiuixSettingsCard
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.CardClickLock
import io.github.xinya28.Nh.ui.util.LocalCardClickLock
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
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.ResetScrollOnInactive
import io.github.xinya28.Nh.ui.theme.LocalMotion
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion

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
    embedded: Boolean = false,
    onOpenLogin: () -> Unit = {},
) {
    if (!embedded) {
        SecureScreenWhenSettled(pagerState, pagerPage)
    }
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
    val listState = rememberLazyListState()
    val plainScrollState = rememberScrollState()
    // 退出组件二级页后不保留上次滚动位置，下次进入从顶部开始。
    ResetScrollOnInactive(
        activeState = LocalScreenActive.current,
        scrollBehavior = scrollBehavior,
        lazyListState = listState,
        scrollState = plainScrollState,
    )
    // 校园码区块默认折叠；状态提升到页面层级保存，避免 LazyColumn 回收 item 时丢失。
    // 组件 Tab 切换分段时 ComponentsScreen 的 when(selected) 会销毁本页组合，
    // 因此同时用进程内记忆兜底，回到校园卡分段时保持展开/收起状态。
    var qrExpanded by rememberSaveable { mutableStateOf(CampusQrFoldMemory.expanded) }

    // 仅当已配置、已登录、真正停在校园卡页且校园码区块展开时才轮询二维码：
    // 展开/回到前台立即刷新，收起、离页、切后台或 Pager 滚动途中自动取消。
    CampusSettledEffects(
        controller = controller,
        configured = configured,
        loggedIn = state.loggedIn,
        serviceClosed = state.serviceClosed,
        pagerState = pagerState,
        pagerPage = pagerPage,
        qrExpanded = qrExpanded,
    )

    if (!configured) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(plainScrollState, overscrollEffect = null)
                .padding(top = topContentPadding)
                .padding(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            MiuixSettingsGroup(title = stringResource(R.string.card_api_title)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.card_api_not_configured),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.card_api_not_configured_desc),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollTopAppBar(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding),
        overscrollEffect = null,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        if (state.serviceClosed) {
            item(key = "service_closed") {
                WarningCard(
                    message = stringResource(R.string.card_service_closed_notice),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    level = WarningLevel.Notice,
                )
            }
        }
        if (state.loggedIn) {
            item(key = "qr") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 6.dp, bottom = 12.dp),
                ) {
                    CampusQrFoldSection(
                        controller = controller,
                        expanded = qrExpanded,
                        onExpandedChange = {
                            qrExpanded = it
                            CampusQrFoldMemory.expanded = it
                        },
                    )
                }
            }
            if (state.loading) {
                item(key = "loading") {
                    Column {
                        MiuixSettingsCard {
                            ListLoadingIndicator(label = stringResource(R.string.card_loading_info))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
            item(key = "balance") {
                MiuixSettingsGroup(title = stringResource(R.string.card_main_wallet_balance)) {
                    BalanceCard(controller = controller, scope = scope)
                }
            }
            item(key = "card_info") {
                MiuixSettingsGroup(title = stringResource(R.string.card_card_info)) {
                    CardInfoCard(
                        accName = state.accName,
                        studentId = state.studentId,
                        cardNum = state.cardNum,
                        accNum = state.accNum,
                    )
                }
            }
            item(key = "deals") {
                MiuixSettingsGroup(title = stringResource(R.string.card_recent_transactions)) {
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
                MiuixSettingsGroup(title = stringResource(R.string.card_login_session)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val notUpdatedText = stringResource(R.string.card_not_updated)
                        val lastUpdatedText = remember(state.lastUpdatedMs, notUpdatedText) {
                            state.lastUpdatedMs?.let { ts ->
                                AppStrings.get(
                                    R.string.card_last_updated,
                                    SimpleDateFormat("MM-dd HH:mm", Locale.US).format(Date(ts)),
                                )
                            } ?: notUpdatedText
                        }
                        Text(
                            text = lastUpdatedText,
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = stringResource(R.string.card_sign_out),
                            onClick = { controller.logout() },
                        )
                    }
                }
            }
        } else {
            item(key = "auth") {
                MiuixSettingsGroup(title = stringResource(R.string.card_unified_auth)) {
                    UnifiedAuthLoginCard(
                        loading = state.loading,
                        error = state.error,
                        notice = state.notice,
                        onLogin = onOpenLogin,
                    )
                }
            }
            item(key = "balance_disabled") {
                MiuixSettingsGroup(title = stringResource(R.string.card_main_wallet_balance)) {
                    DisabledSection(
                        lines = listOf(
                            stringResource(R.string.card_amount_placeholder),
                            stringResource(R.string.card_balance_source),
                        ),
                    )
                }
            }
            item(key = "card_disabled") {
                MiuixSettingsGroup(title = stringResource(R.string.card_card_info)) {
                    DisabledSection(
                        lines = listOf(
                            stringResource(R.string.card_disabled_name),
                            stringResource(R.string.card_disabled_account),
                            stringResource(R.string.card_disabled_card_no),
                        ),
                    )
                }
            }
            item(key = "deals_disabled") {
                MiuixSettingsGroup(title = stringResource(R.string.card_recent_transactions)) {
                    DisabledSection(lines = listOf(stringResource(R.string.card_no_transactions)))
                }
            }
            item(key = "tip") {
                Text(
                    text = stringResource(R.string.card_login_tip),
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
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
    serviceClosed: Boolean,
    pagerState: PagerState?,
    pagerPage: Int,
    qrExpanded: Boolean,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val sectionActiveState = LocalScreenActive.current
    val sectionActive = sectionActiveState.value
    val settled by rememberSettledOnPage(pagerState, pagerPage)
    val active = settled && sectionActive
    LaunchedEffect(configured, active) {
        if (!active) return@LaunchedEffect
        controller.refreshConfig()
        if (configured) controller.start()
    }
    // 休市时段（00:00–06:00）每 30 秒检测一次时间边界：期间 ensureFresh 只读缓存，
    // 跨过 06:00 后自动恢复真实刷新（无需用户操作或重进页面）。
    LaunchedEffect(configured, active, serviceClosed) {
        if (!configured || !active || !serviceClosed) return@LaunchedEffect
        while (true) {
            delay(30_000L)
            controller.ensureFresh(maxAgeMs = 0L)
        }
    }
    LaunchedEffect(configured, loggedIn, active, qrExpanded, lifecycleOwner) {
        if (!configured || !loggedIn || !active || !qrExpanded) return@LaunchedEffect
        // 仅在前台 STARTED、已登录且校园码区块展开时轮询；
        // 展开时立即强制刷新一次（绕过 10s 节流），之后每分钟刷新，收起或离页自动取消。
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            controller.refreshQr(force = true)
            while (true) {
                delay(60_000L)
                controller.refreshQr()
            }
        }
    }
}

/** 进程内记住校园码折叠状态，供分段切换销毁页面组合后恢复；进程重启后回到默认折叠。 */
private object CampusQrFoldMemory {
    var expanded: Boolean = false
}

/**
 * 校园码折叠区块：标题行样式与设置页 FoldablePreferenceSection 一致
 * （BasicComponent + 旋转 chevron + AnimatedVisibility 弹簧展开），
 * 但展开状态由页面层级持有，便于轮询副作用据此开关。
 */
@Composable
private fun CampusQrFoldSection(
    controller: CardController,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    val clickLock = LocalCardClickLock.current
    val motion = LocalMotion.current
    val reduceMotion = LocalReduceMotion.current
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = if (reduceMotion) snap() else motion.contentSpring,
        label = "campusQrFoldArrow",
    )
    BasicComponent(
        title = stringResource(R.string.card_campus_code),
        summary = stringResource(
            if (expanded) R.string.card_qr_collapse_hint else R.string.card_qr_expand_hint,
        ),
        endActions = {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronForward),
                contentDescription = if (expanded) stringResource(R.string.stg_collapse) else stringResource(R.string.stg_expand),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .size(18.dp)
                    .graphicsLayer { rotationZ = arrowRotation },
            )
        },
        onClick = {
            if (clickLock.tryAcquire(CardClickLock.ExpandWindowMillis)) {
                onExpandedChange(!expanded)
            }
        },
    )
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(
            animationSpec = if (reduceMotion) snap() else spring(
                motion.contentSpring.dampingRatio,
                motion.contentSpring.stiffness,
                IntSize.VisibilityThreshold,
            ),
            expandFrom = Alignment.Top,
        ) + fadeIn(
            if (reduceMotion) snap() else tween(motion.fastMs, easing = motion.enterEasing)
        ),
        exit = shrinkVertically(
            animationSpec = if (reduceMotion) snap() else spring(
                motion.hideSpring.dampingRatio,
                motion.hideSpring.stiffness,
                IntSize.VisibilityThreshold,
            ),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(
            if (reduceMotion) snap() else tween(motion.fastMs, easing = motion.exitEasing)
        ),
    ) {
        Column {
            CampusQrSection(controller = controller)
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
            text = stringResource(R.string.card_unified_auth_login_title),
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.card_unified_auth_desc),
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
            Text(
                text = if (loading) {
                    stringResource(R.string.card_fetching_card_info)
                } else {
                    stringResource(R.string.card_unified_auth_sign_in)
                },
            )
        }
        Text(
            text = stringResource(R.string.card_unified_auth_network_hint),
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
            text = stringResource(R.string.card_available_after_sign_in),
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
    val motion = LocalMotion.current
    val reduceMotion = LocalReduceMotion.current
    val fadeInSpec: FiniteAnimationSpec<Float> =
        if (reduceMotion) snap() else tween(motion.fastMs, easing = motion.enterEasing)
    val fadeOutSpec: FiniteAnimationSpec<Float> =
        if (reduceMotion) snap() else tween(motion.fastMs, easing = motion.exitEasing)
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
                    text = stringResource(R.string.card_main_wallet_balance),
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
                    transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) },
                    label = "refreshLabel",
                ) { refreshing ->
                    Text(
                        text = if (refreshing) {
                            stringResource(R.string.card_refreshing)
                        } else {
                            stringResource(R.string.card_refresh)
                        },
                    )
                }
            }
        }
        Text(
            text = if (state.hasWallet) {
                formatMoney(animatedBalance.toDouble())
            } else {
                stringResource(R.string.card_amount_placeholder)
            },
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Text(
            text = if (state.refreshing) {
                stringResource(R.string.card_refreshing_status)
            } else {
                stringResource(R.string.card_balance_source)
            },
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
        val nameLabel = stringResource(R.string.card_name)
        val accountLabel = stringResource(R.string.card_account)
        val cardNoLabel = stringResource(R.string.card_card_no)
        val rows = remember(accName, studentId, cardNum, accNum, nameLabel, accountLabel, cardNoLabel) {
            listOf(
                nameLabel to accName.ifBlank { "--" },
                accountLabel to maskStudent(studentId.ifBlank { accNum }),
                cardNoLabel to maskCard(cardNum),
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
                ListLoadingIndicator(label = stringResource(R.string.card_loading_deals))
            } else {
                val motion = LocalMotion.current
                val reduceMotion = LocalReduceMotion.current
                val fadeInSpec: FiniteAnimationSpec<Float> =
                    if (reduceMotion) snap() else tween(motion.fastMs, easing = motion.enterEasing)
                val fadeOutSpec: FiniteAnimationSpec<Float> =
                    if (reduceMotion) snap() else tween(motion.fastMs, easing = motion.exitEasing)
                AnimatedContent(
                    targetState = refreshing,
                    transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) },
                    label = "dealEmpty",
                ) { loading ->
                    Text(
                        text = if (loading) {
                            stringResource(R.string.card_loading_short)
                        } else {
                            stringResource(R.string.card_no_transactions)
                        },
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
