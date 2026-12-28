package io.github.xinya28.Nh.feature.card

import androidx.compose.ui.graphics.ImageBitmap

/**
 * 最近一次校园码二维码位图的内存缓存（仅 1 张）。
 * 二维码内容属于敏感付款码：只保存在内存，不写入文件、不打印日志。
 * 页面因 Pager 切换被销毁重建时可直接复用，避免每次经过都重新做 zxing 编码与纹理上传。
 */
internal object CardQrBitmapCache {
    private data class Entry(
        val code: String,
        val size: Int,
        val bitmap: ImageBitmap,
    )

    private var entry: Entry? = null

    @Synchronized
    fun get(code: String, size: Int): ImageBitmap? {
        val e = entry ?: return null
        return if (e.code == code && e.size == size) e.bitmap else null
    }

    @Synchronized
    fun put(code: String, size: Int, bitmap: ImageBitmap) {
        entry = Entry(code, size, bitmap)
    }

    @Synchronized
    fun clear() {
        entry = null
    }
}
