package io.github.xinya28.Nh.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.isDynamicColor
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/** 主页顶部状态大卡（照搬 millet StatusCardMiuix）的三种状态。 */
enum class HeroStatus { LoggedIn, LoggedOut, Expired, NotConfigured }

/**
 * 状态大卡：逐行照搬 millet screen/HomeScreenMiuix.kt 的 StatusCardMiuix：
 * 标题 22sp SemiBold、副标题 12sp + StatusTagMiuix 徽标、Spacer(28.dp)、
 * 左下模式文案 12sp Medium、右下 110dp 超出裁切的状态图标
 * （BottomEnd + offset 27/31，由 Card 圆角裁剪），仅副标题右侧预留 100dp 避让图标。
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
    val isDark = isInDarkTheme()
    val bg: Color
    val iconTint: Color
    val titleColor: Color
    val subColor: Color
    val tagBg: Color
    val tagContent: Color
    when (status) {
        HeroStatus.LoggedIn -> if (isDynamicColor) {
            bg = colorScheme.secondaryContainerVariant
            iconTint = colorScheme.primary.copy(alpha = 0.8f)
            titleColor = colorScheme.onSecondaryContainerVariant
            subColor = colorScheme.onSecondaryContainerVariant.copy(alpha = 0.85f)
            tagBg = colorScheme.primary
            tagContent = colorScheme.onPrimary
        } else {
            bg = if (isDark) Color(0xFF1A3825) else Color(0xFFDFFAE4)
            iconTint = Color(0xFF36D167)
            titleColor = if (isDark) Color.White else Color(0xFF164A29)
            subColor = (if (isDark) Color(0xFFB8E8C5) else Color(0xFF164A29)).copy(alpha = 0.85f)
            tagBg = if (isDark) Color(0xFF315D3E) else Color(0xFFB8E8C5)
            tagContent = if (isDark) Color(0xFFB8E8C5) else Color(0xFF164A29)
        }
        HeroStatus.Expired -> {
            bg = if (isDark) Color(0xFF3E2F1B) else Color(0xFFFFF0DB)
            iconTint = Color(0xFFF5A623)
            titleColor = if (isDark) Color.White else Color(0xFF7A4A00)
            subColor = (if (isDark) Color(0xFFFFD8A8) else Color(0xFF7A4A00)).copy(alpha = 0.85f)
            tagBg = if (isDark) Color(0xFF5C4321) else Color(0xFFFFDFA8)
            tagContent = if (isDark) Color(0xFFFFD8A8) else Color(0xFF7A4A00)
        }
        HeroStatus.LoggedOut, HeroStatus.NotConfigured -> if (isDynamicColor) {
            bg = colorScheme.errorContainer
            iconTint = colorScheme.error.copy(alpha = 0.85f)
            titleColor = colorScheme.onErrorContainer
            subColor = colorScheme.onErrorContainer.copy(alpha = 0.85f)
            tagBg = colorScheme.errorContainer
            tagContent = colorScheme.onErrorContainer
        } else {
            bg = if (isDark) Color(0xFF310808) else Color(0xFFF8E2E2)
            iconTint = Color(0xFFF72727)
            titleColor = if (isDark) Color.White else Color(0xFFBA1A1A)
            subColor = (if (isDark) Color(0xFFFFB4AB) else Color(0xFFBA1A1A)).copy(alpha = 0.85f)
            tagBg = if (isDark) Color(0xFF601410) else Color(0xFFFFDAD6)
            tagContent = if (isDark) Color(0xFFFFDAD6) else Color(0xFFBA1A1A)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = bg, contentColor = titleColor),
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
        ) {
            // 右下角状态图标：对齐 KernelSU HomeMiuix.kt 的 StatusCardMiuix：
            // fillMaxSize + offset(27.dp, 31.dp) 且 contentAlignment = BottomEnd，图标 size(110.dp)，
            // 由 Card 自身圆角裁切溢出部分。
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 27.dp, y = 31.dp),
            ) {
                Icon(
                    modifier = Modifier.size(110.dp),
                    imageVector = if (status == HeroStatus.LoggedIn) XMilletIcons.StatusOkOutline else XMilletIcons.StatusErrorOutline,
                    tint = iconTint,
                    contentDescription = null,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 14.dp, bottom = 12.dp),
            ) {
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
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(6.dp))
                    StatusTagMiuix(
                        label = badge,
                        contentColor = tagContent,
                        backgroundColor = tagBg,
                    )
                }
                // 与原先底部对齐副标题的视觉间距保持一致（14dp + 12sp 副标题 + 12dp 底距）。
                Spacer(Modifier.height(14.dp))
                Text(
                    text = subtitle,
                    modifier = Modifier.padding(end = 100.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = subColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 并排数据小卡：沿用 millet DataSummaryCard 的卡片风格（Card + Tilt 按压反馈、
 * Box(padding 16.dp)、标题 14sp Medium、数值行「26sp Bold + 12sp Medium 单位」），
 * 去掉右上 Next 箭头，整卡仍可点击；支持可选副文本与自定义数值字号/行数。
 *
 * @param unit 非空时与数值同一行显示；数值本身已带单位（如「¥12.34」）可传 null。
 * @param summary 非空时在数值下方显示一行/两行精简说明（12sp）。
 * @param valueFontSize 数值字号，较长文本（如课程名、水码）可适当缩小。
 * @param valueMaxLines 数值最大行数，默认 1 行。
 * @param valueFontWeight 数值字重，默认 ExtraBold 以保证数值醒目。
 */
@Composable
fun DataSummaryCard(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    summary: String? = null,
    valueFontSize: TextUnit = 26.sp,
    valueMaxLines: Int = 1,
    valueFontWeight: FontWeight = FontWeight.ExtraBold,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceVariantSummary,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = value,
                        modifier = Modifier.weight(1f, fill = false),
                        fontSize = valueFontSize,
                        lineHeight = if (valueMaxLines > 1) (valueFontSize.value * 1.1f).sp else TextUnit.Unspecified,
                        fontWeight = valueFontWeight,
                        color = colorScheme.onSurface,
                        maxLines = valueMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!unit.isNullOrEmpty()) {
                        Text(
                            text = unit,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
