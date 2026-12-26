package io.github.xinya28.Nh.electric

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/** 已保存的宿舍（按 nodeId 唯一）。 */
data class DormRoom(
    val nodeId: String,
    val itemNum: String,
    val appNum: String,
    val projectName: String,
    val campus: String,
    val building: String,
    val floor: String,
    val room: String,
    val kwh: Double?,
    val updatedAt: Long?,
    val lastError: String?,
) {
    val displayName: String
        get() = joinDistinct(projectName, building, floor, room)

    val shortTitle: String
        get() = joinDistinct(building, floor, room)

    /** 相邻相同 token 去重拼接（如随园「一舍 + 一舍」不重复显示）。 */
    private fun joinDistinct(vararg parts: String): String {
        val out = ArrayList<String>()
        parts.forEach { raw ->
            val t = raw.trim()
            if (t.isNotEmpty() && out.lastOrNull() != t) out.add(t)
        }
        return out.joinToString(" ")
    }
}

/**
 * 多宿舍电费本地存储（SharedPreferences JSON），UI 与桌面小组件共用同一份文件。
 * 刷新失败时只更新 lastError，保留旧电量与旧更新时间。
 */
class ElectricStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun rooms(): List<DormRoom> {
        val raw = prefs.getString(KEY_ROOMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(fromJson(it)) }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun selectedNodeId(): String? =
        prefs.getString(KEY_SELECTED, null)?.takeIf { it.isNotBlank() }

    fun selectedRoom(): DormRoom? {
        val id = selectedNodeId()
        return rooms().let { list -> list.firstOrNull { it.nodeId == id } ?: list.firstOrNull() }
    }

    fun setSelected(nodeId: String) {
        prefs.edit().putString(KEY_SELECTED, nodeId).apply()
    }

    fun saveRoom(room: DormRoom, select: Boolean = true) {
        val list = rooms().toMutableList()
        val idx = list.indexOfFirst { it.nodeId == room.nodeId }
        if (idx >= 0) list[idx] = room else list.add(room)
        writeRooms(list)
        if (select) setSelected(room.nodeId)
    }

    fun removeRoom(nodeId: String) {
        val list = rooms().filterNot { it.nodeId == nodeId }
        writeRooms(list)
        if (selectedNodeId() == nodeId) {
            prefs.edit().putString(KEY_SELECTED, list.firstOrNull()?.nodeId ?: "").apply()
        }
    }

    /** 刷新成功：更新电量与时间并清除错误。 */
    fun updateBalance(nodeId: String, kwh: Double, updatedAt: Long) {
        mutate(nodeId) { it.copy(kwh = kwh, updatedAt = updatedAt, lastError = null) }
    }

    /** 刷新失败：保留旧电量/旧时间，只记录错误。 */
    fun updateError(nodeId: String, message: String) {
        mutate(nodeId) { it.copy(lastError = message) }
    }

    fun lastRefreshAt(): Long? {
        val v = prefs.getLong(KEY_LAST_REFRESH, 0L)
        return if (v > 0L) v else null
    }

    fun markRefreshed(at: Long) {
        prefs.edit().putLong(KEY_LAST_REFRESH, at).apply()
    }

    /** 小组件主动刷新时间（用于 30 秒节流）。 */
    fun lastWidgetRefreshAt(): Long? {
        val v = prefs.getLong(KEY_LAST_WIDGET_REFRESH, 0L)
        return if (v > 0L) v else null
    }

    fun markWidgetRefreshed(at: Long) {
        prefs.edit().putLong(KEY_LAST_WIDGET_REFRESH, at).apply()
    }

    private fun mutate(nodeId: String, transform: (DormRoom) -> DormRoom) {
        val list = rooms().map { if (it.nodeId == nodeId) transform(it) else it }
        writeRooms(list)
    }

    private fun writeRooms(list: List<DormRoom>) {
        val arr = JSONArray()
        list.forEach { arr.put(toJson(it)) }
        prefs.edit().putString(KEY_ROOMS, arr.toString()).apply()
    }

    private fun toJson(r: DormRoom): JSONObject = JSONObject().apply {
        put("nodeId", r.nodeId)
        put("itemNum", r.itemNum)
        put("appNum", r.appNum)
        put("projectName", r.projectName)
        put("campus", r.campus)
        put("building", r.building)
        put("floor", r.floor)
        put("room", r.room)
        if (r.kwh != null) put("kwh", r.kwh) else put("kwh", JSONObject.NULL)
        if (r.updatedAt != null) put("updatedAt", r.updatedAt) else put("updatedAt", JSONObject.NULL)
        if (r.lastError != null) put("lastError", r.lastError) else put("lastError", JSONObject.NULL)
    }

    private fun fromJson(o: JSONObject): DormRoom = DormRoom(
        nodeId = o.optString("nodeId"),
        itemNum = o.optString("itemNum"),
        appNum = o.optString("appNum"),
        projectName = o.optString("projectName"),
        campus = o.optString("campus"),
        building = o.optString("building"),
        floor = o.optString("floor"),
        room = o.optString("room"),
        kwh = if (o.isNull("kwh")) null else o.optDouble("kwh").takeIf { !it.isNaN() },
        updatedAt = if (o.isNull("updatedAt")) null else o.optLong("updatedAt").takeIf { it > 0L },
        lastError = if (o.isNull("lastError")) null else o.optString("lastError").takeIf { it.isNotBlank() },
    )

    companion object {
        const val PREFS_NAME = "campus_helper_electric"
        private const val KEY_ROOMS = "rooms_json"
        private const val KEY_SELECTED = "selected_node_id"
        private const val KEY_LAST_REFRESH = "last_refresh_at"
        private const val KEY_LAST_WIDGET_REFRESH = "last_widget_refresh_at"

        fun formatKwh(v: Double): String {
            val s = String.format(java.util.Locale.US, "%.2f", v)
            return if (s.endsWith(".00")) s.dropLast(3)
            else if (s.endsWith("0")) s.dropLast(1)
            else s
        }

        fun formatTime(ms: Long): String {
            val fmt = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA)
            return fmt.format(java.util.Date(ms))
        }
    }
}
