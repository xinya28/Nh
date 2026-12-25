package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * 样式背景层：**不再绘制任何光斑 / 渐变 / 洗色**。
 * 页面底色统一由 [CampusHelperTheme] 的根 Box 用 Miuix `colorScheme.background` 纯色绘制；
 * 这里只保留纯色兜底（脱离主题单独预览页面时使用）。
 */
@Composable
fun StyleBackdrop(tokens: UiStyleTokens, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.backgroundTop),
    )
}

/** 主题根是否已经绘制了背景层。用于保证整页背景只绘制一次。 */
val LocalBackdropHosted = staticCompositionLocalOf { false }

/** 页面级背景兜底：在 CampusHelperTheme 之内调用时是空操作。 */
@Composable
fun PageStyleBackdrop(modifier: Modifier = Modifier) {
    if (LocalBackdropHosted.current) return
    StyleBackdrop(tokens = LocalUiStyle.current, modifier = modifier)
}
