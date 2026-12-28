package io.github.xinya28.Nh.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.electric.ElectricRepository
import io.github.xinya28.Nh.electric.ElectricStore
import io.github.xinya28.Nh.feature.auth.AuthConfig
import io.github.xinya28.Nh.feature.auth.AuthSessionStore
import io.github.xinya28.Nh.feature.card.CardController
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.feature.schedule.ScheduleController
import io.github.xinya28.Nh.feature.schedule.ScheduleCourse
import io.github.xinya28.Nh.feature.schedule.SchedulePeriod
import io.github.xinya28.Nh.feature.schedule.ScheduleUiState
import io.github.xinya28.Nh.feature.water.WaterCodeController
import io.github.xinya28.Nh.feature.water.WaterCodeState
import io.github.xinya28.Nh.ui.component.DataSummaryCard
import io.github.xinya28.Nh.ui.component.HeroStatus
import io.github.xinya28.Nh.ui.component.StatusHeroCard
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import io.github.xinya28.Nh.ui.util.AboutPhoneUtils
import io.github.xinya28.Nh.ui.util.SecureScreen
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberTickerMillis
import io.github.xinya28.Nh.ui.icons.AppSymbol
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import io.github.xinya28.Nh.ui.util.LocalScreenActive

/** 首页自动刷新：定时检查各数据源是否过期（校园卡 10 分钟内不重复请求；电费 6 小时；课表 12 小时）。 */
private const val HOME_REFRESH_INTERVAL_MS = 60_000L
private const val CARD_AUTO_REFRESH_MAX_AGE_MS = 10 * 60_000L

/** 首页下拉显示校园码：松手触发的有效下拉距离阈值（已按阻尼系数折算后的距离）。 */
private val HOME_PULL_QR_THRESHOLD = 130.dp

/** 下拉距离阻尼系数：手指实际下滑距离折算为内容下移 / 有效下拉距离的比例。 */
private const val HOME_PULL_DAMPING = 0.55f

/** 下拉预览出现时刷新二维码的节流间隔（与校园码页 10s 节流一致，避免每帧 / 反复下拉重复请求）。 */
private const val HOME_PULL_QR_REFRESH_THROTTLE_MS = 10_000L

/**
 * 统一刷新首页四类数据：
 * - 校园卡：CardController 共享状态（已登录且缓存过期时静默刷新，最多 15 秒一次）；
 * - 课表：ScheduleController 共享状态（内部按 12 小时 TTL 自动刷新；force 时立即刷新）；
 * - 电费：ElectricRepository（force 时立即刷新并受 30 秒节流；否则仅缓存过期时刷新）；
 * - 用水码：WaterCodeController（后台循环自动查询；force 时立即查询）。
 */
private val homeRefreshMutex = Mutex()

private suspend fun refreshHomeData(context: Context, force: Boolean) = homeRefreshMutex.withLock {
    val app = context.applicationContext
    if (ApiConfigStore.isFeatureConfigured(app, ApiFeature.CARD)) {
        CardController.shared(app).ensureFresh(
            maxAgeMs = if (force) 0L else CARD_AUTO_REFRESH_MAX_AGE_MS,
        )
    }
    if (ApiConfigStore.isFeatureConfigured(app, ApiFeature.SCHEDULE)) {
        val schedule = ScheduleController.shared(app)
        schedule.ensureFresh()
        if (force) schedule.refresh()
    }
    if (ApiConfigStore.isFeatureConfigured(app, ApiFeature.ELECTRICITY)) {
        if (force) ElectricRepository.refreshNow(app) else ElectricRepository.refreshIfStale(app)
    }
    if (ApiConfigStore.isFeatureConfigured(app, ApiFeature.WATER)) {
        WaterCodeController.start(app)
        if (force) WaterCodeController.refresh(force = true)
    }
}

/** 用水码 8 位数字按 前 4 位 + 空格 + 后 4 位展示。 */
private fun formatWaterCode(code: String): String = when {
    code.length == 8 -> "${code.take(4)} ${code.drop(4)}"
    code.length > 4 -> "${code.dropLast(4)} ${code.takeLast(4)}"
    else -> code
}

private val ClockRegex = Regex("""^(\d{1,2}):(\d{2})""")

/** 解析 "HH:mm" 为当天分钟数；格式异常返回 null。 */
private fun parseClockMinutes(text: String): Int? {
    val m = ClockRegex.find(text.trim()) ?: return null
    val h = m.groupValues[1].toIntOrNull() ?: return null
    val min = m.groupValues[2].toIntOrNull() ?: return null
    if (h !in 0..23 || min !in 0..59) return null
    return h * 60 + min
}

/** 预解析后的节次时间区间（分钟数），避免每次刷新重复解析与创建正则。 */
private class PeriodRange(val index: Int, val start: Int, val end: Int)

private fun parsePeriodRanges(periods: List<SchedulePeriod>): List<PeriodRange> =
    periods.mapNotNull { p ->
        val start = parseClockMinutes(p.start) ?: return@mapNotNull null
        val end = parseClockMinutes(p.end) ?: return@mapNotNull null
        PeriodRange(p.index, start, end)
    }

/**
 * 当前正在上的课程：用真实 currentWeek（而非用户浏览的 week）取今天课程，
 * 按 periods 的起止时间判断当前节次，再取 startPeriod 排序第一门覆盖该节次的课程。
 * periods 为空或无法解析时间时返回 null。
 */
private fun currentCourseAt(
    state: ScheduleUiState,
    periods: List<PeriodRange>,
    now: LocalDateTime,
): ScheduleCourse? {
    if (periods.isEmpty()) return null
    val minute = now.hour * 60 + now.minute
    val activePeriod = periods.firstOrNull { minute in it.start..it.end }?.index ?: return null
    return state.todayCourses(state.currentWeek, now.dayOfWeek.value)
        .firstOrNull { activePeriod in it.startPeriod..it.endPeriod }
}

/** 卡片副文本使用的精简错误：只取首行并限制长度，避免过长堆叠。 */
private fun shortErrorText(message: String?, fallback: String): String {
    val line = message?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() } ?: return fallback
    return if (line.length > 28) line.take(28) + "…" else line
}

/** 两张统计小卡的固定高度：替代 IntrinsicSize.Min 等高测量，避免测量期反复 intrinsic 传递。 */
private val SummaryCardHeight = 128.dp

/**
 * 「今日课程」小卡：把 ticker / 当前课程 derivedStateOf 收敛到叶子，
 * 当前课程变化时只重组这张卡，不波及整页 LazyColumn。
 */
@Composable
private fun TodayCourseCard(
    scheduleController: ScheduleController,
    scheduleConfigured: Boolean,
    ticker: State<Long>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheduleState = scheduleController.state
    val periodRanges = remember(scheduleState.periods) { parsePeriodRanges(scheduleState.periods) }
    val scheduleReady = scheduleConfigured && scheduleState.loggedIn && scheduleState.periods.isNotEmpty()
    val currentCourseName by remember(scheduleConfigured, scheduleState, periodRanges) {
        derivedStateOf {
            if (!scheduleConfigured || !scheduleState.loggedIn || scheduleState.periods.isEmpty()) {
                null
            } else {
                val now = Instant.ofEpochMilli(ticker.value)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime()
                currentCourseAt(scheduleState, periodRanges, now)
                    ?.let { scheduleState.displayName(it) }
            }
        }
    }
    val currentCourseText = if (!scheduleReady) {
        "--"
    } else {
        currentCourseName ?: stringResource(R.string.home_no_current_course)
    }
    DataSummaryCard(
        title = stringResource(R.string.home_today_course),
        value = currentCourseText,
        onClick = onClick,
        modifier = modifier,
        valueFontSize = 20.sp,
        valueMaxLines = 2,
    )
}

/**
 * 「用水码」小卡：过期状态基于 ticker 的 derivedStateOf 仅在过期翻转时重组，
 * 不在根作用域用 System.currentTimeMillis() 采样或每秒整页重组。
 */
@Composable
private fun WaterCodeCard(
    waterState: WaterCodeState,
    ticker: State<Long>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val waterCode = waterState.code
    val waterExpireAt = waterState.expireAtMillis
    val waterExpired by remember(waterCode, waterExpireAt) {
        derivedStateOf {
            waterCode != null && (waterExpireAt == null || ticker.value >= waterExpireAt)
        }
    }
    val waterValue = when {
        !waterState.configured -> "--"
        waterCode != null -> formatWaterCode(waterCode)
        waterState.loading -> stringResource(R.string.home_water_checking)
        waterState.needsCardLogin -> stringResource(R.string.home_water_need_login)
        waterState.needAcquire || waterState.remainTimes == 0 -> stringResource(R.string.home_water_no_code)
        else -> "--"
    }
    val waterCardSummary = when {
        !waterState.configured -> stringResource(R.string.home_water_not_configured)
        waterCode != null -> {
            val expireText = if (waterExpired) {
                stringResource(R.string.home_water_expired)
            } else {
                stringResource(R.string.home_water_valid_until, ElectricStore.formatTime(waterExpireAt ?: 0L))
            }
            val usableTimes = waterState.usableTimes?.takeIf { it > 0 }
            if (usableTimes != null) {
                stringResource(R.string.home_water_summary_usable, usableTimes, expireText)
            } else {
                expireText
            }
        }
        waterState.loading -> stringResource(R.string.home_water_querying)
        waterState.needsCardLogin -> shortErrorText(
            waterState.error,
            stringResource(R.string.home_water_sign_in_card),
        )
        waterState.needAcquire -> shortErrorText(
            waterState.error,
            if (waterState.remainTimes == 0) {
                stringResource(R.string.home_water_daily_limit)
            } else {
                stringResource(R.string.home_water_no_valid_code)
            },
        )
        waterState.remainTimes == 0 -> shortErrorText(
            waterState.error,
            stringResource(R.string.home_water_daily_limit),
        )
        else -> shortErrorText(
            waterState.error,
            stringResource(R.string.home_water_not_fetched),
        )
    }
    DataSummaryCard(
        title = stringResource(R.string.home_water_code),
        value = waterValue,
        summary = waterCardSummary,
        onClick = onClick,
        modifier = modifier,
        valueFontSize = 22.sp,
    )
}

/**
 * 主页（第一页）：照搬 millet HomeScreenMiuix / KernelSU HomeMiuix 的卡片布局：
 * - StatusCard（状态大卡，绿 / 黄 / 灰三态）；
 * - 两张并排 DataSummaryCard（今日课程·当前正在上的课程 / 用水码）；
 * - Card + BasicComponent（宿舍电费、校园卡余额，无右侧箭头、整行可点击）；
 * - Card + BasicComponent（接口配置、版本，无右侧箭头）；
 * - 列表在顶部时下拉显示一卡通校园码（下拉过程逐渐露出预览，松手超过阈值弹出校园码弹层），
 *   同时保留前台自动刷新（首次进入 / 回到前台 / 每 60 秒检查）。
 */
@Composable
fun DashboardScreen(
    scrollBehavior: ScrollBehavior,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 24.dp,
    state: AppState,
    onOpenAccount: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenCampusCard: () -> Unit,
    onOpenElectricity: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenWater: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    ApiConfigStore.bind(appContext)
    val apiConfig by ApiConfigStore.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    // 共享状态：校园卡 / 课表控制器为进程级单例，首页与对应 Tab 页实时同步
    val cardController = remember { CardController.shared(appContext) }
    val scheduleController = remember { ScheduleController.shared(appContext) }
    val cardState = cardController.state
    val scheduleState = scheduleController.state
    val waterState by WaterCodeController.state.collectAsState()

    val authStore = remember { AuthSessionStore(appContext) }
    val cardStore = remember { CardStore(appContext) }
    val electricStore = remember { ElectricStore(appContext) }

    val cardConfigured = remember(apiConfig) { ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.CARD) }
    val scheduleConfigured = remember(apiConfig) { ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE) }
    val electricConfigured = remember(apiConfig) { ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.ELECTRICITY) }
    val authConfigured = remember(apiConfig) { AuthConfig.isConfigured(AuthConfig.resolve(appContext)) }
    val configured = authConfigured || cardConfigured || scheduleConfigured || electricConfigured

    val loggedIn = cardState.loggedIn || scheduleState.loggedIn
    val scheduleExpired = scheduleConfigured && scheduleState.sessionExpired
    val casUser = remember(loggedIn, cardState.studentId, scheduleState.loggedIn) {
        authStore.casUser().ifBlank { cardStore.studentId() }
    }

    // 低开销时钟：仅两个时间相关小卡在各自叶子通过 derivedStateOf 读取，每 15 秒刷新当前课程/水码过期状态
    val screenActiveState = LocalScreenActive.current
    val ticker = rememberTickerMillis(15_000L) { screenActiveState.value }

    // 电费缓存变化（电费页刷新 / 小组件刷新 / 首页自动刷新）时即时重读
    var electricRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(electricStore) {
        val prefs = appContext.getSharedPreferences(ElectricStore.PREFS_NAME, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> electricRevision++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val room = remember(electricRevision) { electricStore.selectedRoom() }

    // 下拉显示校园码：不再用手势手动刷新数据（数据仍由下方自动刷新维护）。
    // pullPxState 仅在绘制层（graphicsLayer）读取，避免下拉每帧重组整页。
    val listState = rememberLazyListState()
    val pullPxState = remember { mutableFloatStateOf(0f) }
    val pullResetJobState = remember { mutableStateOf<Job?>(null) }
    val pullPreviewVisibleState = remember { mutableStateOf(false) }
    val pullArmedState = remember { mutableStateOf(false) }
    val showQrOverlayState = remember { mutableStateOf(false) }
    val showQrOverlay by showQrOverlayState
    var lastPullQrRefreshMs by remember { mutableLongStateOf(0L) }
    val density = LocalDensity.current
    val pullThresholdPx = remember(density) { with(density) { HOME_PULL_QR_THRESHOLD.toPx() } }
    val overlayVisibleState = rememberUpdatedState(showQrOverlay)
    val cardConfiguredState = rememberUpdatedState(cardConfigured)
    val cardLoggedInState = rememberUpdatedState(cardState.loggedIn)
    val surfaceColor = MiuixTheme.colorScheme.surface

    // 弹层显示期间防截屏 / 录屏
    SecureScreen(enabled = showQrOverlay)

    // 校园码弹层：显示期间立即强制刷新一次，并在前台 STARTED 下每 60 秒刷新；关闭或离开自动取消。
    LaunchedEffect(showQrOverlay, cardConfigured, cardState.loggedIn, lifecycleOwner) {
        if (!showQrOverlay || !cardConfigured || !cardState.loggedIn) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            cardController.refreshQr(force = true)
            while (true) {
                delay(60_000L)
                cardController.refreshQr()
            }
        }
    }

    // 自动刷新：首次进入 + 配置 / 账号变化 + 回到前台 + 每 60 秒检查过期数据
    LaunchedEffect(apiConfig, state.studentId) {
        cardController.refreshConfig()
        refreshHomeData(appContext, force = false)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(HOME_REFRESH_INTERVAL_MS)
            refreshHomeData(appContext, force = false)
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch { refreshHomeData(appContext, force = false) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scheme = MiuixTheme.colorScheme
    val contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding)

    val hero = when {
        !configured -> HeroStatus.NotConfigured
        scheduleExpired -> HeroStatus.Expired
        loggedIn -> HeroStatus.LoggedIn
        else -> HeroStatus.LoggedOut
    }
    val heroTitle = when (hero) {
        HeroStatus.NotConfigured -> stringResource(R.string.home_status_not_configured)
        HeroStatus.Expired -> stringResource(R.string.home_status_session_expired)
        HeroStatus.LoggedIn -> stringResource(R.string.home_status_signed_in)
        HeroStatus.LoggedOut -> stringResource(R.string.home_status_signed_out)
    }
    val heroBadge = when (hero) {
        HeroStatus.LoggedIn -> "NNU"
        HeroStatus.Expired -> stringResource(R.string.home_badge_expired)
        HeroStatus.NotConfigured -> stringResource(R.string.home_status_not_configured)
        HeroStatus.LoggedOut -> stringResource(R.string.home_badge_unbound)
    }
    val heroSubtitle = when (hero) {
        HeroStatus.NotConfigured -> stringResource(R.string.home_subtitle_not_configured)
        HeroStatus.Expired -> if (cardState.loggedIn) {
            stringResource(R.string.home_subtitle_expired_card_ok)
        } else {
            stringResource(R.string.home_subtitle_expired)
        }
        HeroStatus.LoggedIn -> stringResource(R.string.home_subtitle_logged_in)
        HeroStatus.LoggedOut -> stringResource(R.string.home_subtitle_logged_out)
    }
    val heroAccount = when {
        casUser.isNotBlank() -> stringResource(R.string.home_account, casUser)
        configured && loggedIn -> stringResource(R.string.home_services_connected)
        else -> stringResource(R.string.home_account_unbound)
    }

    val balanceValue = when {
        !cardConfigured || !cardState.loggedIn -> "--"
        cardState.hasWallet -> "¥%.2f".format(cardState.balance)
        else -> "--"
    }
    val selectedRoomLabel = stringResource(R.string.home_electric_selected_room)
    val electricSummary = when {
        !electricConfigured -> stringResource(R.string.home_electric_not_configured)
        room == null -> stringResource(R.string.home_electric_no_room)
        room.kwh == null -> stringResource(
            R.string.home_electric_no_data,
            room.displayName.ifBlank { selectedRoomLabel },
        )
        else -> {
            val displayName = room.displayName.ifBlank { selectedRoomLabel }
            val summary = stringResource(
                R.string.home_electric_remaining,
                displayName,
                ElectricStore.formatKwh(room.kwh),
            )
            room.updatedAt?.let { summary + " · " + ElectricStore.formatTime(it) } ?: summary
        }
    }
    val deviceModel = remember { AboutPhoneUtils.getDeviceModel() }
    // 稳定回调引用：避免携带不稳定 lambda 导致卡片无法跳过重组。
    val latestOpenAccount = rememberUpdatedState(onOpenAccount)
    val latestOpenSchedule = rememberUpdatedState(onOpenSchedule)
    val latestOpenCampusCard = rememberUpdatedState(onOpenCampusCard)
    val latestOpenElectricity = rememberUpdatedState(onOpenElectricity)
    val latestOpenApi = rememberUpdatedState(onOpenApi)
    val latestOpenAbout = rememberUpdatedState(onOpenAbout)
    val latestOpenWater = rememberUpdatedState(onOpenWater)
    val openAccount: () -> Unit = remember { { latestOpenAccount.value() } }
    val openSchedule: () -> Unit = remember { { latestOpenSchedule.value() } }
    val openCampusCard: () -> Unit = remember { { latestOpenCampusCard.value() } }
    val openElectricity: () -> Unit = remember { { latestOpenElectricity.value() } }
    val openApi: () -> Unit = remember { { latestOpenApi.value() } }
    val openAbout: () -> Unit = remember { { latestOpenAbout.value() } }
    val openWater: () -> Unit = remember { { latestOpenWater.value() } }

    Box(modifier = Modifier.fillMaxSize().background(surfaceColor)) {
        // 背景层：下拉过程中逐渐露出的校园码预览（仅可见时组合，状态只在叶子读取）
        HomePullQrPreview(
            visibleState = pullPreviewVisibleState,
            armedState = pullArmedState,
            pullPxState = pullPxState,
            topPadding = topContentPadding,
            cardConfigured = cardConfigured,
            cardController = cardController,
            thresholdPx = pullThresholdPx,
            onRefresh = { scope.launch { cardController.refreshQr(force = true) } },
        )

        // 前景层：随下拉整体下移，本身保持透明，让背后根底色之上的校园码预览露出
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = pullPxState.floatValue }
                .pointerInput(Unit) {
                    val touchSlop = viewConfiguration.touchSlop
                    val threshold = HOME_PULL_QR_THRESHOLD.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        // 仅页面激活且弹层未显示时响应
                        if (!screenActiveState.value || overlayVisibleState.value) {
                            return@awaitEachGesture
                        }
                        var started = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dy = change.position.y - down.position.y
                            val dx = change.position.x - down.position.x
                            if (!started) {
                                if (dy > touchSlop && dy > abs(dx)) {
                                    // 仅在列表处于顶部时接管向下拖拽，普通滚动 / 点击不被拦截
                                    if (listState.firstVisibleItemIndex != 0 ||
                                        listState.firstVisibleItemScrollOffset != 0
                                    ) break
                                    started = true
                                    pullResetJobState.value?.cancel()
                                    pullResetJobState.value = null
                                    pullArmedState.value = false
                                    pullPreviewVisibleState.value = true
                                    val now = System.currentTimeMillis()
                                    if (cardConfiguredState.value &&
                                        cardLoggedInState.value &&
                                        now - lastPullQrRefreshMs >= HOME_PULL_QR_REFRESH_THROTTLE_MS
                                    ) {
                                        lastPullQrRefreshMs = now
                                        scope.launch { cardController.refreshQr(force = true) }
                                    }
                                } else if (dy < -touchSlop || abs(dx) > touchSlop) {
                                    // 向上滚动或横向滑动：不接管
                                    break
                                }
                            }
                            if (started) {
                                change.consume()
                                val damped = (dy - touchSlop).coerceAtLeast(0f) * HOME_PULL_DAMPING
                                pullPxState.floatValue = damped
                                val armed = damped >= threshold
                                if (armed != pullArmedState.value) pullArmedState.value = armed
                            }
                        }
                        if (started) {
                            val triggered = pullPxState.floatValue >= threshold
                            // 不阻塞手势循环：在独立协程里回弹 / 复位后再打开弹层
                            pullResetJobState.value?.cancel()
                            pullResetJobState.value = scope.launch {
                                animate(
                                    initialValue = pullPxState.floatValue,
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                ) { value, _ -> pullPxState.floatValue = value }
                                pullPxState.floatValue = 0f
                                pullArmedState.value = false
                                pullPreviewVisibleState.value = false
                                if (triggered) showQrOverlayState.value = true
                            }
                        }
                    }
                },
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(horizontal = 12.dp),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            overscrollEffect = null,
        ) {
            // 照搬 millet HomeScreenMiuix：首项留 0dp 占位（大标题由顶栏承担）
            item(key = "top_spacer") {
                Spacer(Modifier.height(0.dp))
            }

            // 1. 顶部状态卡片（对齐 KernelSU HomeMiuix 绿 / 黄 / 灰三态卡片）
            item(key = "hero") {
                StatusHeroCard(
                    status = hero,
                    title = heroTitle,
                    account = heroAccount,
                    subtitle = heroSubtitle,
                    badge = heroBadge,
                    onClick = openAccount,
                )
            }

            if (!configured) {
                item(key = "warning") {
                    WarningCard(
                        message = stringResource(R.string.home_warning_not_configured),
                        level = WarningLevel.Notice,
                        onClick = openApi,
                    )
                }
            }

            // 2. 统计看板卡片组（今日课程·当前课程 / 用水码，并排两卡等高）
            item(key = "summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SummaryCardHeight),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TodayCourseCard(
                        scheduleController = scheduleController,
                        scheduleConfigured = scheduleConfigured,
                        ticker = ticker,
                        onClick = openSchedule,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    WaterCodeCard(
                        waterState = waterState,
                        ticker = ticker,
                        onClick = openWater,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            // 3. 宿舍电费 / 校园卡余额：Miuix Card + BasicComponent 行（无右侧箭头，整行可点击）
            item(key = "electricity") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    BasicComponent(
                        title = stringResource(R.string.home_dorm_electricity),
                        summary = electricSummary,
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Electricity,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                        onClick = openElectricity,
                    )
                    BasicComponent(
                        title = stringResource(R.string.home_campus_card_balance),
                        summary = balanceValue,
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.CampusCard,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                        onClick = openCampusCard,
                    )
                }
            }

            // 4. 系统信息卡片（照搬 KernelSU InfoCard 结构，行使用 BasicComponent）
            item(key = "info") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    BasicComponent(
                        title = stringResource(R.string.home_api_config),
                        summary = if (configured) {
                            stringResource(R.string.home_api_configured_nnu)
                        } else {
                            stringResource(R.string.home_status_not_configured)
                        },
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Info,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                        onClick = openApi,
                    )
                    BasicComponent(
                        title = stringResource(R.string.home_device_model),
                        summary = deviceModel,
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Info,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                    )
                    BasicComponent(
                        title = stringResource(R.string.home_about_nh),
                        summary = stringResource(R.string.home_about_nh_summary),
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Info,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                        onClick = openAbout,
                    )
                }
            }
        }
        }

        // 弹层：覆盖主页的校园码展示（点遮罩 / 关闭按钮 / 返回键关闭）
        if (showQrOverlay) {
            HomeCampusCodeOverlay(
                controller = cardController,
                cardConfigured = cardConfigured,
                onDismiss = { showQrOverlayState.value = false },
                onLogin = {
                    showQrOverlayState.value = false
                    openAccount()
                },
                onOpenApi = {
                    showQrOverlayState.value = false
                    openApi()
                },
            )
        }
    }
}

/**
 * 首页下拉过程中的校园码预览层：
 * - 仅在 [visibleState] 为 true 时组合，避免常驻开销；
 * - 透明度与缩放只在 graphicsLayer 绘制层读取 [pullPxState]，下拉每帧不触发重组；
 * - 提示文案依据 [armedState]（是否达到阈值）只在跨阈值时重组。
 */
@Composable
private fun HomePullQrPreview(
    visibleState: State<Boolean>,
    armedState: State<Boolean>,
    pullPxState: State<Float>,
    topPadding: Dp,
    cardConfigured: Boolean,
    cardController: CardController,
    thresholdPx: Float,
    onRefresh: () -> Unit,
) {
    if (!visibleState.value) return
    val cardState = cardController.state
    val qr = cardController.qrState
    val scheme = MiuixTheme.colorScheme
    val cardLoggedIn = cardConfigured && cardState.loggedIn
    val hint = when {
        !cardConfigured -> stringResource(R.string.home_qr_pull_not_configured)
        !cardLoggedIn -> stringResource(R.string.home_qr_pull_need_login)
        armedState.value -> stringResource(R.string.home_qr_pull_release_hint)
        else -> stringResource(R.string.home_qr_pull_hint)
    }
    val topPaddingPx = with(LocalDensity.current) { topPadding.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                val bottom = topPaddingPx + pullPxState.value
                if (bottom > 0f) {
                    clipRect(right = size.width, bottom = bottom.coerceAtMost(size.height)) {
                        this@drawWithContent.drawContent()
                    }
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding + 8.dp)
            .graphicsLayer {
                alpha = (pullPxState.value / (thresholdPx * 0.7f)).coerceIn(0f, 1f)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = hint,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = scheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        if (cardLoggedIn) {
            Box(
                modifier = Modifier
                    .width(300.dp)
                    .graphicsLayer {
                        val progress = (pullPxState.value / thresholdPx).coerceIn(0f, 1f)
                        val scale = 0.55f + 0.35f * progress
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                CampusQrCard(
                    code = qr.code,
                    loading = qr.loading,
                    error = qr.error,
                    onRefresh = onRefresh,
                )
            }
        }
    }
    }
}

/**
 * 校园码弹层：页内遮罩 + 居中 Miuix Card（Miuix OverlayDialog 真机不显示，沿用项目内页内遮罩做法）。
 * - 已配置且已登录：展示 [CampusQrCard]（每分钟轮询由 DashboardScreen 的副作用驱动）；
 * - 未登录：提示「登录后显示校园码」+「前往登录」；
 * - 未配置：提示先完成接口配置 +「前往设置」；
 * - 点击遮罩 / 关闭按钮 / 返回键关闭。
 */
@Composable
private fun HomeCampusCodeOverlay(
    controller: CardController,
    cardConfigured: Boolean,
    onDismiss: () -> Unit,
    onLogin: () -> Unit,
    onOpenApi: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val maskInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = maskInteraction,
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null,
                            onClick = {},
                        ),
                ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.card_campus_code),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
                HomeCampusCodeOverlayBody(
                    controller = controller,
                    cardConfigured = cardConfigured,
                    onLogin = onLogin,
                    onOpenApi = onOpenApi,
                )
                TextButton(
                    text = stringResource(R.string.home_qr_close),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
                }
            }
        }
    }
}

/** 仅该叶子读取校园卡状态与二维码状态，二维码刷新只重组弹层内容。 */
@Composable
private fun HomeCampusCodeOverlayBody(
    controller: CardController,
    cardConfigured: Boolean,
    onLogin: () -> Unit,
    onOpenApi: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    if (!cardConfigured) {
        Text(
            text = stringResource(R.string.home_qr_not_configured_desc),
            fontSize = 14.sp,
            color = scheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onOpenApi,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            cornerRadius = 16.dp,
            colors = ButtonDefaults.buttonColors(
                color = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
        ) {
            Text(
                text = stringResource(R.string.home_qr_go_api),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        return
    }
    val cardState = controller.state
    if (!cardState.loggedIn) {
        Text(
            text = stringResource(R.string.home_qr_pull_need_login),
            fontSize = 14.sp,
            color = scheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            cornerRadius = 16.dp,
            colors = ButtonDefaults.buttonColors(
                color = scheme.primary,
                contentColor = scheme.onPrimary,
            ),
        ) {
            Text(
                text = stringResource(R.string.home_qr_login_button),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        return
    }
    val qr = controller.qrState
    CampusQrCard(
        code = qr.code,
        loading = qr.loading,
        error = qr.error,
        onRefresh = { scope.launch { controller.refreshQr(force = true) } },
    )
}
