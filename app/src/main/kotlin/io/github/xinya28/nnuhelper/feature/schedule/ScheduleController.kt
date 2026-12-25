package io.github.xinya28.nnuhelper.feature.schedule

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.xinya28.nnuhelper.feature.auth.AuthSessionStore
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.config.ApiFeature
import io.github.xinya28.nnuhelper.feature.config.ScheduleEndpoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ScheduleUiState(
    /** 统一身份认证会话是否已保存 */
    val loggedIn: Boolean = false,
    /** 当前显示的周次（1 起） */
    val week: Int = 1,
    /** 今天实际所在周次（1 起），用于推算每周日期与高亮今天 */
    val currentWeek: Int = 1,
    /** 总周数 */
    val maxWeek: Int = 20,
    /** 当前学年学期（如 2026-2027-1） */
    val term: String = "",
    val termName: String = "",
    /** 课表数据源是否已配置 */
    val sourceAvailable: Boolean = false,
    /** 当前学期全部课程（按周过滤后展示） */
    val courses: List<ScheduleCourse> = emptyList(),
    /** 节次时间（cxjcsj.do），空时用默认 12 节 */
    val periods: List<SchedulePeriod> = emptyList(),
    val refreshing: Boolean = false,
    /** 最近一次成功拉取时间（毫秒） */
    val fetchedAt: Long = 0L,
    val notice: String? = null,
    val error: String? = null,
    /** 会话过期，需要重新登录 */
    val sessionExpired: Boolean = false,
) {
    fun coursesInWeek(week: Int): List<ScheduleCourse> = courses.filter { it.activeIn(week) }

    fun todayCourses(week: Int, dayOfWeek: Int): List<ScheduleCourse> =
        courses.filter { it.dayOfWeek == dayOfWeek && it.activeIn(week) }.sortedBy { it.startPeriod }
}

/**
 * 课表页状态机：
 * - 统一认证会话（ehallapp Cookie）持久化在 AuthSessionStore；
 * - 课表快照持久化在 ScheduleStore（避免每次进页面都请求，缓存 12 小时内不自动刷新）；
 * - 拉取流程：当前学期 → 今天所在周 → 节次时间 → 学期课表。
 */
class ScheduleController(context: Context) {
    private val appContext = context.applicationContext
    private val sessionStore = AuthSessionStore(appContext)
    private val snapshotStore = ScheduleStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var state by mutableStateOf(ScheduleUiState())
        private set

    /** 是否已读取过本地缓存（首页自动刷新复用，避免重复读盘重置当前周次）。 */
    private var hasLoaded = false

    /** 进入页面调用：读取缓存与配置，仅在缓存过期时自动刷新。读盘与解密放到 IO 线程，避免切页动画卡顿。 */
    suspend fun start() {
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val loggedIn = sessionStore.scheduleLoggedIn()
            val available = ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE)
            val snap = snapshotStore.load()
            val today = LocalDate.now().toEpochDay()
            val week = snap.currentWeek(today)
            val now = System.currentTimeMillis()
            val needAuto = available && loggedIn && !state.refreshing &&
                (snap.fetchedAt <= 0L || now - snap.fetchedAt > ScheduleStore.REFRESH_TTL_MS)
            Loaded(loggedIn, available, snap, week, needAuto)
        }
        state = state.copy(
            loggedIn = loaded.loggedIn,
            sourceAvailable = loaded.available,
            term = loaded.snap.term,
            termName = loaded.snap.termName,
            maxWeek = loaded.snap.maxWeek,
            courses = loaded.snap.courses,
            periods = loaded.snap.periods,
            fetchedAt = loaded.snap.fetchedAt,
            week = loaded.week,
            currentWeek = loaded.week,
        )
        hasLoaded = true
        if (loaded.needAuto) refresh()
    }

    /**
     * 首页等入口的自动刷新：尚未加载过缓存时先 [start]；
     * 已加载时仅在课表缓存过期（[ScheduleStore.REFRESH_TTL_MS]）时自动刷新，不重置当前显示周次。
     */
    suspend fun ensureFresh() {
        if (!hasLoaded) {
            start()
            return
        }
        if (state.refreshing) return
        if (!ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE)) return
        if (!state.loggedIn) return
        val now = System.currentTimeMillis()
        val fetchedAt = state.fetchedAt
        if (fetchedAt <= 0L || now - fetchedAt > ScheduleStore.REFRESH_TTL_MS) refresh()
    }

    private data class Loaded(
        val loggedIn: Boolean,
        val available: Boolean,
        val snap: ScheduleSnapshot,
        val week: Int,
        val needAuto: Boolean,
    )

    suspend fun refreshConfig() = start()

    fun setWeek(week: Int) {
        state = state.copy(week = week.coerceIn(1, state.maxWeek))
    }

    fun previousWeek() = setWeek(state.week - 1)
    fun nextWeek() = setWeek(state.week + 1)

    /** 手动刷新（强制请求）。 */
    fun refresh() {
        if (state.refreshing) return
        if (!state.sourceAvailable) {
            state = state.copy(error = ScheduleSource.DETAIL_UNCONFIGURED)
            return
        }
        val cookies = sessionStore.scheduleCookies()
        if (cookies.isBlank() && !sessionStore.scheduleLoggedIn()) {
            state = state.copy(error = "请先登录统一身份认证")
            return
        }
        state = state.copy(refreshing = true, error = null, notice = null, sessionExpired = false)
        scope.launch { doRefresh() }
    }

    private suspend fun doRefresh() {
        val ep = ApiConfigStore.resolve(appContext, ApiFeature.SCHEDULE).schedule
        val api = ScheduleApi(appContext)
        val old = snapshotStore.load()
        try {
            val term = fetchTerm(api, ep, old)
            val today = LocalDate.now()
            val weekInfo = fetchWeek(api, ep, term, today) ?: run {
                val fallbackWeek = state.week.coerceIn(1, state.maxWeek)
                ScheduleParser.WeekInfo(fallbackWeek, state.maxWeek)
            }
            val periods = if (old.periods.isNotEmpty()) old.periods else fetchPeriods(api, ep)
            var courses = fetchCourses(api, ep, term.term, weekInfo.week)
            if (courses.isEmpty()) {
                courses = fetchCourses(api, ep, term.term, null)
            }
            val now = System.currentTimeMillis()
            val snap = ScheduleSnapshot(
                term = term.term,
                termName = term.name,
                maxWeek = weekInfo.totalWeeks,
                courses = courses,
                periods = periods,
                fetchedAt = now,
                week = weekInfo.week,
                weekEpochDay = today.toEpochDay(),
            )
            snapshotStore.save(snap)
            state = state.copy(
                loggedIn = true,
                refreshing = false,
                term = snap.term,
                termName = snap.termName,
                maxWeek = snap.maxWeek,
                courses = snap.courses,
                periods = snap.periods,
                week = weekInfo.week.coerceIn(1, snap.maxWeek),
                currentWeek = weekInfo.week.coerceIn(1, snap.maxWeek),
                fetchedAt = now,
                error = null,
                notice = if (courses.isEmpty()) "当前学期暂无课程数据" else null,
                sessionExpired = false,
            )
        } catch (e: ScheduleFetchException) {
            state = state.copy(
                refreshing = false,
                error = e.message ?: "课表获取失败",
                sessionExpired = e.sessionExpired,
            )
        } catch (e: Exception) {
            state = state.copy(
                refreshing = false,
                error = "课表获取失败：${e.message ?: "请稍后重试"}",
            )
        }
    }

    private suspend fun fetchTerm(
        api: ScheduleApi,
        ep: ScheduleEndpoint,
        old: ScheduleSnapshot,
    ): ScheduleParser.TermInfo {
        if (ep.currentTermPath.isNotBlank()) {
            runCatching {
                val text = api.fetchText(ep, ep.currentTermPath)
                ScheduleParser.parseCurrentTerm(text)
            }.getOrNull()?.let { return it }
        }
        if (old.term.isNotBlank()) {
            return ScheduleParser.TermInfo(
                term = old.term,
                name = old.termName,
                xn = old.term.substringBeforeLast('-'),
                xq = old.term.substringAfterLast('-'),
            )
        }
        // 兜底按入学年份推断：8 月起为秋季学期（xq=1），否则为春季学期（xq=2）
        val today = LocalDate.now()
        val xq = if (today.monthValue >= 8) "1" else "2"
        val xn = if (today.monthValue >= 8) "${today.year}-${today.year + 1}"
        else "${today.year - 1}-${today.year}"
        return ScheduleParser.TermInfo("$xn-$xq", "", xn, xq)
    }

    private suspend fun fetchWeek(
        api: ScheduleApi,
        ep: ScheduleEndpoint,
        term: ScheduleParser.TermInfo,
        today: LocalDate,
    ): ScheduleParser.WeekInfo? {
        if (ep.weekByDatePath.isBlank()) return null
        return runCatching {
            val text = api.fetchText(
                ep,
                ep.weekByDatePath,
                mapOf(
                    "RQ" to today.toString(),
                    "XN" to term.xn,
                    "XQ" to term.xq,
                ),
            )
            ScheduleParser.parseWeekOfDate(text)
        }.getOrNull()
    }

    private suspend fun fetchPeriods(api: ScheduleApi, ep: ScheduleEndpoint): List<SchedulePeriod> {
        if (ep.periodsPath.isBlank()) return emptyList()
        return runCatching {
            ScheduleParser.parsePeriods(api.fetchText(ep, ep.periodsPath))
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchCourses(
        api: ScheduleApi,
        ep: ScheduleEndpoint,
        term: String,
        week: Int?,
    ): List<ScheduleCourse> {
        val params = LinkedHashMap<String, String>()
        params["XNXQDM"] = term
        if (week != null) params["SKZC"] = week.toString()
        val rows = api.fetchRows(ep, ep.timetablePath, params)
        // 复用解析逻辑：把 rows 重新封装为原响应结构
        val body = org.json.JSONObject().apply {
            put("code", "0")
            put(
                "datas",
                org.json.JSONObject().apply {
                    put(
                        "xscxkb",
                        org.json.JSONObject().apply { put("rows", org.json.JSONArray(rows)) },
                    )
                },
            )
        }.toString()
        return ScheduleParser.parseCourses(body)
    }

    /** 统一认证返回后保存会话。 */
    fun saveSession(cookies: String) {
        val trimmed = cookies.trim()
        if (trimmed.isBlank()) {
            state = state.copy(error = "未获取到统一认证登录态，请重试")
            return
        }
        sessionStore.saveScheduleSession(trimmed)
        state = state.copy(
            loggedIn = true,
            error = null,
            sessionExpired = false,
            notice = ScheduleSource.MSG_CONFIRM_LOGIN,
        )
        refresh()
    }

    fun logout() {
        sessionStore.clearScheduleSession()
        snapshotStore.clear()
        state = ScheduleUiState(
            loggedIn = false,
            sourceAvailable = ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE),
        )
    }

    fun clearNotice() {
        if (state.notice != null) state = state.copy(notice = null)
    }

    fun close() {
        scope.cancel()
    }

    companion object {
        const val MAX_WEEK = 20

        @Volatile
        private var instance: ScheduleController? = null

        /** 应用进程内共享同一份课表状态（首页、课表页共用）。 */
        fun shared(context: Context): ScheduleController =
            instance ?: synchronized(this) {
                instance ?: ScheduleController(context.applicationContext).also { instance = it }
            }
    }
}
