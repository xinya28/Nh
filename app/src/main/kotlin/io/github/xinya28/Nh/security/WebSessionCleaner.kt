package io.github.xinya28.Nh.security

import android.webkit.CookieManager
import android.webkit.WebStorage

/** 清除 WebView 残留的登录态（Cookie、localStorage 等），退出登录时调用。 */
object WebSessionCleaner {
    fun clearAll() {
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
        runCatching { WebStorage.getInstance().deleteAllData() }
        runCatching { SecureStrings.clearCache() }
    }
}
