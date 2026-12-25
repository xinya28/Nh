package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import io.github.xinya28.nnuhelper.ui.util.BlurredBar as CoreBlurredBar
import io.github.xinya28.nnuhelper.ui.util.milletMiuixBlurEffect as coreMilletMiuixBlurEffect
import io.github.xinya28.nnuhelper.ui.util.rememberBlurBackdrop as rememberCoreBlurBackdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop

/** 旧组件兼容层：转调 XMillet 移植后的 ui/util/BlurExt.kt，保证逻辑只有一套。 */
@Composable
fun rememberBlurBackdrop(enableBlur: Boolean): LayerBackdrop? = rememberCoreBlurBackdrop(enableBlur)

@Composable
fun Modifier.milletMiuixBlurEffect(
    backdrop: LayerBackdrop?,
    enabled: Boolean = true,
    blurRadius: Float = 25f,
    shape: Shape = RectangleShape,
): Modifier = this.coreMilletMiuixBlurEffect(backdrop, enabled, blurRadius, shape)

@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurActive: Boolean = true,
    progressiveSupported: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) = CoreBlurredBar(
    backdrop = backdrop,
    blurActive = blurActive,
    progressiveSupported = progressiveSupported,
    modifier = modifier,
    content = content,
)
