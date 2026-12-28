package io.github.xinya28.Nh.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AppStrings

data class NamedColor(
    @StringRes val nameRes: Int,
    val color: Color,
) {
    /** 当前语言下的显示名，跟随应用内语言切换。 */
    val name: String get() = AppStrings.get(nameRes)
}

/**
 * XMillet 预设主题色列表（与 KernelSU Miuix 调色板保持一致，支持系统动态取色 + 16 种精选色）。
 */
val keyColorOptions: List<NamedColor> = listOf(
    NamedColor(R.string.color_red, Color(0xFFF44336)),
    NamedColor(R.string.color_pink, Color(0xFFE91E63)),
    NamedColor(R.string.color_purple, Color(0xFF9C27B0)),
    NamedColor(R.string.color_deep_purple, Color(0xFF673AB7)),
    NamedColor(R.string.color_indigo, Color(0xFF3F51B5)),
    NamedColor(R.string.color_xiaomi_blue, Color(0xFF2196F3)),
    NamedColor(R.string.color_cyan, Color(0xFF00BCD4)),
    NamedColor(R.string.color_teal, Color(0xFF009688)),
    NamedColor(R.string.color_green, Color(0xFF4CAF50)),
    NamedColor(R.string.color_yellow, Color(0xFFFFEB3B)),
    NamedColor(R.string.color_amber, Color(0xFFFFC107)),
    NamedColor(R.string.color_orange, Color(0xFFFF9800)),
    NamedColor(R.string.color_brown, Color(0xFF795548)),
    NamedColor(R.string.color_blue_grey, Color(0xFF607D8B)),
    NamedColor(R.string.color_lime, Color(0xFFCDDC39)),
    NamedColor(R.string.color_sakura, Color(0xFFFF9CA8)),
)
