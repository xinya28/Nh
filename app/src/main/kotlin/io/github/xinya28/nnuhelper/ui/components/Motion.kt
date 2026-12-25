package io.github.xinya28.nnuhelper.ui.components

import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalMotion
import io.github.xinya28.nnuhelper.ui.theme.LocalReduceMotion
import io.github.xinya28.nnuhelper.ui.theme.MotionTokens
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable

/** 数值平滑过渡：Miuix folmeSpring(1f, 0.35f)（减弱动效直接跳变）。 */
@Composable
fun rememberAnimatedFloat(target: Float, motion: MotionTokens = LocalMotion.current): Float {
    val reduce = LocalReduceMotion.current
    val value by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduce) snap() else motion.contentSpring,
        label = "animatedFloat",
    )
    return value
}

/** 颜色过渡：Miuix example 的 tween(200, FastOutSlowInEasing)（减弱动效直接跳变）。 */
@Composable
fun rememberAnimatedColor(
    target: Color,
    motion: MotionTokens = LocalMotion.current,
): Color {
    val reduce = LocalReduceMotion.current
    val spec = if (reduce) snap<Color>() else tween(motion.fastMs, easing = FastOutSlowInEasing)
    val value by androidx.compose.animation.animateColorAsState(
        targetValue = target,
        animationSpec = spec,
        label = "animatedColor",
    )
    return value
}

/**
 * 移植 Miuix `StyledCard(pressFeedbackType = PressFeedbackType.Sink)` 的做法：
 * 外层 pressable + 库自带 [SinkFeedback] 做按压缩放，内层 clickable 走系统水波纹，
 * 不再自造 graphicsLayer 缩放动画。
 */
fun Modifier.pressFeedbackClickable(
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") pressedScale: Float = -1f,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val sink = remember { SinkFeedback() }
    this
        .pressable(
            interactionSource = interaction,
            indication = sink,
            enabled = enabled,
            role = role,
            delay = null,
        )
        .clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
}

/** 给已有 clickable 的控件附加 Miuix [SinkFeedback] 按压反馈（不改点击行为）。 */
fun Modifier.pressScale(interaction: MutableInteractionSource, @Suppress("UNUSED_PARAMETER") pressedScale: Float = -1f): Modifier = composed {
    val sink = remember { SinkFeedback() }
    this.indication(interaction, sink)
}

/**
 * 列表项入场：照 Miuix example `GroupedCardItems` 的 `CardItemEnter = fadeIn() + expandVertically()`。
 * [index] 保留用于调用点兼容，不再做人为错开延迟。
 */
@Composable
fun AnimatedItem(
    @Suppress("UNUSED_PARAMETER") index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = true,
        modifier = modifier,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        content()
    }
}

/** 展开 / 折叠：同 Miuix example `CardItemEnter/Exit` 写法。减弱动效时即时完成。 */
@Composable
fun AnimatedExpand(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduce = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduce) fadeIn(tween(0)) else fadeIn() + expandVertically(),
        exit = if (reduce) fadeOut(tween(0)) else fadeOut() + shrinkVertically(),
    ) {
        content()
    }
}

/** 消息 / 提示条：Miuix example 的纯淡入淡出 `fadeIn()` / `fadeOut()`。 */
@Composable
fun AnimatedNotice(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduce = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduce) fadeIn(tween(0)) else fadeIn(),
        exit = if (reduce) fadeOut(tween(0)) else fadeOut(),
    ) {
        content()
    }
}

/** 刷新旋转图标：Miuix example ProgressIndicatorSection 的 1000ms 线性旋转。 */
@Composable
fun RotatingRefreshIcon(
    refreshing: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val reduce = LocalReduceMotion.current
    val angle = if (refreshing && !reduce) {
        val transition = rememberInfiniteTransition(label = "refreshSpin")
        val a by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "refreshAngle",
        )
        a
    } else {
        0f
    }
    Icon(
        imageVector = AppSymbol.Refresh,
        contentDescription = "刷新",
        tint = tint,
        modifier = modifier.rotate(angle),
    )
}

/** 高度变化：Miuix example 的 tween(300, LinearOutSlowInEasing)（减弱动效直接跳变）。 */
@Composable
fun Modifier.animatedHeightChange(): Modifier {
    val motion = LocalMotion.current
    val reduce = LocalReduceMotion.current
    return if (reduce) this else this.animateContentSize(tween(motion.mediumMs, easing = motion.enterEasing))
}
