package io.github.xinya28.Nh.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.SecureScreenWhenSettled
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 组件 Tab：顶栏 + 分段式分页（校园卡 / 宿舍电表 / 用水码）。
 *
 * - 顶栏与分段条由本页统一提供；[pickerOpen] 为 true 时隐藏，让电费页的选宿舍
 *   PickerScreen（自带 Scaffold 顶栏）铺满整屏。
 * - 防截屏由本页按外层 Pager 是否停稳统一控制，嵌入的子页不再各自切换 FLAG_SECURE。
 */
@Composable
fun ComponentsScreen(
    pagerState: PagerState,
    pagerPage: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    cardScrollBehavior: ScrollBehavior,
    electricScrollBehavior: ScrollBehavior,
    waterScrollBehavior: ScrollBehavior,
    bottomContentPadding: Dp,
    pickerOpen: Boolean,
    onPickerVisibilityChanged: (Boolean) -> Unit,
    onOpenCampusCard: () -> Unit,
) {
    SecureScreenWhenSettled(pagerState, pagerPage, enabled = true)

    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val fallbackTabBackdrop = rememberLayerBackdrop()
    val blurActive = backdrop != null
    val activeScrollBehavior = when (selected) {
        0 -> cardScrollBehavior
        1 -> electricScrollBehavior
        else -> waterScrollBehavior
    }
    val title = stringResource(R.string.main_components_title)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (!pickerOpen) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BlurredBar(backdrop = backdrop, blurActive = blurActive) {
                        MilletTopAppBar(
                            title = title,
                            largeTitle = title,
                            color = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface,
                            scrollBehavior = activeScrollBehavior,
                            contentScrolledSignal = { activeScrollBehavior.state.collapsedFraction > 0f },
                        )
                    }
                    GlassSegmentedTabRow(
                        tabs = listOf(
                            stringResource(R.string.main_component_card),
                            stringResource(R.string.main_component_electricity),
                            stringResource(R.string.main_component_water),
                        ),
                        selectedIndex = selected,
                        onSelect = onSelect,
                        backdrop = backdrop ?: fallbackTabBackdrop,
                        // 模糊开：玻璃轨道；模糊关：onSurface 半透明实心轨道。
                        surfaceAlpha = if (enableBlur) 1f else 0f,
                        trackColor = if (enableBlur) {
                            GlassSegmentedTabRowDefaults.restingTrackColor()
                        } else {
                            MiuixTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(top = 4.dp, bottom = 8.dp),
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            val contentTopPadding = padding.calculateTopPadding()
            when (selected) {
                0 -> CampusCardScreen(
                    scrollBehavior = cardScrollBehavior,
                    topContentPadding = contentTopPadding,
                    bottomContentPadding = bottomContentPadding,
                    pagerState = pagerState,
                    pagerPage = pagerPage,
                    embedded = true,
                )
                1 -> ElectricityScreen(
                    scrollBehavior = electricScrollBehavior,
                    topContentPadding = contentTopPadding,
                    bottomContentPadding = bottomContentPadding,
                    onPickerVisibilityChanged = onPickerVisibilityChanged,
                )
                else -> WaterCodeScreen(
                    onBack = {},
                    onOpenCampusCard = onOpenCampusCard,
                    embedded = true,
                    scrollBehavior = waterScrollBehavior,
                    topContentPadding = contentTopPadding,
                    bottomContentPadding = bottomContentPadding,
                )
            }
        }
    }
}
