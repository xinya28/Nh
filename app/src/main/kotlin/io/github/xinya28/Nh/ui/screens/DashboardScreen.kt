package io.github.xinya28.Nh.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.xinya28.Nh.ui.theme.LocalBlurMode
import io.github.xinya28.Nh.ui.theme.LocalMotion
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.util.AboutPhoneUtils
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.AppVersion
import io.github.xinya28.Nh.ui.util.SecureScreen
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberTickerMillis
import io.github.xinya28.Nh.ui.icons.AppSymbol
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import io.github.xinya28.Nh.ui.util.ActiveBackdropHost
import io.github.xinya28.Nh.ui.util.LocalBackdropActive
import io.github.xinya28.Nh.ui.util.LocalRootBackdrop
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.PredictiveBackHandler
import io.github.xinya28.Nh.ui.util.milletMiuixBlurEffect
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.blur.LayerBackdrop

/** 首页自动刷新：定时检查各数据源是否过期（校园卡 10 分钟内不重复请求；电费 6 小时；课表 12 小时）。 */
private const val HOME_REFRESH_INTERVAL_MS = 60_000L
private const val CARD_AUTO_REFRESH_MAX_AGE_MS = 10 * 60_000L

/**
 * 首页右滑显示校园码：松手触发的有效右滑距离阈值（按橡皮筋阻尼折算后的距离）。
 * 取最大拉出距离的约 42%（40dp / 96dp），配合较线性阻尼，手指轻快右划约 55–60dp
 * 即可拉出并触发校园码卡片，同时保留 touchSlop 与阻尼避免误触发。
 */
private val HOME_SWIPE_QR_THRESHOLD = 40.dp

/** 右滑预览的最大拉出距离上限：阻尼曲线渐近于此值，避免拖出屏幕过远。 */
private val HOME_SWIPE_QR_MAX = 96.dp

/** 右滑阻尼系数：越大越沉。折算公式初始斜率为 1 / (1 + DAMPING)。 */
private const val HOME_SWIPE_QR_DAMPING = 0.45f

/**
 * 橡皮筋阻尼：起步接近跟手（初始斜率约 0.69），越往后阻力越大并渐近 [max]，
 * 保留回弹与阻尼手感，同时不至于需要拖动过长距离才能达到触发阈值。
 */
private fun rubberBandSwipe(distance: Float, max: Float): Float {
    if (distance <= 0f || max <= 0f) return 0f
    val d = distance.coerceAtMost(max * 8f)
    return max * d / (max + HOME_SWIPE_QR_DAMPING * d)
}

/** 手动下拉刷新最短反馈时长，避免请求瞬间完成时刷新指示器一闪而过。 */
private const val MANUAL_REFRESH_MIN_FEEDBACK_MS = 500L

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

/** 某门课在当天的时间区间（秒）：覆盖起止节次（含课内跨节次间休）。 */
private class CourseSession(
    val course: ScheduleCourse,
    val startSecond: Int,
    val endSecond: Int,
)

/** 当前课程小卡状态：正在上课 / 当天下一门课 / 当天无课。 */
private enum class CurrentCoursePhase { None, Upcoming, InClass }

private data class CurrentCourseSnapshot(
    val name: String? = null,
    val phase: CurrentCoursePhase = CurrentCoursePhase.None,
    val remainSeconds: Long = 0L,
)

/**
 * 按真实 currentWeek（而非用户浏览的 week）预计算每天课程的时间区间：
 * 每门课取 startPeriod..endPeriod 覆盖节次的最小开始与最大结束分钟，转换为当天秒数。
 * 节次时间无法解析时返回空表。
 */
private fun buildCourseSessions(
    state: ScheduleUiState,
    periodRanges: List<PeriodRange>,
): Map<Int, List<CourseSession>> {
    if (periodRanges.isEmpty()) return emptyMap()
    return (1..7).associateWith { day ->
        state.todayCourses(state.currentWeek, day)
            .mapNotNull { course ->
                val ranges = periodRanges.filter { it.index in course.startPeriod..course.endPeriod }
                if (ranges.isEmpty()) return@mapNotNull null
                val startMin = ranges.minOf { it.start }
                val endMin = ranges.maxOf { it.end }
                if (endMin <= startMin) return@mapNotNull null
                CourseSession(course, startMin * 60, endMin * 60)
            }
            .sortedBy { it.startSecond }
    }
}

/**
 * 当前时刻的课程快照：优先取正在上的课程（startSec <= nowSec < endSec，含课内间休），
 * 否则取当天下一门尚未开始的课程；都没有则返回 None。
 */
private fun currentCourseSnapshot(
    sessions: List<CourseSession>,
    nowSecond: Int,
    displayName: (ScheduleCourse) -> String,
): CurrentCourseSnapshot {
    val active = sessions.firstOrNull { nowSecond >= it.startSecond && nowSecond < it.endSecond }
    if (active != null) {
        return CurrentCourseSnapshot(
            name = displayName(active.course),
            phase = CurrentCoursePhase.InClass,
            remainSeconds = (active.endSecond - nowSecond).toLong(),
        )
    }
    val upcoming = sessions.firstOrNull { it.startSecond > nowSecond }
    if (upcoming != null) {
        return CurrentCourseSnapshot(
            name = displayName(upcoming.course),
            phase = CurrentCoursePhase.Upcoming,
            remainSeconds = (upcoming.startSecond - nowSecond).toLong(),
        )
    }
    return CurrentCourseSnapshot()
}

/** 课程倒计时：固定两位的 `xx时xx分xx秒`（小时超过 99 自然显示三位）。 */
private fun formatCourseCountdown(seconds: Long): String {
    val total = seconds.coerceAtLeast(0L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return String.format(Locale.ROOT, "%02d时%02d分%02d秒", h, m, s)
}

/** 用水码剩余时间：与当前课程倒计时一致的 `xx时xx分xx秒`（小时超过 99 自然显示三位）。 */
private fun formatWaterCountdown(seconds: Long): String {
    val total = seconds.coerceAtLeast(0L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return String.format(Locale.ROOT, "%02d时%02d分%02d秒", h, m, s)
}

/** 用水码小卡的剩余时间快照：仅在有码时组合，基于 ticker 每秒更新。 */
private data class WaterCountdownInfo(
    val expired: Boolean,
    val remainSeconds: Long,
)

/** 校园卡更新时间格式：MM-dd HH:mm（本地时区）。 */
private val CardUpdatedFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")

private fun formatCardUpdatedTime(ms: Long): String =
    CardUpdatedFormatter.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

/** 卡片副文本使用的精简错误：只取首行并限制长度，避免过长堆叠。 */
private fun shortErrorText(message: String?, fallback: String): String {
    val line = message?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() } ?: return fallback
    return if (line.length > 28) line.take(28) + "…" else line
}

/**
 * 「当前课程」小卡：把 ticker / 课程倒计时 derivedStateOf 收敛到叶子，
 * 每秒只重组这张卡，不波及整页 LazyColumn。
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
    val sessionsByDay = remember(scheduleState, periodRanges) {
        buildCourseSessions(scheduleState, periodRanges)
    }
    val courseSnapshot by remember(scheduleReady, scheduleState, sessionsByDay) {
        derivedStateOf {
            if (!scheduleReady) {
                CurrentCourseSnapshot()
            } else {
                val now = Instant.ofEpochMilli(ticker.value)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime()
                currentCourseSnapshot(
                    sessions = sessionsByDay[now.dayOfWeek.value].orEmpty(),
                    nowSecond = now.toLocalTime().toSecondOfDay(),
                    displayName = { scheduleState.displayName(it) },
                )
            }
        }
    }
    val snapshot = courseSnapshot
    val currentCourseText = if (!scheduleReady) {
        "--"
    } else {
        snapshot.name ?: stringResource(R.string.home_no_current_course)
    }
    val countdownText = formatCourseCountdown(snapshot.remainSeconds)
    val summary = when (snapshot.phase) {
        CurrentCoursePhase.InClass -> stringResource(R.string.home_course_ends_in, countdownText)
        CurrentCoursePhase.Upcoming -> stringResource(R.string.home_course_starts_in, countdownText)
        CurrentCoursePhase.None -> null
    }
    DataSummaryCard(
        title = stringResource(R.string.home_today_course),
        value = currentCourseText,
        summary = summary,
        onClick = onClick,
        modifier = modifier,
        valueFontSize = 24.sp,
        valueMaxLines = 2,
        valueFontWeight = FontWeight.ExtraBold,
    )
}

/**
 * 「用水码」小卡：基于 ticker 的 derivedStateOf 在叶子内每秒更新剩余时间，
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
    val waterCountdown by remember(waterCode, waterExpireAt) {
        derivedStateOf {
            if (waterCode == null) {
                null
            } else {
                val now = ticker.value
                if (waterExpireAt == null || now >= waterExpireAt) {
                    WaterCountdownInfo(expired = true, remainSeconds = 0L)
                } else {
                    // 剩余毫秒向上取整到秒，避免最后一秒提前显示 00h00m00s
                    WaterCountdownInfo(
                        expired = false,
                        remainSeconds = (waterExpireAt - now + 999L) / 1000L,
                    )
                }
            }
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
            val countdown = waterCountdown
            val timeText = if (countdown == null || countdown.expired) {
                stringResource(R.string.home_water_expired)
            } else {
                formatWaterCountdown(countdown.remainSeconds)
            }
            val usableTimes = waterState.usableTimes
            if (usableTimes != null) {
                stringResource(R.string.home_water_summary_usable, usableTimes, timeText)
            } else {
                timeText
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
        valueFontSize = 24.sp,
        valueFontWeight = FontWeight.ExtraBold,
    )
}

/**
 * 主页（第一页）：照搬 millet HomeScreenMiuix / KernelSU HomeMiuix 的卡片布局：
 * - StatusCard（状态大卡，绿 / 黄 / 灰三态）；
 * - 两张并排 DataSummaryCard（当前课程·上下课倒计时 / 用水码）；
 * - Card + BasicComponent（宿舍电费、校园卡余额，无右侧箭头、整行可点击）；
 * - Card + BasicComponent（接口配置、版本，无右侧箭头）；
 * - 下拉刷新（Miuix PullToRefresh）与前台自动刷新（首次进入 / 回到前台 / 每 60 秒检查）；
 * - 页面任意位置右滑拉出校园码预览卡片，松手超过阈值弹出校园码弹层。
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
    // casUser 可能走 Keystore 解密：首帧先用明文 studentId 占位，IO 线程异步补齐，避免组合期阻塞主线程。
    var casUser by remember { mutableStateOf(cardStore.studentId()) }
    LaunchedEffect(loggedIn, cardState.studentId, scheduleState.loggedIn) {
        casUser = withContext(Dispatchers.IO) {
            authStore.casUser().ifBlank { cardStore.studentId() }
        }
    }

    // 低开销时钟：仅两个时间相关小卡在各自叶子通过 derivedStateOf 读取，每秒刷新当前课程与水码倒计时
    val screenActiveState = LocalScreenActive.current
    val backdropActiveState = LocalBackdropActive.current
    val rootBackdrop = LocalRootBackdrop.current
    val ticker = rememberTickerMillis(1_000L) { screenActiveState.value }

    // 电费缓存变化（电费页刷新 / 小组件刷新 / 首页自动刷新）时即时重读
    var electricRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(electricStore) {
        val prefs = appContext.getSharedPreferences(ElectricStore.PREFS_NAME, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> electricRevision++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val room = remember(electricRevision) { electricStore.selectedRoom() }

    // 下拉刷新（Miuix PullToRefresh）：并发互斥 + 最短反馈时长，保证刷新指示器可见。
    var refreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()
    fun manualRefresh() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            try {
                val startedAt = System.currentTimeMillis()
                refreshHomeData(appContext, force = true)
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < MANUAL_REFRESH_MIN_FEEDBACK_MS) {
                    delay(MANUAL_REFRESH_MIN_FEEDBACK_MS - elapsed)
                }
            } finally {
                refreshing = false
            }
        }
    }

    // 右滑显示校园码：swipePxState 仅在绘制层（graphicsLayer）读取，避免拖动每帧重组整页。
    val listState = rememberLazyListState()
    val swipePxState = remember { mutableFloatStateOf(0f) }
    val swipeResetJobState = remember { mutableStateOf<Job?>(null) }
    val swipePreviewVisibleState = remember { mutableStateOf(false) }
    val swipeArmedState = remember { mutableStateOf(false) }
    val showQrOverlayState = remember { mutableStateOf(false) }
    val showQrOverlay by showQrOverlayState
    // 松手时预览卡片的进度（0..1），传给弹层作为从左侧滑入的起始位置，保证衔接连续。
    val overlayStartProgressState = remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val swipeMaxPx = remember(density) { with(density) { HOME_SWIPE_QR_MAX.toPx() } }
    val overlayVisibleState = rememberUpdatedState(showQrOverlay)
    val surfaceColor = MiuixTheme.colorScheme.surface

    // 弹层显示期间防截屏 / 录屏
    SecureScreen(enabled = showQrOverlay)

    // 校园码弹层：显示期间立即强制刷新一次，并在前台 STARTED 下每 60 秒刷新；关闭或离开自动取消。
    LaunchedEffect(showQrOverlay, cardConfigured, cardState.loggedIn, cardState.accNum, lifecycleOwner) {
        if (!showQrOverlay || !cardConfigured) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // 冷启动尚未加载已存会话时先恢复会话，再生成二维码；无会话时 refreshQr 会给出明确未登录错误。
            if (!cardController.state.loggedIn) {
                cardController.ensureFresh(maxAgeMs = 0L)
            }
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
    LaunchedEffect(lifecycleOwner) {
        // 仅在前台（STARTED）运行 60 秒过期检查，退到后台不再唤醒协程与网络。
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(HOME_REFRESH_INTERVAL_MS)
                refreshHomeData(appContext, force = false)
            }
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
    val motion = LocalMotion.current
    val reduceMotion = LocalReduceMotion.current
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
        cardState.hasWallet -> {
            val amount = "¥%.2f".format(cardState.balance)
            val updatedMs = cardState.lastUpdatedMs
            if (updatedMs != null && updatedMs > 0L) {
                stringResource(
                    R.string.home_card_balance_updated,
                    amount,
                    formatCardUpdatedTime(updatedMs),
                )
            } else {
                amount
            }
        }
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
    val deviceModelSummary = remember(deviceModel) {
        AppStrings.get(
            R.string.home_device_model_summary,
            deviceModel,
            AboutPhoneUtils.getAbi(),
            AboutPhoneUtils.getAndroidRelease(),
        )
    }
    val appVersionLabel = remember { AppVersion.label }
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

    // 外层容器：预览层与弹层放在根 backdrop 录制范围之外，避免模糊采样自采样。
    Box(modifier = Modifier.fillMaxSize().background(surfaceColor)) {
    ActiveBackdropHost(
        backdrop = rootBackdrop,
        activeState = backdropActiveState,
        modifier = Modifier.fillMaxSize(),
    ) {
        // 前景层：承载右滑手势识别；命中水平右滑后消费事件，阻止外层 HorizontalPager 抢走手势。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(motion, reduceMotion) {
                    val touchSlop = viewConfiguration.touchSlop
                    val threshold = HOME_SWIPE_QR_THRESHOLD.toPx()
                    val maxSwipe = HOME_SWIPE_QR_MAX.toPx()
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
                                if (dx > touchSlop && dx > abs(dy)) {
                                    // 向右水平拖动：任意位置均可触发，接管手势拉出校园码卡片
                                    started = true
                                    swipeResetJobState.value?.cancel()
                                    swipeResetJobState.value = null
                                    swipeArmedState.value = false
                                    swipePreviewVisibleState.value = true
                                } else if ((dx < -touchSlop && -dx >= abs(dy)) ||
                                    (abs(dy) > touchSlop && abs(dy) > abs(dx))
                                ) {
                                    // 向左滑动（切 Tab）或垂直滚动：不接管，交回 Pager / 列表 / 下拉刷新
                                    break
                                }
                            }
                            if (started) {
                                change.consume()
                                val damped = rubberBandSwipe((dx - touchSlop).coerceAtLeast(0f), maxSwipe)
                                swipePxState.floatValue = damped
                                val armed = damped >= threshold
                                if (armed != swipeArmedState.value) swipeArmedState.value = armed
                            }
                        }
                        if (started) {
                            val triggered = swipePxState.floatValue >= threshold
                            val releaseProgress = (swipePxState.floatValue / maxSwipe).coerceIn(0f, 1f)
                            swipeResetJobState.value?.cancel()
                            if (triggered) {
                                // 直接交接给弹层：从当前卡片进度位置继续滑入居中，预览不再回弹，
                                // 避免弹层从头弹出造成位置割裂。
                                swipeResetJobState.value = null
                                swipePxState.floatValue = 0f
                                swipeArmedState.value = false
                                swipePreviewVisibleState.value = false
                                overlayStartProgressState.floatValue = releaseProgress
                                showQrOverlayState.value = true
                            } else {
                                // 未达阈值：在独立协程里按统一回弹曲线复位（不阻塞手势循环）
                                swipeResetJobState.value = scope.launch {
                                    if (!reduceMotion) {
                                        animate(
                                            initialValue = swipePxState.floatValue,
                                            targetValue = 0f,
                                            animationSpec = motion.contentSpring,
                                        ) { value, _ -> swipePxState.floatValue = value }
                                    }
                                    swipePxState.floatValue = 0f
                                    swipeArmedState.value = false
                                    swipePreviewVisibleState.value = false
                                }
                            }
                        }
                    }
                },
        ) {
        PullToRefresh(
            isRefreshing = refreshing,
            onRefresh = { manualRefresh() },
            modifier = Modifier.fillMaxSize(),
            pullToRefreshState = pullToRefreshState,
            contentPadding = contentPadding,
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

            // 2. 统计看板卡片组（当前课程 / 用水码，并排两卡等高）
            item(key = "summary") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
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
                                imageVector = AppSymbol.Chip,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                        onClick = openApi,
                    )
                    BasicComponent(
                        title = stringResource(R.string.home_device_model),
                        summary = deviceModelSummary,
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Device,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                    )
                    BasicComponent(
                        title = stringResource(R.string.home_about_nh),
                        summary = appVersionLabel,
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
        }
    }

        // 右滑预览：随拖动进度从左侧拉出的校园码卡片（不拦截触摸事件）
        HomeSwipeQrPreview(
            visibleState = swipePreviewVisibleState,
            armedState = swipeArmedState,
            swipePxState = swipePxState,
            cardConfigured = cardConfigured,
            cardLoggedIn = cardConfigured && cardState.loggedIn,
            maxPx = swipeMaxPx,
            backdrop = rootBackdrop,
        )

        // 弹层：页内图层覆盖主页的校园码展示（点遮罩 / 关闭按钮 / 返回键关闭），
        // 与预览层同处根 backdrop 录制范围之外，可实时采样主页内容做背景模糊。
        if (showQrOverlay) {
            HomeCampusCodeOverlay(
                controller = cardController,
                cardConfigured = cardConfigured,
                startProgress = overlayStartProgressState.floatValue,
                backdrop = rootBackdrop,
                onDismiss = { showQrOverlayState.value = false },
                onLogin = {
                    if (showQrOverlayState.value) {
                        showQrOverlayState.value = false
                        openAccount()
                    }
                },
                onOpenApi = {
                    if (showQrOverlayState.value) {
                        showQrOverlayState.value = false
                        openApi()
                    }
                },
            )
        }
    }
    }

/**
 * 右滑预览的背景毛玻璃层：读取拖动进度（按最大拉出距离归一化）并把根 backdrop 的当前主页内容
 * 从「不模糊、无着色」连续渐变到「30 模糊半径 + surface 着色」，实现随拖动渐显的实时背景模糊。
 * 与弹层使用同一归一化进度，保证松手交接时模糊强度连续无跳变。
 */
@Composable
private fun SwipePreviewBackdropBlur(
    swipePxState: State<Float>,
    maxPx: Float,
    backdrop: LayerBackdrop,
) {
    val p = (swipePxState.value / maxPx).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .milletMiuixBlurEffect(
                backdrop = backdrop,
                enabled = p > 0.001f,
                blurRadius = 30f * p,
                blendAlpha = 0.32f * p,
            ),
    )
}

/**
 * 首页右滑过程中的校园码预览层：
 * - 仅在 [visibleState] 为 true 时组合，避免常驻开销；
 * - 卡片从左侧随拖动进度滑入，位移 / 透明度 / 缩放只在 graphicsLayer 绘制层读取 [swipePxState]；
 * - 预览阶段不渲染实时二维码，仅显示二维码图标占位与提示文案，真实校园码只在松手打开弹层后展示；
 * - 提示文案依据 [armedState]（是否达到阈值）只在跨阈值时重组；
 * - 本层不挂载 pointerInput，不会拦截 / 抢占当前拖动事件。
 */
@Composable
private fun HomeSwipeQrPreview(
    visibleState: State<Boolean>,
    armedState: State<Boolean>,
    swipePxState: State<Float>,
    cardConfigured: Boolean,
    cardLoggedIn: Boolean,
    maxPx: Float,
    backdrop: LayerBackdrop?,
) {
    if (!visibleState.value) return
    val scheme = MiuixTheme.colorScheme
    val blurMode = LocalBlurMode.current
    val blurActive = backdrop != null && blurMode.enabled && isRenderEffectSupported()
    val hint = when {
        !cardConfigured -> stringResource(R.string.home_qr_pull_not_configured)
        !cardLoggedIn -> stringResource(R.string.home_qr_pull_need_login)
        armedState.value -> stringResource(R.string.home_qr_pull_release_hint)
        else -> stringResource(R.string.home_qr_pull_hint)
    }
    Box(modifier = Modifier.fillMaxSize()) {
        // 背景模糊层：直接采样根 backdrop 的当前主页内容，随拖动进度从 0 渐增至 30 模糊半径并
        // 叠加 surface 着色。始终以完整 alpha 绘制（不包在会从 alpha=0 渐变的 graphicsLayer 内，
        // 避免模糊节点在 progress=0 时被跳过或无法采样到已录制的根 backdrop）。
        if (blurActive) {
            SwipePreviewBackdropBlur(
                swipePxState = swipePxState,
                maxPx = maxPx,
                backdrop = backdrop!!,
            )
        } else {
            // 模糊关闭 / 设备不支持时的降级路径：只叠一层随进度渐显的轻量表面遮罩，不遮住主页内容。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = (swipePxState.value / maxPx).coerceIn(0f, 1f)
                        alpha = 0.35f * p
                    }
                    .background(scheme.surface),
            )
        }
        // 预览卡片：进度按最大拉出距离归一化；起始位置贴住屏幕左缘（完整在屏内），
        // 随进度滑到居中含内边距的位置，全程不发生左侧裁切。
        // 几何计算与 HomeCampusCodeOverlay 完全一致，保证松手交接时位置 / 尺寸 / 透明度连续。
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val cardWidth = minOf(300.dp, maxWidth)
            val slideDistancePx = with(LocalDensity.current) {
                (16.dp + ((maxWidth - cardWidth) / 2).coerceAtLeast(0.dp)).toPx()
            }
            Card(
                modifier = Modifier
                    .width(cardWidth)
                    .graphicsLayer {
                        val progress = (swipePxState.value / maxPx).coerceIn(0f, 1f)
                        translationX = -(1f - progress) * slideDistancePx
                        alpha = (progress * 2f).coerceIn(0f, 1f)
                        val scale = 0.88f + 0.12f * progress
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = hint,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                    if (cardLoggedIn) {
                        // 未松手打开弹层前只显示二维码图标占位，不渲染实时二维码。
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .background(scheme.surfaceContainer, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppSymbol.QrCode,
                                contentDescription = stringResource(R.string.card_campus_code),
                                tint = scheme.onSurfaceVariantSummary.copy(alpha = 0.6f),
                                modifier = Modifier.size(72.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 校园码弹层：页内根 Box 图层（不再使用平台 Dialog，便于与预览层同层并采样主页 rootBackdrop）。
 * - 背景：随进度实时模糊当前主页内容（与预览层同一归一化进度），模糊关闭 / 无采样源时降级为表面遮罩；
 * - 卡片：半透明模糊玻璃（milletMiuixBlurEffect，尊重 LocalBlurMode；不可用时回退不透明卡片）；
 * - 几何与 [HomeSwipeQrPreview] 完全一致，从 [startProgress] 连续滑入居中，关闭平滑退回；
 * - 尊重减少动态效果：降级为无位移动画 / 直接显示与关闭；
 * - 已配置且已登录：展示 [CampusQrCard]（每分钟轮询由 DashboardScreen 的副作用驱动）；
 * - 未登录：提示「登录后显示校园码」+「前往登录」；
 * - 未配置：提示先完成接口配置 +「前往设置」；
 * - 点击遮罩 / 关闭按钮 / 返回键关闭（返回键走统一 PredictiveBackHandler）。
 */
@Composable
private fun HomeCampusCodeOverlay(
    controller: CardController,
    cardConfigured: Boolean,
    startProgress: Float,
    backdrop: LayerBackdrop?,
    onDismiss: () -> Unit,
    onLogin: () -> Unit,
    onOpenApi: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val motion = LocalMotion.current
    val blurMode = LocalBlurMode.current
    val blurActive = backdrop != null && blurMode.enabled && isRenderEffectSupported()
    val scope = rememberCoroutineScope()
    val progress = remember {
        Animatable(
            initialValue = if (reduceMotion) 1f else startProgress.coerceIn(0f, 1f),
            visibilityThreshold = 0.001f,
        )
    }
    var closing by remember { mutableStateOf(false) }
    val requestDismiss: () -> Unit = {
        if (reduceMotion) {
            if (!closing) {
                closing = true
                onDismiss()
            }
        } else if (!closing) {
            closing = true
            scope.launch {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = motion.hideSpring,
                )
                onDismiss()
            }
        }
    }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = motion.contentSpring,
            )
        }
    }
    // 页内层直接挂统一返回处理（legacy 返回与预测性返回都接入收口动画）。
    PredictiveBackHandler(enabled = !closing, onBack = { requestDismiss() })
    val maskInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(CardDefaults.CornerRadius)
    Box(modifier = Modifier.fillMaxSize()) {
        // 背景模糊层：与预览层同一公式（30 模糊半径 / 0.32 surface 着色 × 归一化进度），
        // 随弹层进度从当前值连续渐显到满强度、退场时平滑淡出。
        if (blurActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .milletMiuixBlurEffect(
                        backdrop = backdrop,
                        enabled = progress.value > 0.001f,
                        blurRadius = 30f * progress.value.coerceIn(0f, 1f),
                        blendAlpha = 0.32f * progress.value.coerceIn(0f, 1f),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 0.35f * progress.value.coerceIn(0f, 1f)
                    }
                    .background(scheme.surface),
            )
        }
        // 遮罩点击层（置于模糊层之上、卡片之下）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = maskInteraction,
                    indication = null,
                    onClick = requestDismiss,
                ),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val cardWidth = minOf(300.dp, maxWidth)
            val slideDistancePx = with(LocalDensity.current) {
                (16.dp + ((maxWidth - cardWidth) / 2).coerceAtLeast(0.dp)).toPx()
            }
            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .graphicsLayer {
                        val p = progress.value
                        translationX = -(1f - p) * slideDistancePx
                        val scale = 0.88f + 0.12f * p
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .graphicsLayer {
                        alpha = (progress.value * 2f).coerceIn(0f, 1f)
                    }
                    .then(
                        if (blurActive) {
                            Modifier.milletMiuixBlurEffect(
                                backdrop = backdrop,
                                shape = cardShape,
                                blurRadius = 25f,
                                blendAlpha = 0.82f,
                            )
                        } else {
                            Modifier.background(scheme.surface, cardShape)
                        },
                    )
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
                        onClick = requestDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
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
        // 冷启动恢复会话/自动登录进行中：显示加载态而不是直接闪「登录后显示」。
        if (cardState.loading || cardState.refreshing || controller.qrState.loading) {
            CampusQrCard(
                code = null,
                loading = true,
                error = null,
                onRefresh = { scope.launch { controller.refreshQr(force = true) } },
            )
            return
        }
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
