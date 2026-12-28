package io.github.xinya28.Nh.feature.schedule

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import org.json.JSONArray
import org.json.JSONObject

/** 清洗接口字段：去掉首尾空白，把 "null" / "undefined" 这类字符串视为空。 */
internal fun cleanField(raw: String?): String {
    val t = raw?.trim().orEmpty()
    if (t.equals("null", ignoreCase = true) || t.equals("undefined", ignoreCase = true)) return ""
    return t
}

/** 教师字段规范化：去掉 "/工号" 后缀（如 王宏/06278 → 王宏），仅 "/" 或空白视为空。 */
internal fun normalizeTeacher(raw: String?): String {
    val t = cleanField(raw)
    if (t.isEmpty()) return ""
    val idx = t.indexOf('/')
    if (idx >= 0) return t.substring(0, idx).trim()
    return t
}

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
    /** 课程编号（KCH） */
    val courseCode: String = "",
    /** 课序号（KXH） */
    val section: String = "",
    /** 教学班 ID（JXBID） */
    val classId: String = "",
) {
    fun activeIn(week: Int): Boolean = weeks.isEmpty() || week in weeks

    /** 稳定标识：优先 课程编号|课序号，否则 课程名|教师。 */
    fun stableKey(): String =
        if (courseCode.isNotBlank()) "$courseCode|$section" else "$name|$teacher"

    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("location", location)
        put("teacher", teacher)
        put("dayOfWeek", dayOfWeek)
        put("startPeriod", startPeriod)
        put("endPeriod", endPeriod)
        put("weeks", JSONArray(weeks))
        put("courseCode", courseCode)
        put("section", section)
        put("classId", classId)
    }

    companion object {
        fun fromJson(o: JSONObject): ScheduleCourse {
            val weeks = ArrayList<Int>()
            o.optJSONArray("weeks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val w = arr.optInt(i)
                    if (w > 0) weeks.add(w)
                }
            }
            return ScheduleCourse(
                name = cleanField(o.optString("name", "")),
                location = cleanField(o.optString("location", "")),
                teacher = cleanField(o.optString("teacher", "")),
                dayOfWeek = o.optInt("dayOfWeek", 1).coerceIn(1, 7),
                startPeriod = o.optInt("startPeriod", 1).coerceAtLeast(1),
                endPeriod = o.optInt("endPeriod", 1).coerceAtLeast(1),
                weeks = weeks,
                courseCode = cleanField(o.optString("courseCode", "")),
                section = cleanField(o.optString("section", "")),
                classId = cleanField(o.optString("classId", "")),
            )
        }
    }
}

/** 调课 / 停课 / 补课记录（xsdkkc.do，我的调课）。 */
data class ScheduleChange(
    /** TKLXDM：01=调课(换课)，02=停课，03=补课(加课) */
    val kind: String = "",
    val courseName: String = "",
    val courseCode: String = "",
    val section: String = "",
    val origDay: Int = 0,
    val origStart: Int = 0,
    val origEnd: Int = 0,
    val origWeeks: List<Int> = emptyList(),
    val origLocation: String = "",
    val origTeacher: String = "",
    val newDay: Int = 0,
    val newStart: Int = 0,
    val newEnd: Int = 0,
    val newWeeks: List<Int> = emptyList(),
    val newLocation: String = "",
    val newTeacher: String = "",
    val applyTime: String = "",
) {
    val isSwap: Boolean get() = kind == "01"
    val isCancel: Boolean get() = kind == "02"
    val isAdd: Boolean get() = kind == "03"

    fun hasOrig(): Boolean =
        origDay in 1..7 || origStart > 0 || origWeeks.isNotEmpty()

    fun hasNew(): Boolean =
        newDay in 1..7 || newStart > 0 || newWeeks.isNotEmpty()

    fun origText(): String = formatSlot(origWeeks, origDay, origStart, origEnd, origLocation)

    fun newText(): String = formatSlot(newWeeks, newDay, newStart, newEnd, newLocation)

    /** 官方 App 风格的中文说明文案。 */
    fun noticeText(): String {
        val name = courseName.ifBlank { AppStrings.get(R.string.sched_course_default_name) }
        return when {
            isSwap -> {
                val o = origText()
                val n = newText()
                when {
                    o.isNotBlank() && n.isNotBlank() ->
                        AppStrings.get(R.string.sched_notice_swap_both, o, name, n)
                    o.isNotBlank() -> AppStrings.get(R.string.sched_notice_swap_orig_adjusted, o, name)
                    n.isNotBlank() -> AppStrings.get(R.string.sched_notice_swap_new_only, name, n)
                    else -> AppStrings.get(R.string.sched_notice_swap_generic, name)
                }
            }
            isCancel -> {
                val o = origText()
                if (o.isNotBlank()) AppStrings.get(R.string.sched_notice_cancel_with_orig, o, name)
                else AppStrings.get(R.string.sched_notice_cancel, name)
            }
            isAdd -> {
                val n = newText()
                if (n.isNotBlank()) AppStrings.get(R.string.sched_notice_add_with_new, n, name)
                else AppStrings.get(R.string.sched_notice_add_generic, name)
            }
            else -> {
                val o = origText()
                val n = newText()
                if (o.isNotBlank() && n.isNotBlank()) AppStrings.get(R.string.sched_notice_change_both, o, name, n)
                else AppStrings.get(R.string.sched_notice_change_generic, name)
            }
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("kind", kind)
        put("courseName", courseName)
        put("courseCode", courseCode)
        put("section", section)
        put("origDay", origDay)
        put("origStart", origStart)
        put("origEnd", origEnd)
        put("origWeeks", JSONArray(origWeeks))
        put("origLocation", origLocation)
        put("origTeacher", origTeacher)
        put("newDay", newDay)
        put("newStart", newStart)
        put("newEnd", newEnd)
        put("newWeeks", JSONArray(newWeeks))
        put("newLocation", newLocation)
        put("newTeacher", newTeacher)
        put("applyTime", applyTime)
    }

    companion object {
        fun fromJson(o: JSONObject): ScheduleChange {
            fun weeksOf(key: String): List<Int> {
                val out = ArrayList<Int>()
                o.optJSONArray(key)?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val w = arr.optInt(i)
                        if (w > 0) out.add(w)
                    }
                }
                return out
            }
            return ScheduleChange(
                kind = cleanField(o.optString("kind", "")),
                courseName = cleanField(o.optString("courseName", "")),
                courseCode = cleanField(o.optString("courseCode", "")),
                section = cleanField(o.optString("section", "")),
                origDay = o.optInt("origDay", 0).let { if (it in 1..7) it else 0 },
                origStart = o.optInt("origStart", 0).coerceAtLeast(0),
                origEnd = o.optInt("origEnd", 0).coerceAtLeast(0),
                origWeeks = weeksOf("origWeeks"),
                origLocation = cleanField(o.optString("origLocation", "")),
                origTeacher = normalizeTeacher(o.optString("origTeacher", "")),
                newDay = o.optInt("newDay", 0).let { if (it in 1..7) it else 0 },
                newStart = o.optInt("newStart", 0).coerceAtLeast(0),
                newEnd = o.optInt("newEnd", 0).coerceAtLeast(0),
                newWeeks = weeksOf("newWeeks"),
                newLocation = cleanField(o.optString("newLocation", "")),
                newTeacher = normalizeTeacher(o.optString("newTeacher", "")),
                applyTime = cleanField(o.optString("applyTime", "")),
            )
        }
    }
}

/** 未排节次课程（xswpkc.do，如网络课程 / 集中实践）。 */
data class ScheduleUnscheduled(
    val name: String = "",
    val courseCode: String = "",
    val teacher: String = "",
    /** SKZC 原文本（如 "4-18周"，可能为空） */
    val weeksText: String = "",
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("courseCode", courseCode)
        put("teacher", teacher)
        put("weeksText", weeksText)
    }

    companion object {
        fun fromJson(o: JSONObject): ScheduleUnscheduled = ScheduleUnscheduled(
            name = cleanField(o.optString("name", "")),
            courseCode = cleanField(o.optString("courseCode", "")),
            teacher = cleanField(o.optString("teacher", "")),
            weeksText = cleanField(o.optString("weeksText", "")),
        )
    }
}

private val WEEKDAY_NAME_RES = intArrayOf(
    0,
    R.string.sched_weekday_full_mon,
    R.string.sched_weekday_full_tue,
    R.string.sched_weekday_full_wed,
    R.string.sched_weekday_full_thu,
    R.string.sched_weekday_full_fri,
    R.string.sched_weekday_full_sat,
    R.string.sched_weekday_full_sun,
)

/** 周次列表 → 中文文本，如 [16] → "16周"、[4..18] → "4-18周"。 */
internal fun formatWeeksText(weeks: List<Int>): String {
    val sorted = weeks.filter { it > 0 }.distinct().sorted()
    if (sorted.isEmpty()) return ""
    val parts = ArrayList<String>()
    var start = sorted[0]
    var prev = sorted[0]
    for (i in 1 until sorted.size) {
        val w = sorted[i]
        if (w == prev + 1) {
            prev = w
        } else {
            parts.add(if (start == prev) "$start" else "$start-$prev")
            start = w
            prev = w
        }
    }
    parts.add(if (start == prev) "$start" else "$start-$prev")
    if (parts.size == 1 && !parts[0].contains('-')) {
        return AppStrings.get(R.string.sched_weeks_text_single, sorted.first())
    }
    return AppStrings.get(
        R.string.sched_weeks_text_format,
        parts.joinToString(AppStrings.get(R.string.sched_weeks_parts_separator)),
    )
}

private fun formatSlot(
    weeks: List<Int>,
    day: Int,
    start: Int,
    end: Int,
    location: String,
): String {
    val parts = ArrayList<String>()
    val w = formatWeeksText(weeks)
    if (w.isNotBlank()) parts.add(w)
    if (day in 1..7) parts.add(AppStrings.get(WEEKDAY_NAME_RES[day]))
    if (start > 0) {
        val e = if (end > start) end else start
        parts.add(
            if (e > start) AppStrings.get(R.string.sched_period_text_range, start, e)
            else AppStrings.get(R.string.sched_period_text_single, start),
        )
    }
    if (parts.isEmpty()) return ""
    val base = parts.joinToString(" ")
    return if (location.isNotBlank()) base + location else base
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
    val STATUS_UNCONFIGURED: String get() = AppStrings.get(R.string.sched_status_unconfigured)
    val STATUS_CONFIGURED: String get() = AppStrings.get(R.string.sched_status_configured)
    val STATUS_LOGGED_OUT: String get() = AppStrings.get(R.string.sched_status_logged_out)
    val STATUS_EMPTY: String get() = AppStrings.get(R.string.sched_status_empty)

    val DETAIL_UNCONFIGURED: String
        get() = AppStrings.get(R.string.sched_detail_unconfigured)

    val DETAIL_LOGGED_OUT: String
        get() = AppStrings.get(R.string.sched_detail_logged_out)

    val DETAIL_EMPTY: String
        get() = AppStrings.get(R.string.sched_detail_empty)

    val MSG_SESSION_EXPIRED: String
        get() = AppStrings.get(R.string.sched_msg_session_expired)

    val MSG_CONFIRM_LOGIN: String get() = AppStrings.get(R.string.sched_msg_confirm_login)
}

/**
 * 解析 ehallapp wdkbMobile 接口返回（字段取自缓存样例，缺失字段容错）。
 */
enum class ScheduleResponseKind { OK, AUTH_EXPIRED, API_ERROR, TRANSIENT }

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

    /** 兼容旧调用：仅当 classifyResponse 确认是 AUTH_EXPIRED 才为 true。 */
    fun looksLikeSessionExpired(body: String): Boolean =
        classifyResponse(body, 200, "", null) == ScheduleResponseKind.AUTH_EXPIRED

    /**
     * 明确区分：课程数据正常 / 真正认证过期 / 接口业务错误 / 网络或网关暂时失败。
     * 真正会话过期只认：重定向到 authserver/CAS 登录页、明确 CAS 登录标记、HTTP 401、
     * 或 JSON code 401/403/认证关键词。ehallapp 返回的 HTTP 403 非 JSON 页通常是
     * 带 $_ts 的 WAF/抗爬挑战页（http 403、https 412），归 TRANSIENT 交给 WebView 重试。
     */
    fun classifyResponse(
        body: String?,
        httpCode: Int,
        finalUrl: String,
        authLoginUrl: String? = null,
    ): ScheduleResponseKind {
        val t = body.orEmpty().trim()
        val finalHost = UriHost.of(finalUrl)
        val authHost = UriHost.of(authLoginUrl.orEmpty())
        // 1) 被重定向到认证服务器 / CAS 登录路径
        if (finalUrl.contains("authserver", ignoreCase = true) ||
            finalUrl.contains("/cas/login", ignoreCase = true) ||
            finalUrl.contains("cas/login", ignoreCase = true) ||
            (authHost.isNotBlank() && finalHost.isNotBlank() && finalHost == authHost)
        ) return ScheduleResponseKind.AUTH_EXPIRED
        // 2) body 含明确 CAS 登录页标记
        if (t.isNotEmpty() && hasAuthMarkup(t)) return ScheduleResponseKind.AUTH_EXPIRED

        // 3) JSON 响应
        val root = if (t.startsWith("{") || t.startsWith("[")) runCatching { JSONObject(t) }.getOrNull() else null
        if (root != null) {
            val code = root.optString("code", "").trim()
            val msg = listOf(
                root.optString("message", ""),
                root.optString("msg", ""),
                root.optString("error", ""),
                root.optString("errorMessage", ""),
            ).joinToString(" ").lowercase()
            if (code == "401" || code == "403" || containsAuthKeyword(msg)) {
                return ScheduleResponseKind.AUTH_EXPIRED
            }
            if (code.isEmpty() || code == "0" || code == "1") return ScheduleResponseKind.OK
            return ScheduleResponseKind.API_ERROR
        }
        if (t.startsWith("[") && runCatching { org.json.JSONArray(t) }.isSuccess) {
            // 合法 JSON 数组但不是课表对象结构，属于接口返回异常而非认证过期
            return ScheduleResponseKind.API_ERROR
        }
        // 4) 非 JSON（HTML/文本）：仅 HTTP 401 视为认证过期；
        //    HTTP 403 且非认证标记/非 JSON 常见于 WAF 挑战页，归暂时性失败；
        //    空响应、5xx、网关/维护页同样归 TRANSIENT。
        if (httpCode == 401) return ScheduleResponseKind.AUTH_EXPIRED
        return ScheduleResponseKind.TRANSIENT
    }

    /** 判断是否像 ehallapp 的 WAF/抗爬挑战页（仅用于日志标注，不改变分类枚举）。 */
    fun looksLikeWafChallenge(body: String?): Boolean {
        val t = body.orEmpty()
        if (t.isBlank()) return false
        val s = t.trimStart()
        if (s.startsWith("{") || s.startsWith("[")) return false
        if (hasAuthMarkup(t)) return false
        val lower = t.lowercase()
        if (lower.contains("\$_ts") || lower.contains("\$ts") || lower.contains("_ts=") ||
            lower.contains("window._ts") || lower.contains("challenge") ||
            lower.contains("waf") || lower.contains("412")
        ) return true
        return looksLikeHtmlPage(t)
    }

    private fun looksLikeHtmlPage(body: String): Boolean {
        val head = body.trimStart().take(400).lowercase()
        return head.startsWith("<!doctype html") || head.startsWith("<html") ||
            head.contains("<script") || head.contains("<body") || head.contains("<head")
    }

    private fun hasAuthMarkup(body: String): Boolean {
        val lower = body.lowercase()
        return lower.contains("authserver") ||
            lower.contains("/authserver/login") ||
            body.contains("统一身份认证") ||
            lower.contains("name=\"execution\"") ||
            lower.contains("name='execution'") ||
            lower.contains("id=\"casloginform\"") ||
            lower.contains("id='casloginform'") ||
            lower.contains("casloginform")
    }

    private fun containsAuthKeyword(msg: String): Boolean {
        if (msg.isBlank()) return false
        val keywords = listOf(
            "未登录", "登录", "认证", "过期", "失效", "重新登录",
            "unauthorized", "session expired", "session_expired", "sessionexpired",
            "not logged in", "login required", "please login", "please log in",
        )
        return keywords.any { msg.contains(it) }
    }

    private object UriHost {
        fun of(url: String): String = runCatching {
            java.net.URI(url.trim()).host.orEmpty().lowercase().removePrefix("www.")
        }.getOrDefault("")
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
            val mc = r.optString("MC", "").ifBlank { AppStrings.get(R.string.sched_period_single, dm) }
            SchedulePeriod(dm, start, end, mc)
        }.sortedBy { it.index }
    }

    /** xscxkb.do → 课程列表（不按周过滤，含每周的 weeks；清洗字段并去重） */
    fun parseCourses(body: String): List<ScheduleCourse> {
        val out = ArrayList<ScheduleCourse>()
        val seen = HashSet<String>()
        for (r in rows(body, "xscxkb")) {
            val name = cleanField(r.optString("KCM", ""))
            if (name.isBlank()) continue
            val day = r.optInt("SKXQ", 0)
            val start = r.optInt("KSJC", 0)
            val end = r.optInt("JSJC", 0)
            if (day !in 1..7 || start <= 0) continue
            val weeks = parseWeeks(r.optString("SKZC", ""), r.optString("ZCMC", ""))
            val course = ScheduleCourse(
                name = name,
                location = cleanField(r.optString("JASMC", "")),
                teacher = cleanField(r.optString("SKJS", "")),
                dayOfWeek = day,
                startPeriod = start,
                endPeriod = if (end >= start) end else start,
                weeks = weeks,
                courseCode = cleanField(r.optString("KCH", "")),
                section = cleanField(r.optString("KXH", "")),
                classId = cleanField(r.optString("JXBID", "")),
            )
            val dedupeKey = listOf(
                course.stableKey(), course.name, course.dayOfWeek.toString(),
                course.startPeriod.toString(), course.endPeriod.toString(),
                course.weeks.joinToString(","), course.location, course.teacher,
            ).joinToString("|")
            if (seen.add(dedupeKey)) out.add(course)
        }
        return out
    }

    /** xsdkkc.do → 调课/停课/补课列表（保留接口顺序）。 */
    fun parseChanges(body: String): List<ScheduleChange> {
        val out = ArrayList<ScheduleChange>()
        for (r in rows(body, "xsdkkc")) {
            val kind = cleanField(r.optString("TKLXDM", ""))
            val courseName = cleanField(r.optString("KCM", ""))
            if (courseName.isBlank() && kind.isBlank()) continue
            val origDayRaw = r.optInt("SKXQ", 0)
            val origStartRaw = r.optInt("KSJC", 0)
            val origEndRaw = r.optInt("JSJC", 0)
            val origDay = if (origDayRaw in 1..7) origDayRaw else 0
            val origStart = origStartRaw.coerceAtLeast(0)
            val origEnd = if (origStart > 0) origEndRaw.coerceAtLeast(origStart) else origEndRaw.coerceAtLeast(0)
            val newDayRaw = r.optInt("XSKXQ", 0)
            val newStartRaw = r.optInt("XKSJC", 0)
            val newEndRaw = r.optInt("XJSJC", 0)
            val newDay = if (newDayRaw in 1..7) newDayRaw else 0
            val newStart = newStartRaw.coerceAtLeast(0)
            val newEnd = if (newStart > 0) newEndRaw.coerceAtLeast(newStart) else newEndRaw.coerceAtLeast(0)
            val origWeeks = if (origDay == 0 && origStart == 0) emptyList()
            else parseWeeks(r.optString("SKZC", ""), r.optString("ZCMC", ""))
            val newWeeks = if (newDay == 0 && newStart == 0) emptyList()
            else parseWeeks(r.optString("XSKZC", ""), r.optString("XZCMC", ""))
            out.add(
                ScheduleChange(
                    kind = kind,
                    courseName = courseName,
                    courseCode = cleanField(r.optString("KCH", "")),
                    section = cleanField(r.optString("KXH", "")),
                    origDay = origDay,
                    origStart = origStart,
                    origEnd = origEnd,
                    origWeeks = origWeeks,
                    origLocation = cleanField(r.optString("JASMC", "")),
                    origTeacher = normalizeTeacher(r.optString("YSKJS", "")),
                    newDay = newDay,
                    newStart = newStart,
                    newEnd = newEnd,
                    newWeeks = newWeeks,
                    newLocation = cleanField(r.optString("XJASMC", "")),
                    newTeacher = normalizeTeacher(r.optString("XSKJS", "")),
                    applyTime = cleanField(r.optString("SQSJ", "")),
                ),
            )
        }
        return out
    }

    /** xswpkc.do → 未排节次课程（网络/集中实践等），去重。 */
    fun parseUnscheduled(body: String): List<ScheduleUnscheduled> {
        val out = ArrayList<ScheduleUnscheduled>()
        val seen = HashSet<String>()
        for (r in rows(body, "xswpkc")) {
            val name = cleanField(r.optString("KCM", ""))
            if (name.isBlank()) continue
            val item = ScheduleUnscheduled(
                name = name,
                courseCode = cleanField(r.optString("KCH", "")),
                teacher = cleanField(r.optString("SKJS", "")),
                weeksText = cleanField(r.optString("SKZC", "")),
            )
            val key = listOf(item.name, item.courseCode, item.teacher, item.weeksText).joinToString("|")
            if (seen.add(key)) out.add(item)
        }
        return out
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
    val changes: List<ScheduleChange> = emptyList(),
    val unscheduled: List<ScheduleUnscheduled> = emptyList(),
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
        val changes = ArrayList<ScheduleChange>()
        runCatching {
            JSONArray(prefs.getString(KEY_CHANGES, "[]").orEmpty()).let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { changes.add(ScheduleChange.fromJson(it)) }
                }
            }
        }
        val unscheduled = ArrayList<ScheduleUnscheduled>()
        runCatching {
            JSONArray(prefs.getString(KEY_UNSCHEDULED, "[]").orEmpty()).let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { unscheduled.add(ScheduleUnscheduled.fromJson(it)) }
                }
            }
        }
        return ScheduleSnapshot(
            term = term,
            termName = termName,
            maxWeek = maxWeek,
            courses = courses,
            periods = periods,
            fetchedAt = fetchedAt,
            week = week,
            weekEpochDay = weekEpochDay,
            changes = changes,
            unscheduled = unscheduled,
        )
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
            .putString(KEY_CHANGES, JSONArray().apply {
                snapshot.changes.forEach { put(it.toJson()) }
            }.toString())
            .putString(KEY_UNSCHEDULED, JSONArray().apply {
                snapshot.unscheduled.forEach { put(it.toJson()) }
            }.toString())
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
        private const val KEY_CHANGES = "changes_json"
        private const val KEY_UNSCHEDULED = "unscheduled_json"

        /** 自动刷新阈值：12 小时（课表变化少）。 */
        const val REFRESH_TTL_MS = 12L * 60L * 60L * 1000L
    }
}
