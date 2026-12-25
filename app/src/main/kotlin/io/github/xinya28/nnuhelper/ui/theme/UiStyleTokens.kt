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
 * 样式 token：圆角、描边、阴影、背景层次、玻璃效果等非颜色部分。
 * 两套样式的差异全部落在这里 + [styleColors]。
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
    /** 背景光斑（保留字段，当前两套样式均为空）。 */
    val blobs: List<StyleBlob> = emptyList(),
    /** 按钮是否胶囊形（Material）。 */
    val buttonCapsule: Boolean = false,
    /** 卡片 / 分组间距。 */
    val cardSpacing: Dp = 12.dp,
    /** 标题使用更重字重（Miuix 经典强字重）。 */
    val heavyTitle: Boolean = false,
) {
    companion object {
        fun forStyle(style: UiStyle, dark: Boolean): UiStyleTokens = when (style) {
            UiStyle.Miuix -> UiStyleTokens(
                style = style, isDark = dark,
                cardCorner = 16.dp, cardBorderWidth = 0.dp,
                cardBorderColor = Color.Transparent,
                cardShadow = false, glass = false, transparentBackground = false,
                backgroundTop = if (dark) Color(0xFF000000) else Color(0xFFF3F3F3),
                backgroundBottom = if (dark) Color(0xFF000000) else Color(0xFFF3F3F3),
                backgroundAccent = if (dark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF),
                cardFill = if (dark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF),
                shadowElevation = 0.dp,
                buttonCapsule = false,
                cardSpacing = 12.dp,
                heavyTitle = true,
            )
            UiStyle.Material -> UiStyleTokens(
                style = style, isDark = dark,
                // Material 3：形状 medium = 12dp；卡片容器色 surfaceContainerHighest。
                cardCorner = 12.dp, cardBorderWidth = 0.dp,
                cardBorderColor = Color.Transparent,
                cardShadow = false, glass = false, transparentBackground = false,
                backgroundTop = if (dark) Color(0xFF141218) else Color(0xFFFEF7FF),
                backgroundBottom = if (dark) Color(0xFF141218) else Color(0xFFFEF7FF),
                backgroundAccent = if (dark) Color(0xFF211F26) else Color(0xFFF3EDF7),
                cardFill = if (dark) Color(0xFF36343B) else Color(0xFFE6E0E9),
                shadowElevation = 0.dp,
                buttonCapsule = true,
                cardSpacing = 12.dp,
                heavyTitle = false,
            )
        }
    }
}

val LocalUiStyle = staticCompositionLocalOf {
    UiStyleTokens.forStyle(UiStyle.Miuix, false)
}
/** 两套样式 × 明暗的 Miuix ColorScheme。 */
fun styleColors(style: UiStyle, dark: Boolean): Colors =
    if (dark) styleDarkColors(style) else styleLightColors(style)

fun styleLightColors(style: UiStyle): Colors {
    val base = lightColorScheme()
    return when (style) {
        UiStyle.Miuix -> base.copy(
            primary = Color(0xFF3482FF),
            onPrimary = Color.White,
            primaryVariant = Color(0xFF2F76EB),
            onPrimaryVariant = Color.White,
            primaryContainer = Color(0xFFE8F1FF),
            onPrimaryContainer = Color(0xFF0A3D91),
            // secondary 是 Miuix Switch 未开启时的轨道底色（开启用 primary）：
            // 保持 Miuix 原生的浅灰，关闭时不再和开启一样是蓝色。
            secondary = Color(0xFFE6E6E6),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE8F1FF),
            onSecondaryContainer = Color(0xFF0A3D91),
            background = Color(0xFFF3F3F3),
            onBackground = Color(0xFF000000),
            onBackgroundVariant = Color(0x99000000),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF000000),
            surfaceVariant = Color(0xFFF0F0F0),
            onSurfaceSecondary = Color(0x99000000),
            onSurfaceVariantSummary = Color(0x80000000),
            onSurfaceVariantActions = Color(0x80000000),
            disabledOnSurface = Color(0x4D000000),
            surfaceContainer = Color(0xFFFFFFFF),
            onSurfaceContainer = Color(0xFF000000),
            onSurfaceContainerVariant = Color(0x99000000),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            onSurfaceContainerHigh = Color(0xFF000000),
            surfaceContainerHighest = Color(0xFFFAFAFA),
            onSurfaceContainerHighest = Color(0xFF000000),
            outline = Color(0x1A000000),
            dividerLine = Color(0x1A000000),
            error = Color(0xFFF22424),
            errorContainer = Color(0xFFFFDAD6),
            onError = Color.White,
            onErrorContainer = Color(0xFF410002),
        )
        UiStyle.Material -> base.copy(
            primary = Color(0xFF6750A4),
            onPrimary = Color.White,
            primaryVariant = Color(0xFF4F378B),
            onPrimaryVariant = Color.White,
            primaryContainer = Color(0xFFEADDFF),
            onPrimaryContainer = Color(0xFF21005D),
            secondary = Color(0xFF625B71),
            onSecondary = Color.White,
            secondaryVariant = Color(0xFF4A4458),
            onSecondaryVariant = Color.White,
            secondaryContainer = Color(0xFFE8DEF8),
            onSecondaryContainer = Color(0xFF1D192B),
            tertiaryContainer = Color(0xFFD8F3EE),
            onTertiaryContainer = Color(0xFF0B3B35),
            background = Color(0xFFFEF7FF),
            onBackground = Color(0xFF1D1B20),
            onBackgroundVariant = Color(0xFF49454F),
            surface = Color(0xFFFEF7FF),
            onSurface = Color(0xFF1D1B20),
            surfaceVariant = Color(0xFFE7E0EC),
            onSurfaceSecondary = Color(0xFF49454F),
            onSurfaceVariantSummary = Color(0xFF79747E),
            onSurfaceVariantActions = Color(0xFF49454F),
            disabledOnSurface = Color(0x4D1D1B20),
            surfaceContainer = Color(0xFFF3EDF7),
            onSurfaceContainer = Color(0xFF1D1B20),
            onSurfaceContainerVariant = Color(0xFF49454F),
            surfaceContainerHigh = Color(0xFFECE6F0),
            onSurfaceContainerHigh = Color(0xFF1D1B20),
            surfaceContainerHighest = Color(0xFFE6E0E9),
            onSurfaceContainerHighest = Color(0xFF1D1B20),
            outline = Color(0xFF79747E),
            dividerLine = Color(0xFFCAC4D0),
            error = Color(0xFFB3261E),
            errorContainer = Color(0xFFF9DEDC),
            onError = Color.White,
            onErrorContainer = Color(0xFF410E0B),
        )
    }
}

fun styleDarkColors(style: UiStyle): Colors {
    val base = darkColorScheme()
    return when (style) {
        UiStyle.Miuix -> base.copy(
            primary = Color(0xFF4788FF),
            onPrimary = Color.White,
            primaryVariant = Color(0xFF2F76EB),
            onPrimaryVariant = Color.White,
            primaryContainer = Color(0xFF143A75),
            onPrimaryContainer = Color(0xFFD6E3FF),
            secondary = Color(0xFF505050),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFF143A75),
            onSecondaryContainer = Color(0xFFD6E3FF),
            background = Color(0xFF000000),
            onBackground = Color.White,
            onBackgroundVariant = Color(0x99FFFFFF),
            surface = Color(0xFF000000),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF2C2C2E),
            onSurfaceSecondary = Color(0x99FFFFFF),
            onSurfaceVariantSummary = Color(0x80FFFFFF),
            onSurfaceVariantActions = Color(0x99FFFFFF),
            disabledOnSurface = Color(0x4DFFFFFF),
            surfaceContainer = Color(0xFF1C1C1E),
            onSurfaceContainer = Color.White,
            onSurfaceContainerVariant = Color(0x99FFFFFF),
            surfaceContainerHigh = Color(0xFF262629),
            onSurfaceContainerHigh = Color.White,
            surfaceContainerHighest = Color(0xFF2E2E31),
            onSurfaceContainerHighest = Color.White,
            outline = Color(0x33FFFFFF),
            dividerLine = Color(0x1FFFFFFF),
            error = Color(0xFFFF6B6B),
            errorContainer = Color(0xFF7A1C1C),
            onError = Color.White,
            onErrorContainer = Color(0xFFFFDAD6),
        )
        UiStyle.Material -> base.copy(
            primary = Color(0xFFD0BCFF),
            onPrimary = Color(0xFF381E72),
            primaryVariant = Color(0xFFB39DDB),
            onPrimaryVariant = Color(0xFF381E72),
            primaryContainer = Color(0xFF4F378B),
            onPrimaryContainer = Color(0xFFEADDFF),
            secondary = Color(0xFFCCC2DC),
            onSecondary = Color(0xFF332D41),
            secondaryVariant = Color(0xFFCCC2DC),
            onSecondaryVariant = Color(0xFF332D41),
            secondaryContainer = Color(0xFF4A4458),
            onSecondaryContainer = Color(0xFFE8DEF8),
            tertiaryContainer = Color(0xFF204A44),
            onTertiaryContainer = Color(0xFFD8F3EE),
            background = Color(0xFF141218),
            onBackground = Color(0xFFE6E0E9),
            onBackgroundVariant = Color(0xFFCAC4D0),
            surface = Color(0xFF141218),
            onSurface = Color(0xFFE6E0E9),
            surfaceVariant = Color(0xFF49454F),
            onSurfaceSecondary = Color(0xFFCAC4D0),
            onSurfaceVariantSummary = Color(0xFF938F99),
            onSurfaceVariantActions = Color(0xFFCAC4D0),
            disabledOnSurface = Color(0x4DE6E0E9),
            surfaceContainer = Color(0xFF211F26),
            onSurfaceContainer = Color(0xFFE6E0E9),
            onSurfaceContainerVariant = Color(0xFFCAC4D0),
            surfaceContainerHigh = Color(0xFF2B2930),
            onSurfaceContainerHigh = Color(0xFFE6E0E9),
            surfaceContainerHighest = Color(0xFF36343B),
            onSurfaceContainerHighest = Color(0xFFE6E0E9),
            outline = Color(0xFF938F99),
            dividerLine = Color(0xFF49454F),
            error = Color(0xFFF2B8B5),
            errorContainer = Color(0xFF8C1D18),
            onError = Color(0xFF601410),
            onErrorContainer = Color(0xFFF9DEDC),
        )
    }
}

