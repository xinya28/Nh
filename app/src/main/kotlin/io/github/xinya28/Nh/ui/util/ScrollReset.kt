package io.github.xinya28.Nh.ui.util

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import top.yukonga.miuix.kmp.basic.ScrollBehavior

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
 * 这里在失活时记下待复位标记，下次重新激活时在组合早期滚回顶部，避免保留上次浏览位置。
 */
@Composable
fun ResetScrollOnInactive(
    activeState: State<Boolean>,
    scrollBehavior: ScrollBehavior? = null,
    lazyListState: LazyListState? = null,
    scrollState: ScrollState? = null,
) {
    val pendingReset = remember { mutableStateOf(false) }
    LaunchedEffect(activeState) {
        snapshotFlow { activeState.value }.collect { active ->
            if (!active) {
                pendingReset.value = true
            } else if (pendingReset.value) {
                lazyListState?.scrollToItem(0)
                scrollState?.scrollTo(0)
                scrollBehavior?.resetToTop()
                pendingReset.value = false
            }
        }
    }
}
