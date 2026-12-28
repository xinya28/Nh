package io.github.xinya28.Nh.feature.auth

import android.content.Context
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings

/**
 * 「已阅读统一认证登录说明」持久化状态。
 *
 * - 存于既有 campus_helper_prefs，键 auth_login_notice_read，默认 false；
 * - 清除应用数据 / 卸载后自动恢复 false；退出登录、取消或重放 OOBE 均不改动该键；
 * - 写入使用同步 commit，保证调用后立即读取（OOBE 点击登录前的门禁）已生效。
 */
object AuthLoginNoticeStore {
    private const val PREFS_NAME = "campus_helper_prefs"
    private const val KEY_READ = "auth_login_notice_read"
    private val lock = Any()

    fun isRead(context: Context): Boolean = synchronized(lock) {
        prefs(context).getBoolean(KEY_READ, false)
    }

    fun markRead(context: Context) {
        synchronized(lock) {
            prefs(context).edit().putBoolean(KEY_READ, true).commit()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}

/**
 * 统一认证登录说明的唯一文案数据源，供 OOBE 引导页与应用内登录前置弹窗共用，避免两份分叉。
 */
object AuthLoginNotice {
    data class Section(val key: String, val title: String, val body: String)

    val TITLE: String get() = AppStrings.get(R.string.auth_notice_title)
    val SUBTITLE: String get() = AppStrings.get(R.string.auth_notice_subtitle)
    val AGREEMENT: String get() = AppStrings.get(R.string.auth_notice_agreement)

    val sections: List<Section>
        get() = listOf(
            Section(
                key = "auth_intro",
                title = AppStrings.get(R.string.auth_notice_section_intro_title),
                body = AppStrings.get(R.string.auth_notice_section_intro_body),
            ),
            Section(
                key = "auth_how",
                title = AppStrings.get(R.string.auth_notice_section_how_title),
                body = AppStrings.get(R.string.auth_notice_section_how_body),
            ),
            Section(
                key = "auth_password",
                title = AppStrings.get(R.string.auth_notice_section_password_title),
                body = AppStrings.get(R.string.auth_notice_section_password_body),
            ),
            Section(
                key = "auth_expiry",
                title = AppStrings.get(R.string.auth_notice_section_expiry_title),
                body = AppStrings.get(R.string.auth_notice_section_expiry_body),
            ),
            Section(
                key = "auth_logout",
                title = AppStrings.get(R.string.auth_notice_section_logout_title),
                body = AppStrings.get(R.string.auth_notice_section_logout_body),
            ),
            Section(
                key = "auth_non_official",
                title = AppStrings.get(R.string.auth_notice_section_non_official_title),
                body = AppStrings.get(R.string.auth_notice_section_non_official_body),
            ),
        )
}
