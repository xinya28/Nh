package io.github.xinya28.nnuhelper.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.ui.theme.LocalReduceMotion
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 动画总时间线长度（不含父级淡出）。 */
private const val SPLASH_TIMELINE_MS = 1700f

/** Miuix / HyperOS 风格的强调缓动（平滑加速、缓出）。 */
private val Emphasized = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

/** 展开用轻微过冲缓动，让字标横向展开有一点弹性。 */
private val OvershootSoft = CubicBezierEasing(0.22f, 1.28f, 0.36f, 1f)

/** 品牌蓝（参考项目主色 #FF16539C，深色模式提亮一档保证对比度）。 */
private val BrandBlueLight = Color(0xFF16539C)
private val BrandBlueDark = Color(0xFF4C8DD6)

private fun seg(t: Float, start: Float, end: Float): Float =
    ((t - start) / (end - start)).coerceIn(0f, 1f)

private fun lerp(a: Float, b: Float, f: Float): Float = a + (b - a) * f

/**
 * 启动页：Miuix 审美的极简全屏 Splash。
 *
 * 时间线（非减弱动效，共 1700ms，随后由父级 fadeOut 280ms 收尾 ≈ 1.98s）：
 * - 0–380ms     居中方块字标「Nh」轻微缩放入场（0.86→1，轻微过冲）+ 淡入
 * - 500–860ms   「Nh」放大到 1.28 倍并上移、淡出
 * - 540–1160ms  「NNU Helper」横向展开出现：scaleX 0.56→1、字距 4sp→0、淡入
 * - 860–1120ms  品牌蓝短分割条横向展开
 * - 980–1340ms  副标题「南京师范大学校园助手」淡入并上移 12dp
 * - 1340–1700ms 停留，随后 onFinished 交由父级淡出露出主界面
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    val tokens = LocalUiStyle.current
    val colors = MiuixTheme.colorScheme
    val brand = if (tokens.isDark) BrandBlueDark else BrandBlueLight
    val bgTop = tokens.backgroundTop

    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            progress.snapTo(1f)
            delay(200)
            onFinished()
        } else {
            progress.animateTo(1f, tween(SPLASH_TIMELINE_MS.toInt(), easing = LinearEasing))
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgTop)
            .drawBehind {
                // 极浅的品牌蓝径向渐变，克制不抢戏（不用模糊 / layerBackdrop）
                val glowAlpha = if (tokens.isDark) 0.20f else 0.09f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(brand.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width / 2f, size.height * 0.46f),
                        radius = size.minDimension * 0.78f,
                    ),
                )
            }
            // 启动页期间拦截一切触摸，避免误触下层主界面
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 「Nh」方块字标与「NNU Helper」字标共享同一视觉中心，形成原位变形
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp),
                contentAlignment = Alignment.Center,
            ) {
                // 元素周期表感方块字标：Nh（113，鉨）
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .graphicsLayer {
                            val t = progress.value * SPLASH_TIMELINE_MS
                            val inP = seg(t, 0f, 380f)
                            val outP = seg(t, 500f, 860f)
                            val inAlpha = FastOutSlowInEasing.transform(seg(t, 0f, 300f))
                            val outE = FastOutSlowInEasing.transform(outP)
                            alpha = inAlpha * (1f - outE)
                            val s = lerp(0.86f, 1f, OvershootSoft.transform(inP)) *
                                (1f + 0.28f * Emphasized.transform(outP))
                            scaleX = s
                            scaleY = s
                            translationY = -14.dp.toPx() * outE
                        }
                        .background(
                            brush = Brush.linearGradient(
                                colors = if (tokens.isDark) {
                                    listOf(Color(0xFF5B9BE4), Color(0xFF2B6CB8))
                                } else {
                                    listOf(Color(0xFF2E6DB8), BrandBlueLight)
                                },
                            ),
                            shape = RoundedCornerShape(32.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "113",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 16.dp, top = 12.dp),
                    )
                    Text(
                        text = "Nh",
                        color = Color.White,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 56.sp,
                    )
                }

                // 「NNU Helper」横向展开字标
                Wordmark(
                    progress = { progress.value },
                    color = colors.onBackground,
                )
            }

            Spacer(Modifier.height(18.dp))

            // 品牌蓝短分割条，轻微横向展开
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 3.dp)
                    .graphicsLayer {
                        val t = progress.value * SPLASH_TIMELINE_MS
                        alpha = FastOutSlowInEasing.transform(seg(t, 880f, 1080f))
                        scaleX = Emphasized.transform(seg(t, 860f, 1120f))
                    }
                    .background(brand.copy(alpha = 0.9f), RoundedCornerShape(2.dp)),
            )

            Spacer(Modifier.height(14.dp))

            // 副标题
            Text(
                text = "南京师范大学校园助手",
                color = colors.onBackgroundVariant,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    val t = progress.value * SPLASH_TIMELINE_MS
                    val p = seg(t, 980f, 1340f)
                    alpha = FastOutSlowInEasing.transform(p)
                    translationY = 12.dp.toPx() * (1f - Emphasized.transform(p))
                },
            )
        }
    }
}

/**
 * 「NNU Helper」字标：alpha / scaleX / scaleY 走 graphicsLayer（仅绘制阶段读取动画值），
 * 字距只在展开阶段触发该小文本节点重组。
 */
@Composable
private fun Wordmark(
    progress: () -> Float,
    color: Color,
) {
    val letterSpacing by remember {
        derivedStateOf {
            val t = progress() * SPLASH_TIMELINE_MS
            lerp(3.5f, 0f, Emphasized.transform(seg(t, 540f, 1120f)))
        }
    }
    Text(
        text = "NNU Helper",
        color = color,
        fontSize = 35.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = letterSpacing.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val t = progress() * SPLASH_TIMELINE_MS
                val expandP = seg(t, 540f, 1160f)
                alpha = FastOutSlowInEasing.transform(seg(t, 560f, 900f))
                scaleX = lerp(0.56f, 1f, OvershootSoft.transform(expandP))
                scaleY = lerp(0.92f, 1f, Emphasized.transform(seg(t, 540f, 1040f)))
            },
    )
}
