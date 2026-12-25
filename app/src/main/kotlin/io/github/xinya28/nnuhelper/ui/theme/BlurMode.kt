package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.runtime.compositionLocalOf

/**
 * 背景模糊统一档位（照搬 millet theme/BlurMode.kt）。
 * 全应用所有 blur / backdrop / glass 通过 [LocalBlurMode] 及其派生开关决定是否绘制模糊。
 */
enum class BlurMode(val preferenceIndex: Int) {
    /** 关闭：所有模糊回退为不透明或半透明纯色背景。 */
    Off(0),

    /** 高斯模糊：整块均匀毛玻璃（textureBlur）。 */
    Gaussian(1),

    /** 渐进模糊：顶栏走边缘渐隐渐进模糊，其余保持均匀毛玻璃。 */
    Progressive(2);

    /** 是否绘制任何模糊。 */
    val enabled: Boolean
        get() = this != Off

    /** 是否允许使用渐进式模糊。 */
    val progressive: Boolean
        get() = this == Progressive

    companion object {
        fun fromPreferenceIndex(index: Int): BlurMode = when (index) {
            0 -> Off
            2 -> Progressive
            else -> Gaussian
        }
    }
}

/** 当前生效的模糊档位；默认渐进，与 millet 默认一致。 */
val LocalBlurMode = compositionLocalOf { BlurMode.Progressive }

/** 是否启用背景模糊（默认 true）。 */
val LocalEnableBlur = compositionLocalOf { true }

/** 是否启用渐进式模糊（默认 true）。 */
val LocalEnableProgressiveBlur = compositionLocalOf { true }
