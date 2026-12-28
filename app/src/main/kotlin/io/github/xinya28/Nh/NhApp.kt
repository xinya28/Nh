package io.github.xinya28.Nh

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.ui.util.AppLanguage
import io.github.xinya28.Nh.ui.util.AppStrings

/** 应用级入口：Android 8–12 在 attachBaseContext 应用应用内语言（Android 13+ 由系统 LocaleManager 处理）。 */
class NhApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
        AppStrings.init(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // 系统语言 / 应用内语言变化时让 AppStrings 重新解析本地化 Context。
        AppStrings.invalidateLocalizedContext()
    }

    override fun onCreate() {
        super.onCreate()
        AppStrings.init(this)
        // 尽早在 Application 阶段启动日志与接口配置后台加载，与 Activity 启动/首帧并行。
        AppLogger.configure(this)
        ApiConfigStore.bind(this)
    }
}
