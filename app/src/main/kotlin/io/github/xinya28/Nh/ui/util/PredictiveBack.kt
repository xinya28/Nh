// SPDX-License-Identifier: GPL-3.0-only
package io.github.xinya28.Nh.ui.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.NavigationEventState
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * 预测性返回统一封装（Android 14+ / `ui_predictive_back=true`）。
 *
 * - 底层使用 navigationevent 的 [NavigationBackHandler]，与 Miuix NavDisplay 共用同一套返回仲裁；
 * - [progress] 可在 `graphicsLayer` / 绘制 lambda 中直接读取，手势拖动时逐帧更新，不触发整页重组；
 * - 无预测手势（Android 13- 或关闭预测返回）时不会进入 InProgress，[onBack] 仍由 legacy 桥接直接触发，
 *   行为与旧 `BackHandler` 一致；
 * - [takeGestureProgress] 供 Completed / Cancelled 回调读取最后一次手势进度，用于把跟手画面连续衔接到
 *   提交 / 回弹动画（transitionState 在回调时可能已回到 Idle）。
 */
@Stable
class PredictiveBackState internal constructor(
    internal val eventState: NavigationEventState<NavigationEventInfo>,
) {
    /** 当前是否处于预测性返回手势中。 */
    val isInProgress: Boolean
        get() = eventState.transitionState is NavigationEventTransitionState.InProgress

    /** 实时手势进度 0..1；空闲或非预测通道下为 0。 */
    val progress: Float
        get() {
            val t = eventState.transitionState as? NavigationEventTransitionState.InProgress
                ?: return 0f
            return t.latestEvent.progress.coerceIn(0f, 1f)
        }

    /** 当前手势起手边缘（NavigationEvent.EDGE_LEFT / EDGE_RIGHT / EDGE_NONE）。 */
    val swipeEdge: Int
        get() {
            val t = eventState.transitionState as? NavigationEventTransitionState.InProgress
                ?: return 0
            return t.latestEvent.swipeEdge
        }

    /** 正在手势中时返回进度，否则 null（用于在绘制层判断是否用跟手值覆盖动画值）。 */
    val liveProgressOrNull: Float?
        get() = if (isInProgress) progress else null

    private var sawGesture = false
    private var lastProgress = 0f

    internal fun recordGesture(progress: Float) {
        sawGesture = true
        lastProgress = progress.coerceIn(0f, 1f)
    }

    /**
     * 取出当前/刚结束的预测手势进度；未发生预测手势（legacy 返回）时返回 null，并重置记录。
     */
    fun takeGestureProgress(): Float? {
        val result = if (sawGesture) lastProgress else null
        sawGesture = false
        lastProgress = 0f
        return result
    }
}

/** 创建一份可复用的预测返回状态。 */
@Composable
fun rememberPredictiveBackState(): PredictiveBackState {
    val navState: NavigationEventState<NavigationEventInfo> =
        rememberNavigationEventState<NavigationEventInfo>(NavigationEventInfo.None)
    val state = remember(navState) { PredictiveBackState(navState) }
    // 记录每帧手势进度；Completed / Cancelled 回调触发时 transitionState 可能已经回到 Idle。
    LaunchedEffect(state) {
        snapshotFlow { state.eventState.transitionState }.collect { t ->
            if (t is NavigationEventTransitionState.InProgress) {
                state.recordGesture(t.latestEvent.progress)
            }
        }
    }
    return state
}

/**
 * 统一预测性返回处理器：替代 `androidx.activity.compose.BackHandler`。
 *
 * @param enabled 为 false 时不参与返回仲裁（动态切换安全）。
 * @param state 调用方需要读取跟手进度时传入共享的 [rememberPredictiveBackState]；否则内部创建。
 * @param onBack 返回提交（Completed，legacy 返回也走这里）。
 * @param onBackCancelled 预测手势取消（松手回弹）。
 */
@Composable
fun PredictiveBackHandler(
    enabled: Boolean = true,
    state: PredictiveBackState = rememberPredictiveBackState(),
    onBack: () -> Unit,
    onBackCancelled: () -> Unit = {},
) {
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnCancelled by rememberUpdatedState(onBackCancelled)
    NavigationBackHandler(
        state = state.eventState,
        isBackEnabled = enabled,
        onBackCancelled = {
            val t = state.eventState.transitionState
            if (t is NavigationEventTransitionState.InProgress) {
                state.recordGesture(t.latestEvent.progress)
            }
            currentOnCancelled()
        },
        onBackCompleted = {
            val t = state.eventState.transitionState
            if (t is NavigationEventTransitionState.InProgress) {
                state.recordGesture(t.latestEvent.progress)
            }
            currentOnBack()
        },
    )
}

/**
 * 可动画“存在感”状态：1 = 完全显示，0 = 完全退出（或关闭）。
 *
 * 用于弹窗遮罩、卡片、选宿舍 Picker、独立子页等：手势进行中 [presence] 实时跟随
 * `1 - progress`，Cancelled 时回弹到 1，Completed 时先收口到 0 再调用 [onDismiss]；
 * legacy 返回（无预测手势）或 reduceMotion 时直接调用 [onDismiss]，不吞事件、不增加延迟。
 */
@Stable
class PredictiveDismissState internal constructor(
    private val backState: PredictiveBackState,
    private val animatable: Animatable<Float, AnimationVector1D>,
    private val scope: CoroutineScope,
) {
    /** 建议在 graphicsLayer 中读取：1 = 完全显示，0 = 完全退出。 */
    val presence: Float
        get() {
            val live = backState.liveProgressOrNull
            return if (live != null) (1f - live).coerceIn(0f, 1f) else animatable.value
        }

    /** 供非绘制逻辑判断（会订阅状态，不要在高频动画 lambda 之外频繁读取）。 */
    val isVisible: Boolean
        get() = presence > 0.005f

    fun snapHidden() {
        scope.launch {
            animatable.snapTo(0f)
        }
    }
}

/**
 * 创建并接入一个预测性返回可关闭状态。
 *
 * @param enabled 是否启用返回处理（遮罩激活 / picker 打开时为 true）。
 * @param onDismiss 提交关闭（完成退场动画后或 legacy 返回时回调）。
 */
@Composable
fun rememberPredictiveDismissState(
    enabled: Boolean,
    resnapAfterDismiss: Boolean = false,
    onDismiss: () -> Unit,
): PredictiveDismissState {
    val backState = rememberPredictiveBackState()
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    // 始终以“完全显示”为静止态：enabled=false 只表示不处理返回，不代表页面隐藏
    // （例如 OOBE 转场/不可返回时、嵌入组件子页时仍需正常显示）。
    val animatable = remember { Animatable(1f, visibilityThreshold = 0.001f) }
    val latestReduceMotion by rememberUpdatedState(reduceMotion)
    // 提交动画进行中忽略重复返回，避免选宿舍 Picker 连退两级的重复触发。
    val committing = remember { booleanArrayOf(false) }

    LaunchedEffect(enabled) {
        if (enabled && animatable.value <= 0f) {
            animatable.snapTo(1f)
        }
    }

    PredictiveBackHandler(
        enabled = enabled,
        state = backState,
        onBack = {
            if (!committing[0]) {
                val gesture = backState.takeGestureProgress()
                if (gesture == null || latestReduceMotion) {
                    latestOnDismiss()
                } else {
                    committing[0] = true
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        animatable.snapTo((1f - gesture).coerceIn(0f, 1f))
                        animatable.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 150),
                        )
                        latestOnDismiss()
                        // 逐级返回时页面仍处于打开状态（如选宿舍 Picker 上一级），立即复位以免停在透明态。
                        if (resnapAfterDismiss) animatable.snapTo(1f)
                        committing[0] = false
                    }
                }
            }
        },
        onBackCancelled = {
            val gesture = if (committing[0]) null else backState.takeGestureProgress()
            if (gesture != null && !latestReduceMotion) {
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    animatable.snapTo((1f - gesture).coerceIn(0f, 1f))
                    animatable.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
        },
    )

    return remember(backState, animatable, scope) {
        PredictiveDismissState(backState, animatable, scope)
    }
}

/**
 * 页内遮罩弹窗的预测性返回外壳：遮罩透明度与内容缩放/位移跟随返回手势进度，
 * 取消回弹，提交后先收口再 [onDismiss]。无预测手势（legacy）时直接回调 [onDismiss]。
 *
 * 遮罩点击仍立即调用 [onDismiss]（保持既有交互），返回手势才走进度动画。
 */
@Composable
fun PredictiveBackDialogOverlay(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberPredictiveDismissState(enabled = true, onDismiss = onDismiss)
    val reduceMotion by rememberUpdatedState(LocalReduceMotion.current)
    val presence: () -> Float = {
        if (reduceMotion) 1f else dismissState.presence.coerceIn(0f, 1f)
    }
    val scrimInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = presence() }
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
            ) { onDismiss() },
        contentAlignment = contentAlignment,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                val p = presence()
                val scale = 0.88f + 0.12f * p
                scaleX = scale
                scaleY = scale
                translationY = (1f - p) * 32f
            },
        ) {
            content()
        }
    }
}
