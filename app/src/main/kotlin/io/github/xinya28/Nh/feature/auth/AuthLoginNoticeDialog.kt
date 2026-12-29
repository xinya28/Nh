package io.github.xinya28.Nh.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.component.DialogBackHandler
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 应用内登录前的统一认证登录说明弹窗。
 *
 * - 全屏 Dialog + 暗色遮罩 + 居中 Miuix Card（miuix OverlayDialog 真机不显示）；
 * - 复用 [AuthLoginNotice] 文案；需滑到底并勾选同意后主按钮才启用；
 * - 返回键 / 取消 / 点击遮罩关闭仅回调 onDismiss，不写已读标记；
 * - 确认时由调用方写入 [AuthLoginNoticeStore] 后立即进入 WebView。
 */
@Composable
fun AuthLoginNoticeDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    var agreed by remember { mutableStateOf(false) }
    var reachedBottom by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            info.totalItemsCount > 0 &&
                info.visibleItemsInfo.isNotEmpty() &&
                !listState.canScrollForward
        }.collect { atEnd ->
            if (atEnd) reachedBottom = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // 平台 Dialog 独立窗口返回兜底（与 onDismissRequest 等价，兼容预测性返回开启时的返回路由）。
        DialogBackHandler { onDismiss() }
        val colorScheme = MiuixTheme.colorScheme
        val noIndication = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = noIndication,
                    indication = null,
                    onClick = onDismiss,
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .fillMaxHeight(0.86f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = AuthLoginNotice.TITLE,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = AuthLoginNotice.SUBTITLE,
                        fontSize = 13.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(AuthLoginNotice.sections, key = { it.key }) { section ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = section.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = section.body,
                                    fontSize = 13.sp,
                                    lineHeight = 21.sp,
                                    color = colorScheme.onSurfaceContainer,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    CheckboxPreference(
                        title = AuthLoginNotice.AGREEMENT,
                        checked = agreed,
                        onCheckedChange = { agreed = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            text = stringResource(R.string.auth_action_cancel),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = onConfirm,
                            enabled = reachedBottom && agreed,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            cornerRadius = 16.dp,
                            colors = ButtonDefaults.buttonColors(
                                color = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.auth_action_agree_continue),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
