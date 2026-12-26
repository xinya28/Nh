package io.github.xinya28.Nh.feature.schedule

import android.content.Context
import org.json.JSONObject

/**
 * 课程自定义名称存储（SharedPreferences `schedule_name_prefs`）。
 * JSON 对象："$term|$stableKey" -> 自定义名称。
 * 独立于课表缓存，logout / ScheduleStore.clear 不会清掉用户自定义名称。
 */
class ScheduleNameStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun loadAll(): MutableMap<String, String> {
        val out = LinkedHashMap<String, String>()
        runCatching {
            val raw = prefs.getString(KEY_NAMES, "").orEmpty()
            if (raw.isBlank()) return@runCatching
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = cleanField(obj.optString(k, ""))
                if (k.isNotBlank() && v.isNotBlank()) out[k] = v
            }
        }
        return out
    }

    private fun saveAll(map: Map<String, String>) {
        val obj = JSONObject()
        for ((k, v) in map) obj.put(k, v)
        prefs.edit().putString(KEY_NAMES, obj.toString()).apply()
    }

    private fun compositeKey(term: String, stableKey: String): String = "$term|$stableKey"

    /** 读取某学期的课名覆盖：stableKey -> 自定义名称。 */
    fun loadForTerm(term: String): Map<String, String> {
        val prefix = "$term|"
        val out = LinkedHashMap<String, String>()
        for ((k, v) in loadAll()) {
            if (k.startsWith(prefix)) {
                val key = k.removePrefix(prefix)
                if (key.isNotBlank() && v.isNotBlank()) out[key] = v
            }
        }
        return out
    }

    fun setCustomName(term: String, stableKey: String, newName: String) {
        val name = cleanField(newName)
        if (stableKey.isBlank() || name.isBlank()) return
        val all = loadAll()
        all[compositeKey(term, stableKey)] = name
        saveAll(all)
    }

    fun clearCustomName(term: String, stableKey: String) {
        if (stableKey.isBlank()) return
        val all = loadAll()
        if (all.remove(compositeKey(term, stableKey)) != null) saveAll(all)
    }

    companion object {
        private const val PREFS = "schedule_name_prefs"
        private const val KEY_NAMES = "renames_json"
    }
}
