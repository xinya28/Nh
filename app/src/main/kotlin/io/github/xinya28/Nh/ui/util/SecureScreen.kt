package io.github.xinya28.Nh.ui.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalView

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * 敏感页面（用水码、校园卡余额等）防截屏/录屏：进入页面加 FLAG_SECURE，离开时移除。
 */
@Composable
fun SecureScreen(enabled: Boolean = true) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        val window = view.context.findActivity()?.window
        if (enabled && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (enabled && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

/**
 * 判断 Pager 是否「稳定停在」指定页。
 * - 从别的页路过（滚动中）不视为停留，避免在动画帧里加减 FLAG_SECURE 触发窗口重排；
 * - 停在目标页时横向拖动/回弹间保持 true，直到滚动结束；
 * - 离开目标页动画期间仍保持 true（继续防截屏），停到别页后才变 false；
 * - pagerState 为 null 时恒为 true（非 Pager 场景保持原行为）。
 */
@Composable
fun rememberSettledOnPage(pagerState: PagerState?, page: Int): State<Boolean> {
    val settled = remember {
        mutableStateOf(if (pagerState == null) true else pagerState.currentPage == page)
    }
    LaunchedEffect(pagerState, page) {
        if (pagerState == null) {
            settled.value = true
            return@LaunchedEffect
        }
        snapshotFlow { pagerState.isScrollInProgress to pagerState.currentPage }
            .collect { (scrolling, currentPage) ->
                if (!scrolling) {
                    settled.value = currentPage == page
                }
            }
    }
    return settled
}

/**
 * 仅在 Pager 稳定停在目标页时才启用防截屏；非 Pager 场景立即生效。
 */
@Composable
fun SecureScreenWhenSettled(
    pagerState: PagerState?,
    page: Int,
    enabled: Boolean = true,
) {
    val active by rememberSettledOnPage(pagerState, page)
    SecureScreen(enabled && active)
}
