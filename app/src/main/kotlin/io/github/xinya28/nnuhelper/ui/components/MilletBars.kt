package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 旧组件兼容层（shim）：全部转调 XMillet 移植后的 ui/util/GlassBars.kt 与 ui/component/MiuixWidgets.kt，
 * 底层逻辑只有一套。新页面请直接使用 ui.util.MilletTopAppBar / ui.util.BarIconButton。
 */
@Composable
fun MilletTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    expandable: Boolean = true,
    largeTitle: String = title,
    subtitle: String = "",
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    defaultWindowInsetsPadding: Boolean = true,
    bottomContent: @Composable () -> Unit = {},
    bandless: Boolean = false,
    contentScrolledSignal: (() -> Boolean)? = null,
) {
    val scrollState = scrollBehavior?.state
    io.github.xinya28.nnuhelper.ui.util.MilletTopAppBar(
        title = title,
        modifier = modifier,
        color = color,
        expandable = expandable,
        largeTitle = largeTitle,
        subtitle = subtitle,
        navigationIcon = navigationIcon,
        actions = actions,
        scrollBehavior = scrollBehavior,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        bottomContent = bottomContent,
        bandless = bandless,
        contentScrolledSignal = {
            contentScrolledSignal?.invoke()
                ?: (scrollState != null && (scrollState.collapsedFraction > 0f || scrollState.overscrollOffset < -1f))
        },
    )
}

@Composable
fun MilletSmallTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    subtitle: String = "",
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    defaultWindowInsetsPadding: Boolean = true,
    contentScrolledSignal: () -> Boolean,
) = io.github.xinya28.nnuhelper.ui.util.MilletSmallTopAppBar(
    title = title,
    modifier = modifier,
    color = color,
    subtitle = subtitle,
    navigationIcon = navigationIcon,
    actions = actions,
    scrollBehavior = scrollBehavior,
    defaultWindowInsetsPadding = defaultWindowInsetsPadding,
    contentScrolledSignal = contentScrolledSignal,
)

@Composable
fun MilletBarIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) = io.github.xinya28.nnuhelper.ui.util.BarIconButton(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    tint = tint,
)

@Composable
fun StatusTagMiuix(
    label: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = MiuixTheme.colorScheme.primary.copy(alpha = 0.85f),
    contentColor: Color = MiuixTheme.colorScheme.onPrimary,
    fontSize: androidx.compose.ui.unit.TextUnit = 8.sp,
    paddingValues: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 1.dp),
    borderColor: Color? = null,
) = io.github.xinya28.nnuhelper.ui.component.StatusTagMiuix(
    label = label,
    modifier = modifier,
    backgroundColor = backgroundColor,
    contentColor = contentColor,
    fontSize = fontSize,
    paddingValues = paddingValues,
    borderColor = borderColor,
)
