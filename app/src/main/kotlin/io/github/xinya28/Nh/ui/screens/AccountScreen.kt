package io.github.xinya28.Nh.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.feature.auth.AuthSessionStore
import io.github.xinya28.Nh.feature.card.CardController
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.feature.schedule.ScheduleController
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.AnimatedNotice
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.TextField as TextField
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.basic.Card

/**
 * 账号信息二级页：独立的账号展示、编辑与登录状态页（不再复用 OOBE 引导界面）。
 */
@Composable
fun AccountScreen(
    state: AppState,
    onBack: () -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val cardStore = remember { CardStore(context) }
    val authStore = remember { AuthSessionStore(context) }
    val scheduleController = remember { ScheduleController.shared(appContext) }
    val scheduleState = scheduleController.state

    val studentIdField = rememberTextFieldState(initialText = state.studentId)
    val nicknameField = rememberTextFieldState(initialText = state.nickname)

    var saveFeedback by remember { mutableStateOf<String?>(null) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }

    var cardLoggedIn by remember {
        mutableStateOf(cardStore.token().isNotBlank() && cardStore.accNum().isNotBlank())
    }
    var cardAccNum by remember { mutableStateOf(cardStore.accNum()) }
    val scheduleLoggedIn = scheduleState.loggedIn || authStore.scheduleLoggedIn()
    val scheduleExpired = scheduleState.sessionExpired && scheduleLoggedIn
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val displayStudentId = state.studentId.ifBlank { cardStore.studentId() }
    val displayNickname = state.nickname

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MiuixTheme.colorScheme.background,
            topBar = {
                BlurredBar(backdrop, blurActive) {
                    MilletTopAppBar(
                        color = barColor,
                        title = "账号信息",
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
                    .padding(top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                // ---------- 顶部账号卡片 ----------
                AnimatedItem(index = 0) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(top = 6.dp, bottom = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MiuixTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                val avatarChar = when {
                                    displayNickname.isNotBlank() -> displayNickname.take(1)
                                    displayStudentId.isNotBlank() -> displayStudentId.take(1)
                                    else -> "账"
                                }
                                Text(
                                    text = avatarChar,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onPrimary,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = displayNickname.ifBlank { "未设置昵称" },
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = displayStudentId.ifBlank { "未绑定账号" },
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }

                // ---------- 账号编辑 ----------
                AnimatedItem(index = 1) {
                    MiuixSettingsGroup(title = "编辑账号信息") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextField(
                                state = studentIdField,
                                label = "账号",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextField(
                                state = nicknameField,
                                label = "昵称",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    state.saveAccount(
                                        studentId = studentIdField.text.toString().trim(),
                                        nickname = nicknameField.text.toString().trim(),
                                    )
                                    saveFeedback = "已保存账号信息"
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "保存")
                            }
                            AnimatedNotice(visible = saveFeedback != null) {
                                Text(
                                    text = saveFeedback.orEmpty(),
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }

                // ---------- 登录状态 ----------
                AnimatedItem(index = 2) {
                    MiuixSettingsGroup(title = "登录状态") {
                        ArrowPreference(
                            title = "校园卡会话",
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.CampusCard,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            },
                            summary = if (cardLoggedIn) {
                                "已登录 · 账号 ${cardAccNum.ifBlank { "已绑定" }}"
                            } else {
                                "未登录 · 在校园卡页使用统一身份认证登录"
                            },
                            onClick = {},
                        )
                        ArrowPreference(
                            title = "课表 / 统一认证会话",
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.AuthCheck,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            },
                            summary = when {
                                scheduleExpired -> "已过期 · 请重新登录统一身份认证"
                                scheduleLoggedIn -> "已登录 · 统一认证会话有效"
                                else -> "未登录 · 在课表页使用统一身份认证登录"
                            },
                            onClick = {},
                        )
                    }
                }

                // ---------- 其它操作 ----------
                AnimatedItem(index = 3) {
                    MiuixSettingsGroup(title = "其它操作") {
                        ArrowPreference(
                            title = "重新体验启动引导",
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            },
                            summary = "再次查看欢迎页、外观、隐私与权限引导",
                            onClick = onReplayOnboarding,
                        )
                        if (cardLoggedIn || scheduleLoggedIn) {
                            ArrowPreference(
                                title = "退出登录",
                                startAction = {
                                    Icon(
                                        imageVector = AppSymbol.AuthCheck,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                        tint = MiuixTheme.colorScheme.onBackground,
                                    )
                                },
                                summary = "清除本机保存的校园卡与统一认证会话",
                                onClick = { showLogoutConfirm = true },
                            )
                        }
                        AnimatedNotice(visible = actionFeedback != null) {
                            Text(
                                text = actionFeedback.orEmpty(),
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp),
                            )
                        }
                    }
                }
            }
        }

        // 页内确认遮罩：miuix 无对应可用组件（Miuix OverlayDialog 真机不显示），Foundation 最小封装
        if (showLogoutConfirm) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showLogoutConfirm = false },
                contentAlignment = Alignment.Center,
            ) {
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
                        Text(
                            text = "退出登录？",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "将清除本机保存的校园卡会话（Token / 账号）与统一认证会话，账号与其它设置不受影响，下次使用对应功能时需重新登录。",
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = "取消",
                                onClick = { showLogoutConfirm = false },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "确认退出",
                                onClick = {
                                    showLogoutConfirm = false
                                    CardController.shared(appContext).logout()
                                    ScheduleController.shared(appContext).logout()
                                    cardStore.logout()
                                    authStore.clearScheduleSession()
                                    cardLoggedIn = false
                                    cardAccNum = ""
                                    actionFeedback = "已退出登录，本机会话已清除"
                                },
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
