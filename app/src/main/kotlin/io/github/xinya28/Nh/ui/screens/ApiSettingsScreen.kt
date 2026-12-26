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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.feature.config.AI_PROMPT_TEMPLATE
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

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
        topBar = {
            BlurredBar(backdrop, blurActive) {
                    MilletTopAppBar(
                    color = barColor,
                    title = "接口设置",
                    scrollBehavior = scrollBehavior,
contentScrolledSignal = { scrollState.value > 0 },
                                        navigationIcon = {
                        BarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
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
            SmallTitle("预设与迁移")
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "默认未配置任何学校接口。可先应用下方预设快速填入，或借助 AI 提示词生成配置 JSON 后导入。",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            ApiConfigStore.applyPreset(ApiPreset.NNU)
                            feedback = "已应用预设：${ApiPreset.NNU.title}，可继续修改"
                        }) {
                            Text("应用预设：${ApiPreset.NNU.title}")
                        }
                        TextButton(text = "重置为空", onClick = {
                            ApiConfigStore.resetAll()
                            feedback = "已清空全部接口配置"
                        })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(text = if (showPrompt) "收起 AI 提示词" else "查看 AI 提示词", onClick = {
                            showPrompt = !showPrompt
                        })
                        TextButton(text = "复制 AI 提示词", onClick = {
                            feedback = if (copyToClipboard(context, "AI 提示词", AI_PROMPT_TEMPLATE)) {
                                "AI 提示词已复制，可发给 AI 分析你学校的 App / 接口"
                            } else "复制失败，请重试"
                        })
                    }
                    AnimatedExpand(visible = showPrompt) {
                        Text(
                            text = AI_PROMPT_TEMPLATE,
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(text = if (showImport) "收起 JSON 导入 / 导出" else "导入 / 导出配置 JSON", onClick = {
                            showImport = !showImport
                        })
                        TextButton(text = "导出到文本框", onClick = {
                            showImport = true
                            val text = ApiConfigStore.exportJson()
                            jsonField.edit { replace(0, length, text) }
                            feedback = "当前配置已导出为 JSON"
                        })
                    }
                    AnimatedExpand(visible = showImport) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "将配置 JSON 粘贴到下方文本框后点击「导入配置 JSON」。",
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            ConfigTextField(
                                label = "配置 JSON",
                                value = jsonField.text.toString(),
                                editable = true,
                                singleLine = false,
                                stateOverride = jsonField,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(text = "从剪贴板粘贴", onClick = {
                                    val text = readClipboard(context)
                                    if (text.isBlank()) {
                                        feedback = "剪贴板为空"
                                    } else {
                                        jsonField.edit { replace(0, length, text) }
                                        feedback = "已粘贴剪贴板内容"
                                    }
                                })
                                Button(onClick = {
                                    val text = jsonField.text.toString()
                                    val result = ApiConfigStore.importJson(text)
                                    feedback = result.fold(
                                        onSuccess = { "配置导入成功" },
                                        onFailure = { "导入失败：${it.message ?: it.javaClass.simpleName}" },
                                    )
                                }) {
                                    Text("导入配置 JSON")
                                }
                                TextButton(text = "复制 JSON", onClick = {
                                    feedback = if (copyToClipboard(context, "接口配置", jsonField.text.toString())) {
                                        "JSON 已复制"
                                    } else "复制失败"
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
            SmallTitle("全局接口")
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "统一认证与各功能的默认接口。功能选择「跟随全局」时直接使用这里的值。",
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    ConfigTextField(
                        label = "统一认证登录页（可含 {service}）",
                        value = global.authLoginUrl,
                        editable = true,
                    ) { v -> ApiConfigStore.setGlobal { it.copy(authLoginUrl = v) } }
                    ConfigTextField(
                        label = "User-Agent（可选）",
                        value = global.userAgent,
                        editable = true,
                    ) { v -> ApiConfigStore.setGlobal { it.copy(userAgent = v) } }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "请求超时：${global.timeoutMs / 1000} 秒",
                            fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(text = "切换", onClick = {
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
                        text = if (editable) "自定义电费接口" else "当前跟随全局电费接口（在上方「全局接口」中修改，或切换为自定义）",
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
                        text = if (custom) "自定义校园卡接口" else "当前跟随全局校园卡接口（在上方「全局接口」中修改，或切换为自定义）",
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
                        text = if (custom) "自定义课表接口" else "当前跟随全局课表接口（在上方「全局接口」中修改，或切换为自定义）",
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
                        text = if (custom) "自定义用水码接口（baseUrl 留空时自动跟随校园卡 baseUrl）"
                        else "当前跟随全局用水码接口（在上方「全局接口」中修改，或切换为自定义）；baseUrl 留空时自动跟随校园卡 baseUrl",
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
                    text = "${feature.label}接口模式",
                    fontSize = 15.sp,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Text(
                    text = "当前：${if (custom) "自定义" else "跟随全局"} · ${if (configured) "已配置" else "未配置"}",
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
    ConfigTextField("baseUrl（如 https://host:port）", e.baseUrl, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(baseUrl = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(baseUrl = v)) }
    }
    ConfigTextField("levelPath（查询地址树路径）", e.levelPath, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(levelPath = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(levelPath = v)) }
    }
    ConfigTextField("balancePath（查询剩余电量路径）", e.balancePath, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(balancePath = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(balancePath = v)) }
    }
    ConfigTextField("默认 itemNum（单项目时填写）", e.itemNum, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(itemNum = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(itemNum = v)) }
    }
    ConfigTextField("默认 appNum（单项目时填写）", e.appNum, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(appNum = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(appNum = v)) }
    }
    ConfigTextField("签名密钥 signSecret（signMode=none 时可空）", e.signSecret, editable) { v ->
        if (editable) ApiConfigStore.setElectricity { it.copy(signSecret = v) }
        else ApiConfigStore.setGlobal { it.copy(electricity = it.electricity.copy(signSecret = v)) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "签名模式：${if (e.signMode == SIGN_MODE_NONE) "none（不签名）" else "md5_suffix（value| 拼接后接密钥）"}",
            fontSize = 13.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = "切换", onClick = {
                val next = if (e.signMode == SIGN_MODE_NONE) SIGN_MODE_MD5_SUFFIX else SIGN_MODE_NONE
                ApiConfigStore.setElectricity { it.copy(signMode = next) }
            })
        }
    }
    ConfigTextField(
        label = "projectsJson（电费项目数组 JSON，可空，例：[{\"itemNum\":\"1\",\"appNum\":\"2\",\"name\":\"名称\",\"shortName\":\"简称\"}]）",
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
    ConfigTextField("serviceUrl（统一认证回调地址）", c.serviceUrl, editable) { v ->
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
    ConfigTextField("timetablePath（课表接口路径）", s.timetablePath, editable) { v ->
        onEdit { it.copy(timetablePath = v) }
    }
    ConfigTextField("changePath（换课/调课接口路径，可选）", s.changePath, editable) { v ->
        onEdit { it.copy(changePath = v) }
    }
    ConfigTextField("unscheduledPath（未排节次课程路径，可选）", s.unscheduledPath, editable) { v ->
        onEdit { it.copy(unscheduledPath = v) }
    }
    ConfigTextField("extraHeadersJson（可选 JSON 对象）", s.extraHeadersJson, editable, singleLine = false) { v ->
        onEdit { it.copy(extraHeadersJson = v) }
    }
    ConfigTextField("extraParamsJson（可选 JSON 对象）", s.extraParamsJson, editable, singleLine = false) { v ->
        onEdit { it.copy(extraParamsJson = v) }
    }
    ConfigTextField("serviceUrl（统一认证回调地址）", s.serviceUrl, editable) { v ->
        onEdit { it.copy(serviceUrl = v) }
    }
}

@Composable
private fun WaterFields(w: WaterEndpoint, editable: Boolean) {
    val onEdit: ((WaterEndpoint) -> WaterEndpoint) -> Unit = { transform ->
        if (editable) ApiConfigStore.setWater(transform)
        else ApiConfigStore.setGlobal { g -> g.copy(water = transform(g.water)) }
    }
    ConfigTextField("baseUrl（留空跟随校园卡 baseUrl）", w.baseUrl, editable) { v ->
        onEdit { it.copy(baseUrl = v) }
    }
    ConfigTextField("path（如 /getH5QRCode）", w.path, editable) { v ->
        onEdit { it.copy(path = v) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "请求方法：${w.method.ifBlank { "POST" }}",
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = "切换", onClick = {
                val next = if (w.method.equals("GET", true)) "POST" else "GET"
                ApiConfigStore.setWater { it.copy(method = next) }
            })
        }
    }
    ConfigTextField(
        label = "paramsJson（请求参数 JSON 对象，可空；支持 {AccNum} {EPID} {Token} 占位符）",
        value = w.paramsJson,
        editable = editable,
        singleLine = false,
    ) { v -> onEdit { it.copy(paramsJson = v) } }
    ConfigTextField(
        label = "headersJson（额外请求头 JSON 对象，可空）",
        value = w.headersJson,
        editable = editable,
        singleLine = false,
    ) { v -> onEdit { it.copy(headersJson = v) } }
    ConfigTextField("codeField（响应取码路径，如 data.qrcode；留空自动探测）", w.codeField, editable) { v ->
        onEdit { it.copy(codeField = v) }
    }
    ConfigTextField("expireField（过期时间字段路径，如 data.expireTime；留空用 ttlSeconds）", w.expireField, editable) { v ->
        onEdit { it.copy(expireField = v) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "码有效期 ttlSeconds：${w.ttlSecondsSafe()} 秒",
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = "切换", onClick = {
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
            text = "定期刷新间隔：${w.refreshIntervalMinutesSafe()} 分钟",
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (editable) {
            TextButton(text = "切换", onClick = {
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
            text = "携带校园卡会话（etToken）",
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
