package io.github.xinya28.Nh.ui.util

import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf

private object AlwaysActiveState : State<Boolean> {
    override val value: Boolean = true
}

/**
 * 当前页面（主导航 Pager 页 / 组件分段子页）是否处于可见活跃状态。
 * 下发的是稳定的 [State] 对象（身份不变），消费方请在协程/副作用或叶子节点读取 `.value`，
 * 避免页面切换时整页因为 CompositionLocal 变化而重组。
 */
val LocalScreenActive = staticCompositionLocalOf<State<Boolean>> { AlwaysActiveState }

/**
 * 主 Tab 根 backdrop 录制活跃态：页在 Pager 视口内可见即录制（停稳时仅当前页，
 * 拖动/切页动画期间滑动中的相邻两页各自录制自己独立的 backdrop）。
 * 与 [LocalScreenActive]（停稳页语义，驱动副作用/语义/滚动复位）分离。
 */
val LocalBackdropActive = staticCompositionLocalOf<State<Boolean>> { AlwaysActiveState }
