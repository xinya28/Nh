package io.github.xinya28.Nh.ui.screens

import java.text.Collator
import java.util.Locale
import androidx.annotation.StringRes
import androidx.compose.ui.draw.rotate
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.electric.DormRoom
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.config.ApiFeature
import io.github.xinya28.Nh.electric.ElectricRepository
import io.github.xinya28.Nh.electric.ElectricStore
import io.github.xinya28.Nh.net.ElectricApi
import io.github.xinya28.Nh.net.ElectricNode
import io.github.xinya28.Nh.net.ElectricProject
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.AnimatedNotice
import io.github.xinya28.Nh.ui.util.animatedHeightChange
import io.github.xinya28.Nh.ui.util.RotatingRefreshIcon
import io.github.xinya28.Nh.ui.util.rememberAnimatedColor
import io.github.xinya28.Nh.ui.util.rememberAnimatedFloat
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.widget.ElectricWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton as IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.component.MiuixSettingsCard
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import io.github.xinya28.Nh.ui.component.ListLoadingIndicator
import io.github.xinya28.Nh.ui.component.WarningCard
import io.github.xinya28.Nh.ui.component.WarningLevel
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import top.yukonga.miuix.kmp.basic.HorizontalDivider as HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import io.github.xinya28.Nh.ui.util.LocalScreenActive
import io.github.xinya28.Nh.ui.util.rememberPredictiveDismissState
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.util.ResetScrollOnInactive
import androidx.compose.runtime.snapshotFlow

/** 选宿舍中的一个可选项目（区或随园宿舍楼），附带接口 L1 的匹配名。 */
private data class AreaProject(
    val project: ElectricProject,
    val campus: String,
    val displayName: String,
    val l1Name: String,
)

private data class PickerState(
    /** 公寓：仙林学生公寓 / 随园学生公寓（默认仙林）。 */
    val campus: String = CAMPUS_XIANLIN,
    /** 已选的区（仙林）或宿舍楼（随园）；响应 L1 解析后自动匹配接口节点。 */
    val project: AreaProject? = null,
    /** 接口已解析的路径（L1..L4）：L1 区/楼舍在选定 project 后自动解析，不在 UI 显示。 */
    val pathIds: List<String> = emptyList(),
    val pathNames: List<String> = emptyList(),
    /** 每一级已选层级的完整选项列表（用于上级回显与重新选择）。 */
    val pathOptions: List<List<ElectricNode>> = emptyList(),
    /** 当前正在选择层级的选项（已去重并按拼音排序）。 */
    val options: List<ElectricNode> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    /** 已选定、等待用户确认保存的最终宿舍号节点。 */
    val finalNode: ElectricNode? = null,
    /** 随园 L2 同楼栋单项已自动跳过时置 true，界面不再显示重复的「宿舍楼」行。 */
    val skipBuilding: Boolean = false,
)

private const val CAMPUS_XIANLIN = "仙林学生公寓"
private const val CAMPUS_SUIYUAN = "随园学生公寓"

/** 公寓顺序固定（不按拼音重排）：仙林学生公寓 → 随园学生公寓。 */
private val CAMPUS_ORDER = listOf(CAMPUS_XIANLIN, CAMPUS_SUIYUAN)

/** 固定顺序的区域/宿舍楼清单，按 itemNum + appNum 关联到实际配置项目。 */
private data class AreaSpec(
    val campus: String,
    @StringRes val displayNameRes: Int,
    val itemNum: String,
    val appNum: String,
    val l1Name: String,
    val visible: Boolean = true,
)

private val AREA_SPECS = listOf(
    // 仙林：东区 / 西区 / 南区 / 北区 / 新北区 / 博士楼区 / 青教公寓
    // 每个区按 l1Name 精确匹配自己的 L1 分支，再进入该区独立的楼栋→层→宿舍号子树。
    AreaSpec(CAMPUS_XIANLIN, R.string.elec_area_east, "34", "7", "仙林东区"),
    AreaSpec(CAMPUS_XIANLIN, R.string.elec_area_west, "30", "8", "仙林西区"),
    AreaSpec(CAMPUS_XIANLIN, R.string.elec_area_south, "31", "8", "仙林南区"),
    AreaSpec(CAMPUS_XIANLIN, R.string.elec_area_north, "32", "8", "仙林北区"),
    AreaSpec(CAMPUS_XIANLIN, R.string.elec_area_new_north, "35", "8", "新北区"),
    AreaSpec(CAMPUS_XIANLIN, R.string.elec_area_phd, "36", "7", "博士楼区"),
    AreaSpec(CAMPUS_XIANLIN, R.string.elec_area_young_faculty, "90", "7", "青教"),
    // 随园：敬师楼 / 一舍 .. 十四舍（展示名去掉「随园」前缀）
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_jingshi, "474", "8", "敬师楼"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_1, "166", "15", "一舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_2, "167", "15", "二舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_3, "118", "8", "三舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_4, "117", "8", "四舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_5, "119", "15", "五舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_6, "120", "15", "六舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_7, "121", "15", "七舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_8, "122", "15", "八舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_10, "116", "8", "十舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_11, "115", "8", "十一舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_12, "123", "15", "十二舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_13, "168", "8", "十三舍"),
    AreaSpec(CAMPUS_SUIYUAN, R.string.elec_area_dorm_14, "169", "8", "十四舍"),
)

/** 按固定顺序为指定公寓生成可见的项目列表（关联配置中的实际 ElectricProject）。 */
private fun areaProjects(
    allProjects: List<ElectricProject>,
    campus: String,
    displayNameOf: (Int) -> String,
): List<AreaProject> =
    AREA_SPECS
        .filter { it.campus == campus && it.visible }
        .mapNotNull { spec ->
            allProjects
                .firstOrNull { it.itemNum == spec.itemNum && it.appNum == spec.appNum }
                ?.let { AreaProject(it, campus, displayNameOf(spec.displayNameRes), spec.l1Name) }
        }

/** 公寓展示名：内部以键值存储与比较，界面显示按当前语言本地化。 */
@Composable
private fun campusDisplayName(campus: String): String = stringResource(
    if (campus == CAMPUS_SUIYUAN) R.string.elec_campus_suiyuan else R.string.elec_campus_xianlin
)

/** 相邻相同 token 去重拼接，避免随园「一舍 › 一舍」重复。 */
private fun joinDistinctTokens(parts: List<String>, separator: String): String {
    val out = ArrayList<String>()
    parts.forEach { raw ->
        val t = raw.trim()
        if (t.isNotEmpty() && out.lastOrNull() != t) out.add(t)
    }
    return out.joinToString(separator)
}

private fun joinDistinctTokens(vararg parts: String): String =
    joinDistinctTokens(parts.toList(), " ")

/**
 * 电费页：当前宿舍剩余电量大卡片、多宿舍切换、逐级选择宿舍、刷新与桌面小组件入口。
 * 所有查询通过 ElectricApi → DirectNetwork 非 VPN 直连校园网。
 */
@Composable
fun ElectricityScreen(
    scrollBehavior: ScrollBehavior,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 24.dp,
    onPickerVisibilityChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val screenActiveState = LocalScreenActive.current
    val mainScrollState = rememberScrollState()
    // 退出组件二级页后不保留上次滚动位置，下次进入从顶部开始。
    ResetScrollOnInactive(
        activeState = screenActiveState,
        scrollBehavior = scrollBehavior,
        scrollState = mainScrollState,
    )
    val store = remember { ElectricStore(appContext) }
    ApiConfigStore.bind(appContext)
    val apiConfig by ApiConfigStore.state.collectAsState()
    val configured = remember(apiConfig) {
        ApiConfigStore.isFeatureConfigured(appContext, ApiFeature.ELECTRICITY)
    }

    var rooms by remember { mutableStateOf(store.rooms()) }
    var selectedId by remember { mutableStateOf(store.selectedNodeId()) }
    var refreshing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var picker by remember { mutableStateOf<PickerState?>(null) }
    var widgetHint by remember { mutableStateOf<String?>(null) }
    // 选宿舍请求令牌：每次发起/重置请求递增，异步返回时令牌不匹配则丢弃，避免旧请求覆盖新状态。
    val requestToken = remember { intArrayOf(0) }

    val pickerOpen = picker != null
    LaunchedEffect(pickerOpen) { onPickerVisibilityChanged(pickerOpen) }
    DisposableEffect(Unit) { onDispose { onPickerVisibilityChanged(false) } }

    fun reload() {
        rooms = store.rooms()
        selectedId = store.selectedNodeId()
    }

    // 外部刷新（首页自动刷新 / 桌面小组件刷新）更新本地缓存后，本页同步重读
    DisposableEffect(store) {
        val prefs = appContext.getSharedPreferences(ElectricStore.PREFS_NAME, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reload() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun refresh() {
        if (refreshing) return
        if (!configured) {
            message = context.getString(R.string.elec_api_not_configured)
            return
        }
        if (rooms.isEmpty()) {
            message = context.getString(R.string.elec_add_room_first)
            return
        }
        refreshing = true
        message = null
        scope.launch {
            val ok = ElectricRepository.refreshAll(appContext)
            withContext(Dispatchers.Main) {
                reload()
                refreshing = false
                message = if (ok == rooms.size) {
                    context.getString(R.string.elec_updated)
                } else {
                    context.getString(R.string.elec_partial_refresh_failed)
                }
            }
        }
    }

    fun loadLevel(state: PickerState) {
        val project = state.project ?: return
        val requestLevel = state.pathIds.size + 1
        if (requestLevel > 4) return
        val requestPathIds = state.pathIds
        val parentNodeId = requestPathIds.joinToString(",").ifEmpty { null }
        requestToken[0]++
        val token = requestToken[0]
        picker = state.copy(loading = true, error = null)
        scope.launch {
            try {
                val nodes = withContext(Dispatchers.IO) {
                    ElectricApi.getLevel(appContext, project.project, requestLevel, parentNodeId)
                }
                val sorted = nodes
                    .distinctBy { it.id }
                    .sortedWith(pinyinDisplayComparator { it.name })
                val current = picker
                if (current != null &&
                    requestToken[0] == token &&
                    current.project == state.project &&
                    current.campus == state.campus &&
                    current.pathIds == requestPathIds
                ) {
                    // 随园接口 L2 是「同楼栋单项」，自动选中并跳过重复的「宿舍楼」级；pathIds 仍包含它。
                    if (requestLevel == 2 && state.campus == CAMPUS_SUIYUAN && sorted.size == 1) {
                        val only = sorted[0]
                        val next = current.copy(
                            pathIds = requestPathIds + only.id,
                            pathNames = current.pathNames + only.name,
                            pathOptions = current.pathOptions + listOf(sorted),
                            options = emptyList(),
                            loading = false,
                            error = null,
                            finalNode = null,
                            skipBuilding = true,
                        )
                        picker = next
                        loadLevel(next)
                    } else {
                        picker = current.copy(options = sorted, loading = false, error = null)
                    }
                }
            } catch (e: Exception) {
                val current = picker
                if (current != null &&
                    requestToken[0] == token &&
                    current.project == state.project &&
                    current.campus == state.campus &&
                    current.pathIds == requestPathIds
                ) {
                    picker = current.copy(
                        options = emptyList(),
                        loading = false,
                        error = e.message ?: context.getString(R.string.elec_load_failed),
                    )
                }
            }
        }
    }

    /** 选定区/宿舍楼后先请求 L1，按精确名称匹配该分支节点，再请求 L2。 */
    fun startResolveL1(campus: String, area: AreaProject) {
        requestToken[0]++
        val token = requestToken[0]
        val base = PickerState(campus = campus, project = area, loading = true)
        picker = base
        scope.launch {
            try {
                val nodes = withContext(Dispatchers.IO) {
                    ElectricApi.getLevel(appContext, area.project, 1, null)
                }
                val match = nodes.firstOrNull { it.name.trim() == area.l1Name.trim() }
                val current = picker
                if (current != null && requestToken[0] == token && current.project == area && current.campus == campus) {
                    if (match == null) {
                        picker = current.copy(
                            options = emptyList(),
                            loading = false,
                            error = context.getString(R.string.elec_l1_node_missing, area.l1Name),
                        )
                    } else {
                        val next = current.copy(
                            pathIds = listOf(match.id),
                            pathNames = listOf(match.name),
                            pathOptions = listOf(listOf(match)),
                            options = emptyList(),
                            loading = false,
                            error = null,
                            finalNode = null,
                            skipBuilding = false,
                        )
                        picker = next
                        loadLevel(next)
                    }
                }
            } catch (e: Exception) {
                val current = picker
                if (current != null && requestToken[0] == token && current.project == area && current.campus == campus) {
                    picker = current.copy(
                        options = emptyList(),
                        loading = false,
                        error = e.message ?: context.getString(R.string.elec_load_failed),
                    )
                }
            }
        }
    }

    LaunchedEffect(configured, screenActiveState) {
        snapshotFlow { screenActiveState.value }.collect { active ->
            if (active && configured && store.rooms().isNotEmpty()) {
                if (store.rooms().any { it.kwh == null || it.lastError != null }) {
                    refresh()
                }
            }
        }
    }

    if (!configured) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(mainScrollState, overscrollEffect = null)
                .padding(top = topContentPadding)
                .padding(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            MiuixSettingsGroup(title = stringResource(R.string.elec_api_title)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.elec_api_not_configured),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.elec_api_not_configured_desc),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        return
    }

    fun backOneLevel() {
        val p = picker ?: return
        requestToken[0]++
        when {
            p.finalNode != null -> {
                // 取消已选宿舍号，回到 L4 重新选择（选项保留）
                picker = p.copy(
                    pathIds = p.pathIds.dropLast(1),
                    pathNames = p.pathNames.dropLast(1),
                    pathOptions = p.pathOptions.dropLast(1),
                    options = p.pathOptions.lastOrNull().orEmpty(),
                    loading = false,
                    error = null,
                    finalNode = null,
                )
            }
            p.project == null -> picker = null
            p.pathIds.isEmpty() -> picker = PickerState(campus = p.campus)
            // L1 已解析但 L2 未选定：回到区/宿舍楼选择
            p.pathIds.size == 1 -> picker = PickerState(campus = p.campus)
            // 随园 L2 自动跳过时，L3 的上一级就是区/宿舍楼选择
            p.pathIds.size == 2 && p.skipBuilding -> picker = PickerState(campus = p.campus)
            else -> {
                val newIds = p.pathIds.dropLast(1)
                val newNames = p.pathNames.dropLast(1)
                val newOptions = p.pathOptions.dropLast(1)
                val next = p.copy(
                    pathIds = newIds,
                    pathNames = newNames,
                    pathOptions = newOptions,
                    // 下一待选层级（level = newIds.size + 1）的旧选项位于原 pathOptions 的 newIds.size 下标
                    options = p.pathOptions.getOrNull(newIds.size).orEmpty(),
                    loading = false,
                    error = null,
                    finalNode = null,
                    skipBuilding = p.skipBuilding && newIds.size >= 2,
                )
                picker = next
                loadLevel(next)
            }
        }
    }

    fun pickNode(level: Int, node: ElectricNode) {
        val p = picker ?: return
        if (p.project == null || level !in 2..4) return
        requestToken[0]++
        val isActiveLevel = level == p.pathIds.size + 1
        val levelOptions = if (isActiveLevel) p.options else p.pathOptions.getOrElse(level - 1) { p.options }
        val newIds = p.pathIds.take(level - 1) + node.id
        val newNames = p.pathNames.take(level - 1) + node.name
        val newOptions = p.pathOptions.take(level - 1) + listOf(levelOptions)
        val nextSkip = if (level <= 2) false else p.skipBuilding
        if (node.isEnd || level >= 4) {
            picker = p.copy(
                pathIds = newIds,
                pathNames = newNames,
                pathOptions = newOptions,
                options = levelOptions,
                loading = false,
                error = null,
                finalNode = node,
                skipBuilding = nextSkip,
            )
        } else {
            val next = p.copy(
                pathIds = newIds,
                pathNames = newNames,
                pathOptions = newOptions,
                options = emptyList(),
                loading = false,
                error = null,
                finalNode = null,
                skipBuilding = nextSkip,
            )
            picker = next
            loadLevel(next)
        }
    }

    fun confirmRoom() {
        val p = picker ?: return
        val area = p.project ?: return
        val node = p.finalNode ?: return
        val room = DormRoom(
            nodeId = p.pathIds.joinToString(","),
            itemNum = area.project.itemNum,
            appNum = area.project.appNum,
            projectName = area.displayName,
            campus = p.campus,
            building = p.pathNames.getOrNull(1).orEmpty(),
            floor = p.pathNames.getOrNull(2).orEmpty(),
            room = p.pathNames.getOrNull(3).orEmpty(),
            kwh = null,
            updatedAt = null,
            lastError = null,
        )
        store.saveRoom(room, select = true)
        reload()
        picker = null
        message = context.getString(
            R.string.elec_room_added_querying,
            room.shortTitle.ifBlank { room.projectName },
        )
        refreshing = true
        scope.launch {
            val ok = ElectricRepository.refreshOne(appContext, store, room)
            withContext(Dispatchers.Main) {
                reload()
                refreshing = false
                message = if (ok) {
                    context.getString(R.string.elec_updated)
                } else {
                    context.getString(
                        R.string.elec_query_failed_reason,
                        store.rooms().firstOrNull { it.nodeId == room.nodeId }?.lastError
                            ?: context.getString(R.string.elec_unknown_error),
                    )
                }
            }
        }
    }

    // 选宿舍 Picker 预测性返回：跟手预览退回上一级 / 关闭，取消回弹，提交后真正逐级返回。
    val reduceMotion = LocalReduceMotion.current
    val pickerDismiss = rememberPredictiveDismissState(
        enabled = picker != null,
        resnapAfterDismiss = true,
    ) { backOneLevel() }
    val pickerPresence: () -> Float = {
        if (reduceMotion) 1f else pickerDismiss.presence.coerceIn(0f, 1f)
    }

    val pickerState = picker
    if (pickerState != null) {
        val allProjects = remember(apiConfig) { ElectricApi.projects(context) }
        val localeKey = LocalConfiguration.current.locales
        val campusProjects = remember(allProjects, pickerState.campus, localeKey) {
            areaProjects(allProjects, pickerState.campus) { context.getString(it) }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = pickerPresence()
                    alpha = 0.4f + 0.6f * p
                    translationX = (1f - p) * size.width * 0.14f
                    val scale = 0.96f + 0.04f * p
                    scaleX = scale
                    scaleY = scale
                },
        ) {
            PickerScreen(
                state = pickerState,
                campusProjects = campusProjects,
                savedNodeIds = rooms.map { it.nodeId }.toSet(),
                onBack = { backOneLevel() },
                onRetry = {
                    picker?.let { p ->
                        val area = p.project
                        if (p.pathIds.isEmpty() && area != null) startResolveL1(p.campus, area) else loadLevel(p)
                    }
                },
                onPickCampus = { campus ->
                    requestToken[0]++
                    picker = PickerState(campus = campus)
                },
                onPickProject = { area ->
                    startResolveL1(pickerState.campus, area)
                },
                onPickNode = { level, node -> pickNode(level, node) },
                onConfirm = { confirmRoom() },
            )
        }
        return
    }

    val selected: DormRoom? = rooms.firstOrNull { it.nodeId == selectedId } ?: rooms.firstOrNull()

    val kwhValue = selected?.kwh
    val lowPower = kwhValue != null && kwhValue <= 20.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollTopAppBar(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(mainScrollState, overscrollEffect = null)
            .padding(top = topContentPadding)
            .padding(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        // 当前宿舍电量大卡片
        MiuixSettingsGroup(title = stringResource(R.string.elec_current_room)) {
        AnimatedItem(index = 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.elec_remaining_balance),
                            fontSize = 15.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = selected?.displayName ?: stringResource(R.string.elec_no_room_bound),
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Button(onClick = { picker = PickerState() }) {
                        Text(
                            text = if (rooms.isEmpty()) {
                                stringResource(R.string.elec_add_room)
                            } else {
                                stringResource(R.string.elec_add_switch)
                            }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    KwhValueText(kwhValue = kwhValue, lowPower = lowPower)
                    Text(
                        text = stringResource(R.string.elec_unit_kwh),
                        fontSize = 16.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Text(
                    text = when {
                        selected == null -> stringResource(R.string.elec_select_room_hint)
                        selected.updatedAt != null -> stringResource(
                            R.string.elec_updated_at,
                            ElectricStore.formatTime(selected.updatedAt),
                        )
                        else -> stringResource(R.string.elec_no_data)
                    },
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                val err = selected?.lastError
                if (err != null) {
                    Text(
                        text = stringResource(R.string.elec_last_refresh_failed, err),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.error,
                    )
                }
                AnimatedNotice(visible = message != null) {
                    Text(
                        text = message.orEmpty(),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(onClick = { refresh() }, enabled = !refreshing && rooms.isNotEmpty()) {
                        RotatingRefreshIcon(
                            refreshing = refreshing,
                            modifier = Modifier.size(16.dp),
                            tint = MiuixTheme.colorScheme.onPrimary,
                        )
                        androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
                        AnimatedContent(
                            targetState = refreshing,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "electricRefreshLabel",
                        ) { loading ->
                            Text(
                                text = if (loading) stringResource(R.string.elec_refreshing)
                                else stringResource(R.string.elec_refresh)
                            )
                        }
                    }
                }
            }
        }
        }

        // 多宿舍列表
        if (rooms.isNotEmpty()) {
            MiuixSettingsGroup(title = stringResource(R.string.elec_my_rooms)) {
            AnimatedItem(index = 1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animatedHeightChange()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    // 按保存顺序固定展示（ElectricStore 保序），当前选中项高亮 + 对勾
                    rooms.forEachIndexed { roomIndex, room ->
                        val isSel = room.nodeId == selected?.nodeId
                        val scheme = MiuixTheme.colorScheme
                        Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent),
                            ) {
                                BasicComponent(
                                    title = room.displayName,
                                    summary = room.kwh?.let {
                                        stringResource(R.string.elec_remaining_kwh, ElectricStore.formatKwh(it))
                                    } ?: stringResource(R.string.elec_no_data),
                                    titleColor = BasicComponentDefaults.titleColor(
                                        color = if (isSel) scheme.onPrimaryContainer else scheme.onSurfaceContainer,
                                    ),
                                    summaryColor = BasicComponentDefaults.summaryColor(
                                        color = if (isSel) scheme.onPrimaryContainer.copy(alpha = 0.7f) else scheme.onSurfaceContainerVariant,
                                    ),
                                    startAction = {
                                        Icon(
                                            imageVector = AppSymbol.Check,
                                            contentDescription = if (isSel) {
                                                stringResource(R.string.elec_currently_selected)
                                            } else null,
                                            tint = if (isSel) scheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                            modifier = Modifier.padding(end = 8.dp).size(18.dp),
                                        )
                                    },
                                    endActions = {
                                        MiuixTextButton(
                                            text = stringResource(R.string.elec_delete),
                                            onClick = {
                                                store.removeRoom(room.nodeId)
                                                reload()
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                color = androidx.compose.ui.graphics.Color.Transparent,
                                                textColor = scheme.error,
                                            ),
                                        )
                                    },
                                    onClick = {
                                        store.setSelected(room.nodeId)
                                        reload()
                                    },
                                )
                            }
                        if (roomIndex < rooms.lastIndex) {
                            HorizontalDivider(
                                color = MiuixTheme.colorScheme.dividerLine,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }
                }
            }
            }
        }

        // 桌面小组件
        MiuixSettingsGroup(title = stringResource(R.string.elec_widget_group)) {
        AnimatedItem(index = 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.elec_widget_desc),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Button(onClick = {
                    widgetHint = requestPinWidget(context)
                }) {
                    Text(text = stringResource(R.string.elec_add_to_home))
                }
                AnimatedNotice(visible = widgetHint != null) {
                    Text(
                        text = widgetHint.orEmpty(),
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        }
    }
}

/** 剩余电量数字与颜色：动画值只在叶子里读取，避免过渡期间整页重组。 */
@Composable
private fun KwhValueText(kwhValue: Double?, lowPower: Boolean) {
    val animatedKwh = rememberAnimatedFloat((kwhValue ?: 0.0).toFloat())
    val kwhColor = rememberAnimatedColor(
        if (lowPower) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurface,
    )
    Text(
        text = kwhValue?.let { ElectricStore.formatKwh(animatedKwh.toDouble()) } ?: "--",
        fontSize = 40.sp,
        fontWeight = FontWeight.Bold,
        color = kwhColor,
    )
}

/** 调起桌面钉小组件；失败/不支持时提示手动添加。 */
private fun requestPinWidget(context: Context): String {
    return try {
        val mgr = AppWidgetManager.getInstance(context)
        if (!mgr.isRequestPinAppWidgetSupported) {
            return context.getString(R.string.elec_widget_unsupported)
        }
        val provider = ComponentName(context, ElectricWidgetProvider::class.java)
        val ok = mgr.requestPinAppWidget(provider, null, null)
        if (ok) context.getString(R.string.elec_widget_requested)
        else context.getString(R.string.elec_widget_manual)
    } catch (e: Exception) {
        context.getString(R.string.elec_widget_manual)
    }
}


/* ============================ 选宿舍二级页面 ============================ */

/**
 * 选宿舍二级页面：MilletTopAppBar（标题「选择宿舍」+ 返回）+ 逐级下拉选择。
 * 层级：公寓（仙林学生公寓 / 随园学生公寓）→ 区（仅仙林）或宿舍楼（随园）→ 宿舍楼（随园同名 L2 自动跳过）→ 层 → 宿舍号。
 * 接口 L1 在选定区/宿舍楼后按名称自动解析，不作为下拉展示；L2/L3/L4 对应宿舍楼/层/宿舍号。
 * 所有选项按中文拼音排序；最终宿舍号选定后需点「添加并查询电量」确认保存。
 * 不使用 layerBackdrop / 模糊采样，避免触发 RenderThread 崩溃。
 */
@Composable
private fun PickerScreen(
    state: PickerState,
    campusProjects: List<AreaProject>,
    savedNodeIds: Set<String>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPickCampus: (String) -> Unit,
    onPickProject: (AreaProject) -> Unit,
    onPickNode: (Int, ElectricNode) -> Unit,
    onConfirm: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val scheme = MiuixTheme.colorScheme
    Scaffold(
        containerColor = scheme.surface,
        contentWindowInsets = WindowInsets.systemBars
            .add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
        topBar = {
            MilletTopAppBar(
                color = scheme.surface,
                title = stringResource(R.string.elec_picker_title),
                scrollBehavior = scrollBehavior,
                contentScrolledSignal = { scrollBehavior.state.collapsedFraction > 0f },
                navigationIcon = {
                    BarIconButton(
                        icon = AppSymbol.Back,
                        contentDescription = stringResource(R.string.elec_back),
                        onClick = onBack,
                    )
                },
            )
        },
    ) { padding ->
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
            WindowInsets.captionBar.asPaddingValues().calculateBottomPadding() + 24.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scrollEndHaptic()
                .overScrollTopAppBar(scrollBehavior)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(top = padding.calculateTopPadding())
                .padding(bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            // 公寓 → 区（仙林）/ 宿舍楼（随园）
            MiuixSettingsGroup(title = stringResource(R.string.elec_campus_group)) {
                val campusIndex = CAMPUS_ORDER.indexOf(state.campus)
                val xianlinLabel = stringResource(R.string.elec_campus_xianlin)
                val suiyuanLabel = stringResource(R.string.elec_campus_suiyuan)
                val campusLabels = CAMPUS_ORDER.map {
                    if (it == CAMPUS_SUIYUAN) suiyuanLabel else xianlinLabel
                }
                DormDropdownRow(
                    title = stringResource(R.string.elec_campus_group),
                    summary = if (state.campus == CAMPUS_SUIYUAN) suiyuanLabel else xianlinLabel,
                    items = campusLabels,
                    selectedIndex = campusIndex,
                    placeholder = stringResource(R.string.elec_select_campus),
                    enabled = true,
                    onSelected = { index -> CAMPUS_ORDER.getOrNull(index)?.let(onPickCampus) },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = scheme.dividerLine,
                )
                val isXianlin = state.campus == CAMPUS_XIANLIN
                val areaTitle = stringResource(
                    if (isXianlin) R.string.elec_level_area else R.string.elec_level_building
                )
                val areaPlaceholder = stringResource(
                    if (isXianlin) R.string.elec_select_area else R.string.elec_select_building
                )
                val areaNone = stringResource(
                    if (isXianlin) R.string.elec_no_areas else R.string.elec_no_buildings
                )
                val areaLabels = campusProjects.map { it.displayName }
                val selectedArea = state.project
                val areaIndex = if (selectedArea == null) -1 else campusProjects.indexOfFirst {
                    it.project.itemNum == selectedArea.project.itemNum &&
                        it.project.appNum == selectedArea.project.appNum
                }
                DormDropdownRow(
                    title = areaTitle,
                    summary = when {
                        areaLabels.isEmpty() -> areaNone
                        selectedArea != null -> selectedArea.displayName
                        else -> areaPlaceholder
                    },
                    items = areaLabels,
                    selectedIndex = areaIndex,
                    placeholder = areaPlaceholder,
                    enabled = areaLabels.isNotEmpty(),
                    onSelected = { index -> campusProjects.getOrNull(index)?.let(onPickProject) },
                )
                if (state.project != null && state.pathIds.isEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = scheme.dividerLine,
                    )
                    when {
                        state.loading -> DropdownLoadingRow()
                        state.error != null -> DropdownErrorRow(error = state.error, onRetry = onRetry)
                        else -> Unit
                    }
                }
            }

            // 接口返回的 L2/L3/L4：宿舍楼 / 层（或单元）/ 宿舍号
            if (state.project != null && state.pathIds.isNotEmpty()) {
                MiuixSettingsGroup(title = stringResource(R.string.elec_room_selection)) {
                    val chosenCount = state.pathIds.size
                    var rendered = 0
                    for (level in 2..4) {
                        val isChosen = level <= chosenCount
                        val isActive = level == chosenCount + 1 && state.finalNode == null
                        if (!isChosen && !isActive) continue
                        // 随园 L2 同楼栋单项自动跳过，不显示重复的「宿舍楼」行
                        if (level == 2 && state.skipBuilding) continue
                        if (rendered > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = scheme.dividerLine,
                            )
                        }
                        rendered++
                        val levelOptions = if (isActive) {
                            state.options
                        } else {
                            state.pathOptions.getOrElse(level - 1) { emptyList() }
                        }
                        val title = levelTitle(level, levelOptions)
                        if (isChosen) {
                            val labels = levelOptions.map { it.name }
                            val selectedIndex = levelOptions.indexOfFirst { it.id == state.pathIds[level - 1] }
                            val isFinalLevel = level == chosenCount && state.finalNode != null
                            DormDropdownRow(
                                title = title,
                                summary = if (isFinalLevel) {
                                    stringResource(R.string.elec_room_chosen_reselect)
                                } else {
                                    stringResource(R.string.elec_tap_to_reselect)
                                },
                                items = labels,
                                selectedIndex = selectedIndex,
                                placeholder = stringResource(R.string.elec_select),
                                enabled = !state.loading,
                                onSelected = { index ->
                                    levelOptions.getOrNull(index)?.let { onPickNode(level, it) }
                                },
                            )
                        } else {
                            val labels = state.options.map { it.name }
                            val activeSummary = when {
                                state.loading -> stringResource(R.string.elec_loading_options)
                                state.error != null -> stringResource(R.string.elec_load_failed_retry)
                                labels.isEmpty() -> stringResource(R.string.elec_no_options)
                                else -> stringResource(R.string.elec_select)
                            }
                            DormDropdownRow(
                                title = title,
                                summary = activeSummary,
                                items = labels,
                                selectedIndex = -1,
                                placeholder = activeSummary,
                                enabled = !state.loading && state.error == null && labels.isNotEmpty(),
                                onSelected = { index ->
                                    state.options.getOrNull(index)?.let { onPickNode(level, it) }
                                },
                            )
                            if (state.loading) {
                                DropdownLoadingRow()
                            } else if (state.error != null) {
                                DropdownErrorRow(error = state.error, onRetry = onRetry)
                            } else if (labels.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.elec_no_options_hint),
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 已选路径摘要 + 确认按钮（只有选定最终宿舍号后才能保存）
            val finalNode = state.finalNode
            val fullNodeId = state.pathIds.joinToString(",")
            val alreadySaved = finalNode != null && fullNodeId in savedNodeIds
            val campusText = campusDisplayName(state.campus)
            val pathText = remember(campusText, state.project, state.pathNames) {
                joinDistinctTokens(
                    buildList {
                        add(campusText)
                        state.project?.let { add(it.displayName) }
                        // L1 与区/宿舍楼同名，跳过；L2 起展示，随园同名 token 由 joinDistinctTokens 去重
                        addAll(state.pathNames.drop(1))
                    },
                    " › ",
                )
            }
            MiuixSettingsGroup(title = stringResource(R.string.elec_selected_room)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (finalNode != null) pathText
                        else stringResource(R.string.elec_incomplete_selection),
                        fontSize = 15.sp,
                        fontWeight = if (finalNode != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (finalNode != null) scheme.onSurface else scheme.onSurfaceVariantSummary,
                    )
                    Text(
                        text = when {
                            finalNode == null -> if (pathText.isBlank()) {
                                stringResource(R.string.elec_select_path_hint)
                            } else {
                                stringResource(R.string.elec_current_progress, pathText)
                            }
                            alreadySaved -> stringResource(R.string.elec_room_already_saved)
                            else -> stringResource(R.string.elec_save_and_query_hint)
                        },
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariantSummary,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Button(
                    onClick = onConfirm,
                    enabled = finalNode != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.elec_add_and_query))
                }
            }
        }
    }
}

/** 接口层级标题：L2 宿舍楼、L3 层（数据为单元时为「单元」）、L4 宿舍号。 */
@Composable
private fun levelTitle(level: Int, options: List<ElectricNode>): String = when (level) {
    2 -> stringResource(R.string.elec_level_building)
    3 -> if (options.any { it.name.contains("单元") }) {
        stringResource(R.string.elec_level_unit)
    } else {
        stringResource(R.string.elec_level_floor)
    }
    4 -> stringResource(R.string.elec_room_number)
    else -> stringResource(R.string.elec_dorm)
}

/** 选宿舍下拉行：直接使用 Miuix OverlayDropdownPreference。 */
@Composable
private fun DormDropdownRow(
    title: String,
    summary: String?,
    items: List<String>,
    selectedIndex: Int,
    placeholder: String,
    enabled: Boolean,
    onSelected: (Int) -> Unit,
) {
    OverlayDropdownPreference(
        items = items,
        selectedIndex = selectedIndex,
        title = title,
        summary = summary,
        enabled = enabled,
        maxHeight = 420.dp,
        onSelectedIndexChange = { index ->
            if (index in items.indices) onSelected(index)
        },
    )
}

@Composable
private fun DropdownLoadingRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator(
            modifier = Modifier.size(16.dp),
            color = MiuixTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.elec_loading_options),
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun DropdownErrorRow(error: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.elec_load_failed_reason, error),
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        TextButton(text = stringResource(R.string.elec_retry), onClick = onRetry)
    }
}

/* ---------------------------- 拼音排序 ---------------------------- */

/**
 * 按中文拼音排序（Collator CHINA），拼音相同再按自然顺序兜底，保证「10 舍」排在「2 舍」后。
 */
private fun <T> pinyinDisplayComparator(selector: (T) -> String): Comparator<T> {
    val collator = Collator.getInstance(Locale.CHINA).apply { strength = Collator.PRIMARY }
    return Comparator { a, b ->
        val sa = selector(a)
        val sb = selector(b)
        val c = collator.compare(sa, sb)
        if (c != 0) c else naturalCompare(sa, sb)
    }
}

private data class NaturalToken(val text: String, val num: Int? = null)

private fun naturalCompare(a: String, b: String): Int {
    val ta = naturalTokens(a)
    val tb = naturalTokens(b)
    var i = 0
    while (i < ta.size && i < tb.size) {
        val x = ta[i]
        val y = tb[i]
        val c = when {
            x.num != null && y.num != null -> x.num.compareTo(y.num)
            x.num != null -> -1
            y.num != null -> 1
            else -> x.text.compareTo(y.text)
        }
        if (c != 0) return c
        i++
    }
    return ta.size.compareTo(tb.size)
}

private fun isDigitChar(c: Char): Boolean = c in '0'..'9'

private fun isCnNumeralChar(c: Char): Boolean = c in "〇零一二三四五六七八九十百"

private fun naturalTokens(s: String): List<NaturalToken> {
    val out = ArrayList<NaturalToken>()
    var i = 0
    while (i < s.length) {
        val c = s[i]
        when {
            isDigitChar(c) -> {
                var j = i
                while (j < s.length && isDigitChar(s[j])) j++
                val tok = s.substring(i, j)
                out.add(NaturalToken(tok, tok.toIntOrNull()))
                i = j
            }
            isCnNumeralChar(c) -> {
                var j = i
                while (j < s.length && isCnNumeralChar(s[j])) j++
                val tok = s.substring(i, j)
                out.add(NaturalToken(tok, parseCnNumber(tok)))
                i = j
            }
            else -> {
                var j = i
                while (j < s.length && !isDigitChar(s[j]) && !isCnNumeralChar(s[j])) j++
                out.add(NaturalToken(s.substring(i, j), null))
                i = j
            }
        }
    }
    return out
}

/** 中文数字（一/二/…/十/十一/…/二十/一百零一）转数值；无法解析返回 null。 */
private fun parseCnNumber(s: String): Int? {
    fun digit(c: Char): Int? = when (c) {
        '〇', '零' -> 0
        '一' -> 1; '二' -> 2; '三' -> 3; '四' -> 4; '五' -> 5
        '六' -> 6; '七' -> 7; '八' -> 8; '九' -> 9
        else -> null
    }
    if (s.isEmpty()) return null
    var total = 0
    var current = 0
    var any = false
    for (c in s) {
        when {
            c == '十' -> {
                current = if (current == 0) 1 else current
                total += current * 10
                current = 0
                any = true
            }
            c == '百' -> {
                current = if (current == 0) 1 else current
                total += current * 100
                current = 0
                any = true
            }
            digit(c) != null -> {
                current = current * 10 + digit(c)!!
                any = true
            }
        }
    }
    return if (any) total + current else null
}
