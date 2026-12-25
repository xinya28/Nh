package io.github.xinya28.nnuhelper.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.feature.auth.AuthWebMode
import io.github.xinya28.nnuhelper.feature.auth.UnifiedAuthWebViewDialog
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.config.ApiFeature
import io.github.xinya28.nnuhelper.feature.schedule.SCHEDULE_PERIODS
import io.github.xinya28.nnuhelper.feature.schedule.ScheduleController
import io.github.xinya28.nnuhelper.feature.schedule.ScheduleCourse
import io.github.xinya28.nnuhelper.feature.schedule.SchedulePeriod
import io.github.xinya28.nnuhelper.feature.schedule.ScheduleSource
import io.github.xinya28.nnuhelper.ui.components.WarningCard
import io.github.xinya28.nnuhelper.ui.components.WarningLevel
import io.github.xinya28.nnuhelper.ui.components.rememberTickerMillis
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalReduceMotion
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import io.github.xinya28.nnuhelper.ui.theme.isMaterialStyle
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import io.github.xinya28.nnuhelper.ui.components.StyleTextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

private val WEEKDAY_LABELS = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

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
                    val label = if (nextStart < 17 * 60) "午休" else "晚休"
                    items.add(GridItem.BreakBand(label, y, BREAK_HEIGHT))
                    y += BREAK_HEIGHT
                }
            }
        }
    }
    return GridLayout(periodCount, items, sectionTop, y)
}

private fun courseColor(name: String): Color = COURSE_PALETTE[abs(name.hashCode()) % COURSE_PALETTE.size]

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
    val controller = remember { ScheduleController(context) }
    val state = controller.state
    var showAuth by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var detailCourse by remember { mutableStateOf<ScheduleCourse?>(null) }
    var ready by remember { mutableStateOf(false) }

    DisposableEffect(controller) {
        onDispose { controller.close() }
    }
    LaunchedEffect(apiConfig) {
        controller.start()
        ready = true
    }

    // 低开销时钟：仅在课表页 RESUMED 时更新，且不在整页作用域读值（只给 WeekGridPage 做高亮判断）
    val ticker = rememberTickerMillis(15_000L)

    val colorScheme = MiuixTheme.colorScheme
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val today = LocalDate.now()
    val todayIndex = today.dayOfWeek.value

    val maxWeek = state.maxWeek.coerceAtLeast(1)
    var displayedWeek by remember { mutableStateOf(state.week) }
    LaunchedEffect(state.week, maxWeek) {
        displayedWeek = state.week.coerceIn(1, maxWeek)
    }

    Box(modifier = Modifier.fillMaxSize().background(colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶栏：居中「第 N 周」+ 上下箭头；右侧刷新 / 更多
            val materialStyle = isMaterialStyle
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
                    .height(if (materialStyle) 64.dp else 52.dp)
                    .then(if (materialStyle) Modifier.background(colorScheme.surface) else Modifier),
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

                val displayedWeekNow = pagerState.currentPage + 1
                val mondayThisWeek = today.minusDays((todayIndex - 1).toLong())
                val displayedMonday = mondayThisWeek.plusDays(7L * (displayedWeekNow - state.currentWeek))
                WeekdayHeader(
                    monday = displayedMonday,
                    todayIndex = todayIndex,
                    highlightToday = displayedWeekNow == state.currentWeek,
                )

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        beyondViewportPageCount = 1,
                    ) { page ->
                        val week = page + 1
                        val weekCourses = remember(state.courses, week) { state.coursesInWeek(week) }
                        WeekGridPage(
                            week = week,
                            isCurrentWeek = week == state.currentWeek,
                            todayIndex = todayIndex,
                            courses = weekCourses,
                            periods = state.periods,
                            ticker = ticker,
                            bottomPadding = bottomContentPadding,
                            onCourseClick = { detailCourse = it },
                        )
                    }

                    if (state.error != null) {
                        WarningCard(
                            message = state.error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .align(Alignment.TopCenter),
                            level = WarningLevel.Error,
                            action = {
                                if (state.sessionExpired) {
                                    TextButton(text = "重新登录", onClick = { showAuth = true })
                                } else {
                                    TextButton(text = "重试", onClick = { controller.refresh() })
                                }
                            },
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
                                text = if (state.termName.isNotBlank()) "${state.termName} · 暂无排课" else "当前学期暂无排课",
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
                    text = "正在加载课表…",
                    fontSize = 14.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        // 更多菜单
        if (showMore) {
            SheetOverlay(onDismiss = { showMore = false }) {
                val updatedText = remember(state.fetchedAt) {
                    if (state.fetchedAt <= 0L) "尚未拉取"
                    else "上次更新 " + Instant.ofEpochMilli(state.fetchedAt)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "课表",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = buildString {
                            append("学期：")
                            append(state.termName.ifBlank { state.term.ifBlank { "—" } })
                            append("\n共 ${state.maxWeek} 周 · 当前第 ${state.currentWeek} 周")
                            append("\n$updatedText")
                        },
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(
                            text = "回到本周",
                            onClick = {
                                showMore = false
                                controller.setWeek(state.currentWeek)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = if (state.refreshing) "刷新中…" else "刷新课表",
                            onClick = {
                                showMore = false
                                controller.refresh()
                            },
                            modifier = Modifier.weight(1f),
                            primary = true,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (onOpenSettings != null) {
                            TextButton(
                                text = "设置",
                                onClick = {
                                    showMore = false
                                    onOpenSettings()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (state.loggedIn) {
                            TextButton(
                                text = "退出登录",
                                onClick = {
                                    showMore = false
                                    controller.logout()
                                },
                                modifier = Modifier.weight(1f),
                                primary = true,
                            )
                        }
                    }
                }
            }
        }

        // 课程详情
        detailCourse?.let { course ->
            SheetOverlay(onDismiss = { detailCourse = null }) {
                val periods = state.periods.associateBy { it.index }
                val timeText = buildString {
                    append(WEEKDAY_LABELS[course.dayOfWeek - 1])
                    append(" ")
                    append(
                        if (course.startPeriod == course.endPeriod) "第 ${course.startPeriod} 节"
                        else "第 ${course.startPeriod}-${course.endPeriod} 节"
                    )
                    val s = periods[course.startPeriod]?.start.orEmpty()
                    val e = periods[course.endPeriod]?.end.orEmpty()
                    if (s.isNotBlank() && e.isNotBlank()) append("（$s-$e）")
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = course.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = timeText,
                        fontSize = 13.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                    if (course.location.isNotBlank()) {
                        Text(
                            text = "地点：${course.location}",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (course.teacher.isNotBlank()) {
                        Text(
                            text = "教师：${course.teacher}",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (course.weeks.isNotEmpty()) {
                        Text(
                            text = "周次：${formatWeeks(course.weeks)}",
                            fontSize = 13.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        TextButton(
                            text = "关闭",
                            onClick = { detailCourse = null },
                            primary = true,
                        )
                    }
                }
            }
        }
    }

    if (showAuth) {
        UnifiedAuthWebViewDialog(
            mode = AuthWebMode.Schedule,
            onResult = { result ->
                controller.saveSession(result.cookies)
                if (controller.state.loggedIn) showAuth = false
            },
            onDismiss = { showAuth = false },
        )
    }
}

/** 周次紧凑格式化：1-8,10,12-16 → "1-8、10、12-16 周"。 */
private fun formatWeeks(weeks: List<Int>): String {
    val sorted = weeks.distinct().sorted()
    if (sorted.isEmpty()) return "每周"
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
    return out.joinToString("、") + " 周"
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
            val materialStyle = isMaterialStyle
            Text(
                text = "第 $week 周",
                fontSize = if (materialStyle) 22.sp else 21.sp,
                fontWeight = if (materialStyle) FontWeight.Normal else FontWeight.SemiBold,
                color = colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val shape = CircleShape
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(shape)
                        .clickable(enabled = week > 1) { onPrevious() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppSymbol.Arrow,
                        contentDescription = "上一周",
                        tint = if (week > 1) colorScheme.onSurfaceVariantSummary
                        else colorScheme.onSurfaceVariantSummary.copy(alpha = 0.25f),
                        modifier = Modifier.size(14.dp).rotate(-90f),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(shape)
                        .clickable(enabled = week < maxWeek) { onNext() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppSymbol.Arrow,
                        contentDescription = "下一周",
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
                        contentDescription = "刷新课表",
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

@Composable
private fun RoundIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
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
                    text = WEEKDAY_LABELS[i],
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
    ticker: State<Long>,
    bottomPadding: Dp,
    onCourseClick: (ScheduleCourse) -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val tokens = LocalUiStyle.current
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
                                    modifier = Modifier.width(TIME_COLUMN_WIDTH),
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
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(19.dp)
                                        .background(
                                            color = if (tokens.isDark) Color(0xFF1F1F1F) else Color(0xFFE6E6EA),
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
                val base = courseColor(course.name)
                val bg = if (tokens.isDark) base.copy(alpha = 0.26f) else base.copy(alpha = 0.15f)
                val fg = if (tokens.isDark) lerp(base, Color.White, 0.62f) else lerp(base, Color.Black, 0.28f)
                val lineCount = ((cardHeight - 8.dp) / 16.dp).toInt().coerceIn(1, 5)
                val showLocation = (endP - startP + 1) >= 2 && cardHeight >= 74.dp && course.location.isNotBlank()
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
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = course.name,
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
        StyledCard(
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
            text = "统一身份认证",
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "登录统一身份认证后，这里会显示本学期课表。本应用只保存登录会话，不保存账号密码。",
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
            text = "统一认证登录",
            onClick = onLogin,
            primary = true,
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
