package io.github.xinya28.nnuhelper.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.BuildConfig
import io.github.xinya28.nnuhelper.R
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletSmallTopAppBar
import io.github.xinya28.nnuhelper.ui.components.StatusTagMiuix
import io.github.xinya28.nnuhelper.ui.components.effect.BgEffectBackground
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalReduceMotion
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.util.AboutPhoneUtils
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.HtmlViewer
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.SecurityStatus
import top.yukonga.miuix.kmp.icon.symbol.SuperXiaoai
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private enum class AboutPage { Main, Licenses, Repo, Privacy }

private const val REPO_URL = "https://github.com/xinya28/Nh"
private const val API_REPO_URL = "https://github.com/xinya28/njnu-app-api"

private data class LicenseProject(
    val name: String,
    val license: String,
    val author: String,
    val description: String,
    val url: String,
)

private data class LicenseSection(
    val id: String,
    val title: String,
    val projects: List<LicenseProject>,
)

private val LICENSE_SECTIONS = listOf(
    LicenseSection(
        id = "ui",
        title = "界面与基础开发库",
        projects = listOf(
            LicenseProject(
                name = "Miuix",
                license = "Apache-2.0",
                author = "yukonga (compose-miuix-ui)",
                description = "小米 HyperOS 风格的 Compose Multiplatform UI 组件库",
                url = "https://github.com/compose-miuix-ui/miuix",
            ),
            LicenseProject(
                name = "AndroidX & Jetpack Compose",
                license = "Apache-2.0",
                author = "Google LLC",
                description = "官方声明式 UI 工具包与系统扩展库",
                url = "https://github.com/androidx/androidx",
            ),
            LicenseProject(
                name = "Kotlin",
                license = "Apache-2.0",
                author = "JetBrains",
                description = "主体开发语言及协程基础设施",
                url = "https://github.com/JetBrains/kotlin",
            ),
            LicenseProject(
                name = "Roboto Flex",
                license = "OFL-1.1",
                author = "Google",
                description = "应用图标字形来源",
                url = "https://github.com/googlefonts/roboto-flex",
            ),
        ),
    ),
    LicenseSection(
        id = "reference",
        title = "参考项目",
        projects = listOf(
            LicenseProject(
                name = "XMillet",
                license = "GPL-3.0",
                author = "univers629",
                description = "界面布局与 Miuix 组件参考",
                url = "https://github.com/univers629/XMillet",
            ),
            LicenseProject(
                name = "KernelSU",
                license = "GPL-3.0",
                author = "tiann",
                description = "Miuix 管理器界面与主题设置参考",
                url = "https://github.com/tiann/KernelSU",
            ),
            LicenseProject(
                name = "Nexio 课程表",
                license = "AGPL-3.0",
                author = "HaoZai000",
                description = "课表页周视图与课程卡片样式参考",
                url = "https://github.com/HaoZai000/NexioSchedule",
            ),
            LicenseProject(
                name = "ClassIsland",
                license = "GPL-3.0",
                author = "ClassIsland",
                description = "README 文档结构与版式参考",
                url = "https://github.com/ClassIsland/ClassIsland",
            ),
            LicenseProject(
                name = "HyperCeiler",
                license = "AGPL-3.0",
                author = "ReChronoRain",
                description = "OS3 OOBE 光效背景与设备信息读取逻辑参考",
                url = "https://github.com/ReChronoRain/HyperCeiler",
            ),
            LicenseProject(
                name = "InstallerX-Revived",
                license = "GPL-3.0",
                author = "wxxsfxyzm",
                description = "关于页滚动折叠与 Miuix 关于页规范参考",
                url = "https://github.com/wxxsfxyzm/InstallerX-Revived",
            ),
        ),
    ),
)

private val PRIVACY_ITEMS = listOf(
    "所有个人数据（账号、课表、电费房间等）仅保存在本机应用私有目录。",
    "登录凭据使用 Android Keystore 加密存储，不保存明文、不上传第三方。",
    "不保存统一认证密码，登录在系统/学校页面完成。",
    "网络、网络状态权限仅用于访问学校官方接口与网络诊断；通知权限仅用于提醒。",
    "权限可随时在系统设置中关闭，不影响其它功能使用。",
)

@Composable
fun AboutScreen(onBack: () -> Unit) {
    var page by remember { mutableStateOf(AboutPage.Main) }
    val reduceMotion = LocalReduceMotion.current
    BackHandler(enabled = page != AboutPage.Main) { page = AboutPage.Main }
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                // 进入子页从右侧轻滑入、返回主界面反向滑出，与 OOBE 转场风格一致
                val forward = targetState.ordinal > initialState.ordinal
                val dir = if (forward) 1 else -1
                val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(260, easing = FastOutSlowInEasing)
                val fadeSpec = tween<Float>(220, easing = FastOutSlowInEasing)
                (slideInHorizontally(slideSpec) { fullWidth -> fullWidth / 8 * dir } + fadeIn(fadeSpec)) togetherWith
                    (slideOutHorizontally(slideSpec) { fullWidth -> -fullWidth / 8 * dir } + fadeOut(fadeSpec))
            }
        },
        label = "aboutPage",
    ) { target ->
        when (target) {
            AboutPage.Main -> AboutMainPage(
                onBack = onBack,
                onOpenLicenses = { page = AboutPage.Licenses },
                onOpenRepo = { page = AboutPage.Repo },
                onOpenPrivacy = { page = AboutPage.Privacy },
            )
            AboutPage.Licenses -> AboutLicensesPage(
                onBack = { page = AboutPage.Main },
            )
            AboutPage.Repo -> AboutRepoPage(
                onBack = { page = AboutPage.Main },
            )
            AboutPage.Privacy -> AboutPrivacyPage(
                onBack = { page = AboutPage.Main },
            )
        }
    }
}

/**
 * 关于主界面（照搬 XMillet AboutScreenMiuix）：
 * - 只有主界面具备沉浸式状态栏与动态背景光效，下滑滚动时动效淡出；
 * - 图标区域无背景卡片、无外层光圈，居中呈现动态色彩 Logo、标题与版本号；
 * - 所有卡片为标准 Miuix 透光卡片，卡片内不同行自然排列，无横线分割；
 * - 卡片每行左侧图标无多余高亮配色，与普通行保持一致。
 */
@Composable
private fun AboutMainPage(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenRepo: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val isDark = colorScheme.surface.luminance() < 0.5f
    // 统一模糊开关只影响卡片等毛玻璃；Logo 与标题承载 Logo Blend，属于品牌区，
    // 恒保留采样，否则关闭模糊后这两处会退化成纯白/纯色，和设计的流光断层。
    val logoBackdrop = rememberBlurBackdrop(enableBlur = true)
    val backdrop = if (LocalEnableBlur.current) logoBackdrop else null
    // 顶栏另用一层采样源：它必须录到整页内容（动态背景 + Logo + 列表），
    // 否则渐进模糊只有一层平滑渐变可采，看起来就像「高透明度高斯模糊」而不是顶部实、向下渐隐。
    // Logo 采样 [logoBackdrop]，卡片采样受开关控制的 [backdrop]（同一实例，只录一次）。
    val barBackdrop = rememberBlurBackdrop(LocalEnableBlur.current)

    val versionLabel = remember { "${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})" }
    val deviceModel = remember { AboutPhoneUtils.getDeviceModel() }
    val androidVersion = remember { AboutPhoneUtils.getAndroidVersion() }
    val osVersion = remember { AboutPhoneUtils.getOsVersion() }

    val lazyListState = rememberLazyListState()
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    var logoHeightPx by remember { mutableIntStateOf(0) }
    var logoHeightDp by remember { mutableStateOf(260.dp) }
    // 弹性回弹位移（px，内容被向上拽时为负）。大最小宽度下列表几乎滚不动，拖动产生的位移
    // 不计入 firstVisibleItemScrollOffset，只读滚动偏移会导致头部被内容压住时不渐隐。
    var overscrollPx by remember { mutableFloatStateOf(0f) }

    // 滚动进度：0f = 停留在顶部，1f = 头部区域完全收起。
    // 分母取占位项（见下方 logoSpacer）的实际高度，与 InstallerX 的 MiuixAboutPage 同一口径。
    val scrollProgressState = remember {
        derivedStateOf {
            if (logoHeightPx <= 0) {
                0f
            } else {
                val index = lazyListState.firstVisibleItemIndex
                val offset = if (index > 0) {
                    logoHeightPx
                } else {
                    lazyListState.firstVisibleItemScrollOffset - overscrollPx
                }
                (offset.toFloat() / logoHeightPx).coerceIn(0f, 1f)
            }
        }
    }
    val scrollProgress by scrollProgressState
    // 顶栏整页采样源的开关：只有头部开始收起（顶栏真正会显形）时才录整页，
    // 避免静态首屏白白多付一层离屏渲染。
    val recordBarBackdrop by remember {
        derivedStateOf {
            scrollProgressState.value > 0f || lazyListState.canScrollBackward
        }
    }
    // 三段错峰窗口：版本号 5%→20%、标题 20%→35%、图标 35%→50%，到占位项的一半时收满。
    // 只在 graphicsLayer 的绘制阶段读取（不要提前求值），否则每滚动一像素都会触发重组。
    fun collapseProgress(start: Float): Float =
        ((scrollProgressState.value - start) / 0.15f).coerceIn(0f, 1f)

    val displayCutoutInsets = WindowInsets.displayCutout.asPaddingValues()
    val horizontalSafeInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()

    // 入场动画：Logo / 标题 / 卡片错峰淡入并轻微上移（与设置页 AnimatedItem 风格一致）
    val reduceMotion = LocalReduceMotion.current
    val enter = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            enter.snapTo(1f)
        } else {
            enter.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
    }
    fun aboutReveal(startFraction: Float): Modifier = Modifier.graphicsLayer {
        val p = ((enter.value - startFraction) / (1f - startFraction)).coerceIn(0f, 1f)
        val eased = 1f - (1f - p) * (1f - p)
        alpha = eased
        translationY = (1f - eased) * 24.dp.toPx()
    }

    val logoBlend = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0xE6A1A1A1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4DE6E6E6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xFF1AF500), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xCC4A4A4A), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xFF4F4F4F), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xFF1AF200), BlurBlendMode.Lab),
            )
        }
    }

    Scaffold(
        topBar = {
            // 与设置/应用策略等子页共用同一套 BlurredBar + 玻璃按钮实现：
            // 开启渐进式模糊时顶栏自顶部向下渐隐模糊，返回键在页面滚过顶部后才浮起圆形液态玻璃；
            // 高斯模糊档位由 BlurredBar 叠整块毛玻璃；关闭模糊时回退为纯色（未滚动仍保持透明）。
            // 背景带完全交给库自己的滚动遮罩（maskProgress）控制显隐，
            // 不再额外乘一层「滚动进度」，否则头部收起期间会把实底带乘没，只剩一层很淡的高斯雾。
            BlurredBar(barBackdrop, blurActive = barBackdrop != null && scrollProgress >= 1f) {
                MilletSmallTopAppBar(
                    title = "关于",
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { lazyListState.canScrollBackward },
                    color = when {
                        scrollProgress < 1f -> colorScheme.surface.copy(alpha = 0f)
                        LocalEnableBlur.current -> Color.Transparent
                        else -> colorScheme.surface
                    },
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        val listContentPadding = PaddingValues(
            start = horizontalSafeInsets.calculateStartPadding(layoutDirection) + displayCutoutInsets.calculateLeftPadding(layoutDirection),
            top = innerPadding.calculateTopPadding(),
            end = horizontalSafeInsets.calculateEndPadding(layoutDirection) + displayCutoutInsets.calculateRightPadding(layoutDirection),
            bottom = innerPadding.calculateBottomPadding() + 32.dp,
        )

        val logoPadding = PaddingValues(
            top = innerPadding.calculateTopPadding() + 24.dp,
            start = horizontalSafeInsets.calculateStartPadding(layoutDirection) + displayCutoutInsets.calculateLeftPadding(layoutDirection),
            end = horizontalSafeInsets.calculateEndPadding(layoutDirection) + displayCutoutInsets.calculateRightPadding(layoutDirection),
        )

        BgEffectBackground(
            dynamicBackground = true,
            isOs3Effect = true,
            // 两层采样源：背景 Spacer 录制 [backdrop]（供 Logo 的 textureBlur 自采样）；
            // 整页这一层录制 [barBackdrop]，只给顶栏的渐进模糊用，能采到 Logo 与列表内容的渐隐。
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (recordBarBackdrop && barBackdrop != null) {
                        Modifier.layerBackdrop(barBackdrop)
                    } else {
                        Modifier
                    },
                ),
            // Logo 恒需采样源，所以这一层始终录制；卡片是否显示毛玻璃由 [backdrop] 决定。
            bgModifier = logoBackdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier,
            effectBackground = true,
            isFullSize = true,
            isDarkTheme = isDark,
            alpha = { (1f - scrollProgress).coerceIn(0f, 1f) },
        ) {
            // 居中 Logo 与标题区域（无背景卡片、无外层光圈、动态流光上色）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aboutReveal(0f)
                    .padding(
                        top = logoPadding.calculateTopPadding() + 52.dp,
                        start = logoPadding.calculateStartPadding(layoutDirection),
                        end = logoPadding.calculateEndPadding(layoutDirection),
                    )
                    .onSizeChanged { size ->
                        with(density) { logoHeightDp = size.height.toDp() }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(width = 80.dp, height = 90.dp),
                ) {
                    if (logoBackdrop != null) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_oobe_logo),
                            modifier = Modifier
                                .size(width = 80.dp, height = 90.dp)
                                .graphicsLayer {
                                    val progress = collapseProgress(0.35f)
                                    alpha = 1f - progress
                                    scaleX = 1f - progress * 0.05f
                                    scaleY = 1f - progress * 0.05f
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .textureBlur(
                                    backdrop = logoBackdrop,
                                    // 用图形自身的 alpha 当遮罩，不再叠一层圆角矩形窗口
                                    shape = RectangleShape,
                                    blurRadius = BlurDefaults.BlurRadius,
                                    noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                    colors = BlurDefaults.blurColors(blendColors = logoBlend),
                                    contentBlendMode = BlendMode.DstIn,
                                    enabled = true,
                                ),
                            contentDescription = null,
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_oobe_logo),
                            modifier = Modifier
                                .size(width = 80.dp, height = 90.dp)
                                .graphicsLayer {
                                    val progress = collapseProgress(0.35f)
                                    alpha = 1f - progress
                                    scaleX = 1f - progress * 0.05f
                                    scaleY = 1f - progress * 0.05f
                                },
                            // 无模糊采样时用 Logo Blend 的固有色，不跟动态取色走
                            colorFilter = ColorFilter.tint(if (isDark) Color(0xFFE6E6E6) else Color(0xFF4A4A4A)),
                            contentDescription = "NNU Helper",
                        )
                    }
                }

                Text(
                    modifier = Modifier
                        .padding(top = 16.dp, bottom = 4.dp)
                        .graphicsLayer {
                            val progress = collapseProgress(0.20f)
                            alpha = 1f - progress
                            scaleX = 1f - progress * 0.05f
                            scaleY = 1f - progress * 0.05f
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .then(
                            if (logoBackdrop != null) {
                                Modifier.textureBlur(
                                    backdrop = logoBackdrop,
                                    shape = RoundedCornerShape(16.dp),
                                    blurRadius = BlurDefaults.BlurRadius,
                                    noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                    colors = BlurDefaults.blurColors(blendColors = logoBlend),
                                    contentBlendMode = ComposeBlendMode.DstIn,
                                    enabled = true,
                                )
                            } else {
                                Modifier
                            },
                        ),
                    text = "NNU Helper",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 35.sp,
                    letterSpacing = 0.sp,
                    // 与 miuix example 的 Logo Blend 口径一致：有模糊时压在流光上，无模糊时用固有色，
                    // 都不跟随动态取色，避免标题被染成主题色。
                    color = if (isDark) Color(0xFFE6E6E6) else Color(0xFF4A4A4A),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val progress = collapseProgress(0.05f)
                            alpha = 1f - progress
                            scaleX = 1f - progress * 0.05f
                            scaleY = 1f - progress * 0.05f
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        color = colorScheme.onSurfaceVariantSummary,
                        text = versionLabel,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            val onOverscrollChanged: (Float) -> Unit = remember(topAppBarScrollBehavior) {
                { offset ->
                    overscrollPx = offset
                    topAppBarScrollBehavior.state.overscrollOffset = offset
                }
            }
            // 内容列表区域（卡片透光、纯净无边框、无行间横线）
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = onOverscrollChanged)
                    .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                contentPadding = listContentPadding,
                overscrollEffect = null,
            ) {
                item(key = "logoSpacer") {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(
                                logoHeightDp + 52.dp + logoPadding.calculateTopPadding() - listContentPadding.calculateTopPadding() + 126.dp,
                            )
                            .onSizeChanged { size ->
                                logoHeightPx = size.height
                            },
                    )
                }

                // 系统与环境卡片
                item {
                    Column(modifier = Modifier.fillMaxWidth().aboutReveal(0.18f)) {
                    SmallTitle(text = "系统与环境")
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        BasicComponent(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.MyDevice),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp),
                                    tint = colorScheme.onSurface,
                                )
                            },
                            title = "设备型号",
                            summary = deviceModel,
                        )
                        BasicComponent(
                            startAction = {
                                Icon(
                                    imageVector = AppSymbol.Info,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp),
                                    tint = colorScheme.onSurface,
                                )
                            },
                            title = "Android 版本",
                            summary = androidVersion,
                        )
                        BasicComponent(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.SuperXiaoai),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp),
                                    tint = colorScheme.onSurface,
                                )
                            },
                            title = "OS 版本",
                            summary = osVersion,
                        )
                    }
                    }
                }

                // 核心功能子页入口
                item {
                    Column(modifier = Modifier.fillMaxWidth().aboutReveal(0.32f)) {
                    SmallTitle(text = "内容与许可")
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Document),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp),
                                    tint = colorScheme.onSurface,
                                )
                            },
                            title = "开源代码许可",
                            summary = "致敬开源社区 · 第三方组件许可",
                            onClick = onOpenLicenses,
                        )
                        ArrowPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.HtmlViewer),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp),
                                    tint = colorScheme.onSurface,
                                )
                            },
                            title = "开源地址",
                            summary = REPO_URL,
                            onClick = onOpenRepo,
                        )
                        ArrowPreference(
                            startAction = {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.SecurityStatus),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp),
                                    tint = colorScheme.onSurface,
                                )
                            },
                            title = "隐私说明",
                            summary = "数据仅保存在本机 · 不保存统一认证密码",
                            onClick = onOpenPrivacy,
                        )
                    }
                    }
                }

                // 页脚版权
                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Copyright © 2026 NNU Helper Project. All rights reserved.",
                        fontSize = 12.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aboutReveal(0.45f)
                            .padding(horizontal = 24.dp),
                    )
                }
            }
        }
    }
}

/**
 * 子页一：开源代码许可（照搬 XMillet AboutLicensesScreenMiuix）：
 * - 无背景光效；
 * - 按「界面与基础开发库 / 参考项目」两组划分，与本应用实际依赖和源码来源一致；
 * - 整张卡片作为点击跳转项，直接打开浏览器访问项目主页，无额外按钮；
 * - 标准 Miuix 卡片，无行间分割线与外边框。
 */
@Composable
private fun AboutLicensesPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val licensesListState = rememberLazyListState()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)

    val licenseSections = LICENSE_SECTIONS

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive = backdrop != null) {
                MilletSmallTopAppBar(
                    title = "开源代码许可",
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { licensesListState.canScrollBackward },
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        val onLicensesOverscroll: (Float) -> Unit = remember(topAppBarScrollBehavior) {
            { topAppBarScrollBehavior.state.overscrollOffset = it }
        }
        LazyColumn(
            state = licensesListState,
            modifier = Modifier
                .fillMaxSize()
                // 同上：采样源必须挂在列表上，顶栏才采得到滚动内容。
                .then(backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = onLicensesOverscroll)
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            overscrollEffect = null,
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    BasicComponent(
                        startAction = {
                            Icon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.SecurityStatus),
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp),
                                tint = colorScheme.onSurface,
                            )
                        },
                        title = "致敬开源社区",
                        summary = "NNU Helper 的构建与界面交互离不开以下开源项目与上游库，点击卡片可跳转对应项目主页。"
                    )
                }
            }

            licenseSections.forEach { section ->
                item(key = "section_${section.id}") {
                    SmallTitle(text = section.title)
                }
                items(
                    count = section.projects.size,
                    key = { index -> "${section.id}_${section.projects[index].name}" }
                ) { index ->
                    val project = section.projects[index]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 10.dp),
                        onClick = {
                            openUrlInBrowser(context, project.url)
                        },
                        pressFeedbackType = PressFeedbackType.Sink,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = project.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.5.sp,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusTagMiuix(
                                    label = project.license,
                                    backgroundColor = colorScheme.surfaceVariant,
                                    contentColor = colorScheme.onSurfaceVariantSummary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "维护者：${project.author}",
                                fontSize = 12.5.sp,
                                color = colorScheme.onSurfaceVariantSummary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = project.description,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = colorScheme.onSurfaceVariantSummary
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = project.url,
                                fontSize = 12.sp,
                                color = colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 子页二：开源地址（照搬 XMillet AboutRepoScreenMiuix，删除捐赠区）：
 * - 无背景光效；
 * - 整张卡片触发跳转浏览器与网址，无额外按钮；
 * - 标准 Miuix 卡片，无行间分割线与外边框。
 */
@Composable
private fun AboutRepoPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val repoListState = rememberLazyListState()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val repoUrl = REPO_URL

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive = backdrop != null) {
                MilletSmallTopAppBar(
                    title = "开源地址",
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { repoListState.canScrollBackward },
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        val onRepoOverscroll: (Float) -> Unit = remember(topAppBarScrollBehavior) {
            { topAppBarScrollBehavior.state.overscrollOffset = it }
        }
        LazyColumn(
            state = repoListState,
            modifier = Modifier
                .fillMaxSize()
                // 同上：采样源必须挂在列表上，顶栏才采得到滚动内容。
                .then(backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = onRepoOverscroll)
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            overscrollEffect = null,
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                    onClick = {
                        openUrlInBrowser(context, repoUrl)
                    },
                    pressFeedbackType = PressFeedbackType.Sink,
                ) {
                    ArrowPreference(
                        title = "NNU Helper 源代码仓库",
                        summary = repoUrl,
                        startAction = {
                            Icon(
                                painter = rememberSymbolPainter(MiuixIcons.Symbol.HtmlViewer),
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp),
                                tint = colorScheme.onSurface
                            )
                        },
                        onClick = {
                            openUrlInBrowser(context, repoUrl)
                        }
                    )
                }
            }

            item {
                SmallTitle(text = "项目概览")
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    BasicComponent(
                        title = "开源协议",
                        summary = "GNU General Public License v3.0 (GPL-3.0)"
                    )
                    BasicComponent(
                        title = "核心技术栈",
                        summary = "Kotlin · Jetpack Compose · Miuix · Material 3"
                    )
                    BasicComponent(
                        title = "开发理念",
                        summary = "面向南京师范大学的校园助手：一个 App 聚合课表、校园卡、电费与用水码，界面支持 Miuix 与 Material 3 双样式，数据仅保存在本机。"
                    )
                    BasicComponent(
                        title = "相关仓库",
                        summary = "njnu-app-api · $API_REPO_URL"
                    )
                }
            }
        }
    }
}

/**
 * 子页三：隐私说明（沿用本应用隐私说明文字，套用 XMillet 风格子页壳）。
 */
@Composable
private fun AboutPrivacyPage(
    onBack: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val privacyListState = rememberLazyListState()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive = backdrop != null) {
                MilletSmallTopAppBar(
                    title = "隐私说明",
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { privacyListState.canScrollBackward },
                    navigationIcon = {
                        MilletBarIconButton(
                            icon = AppSymbol.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                        )
                    },
                )
            }
        },
    ) { innerPadding ->
        val onPrivacyOverscroll: (Float) -> Unit = remember(topAppBarScrollBehavior) {
            { topAppBarScrollBehavior.state.overscrollOffset = it }
        }
        LazyColumn(
            state = privacyListState,
            modifier = Modifier
                .fillMaxSize()
                .then(backdrop?.let { Modifier.layerBackdrop(it) } ?: Modifier)
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = onPrivacyOverscroll)
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            overscrollEffect = null,
        ) {
            item {
                SmallTitle(text = "数据与权限")
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PRIVACY_ITEMS.forEach { itemText ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(5.dp)
                                        .background(colorScheme.primary, CircleShape),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = itemText,
                                    color = colorScheme.onSurface.copy(alpha = 0.92f),
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun openUrlInBrowser(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "无法打开浏览器：${it.message.orEmpty()}", Toast.LENGTH_SHORT).show()
    }
}
