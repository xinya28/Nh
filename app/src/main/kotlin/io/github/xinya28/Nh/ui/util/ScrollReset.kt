package io.github.xinya28.Nh.ui.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.basic.ScrollBehavior

/**
 * 组件分类列表 ↔ 二级页转场进度（0 = 分类列表，1 = 二级页）。
 *
 * 由 ComponentsScreen 下发，供二级页内的 [ResetScrollOnInactive] 等待退场动画完成后再复位滚动，
 * 避免返回过渡过程中页面内容突然跳回顶部；不在组件转场容器内时为 null，回退到旧行为。
 */
val LocalComponentReveal = staticCompositionLocalOf<Animatable<Float, AnimationVector1D>?> { null }

/** 将 Miuix 顶栏滚动行为恢复到展开的初始位置。 */
fun ScrollBehavior.resetToTop() {
    state.overscrollOffset = 0f
    state.contentOffset = 0f
    state.heightOffset = 0f
}

/**
 * 组件二级页退到分类列表（或组件 Tab 失活）后，下次重新进入时把页面滚动位置与顶栏折叠状态复位。
 *
 * 组件子页访问后会常驻组合以保留转场顺滑，内部的 LazyListState / ScrollState 会随之保留；
 * 这里在失活时记下待复位标记：若位于组件转场容器内（[LocalComponentReveal] 非空），
 * 等退场动画完成、页面透明隐藏后再复位，避免返回过渡中内容突兀跳回顶部；
 * 若在复位完成前重新激活（或不在转场容器内），则在重新激活时立即复位，保证从顶部开始。
 */
@Composable
fun ResetScrollOnInactive(
    activeState: State<Boolean>,
    scrollBehavior: ScrollBehavior? = null,
    lazyListState: LazyListState? = null,
    scrollState: ScrollState? = null,
) {
    val reveal = LocalComponentReveal.current
    val pendingReset = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val resetJob = remember { mutableStateOf<Job?>(null) }

    suspend fun resetToTopNow() {
        lazyListState?.scrollToItem(0)
        scrollState?.scrollTo(0)
        scrollBehavior?.resetToTop()
        pendingReset.value = false
    }

    LaunchedEffect(activeState, reveal) {
        snapshotFlow { activeState.value }.collect { active ->
            if (!active) {
                pendingReset.value = true
                resetJob.value?.cancel()
                resetJob.value = scope.launch {
                    if (reveal != null) {
                        // 等退场动画（reveal → 0）结束再复位：此时二级页已透明隐藏，不会看到跳动。
                        // 若失活来自切走主 Tab（reveal 保持 1 不再变化），最多等待超时后复位，
                        // 保证下次进入前滚动位置已就绪。
                        withTimeoutOrNull(1200) {
                            snapshotFlow { reveal.value to reveal.isRunning }
                                .first { (value, running) -> !running && value <= 0.01f }
                        }
                    }
                    if (!activeState.value) resetToTopNow()
                }
            } else {
                resetJob.value?.cancel()
                resetJob.value = null
                if (pendingReset.value) resetToTopNow()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { resetJob.value?.cancel() }
    }
}
