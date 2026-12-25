package io.github.xinya28.nnuhelper.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme as m3DarkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme as m3LightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Material 样式（Material 3）专用主题基础：
 * - 配色直接采用 Compose Material 3 基线 scheme（紫/青），莫奈外观时使用 Android 12+ 动态取色；
 * - 排版使用 M3 默认 type scale（Roboto）；
 * - 形状使用 M3 标准圆角档位（4 / 8 / 12 / 16 / 28dp）。
 *
 * 只在 UiStyle.Material 时由 CampusHelperTheme 包裹；Miuix 样式不经过此层。
 */
@Composable
fun Material3StyleHost(
    material: Boolean,
    dark: Boolean,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // 始终无条件包裹 MaterialTheme（Miuix 样式下其颜色不会被 Miuix 组件使用），
    // 保证切换样式时内容子树组合位置不变，不会丢失页面/滚动状态。
    val scheme = remember(material, dark, dynamicColor) {
        if (material && dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            materialColorScheme(dark)
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTypography,
        shapes = MaterialShapes,
        content = content,
    )
}

/** M3 基线配色（与 androidx.compose.material3.lightColorScheme()/darkColorScheme() 一致）。 */
fun materialColorScheme(dark: Boolean): ColorScheme =
    if (dark) m3DarkColorScheme() else m3LightColorScheme()

private val MaterialTypography = Typography()

private val MaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** 当前组合环境是否处于 Material 样式。 */
val isMaterialStyle: Boolean
    @Composable get() = LocalUiStyle.current.style == UiStyle.Material
