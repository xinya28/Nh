package io.github.xinya28.Nh.ui.screen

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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.component.MiuixColorPickerSheet
import io.github.xinya28.Nh.ui.navigation.BackAnimationMode
import io.github.xinya28.Nh.ui.navigation.BackExitDirection
import io.github.xinya28.Nh.ui.theme.BlurMode
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.theme.PopupMaterial
import io.github.xinya28.Nh.ui.theme.UiThemeState
import io.github.xinya28.Nh.ui.theme.supportsPredictiveBack
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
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

    val currentSeedColor = when (themeState.keyColor and 0xFFFFFF) {
        0 -> colorScheme.primary
        else -> Color(themeState.keyColor or 0xFF000000.toInt())
    }
    var showColorPicker by remember { mutableStateOf(false) }

    val paletteStyles = ThemePaletteStyle.entries
    val paletteLabels = listOf("Tonal Spot", "Neutral", "Vibrant", "Expressive", "Rainbow", "Fruit Salad", "Monochrome", "Fidelity", "Content", "CMF")
    val colorSpecs = ThemeColorSpec.entries
    val colorSpecLabels = listOf("Material Spec 2021", "Material Spec 2025")

    val darkModeLabels = listOf(
        stringResource(R.string.theme_dark_mode_follow_system),
        stringResource(R.string.theme_dark_mode_light),
        stringResource(R.string.theme_dark_mode_dark),
    )

    val backAnimationModes = BackAnimationMode.entries
    val backAnimationLabels = listOf(
        stringResource(R.string.theme_back_animation_miuix),
        stringResource(R.string.theme_back_animation_none),
        stringResource(R.string.theme_back_animation_scale),
    )
    val backExitDirections = BackExitDirection.entries
    val backExitDirectionLabels = listOf(
        stringResource(R.string.theme_back_exit_direction_follow_gesture),
        stringResource(R.string.theme_back_exit_direction_right),
        stringResource(R.string.theme_back_exit_direction_left),
    )

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = stringResource(R.string.theme_title),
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
                                contentDescription = stringResource(R.string.theme_back),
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
                    SmallTitle(text = stringResource(R.string.theme_nav_and_appearance), modifier = Modifier.padding(top = 6.dp))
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
                            title = stringResource(R.string.theme_floating_bar_style_title),
                            summary = stringResource(R.string.theme_floating_bar_style_summary),
                            items = listOf(
                                stringResource(R.string.theme_floating_bar_style_off),
                                stringResource(R.string.theme_floating_bar_style_miuix),
                                stringResource(R.string.theme_floating_bar_style_ios),
                            ),
                            selectedIndex = themeState.floatingBottomBarStyle,
                            onSelectedIndexChange = { themeState.updateFloatingBottomBarStyle(it) },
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
                            title = stringResource(R.string.theme_blur_title),
                            summary = stringResource(R.string.theme_blur_summary),
                            items = listOf(
                                stringResource(R.string.theme_blur_off),
                                stringResource(R.string.theme_blur_gaussian),
                                stringResource(R.string.theme_blur_progressive),
                            ),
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
                            title = stringResource(R.string.theme_popup_material_title),
                            summary = stringResource(R.string.theme_popup_material_summary),
                            items = listOf(
                                stringResource(R.string.theme_popup_material_glass),
                                stringResource(R.string.theme_popup_material_solid),
                            ),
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

                    SmallTitle(text = stringResource(R.string.theme_section_color_dark))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        MilletDropdownPreference(
                            title = stringResource(R.string.theme_dark_mode_title),
                            summary = stringResource(R.string.theme_dark_mode_summary),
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
                            title = stringResource(R.string.theme_color_customization_title),
                            summary = stringResource(R.string.theme_color_customization_summary),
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
                                    title = stringResource(R.string.theme_amoled_title),
                                    summary = stringResource(R.string.theme_amoled_summary),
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
                                    title = stringResource(R.string.theme_dynamic_color_title),
                                    summary = stringResource(R.string.theme_dynamic_color_summary),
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
                                    title = stringResource(R.string.theme_palette_style_title),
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
                                    title = stringResource(R.string.theme_color_spec_title),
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
                                        title = stringResource(R.string.theme_accent_color_title),
                                        summary = stringResource(R.string.theme_accent_color_summary),
                                        onClick = { showColorPicker = true },
                                    )
                                }
                            }
                        }
                    }

                    SmallTitle(text = stringResource(R.string.theme_section_back_gestures))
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
                                title = stringResource(R.string.theme_predictive_back_title),
                                summary = stringResource(R.string.theme_predictive_back_summary),
                                checked = themeState.enablePredictiveBack,
                                onCheckedChange = { enabled ->
                                    themeState.updateEnablePredictiveBack(enabled)
                                    // 返回通道的位值只在窗口创建时读取，需要重建 Activity 才生效。
                                    (context.applicationContext as? android.app.Application)?.let { app ->
                                        io.github.xinya28.Nh.ui.util.PredictiveBackController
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
                            title = stringResource(R.string.theme_swipe_back_title),
                            summary = stringResource(R.string.theme_swipe_back_summary),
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
                            title = stringResource(R.string.theme_back_animation_title),
                            summary = stringResource(R.string.theme_back_animation_summary),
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
                                title = stringResource(R.string.theme_back_exit_direction_title),
                                summary = stringResource(R.string.theme_back_exit_direction_summary),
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
