package io.github.xinya28.nnuhelper.ui

import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.xinya28.nnuhelper.ui.theme.BlurMode
import io.github.xinya28.nnuhelper.ui.theme.LocalBackdropHosted
import io.github.xinya28.nnuhelper.ui.theme.LocalBlurMode
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableProgressiveBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalMotion
import io.github.xinya28.nnuhelper.ui.theme.LocalReduceMotion
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import io.github.xinya28.nnuhelper.ui.theme.Material3StyleHost
import io.github.xinya28.nnuhelper.ui.theme.MotionTokens
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import io.github.xinya28.nnuhelper.ui.theme.UiStyleStore
import io.github.xinya28.nnuhelper.ui.theme.UiStyleTokens
import io.github.xinya28.nnuhelper.ui.theme.rememberReduceMotion
import io.github.xinya28.nnuhelper.ui.theme.styleColors
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/** 外观选项：浅色 / 深色 / 跟随系统 / 莫奈（动态取色）。 */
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

/**
 * 主题色平滑过渡：对 Miuix ColorScheme 的关键颜色做插值动画，
 * 切换 2 套样式 / 明暗 / 莫奈时整个界面颜色柔和过渡；减弱动效时直接跳变。
 */
@Composable
private fun animatedColorScheme(
    target: Colors,
    motion: MotionTokens,
    reduce: Boolean,
): Colors {
    val spec = if (reduce) snap<Color>() else tween(motion.slowMs, easing = motion.enterEasing)
    val transition = updateTransition(targetState = target, label = "colorScheme")
    val primary by transition.animateColor(transitionSpec = { spec }, label = "primary") { it.primary }
    val onPrimary by transition.animateColor(transitionSpec = { spec }, label = "onPrimary") { it.onPrimary }
    val primaryVariant by transition.animateColor(transitionSpec = { spec }, label = "primaryVariant") { it.primaryVariant }
    val secondary by transition.animateColor(transitionSpec = { spec }, label = "secondary") { it.secondary }
    val secondaryContainer by transition.animateColor(transitionSpec = { spec }, label = "secondaryContainer") { it.secondaryContainer }
    val primaryContainer by transition.animateColor(transitionSpec = { spec }, label = "primaryContainer") { it.primaryContainer }
    val background by transition.animateColor(transitionSpec = { spec }, label = "background") { it.background }
    val onBackground by transition.animateColor(transitionSpec = { spec }, label = "onBackground") { it.onBackground }
    val onBackgroundVariant by transition.animateColor(transitionSpec = { spec }, label = "onBackgroundVariant") { it.onBackgroundVariant }
    val surface by transition.animateColor(transitionSpec = { spec }, label = "surface") { it.surface }
    val onSurface by transition.animateColor(transitionSpec = { spec }, label = "onSurface") { it.onSurface }
    val surfaceVariant by transition.animateColor(transitionSpec = { spec }, label = "surfaceVariant") { it.surfaceVariant }
    val onSurfaceSecondary by transition.animateColor(transitionSpec = { spec }, label = "onSurfaceSecondary") { it.onSurfaceSecondary }
    val onSurfaceVariantSummary by transition.animateColor(transitionSpec = { spec }, label = "onSurfaceVariantSummary") { it.onSurfaceVariantSummary }
    val onSurfaceVariantActions by transition.animateColor(transitionSpec = { spec }, label = "onSurfaceVariantActions") { it.onSurfaceVariantActions }
    val disabledOnSurface by transition.animateColor(transitionSpec = { spec }, label = "disabledOnSurface") { it.disabledOnSurface }
    val surfaceContainer by transition.animateColor(transitionSpec = { spec }, label = "surfaceContainer") { it.surfaceContainer }
    val onSurfaceContainer by transition.animateColor(transitionSpec = { spec }, label = "onSurfaceContainer") { it.onSurfaceContainer }
    val onSurfaceContainerVariant by transition.animateColor(transitionSpec = { spec }, label = "onSurfaceContainerVariant") { it.onSurfaceContainerVariant }
    val surfaceContainerHigh by transition.animateColor(transitionSpec = { spec }, label = "surfaceContainerHigh") { it.surfaceContainerHigh }
    val onSurfaceContainerHigh by transition.animateColor(transitionSpec = { spec }, label = "onSurfaceContainerHigh") { it.onSurfaceContainerHigh }
    val surfaceContainerHighest by transition.animateColor(transitionSpec = { spec }, label = "surfaceContainerHighest") { it.surfaceContainerHighest }
    val onSurfaceContainerHighest by transition.animateColor(transitionSpec = { spec }, label = "onSurfaceContainerHighest") { it.onSurfaceContainerHighest }
    val outline by transition.animateColor(transitionSpec = { spec }, label = "outline") { it.outline }
    val dividerLine by transition.animateColor(transitionSpec = { spec }, label = "dividerLine") { it.dividerLine }
    val error by transition.animateColor(transitionSpec = { spec }, label = "error") { it.error }
    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryVariant = primaryVariant,
        secondary = secondary,
        secondaryContainer = secondaryContainer,
        primaryContainer = primaryContainer,
        background = background,
        onBackground = onBackground,
        onBackgroundVariant = onBackgroundVariant,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceSecondary = onSurfaceSecondary,
        onSurfaceVariantSummary = onSurfaceVariantSummary,
        onSurfaceVariantActions = onSurfaceVariantActions,
        disabledOnSurface = disabledOnSurface,
        surfaceContainer = surfaceContainer,
        onSurfaceContainer = onSurfaceContainer,
        onSurfaceContainerVariant = onSurfaceContainerVariant,
        surfaceContainerHigh = surfaceContainerHigh,
        onSurfaceContainerHigh = onSurfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        onSurfaceContainerHighest = onSurfaceContainerHighest,
        outline = outline,
        dividerLine = dividerLine,
        error = error,
    )
}

/**
 * 应用根主题：明暗模式 + 两套界面样式（Miuix / Material）。
 * 样式通过 Miuix ColorScheme + LocalUiStyle token 实时生效；
 * 同时提供 [LocalMotion]（样式化动效参数）与 [LocalReduceMotion]（系统减弱动效）。
 */
@Composable
fun CampusHelperTheme(
    appearance: Appearance,
    uiStyle: UiStyle = UiStyleStore.current,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (appearance) {
        Appearance.Light -> false
        Appearance.Dark -> true
        Appearance.System, Appearance.Monet -> systemDark
    }
    val reduceMotion = rememberReduceMotion()
    val motion = remember(uiStyle) { MotionTokens.forStyle(uiStyle) }

    // 莫奈取色：保留系统动态取色，样式 token（圆角 / 背景）仍通过 LocalUiStyle 生效
    val monetColors = if (appearance == Appearance.Monet) {
        val controller = remember { ThemeController(colorSchemeMode = ColorSchemeMode.MonetSystem) }
        controller.currentColors()
    } else {
        null
    }
    val targetColors = remember(uiStyle, dark) { styleColors(uiStyle, dark) }
    val colors = if (monetColors != null) monetColors else animatedColorScheme(targetColors, motion, reduceMotion)

    val baseTokens = remember(uiStyle, dark) { UiStyleTokens.forStyle(uiStyle, dark) }
    val colorSpec = if (reduceMotion) snap<Color>() else tween(motion.slowMs, easing = motion.enterEasing)
    val bgTop by animateColorAsState(baseTokens.backgroundTop, colorSpec, label = "bgTop")
    val bgBottom by animateColorAsState(baseTokens.backgroundBottom, colorSpec, label = "bgBottom")
    val bgAccent by animateColorAsState(baseTokens.backgroundAccent, colorSpec, label = "bgAccent")
    val tokens = baseTokens.copy(
        backgroundTop = bgTop,
        backgroundBottom = bgBottom,
        backgroundAccent = bgAccent,
    )

    // Material 样式：不启用任何模糊 / 玻璃材质（Material 3 不使用毛玻璃顶栏与液态玻璃底栏）。
    val isMaterial = uiStyle == UiStyle.Material
    // 无装饰性背景：不再录制 layerBackdrop / 不再绘制光斑与渐变。
    MiuixTheme(colors = colors) {
        CompositionLocalProvider(
            LocalBackdropHosted provides true,
            LocalBlurMode provides if (isMaterial) BlurMode.Off else BlurMode.Progressive,
            LocalEnableBlur provides !isMaterial,
            LocalEnableProgressiveBlur provides !isMaterial,
            LocalUiStyle provides tokens,
            LocalMotion provides motion,
            LocalReduceMotion provides reduceMotion,
        ) {
            Material3StyleHost(
                material = isMaterial,
                dark = dark,
                dynamicColor = appearance == Appearance.Monet,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(tokens.backgroundTop),
                ) {
                    content()
                }
            }
        }
    }
}
