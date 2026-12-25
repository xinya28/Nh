package io.github.xinya28.nnuhelper

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.xinya28.nnuhelper.ui.Appearance
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import io.github.xinya28.nnuhelper.ui.theme.UiThemeState
import io.github.xinya28.nnuhelper.ui.theme.UiStyleStore

/**
 * 应用全局轻量状态 + SharedPreferences 持久化。
 * 后续接入真实数据时，可逐步替换为对应页面的 ViewModel。
 */
class AppState(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var onboarded by mutableStateOf(prefs.getBoolean(KEY_ONBOARDED, false))
        private set

    var appearance by mutableStateOf(Appearance.fromKey(prefs.getString(KEY_APPEARANCE, null)))
        private set

    @set:JvmName("assignUiStyle")
    var uiStyle by mutableStateOf(UiStyle.fromKey(prefs.getString(KEY_UI_STYLE, null)))
        private set

    /** 新版外观/界面主题状态（沿用 XMillet 的 ui_* 键，存于同一份 campus_helper_prefs）。 */
    val themeState = UiThemeState(prefs)

    init {
        UiStyleStore.current = uiStyle
        // 旧 appearance 与新版 UiThemeState 之间做一次双向归一：以 UiThemeState 为准。
        appearance = when {
            themeState.colorCustomizationEnabled -> Appearance.Monet
            themeState.darkMode == 1 -> Appearance.Light
            themeState.darkMode == 2 -> Appearance.Dark
            else -> Appearance.System
        }
    }

    var studentId by mutableStateOf(prefs.getString(KEY_STUDENT_ID, "").orEmpty())

    var nickname by mutableStateOf(prefs.getString(KEY_NICKNAME, "").orEmpty())

    var notificationsEnabled by mutableStateOf(prefs.getBoolean(KEY_NOTIFICATIONS, true))
        private set

    /** 为 true 时引导直接从「账号设置」步骤开始（设置页修改账号时使用），仅内存态。 */
    var startOobeAtAccount by mutableStateOf(false)

    /** 为 true 表示这次引导是从设置页重新进入的，可随时退出，不强制走完整流程（仅内存态）。 */
    var oobeEscapable by mutableStateOf(false)
        private set

    fun openAccountSetup() {
        startOobeAtAccount = true
        oobeEscapable = true
        updateOnboarded(false)
    }

    fun replayOnboarding() {
        startOobeAtAccount = false
        oobeEscapable = true
        updateOnboarded(false)
    }

    /** 正常完成引导。 */
    fun finishOobe() {
        startOobeAtAccount = false
        oobeEscapable = false
        updateOnboarded(true)
    }

    /** 从设置进入的引导中途退出：恢复已引导状态，不改动现有设置。 */
    fun cancelOobe() {
        startOobeAtAccount = false
        oobeEscapable = false
        updateOnboarded(true)
    }

    fun updateOnboarded(value: Boolean) {
        onboarded = value
        prefs.edit().putBoolean(KEY_ONBOARDED, value).apply()
    }

    fun updateAppearance(value: Appearance) {
        appearance = value
        prefs.edit().putString(KEY_APPEARANCE, value.key).apply()
        when (value) {
            Appearance.Light -> {
                themeState.updateDarkMode(1)
                themeState.updateColorCustomization(false)
            }
            Appearance.Dark -> {
                themeState.updateDarkMode(2)
                themeState.updateColorCustomization(false)
            }
            Appearance.System -> {
                themeState.updateDarkMode(0)
                themeState.updateColorCustomization(false)
            }
            Appearance.Monet -> {
                themeState.updateDarkMode(0)
                themeState.updateColorCustomization(true)
            }
        }
    }

    fun saveAccount(studentId: String, nickname: String) {
        this.studentId = studentId
        this.nickname = nickname
        prefs.edit()
            .putString(KEY_STUDENT_ID, studentId)
            .putString(KEY_NICKNAME, nickname)
            .apply()
    }

    fun updateNotificationsEnabled(value: Boolean) {
        notificationsEnabled = value
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, value).apply()
    }

    companion object {
        private const val PREFS_NAME = "campus_helper_prefs"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_APPEARANCE = "appearance"
        private const val KEY_UI_STYLE = "ui_style"
        private const val KEY_STUDENT_ID = "student_id"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
    }
}
