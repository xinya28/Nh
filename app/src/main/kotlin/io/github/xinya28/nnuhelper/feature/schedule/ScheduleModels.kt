package io.github.xinya28.nnuhelper.feature.schedule

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** 单节课（周视图单元格数据）。 */
data class ScheduleCourse(
    val name: String,
    val location: String = "",
    val teacher: String = "",
    /** 1=周一 … 7=周日 */
    val dayOfWeek: Int,
    /** 起始节次，1 起 */
    val startPeriod: Int,
    /** 结束节次（含） */
    val endPeriod: Int,
    /** 上课周次，空表示每周 */
    val weeks: List<Int> = emptyList(),
) {
    fun activeIn(week: Int): Boolean = weeks.isEmpty() || week in weeks

    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("location", location)
        put("teacher", teacher)
        put("dayOfWeek", dayOfWeek)
        put("startPeriod", startPeriod)
        put("endPeriod", endPeriod)
        put("weeks", JSONArray(weeks))
    }

    companion object {
        fun fromJson(o: JSONObject): ScheduleCourse {
            val weeks = ArrayList<Int>()
            o.optJSONArray("weeks")?.let { arr ->
                for (i in 0 until arr.length()) weeks.add(arr.optInt(i))
            }
            return ScheduleCourse(
                name = o.optString("name", ""),
                location = o.optString("location", ""),
                teacher = o.optString("teacher", ""),
                dayOfWeek = o.optInt("dayOfWeek", 1).coerceIn(1, 7),
                startPeriod = o.optInt("startPeriod", 1).coerceAtLeast(1),
                endPeriod = o.optInt("endPeriod", 1).coerceAtLeast(1),
                weeks = weeks,
            )
        }
    }
}

/** 节次时间（cxjcsj.do）。 */
data class SchedulePeriod(
    val index: Int,
    val start: String = "",
    val end: String = "",
    val label: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("index", index)
        put("start", start)
        put("end", end)
        put("label", label)
    }

    companion object {
        fun fromJson(o: JSONObject): SchedulePeriod = SchedulePeriod(
            index = o.optInt("index", 0),
            start = o.optString("start", ""),
            end = o.optString("end", ""),
            label = o.optString("label", ""),
        )
    }
}

/** 周视图节次数（默认 12 节，来自 cxjcsj.do 的 totalSize）。 */
const val SCHEDULE_PERIODS = 12

/** 课表数据源文案。 */
object ScheduleSource {
    const val STATUS_UNCONFIGURED: String = "课表接口未配置"
    const val STATUS_CONFIGURED: String = "课表接口已配置"
    const val STATUS_LOGGED_OUT: String = "登录后可用"
    const val STATUS_EMPTY: String = "暂无课程数据"

    const val DETAIL_UNCONFIGURED: String =
        "请先在「设置 → 接口设置」中应用本校接口预设或填写课表接口，再登录统一身份认证。"

    const val DETAIL_LOGGED_OUT: String =
        "登录后即可在此展示课程；本应用只保存登录会话，不保存账号密码。"

    const val DETAIL_EMPTY: String =
        "当前学期暂无课程数据，可点击右上角刷新重试。"

    const val MSG_SESSION_EXPIRED: String =
        "登录会话已过期，请重新登录统一身份认证"

    const val MSG_CONFIRM_LOGIN: String = "统一身份认证会话已保存"
}

/**
 * 解析 ehallapp wdkbMobile 接口返回（字段取自缓存样例，缺失字段容错）。
 */
object ScheduleParser {
    private fun rows(body: String, key: String): List<JSONObject> {
        val root = JSONObject(body)
        val datas = root.optJSONObject("datas") ?: return emptyList()
        val block = datas.optJSONObject(key) ?: return emptyList()
        val arr = block.optJSONArray("rows") ?: return emptyList()
        val out = ArrayList<JSONObject>(arr.length())
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { out.add(it) }
        return out
    }

    /** 是否为「会话失效 / 返回了登录页」的响应。 */
    fun looksLikeSessionExpired(body: String): Boolean {
        val t = body.trim()
        if (t.isEmpty()) return true
        if (t.startsWith("<") || t.contains("authserver", ignoreCase = true) ||
            t.contains("<html", ignoreCase = true)
        ) return true
        val root = runCatching { JSONObject(t) }.getOrNull() ?: return true
        val code = root.optString("code", "")
        return code.isNotBlank() && code != "0" && code != "1"
    }

    /** cxdqxnxq.do → (DM, MC, XNDM, XQDM) */
    data class TermInfo(val term: String, val name: String, val xn: String, val xq: String)

    fun parseCurrentTerm(body: String): TermInfo? {
        val r = rows(body, "cxdqxnxq").firstOrNull() ?: return null
        val dm = r.optString("DM").trim()
        if (dm.isBlank()) return null
        return TermInfo(
            term = dm,
            name = r.optString("MC").trim(),
            xn = r.optString("XNDM").trim().ifBlank { dm.substringBeforeLast('-') },
            xq = r.optString("XQDM").trim().ifBlank { dm.substringAfterLast('-') },
        )
    }

    /** cxrqdydzcxq.do → ZC(当前周), ZZC(总周数) */
    data class WeekInfo(val week: Int, val totalWeeks: Int)

    fun parseWeekOfDate(body: String): WeekInfo? {
        val r = rows(body, "cxrqdydzcxq").firstOrNull() ?: return null
        val zc = r.optInt("ZC", 0)
        if (zc <= 0) return null
        val zzc = r.optInt("ZZC", 0).let { if (it > 0) it else 20 }
        return WeekInfo(zc, zzc)
    }

    /** cxjcsj.do → 节次列表，按 DM 升序 */
    fun parsePeriods(body: String): List<SchedulePeriod> {
        return rows(body, "cxjcsj").mapNotNull { r ->
            val dm = r.optInt("DM", 0)
            if (dm <= 0) return@mapNotNull null
            val start = r.optString("KSSJ", "").take(5)
            val end = r.optString("JSSJ", "").take(5)
            val mc = r.optString("MC", "").ifBlank { "第%02d节".format(dm) }
            SchedulePeriod(dm, start, end, mc)
        }.sortedBy { it.index }
    }

    /** xscxkb.do → 课程列表（不按周过滤，含每周的 weeks） */
    fun parseCourses(body: String): List<ScheduleCourse> {
        return rows(body, "xscxkb").mapNotNull { r ->
            val name = r.optString("KCM").trim()
            if (name.isBlank()) return@mapNotNull null
            val day = r.optInt("SKXQ", 0)
            val start = r.optInt("KSJC", 0)
            val end = r.optInt("JSJC", 0)
            if (day !in 1..7 || start <= 0) return@mapNotNull null
            val weeks = parseWeeks(r.optString("SKZC", ""), r.optString("ZCMC", ""))
            ScheduleCourse(
                name = name,
                location = r.optString("JASMC", "").trim(),
                teacher = r.optString("SKJS", "").trim(),
                dayOfWeek = day,
                startPeriod = start,
                endPeriod = if (end >= start) end else start,
                weeks = weeks,
            )
        }
    }

    /** SKZC 位串（第 n 位 = 第 n 周）→ 周次列表；空则回退解析 ZCMC（如「4-18周」）。 */
    fun parseWeeks(skzc: String, zcmc: String = ""): List<Int> {
        val bits = skzc.trim()
        if (bits.isNotEmpty() && bits.all { it == '0' || it == '1' }) {
            val out = ArrayList<Int>()
            for (i in bits.indices) if (bits[i] == '1') out.add(i + 1)
            if (out.isNotEmpty()) return out
        }
        val out = ArrayList<Int>()
        val cleaned = zcmc.trim().removeSuffix("周").replace("单周", "").replace("双周", "")
        Regex("(\\d+)(?:-(\\d+))?").findAll(cleaned).forEach { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return@forEach
            val b = m.groupValues[2].toIntOrNull() ?: a
            if (a <= b && b <= 60) for (w in a..b) out.add(w)
        }
        return out.distinct().sorted()
    }
}

/** 最后一次成功拉取的课表快照（本地持久化，避免每次进页面请求）。 */
data class ScheduleSnapshot(
    val term: String = "",
    val termName: String = "",
    val maxWeek: Int = 20,
    val courses: List<ScheduleCourse> = emptyList(),
    val periods: List<SchedulePeriod> = emptyList(),
    val fetchedAt: Long = 0L,
    /** 拉取时算出的周次与当天 LocalDate.toEpochDay()，用于离线推算当前周。 */
    val week: Int = 1,
    val weekEpochDay: Long = 0L,
) {
    /** 按缓存日期推算今天所在周次（1..maxWeek），无锚点时返回缓存周次。 */
    fun currentWeek(todayEpochDay: Long): Int {
        if (weekEpochDay <= 0L) return week.coerceIn(1, maxWeek)
        val days = (todayEpochDay - weekEpochDay).coerceAtLeast(0L)
        return (week + (days / 7).toInt()).coerceIn(1, maxWeek)
    }
}

/** 课表缓存（SharedPreferences `schedule_cache_prefs`）。 */
class ScheduleStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): ScheduleSnapshot {
        val term = prefs.getString(KEY_TERM, "").orEmpty()
        val termName = prefs.getString(KEY_TERM_NAME, "").orEmpty()
        val maxWeek = prefs.getInt(KEY_MAX_WEEK, 20).coerceIn(1, 60)
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        val week = prefs.getInt(KEY_WEEK, 1).coerceIn(1, 60)
        val weekEpochDay = prefs.getLong(KEY_WEEK_EPOCH_DAY, 0L)
        val courses = ArrayList<ScheduleCourse>()
        runCatching {
            JSONArray(prefs.getString(KEY_COURSES, "[]").orEmpty()).let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { courses.add(ScheduleCourse.fromJson(it)) }
                }
            }
        }
        val periods = ArrayList<SchedulePeriod>()
        runCatching {
            JSONArray(prefs.getString(KEY_PERIODS, "[]").orEmpty()).let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { periods.add(SchedulePeriod.fromJson(it)) }
                }
            }
        }
        return ScheduleSnapshot(term, termName, maxWeek, courses, periods, fetchedAt, week, weekEpochDay)
    }

    fun save(snapshot: ScheduleSnapshot) {
        prefs.edit()
            .putString(KEY_TERM, snapshot.term)
            .putString(KEY_TERM_NAME, snapshot.termName)
            .putInt(KEY_MAX_WEEK, snapshot.maxWeek)
            .putString(KEY_COURSES, JSONArray().apply {
                snapshot.courses.forEach { put(it.toJson()) }
            }.toString())
            .putString(KEY_PERIODS, JSONArray().apply {
                snapshot.periods.forEach { put(it.toJson()) }
            }.toString())
            .putLong(KEY_FETCHED_AT, snapshot.fetchedAt)
            .putInt(KEY_WEEK, snapshot.week)
            .putLong(KEY_WEEK_EPOCH_DAY, snapshot.weekEpochDay)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS = "schedule_cache_prefs"
        private const val KEY_TERM = "term"
        private const val KEY_TERM_NAME = "term_name"
        private const val KEY_MAX_WEEK = "max_week"
        private const val KEY_COURSES = "courses_json"
        private const val KEY_PERIODS = "periods_json"
        private const val KEY_FETCHED_AT = "fetched_at"
        private const val KEY_WEEK = "week_anchor"
        private const val KEY_WEEK_EPOCH_DAY = "week_epoch_day"

        /** 自动刷新阈值：12 小时（课表变化少）。 */
        const val REFRESH_TTL_MS = 12L * 60L * 60L * 1000L
    }
}
