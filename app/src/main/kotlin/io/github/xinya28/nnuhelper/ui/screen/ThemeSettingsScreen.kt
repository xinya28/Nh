package io.github.xinya28.nnuhelper.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.xinya28.nnuhelper.ui.component.MilletDropdownPreference
import io.github.xinya28.nnuhelper.ui.component.MiuixColorPickerSheet
import io.github.xinya28.nnuhelper.ui.navigation.BackAnimationMode
import io.github.xinya28.nnuhelper.ui.navigation.BackExitDirection
import io.github.xinya28.nnuhelper.ui.theme.BlurMode
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.PopupMaterial
import io.github.xinya28.nnuhelper.ui.theme.UiThemeState
import io.github.xinya28.nnuhelper.ui.theme.supportsPredictiveBack
import io.github.xinya28.nnuhelper.ui.util.BarIconButton
import io.github.xinya28.nnuhelper.ui.util.BlurredBar
import io.github.xinya28.nnuhelper.ui.util.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.util.rememberBlurBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Background
import top.yukonga.miuix.kmp.icon.symbol.BottomSplitScreen1
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.FlipRight
import top.yukonga.miuix.kmp.icon.symbol.Hd
import top.yukonga.miuix.kmp.icon.symbol.MoreCircle
import top.yukonga.miuix.kmp.icon.symbol.NoSunProtectionNeeded
import top.yukonga.miuix.kmp.icon.symbol.Reset
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.SlowMotion
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.ThemeCategories
import top.yukonga.miuix.kmp.icon.symbol.Wallpaper
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 主题设置页（移植自 XMillet ThemeSettingsScreenMiuix，移除墓碑统计 / 桌面图标等模块专有项）。
 * 底栏样式三档、宽屏侧栏、背景模糊三档、弹出菜单材质、取色定制、强调色预设 + HSV 色盘、
 * PaletteStyle / ColorSpec、深色模式、AMOLED 纯黑、预测性返回、横移返回、返回动画三档与退出方向。
 */
@Composable
fun ThemeSettingsScreen(
    themeState: UiThemeState,
    onBack: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val scope = rememberCoroutineScope()
    val pageListState = rememberLazyListState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface

    val wideRailActive = themeState.enableWideScreenRail &&
        LocalConfiguration.current.screenWidthDp >= 600

    val currentSeedColor = when (themeState.keyColor and 0xFFFFFF) {
        0 -> colorScheme.primary
        else -> Color(themeState.keyColor or 0xFF000000.toInt())
    }
    var showColorPicker by remember { mutableStateOf(false) }

    val paletteStyles = ThemePaletteStyle.entries
    val paletteLabels = listOf("Tonal Spot", "Neutral", "Vibrant", "Expressive", "Rainbow", "Fruit Salad", "Monochrome", "Fidelity", "Content", "CMF")
    val colorSpecs = ThemeColorSpec.entries
    val colorSpecLabels = listOf("Material Spec 2021", "Material Spec 2025")

    val darkModeLabels = listOf("跟随系统", "浅色", "深色")

    val backAnimationModes = BackAnimationMode.entries
    val backAnimationLabels = listOf("Miuix 默认", "无动画", "缩放")
    val backExitDirections = BackExitDirection.entries
    val backExitDirectionLabels = listOf("跟随手势", "向右退出", "向左退出")

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "主题设置",
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { pageListState.canScrollBackward },
                    navigationIcon = {
                        BarIconButton(onClick = onBack) {
                            val layoutDirection = LocalLayoutDirection.current
                            Icon(
                                modifier = Modifier
                                    .size(28.dp)
                                    .graphicsLayer {
                                        if (layoutDirection == LayoutDirection.Rtl) scaleX = -1f
                                    },
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Back),
                                contentDescription = "返回",
                                tint = colorScheme.onBackground,
                            )
                        }
                    },
                )
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(modifier = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier) {
            LazyColumn(
                state = pageListState,
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item {
                    SmallTitle(text = "导航栏与外观", modifier = Modifier.padding(top = 6.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        MilletDropdownPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.BottomSplitScreen1),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "悬浮底栏样式",
                            summary = if (wideRailActive) "当前为宽屏侧栏模式，底栏不参与渲染" else "经典底栏 / Miuix 玻璃 / iOS 液态玻璃",
                            items = listOf("关闭", "Miuix 玻璃", "iOS 液态玻璃"),
                            selectedIndex = themeState.floatingBottomBarStyle,
                            onSelectedIndexChange = { themeState.updateFloatingBottomBarStyle(it) },
                            enabled = !wideRailActive,
                        )

                        SwitchPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Sidebar),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "宽屏使用侧栏",
                            summary = "平板或横屏手机（宽度 ≥ 600dp）用左侧导航栏替代底栏",
                            checked = themeState.enableWideScreenRail,
                            onCheckedChange = { themeState.setWideScreenRail(it) },
                        )

                        MilletDropdownPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Wallpaper),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "背景模糊",
                            summary = "关闭 / 高斯模糊 / 渐进式模糊",
                            items = listOf("关闭", "高斯模糊", "渐进式模糊"),
                            selectedIndex = themeState.blurMode.preferenceIndex,
                            onSelectedIndexChange = { idx ->
                                themeState.updateBlurMode(BlurMode.fromPreferenceIndex(idx))
                            },
                        )

                        MilletDropdownPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.MoreCircle),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "弹出菜单材质",
                            summary = "玻璃菜单从按钮变形展开，纯色菜单为经典面板",
                            items = listOf("玻璃", "纯色"),
                            selectedIndex = themeState.popupMaterial.preferenceIndex,
                            onSelectedIndexChange = { idx ->
                                val pending = PopupMaterial.fromPreferenceIndex(idx)
                                scope.launch {
                                    delay(420)
                                    themeState.updatePopupMaterial(pending)
                                }
                            },
                        )
                    }

                    SmallTitle(text = "颜色与深色模式")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        MilletDropdownPreference(
                            title = "深色模式",
                            summary = "跟随系统 / 始终浅色 / 始终深色",
                            items = darkModeLabels,
                            selectedIndex = themeState.darkMode.coerceIn(0, 2),
                            onSelectedIndexChange = { themeState.updateDarkMode(it) },
                        )

                        SwitchPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Theme),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "取色定制",
                            summary = "开启后可使用壁纸取色、预设强调色 / 自定义强调色与 AMOLED 纯黑",
                            checked = themeState.colorCustomizationEnabled,
                            onCheckedChange = { themeState.updateColorCustomization(it) },
                        )

                        AnimatedVisibility(
                            visible = themeState.colorCustomizationEnabled,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Column {
                                SwitchPreference(
                                    startAction = {
                                        Icon(
                                            painter = rememberSymbolPainter(MiuixIcons.Symbol.NoSunProtectionNeeded),
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                            tint = colorScheme.onBackground,
                                        )
                                    },
                                    title = "AMOLED 纯黑",
                                    summary = "深色模式下将页面底色压到纯黑",
                                    checked = themeState.amoledBlack,
                                    onCheckedChange = { themeState.updateAmoledBlack(it) },
                                )

                                SwitchPreference(
                                    startAction = {
                                        Icon(
                                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Album1),
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                            tint = colorScheme.onBackground,
                                        )
                                    },
                                    title = "动态取色",
                                    summary = "从系统壁纸取色；关闭时使用上次手动选择的强调色",
                                    checked = themeState.dynamicColor,
                                    onCheckedChange = { themeState.setDynamicColor(it) },
                                )

                                MilletDropdownPreference(
                                    startAction = {
                                        Icon(
                                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Hd),
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                            tint = colorScheme.onBackground,
                                        )
                                    },
                                    title = "调色板风格",
                                    items = paletteLabels,
                                    selectedIndex = paletteStyles.indexOf(themeState.paletteStyle).coerceAtLeast(0),
                                    onSelectedIndexChange = { idx ->
                                        themeState.updatePaletteStyle(
                                            paletteStyles.getOrElse(idx) { ThemePaletteStyle.TonalSpot }
                                        )
                                    },
                                )

                                MilletDropdownPreference(
                                    startAction = {
                                        Icon(
                                            painter = rememberSymbolPainter(MiuixIcons.Symbol.ThemeCategories),
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                            tint = colorScheme.onBackground,
                                        )
                                    },
                                    title = "色彩规范",
                                    items = colorSpecLabels,
                                    selectedIndex = colorSpecs.indexOf(themeState.colorSpec).coerceAtLeast(0),
                                    onSelectedIndexChange = { idx ->
                                        themeState.updateColorSpec(
                                            colorSpecs.getOrElse(idx) { ThemeColorSpec.Spec2021 }
                                        )
                                    },
                                )

                                if (!themeState.dynamicColor) {
                                    Spacer(Modifier.height(4.dp))
                                    ArrowPreference(
                                        startAction = {
                                            Icon(
                                                painter = rememberSymbolPainter(MiuixIcons.Symbol.Background),
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                                tint = colorScheme.onBackground,
                                            )
                                        },
                                        title = "强调色",
                                        summary = "从 16 种预设色或 HSV 色盘中选择",
                                        onClick = { showColorPicker = true },
                                    )
                                }
                            }
                        }
                    }

                    SmallTitle(text = "返回与手势")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        if (supportsPredictiveBack) {
                            SwitchPreference(
                                startAction = {
                                    Icon(
                                        painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                        tint = colorScheme.onBackground,
                                    )
                                },
                                title = "预测性返回",
                                summary = "Android 14+ 支持返回手势实时预览",
                                checked = themeState.enablePredictiveBack,
                                onCheckedChange = { enabled ->
                                    themeState.updateEnablePredictiveBack(enabled)
                                    // 返回通道的位值只在窗口创建时读取，需要重建 Activity 才生效。
                                    (context.applicationContext as? android.app.Application)?.let { app ->
                                        io.github.xinya28.nnuhelper.ui.util.PredictiveBackController
                                            .applyPredictiveBackEnabled(app, enabled)
                                        (context as? android.app.Activity)?.recreate()
                                    }
                                },
                            )
                        }

                        SwitchPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Reset),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "横移返回手势",
                            summary = "在二级页面从左边缘滑动返回",
                            checked = themeState.enableSwipeBack,
                            onCheckedChange = { themeState.updateEnableSwipeBack(it) },
                        )

                        MilletDropdownPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.SlowMotion),
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = colorScheme.onBackground,
                                )
                            },
                            title = "返回动画",
                            summary = "Miuix 默认 / 无动画 / 缩放",
                            items = backAnimationLabels,
                            selectedIndex = backAnimationModes.indexOf(themeState.backAnimation).coerceAtLeast(0),
                            onSelectedIndexChange = { idx ->
                                themeState.updateBackAnimation(
                                    backAnimationModes.getOrElse(idx) { BackAnimationMode.Miuix }
                                )
                            },
                        )

                        if (themeState.backAnimation == BackAnimationMode.Scale) {
                            MilletDropdownPreference(
                                startAction = {
                                    Icon(
                                        painter = rememberSymbolPainter(MiuixIcons.Symbol.FlipRight),
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                        tint = colorScheme.onBackground,
                                    )
                                },
                                title = "退出方向",
                                summary = "缩放动画在返回时的退出方向",
                                items = backExitDirectionLabels,
                                selectedIndex = backExitDirections
                                    .indexOf(themeState.backExitDirection)
                                    .coerceAtLeast(0),
                                onSelectedIndexChange = { idx ->
                                    themeState.updateBackExitDirection(
                                        backExitDirections.getOrElse(idx) { BackExitDirection.FollowGesture }
                                    )
                                },
                            )
                        }
                    }

                    Spacer(
                        Modifier.height(
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
                                24.dp
                        )
                    )
                }
            }
        }
    }

    MiuixColorPickerSheet(
        show = showColorPicker,
        initialColor = currentSeedColor,
        onDismiss = { showColorPicker = false },
        onConfirm = { argb ->
            themeState.updateKeyColor(argb)
            showColorPicker = false
        },
    )
}
