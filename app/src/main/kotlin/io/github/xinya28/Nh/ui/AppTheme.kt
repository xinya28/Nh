package io.github.xinya28.Nh.ui

import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings
import top.yukonga.miuix.kmp.theme.ColorSchemeMode

/**
 * 旧版外观选项：浅色 / 深色 / 跟随系统 / 莫奈（动态取色）。
 * 新版外观由 [io.github.xinya28.Nh.ui.theme.UiThemeState] 驱动，
 * 这里保留枚举作为旧 OOBE 与设置页的兼容壳，写入时映射到 UiThemeState：
 * light→darkMode 1、dark→2、system→0、monet→0 且开启取色定制。
 */
enum class Appearance(val key: String) {
    Light("light"),
    Dark("dark"),
    System("system"),
    Monet("monet");

    val label: String
        get() = AppStrings.get(
            when (this) {
                Light -> R.string.stg_dark_mode_light
                Dark -> R.string.stg_dark_mode_dark
                System -> R.string.stg_follow_system
                Monet -> R.string.stg_appearance_monet
            }
        )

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
