package io.github.xinya28.Nh.ui.util

import io.github.xinya28.Nh.BuildConfig

/** 应用版本文案：`版本号-versionCode-debug/rc`（debug 构建带 debug 后缀，release 构建带 rc 后缀）。 */
object AppVersion {
    val label: String by lazy {
        "${BuildConfig.VERSION_NAME}-${BuildConfig.VERSION_CODE}-${if (BuildConfig.DEBUG) "debug" else "rc"}"
    }
}
