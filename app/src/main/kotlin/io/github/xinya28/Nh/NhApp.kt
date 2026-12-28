package io.github.xinya28.Nh

import android.app.Application
import android.content.Context
import io.github.xinya28.Nh.ui.util.AppLanguage
import io.github.xinya28.Nh.ui.util.AppStrings

/** 应用级入口：Android 8–12 在 attachBaseContext 应用应用内语言（Android 13+ 由系统 LocaleManager 处理）。 */
class NhApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AppLanguage.wrap(base))
        AppStrings.init(this)
    }

    override fun onCreate() {
        super.onCreate()
        AppStrings.init(this)
    }
}
