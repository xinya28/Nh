package io.github.xinya28.Nh.ui.screens

import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import androidx.compose.ui.graphics.Color
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.feature.config.loadAiPromptTemplate
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.feature.config.ApiPreset
import io.github.xinya28.Nh.feature.config.CardEndpoint
import io.github.xinya28.Nh.feature.config.ConfigMode
import io.github.xinya28.Nh.feature.config.ElectricEndpoint
import io.github.xinya28.Nh.feature.config.ScheduleEndpoint
import io.github.xinya28.Nh.feature.config.WaterEndpoint
import io.github.xinya28.Nh.feature.config.SIGN_MODE_MD5_SUFFIX
import io.github.xinya28.Nh.feature.config.SIGN_MODE_NONE
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.ui.util.AnimatedExpand
import io.github.xinya28.Nh.ui.util.AnimatedNotice
import io.github.xinya28.Nh.ui.icons.AppSymbol
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton as IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle as SmallTitle
import top.yukonga.miuix.kmp.basic.Switch as Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.basic.TextField as TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import top.yukonga.miuix.kmp.basic.Card
private val TIMEOUT_OPTIONS = listOf(5000, 10000, 15000, 20000, 30000, 60000)

private fun copyToClipboard(context: Context, label: String, text: String): Boolean = runCatching {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val desc = android.content.ClipDescription(
        label,
        arrayOf(android.content.ClipDescription.MIMETYPE_TEXT_PLAIN),
    ).apply {
        extras = android.os.PersistableBundle().apply {
            putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    cm.setPrimaryClip(ClipData(desc, ClipData.Item(text)))
    true
}.getOrDefault(false)

private fun readClipboard(context: Context): String = runCatching {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = cm.primaryClip ?: return@runCatching ""
    clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
}.getOrDefault("")

/**
 * 接口设置页：全局接口 / 电费 / 校园卡 / 课表，支持跟随全局或自定义、
 * 应用预设（NNU）、导入导出 JSON、复制 AI 逆向提示词。
 * 默认全部为空（未配置），不会自动套用任何学校接口。
 */
@Composable
fun ApiSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    ApiConfigStore.bind(context)
    val config by ApiConfigStore.state.collectAsState()

    BackHandler(onBack = onBack)
    var feedback by remember { mutableStateOf<String?>(null) }
    var showPrompt by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    val jsonField = rememberTextFieldState(initialText = "")
    val aiPrompt = remember { loadAiPromptTemplate(context) }
    val presetTitle = stringResource(R.string.api_preset_nnu)
    val feedbackPresetApplied = stringResource(R.string.api_feedback_preset_applied, presetTitle)
    val applyPresetLabel = stringResource(R.string.api_apply_preset, presetTitle)
    val feedbackReset = stringResource(R.string.api_feedback_reset)
    val feedbackPromptCopied = stringResource(R.string.api_feedback_prompt_copied)
    val feedbackCopyFailedRetry = stringResource(R.string.api_feedback_copy_failed_retry)
    val feedbackExported = stringResource(R.string.api_feedback_exported)
    val feedbackClipboardEmpty = stringResource(R.string.api_feedback_clipboard_empty)
    val feedbackPasted = stringResource(R.string.api_feedback_pasted)
    val feedbackImportOk = stringResource(R.string.api_feedback_import_ok)
    val feedbackJsonCopied = stringResource(R.string.api_feedback_json_copied)
    val feedbackCopyFailed = stringResource(R.string.api_feedback_copy_failed)
    val clipLabelAiPrompt = stringResource(R.string.api_clip_label_ai_prompt)
    val clipLabelConfig = stringResource(R.string.api_clip_label_config)

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    Scaffold(
        containerColor = MiuixTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                    MilletTopAppBar(
                    color = barColor,
                    title = stringResource(R.string.api_title),
                    scrollBehavior = scrollBehavior,
contentScrolledSignal = { scrollState.value > 0 },
                                        navigationIcon = {
                        BarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = stringResource(R.string.api_back),
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(scrollState, overscrollEffect = null)
                .padding(top = padding.calculateTopPadding())
                .padding(bottom = bottomInset + 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // ---------------- 预设 / 提示词 / 导入导出 ----------------
            SmallTitle(stringResource(R.string.api_section_presets))
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.api_presets_desc),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            ApiConfigStore.applyPreset(ApiPreset.NNU)
                            feedback = feedbackPresetApplied
                        }) {
                            Text(applyPresetLabel)
                        }
                        TextButton(text = stringResource(R.string.api_reset_empty), onClick = {
                            ApiConfigStore.resetAll()
                            feedback = feedbackReset
                        })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(text = if (showPrompt) stringResource(R.string.api_hide_ai_prompt) else stringResource(R.string.api_show_ai_prompt), onClick = {
                            showPrompt = !showPrompt
                        })
                        TextButton(text = stringResource(R.string.api_copy_ai_prompt), onClick = {
                            feedback = if (copyToClipboard(context, clipLabelAiPrompt, aiPrompt)) {
                                feedbackPromptCopied
                            } else feedbackCopyFailedRetry
                        })
                    }
                    AnimatedExpand(visible = showPrompt) {
                        Text(
                            text = aiPrompt,
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(text = if (showImport) stringResource(R.string.api_hide_json_io) else stringResource(R.string.api_show_json_io), onClick = {
                            showImport = !showImport
                        })
                        TextButton(text = stringResource(R.string.api_export_to_field), onClick = {
                            showImport = true
                            val text = ApiConfigStore.exportJson()
                            jsonField.edit { replace(0, length, text) }
                            feedback = feedbackExported
                        })
                    }
                    AnimatedExpand(visible = showImport) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.api_import_hint),
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            ConfigTextField(
                                label = stringResource(R.string.api_field_config_json),
                                value = jsonField.text.toString(),
                                editable = true,
                                singleLine = false,
                                stateOverride = jsonField,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(text = stringResource(R.string.api_paste_clipboard), onClick = {
                                    val text = readClipboard(context)
                                    if (text.isBlank()) {
                                        feedback = feedbackClipboardEmpty
                                    } else {
                                        jsonField.edit { replace(0, length, text) }
                                        feedback = feedbackPasted
                                    }
                                })
                                Button(onClick = {
                                    val text = jsonField.text.toString()
                                    val result = ApiConfigStore.importJson(text)
                                    feedback = result.fold(
                                        onSuccess = { feedbackImportOk },
                                        onFailure = {
                                            context.getString(
                                                R.string.api_feedback_import_failed,
                                                it.message ?: it.javaClass.simpleName,
                                            )
                                        },
                                    )
                                }) {
                                    Text(stringResource(R.string.api_import_json))
                                }
                                TextButton(text = stringResource(R.string.api_copy_json), onClick = {
                                    feedback = if (copyToClipboard(context, clipLabelConfig, jsonField.text.toString())) {
                                        feedbackJsonCopied
                                    } else feedbackCopyFailed
                                })
                            }
                        }
                    }
                    AnimatedNotice(visible = feedback != null) {
                        Text(
                            text = feedback.orEmpty(),
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // ---------------- 全局接口 ----------------
            val global = config.global
            SmallTitle(stringResource(R.string.api_section_global))
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.api_global_desc),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    ConfigTextField(
                        label = stringResource(R.string.api_field_auth_login_url),
                        value = global.authLoginUrl,
                        editable = true,
                    ) { v -> ApiConfigStore.setGlobal { it.copy(authLoginUrl = v) } }
                    ConfigTextField(
                        label = stringResource(R.string.api_field_user_agent),
                        value = global.userAgent,
                        editable = true,
                    ) { v -> ApiConfigStore.setGlobal { it.copy(userAgent = v) } }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.api_timeout, global.timeoutMs / 1000),
                            fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(text = stringResource(R.string.api_switch), onClick = {
                            val idx = TIMEOUT_OPTIONS.indexOf(global.timeoutMs).let { if (it < 0) 1 else it }
                            val next = TIMEOUT_OPTIONS[(idx + 1) % TIMEOUT_OPTIONS.size]
                            ApiConfigStore.setGlobal { it.copy(timeoutMs = next) }
                        })
                    }
                }
            }

            // ---------------- 电费 ----------------
            FeatureHeader(
                feature = ApiFeature.ELECTRICITY,
                mode = config.electricityMode,
            )
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val custom = config.electricityMode == ConfigMode.CUSTOM
                    val shown = if (custom) config.electricity else global.electricity
                    val editable = custom
                    Text(
                        text = if (editable) stringResource(R.string.api_electric_custom_desc) else stringResource(R.string.api_electric_follow_desc),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    ElectricFields(shown, editable)
                }
            }

            // ---------------- 校园卡 ----------------
            FeatureHeader(
                feature = ApiFeature.CARD,
                mode = config.cardMode,
            )
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val custom = config.cardMode == ConfigMode.CUSTOM
                    val shown = if (custom) config.card else global.card
                    Text(
                        text = if (custom) stringResource(R.string.api_card_custom_desc) else stringResource(R.string.api_card_follow_desc),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    CardFields(shown, custom)
                }
            }

            // ---------------- 课表 ----------------
            FeatureHeader(
                feature = ApiFeature.SCHEDULE,
                mode = config.scheduleMode,
            )
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val custom = config.scheduleMode == ConfigMode.CUSTOM
                    val shown = if (custom) config.schedule else global.schedule
                    Text(
                        text = if (custom) stringResource(R.string.api_schedule_custom_desc) else stringResource(R.string.api_schedule_follow_desc),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    ScheduleFields(shown, custom)
                }
            }

            // ---------------- 用水码 ----------------
            FeatureHeader(
                feature = ApiFeature.WATER,
                mode = config.waterMode,
            )
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val custom = config.waterMode == ConfigMode.CUSTOM
                    val shown = if (custom) config.water else global.water
                    Text(
                        text = if (custom) stringResource(R.string.api_water_custom_desc)
                        else stringResource(R.string.api_water_follow_desc),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    WaterFields(shown, custom)
                }
            }
        }
    }
}

@Composable
private fun FeatureHeader(feature: ApiFeature, mode: ConfigMode) {
    val custom = mode == ConfigMode.CUSTOM
    val resolved = ApiConfigStore.resolve(feature)
    val configured = resolved.endpointConfigured()
    SmallTitle(feature.label)
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.api_feature_mode, feature.label),
                    fontSize = 15.sp,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        R.string.api_feature_status,
                        if (custom) stringResource(R.string.api_mode_custom) else stringResource(R.string.api_mode_follow_global),
                        if (configured) stringResource(R.string.api_configured) else stringResource(R.string.api_not_configured),
                    ),
                    fontSize = 12.sp,
                    color = if (configured) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Switch(
                checked = custom,
                onCheckedChange = { wantCustom ->
                    ApiConfigStore.setMode(feature, if (wantCustom) ConfigMode.CUSTOM else ConfigMode.FOLLOW_GLOBAL)
                },
            )
        }
    }
}

@Composable
private fun ElectricFields(e: ElectricEndpoint, editable: Boolean) {
    ConfigTextField(stringResource(R.string.api_label_electric_base_url), e.baseUrl, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(baseUrl = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(baseUrl = v)) }
    }
    ConfigTextField(stringResource(R.string.api_label_electric_level_path), e.levelPath, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(levelPath = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(levelPath = v)) }
    }
    ConfigTextField(stringResource(R.string.api_label_electric_balance_path), e.balancePath, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(balancePath = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(balancePath = v)) }
    }
    ConfigTextField(stringResource(R.string.api_label_electric_item_num), e.itemNum, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(itemNum = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(itemNum = v)) }
    }
    ConfigTextField(stringResource(R.string.api_label_electric_app_num), e.appNum, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(appNum = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(appNum = v)) }
    }
    ConfigTextField(stringResource(R.string.api_label_electric_sign_secret), e.signSecret, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(signSecret = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(signSecret = v)) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                R.string.api_sign_mode,
                if (e.signMode == SIGN_MODE_NONE) {
                    stringResource(R.string.api_sign_mode_none)
                } else {
                    stringResource(R.string.api_sign_mode_md5)
                },
            ),
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = stringResource(R.string.api_switch), onClick = {
                val next = if (e.signMode == SIGN_MODE_NONE) SIGN_MODE_MD5_SUFFIX else SIGN_MODE_NONE
                ApiConfigStore.setElectricity { it.copy(signMode = next) }
            })
        }
    }
    ConfigTextField(
        label = stringResource(R.string.api_label_projects_json),
        value = e.projectsJson,
        editable = editable,
        singleLine = false,
    ) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(projectsJson = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(projectsJson = v)) }
    }
}

@Composable
private fun CardFields(c: CardEndpoint, editable: Boolean) {
    val onEdit: ((CardEndpoint) -> CardEndpoint) -> Unit = { transform ->
        if (editable) ApiConfigStore.setCard(transform)
        else ApiConfigStore.setGlobal { g -> g.copy(card = transform(g.card)) }
    }
    ConfigTextField("baseUrl", c.baseUrl, editable) { v ->
        onEdit { it.copy(baseUrl = v) }
    }
    ConfigTextField("sysParamsPath", c.sysParamsPath, editable) { v ->
        onEdit { it.copy(sysParamsPath = v) }
    }
    ConfigTextField("randomPath", c.randomPath, editable) { v ->
        onEdit { it.copy(randomPath = v) }
    }
    ConfigTextField("loginPath", c.loginPath, editable) { v ->
        onEdit { it.copy(loginPath = v) }
    }
    ConfigTextField("accInfoPath", c.accInfoPath, editable) { v ->
        onEdit { it.copy(accInfoPath = v) }
    }
    ConfigTextField("walletPath", c.walletPath, editable) { v ->
        onEdit { it.copy(walletPath = v) }
    }
    ConfigTextField("cardInfoPath", c.cardInfoPath, editable) { v ->
        onEdit { it.copy(cardInfoPath = v) }
    }
    ConfigTextField("dealPath", c.dealPath, editable) { v ->
        onEdit { it.copy(dealPath = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_service_url), c.serviceUrl, editable) { v ->
        onEdit { it.copy(serviceUrl = v) }
    }
}

@Composable
private fun ScheduleFields(s: ScheduleEndpoint, editable: Boolean) {
    val onEdit: ((ScheduleEndpoint) -> ScheduleEndpoint) -> Unit = { transform ->
        if (editable) ApiConfigStore.setSchedule(transform)
        else ApiConfigStore.setGlobal { g -> g.copy(schedule = transform(g.schedule)) }
    }
    ConfigTextField("baseUrl", s.baseUrl, editable) { v ->
        onEdit { it.copy(baseUrl = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_schedule_timetable_path), s.timetablePath, editable) { v ->
        onEdit { it.copy(timetablePath = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_schedule_change_path), s.changePath, editable) { v ->
        onEdit { it.copy(changePath = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_schedule_unscheduled_path), s.unscheduledPath, editable) { v ->
        onEdit { it.copy(unscheduledPath = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_extra_headers_json), s.extraHeadersJson, editable, singleLine = false) { v ->
        onEdit { it.copy(extraHeadersJson = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_extra_params_json), s.extraParamsJson, editable, singleLine = false) { v ->
        onEdit { it.copy(extraParamsJson = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_service_url), s.serviceUrl, editable) { v ->
        onEdit { it.copy(serviceUrl = v) }
    }
}

@Composable
private fun WaterFields(w: WaterEndpoint, editable: Boolean) {
    val onEdit: ((WaterEndpoint) -> WaterEndpoint) -> Unit = { transform ->
        if (editable) ApiConfigStore.setWater(transform)
        else ApiConfigStore.setGlobal { g -> g.copy(water = transform(g.water)) }
    }
    ConfigTextField(stringResource(R.string.api_label_water_base_url), w.baseUrl, editable) { v ->
        onEdit { it.copy(baseUrl = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_water_path), w.path, editable) { v ->
        onEdit { it.copy(path = v) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.api_water_method, w.method.ifBlank { "POST" }),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = stringResource(R.string.api_switch), onClick = {
                val next = if (w.method.equals("GET", true)) "POST" else "GET"
                ApiConfigStore.setWater { it.copy(method = next) }
            })
        }
    }
    ConfigTextField(
        label = stringResource(R.string.api_label_water_params_json),
        value = w.paramsJson,
        editable = editable,
        singleLine = false,
    ) { v -> onEdit { it.copy(paramsJson = v) } }
    ConfigTextField(
        label = stringResource(R.string.api_label_water_headers_json),
        value = w.headersJson,
        editable = editable,
        singleLine = false,
    ) { v -> onEdit { it.copy(headersJson = v) } }
    ConfigTextField(stringResource(R.string.api_label_water_code_field), w.codeField, editable) { v ->
        onEdit { it.copy(codeField = v) }
    }
    ConfigTextField(stringResource(R.string.api_label_water_expire_field), w.expireField, editable) { v ->
        onEdit { it.copy(expireField = v) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.api_ttl_seconds, w.ttlSecondsSafe()),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = stringResource(R.string.api_switch), onClick = {
                val options = listOf(30, 60, 120, 180, 300)
                val idx = options.indexOfFirst { it >= w.ttlSecondsSafe() }.let { if (it < 0) 1 else it }
                val next = options[(idx + 1) % options.size]
                ApiConfigStore.setWater { it.copy(ttlSeconds = next) }
            })
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.api_refresh_interval, w.refreshIntervalMinutesSafe()),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = stringResource(R.string.api_switch), onClick = {
                val options = listOf(1, 3, 5, 10, 15, 30)
                val idx = options.indexOf(w.refreshIntervalMinutesSafe()).let { if (it < 0) 2 else it }
                val next = options[(idx + 1) % options.size]
                ApiConfigStore.setWater { it.copy(refreshIntervalMinutes = next) }
            })
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.api_use_card_session),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = w.useCardSession,
            enabled = editable,
            onCheckedChange = { v -> if (editable) ApiConfigStore.setWater { it.copy(useCardSession = v) } },
        )
    }
}

@Composable
private fun ConfigTextField(
    label: String,
    value: String,
    editable: Boolean,
    singleLine: Boolean = true,
    stateOverride: androidx.compose.foundation.text.input.TextFieldState? = null,
    onChange: (String) -> Unit = {},
) {
    val fieldState = stateOverride ?: rememberTextFieldState(initialText = value)
    if (stateOverride == null) {
        LaunchedEffect(value) {
            if (fieldState.text.toString() != value) {
                fieldState.edit { replace(0, length, value) }
            }
        }
        LaunchedEffect(fieldState) {
            snapshotFlow { fieldState.text.toString() }
                .distinctUntilChanged()
                .collect { text ->
                    if (text != value) onChange(text)
                }
        }
    }
    TextField(
        state = fieldState,
        modifier = Modifier.fillMaxWidth(),
        label = label,
        useLabelAsPlaceholder = true,
        enabled = editable,
        lineLimits = if (singleLine) {
            TextFieldLineLimits.SingleLine
        } else {
            TextFieldLineLimits.MultiLine(minHeightInLines = 3, maxHeightInLines = 10)
        },
    )
}
