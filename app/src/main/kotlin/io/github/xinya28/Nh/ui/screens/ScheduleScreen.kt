package io.github.xinya28.Nh.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.auth.AuthWebMode
import io.github.xinya28.Nh.feature.auth.UnifiedAuthWebViewDialog
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.feature.schedule.SCHEDULE_PERIODS
import io.github.xinya28.Nh.feature.schedule.ScheduleController
import io.github.xinya28.Nh.feature.schedule.ScheduleCourse
import io.github.xinya28.Nh.feature.schedule.SchedulePeriod
import io.github.xinya28.Nh.feature.schedule.ScheduleUnscheduled
import io.github.xinya28.Nh.feature.schedule.ScheduleSource
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import io.github.xinya28.Nh.ui.util.AnimatedExpand
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.rememberTickerMillis
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.theme.isInDarkTheme
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.TextField as TextField
import io.github.xinya28.Nh.ui.util.LocalScreenActive

private val WEEKDAY_LABEL_RES = listOf(
    R.string.sched_weekday_mon,
    R.string.sched_weekday_tue,
    R.string.sched_weekday_wed,
    R.string.sched_weekday_thu,
    R.string.sched_weekday_fri,
    R.string.sched_weekday_sat,
    R.string.sched_weekday_sun,
)

/** 课程色板（照搬 Nexio 课程的 iOS 系配色：蓝/绿/橙/紫/粉/青/靛/红）。 */
private val COURSE_PALETTE = listOf(
    Color(0xFF3478F6),
    Color(0xFF34C759),
    Color(0xFFFF9500),
    Color(0xFFAF52DE),
    Color(0xFFFF2D55),
    Color(0xFF32ADE6),
    Color(0xFF5856D6),
    Color(0xFFFF3B30),
)

private val SECTION_HEIGHT = 48.dp
private val BREAK_HEIGHT = 26.dp
private val TIME_COLUMN_WIDTH = 36.dp

/** 网格布局项：节次行 / 午休晚休分隔带。 */
private sealed interface GridItem {
    val top: Dp

    data class Section(val index: Int, override val top: Dp) : GridItem
    data class BreakBand(val label: String, override val top: Dp, val height: Dp) : GridItem
}

private class GridLayout(
    val periodCount: Int,
    val items: List<GridItem>,
    val sectionTop: Map<Int, Dp>,
    val totalHeight: Dp,
)

private fun minutesOf(hhmm: String): Int? {
    val parts = hhmm.trim().split(":")
    if (parts.size < 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].take(2).toIntOrNull() ?: return null
    return h * 60 + m
}

private fun computeGridLayout(periods: List<SchedulePeriod>, periodCount: Int): GridLayout {
    val byIndex = periods.associateBy { it.index }
    val items = ArrayList<GridItem>()
    val sectionTop = HashMap<Int, Dp>()
    var y = 0.dp
    for (p in 1..periodCount) {
        sectionTop[p] = y
        items.add(GridItem.Section(p, y))
        y += SECTION_HEIGHT
        if (p < periodCount) {
            val endMin = minutesOf(byIndex[p]?.end.orEmpty()) ?: byIndex[p]?.end?.let { minutesOf(it) }
            val nextStart = minutesOf(byIndex[p + 1]?.start.orEmpty())
            if (endMin != null && nextStart != null) {
                val gap = nextStart - endMin
                if (gap >= 60) {
                    val label = if (nextStart < 17 * 60) AppStrings.get(R.string.sched_break_lunch)
                    else AppStrings.get(R.string.sched_break_evening)
                    items.add(GridItem.BreakBand(label, y, BREAK_HEIGHT))
                    y += BREAK_HEIGHT
                }
            }
        }
    }
    return GridLayout(periodCount, items, sectionTop, y)
}

private fun courseColor(key: String): Color = COURSE_PALETTE[abs(key.hashCode()) % COURSE_PALETTE.size]

/**
 * 课表页（照搬 Nexio 课程表 2.0.x 的周视图排版）：
 * - 顶栏：居中「第 N 周」+ 上下箭头切换周次，右侧刷新与更多；
 * - 星期头：周一…周日 + 周日期，今天高亮；
 * - 节次时间列 + 午休/晚休分隔带 + 7 列课程网格（课程色卡片，当前节次时间高亮）；
 * - 左右滑动 / 箭头切换周次；点击课程弹出详情卡；
 * - 未登录统一认证、接口未配置、加载中、空课表都有对应状态。
 */
@Composable
fun ScheduleScreen(
    scrollBehavior: ScrollBehavior? = null,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 24.dp,
    onOpenSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    ApiConfigStore.bind(appContext)
    val apiConfig by ApiConfigStore.state.collectAsState()
    val configured = remember(apiConfig) {
        ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE)
    }
    val controller = remember { ScheduleController.shared(context) }
    val state = controller.state
    var showAuth by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var detailCourse by remember { mutableStateOf<ScheduleCourse?>(null) }
    val onCourseClick: (ScheduleCourse) -> Unit = remember { { course -> detailCourse = course } }
    var ready by remember { mutableStateOf(false) }
    val screenActiveState = LocalScreenActive.current

    // 预热常驻但未切到课表 Tab 时不加载，避免启动期多余请求；真正可见后再 start()。
    LaunchedEffect(apiConfig, screenActiveState) {
        snapshotFlow { screenActiveState.value }.collect { active ->
            if (active) {
                controller.start()
                ready = true
            }
        }
    }

    // 低开销时钟：仅在课表页 RESUMED 时更新，且不在整页作用域读值（只给 WeekGridPage 做高亮判断）
    val ticker = rememberTickerMillis(15_000L) { screenActiveState.value }

    val colorScheme = MiuixTheme.colorScheme
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val today = LocalDate.now()
    val todayIndex = today.dayOfWeek.value

    val maxWeek = state.maxWeek.coerceAtLeast(1)
    var displayedWeek by remember { mutableStateOf(state.week) }
    LaunchedEffect(state.week, maxWeek) {
        displayedWeek = state.week.coerceIn(1, maxWeek)
    }

    Box(modifier = Modifier.fillMaxSize().background(colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏：居中「第 N 周」+ 上下箭头；右侧刷新 / 更多
            ScheduleTopBar(
                week = displayedWeek,
                maxWeek = maxWeek,
                refreshing = state.refreshing,
                loggedIn = state.loggedIn,
                onPrevious = controller::previousWeek,
                onNext = controller::nextWeek,
                onRefresh = { controller.refresh() },
                onMore = { showMore = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusTop)
                    .height(52.dp),
            )

            if (!ready) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f))
            } else if (!configured) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    ScheduleStateView(
                        icon = AppSymbol.Schedule,
                        title = ScheduleSource.STATUS_UNCONFIGURED,
                        detail = ScheduleSource.DETAIL_UNCONFIGURED,
                    )
                }
            } else if (!state.loggedIn) {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    ScheduleLoginView(
                        error = state.error,
                        onLogin = { showAuth = true },
                    )
                }
            } else {
                // 首次就绪后才创建 Pager，初始页直接取自控制器已加载的真实周次
                val pagerState = rememberPagerState(
                    initialPage = (state.week - 1).coerceIn(0, (maxWeek - 1).coerceAtLeast(0)),
                    pageCount = { maxWeek },
                )
                var programmaticTarget by remember { mutableStateOf<Int?>(null) }
                LaunchedEffect(pagerState) {
                    snapshotFlow { pagerState.currentPage }.collect { displayedWeek = it + 1 }
                }
                LaunchedEffect(state.week, maxWeek) {
                    val target = (state.week - 1).coerceIn(0, (maxWeek - 1).coerceAtLeast(0))
                    if (pagerState.currentPage != target) {
                        programmaticTarget = target
                        if (abs(target - pagerState.currentPage) > 2) {
                            pagerState.scrollToPage(target)
                        } else {
                            pagerState.animateScrollToPage(target)
                        }
                        programmaticTarget = null
                    }
                }
                LaunchedEffect(pagerState, maxWeek) {
                    snapshotFlow { pagerState.settledPage }.collect { page ->
                        if (programmaticTarget == null) {
                            val w = (page + 1).coerceIn(1, maxWeek)
                            if (w != controller.state.week) controller.setWeek(w)
                        }
                    }
                }

                val displayedWeekNow = displayedWeek
                val mondayThisWeek = today.minusDays((todayIndex - 1).toLong())
                val displayedMonday = mondayThisWeek.plusDays(7L * (displayedWeekNow - state.currentWeek))
                ScheduleNoticeSection(
                    unscheduled = state.unscheduled,
                    swapNotices = remember(state.changes) {
                        state.changes.filter { it.isSwap }.map { it.noticeText() }
                    },
                )
                WeekdayHeader(
                    monday = displayedMonday,
                    todayIndex = todayIndex,
                    highlightToday = displayedWeekNow == state.currentWeek,
                )

                if (state.error != null) {
                    WarningCard(
                        message = state.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        level = WarningLevel.Error,
                        action = {
                            if (state.sessionExpired) {
                                TextButton(text = stringResource(R.string.sched_action_relogin), onClick = { showAuth = true })
                            } else {
                                TextButton(text = stringResource(R.string.sched_action_retry), onClick = { controller.refresh() })
                            }
                        },
                    )
                }

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        beyondViewportPageCount = 0,
                    ) { page ->
                        val week = page + 1
                        val weekCourses = remember(state.courses, week) { state.coursesInWeek(week) }
                        WeekGridPage(
                            week = week,
                            isCurrentWeek = week == state.currentWeek,
                            todayIndex = todayIndex,
                            courses = weekCourses,
                            periods = state.periods,
                            courseRenames = state.courseRenames,
                            ticker = ticker,
                            bottomPadding = bottomContentPadding,
                            onCourseClick = onCourseClick,
                        )
                    }

                    if (state.courses.isEmpty() && !state.refreshing && state.error == null) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 96.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = ScheduleSource.STATUS_EMPTY,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                            Text(
                                text = if (state.termName.isNotBlank()) stringResource(R.string.sched_empty_with_term, state.termName)
                                else stringResource(R.string.sched_empty_current_term),
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariantSummary.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }

        if (state.refreshing && state.loggedIn && state.courses.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.sched_loading),
                    fontSize = 14.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        // 更多菜单
        if (showMore) {
            SheetOverlay(onDismiss = { showMore = false }) {
                val updatedText = remember(state.fetchedAt) {
                    if (state.fetchedAt <= 0L) AppStrings.get(R.string.sched_not_fetched)
                    else AppStrings.get(
                        R.string.sched_last_updated,
                        Instant.ofEpochMilli(state.fetchedAt)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("MM-dd HH:mm")),
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.sched_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.sched_info_summary,
                            state.termName.ifBlank { state.term.ifBlank { "—" } },
                            state.maxWeek,
                            state.currentWeek,
                            updatedText,
                        ),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(
                            text = stringResource(R.string.sched_action_back_to_current_week),
                            onClick = {
                                showMore = false
                                controller.setWeek(state.currentWeek)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = if (state.refreshing) stringResource(R.string.sched_action_refreshing)
                            else stringResource(R.string.sched_action_refresh),
                            onClick = {
                                showMore = false
                                controller.refresh()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (onOpenSettings != null) {
                            TextButton(
                                text = stringResource(R.string.sched_action_settings),
                                onClick = {
                                    showMore = false
                                    onOpenSettings()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (state.loggedIn) {
                            TextButton(
                                text = stringResource(R.string.sched_action_sign_out),
                                onClick = {
                                    showMore = false
                                    controller.logout()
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

    // 课程详情：Miuix 玻璃底部面板（带弹簧 \/ 渐显动画）
    val detail = detailCourse
    val detailPeriods = remember(state.periods) { state.periods.associateBy { it.index } }
    CourseDetailSheetHost(
        show = detail != null,
        course = detail,
        displayName = detail?.let { state.displayName(it) },
        isRenamed = detail?.let { state.courseRenames.containsKey(it.stableKey()) } == true,
        periods = detailPeriods,
        bottomInset = bottomContentPadding,
        onDismiss = { detailCourse = null },
        onRename = { c, newName -> controller.renameCourse(c, newName) },
        onResetName = { c -> controller.resetCourseName(c) },
    )

    if (showAuth) {
        UnifiedAuthWebViewDialog(
            mode = AuthWebMode.Schedule,
            onResult = { result ->
                if (result.cookies.isNotBlank()) {
                    controller.saveSession(result.cookies)
                    showAuth = false
                }
            },
            onDismiss = { showAuth = false },
        )
    }
}

/** 周次紧凑格式化：1-8,10,12-16 → "1-8、10、12-16 周"。 */
private fun formatWeeks(weeks: List<Int>): String {
    val sorted = weeks.distinct().sorted()
    if (sorted.isEmpty()) return AppStrings.get(R.string.sched_every_week)
    val out = ArrayList<String>()
    var start = sorted.first()
    var prev = start
    for (w in sorted.drop(1)) {
        if (w == prev + 1) {
            prev = w
        } else {
            out.add(if (start == prev) "$start" else "$start-$prev")
            start = w
            prev = w
        }
    }
    out.add(if (start == prev) "$start" else "$start-$prev")
    if (out.size == 1 && !out[0].contains('-')) {
        return AppStrings.get(R.string.sched_weeks_single, sorted.first())
    }
    return AppStrings.get(
        R.string.sched_weeks_list,
        out.joinToString(AppStrings.get(R.string.sched_weeks_separator)),
    )
}

@Composable
private fun ScheduleTopBar(
    week: Int,
    maxWeek: Int,
    refreshing: Boolean,
    loggedIn: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRefresh: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    Box(modifier = modifier) {
        // 居中：第 N 周 + 上下箭头
        Row(
            modifier = Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.sched_week_title, week),
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = week > 1,
                    modifier = Modifier.size(20.dp),
                    minWidth = 20.dp,
                    minHeight = 20.dp,
                    cornerRadius = 10.dp,
                ) {
                    Icon(
                        imageVector = AppSymbol.Arrow,
                        contentDescription = stringResource(R.string.sched_cd_previous_week),
                        tint = if (week > 1) colorScheme.onSurfaceVariantSummary
                        else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.25f),
                        modifier = Modifier.size(14.dp).rotate(-90f),
                    )
                }
                IconButton(
                    onClick = onNext,
                    enabled = week < maxWeek,
                    modifier = Modifier.size(20.dp),
                    minWidth = 20.dp,
                    minHeight = 20.dp,
                    cornerRadius = 10.dp,
                ) {
                    Icon(
                        imageVector = AppSymbol.Arrow,
                        contentDescription = stringResource(R.string.sched_cd_next_week),
                        tint = if (week < maxWeek) colorScheme.onSurfaceVariantSummary
                        else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.25f),
                        modifier = Modifier.size(14.dp).rotate(90f),
                    )
                }
            }
        }
        // 右侧操作
        Row(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (loggedIn) {
                // 仅在刷新中运行动画，且旋转用 graphicsLayer 延迟读取，避免每帧重组顶栏
                val refreshAngle = if (refreshing && !reduceMotion) {
                    val infinite = rememberInfiniteTransition(label = "refresh")
                    infinite.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 900, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "refreshAngle",
                    )
                } else null
                RoundIconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = AppSymbol.Refresh,
                        contentDescription = stringResource(R.string.sched_action_refresh),
                        tint = colorScheme.onSurface,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = refreshAngle?.value ?: 0f },
                    )
                }
            }
            RoundIconButton(onClick = onMore) {
                Text(
                    text = "⋯",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
            }
        }
    }
}

/** 圆形图标按钮：Miuix IconButton，cornerRadius 设为边长一半即圆形。 */
@Composable
private fun RoundIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(38.dp),
        minWidth = 38.dp,
        minHeight = 38.dp,
        cornerRadius = 19.dp,
        content = content,
    )
}

@Composable
private fun WeekdayHeader(
    monday: LocalDate,
    todayIndex: Int,
    highlightToday: Boolean,
) {
    val colorScheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(modifier = Modifier.width(TIME_COLUMN_WIDTH))
        for (i in 0 until 7) {
            val date = monday.plusDays(i.toLong())
            val isToday = highlightToday && (i + 1) == todayIndex
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = stringResource(WEEKDAY_LABEL_RES[i]),
                    fontSize = 14.sp,
                    fontWeight = if (isToday) FontWeight.Medium else FontWeight.Normal,
                    color = if (isToday) colorScheme.primary else colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = "${date.monthValue}/${date.dayOfMonth}",
                    fontSize = 11.sp,
                    color = if (isToday) colorScheme.primary else colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WeekGridPage(
    week: Int,
    isCurrentWeek: Boolean,
    todayIndex: Int,
    courses: List<ScheduleCourse>,
    periods: List<SchedulePeriod>,
    courseRenames: Map<String, String>,
    ticker: State<Long>,
    bottomPadding: Dp,
    onCourseClick: (ScheduleCourse) -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = isInDarkTheme()
    val periodCount = remember(periods) {
        (periods.maxOfOrNull { it.index } ?: 0).coerceAtLeast(SCHEDULE_PERIODS)
    }
    val timeByIndex = remember(periods) { periods.associateBy { it.index } }
    val layout = remember(periods, periodCount) { computeGridLayout(periods, periodCount) }
    val scrollState = rememberScrollState()
    // 只有「当前节次」变化时才重组本页（tick 每 15s 一次，但绝大多数 tick 不改变结果）
    val activePeriod by remember(periods, isCurrentWeek) {
        derivedStateOf {
            if (!isCurrentWeek) return@derivedStateOf -1
            val cal = java.util.Calendar.getInstance()
            cal.timeInMillis = ticker.value
            val mins = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
            periods.firstOrNull { p ->
                val s = minutesOf(p.start)
                val e = minutesOf(p.end)
                s != null && e != null && mins in s until e
            }?.index ?: -1
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .verticalScroll(scrollState, overscrollEffect = null),
    ) {
        val dayWidth = (maxWidth - TIME_COLUMN_WIDTH) / 7
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(layout.totalHeight + bottomPadding),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                layout.items.forEach { item ->
                    when (item) {
                        is GridItem.Section -> {
                            val period = timeByIndex[item.index]
                            val isNow = isCurrentWeek && item.index == activePeriod
                            val numberColor = if (isNow) colorScheme.primary else colorScheme.onSurface
                            val timeColor = if (isNow) colorScheme.primary else colorScheme.onSurfaceVariantSummary
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(SECTION_HEIGHT),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(TIME_COLUMN_WIDTH)
                                        .clearAndSetSemantics { },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(1.dp),
                                ) {
                                    Text(
                                        text = item.index.toString(),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = numberColor,
                                        lineHeight = 18.sp,
                                    )
                                    if (!period?.start.isNullOrBlank()) {
                                        Text(
                                            text = period.start,
                                            fontSize = 10.sp,
                                            color = timeColor,
                                            lineHeight = 11.sp,
                                            maxLines = 1,
                                        )
                                    }
                                    if (!period?.end.isNullOrBlank()) {
                                        Text(
                                            text = period.end,
                                            fontSize = 10.sp,
                                            color = timeColor,
                                            lineHeight = 11.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }

                        is GridItem.BreakBand -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(item.height)
                                    .padding(horizontal = 6.dp)
                                    .clearAndSetSemantics { },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(19.dp)
                                        .background(
                                            color = if (isDark) Color(0xFF1F1F1F) else Color(0xFFE6E6EA),
                                            shape = RoundedCornerShape(10.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = item.label,
                                        fontSize = 12.sp,
                                        color = colorScheme.onSurfaceVariantSummary,
                                        lineHeight = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 课程卡片
            courses.forEach { course ->
                val day = course.dayOfWeek.coerceIn(1, 7)
                val startP = course.startPeriod.coerceIn(1, layout.periodCount)
                val endP = course.endPeriod.coerceIn(startP, layout.periodCount)
                val top = layout.sectionTop[startP] ?: 0.dp
                val bottom = (layout.sectionTop[endP] ?: top) + SECTION_HEIGHT
                val cardHeight = (bottom - top - 3.dp).coerceAtLeast(SECTION_HEIGHT - 3.dp)
                val cardWidth = dayWidth - 4.dp
                val base = courseColor(course.stableKey())
                val bg = if (isDark) base.copy(alpha = 0.26f) else base.copy(alpha = 0.15f)
                val fg = if (isDark) lerp(base, Color.White, 0.62f) else lerp(base, Color.Black, 0.28f)
                val lineCount = ((cardHeight - 8.dp) / 16.dp).toInt().coerceIn(1, 5)
                val showLocation = (endP - startP + 1) >= 2 && cardHeight >= 74.dp && course.location.isNotBlank()
                // miuix 无对应组件：课表网格课程卡片（按节次绝对定位、课程名生成配色），Foundation 最小封装。
                Box(
                    modifier = Modifier
                        .offset(
                            x = TIME_COLUMN_WIDTH + dayWidth * (day - 1) + 2.dp,
                            y = top + 1.dp,
                        )
                        .size(cardWidth, cardHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bg)
                        .clickable { onCourseClick(course) }
                        .semantics(mergeDescendants = true) { }
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = courseRenames[course.stableKey()] ?: course.name,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = fg,
                            textAlign = TextAlign.Center,
                            maxLines = if (showLocation) (lineCount - 2).coerceAtLeast(1) else lineCount,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (showLocation) {
                            Text(
                                text = course.location,
                                fontSize = 9.sp,
                                lineHeight = 11.sp,
                                color = fg.copy(alpha = 0.82f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 顶部信息区：未排节次课程 \/ 换课通知 折叠卡片（默认折叠，避免挤占课表网格）。 */
@Composable
private fun ScheduleNoticeSection(
    unscheduled: List<ScheduleUnscheduled>,
    swapNotices: List<String>,
) {
    if (unscheduled.isEmpty() && swapNotices.isEmpty()) return
    val colorScheme = MiuixTheme.colorScheme
    var showUnscheduled by rememberSaveable { mutableStateOf(false) }
    var showSwaps by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (unscheduled.isNotEmpty()) {
            NoticeCollapseCard(
                title = stringResource(R.string.sched_unscheduled_title, unscheduled.size),
                expanded = showUnscheduled,
                onToggle = { showUnscheduled = !showUnscheduled },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    unscheduled.forEach { item ->
                        val line = buildList {
                            if (item.weeksText.isNotBlank()) add(item.weeksText)
                            if (item.courseCode.isNotBlank()) add(item.courseCode)
                            if (item.name.isNotBlank()) add(item.name)
                        }.joinToString(" ") + if (item.teacher.isNotBlank()) " -- ${item.teacher}" else ""
                        Text(
                            text = line,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
        if (swapNotices.isNotEmpty()) {
            NoticeCollapseCard(
                title = stringResource(R.string.sched_swaps_title, swapNotices.size),
                expanded = showSwaps,
                onToggle = { showSwaps = !showSwaps },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    swapNotices.forEach { notice ->
                        Text(
                            text = notice,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeCollapseCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onToggle() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (expanded) stringResource(R.string.sched_collapse)
                    else stringResource(R.string.sched_expand),
                    fontSize = 12.sp,
                    color = colorScheme.primary,
                )
            }
            AnimatedExpand(visible = expanded) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    content()
                }
            }
        }
    }
}

/**
 * 课程详情底部面板：Miuix Card 表面 + 滑入/淡入动画（遵守减弱动效）。
 *
 * Miuix GlassBottomSheet 在真机虚拟屏上会出现玻璃面板透明（与设置项玻璃下拉同类自采样问题），
 * 因此这里用不透明的 Miuix Card + 自绘底部滑入/淡出动画（miuix 无可用可靠底部面板组件时的最小封装）。
 */
@Composable
private fun CourseDetailSheetHost(
    show: Boolean,
    course: ScheduleCourse?,
    displayName: String?,
    isRenamed: Boolean,
    periods: Map<Int, SchedulePeriod>,
    bottomInset: Dp,
    onDismiss: () -> Unit,
    onRename: (ScheduleCourse, String) -> Unit,
    onResetName: (ScheduleCourse) -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    // 退场动画期间 course / displayName 已置空，保留最后一次的值用于渲染
    var lastCourse by remember { mutableStateOf<ScheduleCourse?>(course) }
    if (course != null) lastCourse = course
    var lastDisplayName by remember { mutableStateOf<String?>(displayName) }
    if (displayName != null) lastDisplayName = displayName
    val c = course ?: lastCourse ?: return
    val shownName = displayName ?: lastDisplayName ?: c.name
    val colorScheme = MiuixTheme.colorScheme

    var renaming by remember(c.stableKey()) { mutableStateOf(false) }
    val nameField = rememberTextFieldState(initialText = shownName)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = show,
            enter = fadeIn(tween(if (reduceMotion) 0 else 180)),
            exit = fadeOut(tween(if (reduceMotion) 0 else 160)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDismiss() },
            )
        }
        AnimatedVisibility(
            visible = show,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = if (reduceMotion) {
                fadeIn(tween(0))
            } else {
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 380f),
                ) { it } + fadeIn(tween(200))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(0))
            } else {
                slideOutVertically(animationSpec = tween(220)) { it } + fadeOut(tween(160))
            },
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = bottomInset + 12.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = shownName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (!renaming) {
                            TextButton(
                                text = stringResource(R.string.sched_action_rename),
                                onClick = {
                                    nameField.setTextAndPlaceCursorAtEnd(shownName)
                                    renaming = true
                                },
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    }
                    if (isRenamed) {
                        Text(
                            text = stringResource(R.string.sched_original_name, c.name),
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DetailField(stringResource(R.string.sched_field_time), formatCourseTime(c, periods))
                        if (c.location.isNotBlank()) {
                            DetailField(stringResource(R.string.sched_field_location), c.location)
                        }
                        if (c.teacher.isNotBlank()) {
                            DetailField(stringResource(R.string.sched_field_teacher), c.teacher)
                        }
                        DetailField(stringResource(R.string.sched_field_weeks), formatWeeks(c.weeks))
                        if (c.courseCode.isNotBlank()) {
                            val sectionText = if (c.section.isNotBlank()) {
                                stringResource(R.string.sched_section_suffix, c.section)
                            } else {
                                ""
                            }
                            DetailField(
                                stringResource(R.string.sched_field_course_code),
                                buildString {
                                    append(c.courseCode)
                                    if (sectionText.isNotBlank()) {
                                        append(" · ")
                                        append(sectionText)
                                    }
                                },
                            )
                        }
                        AnimatedExpand(visible = renaming) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextField(
                                    state = nameField,
                                    label = stringResource(R.string.sched_field_course_name),
                                    modifier = Modifier.fillMaxWidth(),
                                    lineLimits = TextFieldLineLimits.SingleLine,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    TextButton(
                                        text = stringResource(R.string.sched_action_save),
                                        onClick = {
                                            onRename(c, nameField.text.toString())
                                            renaming = false
                                        },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                    )
                                    TextButton(
                                        text = stringResource(R.string.sched_action_cancel),
                                        onClick = { renaming = false },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.size(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isRenamed && !renaming) {
                            TextButton(
                                text = stringResource(R.string.sched_action_restore_name),
                                onClick = { onResetName(c) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        TextButton(
                            text = stringResource(R.string.sched_action_close),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailField(label: String, value: String) {
    val colorScheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.width(64.dp),
        )
        Text(
            text = value,
            fontSize = 13.sp,
            color = colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun formatCourseTime(course: ScheduleCourse, periods: Map<Int, SchedulePeriod>): String {
    val out = StringBuilder()
    out.append(AppStrings.get(WEEKDAY_LABEL_RES[course.dayOfWeek.coerceIn(1, 7) - 1]))
    out.append(" ")
    out.append(
        if (course.startPeriod == course.endPeriod) {
            AppStrings.get(R.string.sched_period_single, course.startPeriod)
        } else {
            AppStrings.get(R.string.sched_period_range, course.startPeriod, course.endPeriod)
        },
    )
    val s = periods[course.startPeriod]?.start.orEmpty()
    val e = periods[course.endPeriod]?.end.orEmpty()
    if (s.isNotBlank() && e.isNotBlank()) {
        out.append(AppStrings.get(R.string.sched_time_range_suffix, s, e))
    }
    return out.toString()
}

/** miuix 无对应可用组件（Miuix OverlayDialog 真机不显示）：页内遮罩 + Miuix Card 最小封装（已验证可用）。 */
@Composable
private fun SheetOverlay(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onDismiss() },
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { },
        ) {
            content()
        }
    }
}

@Composable
private fun ScheduleLoginView(
    error: String?,
    onLogin: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = AppSymbol.Schedule,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.sched_auth_title),
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.sched_login_detail),
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                fontSize = 12.sp,
                color = colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        TextButton(
            text = stringResource(R.string.sched_action_login),
            onClick = onLogin,
            colors = ButtonDefaults.textButtonColorsPrimary(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ScheduleStateView(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
) {
    val colorScheme = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(40.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = detail,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
    }
}
