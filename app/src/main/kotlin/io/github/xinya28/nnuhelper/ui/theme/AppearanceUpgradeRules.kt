package io.github.xinya28.nnuhelper.ui.theme

import android.content.SharedPreferences

/**
 * 移植自 XMillet ui/theme/AppearanceUpgradeRules.kt：
 * 旧版悬浮底栏 / 莫奈布尔键如何映射到三档底栏样式与取色定制开关。
 * 规则只服务从旧配置升级上来的用户，不覆盖已经显式写入的新键。
 */
internal object AppearanceUpgradeRules {

    /** 旧版悬浮底栏开关。 */
    const val LEGACY_FLOATING_BAR: String = "ui_floating_bar"

    /** 旧版悬浮底栏模糊标记（当时等价于「iOS 液态玻璃」）。 */
    const val LEGACY_FLOATING_BAR_BLUR: String = "ui_floating_bar_blur"

    /** 旧版莫奈取色开关。 */
    const val LEGACY_MONET: String = "ui_monet_enabled"

    private const val LEGACY_FLOATING_BAR_DEFAULT = true
    private const val LEGACY_FLOATING_BAR_BLUR_DEFAULT = true

    fun isLegacyAppearanceUser(prefs: SharedPreferences): Boolean =
        prefs.contains(LEGACY_FLOATING_BAR) ||
            prefs.contains(LEGACY_FLOATING_BAR_BLUR) ||
            prefs.contains(LEGACY_MONET) ||
            prefs.contains("appearance")

    /** 解析底栏样式（0 关闭 / 1 Miuix 玻璃 / 2 iOS 液态玻璃）。 */
    fun resolveFloatingBarStyle(prefs: SharedPreferences): Int {
        if (prefs.contains(UiPrefsKeys.FLOATING_BAR_STYLE)) {
            return prefs.getInt(UiPrefsKeys.FLOATING_BAR_STYLE, 2).coerceIn(0, 2)
        }
        return when {
            !prefs.getBoolean(LEGACY_FLOATING_BAR, LEGACY_FLOATING_BAR_DEFAULT) -> 0
            prefs.getBoolean(LEGACY_FLOATING_BAR_BLUR, LEGACY_FLOATING_BAR_BLUR_DEFAULT) -> 2
            else -> 1
        }
    }

    /** 解析取色定制开关：新键已存在时保持现值，否则继承旧版莫奈开关或旧 appearance=monet。 */
    fun resolveColorCustomization(prefs: SharedPreferences, current: Boolean): Boolean {
        if (prefs.contains(UiPrefsKeys.COLOR_CUSTOMIZATION)) return current
        if (prefs.contains(LEGACY_MONET)) return prefs.getBoolean(LEGACY_MONET, false)
        return prefs.getString("appearance", null) == "monet"
    }
}
