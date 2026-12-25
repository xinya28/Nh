package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 样式化顶栏：两套样式均为 surface 实色（Miuix 白/黑，Material surface）。 */
@Composable
fun StyledTopAppBar(
    title: String,
    scrollBehavior: ScrollBehavior? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val scheme = MiuixTheme.colorScheme
    TopAppBar(
        title = title,
        scrollBehavior = scrollBehavior,
        color = scheme.surface,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

/** 样式化底部导航：surface 实色条。 */
@Composable
fun StyledNavigationBar(
    content: @Composable RowScope.() -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    NavigationBar(color = scheme.surface, content = content)
}
