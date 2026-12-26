package io.github.xinya28.Nh.feature.schedule

/**
 * 把调课 / 停课 / 补课记录应用到整学期课程列表。
 *
 * - 01（调课）/02（停课）：从匹配的原始课程周次中移除原安排周次（空则删除条目）；
 * - 01（调课）/03（补课）：按新安排新增条目，继承同 key 基础课的编号/教学班/教师兜底；
 * - 最后合并完全相同条目（同 key + 星期 + 节次 + 地点 + 教师）的周次并集。
 */
fun adjustCourses(
    courses: List<ScheduleCourse>,
    changes: List<ScheduleChange>,
): List<ScheduleCourse> {
    if (changes.isEmpty()) return courses

    data class Entry(
        var name: String,
        var location: String,
        var teacher: String,
        val day: Int,
        val start: Int,
        val end: Int,
        var weeks: MutableSet<Int>,
        var courseCode: String,
        var section: String,
        var classId: String,
    )

    fun keyOf(e: Entry): String =
        if (e.courseCode.isNotBlank()) "${e.courseCode}|${e.section}" else "${e.name}|${e.teacher}"

    fun matchesKey(e: Entry, c: ScheduleChange): Boolean {
        if (c.courseCode.isNotBlank() && e.courseCode.isNotBlank()) {
            return e.courseCode == c.courseCode && e.section == c.section
        }
        return e.name == c.courseName
    }

    fun intersects(entryWeeks: Set<Int>, origWeeks: List<Int>): Boolean {
        if (origWeeks.isEmpty()) return false
        if (entryWeeks.isEmpty()) return true // 空周次表示每周
        return origWeeks.any { it in entryWeeks }
    }

    val entries = courses.map { c ->
        Entry(
            name = c.name,
            location = c.location,
            teacher = c.teacher,
            day = c.dayOfWeek,
            start = c.startPeriod,
            end = c.endPeriod,
            weeks = c.weeks.filter { it > 0 }.toMutableSet(),
            courseCode = c.courseCode,
            section = c.section,
            classId = c.classId,
        )
    }.toMutableList()

    // 第一步：应用原安排（调课 / 停课），只作用于基础课表条目。
    for (c in changes) {
        if (!(c.isSwap || c.isCancel) || !c.hasOrig() || c.origDay !in 1..7) continue
        if (c.origWeeks.isEmpty()) continue
        val matched = entries.filter {
            matchesKey(it, c) && it.day == c.origDay && intersects(it.weeks, c.origWeeks)
        }
        if (matched.isEmpty()) continue
        val targets = if (matched.size > 1) {
            val exact = matched.filter { it.start == c.origStart && it.end == c.origEnd }
            if (exact.isNotEmpty()) exact else matched
        } else matched
        val toRemove = ArrayList<Entry>()
        for (e in targets) {
            val hadWeeks = e.weeks.isNotEmpty()
            if (e.weeks.isEmpty()) {
                val expanded = (1..60).toMutableSet()
                expanded.removeAll(c.origWeeks.toSet())
                e.weeks = expanded
            } else {
                e.weeks.removeAll(c.origWeeks.toSet())
            }
            if (hadWeeks && e.weeks.isEmpty()) toRemove.add(e)
        }
        if (toRemove.isNotEmpty()) entries.removeAll(toRemove.toSet())
    }

    // 第二步：应用新安排（调课 / 补课），新增条目。
    for (c in changes) {
        if (!(c.isSwap || c.isAdd) || c.newDay !in 1..7 || c.newStart <= 0) continue
        val base = courses.firstOrNull { b ->
            if (c.courseCode.isNotBlank() && b.courseCode.isNotBlank()) {
                b.courseCode == c.courseCode && b.section == c.section
            } else {
                b.name == c.courseName
            }
        }
        val end = if (c.newEnd >= c.newStart) c.newEnd else c.newStart
        val location = c.newLocation.ifBlank { base?.location.orEmpty() }
        val teacher = c.newTeacher.ifBlank {
            base?.teacher?.takeIf { it.isNotBlank() } ?: c.origTeacher
        }
        entries.add(
            Entry(
                name = c.courseName.ifBlank { base?.name.orEmpty() },
                location = location,
                teacher = teacher,
                day = c.newDay,
                start = c.newStart,
                end = end,
                weeks = c.newWeeks.filter { it > 0 }.toMutableSet(),
                courseCode = c.courseCode.ifBlank { base?.courseCode.orEmpty() },
                section = c.section.ifBlank { base?.section.orEmpty() },
                classId = base?.classId.orEmpty(),
            ),
        )
    }

    // 第三步：合并完全相同条目并输出稳定排序结果。
    class Merged(
        var name: String,
        var location: String,
        var teacher: String,
        val day: Int,
        val start: Int,
        val end: Int,
        var courseCode: String,
        var section: String,
        var classId: String,
    ) {
        var weeks: MutableSet<Int> = mutableSetOf()
        var everWeekEmpty: Boolean = false
    }

    val mergedMap = LinkedHashMap<String, Merged>()
    for (e in entries) {
        val key = listOf(
            keyOf(e), e.day.toString(), e.start.toString(), e.end.toString(),
            e.location, e.teacher,
        ).joinToString("|")
        val m = mergedMap.getOrPut(key) {
            Merged(
                name = e.name, location = e.location, teacher = e.teacher,
                day = e.day, start = e.start, end = e.end,
                courseCode = e.courseCode, section = e.section, classId = e.classId,
            )
        }
        if (m.name.isBlank()) m.name = e.name
        if (m.courseCode.isBlank()) m.courseCode = e.courseCode
        if (m.section.isBlank()) m.section = e.section
        if (m.classId.isBlank()) m.classId = e.classId
        if (e.weeks.isEmpty()) {
            m.everWeekEmpty = true
        } else {
            m.weeks.addAll(e.weeks)
        }
    }

    return mergedMap.values.map { m ->
        ScheduleCourse(
            name = m.name,
            location = m.location,
            teacher = m.teacher,
            dayOfWeek = m.day,
            startPeriod = m.start,
            endPeriod = m.end,
            weeks = if (m.everWeekEmpty) emptyList() else m.weeks.filter { it > 0 }.sorted(),
            courseCode = m.courseCode,
            section = m.section,
            classId = m.classId,
        )
    }.sortedWith(
        compareBy<ScheduleCourse>(
            { it.dayOfWeek }, { it.startPeriod }, { it.endPeriod }, { it.name }, { it.location },
        ),
    )
}
