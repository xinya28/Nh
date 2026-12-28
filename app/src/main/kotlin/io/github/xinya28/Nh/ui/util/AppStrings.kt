package io.github.xinya28.Nh.ui.util

import android.content.Context
import androidx.annotation.StringRes

/**
 * 非 Compose 代码（Controller / Client / Model 等）获取本地化字符串的统一入口。
 * Application 启动时注入 applicationContext；每次读取时按当前应用语言（[AppLanguage]）
 * 缓存一个对应语言的 Context，保证切换应用内语言后（包括 Android 13 以下的
 * recreate 路径）非 Compose 文案也能跟随新语言，而不是一直使用启动时的旧配置。
 */
object AppStrings {
    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var localizedContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext ?: context
        localizedContext = null
    }

    /**
     * 语言或系统配置变化后（Activity 重建 / Application.onConfigurationChanged）调用，
     * 让下一次读取重新解析本地化 Context。
     */
    fun invalidateLocalizedContext() {
        localizedContext = null
    }

    fun get(@StringRes id: Int, vararg args: Any): String {
        val ctx = localized() ?: return ""
        return ctx.getString(id, *args)
    }

    private fun localized(): Context? {
        localizedContext?.let { return it }
        val base = appContext ?: return null
        val tag = runCatching { AppLanguage.currentTag(base) }.getOrDefault("")
        val ctx = if (tag.isEmpty()) {
            base
        } else {
            runCatching { AppLanguage.wrap(base) }.getOrDefault(base)
        }
        localizedContext = ctx
        return ctx
    }
}
