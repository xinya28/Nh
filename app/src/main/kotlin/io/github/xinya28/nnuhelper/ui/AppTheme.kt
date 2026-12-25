package io.github.xinya28.nnuhelper.ui

import top.yukonga.miuix.kmp.theme.ColorSchemeMode

/**
 * 旧版外观选项：浅色 / 深色 / 跟随系统 / 莫奈（动态取色）。
 * 新版外观由 [io.github.xinya28.nnuhelper.ui.theme.UiThemeState] 驱动，
 * 这里保留枚举作为旧 OOBE 与设置页的兼容壳，写入时映射到 UiThemeState：
 * light→darkMode 1、dark→2、system→0、monet→0 且开启取色定制。
 */
enum class Appearance(val key: String, val label: String) {
    Light("light", "浅色"),
    Dark("dark", "深色"),
    System("system", "跟随系统"),
    Monet("monet", "莫奈取色");

    val colorSchemeMode: ColorSchemeMode
        get() = when (this) {
            Light -> ColorSchemeMode.Light
            Dark -> ColorSchemeMode.Dark
            System -> ColorSchemeMode.System
            Monet -> ColorSchemeMode.MonetSystem
        }

    companion object {
        fun fromKey(key: String?): Appearance =
            entries.firstOrNull { it.key == key } ?: System
    }
}
