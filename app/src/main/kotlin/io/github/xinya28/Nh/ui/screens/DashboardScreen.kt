package io.github.xinya28.Nh.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.BuildConfig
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
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberTickerMillis
import io.github.xinya28.Nh.ui.icons.AppSymbol
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/** 首页自动刷新：定时检查各数据源是否过期（校园卡 10 分钟内不重复请求；电费 6 小时；课表 12 小时）。 */
private const val HOME_REFRESH_INTERVAL_MS = 60_000L
private const val CARD_AUTO_REFRESH_MAX_AGE_MS = 10 * 60_000L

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
    val currentCourseName by remember(scheduleConfigured, scheduleState, periodRanges) {
        derivedStateOf {
            when {
                !scheduleConfigured || !scheduleState.loggedIn -> "--"
                scheduleState.periods.isEmpty() -> "--"
                else -> {
                    val now = Instant.ofEpochMilli(ticker.value)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime()
                    currentCourseAt(scheduleState, periodRanges, now)
                        ?.let { scheduleState.displayName(it) }
                        ?: "当前无课"
                }
            }
        }
    }
    DataSummaryCard(
        title = "今日课程",
        value = currentCourseName,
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
        waterState.loading -> "查询中"
        waterState.needsCardLogin -> "需登录"
        waterState.needAcquire || waterState.remainTimes == 0 -> "无码"
        else -> "--"
    }
    val waterCardSummary = when {
        !waterState.configured -> "用水码接口未配置"
        waterCode != null -> buildString {
            waterState.usableTimes?.takeIf { it > 0 }?.let { append("可用 $it 次") }
            val expireText = if (waterExpired) "已过期" else "有效至 ${ElectricStore.formatTime(waterExpireAt ?: 0L)}"
            if (isNotEmpty()) append(" · ")
            append(expireText)
        }
        waterState.loading -> "正在查询…"
        waterState.needsCardLogin -> shortErrorText(waterState.error, "请先登录校园卡")
        waterState.needAcquire -> shortErrorText(
            waterState.error,
            if (waterState.remainTimes == 0) "今日获取次数已用完" else "当前没有有效用水码",
        )
        waterState.remainTimes == 0 -> shortErrorText(waterState.error, "今日获取次数已用完")
        else -> shortErrorText(waterState.error, "尚未获取到用水码")
    }
    DataSummaryCard(
        title = "用水码",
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
 * - 支持下拉刷新（Miuix PullToRefresh）与前台自动刷新（首次进入 / 回到前台 / 每 60 秒检查）。
 */
@Composable
fun DashboardScreen(
    scrollBehavior: ScrollBehavior,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 24.dp,
    state: AppState,
    onOpenSettings: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenCampusCard: () -> Unit,
    onOpenElectricity: () -> Unit,
    onOpenApi: () -> Unit,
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
    val ticker = rememberTickerMillis(15_000L)

    // 电费缓存变化（电费页刷新 / 小组件刷新 / 首页自动刷新）时即时重读
    var electricRevision by remember { mutableIntStateOf(0) }
    DisposableEffect(electricStore) {
        val prefs = appContext.getSharedPreferences(ElectricStore.PREFS_NAME, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> electricRevision++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val room = remember(electricRevision) { electricStore.selectedRoom() }

    // 下拉刷新
    var refreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()
    fun manualRefresh() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            try {
                refreshHomeData(appContext, force = true)
            } finally {
                refreshing = false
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
        HeroStatus.NotConfigured -> "未配置"
        HeroStatus.Expired -> "会话已过期"
        HeroStatus.LoggedIn -> "已登录"
        HeroStatus.LoggedOut -> "未登录"
    }
    val heroBadge = when (hero) {
        HeroStatus.LoggedIn -> "NNU"
        HeroStatus.Expired -> "已过期"
        HeroStatus.NotConfigured -> "未配置"
        HeroStatus.LoggedOut -> "未绑定"
    }
    val heroSubtitle = when (hero) {
        HeroStatus.NotConfigured -> "南师大 (NNU) 接口配置缺失"
        HeroStatus.Expired -> if (cardState.loggedIn) {
            "校园卡会话正常 · 统一身份认证已过期，点击重新登录"
        } else {
            "统一身份认证已过期 · 点击重新登录"
        }
        HeroStatus.LoggedIn -> "统一身份认证 · 会话有效"
        HeroStatus.LoggedOut -> "点击登录 · 统一身份认证"
    }
    val heroAccount = when {
        casUser.isNotBlank() -> "账号 $casUser"
        configured && loggedIn -> "校园服务已连接"
        else -> "尚未绑定账号"
    }

    val balanceValue = when {
        !cardConfigured || !cardState.loggedIn -> "--"
        cardState.hasWallet -> "¥%.2f".format(cardState.balance)
        else -> "--"
    }
    val electricSummary = when {
        !electricConfigured -> "电费接口未配置"
        room == null -> "未添加宿舍 · 点击选择"
        room.kwh == null -> room.displayName.ifBlank { "已选宿舍" } + " · 暂无数据"
        else -> buildString {
            append(room.displayName.ifBlank { "已选宿舍" })
            append(" · 剩余 ")
            append(ElectricStore.formatKwh(room.kwh))
            append(" 度")
            room.updatedAt?.let { append(" · ").append(ElectricStore.formatTime(it)) }
        }
    }
    // 稳定回调引用：避免携带不稳定 lambda 导致卡片无法跳过重组。
    val latestOpenSettings = rememberUpdatedState(onOpenSettings)
    val latestOpenSchedule = rememberUpdatedState(onOpenSchedule)
    val latestOpenCampusCard = rememberUpdatedState(onOpenCampusCard)
    val latestOpenElectricity = rememberUpdatedState(onOpenElectricity)
    val latestOpenApi = rememberUpdatedState(onOpenApi)
    val latestOpenWater = rememberUpdatedState(onOpenWater)
    val openSettings: () -> Unit = remember { { latestOpenSettings.value() } }
    val openSchedule: () -> Unit = remember { { latestOpenSchedule.value() } }
    val openCampusCard: () -> Unit = remember { { latestOpenCampusCard.value() } }
    val openElectricity: () -> Unit = remember { { latestOpenElectricity.value() } }
    val openApi: () -> Unit = remember { { latestOpenApi.value() } }
    val openWater: () -> Unit = remember { { latestOpenWater.value() } }
    val openHero: () -> Unit = remember(loggedIn, scheduleExpired) {
        {
            when {
                scheduleExpired -> latestOpenSchedule.value()
                loggedIn -> latestOpenSettings.value()
                else -> latestOpenCampusCard.value()
            }
        }
    }

    PullToRefresh(
        isRefreshing = refreshing,
        onRefresh = { manualRefresh() },
        modifier = Modifier.fillMaxSize(),
        pullToRefreshState = pullToRefreshState,
        contentPadding = contentPadding,
    ) {
        LazyColumn(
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
                    onClick = openHero,
                )
            }

            if (!configured) {
                item(key = "warning") {
                    WarningCard(
                        message = "南师大 (NNU) 接口尚未配置，点击前往「接口设置」应用南师大预设。",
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
                        title = "宿舍电费",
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
                        title = "校园卡余额",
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
                        title = "接口配置",
                        summary = if (configured) "已配置（NNU）" else "未配置",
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
                        title = "版本",
                        summary = "NNU Helper ${BuildConfig.VERSION_NAME}",
                        startAction = {
                            Icon(
                                imageVector = AppSymbol.Info,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                tint = scheme.onBackground,
                            )
                        },
                    )
                }
            }
        }
    }
}
