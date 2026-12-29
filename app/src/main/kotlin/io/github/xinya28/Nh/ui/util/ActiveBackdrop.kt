package io.github.xinya28.Nh.ui.util

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop

/**
 * 按活跃状态挂载根层 backdrop 录制的容器：
 * 把 [activeState] 的读取收窄在本组件内部，切 Tab / 子页停稳只重组这个薄壳，
 * 不会让整页内容（LazyColumn、顶栏回调等）跟着重组。
 *
 * [activeState] 为 null 表示非主 Tab 独立页上下文，只要存在 [backdrop] 就始终录制。
 * 主 Tab 页传入的 [LocalBackdropActive] 在该页位于 Pager 视口内时保持 true，
 * 切页动画/手势拖动期间滑动中的两侧页面各自录制自己独立的 backdrop（不能共用同一
 * LayerBackdrop，否则节点挂卸载会互相清空录制坐标）；停稳页语义的 [LocalScreenActive]
 * 仍驱动副作用/语义/滚动复位。
 */
@Composable
fun ActiveBackdropHost(
    backdrop: LayerBackdrop?,
    activeState: State<Boolean>?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val active = activeState?.value ?: true
    Box(
        modifier = if (backdrop != null && active) {
            modifier.then(Modifier.layerBackdrop(backdrop))
        } else {
            modifier
        },
        content = content,
    )
}
