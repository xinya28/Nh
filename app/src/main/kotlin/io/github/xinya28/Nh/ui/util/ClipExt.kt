package io.github.xinya28.Nh.ui.util

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect

/**
 * 只在水平方向裁剪到自身边界，垂直方向放行绘制内容。
 *
 * 用于分栏容器等需要阻止横向转场溢出、但又不能裁掉顶栏模糊向下 overhang 渐隐尾部的场景。
 * Compose 的 drawWithContent 在不加裁剪时允许内容绘制到 layout 边界之外，因此这里仅钳制左右边界。
 */
fun Modifier.clipHorizontallyToBounds(): Modifier = drawWithContent {
    clipRect(
        left = 0f,
        right = size.width,
        top = -4096f,
        bottom = size.height + 4096f,
    ) {
        this@drawWithContent.drawContent()
    }
}
