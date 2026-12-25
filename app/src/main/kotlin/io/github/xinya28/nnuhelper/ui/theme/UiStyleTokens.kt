package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/** 背景光斑：center/radius 为相对屏幕宽高的 0..1 比例。 */
data class StyleBlob(
    val color: Color,
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
)

/**
 * 全局 UI token：圆角、描边、阴影、背景层次等非颜色部分。
 * 全项目统一采用 Miuix 一组 token（不再维护第二套样式）。
 */
data class UiStyleTokens(
    val style: UiStyle,
    val isDark: Boolean,
    val cardCorner: Dp,
    val cardBorderWidth: Dp,
    val cardBorderColor: Color,
    val cardShadow: Boolean,
    val glass: Boolean,
    val transparentBackground: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val backgroundAccent: Color,
    /** 卡片填充色；null 表示跟随 Miuix colorScheme.surfaceContainer。 */
    val cardFill: Color? = null,
    /** 圆角描边使用线性渐变高光。 */
    val cardBorderBrush: Boolean = false,
    /** 卡片阴影高度（dp），0 表示不画阴影。 */
    val shadowElevation: Dp = 0.dp,
    /** 背景光斑（保留字段，当前为空）。 */
    val blobs: List<StyleBlob> = emptyList(),
    /** 按钮是否胶囊形（仅旧 Material 样式使用，保留兼容）。 */
    val buttonCapsule: Boolean = false,
    /** 卡片 / 分组间距。 */
    val cardSpacing: Dp = 12.dp,
    /** 标题使用更重字重（Miuix 经典强字重）。 */
    val heavyTitle: Boolean = false,
) {
    companion object {
        fun forStyle(style: UiStyle, dark: Boolean): UiStyleTokens = UiStyleTokens(
            style = style, isDark = dark,
            cardCorner = 16.dp, cardBorderWidth = 0.dp,
            cardBorderColor = Color.Transparent,
            cardShadow = false, glass = false, transparentBackground = false,
            backgroundTop = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF),
            backgroundBottom = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF),
            backgroundAccent = if (dark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF),
            cardFill = null,
            shadowElevation = 0.dp,
            buttonCapsule = false,
            cardSpacing = 12.dp,
            heavyTitle = true,
        )
    }
}

val LocalUiStyle = staticCompositionLocalOf {
    UiStyleTokens.forStyle(UiStyle.Miuix, false)
}

/** Miuix 默认浅色 / 深色色板（与 XMillet 一致）。 */
fun styleColors(style: UiStyle, dark: Boolean): Colors =
    if (dark) styleDarkColors(style) else styleLightColors(style)

fun styleLightColors(style: UiStyle): Colors = lightColorScheme()

fun styleDarkColors(style: UiStyle): Colors = darkColorScheme()
