package io.github.xinya28.nnuhelper.ui.screens

import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import java.text.Collator
import java.util.Locale
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.DropdownMenu as M3DropdownMenu
import androidx.compose.material3.DropdownMenuItem as M3DropdownMenuItem
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.CircularProgressIndicator as M3CircularProgressIndicator
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import io.github.xinya28.nnuhelper.ui.theme.isMaterialStyle
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.electric.DormRoom
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.config.ApiFeature
import io.github.xinya28.nnuhelper.electric.ElectricRepository
import io.github.xinya28.nnuhelper.electric.ElectricStore
import io.github.xinya28.nnuhelper.net.ElectricApi
import io.github.xinya28.nnuhelper.net.ElectricNode
import io.github.xinya28.nnuhelper.net.ElectricProject
import io.github.xinya28.nnuhelper.ui.components.AnimatedItem
import io.github.xinya28.nnuhelper.ui.components.AnimatedNotice
import io.github.xinya28.nnuhelper.ui.components.animatedHeightChange
import io.github.xinya28.nnuhelper.ui.components.RotatingRefreshIcon
import io.github.xinya28.nnuhelper.ui.components.rememberAnimatedColor
import io.github.xinya28.nnuhelper.ui.components.rememberAnimatedFloat
import io.github.xinya28.nnuhelper.ui.components.pressFeedbackClickable
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.widget.ElectricWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import io.github.xinya28.nnuhelper.ui.components.StyleButton as Button
import top.yukonga.miuix.kmp.basic.Icon
import io.github.xinya28.nnuhelper.ui.components.StyleIconButton as IconButton
import top.yukonga.miuix.kmp.basic.Text
import io.github.xinya28.nnuhelper.ui.components.StyleTextButton as TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletTopAppBar
import io.github.xinya28.nnuhelper.ui.components.MiuixSettingsCard
import io.github.xinya28.nnuhelper.ui.components.MiuixSettingsGroup
import io.github.xinya28.nnuhelper.ui.components.ListLoadingIndicator
import io.github.xinya28.nnuhelper.ui.components.WarningCard
import io.github.xinya28.nnuhelper.ui.components.WarningLevel
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import io.github.xinya28.nnuhelper.ui.components.StyleHorizontalDivider as HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold

private data class PickerState(
    /** 第一级下拉：校区（由电费项目 name 前缀归类）。 */
    val campus: String? = null,
    /** 第二级下拉：园区（该校区内的电费项目）。 */
    val project: ElectricProject? = null,
    /** 当前正在选择的接口层级（1..4，等于 pathIds.size + 1，除非已选最终房间）。 */
    val level: Int = 1,
    val pathIds: List<String> = emptyList(),
    val pathNames: List<String> = emptyList(),
    /** 每一级已选层级的完整选项列表（用于上级回显与重新选择）。 */
    val pathOptions: List<List<ElectricNode>> = emptyList(),
    /** 当前正在选择层级的选项（已按拼音排序）。 */
    val options: List<ElectricNode> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    /** 已选定、等待用户确认保存的最终房间节点。 */
    val finalNode: ElectricNode? = null,
)

/** 校区名称顺序：校园名的实际拼音顺序由排序器决定。 */
private const val CAMPUS_XIANLIN = "仙林校区"
private const val CAMPUS_SUIYUAN = "随园校区"
private const val CAMPUS_OTHER = "其他校区"

/** 按电费项目 name 前缀归类校区。 */
private fun campusOf(project: ElectricProject): String = when {
    project.name.startsWith("仙林") -> CAMPUS_XIANLIN
    project.name.startsWith("随园") -> CAMPUS_SUIYUAN
    else -> CAMPUS_OTHER
}

/** 园区展示名：去掉校区前缀，如「仙林东区」→「东区」、「随园二舍」→「二舍」。 */
private fun projectDisplayName(project: ElectricProject): String {
    val name = project.shortName.trim()
    val stripped = name
        .removePrefix("仙林")
        .removePrefix("随园")
        .trim()
    return stripped.ifEmpty { name }
}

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

    val pickerOpen = picker != null
    LaunchedEffect(pickerOpen) { onPickerVisibilityChanged(pickerOpen) }
    DisposableEffect(Unit) { onDispose { onPickerVisibilityChanged(false) } }

    fun reload() {
        rooms = store.rooms()
        selectedId = store.selectedNodeId()
    }

    fun refresh() {
        if (refreshing) return
        if (!configured) {
            message = "电费接口未配置"
            return
        }
        if (rooms.isEmpty()) {
            message = "请先添加宿舍"
            return
        }
        refreshing = true
        message = null
        scope.launch {
            val ok = ElectricRepository.refreshAll(appContext)
            withContext(Dispatchers.Main) {
                reload()
                refreshing = false
                message = if (ok == rooms.size) "已更新" else "部分宿舍刷新失败，已保留旧数据"
            }
        }
    }

    fun loadLevel(state: PickerState) {
        val project = state.project ?: return
        val requestLevel = state.level
        val requestPathIds = state.pathIds
        picker = state.copy(loading = true, error = null, finalNode = null)
        scope.launch {
            try {
                val nodes = withContext(Dispatchers.IO) {
                    ElectricApi.getLevel(appContext, project, requestLevel, requestPathIds.joinToString(",").ifEmpty { null })
                }
                val sorted = nodes.sortedWith(pinyinDisplayComparator { it.name })
                val current = picker
                if (current != null &&
                    current.project == project &&
                    current.level == requestLevel &&
                    current.pathIds == requestPathIds
                ) {
                    picker = current.copy(options = sorted, loading = false, error = null)
                }
            } catch (e: Exception) {
                val current = picker
                if (current != null &&
                    current.project == project &&
                    current.level == requestLevel &&
                    current.pathIds == requestPathIds
                ) {
                    picker = current.copy(options = emptyList(), loading = false, error = e.message ?: "加载失败")
                }
            }
        }
    }

    LaunchedEffect(configured) {
        if (configured && store.rooms().isNotEmpty()) {
            if (store.rooms().any { it.kwh == null || it.lastError != null }) {
                refresh()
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
                .verticalScroll(rememberScrollState(), overscrollEffect = null)
                .padding(top = topContentPadding)
                .padding(bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            MiuixSettingsGroup(title = "电费接口") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "电费接口未配置",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "未找到南师大电费接口配置，请重新安装应用或清除应用数据后重试。",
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
        when {
            p.finalNode != null -> {
                // 取消已选房间，回到该层级重新选择（选项保留）
                picker = p.copy(
                    pathIds = p.pathIds.dropLast(1),
                    pathNames = p.pathNames.dropLast(1),
                    pathOptions = p.pathOptions.dropLast(1),
                    finalNode = null,
                )
            }
            p.pathIds.isNotEmpty() -> {
                val newIds = p.pathIds.dropLast(1)
                val newNames = p.pathNames.dropLast(1)
                val newOptions = p.pathOptions.dropLast(1)
                val next = p.copy(
                    level = newIds.size + 1,
                    pathIds = newIds,
                    pathNames = newNames,
                    pathOptions = newOptions,
                    options = newOptions.lastOrNull().orEmpty(),
                    loading = false,
                    error = null,
                    finalNode = null,
                )
                picker = next
                loadLevel(next)
            }
            p.project != null -> picker = PickerState(campus = p.campus)
            p.campus != null -> picker = PickerState()
            else -> picker = null
        }
    }

    fun pickNode(level: Int, node: ElectricNode) {
        val p = picker ?: return
        if (p.project == null) return
        val isActiveLevel = level == p.pathIds.size + 1
        val levelOptions = if (isActiveLevel) p.options else p.pathOptions.getOrElse(level - 1) { p.options }
        val newIds = p.pathIds.take(level - 1) + node.id
        val newNames = p.pathNames.take(level - 1) + node.name
        val newOptions = p.pathOptions.take(level - 1) + listOf(levelOptions)
        if (node.isEnd || level >= 4) {
            picker = p.copy(
                level = level,
                pathIds = newIds,
                pathNames = newNames,
                pathOptions = newOptions,
                options = levelOptions,
                loading = false,
                error = null,
                finalNode = node,
            )
        } else {
            val next = p.copy(
                level = level + 1,
                pathIds = newIds,
                pathNames = newNames,
                pathOptions = newOptions,
                options = emptyList(),
                loading = false,
                error = null,
                finalNode = null,
            )
            picker = next
            loadLevel(next)
        }
    }

    fun confirmRoom() {
        val p = picker ?: return
        val project = p.project ?: return
        val node = p.finalNode ?: return
        val room = DormRoom(
            nodeId = p.pathIds.joinToString(","),
            itemNum = project.itemNum,
            appNum = project.appNum,
            projectName = project.shortName,
            campus = p.pathNames.getOrNull(0).orEmpty(),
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
        message = "已添加 ${room.shortTitle.ifBlank { room.projectName }}，正在查询电量…"
        refreshing = true
        scope.launch {
            val ok = ElectricRepository.refreshOne(appContext, store, room)
            withContext(Dispatchers.Main) {
                reload()
                refreshing = false
                message = if (ok) "已更新" else "查询失败：${store.rooms().firstOrNull { it.nodeId == room.nodeId }?.lastError ?: "未知错误"}"
            }
        }
    }

    BackHandler(enabled = picker != null) { backOneLevel() }

    val pickerState = picker
    if (pickerState != null) {
        val allProjects = remember(apiConfig) { ElectricApi.projects(context) }
        val campuses = remember(allProjects) {
            allProjects.map { campusOf(it) }.distinct().sortedWith(pinyinDisplayComparator { it })
        }
        val campusProjects = remember(allProjects, pickerState.campus) {
            val campus = pickerState.campus
            if (campus == null) emptyList()
            else allProjects
                .filter { campusOf(it) == campus }
                .sortedWith(pinyinDisplayComparator { projectDisplayName(it) })
        }
        PickerScreen(
            state = pickerState,
            campuses = campuses,
            campusProjects = campusProjects,
            savedNodeIds = rooms.map { it.nodeId }.toSet(),
            onBack = { backOneLevel() },
            onRetry = { picker?.let { loadLevel(it) } },
            onPickCampus = { campus -> picker = PickerState(campus = campus) },
            onPickProject = { project ->
                val next = PickerState(campus = pickerState.campus, project = project, level = 1)
                picker = next
                loadLevel(next)
            },
            onPickNode = { level, node -> pickNode(level, node) },
            onConfirm = { confirmRoom() },
        )
        return
    }

    val selected: DormRoom? = rooms.firstOrNull { it.nodeId == selectedId } ?: rooms.firstOrNull()

    val kwhValue = selected?.kwh
    val animatedKwh = rememberAnimatedFloat((kwhValue ?: 0.0).toFloat())
    val lowPower = kwhValue != null && kwhValue <= 20.0
    val kwhColor = rememberAnimatedColor(
        if (lowPower) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurface,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollTopAppBar(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .verticalScroll(rememberScrollState(), overscrollEffect = null)
            .padding(top = topContentPadding)
            .padding(bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        // 当前宿舍电量大卡片
        MiuixSettingsGroup(title = "当前宿舍") {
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
                            text = "剩余电量",
                            fontSize = 15.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = selected?.displayName ?: "尚未绑定宿舍房间",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Button(onClick = { picker = PickerState() }) {
                        Text(text = if (rooms.isEmpty()) "添加宿舍" else "添加 / 切换")
                    }
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = kwhValue?.let { ElectricStore.formatKwh(animatedKwh.toDouble()) } ?: "--",
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = kwhColor,
                    )
                    Text(
                        text = " 度",
                        fontSize = 16.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Text(
                    text = when {
                        selected == null -> "点击「添加宿舍」按校区→楼栋→楼层→房间选择"
                        selected.updatedAt != null -> "更新于 ${ElectricStore.formatTime(selected.updatedAt)}"
                        else -> "暂无数据"
                    },
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                val err = selected?.lastError
                if (err != null) {
                    Text(
                        text = "上次刷新失败：$err（已保留旧数据）",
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
                            Text(text = if (loading) "刷新中…" else "刷新")
                        }
                    }
                }
            }
        }
        }

        // 多宿舍列表
        if (rooms.isNotEmpty()) {
            MiuixSettingsGroup(title = "我的宿舍") {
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
                        AnimatedItem(index = roomIndex, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                                    .pressFeedbackClickable {
                                        store.setSelected(room.nodeId)
                                        reload()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = AppSymbol.Check,
                                    contentDescription = if (isSel) "当前选中" else null,
                                    tint = if (isSel) scheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 8.dp),
                                ) {
                                    Text(
                                        text = room.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSel) FontWeight.Medium else FontWeight.Normal,
                                        color = if (isSel) scheme.onPrimaryContainer else scheme.onSurfaceContainer,
                                    )
                                    Text(
                                        text = room.kwh?.let { "剩余 ${ElectricStore.formatKwh(it)} 度" } ?: "暂无数据",
                                        fontSize = 12.sp,
                                        color = if (isSel) scheme.onPrimaryContainer.copy(alpha = 0.7f) else scheme.onSurfaceContainerVariant,
                                    )
                                }
                                Text(
                                    text = "删除",
                                    fontSize = 13.sp,
                                    color = scheme.error,
                                    modifier = Modifier
                                        .pressFeedbackClickable {
                                            store.removeRoom(room.nodeId)
                                            reload()
                                        }
                                        .padding(8.dp),
                                )
                            }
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
        MiuixSettingsGroup(title = "桌面小组件") {
        AnimatedItem(index = 2) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "在桌面显示当前宿舍剩余电量，支持多尺寸缩放、点击刷新与低电量变色。",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Button(onClick = {
                    widgetHint = requestPinWidget(context)
                }) {
                    Text(text = "添加到桌面")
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

/** 调起桌面钉小组件；失败/不支持时提示手动添加。 */
private fun requestPinWidget(context: Context): String {
    return try {
        val mgr = AppWidgetManager.getInstance(context)
        if (!mgr.isRequestPinAppWidgetSupported) {
            return "当前桌面不支持直接添加，请长按桌面空白处 → 添加小部件 → 搜索「电费」"
        }
        val provider = ComponentName(context, ElectricWidgetProvider::class.java)
        val ok = mgr.requestPinAppWidget(provider, null, null)
        if (ok) "已请求添加到桌面；如未弹出确认，请长按桌面空白处 → 添加小部件 → 选择「电费」"
        else "请在桌面长按空白处 → 添加小部件 → 找到「电费」"
    } catch (e: Exception) {
        "请在桌面长按空白处 → 添加小部件 → 找到「电费」"
    }
}


/* ============================ 选宿舍二级页面 ============================ */

/**
 * 选宿舍二级页面：MilletTopAppBar（标题「选择宿舍」+ 返回）+ 逐级下拉选择。
 * 层级：校区 → 园区（电费项目）→ 接口返回的第 1..4 级节点（片区/楼栋/楼层/房间）。
 * 所有选项按中文拼音排序；最终房间选定后需点「添加并查询电量」确认保存。
 * 不使用 layerBackdrop / 模糊采样，避免触发 RenderThread 崩溃。
 */
@Composable
private fun PickerScreen(
    state: PickerState,
    campuses: List<String>,
    campusProjects: List<ElectricProject>,
    savedNodeIds: Set<String>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPickCampus: (String) -> Unit,
    onPickProject: (ElectricProject) -> Unit,
    onPickNode: (Int, ElectricNode) -> Unit,
    onConfirm: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val scheme = MiuixTheme.colorScheme
    Scaffold(
        containerColor = scheme.background,
        contentWindowInsets = WindowInsets.systemBars
            .add(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
        topBar = {
            MilletTopAppBar(
                color = scheme.surface,
                title = "选择宿舍",
                scrollBehavior = scrollBehavior,
                contentScrolledSignal = { scrollBehavior.state.collapsedFraction > 0f },
                navigationIcon = {
                    MilletBarIconButton(
                        icon = AppSymbol.Back,
                        contentDescription = "返回",
                        onClick = onBack,
                    )
                },
            )
        },
    ) { padding ->
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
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
            // 第一级：校区；第二级：园区（电费项目）
            MiuixSettingsGroup(title = "校区与园区") {
                val campusIndex = campuses.indexOf(state.campus)
                DormDropdownRow(
                    title = "校区",
                    summary = if (state.campus == null) "请选择校区" else "按校区筛选电费项目",
                    items = campuses,
                    selectedIndex = campusIndex,
                    placeholder = "请选择校区",
                    enabled = campuses.isNotEmpty(),
                    onSelected = { index -> campuses.getOrNull(index)?.let(onPickCampus) },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = scheme.dividerLine,
                )
                val projectLabels = remember(campusProjects) { campusProjects.map { projectDisplayName(it) } }
                val selectedProject = state.project
                val projectIndex = if (selectedProject == null) -1 else campusProjects.indexOfFirst {
                    it.itemNum == selectedProject.itemNum && it.appNum == selectedProject.appNum
                }
                DormDropdownRow(
                    title = "园区",
                    summary = when {
                        state.campus == null -> "请先选择校区"
                        campusProjects.isEmpty() -> "该校区暂无可选园区"
                        selectedProject != null -> selectedProject.name
                        else -> "请选择园区"
                    },
                    items = projectLabels,
                    selectedIndex = projectIndex,
                    placeholder = if (state.campus == null) "请先选择校区" else "请选择园区",
                    enabled = state.campus != null && campusProjects.isNotEmpty(),
                    onSelected = { index -> campusProjects.getOrNull(index)?.let(onPickProject) },
                )
            }

            // 接口返回的逐级节点：每级一个下拉
            if (state.project != null) {
                MiuixSettingsGroup(title = "逐级选择") {
                    val chosenCount = state.pathIds.size
                    var rendered = 0
                    for (level in 1..4) {
                        val isChosen = level <= chosenCount
                        val isActive = level == chosenCount + 1 && state.finalNode == null
                        if (!isChosen && !isActive) continue
                        if (rendered > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = scheme.dividerLine,
                            )
                        }
                        rendered++
                        if (isChosen) {
                            val levelOptions = state.pathOptions.getOrElse(level - 1) { emptyList() }
                            val labels = levelOptions.map { it.name }
                            val selectedIndex = levelOptions.indexOfFirst { it.id == state.pathIds[level - 1] }
                            val isFinalLevel = level == chosenCount && state.finalNode != null
                            DormDropdownRow(
                                title = levelTitle(level),
                                summary = if (isFinalLevel) "已选房间，可重新选择" else "点击可重新选择",
                                items = labels,
                                selectedIndex = selectedIndex,
                                placeholder = "请选择",
                                enabled = !state.loading,
                                onSelected = { index ->
                                    levelOptions.getOrNull(index)?.let { onPickNode(level, it) }
                                },
                            )
                        } else {
                            val labels = state.options.map { it.name }
                            val activeSummary = when {
                                state.loading -> "正在加载选项…"
                                state.error != null -> "加载失败，请重试"
                                labels.isEmpty() -> "暂无可选项"
                                else -> "请选择"
                            }
                            DormDropdownRow(
                                title = levelTitle(level),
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
                                        text = "这里没有可选项，请重新选择上级",
                                        fontSize = 12.sp,
                                        color = scheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 已选路径摘要 + 确认按钮（只有选定最终房间后才能保存）
            val finalNode = state.finalNode
            val fullNodeId = state.pathIds.joinToString(",")
            val alreadySaved = finalNode != null && fullNodeId in savedNodeIds
            val pathText = remember(state.campus, state.project, state.pathNames) {
                buildList {
                    state.campus?.let { add(it) }
                    state.project?.let { add(projectDisplayName(it)) }
                    addAll(state.pathNames)
                }.joinToString(" › ")
            }
            MiuixSettingsGroup(title = "已选宿舍") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (finalNode != null) pathText else "尚未选定完整房间",
                        fontSize = 15.sp,
                        fontWeight = if (finalNode != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (finalNode != null) scheme.onSurface else scheme.onSurfaceVariantSummary,
                    )
                    Text(
                        text = when {
                            finalNode == null -> if (pathText.isBlank()) "请依次选择校区、园区并逐级选择到最终房间" else "当前进度：$pathText"
                            alreadySaved -> "该房间已保存，点击下方按钮将切换并重新查询电量"
                            else -> "点击下方按钮保存该房间并查询电量"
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
                    Text(text = "添加并查询电量")
                }
            }
        }
    }
}

/** 接口层级标题：第 1 级片区、第 2 级楼栋、第 3 级楼层、第 4 级房间。 */
private fun levelTitle(level: Int): String = when (level) {
    1 -> "第 1 级 · 片区"
    2 -> "第 2 级 · 楼栋"
    3 -> "第 3 级 · 楼层"
    4 -> "第 4 级 · 房间"
    else -> "第 $level 级"
}

/**
 * 统一样式感知下拉行：Miuix 样式使用 OverlayDropdownPreference；
 * Material 样式使用 M3 风格点击行 + DropdownMenu。
 */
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
    if (isMaterialStyle) {
        MaterialDormDropdownRow(
            title = title,
            summary = summary,
            items = items,
            selectedIndex = selectedIndex,
            placeholder = placeholder,
            enabled = enabled,
            onSelected = onSelected,
        )
    } else {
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
}

@Composable
private fun MaterialDormDropdownRow(
    title: String,
    summary: String?,
    items: List<String>,
    selectedIndex: Int,
    placeholder: String,
    enabled: Boolean,
    onSelected: (Int) -> Unit,
) {
    val cs = M3MaterialTheme.colorScheme
    val typo = M3MaterialTheme.typography
    var expanded by remember { mutableStateOf(false) }
    val canOpen = enabled && items.isNotEmpty()
    val selectedLabel = items.getOrNull(selectedIndex)
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = canOpen) { expanded = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                M3Text(
                    text = title,
                    style = typo.bodyLarge,
                    color = if (canOpen) cs.onSurface else cs.onSurface.copy(alpha = 0.38f),
                )
                if (!summary.isNullOrBlank()) {
                    M3Text(
                        text = summary,
                        style = typo.bodyMedium,
                        color = if (canOpen) cs.onSurfaceVariant else cs.onSurface.copy(alpha = 0.38f),
                        maxLines = 2,
                    )
                }
            }
            M3Text(
                text = selectedLabel ?: placeholder,
                style = typo.bodyMedium,
                color = if (selectedLabel != null) cs.primary
                else cs.onSurfaceVariant.copy(alpha = if (canOpen) 1f else 0.38f),
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
            Icon(
                imageVector = AppSymbol.Arrow,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(20.dp)
                    .rotate(90f),
            )
        }
        M3DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEachIndexed { index, item ->
                M3DropdownMenuItem(
                    text = {
                        M3Text(
                            text = item,
                            color = if (index == selectedIndex) cs.primary else cs.onSurface,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(index)
                    },
                )
            }
        }
    }
}

@Composable
private fun DropdownLoadingRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isMaterialStyle) {
            M3CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = M3MaterialTheme.colorScheme.primary,
            )
        } else {
            top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = MiuixTheme.colorScheme.primary,
            )
        }
        Text(
            text = "正在加载选项…",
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
            text = "加载失败：$error",
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
        TextButton(text = "重试", onClick = onRetry)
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
