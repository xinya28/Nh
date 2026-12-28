package io.github.xinya28.Nh.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.zIndex
import io.github.xinya28.Nh.ui.util.LocalScreenActive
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
    onOpenLogin: () -> Unit,
) {
    SecureScreenWhenSettled(pagerState, pagerPage, enabled = true)

    val hostActiveState = LocalScreenActive.current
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
            // 三个分段子页常驻组合：把切换分段时的整页组合/测量挪出首帧，
            // 非当前分段透明度置 0、清空语义并吞掉指针事件，且通过 LocalScreenActive 停掉加载/轮询。
            val cardActive = remember(hostActiveState, selected) { derivedStateOf { hostActiveState.value && selected == 0 } }
            val electricActive = remember(hostActiveState, selected) { derivedStateOf { hostActiveState.value && selected == 1 } }
            val waterActive = remember(hostActiveState, selected) { derivedStateOf { hostActiveState.value && selected == 2 } }
            SegmentHost(activeState = cardActive, front = selected == 0) {
                CampusCardScreen(
                    scrollBehavior = cardScrollBehavior,
                    topContentPadding = contentTopPadding,
                    bottomContentPadding = bottomContentPadding,
                    pagerState = pagerState,
                    pagerPage = pagerPage,
                    embedded = true,
                    onOpenLogin = onOpenLogin,
                )
            }
            SegmentHost(activeState = electricActive, front = selected == 1) {
                ElectricityScreen(
                    scrollBehavior = electricScrollBehavior,
                    topContentPadding = contentTopPadding,
                    bottomContentPadding = bottomContentPadding,
                    onPickerVisibilityChanged = onPickerVisibilityChanged,
                )
            }
            SegmentHost(activeState = waterActive, front = selected == 2) {
                WaterCodeScreen(
                    onBack = {},
                    onOpenLogin = onOpenLogin,
                    embedded = true,
                    scrollBehavior = waterScrollBehavior,
                    topContentPadding = contentTopPadding,
                    bottomContentPadding = bottomContentPadding,
                )
            }
        }
    }
}

@Composable
private fun SegmentHost(
    activeState: State<Boolean>,
    front: Boolean,
    content: @Composable () -> Unit,
) {
    val active = activeState.value
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (front) 1f else 0f)
            .graphicsLayer { alpha = if (active) 1f else 0f }
            .then(if (active) Modifier else Modifier.clearAndSetSemantics { invisibleToUser() })
            .then(
                if (active) Modifier
                else Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                },
            ),
    ) {
        CompositionLocalProvider(LocalScreenActive provides activeState) {
            content()
        }
    }
}
