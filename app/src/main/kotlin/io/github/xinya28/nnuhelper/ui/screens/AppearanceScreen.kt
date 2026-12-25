package io.github.xinya28.nnuhelper.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.ui.Appearance
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletDropdownPreference
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import io.github.xinya28.nnuhelper.ui.theme.StyledCard as Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import io.github.xinya28.nnuhelper.ui.components.StyleSectionTitle as SmallTitle
import top.yukonga.miuix.kmp.blur.layerBackdrop
import io.github.xinya28.nnuhelper.ui.components.StyleRadioButtonPreference as RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private fun appearanceSummary(appearance: Appearance): String = when (appearance) {
    Appearance.Light -> "始终使用浅色界面"
    Appearance.Dark -> "始终使用深色界面"
    Appearance.System -> "跟随系统深浅色设置"
    Appearance.Monet -> "跟随系统壁纸动态取色（Android 12+）"
}

/**
 * 「界面样式」二级页：照搬 millet ThemeSettingsScreenMiuix 的分组结构
 * （Scaffold + BlurredBar 顶栏 + LazyColumn + SmallTitle + Card 分组），
 * 内容为本应用的 2 套界面样式（Miuix / Material）与明暗模式。
 */
@Composable
fun AppearanceScreen(
    state: AppState,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else colorScheme.surface

    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    color = barColor,
                    title = "界面样式与外观",
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { scrollBehavior.state.collapsedFraction > 0f },
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = 28.dp,
                ),
                overscrollEffect = null,
            ) {
                item {
                    SmallTitle(
                        text = "外观模式",
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        Appearance.entries.forEach { option ->
                            RadioButtonPreference(
                                title = option.label,
                                summary = appearanceSummary(option),
                                selected = state.appearance == option,
                                startAction = {
                                    Icon(
                                        imageVector = AppSymbol.Theme,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                        tint = colorScheme.onBackground,
                                    )
                                },
                                onClick = { state.updateAppearance(option) },
                            )
                        }
                    }
                }

                item {
                    SmallTitle(text = "界面样式")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        UiStyle.entries.forEach { style ->
                            RadioButtonPreference(
                                title = style.label,
                                summary = style.summary,
                                selected = state.uiStyle == style,
                                startAction = {
                                    Icon(
                                        imageVector = if (style == UiStyle.Miuix) AppSymbol.Theme else AppSymbol.Info,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                        tint = colorScheme.onBackground,
                                    )
                                },
                                onClick = { state.setUiStyle(style) },
                            )
                        }
                    }
                }

                item {
                    SmallTitle(text = "说明")
                    StyledCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = "界面样式与明暗模式即时生效并自动保存。Miuix 样式 1:1 照搬 millet 外观；" +
                                    "Material 样式严格采用 Material 3：M3 顶栏、NavigationBar 底部导航、M3 卡片、Filled/Text 按钮、M3 列表项与开关、M3 字体与形状。",
                                fontSize = 14.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }
    }
}
