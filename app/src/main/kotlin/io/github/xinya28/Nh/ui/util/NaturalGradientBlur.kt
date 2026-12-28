package io.github.xinya28.Nh.ui.util

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.BackdropPipeline
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.noiseDither
import top.yukonga.miuix.kmp.blur.progressiveBlur
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 自然渐变模糊的满模糊端所在边缘。 */
enum class NaturalBlurEdge { Top, Bottom }

/**
 * 参照系统相册首页（HyperOS MiGradientBlur）实现的自然渐变模糊层。
 *
 * 与 Miuix 的 `progressiveTextureBlur`（progressiveGradient 复合模式）不同：
 * - 不启用 progressiveGradient 复合路径，因此不会叠加 1x / 2x 的 SharpBandOverlay，
 *   也不存在阈值换层的可见硬线；
 * - 整个图层高度就是渐变带本身：从满模糊端到另一端，单层 4x 变半径高斯连续衰减到 0，
 *   半径公式 `radius(t) = R * (1 - t^curve)`（`curve = 2` 即 `R * (1 - t²)`，贴近相册首页
 *   从顶部最强向下连续平滑变清晰的剖面），不再有“满模糊平台 + 额外长尾”的分段结构；
 * - 仅在清晰端最后 [fadeTailFraction] 的小段内用 DstIn 做平滑透明度收口，避免端点残留硬边，
 *   不做全高度混合，避免清晰/模糊双影造成发虚；
 * - 不叠加任何表面色 / 颜色遮罩（不调用 `blendColors`），色彩保持原样；
 *   轻微 dither 仅用于抗色带，不引入颜色蒙层；
 * - [uniform] 为 true 时整层满半径模糊（经典底栏等需要均匀毛玻璃的场景）；
 * - 仅在无 RuntimeShader 或无采样源时，退化为主题 surface 色的平滑渐隐保底，不崩溃。
 *
 * @param backdrop 背景采样源。
 * @param edge 满模糊所在边缘；[NaturalBlurEdge.Top] 顶部最强向下渐隐，Bottom 则相反。
 * @param radius 满模糊半径（dp）；30dp 对应 sigma≈40px（density=3），对齐相册首页顶部强度。
 * @param curve 半径衰减指数（Miuix 公式 `R * (1 - t^curve)`）。
 * @param fadeTailFraction 清晰端透明度收口所占比例（相对整层高度），0 表示不做 DstIn。
 * @param uniform 是否整层均匀满模糊（无渐变）。
 * @param noiseCoefficient 抗色带 dither 强度。
 * @param alpha 整层不透明度（用于顶栏随滚动渐显等）。
 * @param enabled 是否绘制；false 时完全不占绘制开销。
 */
@Composable
fun NaturalGradientBlur(
    backdrop: Backdrop?,
    edge: NaturalBlurEdge,
    modifier: Modifier = Modifier,
    radius: Dp = 30.dp,
    curve: Float = 2f,
    fadeTailFraction: Float = 0.18f,
    uniform: Boolean = false,
    noiseCoefficient: Float = 0.004f,
    fallbackAlpha: Float = 0.90f,
    alpha: () -> Float = { 1f },
    enabled: Boolean = true,
) {
    val active = enabled && backdrop != null && isRuntimeShaderSupported()
    if (!enabled) {
        Box(modifier = modifier)
        return
    }
    val density = LocalDensity.current
    val radiusPx = with(density) { radius.toPx().coerceAtLeast(0f) }
    val fadeFraction = if (uniform) 0f else fadeTailFraction.coerceIn(0f, 1f)

    if (!active || backdrop == null) {
        // 兜底路径（无 RuntimeShader / 无采样源）才使用主题 surface 色淡出保底，正常模糊路径不叠加任何颜色。
        val fallbackColor = MiuixTheme.colorScheme.surface
        Box(
            modifier = modifier
                .graphicsLayer { this.alpha = alpha() }
                .drawBehind {
                    drawFadeMask(
                        edge = edge,
                        uniform = uniform,
                        color = fallbackColor,
                        maxAlpha = fallbackAlpha,
                    )
                },
        )
        return
    }

    val pipeline = remember(radiusPx, edge, curve, uniform, noiseCoefficient) {
        NaturalGradientBlurPipeline(
            radiusPx = radiusPx,
            edge = edge,
            curve = curve,
            uniform = uniform,
            noise = noiseCoefficient,
        )
    }
    val saveLayerPaint = remember { Paint() }
    val tailFadeBrush = remember(edge, fadeFraction) {
        buildTailFadeBrush(edge = edge, fadeFraction = fadeFraction, heightPx = 1f, color = Color.Black)
    }
    Box(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha() }
            .drawWithContent {
                if (fadeFraction > 0f) {
                    // 显式 saveLayer 隔离 DstIn，避免遮罩清除下方真实页面内容。
                    val bounds = Rect(0f, 0f, size.width, size.height)
                    drawContext.canvas.saveLayer(bounds, saveLayerPaint)
                    drawContent()
                    drawRect(
                        brush = if (size.height > 0f) {
                            tailFadeBrush
                        } else {
                            buildTailFadeBrush(
                                edge = edge,
                                fadeFraction = fadeFraction,
                                heightPx = size.height,
                                color = Color.Black,
                            )
                        },
                        blendMode = BlendMode.DstIn,
                    )
                    drawContext.canvas.restore()
                } else {
                    drawContent()
                }
            }
            .drawBackdrop(
                backdrop = backdrop,
                pipeline = pipeline,
                enabled = true,
            ),
    )
}

private data class NaturalGradientBlurPipeline(
    val radiusPx: Float,
    val edge: NaturalBlurEdge,
    val curve: Float,
    val uniform: Boolean,
    val noise: Float,
) : BackdropPipeline {
    override val shape: Shape get() = RectangleShape

    override fun configureEffects(scope: BackdropEffectScope) {
        val totalHeight = scope.size.height
        val angle = if (edge == NaturalBlurEdge.Top) 90f else 270f
        val gradient = if (uniform || totalHeight <= 0f) {
            // 均匀满模糊：start=1、end=2 使整段 raw 被钳到 0，半径保持满值。
            ProgressiveBlur(angle = angle, startFraction = 1f, endFraction = 2f, curve = 1f)
        } else {
            // 整层渐变：从满模糊端到另一端半径连续衰减到 0，不额外附加长尾或平台。
            ProgressiveBlur(angle = angle, startFraction = 0f, endFraction = 1f, curve = curve)
        }
        scope.progressiveBlur(radiusX = radiusPx, radiusY = radiusPx, gradient = gradient)
        scope.noiseDither(noise)
    }
}

private fun DrawScope.drawFadeMask(
    edge: NaturalBlurEdge,
    uniform: Boolean,
    color: Color,
    maxAlpha: Float,
) {
    val h = size.height
    if (h <= 0f) return
    val clampedAlpha = maxAlpha.coerceIn(0f, 1f)
    if (uniform) {
        drawRect(color = color.copy(alpha = clampedAlpha))
        return
    }
    val steps = 24
    val stops = ArrayList<Pair<Float, Color>>(steps + 1)
    if (edge == NaturalBlurEdge.Top) {
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val s = t * t * t * (t * (t * 6f - 15f) + 10f)
            stops.add(t to color.copy(alpha = clampedAlpha * (1f - s)))
        }
    } else {
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val s = t * t * t * (t * (t * 6f - 15f) + 10f)
            stops.add(t to color.copy(alpha = clampedAlpha * s))
        }
    }
    drawRect(brush = Brush.verticalGradient(*stops.toTypedArray()))
}

/** 仅在清晰端最后一段用 smootherstep 收口，其余区域保持完全不透明。 */
private fun buildTailFadeBrush(
    edge: NaturalBlurEdge,
    fadeFraction: Float,
    heightPx: Float,
    color: Color,
): Brush {
    val h = heightPx
    val frac = fadeFraction.coerceIn(0f, 1f)
    if (h <= 0f || frac <= 0f) return SolidColor(color)
    val steps = 16
    val stops = ArrayList<Pair<Float, Color>>(steps + 3)
    if (edge == NaturalBlurEdge.Top) {
        val start = 1f - frac
        stops.add(0f to color)
        if (start > 0f) stops.add(start to color)
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val s = t * t * t * (t * (t * 6f - 15f) + 10f)
            stops.add((start + frac * t) to color.copy(alpha = 1f - s))
        }
    } else {
        stops.add(0f to color.copy(alpha = 0f))
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val s = t * t * t * (t * (t * 6f - 15f) + 10f)
            stops.add((frac * t) to color.copy(alpha = s))
        }
        if (frac < 1f) stops.add(1f to color)
    }
    return Brush.verticalGradient(*stops.toTypedArray())
}
