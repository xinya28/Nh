package io.github.xinya28.nnuhelper.ui.components

import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import io.github.xinya28.nnuhelper.ui.theme.isMaterialStyle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.xinya28.nnuhelper.ui.components.StyleSectionTitle as SmallTitle

/**
 * Miuix 标准偏好分组：SmallTitle 分组标题 + 单张 Card 容器。
 * 组间留白由 SmallTitle 自身内边距提供，组内所有偏好行统一使用 Miuix Preference。
 */
@Composable
fun MiuixSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 照搬 millet SettingsScreenMiuix：SmallTitle(top 6dp) + Card(horizontal 12dp, bottom 12dp)
    Column(modifier = modifier.fillMaxWidth()) {
        if (isMaterialStyle) {
            SmallTitle(title)
        } else {
            SmallTitle(title, modifier = Modifier.padding(top = 6.dp))
        }
        StyledCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 12.dp),
            content = content,
        )
    }
}

/** 不带标题的单张偏好卡片（用于紧邻上一分组的补充项）。 */
@Composable
fun MiuixSettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    StyledCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        content = content,
    )
}
