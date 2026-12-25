package io.github.xinya28.nnuhelper.ui.screens

import androidx.compose.runtime.Composable
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.ui.screen.ThemeSettingsScreen

/** 「主题设置」二级页入口：内容完全交由 XMillet 同款 ThemeSettingsScreen，由 UiThemeState 驱动。 */
@Composable
fun AppearanceScreen(
    state: AppState,
    onBack: () -> Unit,
) {
    ThemeSettingsScreen(themeState = state.themeState, onBack = onBack)
}
