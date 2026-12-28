package io.github.xinya28.Nh.ui.util

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import io.github.xinya28.Nh.ui.theme.LocalBlurMode
import io.github.xinya28.Nh.ui.theme.LocalEnableProgressiveBlur
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 主壳根 backdrop：由 MainPage 向 Pager 子树下发，主 Tab 页优先复用它作为顶栏/页内模糊采样源，
 * 避免页面各自创建整屏录制层造成双层 FBO 重复录制。二级页/独立页上下文没有根 backdrop 时仍回退本地录制。
 *
 * 注意：采样源所在的 layerBackdrop 录制范围不能包含消费该 backdrop 的模糊顶栏（否则会自采样被跳过或递归）。
 * 主 Tab 页只在自己的内容 Box（顶栏之外）上按活跃状态挂载根 backdrop 录制。
 */
val LocalRootBackdrop = compositionLocalOf<LayerBackdrop?> { null }

@Composable
fun rememberBlurBackdrop(enableBlur: Boolean): LayerBackdrop? {
    if (!enableBlur || !isRenderEffectSupported()) return null
    return rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
}

@Composable
fun Modifier.milletMiuixBlurEffect(
    backdrop: LayerBackdrop?,
    enabled: Boolean = true,
    blurRadius: Float = 25f,
    shape: Shape = RectangleShape,
): Modifier {
    // 统一模糊开关：档位为「关闭」时任何调用点都不再绘制毛玻璃。
    val mode = LocalBlurMode.current
    if (!mode.enabled || !enabled || backdrop == null) return this
    val blendColor = MiuixTheme.colorScheme.surface.copy(alpha = 0.8f)
    return this.then(
        Modifier.textureBlur(
            backdrop = backdrop,
            shape = shape,
            blurRadius = blurRadius,
            colors = BlurColors(
                blendColors = listOf(
                    BlendColorEntry(color = blendColor),
                ),
            ),
        ),
    )
}

/**
 * 判定顶栏/底栏外壳是否应绘制整块均匀毛玻璃（textureBlur）：
 * - 顶栏（progressiveSupported = true）在开启渐进式模糊时交由 GlassTopAppBar 自行绘制边缘渐隐；
 * - 经典非悬浮底栏（progressiveSupported = false）参照 Miuix 组件库规范不使用渐进式模糊，开启模糊时保持均匀毛玻璃。
 */
internal fun shouldApplyUniformBarBlur(
    blurActive: Boolean,
    progressiveSupported: Boolean,
    enableProgressiveBlur: Boolean,
    hasBackdrop: Boolean,
): Boolean {
    if (!blurActive || !hasBackdrop) return false
    val progressive = progressiveSupported && enableProgressiveBlur
    return !progressive
}

/**
 * 顶栏/底栏外壳：向内下发背景采样源（[LocalBarBackdrop]）。
 * 支持渐进式模糊的顶栏在开启渐进式模糊时由 GlassTopAppBar 自行绘制，这里不再叠整块 textureBlur；
 * 经典底栏传入 `progressiveSupported = false`，开启背景模糊时始终保持均匀毛玻璃。
 */
@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurActive: Boolean = true,
    progressiveSupported: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val uniformBlur = shouldApplyUniformBarBlur(
        blurActive = blurActive,
        progressiveSupported = progressiveSupported,
        enableProgressiveBlur = LocalEnableProgressiveBlur.current,
        hasBackdrop = backdrop != null,
    )
    CompositionLocalProvider(LocalBarBackdrop provides backdrop) {
        if (uniformBlur && backdrop != null) {
            UniformBarBlur(
                backdrop = backdrop,
                modifier = modifier,
                tailHeight = if (progressiveSupported) UniformBarBlurTail else 0.dp,
            ) {
                content()
            }
        } else {
            Box(modifier = modifier) {
                content()
            }
        }
    }
}

/** 高斯模糊档顶栏向下渐隐尾部高度，消掉整块毛玻璃底边的水平硬切。 */
private val UniformBarBlurTail = 32.dp

/**
 * 整块毛玻璃外壳：背景层比内容多出 [tailHeight] 的高度并向下渐隐（不改变布局高度），
 * 内容层仍按原高度绘制在模糊层之上，底边由不透明平滑过渡到透明，避免一刀切硬边。
 */
@Composable
private fun UniformBarBlur(
    backdrop: LayerBackdrop,
    modifier: Modifier,
    tailHeight: Dp,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(
                modifier = Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (size.height > 0f) {
                            val fadeStart = if (tailHeight > 0.dp) {
                                ((size.height - tailHeight.toPx()) / size.height).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            if (fadeStart < 1f) {
                                // 用 smootherstep 曲线在尾部逐段淡出，避免线性渐隐两端仍显折角。
                                val stops = buildList {
                                    add(0f to Color.Black)
                                    add(fadeStart to Color.Black)
                                    val steps = 10
                                    for (i in 1..steps) {
                                        val t = i / steps.toFloat()
                                        val eased = t * t * t * (t * (t * 6f - 15f) + 10f)
                                        val fraction = fadeStart + (1f - fadeStart) * t
                                        add(fraction to Color.Black.copy(alpha = 1f - eased))
                                    }
                                }.toTypedArray()
                                drawRect(
                                    brush = Brush.verticalGradient(*stops),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        }
                    }
                    .textureBlur(
                        backdrop = backdrop,
                        shape = RectangleShape,
                        blurRadius = 25f,
                        colors = BlurColors(
                            blendColors = listOf(
                                BlendColorEntry(color = MiuixTheme.colorScheme.surface.copy(0.87f)),
                            ),
                        ),
                    ),
            )
            content()
        },
    ) { measurables, constraints ->
        val contentPlaceable = measurables[1].measure(constraints)
        val width = contentPlaceable.width
        val height = contentPlaceable.height
        val tailPx = tailHeight.roundToPx().coerceAtLeast(0)
        val backgroundPlaceable = measurables[0].measure(
            Constraints.fixed(width, height + tailPx),
        )
        layout(width, height) {
            backgroundPlaceable.placeRelative(0, 0)
            contentPlaceable.placeRelative(0, 0)
        }
    }
}

/**
 * 全局底部面板 / 对话框的背景采样源（仅在开启「背景模糊」时非 null，关闭模糊时自动回退为不透明底色）。
 */
object PopupBackdropHolder {
    var current by mutableStateOf<Backdrop?>(null)
}

/**
 * 弹出菜单专用的背景采样源（与「背景模糊」开关解耦，只要弹窗或玻璃弹出菜单任一需要且设备支持 RuntimeShader 即提供）。
 */
val LocalPopupMenuBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * 根层整屏 layerBackdrop 的按需需求计数。
 *
 * 根层整屏录制（把 NavDisplay 内容录一份给弹窗采样）开销大，没有弹窗时不应挂载；
 * 玻璃弹出菜单 / 下拉面板 / 底部面板在挂载期间通过 [PopupBackdropDemandEffect] acquire，
 * 卸载（含收起动画结束）时 release，根层据此按需添加或撤销 `Modifier.layerBackdrop`。
 */
object PopupBackdropDemand {
    private var count by mutableIntStateOf(0)

    /** 当前是否存在需要根层录制的弹窗（组合期读取以驱动根层重组）。 */
    val active: Boolean get() = count > 0

    fun acquire() {
        count++
    }

    fun release() {
        if (count > 0) count--
    }
}

/** 在 [active] 为 true 期间向根层申请整屏 backdrop 录制；离开组合或 active 变 false 时自动释放。 */
@Composable
fun PopupBackdropDemandEffect(active: Boolean) {
    DisposableEffect(active) {
        if (active) PopupBackdropDemand.acquire()
        onDispose { if (active) PopupBackdropDemand.release() }
    }
}
