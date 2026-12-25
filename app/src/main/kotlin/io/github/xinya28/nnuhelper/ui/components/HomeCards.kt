package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 主页顶部状态大卡（照搬 millet StatusCardMiuix）的三种状态。 */
enum class HeroStatus { LoggedIn, LoggedOut, NotConfigured }

/**
 * 状态大卡：逐行照搬 millet screen/HomeScreenMiuix.kt 的 StatusCardMiuix：
 * 标题 22sp SemiBold、副标题 12sp + StatusTagMiuix 徽标、Spacer(28.dp)、
 * 左下模式文案 12sp Medium（padding 16/12）、右下 110dp 超出裁切的状态图标（offset 27/31）。
 */
@Composable
fun StatusHeroCard(
    status: HeroStatus,
    title: String,
    account: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val bg: Color
    val iconTint: Color
    val titleColor: Color
    val subColor: Color
    val tagBg: Color
    val tagContent: Color
    when (status) {
        HeroStatus.LoggedIn -> {
            bg = if (isDark) Color(0xFF1A3825) else Color(0xFFDFFAE4)
            iconTint = Color(0xFF36D167)
            titleColor = if (isDark) Color.White else Color(0xFF164A29)
            subColor = (if (isDark) Color(0xFFB8E8C5) else Color(0xFF164A29)).copy(alpha = 0.85f)
            tagBg = if (isDark) Color(0xFF315D3E) else Color(0xFFB8E8C5)
            tagContent = if (isDark) Color(0xFFB8E8C5) else Color(0xFF164A29)
        }
        HeroStatus.NotConfigured -> {
            bg = if (isDark) Color(0xFF3E2F1B) else Color(0xFFFFF0DB)
            iconTint = Color(0xFFF5A623)
            titleColor = if (isDark) Color.White else Color(0xFF7A4A00)
            subColor = (if (isDark) Color(0xFFFFD8A8) else Color(0xFF7A4A00)).copy(alpha = 0.85f)
            tagBg = if (isDark) Color(0xFF5C4321) else Color(0xFFFFDFA8)
            tagContent = if (isDark) Color(0xFFFFD8A8) else Color(0xFF7A4A00)
        }
        HeroStatus.LoggedOut -> {
            bg = scheme.surfaceContainer
            iconTint = scheme.onSurfaceVariantSummary.copy(alpha = 0.5f)
            titleColor = scheme.onSurface
            subColor = scheme.onSurfaceVariantSummary.copy(alpha = 0.85f)
            tagBg = scheme.surfaceContainerHigh
            tagContent = scheme.onSurfaceVariantSummary
        }
    }

    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StyledCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = bg,
            onClick = onClick,
        ) {
            Box {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(27.dp, 31.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    Icon(
                        modifier = Modifier.size(110.dp),
                        imageVector = if (status == HeroStatus.LoggedIn) AppSymbol.Check else AppSymbol.AuthCheck,
                        tint = iconTint,
                        contentDescription = null,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp, 12.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = subColor,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp, 14.dp),
                    contentAlignment = Alignment.TopStart,
                ) {
                    Column {
                        Text(
                            text = title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = account,
                                modifier = Modifier.weight(1f, fill = false),
                                fontSize = 12.sp,
                                color = subColor,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(6.dp))
                            StatusTagMiuix(
                                label = badge,
                                contentColor = tagContent,
                                backgroundColor = tagBg,
                            )
                        }
                        Spacer(Modifier.height(28.dp))
                    }
                }
            }
        }
    }
}

private fun Color.luminance(): Float =
    (0.2126f * red*red + 0.7152f * green*green + 0.0722f * blue*blue)

/** 两张并排小卡（照搬 millet DataSummaryCard：标题 14sp Medium、数值 26sp Bold、右上 16dp Next 箭头）。 */
@Composable
fun MiniStatCard(
    label: String,
    value: String,
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    StyledCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariantSummary,
                )
                Text(
                    text = value,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = summary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariantSummary,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = AppSymbol.Arrow,
                contentDescription = null,
                modifier = Modifier.align(Alignment.TopEnd).size(16.dp),
                tint = scheme.onSurfaceVariantActions,
            )
        }
    }
}

/** 信息分组卡（millet SystemInfoCard：圆角卡片 + 16dp 内边距）。 */
@Composable
fun InfoGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    StyledCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            content = content,
        )
    }
}

/** 单行信息（millet InfoTextRow：左 24dp 图标 + 标题 headline1 Medium + 内容 body2）。 */
@Composable
fun InfoRow(
    icon: ImageVector,
    title: String,
    value: String,
    bottomPadding: Dp = 24.dp,
) {
    val scheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = bottomPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            modifier = Modifier.padding(end = 12.dp).size(24.dp),
            tint = scheme.onSurface,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
            )
            Text(
                text = value,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = scheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 2.dp),
                maxLines = 2,
            )
        }
    }
}
