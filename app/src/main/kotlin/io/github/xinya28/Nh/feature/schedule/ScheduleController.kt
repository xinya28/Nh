package io.github.xinya28.Nh.feature.schedule

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.feature.auth.AuthSessionStore
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.feature.config.ScheduleEndpoint
import io.github.xinya28.Nh.ui.util.AppStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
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
    /** 当前学期全部课程（已应用调课/停课/补课调整，按周过滤后展示） */
    val courses: List<ScheduleCourse> = emptyList(),
    /** 节次时间（cxjcsj.do），空时用默认 12 节 */
    val periods: List<SchedulePeriod> = emptyList(),
    /** 调课 / 停课 / 补课记录（xsdkkc.do） */
    val changes: List<ScheduleChange> = emptyList(),
    /** 网络、集中实践等未排节次课程（xswpkc.do） */
    val unscheduled: List<ScheduleUnscheduled> = emptyList(),
    /** 当前学期的自定义课名：stableKey -> 名称 */
    val courseRenames: Map<String, String> = emptyMap(),
    val refreshing: Boolean = false,
    /** 最近一次成功拉取时间（毫秒） */
    val fetchedAt: Long = 0L,
    val notice: String? = null,
    val error: String? = null,
    /** 会话过期，需要重新登录 */
    val sessionExpired: Boolean = false,
) {
    /** 有效会话：本地有 Cookie 且未被服务端判定过期。 */
    val sessionValid: Boolean get() = loggedIn && !sessionExpired

    fun coursesInWeek(week: Int): List<ScheduleCourse> = courses.filter { it.activeIn(week) }

    fun todayCourses(week: Int, dayOfWeek: Int): List<ScheduleCourse> =
        courses.filter { it.dayOfWeek == dayOfWeek && it.activeIn(week) }.sortedBy { it.startPeriod }

    /** 课程展示名（优先用户自定义名称）。 */
    fun displayName(c: ScheduleCourse): String = courseRenames[c.stableKey()] ?: c.name
}

/**
 * 课表页状态机：
 * - 统一认证会话（ehallapp Cookie）持久化在 AuthSessionStore；
 * - 课表快照持久化在 ScheduleStore（避免每次进页面都请求，缓存 12 小时内不自动刷新）；
 * - 拉取流程：当前学期 → 今天所在周 → 节次时间 → 整学期课表 → 调课 → 未排节次课程。
 */
class ScheduleController(context: Context) {
    private val appContext = context.applicationContext
    private val sessionStore = AuthSessionStore(appContext)
    private val snapshotStore = ScheduleStore(appContext)
    private val nameStore = ScheduleNameStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var state by mutableStateOf(ScheduleUiState())
        private set

    /** 是否已读取过本地缓存（首页自动刷新复用，避免重复读盘重置当前周次）。 */
    private var hasLoaded = false

    /**
     * 最近一次会话探测/成功请求时间（毫秒）。
     * ehallapp 会话空闲约 20–30 分钟即过期，因此前台每约 10 分钟发一次轻量请求保活。
     */
    @Volatile
    private var lastSessionProbeAt = 0L

    /** 同一时间只允许一个保活探测请求。 */
    @Volatile
    private var keepAliveInFlight = false

    /** 探测进行中收到的刷新请求，等探测结束后再执行，避免并发请求/Cookie 写回竞争。 */
    @Volatile
    private var pendingRefresh = false

    /** 前台保活循环（仅应用前台运行）。 */
    private var foregroundKeepAliveJob: Job? = null

    /** 前台保活循环是否处于活动状态。 */
    @Volatile
    private var foregroundActive = false

    /** 缓存/配置加载互斥，避免前台保活与页面同时初始化状态。 */
    private val loadMutex = Mutex()

    /** 进入页面调用：读取缓存与配置，仅在缓存过期时自动刷新。读盘与解密放到 IO 线程，避免切页动画卡顿。 */
    suspend fun start() {
        if (hasLoaded) {
            // 已加载过缓存：不重读磁盘、不重置状态，仅同步数据源配置并按需刷新/保活。
            val available = withContext(Dispatchers.IO) {
                ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE)
            }
            if (available != state.sourceAvailable) {
                state = state.copy(sourceAvailable = available)
            }
            ensureFresh()
            return
        }
        loadState(autoRefresh = true)
    }

    /**
     * 读取本地会话/配置/快照快照。
     * [autoRefresh] 为 false 时只读初始化，不触发完整课表刷新（前台保活专用）。
     */
    private suspend fun loadState(autoRefresh: Boolean) = loadMutex.withLock {
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val loggedIn = sessionStore.scheduleLoggedIn()
            val available = ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE)
            val snap = snapshotStore.load()
            val today = LocalDate.now().toEpochDay()
            val week = snap.currentWeek(today)
            val now = System.currentTimeMillis()
            val needAuto = available && loggedIn && !state.refreshing &&
                (snap.fetchedAt <= 0L || now - snap.fetchedAt > ScheduleStore.REFRESH_TTL_MS)
            val adjusted = adjustCourses(snap.courses, snap.changes)
            val renames = nameStore.loadForTerm(snap.term)
            Loaded(loggedIn, available, snap, week, needAuto, adjusted, renames)
        }
        state = state.copy(
            loggedIn = loaded.loggedIn,
            sourceAvailable = loaded.available,
            term = loaded.snap.term,
            termName = loaded.snap.termName,
            maxWeek = loaded.snap.maxWeek,
            courses = loaded.adjusted,
            periods = loaded.snap.periods,
            changes = loaded.snap.changes,
            unscheduled = loaded.snap.unscheduled,
            courseRenames = loaded.renames,
            fetchedAt = loaded.snap.fetchedAt,
            week = loaded.week,
            currentWeek = loaded.week,
            error = if (loaded.loggedIn) state.error else null,
            sessionExpired = if (loaded.loggedIn) state.sessionExpired else false,
            notice = if (loaded.loggedIn) state.notice else null,
        )
        hasLoaded = true
        // 以最近一次快照/已有探测时间作为活动基线，避免启动后立刻触发保活。
        lastSessionProbeAt = maxOf(lastSessionProbeAt, loaded.snap.fetchedAt, state.fetchedAt)
        if (autoRefresh && loaded.needAuto) refresh()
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
        if (fetchedAt <= 0L || now - fetchedAt > ScheduleStore.REFRESH_TTL_MS) {
            refresh()
            return
        }
        // 数据缓存未过期：利用轻量 GET 触发 ehallapp 会话续期（或暴露真正过期），不改缓存/不显示刷新动画。
        if (state.sessionExpired) {
            // 之前判定过期（如进程重启 / 网络超时 / CAS SSO 临时失败）：前台重新进入时尝试静默续期，
            // 仍然成功则自动恢复登录态；仅在明确认证页失败后才保持过期提示。
            if (now - lastSessionProbeAt > SESSION_RENEW_RETRY_INTERVAL_MS && !keepAliveInFlight) {
                launchSessionKeepAlive()
            }
            return
        }
        val lastActivity = maxOf(lastSessionProbeAt, fetchedAt, state.fetchedAt)
        if (now - lastActivity > SESSION_KEEPALIVE_INTERVAL_MS && !keepAliveInFlight) {
            launchSessionKeepAlive()
        }
    }

    /**
     * 应用进入前台：启动会话保活循环（幂等），由 MainActivity.onStart 调用。
     * 不依赖首页是否可见：前台每约 60 秒检查一次，仅在已配置、已登录、未过期且
     * 距最近活动/探测超过 [SESSION_KEEPALIVE_INTERVAL_MS] 时才发一次轻量探测，
     * 不触发完整课表刷新；退到后台时由 [stopForegroundKeepAlive] 停止。
     */
    @Synchronized
    fun startForegroundKeepAlive() {
        if (foregroundActive && foregroundKeepAliveJob?.isActive == true) return
        foregroundActive = true
        foregroundKeepAliveJob?.cancel()
        foregroundKeepAliveJob = scope.launch {
            AppLogger.i("Schedule", "前台会话保活启动")
            // 启动首帧附近先让出，避免首轮 loadState/状态写回与冷启动/首屏绘制抢占主线程。
            delay(FOREGROUND_KEEPALIVE_FIRST_DELAY_MS)
            while (isActive) {
                try {
                    foregroundKeepAliveTick()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // 单次检查异常不应终止整个前台保活循环。
                    AppLogger.w("Schedule", "前台保活检查失败 error=${e::class.simpleName}")
                }
                delay(FOREGROUND_KEEPALIVE_TICK_MS)
            }
        }
    }

    /** 应用退到后台：停止前台保活循环，后台不额外耗电（幂等）。 */
    @Synchronized
    fun stopForegroundKeepAlive() {
        val running = foregroundKeepAliveJob?.isActive == true
        foregroundActive = false
        foregroundKeepAliveJob?.cancel()
        foregroundKeepAliveJob = null
        if (running) AppLogger.i("Schedule", "前台会话保活停止")
    }

    /** 前台保活单次检查：只读状态 + 必要时轻量探测，不拉取完整课表。 */
    private suspend fun foregroundKeepAliveTick() {
        if (!ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.SCHEDULE)) return
        if (!hasLoaded) {
            // 只做本地初始化，不因保活触发完整刷新（刷新仍由原有入口触发）。
            loadState(autoRefresh = false)
        }
        if (!state.sourceAvailable || !state.loggedIn) return
        if (state.refreshing || keepAliveInFlight) return
        val now = System.currentTimeMillis()
        val lastActivity = maxOf(lastSessionProbeAt, state.fetchedAt)
        // 已过期时也按较短间隔重试静默续期（CAS SSO Cookie 已加密持久化），恢复成功后自动清过期提示。
        val interval = if (state.sessionExpired) SESSION_RENEW_RETRY_INTERVAL_MS else SESSION_KEEPALIVE_INTERVAL_MS
        if (now - lastActivity > interval) {
            launchSessionKeepAlive()
        }
    }

    /**
     * 轻量会话保活：直接 GET 一个小接口（10 秒超时），成功即续期；
     * 明确 AUTH_EXPIRED 时标记 sessionExpired；普通网络/接口错误只记日志，不改过期状态。
     * 探测路径优先 currentTermPath，其次 weekByDatePath，最后 timetablePath。
     * 异步执行并立即返回，避免阻塞其它数据刷新。
     */
    private fun launchSessionKeepAlive() {
        if (keepAliveInFlight || state.refreshing) return
        keepAliveInFlight = true
        lastSessionProbeAt = System.currentTimeMillis()
        val wasExpired = state.sessionExpired
        scope.launch {
            if (wasExpired) {
                state = state.copy(notice = AppStrings.get(R.string.sched_msg_session_renewing))
            }
            try {
                val ep = ApiConfigStore.resolve(appContext, ApiFeature.SCHEDULE).schedule
                val path: String
                val params: Map<String, String>
                when {
                    ep.currentTermPath.isNotBlank() -> {
                        path = ep.currentTermPath
                        params = emptyMap()
                    }
                    ep.weekByDatePath.isNotBlank() -> {
                        path = ep.weekByDatePath
                        params = mapOf("RQ" to LocalDate.now().toString())
                    }
                    else -> {
                        path = ep.timetablePath
                        params = emptyMap()
                    }
                }
                if (path.isBlank()) {
                    AppLogger.w("Schedule", "会话保活跳过：未配置可探测路径")
                    return@launch
                }
                val api = ScheduleApi(appContext)
                val text = api.fetchText(ep, path, params, timeoutMs = 10_000)
                lastSessionProbeAt = System.currentTimeMillis()
                AppLogger.i("Schedule", "会话保活成功 len=${text.length}")
                if (state.sessionExpired) {
                    state = state.copy(
                        sessionExpired = false,
                        error = null,
                        notice = AppStrings.get(R.string.sched_msg_session_renewed),
                    )
                    // 等探测收尾（释放 keepAliveInFlight）后再触发刷新，避免并发重入。
                    pendingRefresh = true
                }
            } catch (e: ScheduleFetchException) {
                lastSessionProbeAt = System.currentTimeMillis()
                if (e.sessionExpired) {
                    AppLogger.w(
                        "Schedule",
                        "会话保活失败 sessionExpired=true msg=${e.message}",
                    )
                    state = state.copy(
                        sessionExpired = true,
                        error = e.message ?: AppStrings.get(R.string.sched_error_session_expired),
                    )
                } else {
                    // 普通网络/接口错误不得把会话误判为过期。
                    AppLogger.w(
                        "Schedule",
                        "会话保活失败 sessionExpired=false msg=${e.message}",
                    )
                }
            } catch (e: Exception) {
                lastSessionProbeAt = System.currentTimeMillis()
                AppLogger.w(
                    "Schedule",
                    "会话保活失败 sessionExpired=false error=${e::class.simpleName}",
                )
            } finally {
                keepAliveInFlight = false
                if (pendingRefresh) {
                    pendingRefresh = false
                    if (state.loggedIn && state.sourceAvailable) refresh()
                }
            }
        }
    }

    private data class Loaded(
        val loggedIn: Boolean,
        val available: Boolean,
        val snap: ScheduleSnapshot,
        val week: Int,
        val needAuto: Boolean,
        val adjusted: List<ScheduleCourse>,
        val renames: Map<String, String>,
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
        if (keepAliveInFlight) {
            // 保活探测进行中：排队到探测结束后再刷新，避免并发请求与 Cookie 写回竞争。
            pendingRefresh = true
            return
        }
        if (!state.sourceAvailable) {
            state = state.copy(error = ScheduleSource.DETAIL_UNCONFIGURED)
            return
        }
        val cookies = sessionStore.scheduleCookies()
        if (cookies.isBlank() && !sessionStore.scheduleLoggedIn()) {
            state = state.copy(error = AppStrings.get(R.string.sched_error_login_first))
            return
        }
        // 保留旧的 sessionExpired 直到成功或明确结果；避免一次断网就抹掉真实过期提示。
        state = state.copy(refreshing = true, error = null, notice = null)
        scope.launch { doRefresh() }
    }

    private suspend fun doRefresh() {
        val ep = ApiConfigStore.resolve(appContext, ApiFeature.SCHEDULE).schedule
        val api = ScheduleApi(appContext)
        val old = withContext(Dispatchers.IO) { snapshotStore.load() }
        try {
            val term = fetchTerm(api, ep, old)
            val today = LocalDate.now()
            val weekInfo = fetchWeek(api, ep, term, today) ?: run {
                val fallbackWeek = state.week.coerceIn(1, state.maxWeek)
                ScheduleParser.WeekInfo(fallbackWeek, state.maxWeek)
            }
            val periods = if (old.periods.isNotEmpty()) old.periods else fetchPeriods(api, ep)
            // 拉整学期课表（不传 SKZC）；若为空再退回带当前周。
            var courses = fetchCourses(api, ep, term.term, null)
            if (courses.isEmpty()) {
                courses = fetchCourses(api, ep, term.term, weekInfo.week)
            }
            val changes = runCatching { fetchChanges(api, ep, term.term) }.getOrDefault(emptyList())
            val unscheduled = runCatching { fetchUnscheduled(api, ep, term.term) }.getOrDefault(emptyList())
            val adjusted = adjustCourses(courses, changes)
            val renames = withContext(Dispatchers.IO) { nameStore.loadForTerm(term.term) }
            val now = System.currentTimeMillis()
            lastSessionProbeAt = now
            val snap = ScheduleSnapshot(
                term = term.term,
                termName = term.name,
                maxWeek = weekInfo.totalWeeks,
                courses = courses,
                periods = periods,
                fetchedAt = now,
                week = weekInfo.week,
                weekEpochDay = today.toEpochDay(),
                changes = changes,
                unscheduled = unscheduled,
            )
            withContext(Dispatchers.IO) { snapshotStore.save(snap) }
            state = state.copy(
                loggedIn = true,
                refreshing = false,
                term = snap.term,
                termName = snap.termName,
                maxWeek = snap.maxWeek,
                courses = adjusted,
                periods = snap.periods,
                changes = changes,
                unscheduled = unscheduled,
                courseRenames = renames,
                week = weekInfo.week.coerceIn(1, snap.maxWeek),
                currentWeek = weekInfo.week.coerceIn(1, snap.maxWeek),
                fetchedAt = now,
                error = null,
                notice = if (courses.isEmpty()) AppStrings.get(R.string.sched_notice_no_courses) else null,
                sessionExpired = false,
            )
            AppLogger.i(
                "Schedule",
                "课表刷新完成 raw=${courses.size} adjusted=${adjusted.size} changes=${changes.size} unscheduled=${unscheduled.size}",
            )
        } catch (e: ScheduleFetchException) {
            AppLogger.w(
                "Schedule",
                "课表刷新失败 sessionExpired=${e.sessionExpired} msg=${e.message}",
            )
            state = state.copy(
                refreshing = false,
                error = e.message ?: AppStrings.get(R.string.sched_error_fetch_failed),
                // 明确过期 → true；普通网络/接口失败 → 保持之前状态，不把断网误报成过期。
                sessionExpired = if (e.sessionExpired) true else state.sessionExpired,
            )
        } catch (e: Exception) {
            state = state.copy(
                refreshing = false,
                error = AppStrings.get(
                    R.string.sched_error_fetch_failed_detail,
                    e.message ?: AppStrings.get(R.string.sched_error_try_later),
                ),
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

    private fun wrapRows(key: String, rows: List<org.json.JSONObject>): String =
        org.json.JSONObject().apply {
            put("code", "0")
            put(
                "datas",
                org.json.JSONObject().apply {
                    put(
                        key,
                        org.json.JSONObject().apply { put("rows", org.json.JSONArray(rows)) },
                    )
                },
            )
        }.toString()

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
        return ScheduleParser.parseCourses(wrapRows("xscxkb", rows))
    }

    /** 我的调课 / 换课（xsdkkc.do）。请求失败由调用方吞掉。 */
    private suspend fun fetchChanges(
        api: ScheduleApi,
        ep: ScheduleEndpoint,
        term: String,
    ): List<ScheduleChange> {
        if (ep.changePath.isBlank()) return emptyList()
        val params = if (term.isNotBlank()) mapOf("XNXQDM" to term) else emptyMap()
        var rows = api.fetchRows(ep, ep.changePath, params)
        if (rows.isEmpty() && params.isNotEmpty()) {
            rows = api.fetchRows(ep, ep.changePath, emptyMap())
        }
        return ScheduleParser.parseChanges(wrapRows("xsdkkc", rows))
    }

    /** 未排节次课程（xswpkc.do）。请求失败由调用方吞掉。 */
    private suspend fun fetchUnscheduled(
        api: ScheduleApi,
        ep: ScheduleEndpoint,
        term: String,
    ): List<ScheduleUnscheduled> {
        if (ep.unscheduledPath.isBlank()) return emptyList()
        val params = if (term.isNotBlank()) mapOf("XNXQDM" to term) else emptyMap()
        var rows = api.fetchRows(ep, ep.unscheduledPath, params)
        if (rows.isEmpty() && params.isNotEmpty()) {
            rows = api.fetchRows(ep, ep.unscheduledPath, emptyMap())
        }
        return ScheduleParser.parseUnscheduled(wrapRows("xswpkc", rows))
    }

    /** 自定义课程名（trim；空或等于原名视为还原）。 */
    fun renameCourse(course: ScheduleCourse, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed == course.name.trim()) {
            resetCourseName(course)
            return
        }
        val key = course.stableKey()
        nameStore.setCustomName(state.term, key, trimmed)
        state = state.copy(courseRenames = state.courseRenames + (key to trimmed))
    }

    /** 还原课程名。 */
    fun resetCourseName(course: ScheduleCourse) {
        val key = course.stableKey()
        nameStore.clearCustomName(state.term, key)
        state = state.copy(courseRenames = state.courseRenames - key)
    }

    /** 统一认证返回后保存会话。 */
    fun saveSession(cookies: String) {
        val trimmed = cookies.trim()
        if (trimmed.isBlank()) {
            state = state.copy(error = AppStrings.get(R.string.sched_error_no_auth_session))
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
        // 注意：不清 ScheduleNameStore，用户自定义课名跨登录保留。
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

        /** 课表会话保活探测间隔：低于 ehallapp 约 20–30 分钟的空闲超时。 */
        const val SESSION_KEEPALIVE_INTERVAL_MS = 10 * 60_000L

        /** 已判定过期后静默续期重试间隔（前台 / 回到页面时）。 */
        const val SESSION_RENEW_RETRY_INTERVAL_MS = 5 * 60_000L

        /** 前台保活检查周期（秒级检查，是否真正探测由间隔决定）。 */
        private const val FOREGROUND_KEEPALIVE_TICK_MS = 60_000L
        private const val FOREGROUND_KEEPALIVE_FIRST_DELAY_MS = 2_500L

        @Volatile
        private var instance: ScheduleController? = null

        /** 应用进程内共享同一份课表状态（首页、课表页共用）。 */
        fun shared(context: Context): ScheduleController =
            instance ?: synchronized(this) {
                instance ?: ScheduleController(context.applicationContext).also { instance = it }
            }
    }
}
