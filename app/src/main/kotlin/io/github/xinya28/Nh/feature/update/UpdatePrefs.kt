package io.github.xinya28.Nh.feature.update

import android.content.Context

/** 更新通道：稳定版只接收正式 Release，预发布额外包含 prerelease 构建。 */
enum class UpdateChannel(val key: String) {
    Stable("stable"),
    Beta("beta");

    companion object {
        fun fromKey(key: String?): UpdateChannel = entries.firstOrNull { it.key == key } ?: Stable
    }
}

/** 更新方式：自动下载并调起安装 / 仅弹窗提示 / 禁用更新检查。 */
enum class UpdateMode(val key: String) {
    Auto("auto"),
    Prompt("prompt"),
    Off("off");

    companion object {
        fun fromKey(key: String?): UpdateMode = entries.firstOrNull { it.key == key } ?: Prompt
    }
}

/** 更新偏好的持久化存储（update_prefs）。 */
class UpdatePrefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("update_prefs", Context.MODE_PRIVATE)

    var channel: UpdateChannel
        get() = UpdateChannel.fromKey(sp.getString(KEY_CHANNEL, null))
        set(value) = sp.edit().putString(KEY_CHANNEL, value.key).apply()

    var mode: UpdateMode
        get() = UpdateMode.fromKey(sp.getString(KEY_MODE, null))
        set(value) = sp.edit().putString(KEY_MODE, value.key).apply()

    /** 上次自动检查时间（启动静默检查节流用，默认 6 小时一次）。 */
    var lastAutoCheckAt: Long
        get() = sp.getLong(KEY_LAST_AUTO_CHECK_AT, 0L)
        set(value) = sp.edit().putLong(KEY_LAST_AUTO_CHECK_AT, value).apply()

    var ignoredVersionCode: Int
        get() = sp.getInt(KEY_IGNORED_VERSION_CODE, 0)
        set(value) = sp.edit().putInt(KEY_IGNORED_VERSION_CODE, value).apply()

    companion object {
        private const val KEY_CHANNEL = "channel"
        private const val KEY_MODE = "mode"
        private const val KEY_LAST_AUTO_CHECK_AT = "last_auto_check_at"
        private const val KEY_IGNORED_VERSION_CODE = "ignored_version_code"
    }
}
