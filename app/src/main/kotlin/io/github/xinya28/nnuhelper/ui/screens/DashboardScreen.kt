package io.github.xinya28.nnuhelper.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import io.github.xinya28.nnuhelper.AppState
import io.github.xinya28.nnuhelper.electric.ElectricStore
import io.github.xinya28.nnuhelper.feature.auth.AuthConfig
import io.github.xinya28.nnuhelper.feature.auth.AuthSessionStore
import io.github.xinya28.nnuhelper.feature.card.CardStore
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.config.ApiFeature
import io.github.xinya28.nnuhelper.feature.schedule.ScheduleStore
import io.github.xinya28.nnuhelper.feature.water.WaterCodeController
import io.github.xinya28.nnuhelper.net.NetworkMode
import io.github.xinya28.nnuhelper.ui.components.HeroStatus
import io.github.xinya28.nnuhelper.ui.components.InfoGroupCard
import io.github.xinya28.nnuhelper.ui.components.InfoRow
import io.github.xinya28.nnuhelper.ui.components.MiniStatCard
import io.github.xinya28.nnuhelper.ui.components.StatusHeroCard
import io.github.xinya28.nnuhelper.ui.components.pressFeedbackClickable
import io.github.xinya28.nnuhelper.ui.components.rememberTickerMillis
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.StyledCard
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.input.nestedscroll.nestedScroll
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.basic.Icon
import io.github.xinya28.nnuhelper.ui.components.StyleIconButton as IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 主页数据快照：只读本地缓存 / 已有状态，不发任何网络请求。 */
private data class DashData(
    val configured: Boolean = false,
    val loggedIn: Boolean = false,
    val account: String = "",
    val statusSubtitle: String = "",
    val scheduleLoggedIn: Boolean = false,
    val scheduleConfigured: Boolean = false,
    val todayCourses: Int = 0,
    val nextClass: String? = null,
    val cardConfigured: Boolean = false,
    val cardLoggedIn: Boolean = false,
    val balanceText: String = "--",
    val balanceSummary: String = "",
    val electricText: String = "--",
    val electricSummary: String = "",
    val casUser: String = "",
    val networkMode: String = "",
    val version: String = "",
    val configuredCount: Int = 0,
)

/** 上一次读到的主页快照（进程级缓存）：重新进入组合时先复用，避免首帧同步读盘。 */
@Volatile
private var cachedDashData: DashData? = null

/** 版本号只读一次（packageManager IPC 不在每次回到前台时重复调用）。 */
@Volatile
private var cachedVersionName: String? = null

private fun appVersionName(app: Context): String {
    cachedVersionName?.let { return it }
    val v = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull().orEmpty().ifBlank { "1.0" }
    cachedVersionName = v
    return v
}

private fun readDashData(context: Context): DashData {
    val app = context.applicationContext
    val cardStore = CardStore(app)
    val authStore = AuthSessionStore(app)
    val electricStore = ElectricStore(app)

    val scheduleConfigured = ApiConfigStore.isFeatureConfigured(app, ApiFeature.SCHEDULE)
    val cardConfigured = ApiConfigStore.isFeatureConfigured(app, ApiFeature.CARD)
    val electricConfigured = ApiConfigStore.isFeatureConfigured(app, ApiFeature.ELECTRICITY)
    val authConfigured = AuthConfig.isConfigured(AuthConfig.resolve(app))
    val configured = authConfigured || cardConfigured || scheduleConfigured || electricConfigured
    val waterConfigured = ApiConfigStore.isFeatureConfigured(app, ApiFeature.WATER)
    val configuredCount = listOf(cardConfigured, scheduleConfigured, electricConfigured, waterConfigured).count { it }

    val cardLoggedIn = cardStore.token().isNotBlank() && cardStore.accNum().isNotBlank()
    val scheduleLoggedIn = authStore.scheduleLoggedIn()
    val casUser = authStore.casUser().ifBlank { cardStore.studentId() }
    val loggedIn = cardLoggedIn || scheduleLoggedIn

    val scheduleSnap = ScheduleStore(app).load()
    val todayDate = LocalDate.now()
    val schedWeek = scheduleSnap.currentWeek(todayDate.toEpochDay())
    val today = scheduleSnap.courses.filter {
        it.dayOfWeek == todayDate.dayOfWeek.value && it.activeIn(schedWeek)
    }
    val next = today.sortedBy { it.startPeriod }.firstOrNull()
    val nextClassText = next?.let { c ->
        val start = c.startPeriod
        val end = c.endPeriod
        "${c.name} · 第${start}${if (end != start) "-$end" else ""}节"
    }

    // 校园卡余额：读取 CardStore 同文件的可选缓存键（若存在），否则显示占位。
    val cardPrefs = app.getSharedPreferences("campus_card_prefs", Context.MODE_PRIVATE)
    val cachedBalance = if (cardPrefs.contains("balance")) cardPrefs.getFloat("balance", 0f) else null
    val balanceUpdatedAt = cardPrefs.getLong("balance_updated_at", 0L)
    val balanceText: String
    val balanceSummary: String
    when {
        !cardConfigured -> {
            balanceText = "--"
            balanceSummary = "未配置"
        }
        !cardLoggedIn -> {
            balanceText = "--"
            balanceSummary = "未登录"
        }
        cachedBalance != null -> {
            balanceText = "¥%.2f".format(cachedBalance)
            balanceSummary = if (balanceUpdatedAt > 0) ElectricStore.formatTime(balanceUpdatedAt) else "已缓存"
        }
        else -> {
            balanceText = "--"
            balanceSummary = "打开校园卡刷新"
        }
    }

    val room = electricStore.selectedRoom()
    val electricText = room?.kwh?.let { "%.2f 度".format(it) } ?: "--"
    val electricSummary = when {
        room == null -> "未添加宿舍"
        room.kwh == null -> room.shortTitle.ifBlank { room.displayName } + " · 暂无数据"
        room.updatedAt != null -> room.shortTitle.ifBlank { room.displayName } + " · " + ElectricStore.formatTime(room.updatedAt)
        else -> room.shortTitle.ifBlank { room.displayName }
    }

    val version = appVersionName(app)

    val title: String
    val subtitle: String
    when {
        !configured -> {
            title = "未配置"
            subtitle = "南师大 (NNU) 接口配置缺失"
        }
        loggedIn -> {
            title = "已登录"
            subtitle = "统一身份认证 · 会话有效"
        }
        else -> {
            title = "未登录"
            subtitle = "点击登录 · 统一身份认证"
        }
    }
    val account = when {
        casUser.isNotBlank() -> "账号 $casUser"
        configured && loggedIn -> "校园服务已连接"
        else -> "尚未绑定账号"
    }

    return DashData(
        configured = configured,
        loggedIn = loggedIn,
        account = account,
        statusSubtitle = subtitle,
        scheduleLoggedIn = scheduleLoggedIn,
        scheduleConfigured = scheduleConfigured,
        todayCourses = today.size,
        nextClass = nextClassText,
        cardConfigured = cardConfigured,
        cardLoggedIn = cardLoggedIn,
        balanceText = balanceText,
        balanceSummary = balanceSummary,
        electricText = electricText,
        electricSummary = electricSummary,
        casUser = casUser,
        networkMode = NetworkMode.load(app).label,
        version = version,
        configuredCount = configuredCount,
    ).copy()
}

/**
 * 主页（第一页）：仿 millet / KernelSU HomeMiuix 排版。
 * 顶部大标题 + 绿色状态大卡 + 两张并排小卡 + 电费 / 用水码卡 + 信息分组卡。
 * 只读本地缓存与已有状态，不轮询接口（用水码由 WaterCodeController 按 TTL 自行刷新）。
 */
@Composable
fun DashboardScreen(
    scrollBehavior: ScrollBehavior,
    topContentPadding: Dp = 0.dp,
    bottomContentPadding: Dp = 24.dp,
    state: AppState,
    onOpenSettings: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenCampusCard: () -> Unit,
    onOpenElectricity: () -> Unit,
    onOpenApi: () -> Unit,
    onOpenWater: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    ApiConfigStore.bind(appContext)
    val apiConfig by ApiConfigStore.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 首帧复用进程内上次快照（没有才同步读一次），之后（回到前台 / 配置变化）在 IO 线程刷新，避免主线程读盘 + JSON 解析掉帧
    var data by remember { mutableStateOf(cachedDashData ?: readDashData(appContext)) }
    LaunchedEffect(revision, apiConfig, state.studentId) {
        val next = withContext(Dispatchers.IO) { readDashData(appContext) }
        cachedDashData = next
        if (next != data) data = next
    }
    val scheme = MiuixTheme.colorScheme

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .scrollEndHaptic()
            .overScrollTopAppBar(scrollBehavior)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        overscrollEffect = null,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topContentPadding, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 照搬 millet HomeScreenMiuix：首项留 0dp 占位（大标题由顶栏承担）
        item {
            Spacer(Modifier.height(0.dp))
        }

        item {
            val hero = when {
                !data.configured -> HeroStatus.NotConfigured
                data.loggedIn -> HeroStatus.LoggedIn
                else -> HeroStatus.LoggedOut
            }
            StatusHeroCard(
                status = hero,
                title = when (hero) {
                    HeroStatus.NotConfigured -> "未配置"
                    HeroStatus.LoggedIn -> "已登录"
                    HeroStatus.LoggedOut -> "未登录"
                },
                account = data.account,
                subtitle = data.statusSubtitle,
                badge = when (hero) {
                    HeroStatus.LoggedIn -> "NNU"
                    HeroStatus.NotConfigured -> "未配置"
                    HeroStatus.LoggedOut -> "未绑定"
                },
                onClick = {
                    when {
                        data.loggedIn -> onOpenSettings()
                        else -> onOpenCampusCard()
                    }
                },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val courseValue = when {
                    !data.scheduleConfigured -> "--"
                    !data.scheduleLoggedIn -> "--"
                    data.todayCourses > 0 -> "${data.todayCourses} 节"
                    else -> "--"
                }
                val courseSummary = when {
                    !data.scheduleConfigured -> "接口未配置"
                    !data.scheduleLoggedIn -> "未登录课表"
                    data.nextClass != null -> data.nextClass.orEmpty()
                    data.todayCourses == 0 -> "今日无课 · 点击查看"
                    else -> "点击查看课表"
                }
                MiniStatCard(
                    label = "课程状态",
                    value = courseValue,
                    summary = courseSummary,
                    onClick = onOpenSchedule,
                    modifier = Modifier.weight(1f),
                )
                MiniStatCard(
                    label = "校园卡余额",
                    value = data.balanceText,
                    summary = data.balanceSummary,
                    onClick = onOpenCampusCard,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            StyledCard(
                modifier = Modifier.fillMaxWidth().pressFeedbackClickable(onClick = onOpenElectricity),
                insideMargin = PaddingValues(0.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = AppSymbol.Electricity,
                        contentDescription = "宿舍电费",
                        modifier = Modifier.padding(end = 12.dp).size(24.dp),
                        tint = scheme.onSurface,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "宿舍电费余额",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariantSummary,
                        )
                        Text(
                            text = data.electricText,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Text(
                            text = data.electricSummary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = scheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(top = 2.dp),
                            maxLines = 1,
                        )
                    }
                    Icon(
                        imageVector = AppSymbol.Arrow,
                        contentDescription = "进入电费",
                        modifier = Modifier.size(20.dp),
                        tint = scheme.onSurfaceContainerVariant,
                    )
                }
            }
        }

        item {
            WaterCodeCard(onOpenWater = onOpenWater)
        }

        item {
            InfoGroupCard {
                InfoRow(
                    icon = AppSymbol.AuthCheck,
                    title = "统一认证状态",
                    value = when {
                        !data.configured -> "未配置"
                        data.loggedIn -> "已登录" + if (data.casUser.isNotBlank()) "（${data.casUser}）" else ""
                        else -> "未登录"
                    },
                )
                InfoRow(
                    icon = AppSymbol.Info,
                    title = "接口配置",
                    value = if (data.configured) "已配置（NNU）" else "未配置",
                )
                InfoRow(
                    icon = AppSymbol.Settings,
                    title = "网络模式",
                    value = data.networkMode,
                )
                InfoRow(
                    icon = AppSymbol.Info,
                    title = "版本",
                    value = "NNU Helper ${data.version} · ${state.uiStyle.label}",
                    bottomPadding = 0.dp,
                )
            }
        }
    }
}

/**
 * 用水码卡片：读取 WaterCodeController 的 StateFlow（定期按 TTL 刷新），
 * 本地每秒更新剩余有效时间倒计时；不额外发网络请求。
 */
@Composable
private fun WaterCodeCard(onOpenWater: () -> Unit) {
    val context = LocalContext.current
    val scheme = MiuixTheme.colorScheme
    val state by WaterCodeController.state.collectAsState()
    // 低开销时钟：整秒更新，且只有倒计时那一行读 ticker.value，不再整卡每秒重组
    val ticker = rememberTickerMillis(1000L)
    LaunchedEffect(Unit) {
        WaterCodeController.start(context)
    }
    val expireAt = state.expireAtMillis
    val code = state.code
    val expired by remember(code, expireAt) {
        derivedStateOf { code != null && expireAt != null && ticker.value >= expireAt }
    }
    val needAcquire = state.needAcquire || (code == null && state.fetchedAtMillis != null && !state.loading)
    val valueText = when {
        !state.configured -> "未配置"
        code != null -> if (code.length == 8) "${code.take(4)} ${code.drop(4)}" else code
        needAcquire -> "需获取"
        else -> "--"
    }
    val staticSummary: String? = when {
        !state.configured -> "未配置"
        code == null && state.loading -> "正在查询…"
        code == null && state.needsCardLogin -> state.error ?: "请先登录校园卡"
        code == null && needAcquire -> state.error ?: "请到生活用水页点击获取"
        code == null -> state.error ?: "尚未获取到用水码"
        expired -> if (state.loading) "已过期 · 正在刷新…" else "已过期 · 点击刷新"
        else -> null // 有剩余时间：由叶子节点读时钟
    }
    StyledCard(
        modifier = Modifier
            .fillMaxWidth()
            .pressFeedbackClickable { onOpenWater() },
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "用水码",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = scheme.onSurfaceVariantSummary,
                )
                Text(
                    text = valueText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = if (code != null) FontFamily.Monospace else null,
                    color = when {
                        !state.configured -> scheme.disabledOnSurface
                        expired -> scheme.onSurface.copy(alpha = 0.45f)
                        else -> scheme.onSurface
                    },
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                )
                if (staticSummary != null) {
                    Text(
                        text = staticSummary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (expired && state.configured) scheme.error else scheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 1,
                    )
                } else {
                    WaterCardCountdown(
                        expireAt = expireAt!!,
                        ticker = ticker,
                        loading = state.loading,
                    )
                }
            }
            if (state.configured) {
                IconButton(onClick = { WaterCodeController.refresh(force = true) }) {
                    Icon(
                        imageVector = AppSymbol.Refresh,
                        contentDescription = "刷新用水码",
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** 用水码剩余时间行（叶子节点）：每秒只重组这一行。 */
@Composable
private fun WaterCardCountdown(
    expireAt: Long,
    ticker: State<Long>,
    loading: Boolean,
) {
    val scheme = MiuixTheme.colorScheme
    val sec = ((expireAt - ticker.value) / 1000L).coerceAtLeast(0L)
    Text(
        text = "有效剩余 " + formatWaterRemain(sec) + if (loading) " · 刷新中…" else "",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = scheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(top = 2.dp),
        maxLines = 1,
    )
}
