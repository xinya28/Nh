package io.github.xinya28.Nh.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.AppState
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.auth.AuthSessionStore
import io.github.xinya28.Nh.feature.auth.AuthWebMode
import io.github.xinya28.Nh.feature.auth.UnifiedAuthWebViewDialog
import io.github.xinya28.Nh.feature.card.CardController
import io.github.xinya28.Nh.feature.card.CardStore
import io.github.xinya28.Nh.feature.schedule.ScheduleController
import io.github.xinya28.Nh.ui.util.AnimatedItem
import io.github.xinya28.Nh.ui.util.AnimatedNotice
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletTopAppBar
import io.github.xinya28.Nh.ui.component.MiuixConfirmDialog
import io.github.xinya28.Nh.ui.component.MiuixSettingsGroup
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.basic.Button as Button
import top.yukonga.miuix.kmp.basic.TextField as TextField
import top.yukonga.miuix.kmp.basic.TextButton as TextButton
import io.github.xinya28.Nh.ui.util.overScrollTopAppBar
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import kotlinx.coroutines.launch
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
    /** 从其它页面的「前往登录」跳转而来：登录流程结束（完成或关闭）后自动返回来源页。 */
    returnAfterLogin: Boolean = false,
) {
    val context = LocalContext.current
    val boundLabel = stringResource(R.string.stg_bound)
    val appContext = context.applicationContext
    val cardStore = remember { CardStore(context) }
    val authStore = remember { AuthSessionStore(context) }
    val scheduleController = remember { ScheduleController.shared(appContext) }
    val scheduleState = scheduleController.state
    val cardController = remember { CardController.shared(appContext) }
    val cardState = cardController.state
    val scope = rememberCoroutineScope()

    val studentIdField = rememberTextFieldState(initialText = state.studentId)
    val nicknameField = rememberTextFieldState(initialText = state.nickname)

    var saveFeedback by remember { mutableStateOf<String?>(null) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }

    val cardLoggedIn = cardState.loggedIn || cardStore.hasSessionPlain()
    val cardAccNum = cardState.accNum.ifBlank { cardStore.cachedAccNum() }
    val scheduleLoggedIn = scheduleState.loggedIn || authStore.scheduleLoggedIn()
    val scheduleExpired = scheduleState.sessionExpired && scheduleLoggedIn
    var showLogin by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    // 防止登录完成回调与手动关闭重复触发返回。
    val returnedAfterLogin = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val screenAlive = remember { java.util.concurrent.atomic.AtomicBoolean(true) }
    DisposableEffect(Unit) { onDispose { screenAlive.set(false) } }
    fun goBackAfterLogin() {
        if (returnAfterLogin && returnedAfterLogin.compareAndSet(false, true)) onBack()
    }

    val displayStudentId = state.studentId.ifBlank { cardStore.studentId() }
    val displayNickname = state.nickname

    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberBlurBackdrop(enableBlur)
    val blurActive = backdrop != null
    val barColor = if (blurActive) Color.Transparent else MiuixTheme.colorScheme.surface
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
        WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MiuixTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
            topBar = {
                BlurredBar(backdrop, blurActive) {
                    MilletTopAppBar(
                        color = barColor,
                        title = stringResource(R.string.stg_account_info),
                        scrollBehavior = scrollBehavior,
contentScrolledSignal = { scrollState.value > 0 },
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
                    .padding(top = 8.dp, bottom = bottomInset + 28.dp),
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
                                    else -> stringResource(R.string.stg_avatar_fallback)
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
                                    text = if (displayNickname.isBlank()) stringResource(R.string.stg_no_nickname) else displayNickname,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (displayStudentId.isBlank()) stringResource(R.string.stg_account_unbound_short) else displayStudentId,
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }

                // ---------- 账号编辑 ----------
                AnimatedItem(index = 1) {
                    MiuixSettingsGroup(title = stringResource(R.string.stg_edit_account_info)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextField(
                                state = studentIdField,
                                label = stringResource(R.string.stg_account),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TextField(
                                state = nicknameField,
                                label = stringResource(R.string.stg_nickname),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    state.saveAccount(
                                        studentId = studentIdField.text.toString().trim(),
                                        nickname = nicknameField.text.toString().trim(),
                                    )
                                    saveFeedback = context.getString(R.string.stg_saved_account_info)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(R.string.stg_save))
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
                    MiuixSettingsGroup(title = stringResource(R.string.stg_login_status)) {
                        val loginAccount = state.studentId.ifBlank { cardAccNum }.ifBlank { boundLabel }
                        ArrowPreference(
                            title = stringResource(R.string.stg_unified_login_title),
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.AuthCheck,
                                    contentDescription = null,
                                    modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                    tint = MiuixTheme.colorScheme.onBackground,
                                )
                            },
                            summary = when {
                                cardLoggedIn && scheduleLoggedIn && !scheduleExpired ->
                                    stringResource(R.string.stg_unified_login_logged_in, loginAccount)
                                cardLoggedIn || scheduleLoggedIn ->
                                    stringResource(R.string.stg_unified_login_partial)
                                else ->
                                    stringResource(R.string.stg_unified_login_not_logged_in)
                            },
                            onClick = { showLogin = true },
                        )
                    }
                }

                // ---------- 其它操作 ----------
                AnimatedItem(index = 3) {
                    MiuixSettingsGroup(title = stringResource(R.string.stg_other_actions)) {
                        if (cardLoggedIn || scheduleLoggedIn) {
                            ArrowPreference(
                                title = stringResource(R.string.stg_sign_out),
                                startAction = {
                                    Icon(
                                        imageVector = AppSymbol.AuthCheck,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = 8.dp).size(24.dp),
                                        tint = MiuixTheme.colorScheme.onBackground,
                                    )
                                },
                                summary = stringResource(R.string.stg_sign_out_summary),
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

        MiuixConfirmDialog(
        show = showLogoutConfirm,
        title = stringResource(R.string.stg_sign_out_confirm_title),
        message = stringResource(R.string.stg_sign_out_confirm_message),
        confirmText = stringResource(R.string.stg_sign_out_confirm_action),
        dismissText = stringResource(R.string.stg_cancel),
        onConfirm = {
            showLogoutConfirm = false
            CardController.shared(appContext).logout()
            ScheduleController.shared(appContext).logout()
            cardStore.logout()
            authStore.clearScheduleSession()
            actionFeedback = context.getString(R.string.stg_signed_out_feedback)
        },
        onDismiss = { showLogoutConfirm = false },
        )

        if (showLogin) {
            UnifiedAuthWebViewDialog(
                mode = AuthWebMode.Combined,
                onResult = { result ->
                    showLogin = false
                    if (result.cookies.isNotBlank()) {
                        scope.launch { scheduleController.saveSession(result.cookies) }
                    }
                    val cardConfigured = cardController.state.configured
                    if (result.etToken.isNotBlank()) {
                        // 由控制器应用级作用域接管保存 token 与刷新：即使页面立即返回/销毁，
                        // 也不会取消 loginWithWebToken，避免「token 已存但校园卡未刷新」。
                        cardController.loginWithWebTokenAsync(result.etToken, result.accNum, result.epid) { cardState ->
                            val sid = result.accNum.trim()
                                .ifBlank { cardState.accNum.trim() }
                                .ifBlank { cardState.studentId.trim() }
                            if (sid.isNotBlank() && cardState.loggedIn) {
                                state.saveAccount(studentId = sid, nickname = state.nickname)
                            }
                            // 用户在等待校园卡刷新期间已离开本页：会话仍已保存，但不再更新提示或触发返回。
                            if (!screenAlive.get()) return@loginWithWebTokenAsync
                            val cardError = cardState.error
                            val cardOk = cardState.loggedIn && cardError.isNullOrBlank()
                            val scheduleOk = scheduleController.state.loggedIn || authStore.scheduleLoggedIn()
                            actionFeedback = when {
                                cardOk && scheduleOk ->
                                    context.getString(R.string.stg_login_success_feedback)
                                cardError?.isNotBlank() == true ->
                                    cardError
                                cardOk && !scheduleOk ->
                                    context.getString(R.string.stg_login_partial_feedback)
                                else -> context.getString(R.string.stg_login_partial_feedback)
                            }
                            // 从其它页面的「前往登录」进入时，登录流程结束后自动回到来源页面。
                            goBackAfterLogin()
                        }
                    } else if (cardConfigured) {
                        // 已配置校园卡但回调未拿到 etToken：明确提示，不静默跳过。
                        actionFeedback = context.getString(R.string.auth_status_card_token_missing)
                        goBackAfterLogin()
                    } else {
                        scope.launch {
                            val scheduleOk = scheduleController.state.loggedIn || authStore.scheduleLoggedIn()
                            actionFeedback = context.getString(
                                if (scheduleOk) R.string.stg_login_success_feedback
                                else R.string.stg_login_partial_feedback
                            )
                            goBackAfterLogin()
                        }
                    }
                },
                onDismiss = {
                    showLogin = false
                    goBackAfterLogin()
                },
            )
        }
    }
}
