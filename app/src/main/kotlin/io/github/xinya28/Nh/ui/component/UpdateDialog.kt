package io.github.xinya28.Nh.ui.component

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.update.UpdateController
import io.github.xinya28.Nh.feature.update.UpdateDownloadState
import io.github.xinya28.Nh.feature.update.UpdateMode
import io.github.xinya28.Nh.feature.update.UpdateRelease
import io.github.xinya28.Nh.feature.update.UpdateUiState
import io.github.xinya28.Nh.feature.update.VerifyError
import io.github.xinya28.Nh.ui.util.PredictiveBackDialogOverlay
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
private fun verifyErrorText(error: VerifyError): String = when (error) {
    VerifyError.MISSING_FILE -> stringResource(R.string.upd_verify_missing_file)
    VerifyError.UNPARSEABLE -> stringResource(R.string.upd_verify_unparseable)
    VerifyError.PACKAGE_MISMATCH -> stringResource(R.string.upd_verify_package_mismatch)
    VerifyError.VERSION_MISMATCH -> stringResource(R.string.upd_verify_version_mismatch)
    VerifyError.SIGNATURE_UNREADABLE -> stringResource(R.string.upd_verify_signature_unreadable)
    VerifyError.SIGNATURE_MISMATCH -> stringResource(R.string.upd_verify_signature_mismatch)
}

/**
 * 更新弹窗宿主：挂在根组合最上层（OOBE / 主页之上），由 [UpdateController] 状态驱动显隐。
 * 弹窗关闭（点遮罩 / 返回）只收起界面，下载继续在后台进行。
 */
@Composable
fun UpdateDialogHost() {
    val context = LocalContext.current
    remember(context) {
        UpdateController.ensureInit(context)
        true
    }
    // 从系统「安装未知应用」授权页返回后刷新权限状态。
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        UpdateController.refreshInstallPermission(context)
    }
    val state = UpdateController.state
    val release = state.latest
    if (!state.dialogVisible || release == null) return
    UpdateDialogContent(
        state = state,
        release = release,
        context = context,
        onDismiss = { UpdateController.dismissDialog() },
    )
}

@Composable
private fun UpdateDialogContent(
    state: UpdateUiState,
    release: UpdateRelease,
    context: Context,
    onDismiss: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val errorColor = Color(0xFFF72727)
    val trackColor = colorScheme.onSurface.copy(alpha = 0.12f)
    PredictiveBackDialogOverlay(onDismiss = onDismiss) {
        Card(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.upd_dialog_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    StatusTagMiuix(
                        label = if (release.prerelease) {
                            stringResource(R.string.upd_channel_beta)
                        } else {
                            stringResource(R.string.upd_channel_stable)
                        },
                        fontSize = 10.sp,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            R.string.upd_dialog_version,
                            release.versionName,
                            release.versionCode,
                        ),
                        fontSize = 14.sp,
                        color = colorScheme.onSurface,
                    )
                    if (state.mode == UpdateMode.Auto) {
                        Text(
                            text = stringResource(R.string.upd_dialog_auto_hint),
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.upd_notes_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = release.notes.ifBlank { stringResource(R.string.upd_notes_empty) },
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                )

                when (val dl = state.download) {
                    is UpdateDownloadState.Running -> {
                        val percent = (dl.progress * 100f).toInt().coerceIn(0, 100)
                        Text(
                            text = stringResource(R.string.upd_downloading, percent),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.primary,
                        )
                        LinearProgressIndicator(
                            progress = { dl.progress },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ProgressIndicatorDefaults.progressIndicatorColors(
                                foregroundColor = colorScheme.primary,
                                backgroundColor = trackColor,
                            ),
                            height = 6.dp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(R.string.upd_btn_hide),
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.upd_btn_cancel_download),
                                onClick = { UpdateController.cancelDownload(context) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    is UpdateDownloadState.Done -> {
                        Text(
                            text = stringResource(R.string.upd_download_done),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.primary,
                        )
                        if (state.installPermissionNeeded) {
                            Text(
                                text = stringResource(R.string.upd_install_permission_needed),
                                fontSize = 12.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        state.installError?.let { err ->
                            Text(
                                text = stringResource(R.string.upd_install_failed, err),
                                fontSize = 12.sp,
                                color = errorColor,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(R.string.upd_btn_later),
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.upd_release_page),
                                onClick = { UpdateController.openReleasePage(context) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        TextButton(
                            text = stringResource(
                                if (state.installPermissionNeeded) R.string.upd_btn_grant
                                else R.string.upd_btn_install,
                            ),
                            onClick = { UpdateController.installDownloaded(context) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }

                    is UpdateDownloadState.Failed -> {
                        val text = when {
                            dl.verifyError != null -> stringResource(
                                R.string.upd_verify_failed,
                                verifyErrorText(dl.verifyError!!),
                            )
                            dl.message != null -> stringResource(R.string.upd_download_failed, dl.message)
                            else -> stringResource(R.string.upd_download_failed_network)
                        }
                        Text(
                            text = text,
                            fontSize = 13.sp,
                            color = errorColor,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(R.string.upd_btn_close),
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.upd_release_page),
                                onClick = { UpdateController.openReleasePage(context) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        TextButton(
                            text = stringResource(R.string.upd_btn_retry),
                            onClick = { UpdateController.startDownload(context) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }

                    UpdateDownloadState.Idle -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(R.string.upd_btn_later),
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.upd_btn_skip),
                                onClick = { UpdateController.skipVersion(context) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(R.string.upd_release_page),
                                onClick = { UpdateController.openReleasePage(context) },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(R.string.upd_btn_download_install),
                                onClick = { UpdateController.startDownload(context) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    }
                }
            }
        }
    }
}
