package io.github.xinya28.Nh.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.roundToInt
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.feature.water.UwcClient
import io.github.xinya28.Nh.feature.water.WaterCodeController
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.rememberPredictiveDismissState
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.util.PredictiveBackDialogOverlay
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.util.SecureScreen
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.ResetScrollOnInactive

/** 把剩余秒数格式化为 天/时:分:秒。 */
internal fun formatWaterRemain(remainSec: Long): String {
    val total = remainSec.coerceAtLeast(0L)
    val days = total / 86400L
    val h = (total % 86400L) / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (days > 0L) {
        if (days == 1L) {
            AppStrings.get(R.string.water_remain_one_day, h, m, s)
        } else {
            AppStrings.get(R.string.water_remain_days, days, h, m, s)
        }
    } else {
        "%02d:%02d:%02d".format(h, m, s)
    }
}

/** 有效时间文案：`10080 分钟（7 天）` / `120 分钟（2 小时）` / `90 分钟`。 */
internal fun formatWaterValidMinutes(minutes: Int): String = when {
    minutes > 0 && minutes % 1440 == 0 -> {
        val days = minutes / 1440
        if (days == 1) AppStrings.get(R.string.water_valid_min_one_day, minutes)
        else AppStrings.get(R.string.water_valid_min_days, minutes, days)
    }
    minutes > 0 && minutes % 60 == 0 -> {
        val hours = minutes / 60
        if (hours == 1) AppStrings.get(R.string.water_valid_min_one_hour, minutes)
        else AppStrings.get(R.string.water_valid_min_hours, minutes, hours)
    }
    minutes == 1 -> AppStrings.get(R.string.water_valid_min_one, minutes)
    else -> AppStrings.get(R.string.water_valid_min, minutes)
}

/**
 * 用水码页活跃态副作用：仅当所在 Tab / 组件子页活跃时推进秒级时钟并按需启动控制器。
 * 活跃状态在子组件内部读取，避免 WaterCodeScreen 整页随 Tab 切换重组。
 */
@Composable
private fun WaterScreenActiveEffects(
    screenActiveState: State<Boolean>,
    ticker: androidx.compose.runtime.MutableLongState,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // 组合期读取活跃状态：仅在主 Tab/组件子页切换时重组本薄壳，用于启停秒级时钟。
    val screenActive = screenActiveState.value
    LaunchedEffect(screenActive, lifecycleOwner) {
        if (!screenActive) return@LaunchedEffect
        val lifecycle = lifecycleOwner.lifecycle
        while (true) {
            val now = System.currentTimeMillis()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                ticker.longValue = now
            }
            // 对齐到下一个整秒边界，避免倒计时跳秒
            val rem = now % 1000L
            delay((1000L - rem).coerceIn(100L, 1000L))
        }
    }
    LaunchedEffect(screenActive, context) {
        if (screenActive) WaterCodeController.start(context)
    }
}

/**
 * 用水码页（生活用水 UWC WebApp）：
 * - 打开页面只「查询当前用水码」（queryRanCode，只读），不会自动获取；
 * - 「获取用水码」按钮由用户主动点击并二次确认后调用 createRanCode（会扣 1 次当日获取次数）。
 */
@Composable
fun WaterCodeScreen(
    onBack: () -> Unit = {},
    onOpenLogin: (() -> Unit)? = null,
    embedded: Boolean = false,
    scrollBehavior: ScrollBehavior? = null,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 24.dp,
) {
    if (!embedded) {
        SecureScreen()
    }
    val context = LocalContext.current
    val state by WaterCodeController.state.collectAsState()
    val screenActiveState = LocalScreenActive.current
    val ticker = remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showAcquireConfirm by remember { mutableStateOf(false) }
    // 记录本次确认弹窗是否来自「重新申请用水码」场景，用于切换标题 / 正文 / 确认按钮文案
    var acquireConfirmIsReapply by remember { mutableStateOf(false) }

    // 活跃状态读取与时钟/启动副作用收窄到子组件：子页/主 Tab 切换只重组该薄壳，不波及整页列表。
    WaterScreenActiveEffects(
        screenActiveState = screenActiveState,
        ticker = ticker,
    )

    // 独立页面使用预测性返回跟手预览（嵌入组件页时由外层组件二级页统一处理，避免重复抢占）。
    val reduceMotion = LocalReduceMotion.current
    val pageDismiss = rememberPredictiveDismissState(enabled = !embedded) { onBack() }
    val pagePresence: () -> Float = {
        if (embedded || reduceMotion) 1f else pageDismiss.presence.coerceIn(0f, 1f)
    }
    val fallbackScrollBehavior = MiuixScrollBehavior()
    val activeScrollBehavior = scrollBehavior ?: fallbackScrollBehavior
    val listState = rememberLazyListState()
    // 退出组件二级页后不保留上次滚动位置，下次进入从顶部开始。
    ResetScrollOnInactive(
        activeState = screenActiveState,
        scrollBehavior = activeScrollBehavior,
        lazyListState = listState,
    )
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur && !embedded)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface

    val code = state.code
    // 生活用水码为 8 位数字：按官方页面拆成前 4 位 + 空格 + 后 4 位展示，占位也保持 8 位宽度。
    val displayCode = remember(code) {
        when {
            code == null -> "———— ————"
            code.length == 8 -> "${code.take(4)} ${code.drop(4)}"
            code.length > 4 -> "${code.dropLast(4)} ${code.takeLast(4)}"
            else -> code
        }
    }
    val expireAt = state.expireAtMillis
    // derivedStateOf：每秒 tick 时重新计算，但只有「过期」翻转才触发整页重组
    val expired by remember(code, expireAt) {
        derivedStateOf { code != null && (expireAt == null || ticker.value >= expireAt) }
    }
    val busy = state.loading || state.acquiring
    val hasValidCode = code != null && !expired
    val needAcquire = code == null && !busy && state.needAcquire && state.error == null

    val listPrefix = stringResource(R.string.water_list_prefix)
    val listSep = stringResource(R.string.water_list_sep)
    val waterLinkLabel = stringResource(R.string.water_clip_label)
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
                            title = stringResource(R.string.water_title),
                            scrollBehavior = activeScrollBehavior,
                            contentScrolledSignal = { listState.canScrollBackward },
                            navigationIcon = {
                                BarIconButton(
                                    icon = AppSymbol.Back,
                                    contentDescription = stringResource(R.string.water_back),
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
                val listTopPadding = if (embedded) {
                    topContentPadding + 12.dp
                } else {
                    padding.calculateTopPadding() + 12.dp
                }
                val listBottomPadding = if (embedded) {
                    bottomContentPadding + 28.dp
                } else {
                    bottomInset + 28.dp
                }
                if (!state.configured) {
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
                        item(key = "unconfigured") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                WarningCard(
                                    message = stringResource(R.string.water_api_not_configured),
                                    level = WarningLevel.Error,
                                )
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = stringResource(R.string.water_not_configured_hint),
                                        fontSize = 14.sp,
                                        lineHeight = 21.sp,
                                        color = colorScheme.onSurfaceContainerVariant,
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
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
                        // ---------- 用水码卡片（仅标题 + 大字码） ----------
                        item(key = "code") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.water_current_code),
                                        fontSize = 13.sp,
                                        color = colorScheme.onSurfaceVariantSummary,
                                    )
                                    // 按可用宽度估算字号：8 位数字 + 空格在 56sp 内尽量放大，窄屏自动收缩不换行。
                                    BoxWithConstraints(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val glyphs = displayCode.length.coerceAtLeast(1).toFloat()
                                        val fitSp = (maxWidth.value / (glyphs * 0.6f)).coerceIn(22f, 56f)
                                        val codeSize = if (code == null) 32.sp else fitSp.sp
                                        Text(
                                            text = displayCode,
                                            fontSize = codeSize,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = when {
                                                code == null || expired -> colorScheme.onSurfaceVariantSummary
                                                else -> colorScheme.primary
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (code == null) {
                                        Text(
                                            text = when {
                                                state.acquiring -> stringResource(R.string.water_acquiring_code)
                                                state.loading -> stringResource(R.string.water_querying_current)
                                                needAcquire -> stringResource(R.string.water_no_valid_code)
                                                state.error != null -> stringResource(R.string.water_query_failed)
                                                else -> stringResource(R.string.water_no_code_yet)
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }

                        // ---------- 信息卡片（倒计时、进度条、有效期/次数） ----------
                        item(key = "info") {
                            val showInfo = code != null || state.validMinutes?.let { it > 0 } == true ||
                                state.usableTimes?.let { it > 0 } == true || state.remainTimes != null ||
                                state.intervalSeconds?.let { it > 0 } == true
                            if (showInfo) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(top = 12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        if (code != null) {
                                            if (state.acquiring) {
                                                Text(
                                                    text = stringResource(R.string.water_acquiring_new),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colorScheme.onSurface,
                                                )
                                            } else if (state.loading) {
                                                Text(
                                                    text = stringResource(R.string.water_querying),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colorScheme.onSurface,
                                                )
                                            } else if (expired) {
                                                Text(
                                                    text = stringResource(R.string.water_expired),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colorScheme.error,
                                                )
                                            }
                                            // 叶子 composable：只有倒计时/有效期进度条每秒重组
                                            WaterDurationSection(
                                                expireAt = expireAt,
                                                validMinutes = state.validMinutes,
                                                ticker = ticker,
                                            )
                                            WaterUsesSection(usableTimes = state.usableTimes)
                                        }
                                        val meta = buildList {
                                            state.validMinutes?.takeIf { it > 0 }?.let {
                                                add(stringResource(R.string.water_meta_valid, formatWaterValidMinutes(it)))
                                            }
                                            state.usableTimes?.takeIf { it > 0 }?.let {
                                                add(
                                                    if (code != null) stringResource(R.string.water_meta_usable, it)
                                                    else stringResource(R.string.water_usable_per_code, it),
                                                )
                                            }
                                            state.remainTimes?.let { add(stringResource(R.string.water_remain_times, it)) }
                                            state.intervalSeconds?.takeIf { it > 0 }?.let {
                                                add(stringResource(R.string.water_interval, it))
                                            }
                                        }
                                        if (meta.isNotEmpty()) {
                                            Text(
                                                text = meta.joinToString(" · "),
                                                fontSize = 12.sp,
                                                color = colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // ---------- 操作 ----------
                        item(key = "actions") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { WaterCodeController.refresh(force = true) },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    cornerRadius = 16.dp,
                                ) {
                                    Text(
                                        if (code == null) stringResource(R.string.water_action_query)
                                        else stringResource(R.string.water_action_refresh),
                                    )
                                }
                                // 始终提供获取 / 重新申请入口：有有效码时为「重新申请用水码」，无码或已过期时为「获取用水码」。
                                Button(
                                    onClick = {
                                        AppLogger.i("WCDialog", if (hasValidCode) "click reapply btn" else "click acquire btn")
                                        if (state.remainTimes == 0) {
                                            // 今日获取次数已用完：不发请求，直接在页面提示
                                            WaterCodeController.acquire()
                                        } else {
                                            acquireConfirmIsReapply = hasValidCode
                                            showAcquireConfirm = true
                                        }
                                    },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    cornerRadius = 16.dp,
                                ) {
                                    Text(
                                        when {
                                            state.acquiring -> stringResource(R.string.water_action_getting)
                                            hasValidCode -> stringResource(R.string.water_action_reapply)
                                            else -> stringResource(R.string.water_action_acquire)
                                        },
                                    )
                                }
                                if (state.needsCardLogin && onOpenLogin != null) {
                                    Button(
                                        onClick = onOpenLogin,
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        cornerRadius = 16.dp,
                                    ) {
                                        Text(stringResource(R.string.water_action_campus_card_login))
                                    }
                                }
                                // 次级操作：两列等宽、统一高度/圆角/间距，长文案缩小字号并允许内边距自适应。
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val secondaryTextStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    val secondaryMargin = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                                    TextButton(
                                        text = stringResource(R.string.water_action_open_official),
                                        onClick = { openUrl(context, UwcClient.WEBAPP_URL) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        cornerRadius = 16.dp,
                                        insideMargin = secondaryMargin,
                                        textStyle = secondaryTextStyle,
                                    )
                                    TextButton(
                                        text = stringResource(R.string.water_action_copy_link),
                                        onClick = { copyText(context, waterLinkLabel, UwcClient.WEBAPP_URL) },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        cornerRadius = 16.dp,
                                        insideMargin = secondaryMargin,
                                        textStyle = secondaryTextStyle,
                                    )
                                }
                            }
                        }

                        state.error?.let { err ->
                            item(key = "error") {
                                WarningCard(
                                    message = err,
                                    level = WarningLevel.Error,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(top = 12.dp),
                                )
                            }
                        }
                        state.acquireError?.let { err ->
                            item(key = "acquireError") {
                                WarningCard(
                                    message = err,
                                    level = WarningLevel.Error,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(top = 12.dp),
                                )
                            }
                        }

                        if (needAcquire) {
                            item(key = "empty") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(top = 12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.water_empty_title),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colorScheme.onSurface,
                                        )
                                        val remainSuffix = state.remainTimes?.let {
                                            stringResource(R.string.water_empty_remain_suffix, it)
                                        } ?: ""
                                        val emptyLimits = buildList {
                                            state.usableTimes?.takeIf { it > 0 }?.let {
                                                add(stringResource(R.string.water_usable_per_code, it))
                                            }
                                            state.validMinutes?.takeIf { it > 0 }?.let {
                                                add(stringResource(R.string.water_meta_valid, formatWaterValidMinutes(it)))
                                            }
                                        }.joinToString(listSep, prefix = listPrefix) { it }
                                        Text(
                                            text = stringResource(R.string.water_empty_desc, remainSuffix, emptyLimits),
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            color = colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "footnote") {
                            Text(
                                text = stringResource(R.string.water_footnote),
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 12.dp),
                            )
                        }
                    }
                }
            }
        }

        if (showAcquireConfirm) {
            val remain = state.remainTimes
            val validMin = state.validMinutes
            val usable = state.usableTimes
            val cost = if (remain != null) {
                stringResource(R.string.water_confirm_cost_remain, remain)
            } else {
                stringResource(R.string.water_confirm_cost)
            }
            val limits = buildList {
                usable?.takeIf { it > 0 }?.let {
                    add(stringResource(R.string.water_usable_per_code, it))
                }
                validMin?.takeIf { it > 0 }?.let {
                    add(stringResource(R.string.water_meta_valid, formatWaterValidMinutes(it)))
                }
            }.joinToString(listSep, prefix = listPrefix) { it }
            val reapply = acquireConfirmIsReapply
            val summary = buildString {
                append(
                    stringResource(
                        if (reapply) R.string.water_reapply_confirm_desc else R.string.water_confirm_desc,
                        cost,
                        limits,
                    ),
                )
                if (remain != null && remain in 1..3) {
                    append(stringResource(R.string.water_confirm_remain_warning, remain))
                }
            }
            PredictiveBackDialogOverlay(onDismiss = { showAcquireConfirm = false }) {
                Card(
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
                            text = stringResource(
                                if (reapply) R.string.water_reapply_confirm_title else R.string.water_confirm_title,
                            ),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = summary,
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(R.string.water_cancel),
                                onClick = { showAcquireConfirm = false },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(
                                    if (reapply) R.string.water_confirm_reapply else R.string.water_confirm_acquire,
                                ),
                                onClick = {
                                    showAcquireConfirm = false
                                    WaterCodeController.acquire()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 剩余有效时长区块（叶子节点）：只有这里读取 ticker，每秒仅重组这一段。
 *
 * 进度条比例 = (expireAtMillis - now) / (validMinutes * 60_000)，clamp 到 0..1；
 * 已过期时 remain 为 0、比例为 0；缺少 validMinutes 时退化为“有效则满格、过期则 0”。
 */
@Composable
private fun WaterDurationSection(
    expireAt: Long?,
    validMinutes: Int?,
    ticker: State<Long>,
) {
    val now = ticker.value
    val remainMs = if (expireAt != null) (expireAt - now).coerceAtLeast(0L) else 0L
    val remainSec = remainMs / 1000L
    val totalMs = (validMinutes ?: 0).coerceAtLeast(0) * 60_000L
    val ratio = when {
        expireAt == null -> 0f
        totalMs > 0L -> (remainMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
        else -> if (remainMs > 0L) 1f else 0f
    }
    val percent = (ratio * 100f).roundToInt().coerceIn(0, 100)
    val trackColor = colorScheme.onSurface.copy(alpha = 0.12f)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.water_progress_duration_label),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.water_progress_percent, percent),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier.fillMaxWidth(),
            colors = ProgressIndicatorDefaults.progressIndicatorColors(
                foregroundColor = colorScheme.primary,
                backgroundColor = trackColor,
            ),
            height = 8.dp,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.water_remain_prefix, formatWaterRemain(remainSec)),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            validMinutes?.takeIf { it > 0 }?.let {
                Text(
                    text = stringResource(R.string.water_meta_valid, formatWaterValidMinutes(it)),
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/**
 * 剩余可用次数区块：接口未返回“总次数”，以 API 默认上限 30 次为基准，
 * 取 maxOf(30, usableTimes) 作为分母（次数很大时不会超过 100%），clamp 0..1。
 */
@Composable
private fun WaterUsesSection(usableTimes: Int?) {
    val base = maxOf(30, usableTimes ?: 0)
    val ratio = if (usableTimes == null) {
        0f
    } else {
        (usableTimes.toFloat() / base.toFloat()).coerceIn(0f, 1f)
    }
    val trackColor = colorScheme.onSurface.copy(alpha = 0.12f)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.water_progress_uses_label),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = if (usableTimes != null) {
                    stringResource(R.string.water_progress_uses_value, usableTimes)
                } else {
                    stringResource(R.string.water_progress_uses_unknown)
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (usableTimes == null) colorScheme.onSurfaceVariantSummary else colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier.fillMaxWidth(),
            colors = ProgressIndicatorDefaults.progressIndicatorColors(
                foregroundColor = colorScheme.primary,
                backgroundColor = trackColor,
            ),
            height = 8.dp,
        )
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val desc = android.content.ClipDescription(
        label,
        arrayOf(android.content.ClipDescription.MIMETYPE_TEXT_PLAIN),
    ).apply {
        extras = android.os.PersistableBundle().apply {
            putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    cm.setPrimaryClip(ClipData(desc, ClipData.Item(text)))
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(i)
    }
}
