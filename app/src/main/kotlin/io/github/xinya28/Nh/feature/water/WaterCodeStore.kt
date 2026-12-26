package io.github.xinya28.Nh.feature.water

import android.content.Context
import io.github.xinya28.Nh.security.getSecretString
import io.github.xinya28.Nh.security.migrateSecrets
import io.github.xinya28.Nh.security.putSecretString

/** 用水码缓存（SharedPreferences），进程被杀后下次打开可先展示旧码并按其过期时间重拉。 */
class WaterCodeStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("water_code_prefs", Context.MODE_PRIVATE)

    init {
        prefs.migrateSecrets(KEY_CODE)
    }

    data class Cached(
        val code: String?,
        val expireAtMillis: Long?,
        val fetchedAtMillis: Long?,
        val validMinutes: Int? = null,
        val remainTimes: Int? = null,
        val usableTimes: Int? = null,
    )

    fun load(): Cached = Cached(
        code = prefs.getSecretString(KEY_CODE, null)?.takeIf { it.isNotBlank() },
        expireAtMillis = prefs.getLong(KEY_EXPIRE_AT, 0L).takeIf { it > 0L },
        fetchedAtMillis = prefs.getLong(KEY_FETCHED_AT, 0L).takeIf { it > 0L },
        validMinutes = prefs.getInt(KEY_VALID_MINUTES, 0).takeIf { it > 0 },
        remainTimes = if (prefs.contains(KEY_REMAIN_TIMES)) prefs.getInt(KEY_REMAIN_TIMES, 0) else null,
        usableTimes = if (prefs.contains(KEY_USABLE_TIMES)) prefs.getInt(KEY_USABLE_TIMES, 0) else null,
    )

    /** code 为 null 表示「已查询，但当前没有有效码」，沿用同一 fetchedAt 控制自动刷新节流。 */
    fun save(
        code: String?,
        expireAtMillis: Long?,
        fetchedAtMillis: Long,
        validMinutes: Int? = null,
        remainTimes: Int? = null,
        usableTimes: Int? = null,
    ) {
        val ed = prefs.edit()
            .remove(KEY_CODE)
            .remove(KEY_EXPIRE_AT)
            .putLong(KEY_FETCHED_AT, fetchedAtMillis)
        if (!code.isNullOrBlank()) ed.putSecretString(KEY_CODE, code)
        if (expireAtMillis != null && expireAtMillis > 0L) ed.putLong(KEY_EXPIRE_AT, expireAtMillis)
        if (validMinutes != null && validMinutes > 0) ed.putInt(KEY_VALID_MINUTES, validMinutes) else ed.remove(KEY_VALID_MINUTES)
        if (remainTimes != null) ed.putInt(KEY_REMAIN_TIMES, remainTimes) else ed.remove(KEY_REMAIN_TIMES)
        if (usableTimes != null) ed.putInt(KEY_USABLE_TIMES, usableTimes) else ed.remove(KEY_USABLE_TIMES)
        ed.apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_CODE = "code"
        private const val KEY_EXPIRE_AT = "expire_at_millis"
        private const val KEY_FETCHED_AT = "fetched_at_millis"
        private const val KEY_VALID_MINUTES = "valid_minutes"
        private const val KEY_REMAIN_TIMES = "remain_times"
        private const val KEY_USABLE_TIMES = "usable_times"
    }
}
