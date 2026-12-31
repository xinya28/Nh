package io.github.xinya28.Nh.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.update.UpdateChannel
import io.github.xinya28.Nh.feature.update.UpdateController
import io.github.xinya28.Nh.feature.update.UpdateDownloadState
import io.github.xinya28.Nh.feature.update.UpdateMode
import io.github.xinya28.Nh.feature.update.UpdateUiState
import io.github.xinya28.Nh.ui.component.MilletDropdownPreference
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AppVersion
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun updateChannelLabel(channel: UpdateChannel): String = when (channel) {
    UpdateChannel.Stable -> stringResource(R.string.upd_channel_stable)
    UpdateChannel.Beta -> stringResource(R.string.upd_channel_beta)
}

@Composable
internal fun updateModeLabel(mode: UpdateMode): String = when (mode) {
    UpdateMode.Auto -> stringResource(R.string.upd_mode_auto)
    UpdateMode.Prompt -> stringResource(R.string.upd_mode_prompt)
    UpdateMode.Off -> stringResource(R.string.upd_mode_off)
}

/** 更新状态摘要：禁用 > 检查中 > 下载中/已下载 > 发现新版本 > 失败 > 已是最新 > 尚未检查。 */
@Composable
internal fun updateStatusSummary(state: UpdateUiState): String {
    if (state.mode == UpdateMode.Off) return stringResource(R.string.upd_state_disabled)
    if (state.checking) return stringResource(R.string.upd_state_checking)
    when (val dl = state.download) {
        is UpdateDownloadState.Running -> {
            val percent = (dl.progress * 100f).toInt().coerceIn(0, 100)
            return stringResource(R.string.upd_state_downloading, percent)
        }
        is UpdateDownloadState.Done -> return stringResource(R.string.upd_state_downloaded)
        else -> Unit
    }
    state.latest?.let {
        return stringResource(R.string.upd_state_available, it.versionName, it.versionCode)
    }
    state.errorMessage?.let {
        return stringResource(R.string.upd_state_failed, it)
    }
    if (state.upToDate) return stringResource(R.string.upd_state_uptodate)
    return stringResource(R.string.upd_state_idle)
}

/** 关于页「检查更新」行摘要：当前版本 + 最新状态。 */
@Composable
internal fun updateCheckSummary(state: UpdateUiState): String =
    stringResource(R.string.upd_check_summary, AppVersion.label, updateStatusSummary(state))

/** 设置页 / 关于页「更新设置」行摘要：通道 + 方式。 */
@Composable
internal fun updateSettingsSummary(channel: UpdateChannel, mode: UpdateMode): String =
    stringResource(R.string.upd_settings_summary, updateChannelLabel(channel), updateModeLabel(mode))

@Composable
private fun UpdateEntryIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.padding(end = 8.dp).size(24.dp),
        tint = MiuixTheme.colorScheme.onBackground,
    )
}

/** 更新设置二级页：当前版本、更新通道、更新方式、检查更新与打开发布页。 */
@Composable
fun UpdateScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    remember(context) {
        UpdateController.ensureInit(context)
        true
    }
    val state = UpdateController.state
    val scrollBehavior = MiuixScrollBehavior()
    val pageListState = rememberLazyListState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface

    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                MilletTopAppBar(
                    title = stringResource(R.string.upd_title),
                    color = barColor,
                    scrollBehavior = scrollBehavior,
                    contentScrolledSignal = { pageListState.canScrollBackward },
                    navigationIcon = {
                        BarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = stringResource(R.string.stg_back),
                            onClick = onBack,
                        )
                    },
                )
            }
        },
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
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(top = 6.dp, bottom = 12.dp),
                    ) {
                        BasicComponent(
                            startAction = { UpdateEntryIcon(AppSymbol.Info) },
                            title = stringResource(R.string.upd_current_version),
                            summary = AppVersion.label,
                        )
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        MilletDropdownPreference(
                            title = stringResource(R.string.upd_channel_title),
                            summary = stringResource(
                                R.string.upd_channel_summary,
                                updateChannelLabel(state.channel),
                            ),
                            items = listOf(
                                updateChannelLabel(UpdateChannel.Stable),
                                updateChannelLabel(UpdateChannel.Beta),
                            ),
                            selectedIndex = if (state.channel == UpdateChannel.Stable) 0 else 1,
                            onSelectedIndexChange = { idx ->
                                UpdateController.setChannel(
                                    context,
                                    if (idx == 0) UpdateChannel.Stable else UpdateChannel.Beta,
                                )
                            },
                        )
                        MilletDropdownPreference(
                            title = stringResource(R.string.upd_mode_title),
                            summary = stringResource(
                                R.string.upd_mode_summary,
                                updateModeLabel(state.mode),
                            ),
                            items = listOf(
                                updateModeLabel(UpdateMode.Auto),
                                updateModeLabel(UpdateMode.Prompt),
                                updateModeLabel(UpdateMode.Off),
                            ),
                            selectedIndex = when (state.mode) {
                                UpdateMode.Auto -> 0
                                UpdateMode.Prompt -> 1
                                UpdateMode.Off -> 2
                            },
                            onSelectedIndexChange = { idx ->
                                UpdateController.setMode(
                                    context,
                                    when (idx) {
                                        0 -> UpdateMode.Auto
                                        1 -> UpdateMode.Prompt
                                        else -> UpdateMode.Off
                                    },
                                )
                            },
                        )
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.upd_check_update),
                            startAction = { UpdateEntryIcon(AppSymbol.Refresh) },
                            summary = updateStatusSummary(state),
                            onClick = {
                                if (state.mode == UpdateMode.Off) {
                                    Toast.makeText(context, R.string.upd_state_disabled, Toast.LENGTH_SHORT).show()
                                } else {
                                    UpdateController.manualCheck(context)
                                }
                            },
                        )
                        ArrowPreference(
                            title = stringResource(R.string.upd_release_page),
                            startAction = { UpdateEntryIcon(AppSymbol.Info) },
                            summary = stringResource(R.string.upd_release_page_summary),
                            onClick = { UpdateController.openReleasePage(context) },
                        )
                    }
                    Spacer(
                        Modifier.height(
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() +
                                24.dp,
                        ),
                    )
                }
            }
        }
    }
}
