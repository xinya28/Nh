package io.github.xinya28.Nh.ui.util

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * 应用内语言选择：与 XMillet / HyperCeiler 一致，跟随系统或应用内单独指定语言。
 * - Android 13+：使用平台 per-app locale API（[LocaleManager]），系统会自动重建 Activity；
 * - Android 8–12：用 SharedPreferences 持久化，并在 Application/Activity attachBaseContext 中
 *   按保存的语言包装 Configuration，切换后手动 recreate()。
 */
object AppLanguage {

    private const val PREFS_NAME = "campus_helper_prefs"
    private const val KEY_LANGUAGE = "app_language"

    /** 选项对应的语言标签；空串表示跟随系统。顺序与 [nativeNames] 下标一致。 */
    val tags: List<String> = listOf("", "zh-CN", "en")

    /** 各语言以其自身语言书写的名称（不翻译）。下标 0（跟随系统）由调用方填入本地化文本。 */
    val nativeNames: List<String> = listOf("", "简体中文", "English")

    private fun manager(context: Context): LocaleManager? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)
        } else {
            null
        }

    private fun normalize(tag: String): String = when {
        tag.isBlank() -> ""
        tag.startsWith("en", ignoreCase = true) -> "en"
        tag.startsWith("zh", ignoreCase = true) -> "zh-CN"
        else -> ""
    }

    /** 当前生效语言标签；跟随系统时返回空串。 */
    fun currentTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = manager(context)?.applicationLocales
            if (locales != null && !locales.isEmpty) {
                return normalize(locales[0]?.toLanguageTag().orEmpty())
            }
        }
        val ctx = context.applicationContext ?: context
        return normalize(
            runCatching {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_LANGUAGE, "").orEmpty()
            }.getOrDefault("")
        )
    }

    /** 当前设置对应 [tags] 中的下标；无法匹配时视为跟随系统（0）。 */
    fun currentIndex(context: Context): Int =
        tags.indexOf(currentTag(context)).let { if (it < 0) 0 else it }

    /** 应用 [tags] 中下标为 [index] 的语言；Android 13+ 由系统重建 Activity，低版本手动重建。 */
    fun apply(context: Context, index: Int) {
        val tag = tags.getOrElse(index) { "" }
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LANGUAGE, tag).apply()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val lm = manager(appContext) ?: return
            lm.applicationLocales = if (tag.isEmpty()) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(tag)
            }
        } else {
            (context as? Activity)?.recreate()
        }
    }

    /** 供 attachBaseContext 使用：按保存的语言包装 Configuration。 */
    fun wrap(base: Context): Context {
        val tag = runCatching { currentTag(base) }.getOrDefault("")
        if (tag.isEmpty()) return base
        val locale = when (tag) {
            "en" -> Locale.ENGLISH
            "zh-CN" -> Locale.SIMPLIFIED_CHINESE
            else -> return base
        }
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
