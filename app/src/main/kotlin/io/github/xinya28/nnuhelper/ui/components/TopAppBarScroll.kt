package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.utils.overScrollVertical

/*
 * 直接搬自 KernelSU manager util/TopAppBarScroll.kt（me.weishu.kernelsu.ui.util），
 * 仅调整包名；用于 Miuix TopAppBar 下拉过滚展开。
 */

@Composable
fun rememberTopBarOverlap(listState: LazyListState, scrollBehavior: ScrollBehavior, hasList: Boolean = true) =
    remember(listState, scrollBehavior, hasList) {
        derivedStateOf {
            (hasList && listState.canScrollBackward) || scrollBehavior.state.overscrollOffset < -1f
        }
    }

@Composable
fun Modifier.overScrollTopAppBar(scrollBehavior: ScrollBehavior): Modifier {
    val state = scrollBehavior.state
    val onOffsetChanged: (Float) -> Unit = remember(state) { { state.overscrollOffset = it } }
    return overScrollVertical(onOffsetChanged = onOffsetChanged)
}
