package io.github.xinya28.Nh.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.Nh.BuildConfig
import io.github.xinya28.Nh.R
import io.github.xinya28.Nh.feature.update.UpdateController
import io.github.xinya28.Nh.feature.update.UpdateMode
import io.github.xinya28.Nh.ui.util.AppStrings
import io.github.xinya28.Nh.ui.util.BlurredBar
import io.github.xinya28.Nh.ui.util.BarIconButton
import io.github.xinya28.Nh.ui.util.MilletSmallTopAppBar
import io.github.xinya28.Nh.ui.component.StatusTagMiuix
import io.github.xinya28.Nh.ui.component.effect.BgEffectBackground
import io.github.xinya28.Nh.ui.util.rememberBlurBackdrop
import io.github.xinya28.Nh.ui.component.XMilletIcons
import io.github.xinya28.Nh.ui.icons.AppSymbol
import io.github.xinya28.Nh.ui.theme.LocalReduceMotion
import io.github.xinya28.Nh.ui.theme.miuixFadeTween
import io.github.xinya28.Nh.ui.theme.LocalEnableBlur
import io.github.xinya28.Nh.ui.util.AboutPhoneUtils
import io.github.xinya28.Nh.ui.util.AppVersion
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

private val LICENSE_SECTIONS: List<LicenseSection>
    get() = listOf(
    LicenseSection(
        id = "ui",
        title = AppStrings.get(R.string.stg_about_sec_ui),
        projects = listOf(
            LicenseProject(
                name = "Miuix",
                license = "Apache-2.0",
                author = "yukonga (compose-miuix-ui)",
                description = AppStrings.get(R.string.stg_lic_miuix_desc),
                url = "https://github.com/compose-miuix-ui/miuix",
            ),
            LicenseProject(
                name = "AndroidX & Jetpack Compose",
                license = "Apache-2.0",
                author = "Google LLC",
                description = AppStrings.get(R.string.stg_lic_androidx_desc),
                url = "https://github.com/androidx/androidx",
            ),
            LicenseProject(
                name = "Kotlin",
                license = "Apache-2.0",
                author = "JetBrains",
                description = AppStrings.get(R.string.stg_lic_kotlin_desc),
                url = "https://github.com/JetBrains/kotlin",
            ),
            LicenseProject(
                name = "ZXing Core",
                license = "Apache-2.0",
                author = "ZXing",
                description = AppStrings.get(R.string.stg_lic_zxing_desc),
                url = "https://github.com/zxing/zxing",
            ),
            LicenseProject(
                name = "Roboto Flex",
                license = "OFL-1.1",
                author = "Google",
                description = AppStrings.get(R.string.stg_lic_roboto_desc),
                url = "https://github.com/googlefonts/roboto-flex",
            ),
        ),
    ),
    LicenseSection(
        id = "reference",
        title = AppStrings.get(R.string.stg_about_sec_reference),
        projects = listOf(
            LicenseProject(
                name = "XMillet",
                license = "GPL-3.0",
                author = "univers629",
                description = AppStrings.get(R.string.stg_lic_xmillet_desc),
                url = "https://github.com/univers629/XMillet",
            ),
            LicenseProject(
                name = "njnu-app-api",
                license = "GPL-3.0",
                author = "xinya28",
                description = AppStrings.get(R.string.stg_lic_njnu_desc),
                url = API_REPO_URL,
            ),
            LicenseProject(
                name = AppStrings.get(R.string.stg_lic_nexio_name),
                license = "AGPL-3.0",
                author = "HaoZai000",
                description = AppStrings.get(R.string.stg_lic_nexio_desc),
                url = "https://github.com/HaoZai000/NexioSchedule",
            ),
        ),
    ),
)

private val PRIVACY_ITEMS: List<String>
    get() = listOf(
        AppStrings.get(R.string.stg_privacy_item_data),
        AppStrings.get(R.string.stg_privacy_item_keystore),
        AppStrings.get(R.string.stg_privacy_item_password),
        AppStrings.get(R.string.stg_privacy_item_permissions),
        AppStrings.get(R.string.stg_privacy_item_revoke),
    )

/** 关于页入场：按起始比例错峰淡入并轻微上移；只在 graphicsLayer 绘制阶段读取 enter 值。 */
private fun Modifier.aboutReveal(enter: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>, startFraction: Float): Modifier =
    this.graphicsLayer {
        val p = ((enter.value - startFraction) / (1f - startFraction)).coerceIn(0f, 1f)
        val eased = 1f - (1f - p) * (1f - p)
        alpha = eased
        translationY = (1f - eased) * 24.dp.toPx()
    }

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenRepo: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenUpdate: () -> Unit,
) {
    AboutMainPage(
        onBack = onBack,
        onOpenLicenses = onOpenLicenses,
        onOpenRepo = onOpenRepo,
        onOpenPrivacy = onOpenPrivacy,
        onOpenUpdate = onOpenUpdate,
    )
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
    onOpenUpdate: () -> Unit,
) {
    val context = LocalContext.current
    remember(context) {
        UpdateController.ensureInit(context)
        true
    }
    val updateState = UpdateController.state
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

    val versionLabel = remember { AppVersion.label }
    val deviceModel = remember { AboutPhoneUtils.getDeviceModel() }
    val deviceAbi = remember { AboutPhoneUtils.getAbi() }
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
    // 分母取占位项（见下方 logoSpacer）的实际高度，遵循 Miuix 关于页规范。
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
    // 顶栏实底/整块模糊开关：只在滚过头部（>=1）翻转时通知顶栏子树，不在根作用域逐像素读取滚动进度。
    val barOpaqueState = remember {
        derivedStateOf { scrollProgressState.value >= 1f }
    }
    // 头部区域是否仍在视口内（Logo / 标题在 scrollProgress = 0.5 时完全淡出）。
    // 滚出后彻底摘掉 Logo 采样层，避免整屏离屏录制常驻。
    val headerInView by remember {
        derivedStateOf { scrollProgressState.value < 0.5f }
    }
    // 是否停在顶部：只有静止首屏才播放流光动画；滚动期间暂停动态背景绘制。
    val atTop by remember {
        derivedStateOf { scrollProgressState.value == 0f }
    }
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
            // Miuix 标准淡入：tween(200, FastOutSlowInEasing)，各段按 startFraction 错峰显形
            enter.animateTo(1f, miuixFadeTween<Float>(reduceMotion = false))
        }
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
            BlurredBar(barBackdrop, blurActive = barBackdrop != null && barOpaqueState.value) {
                MilletSmallTopAppBar(
                    title = stringResource(R.string.stg_about),
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { lazyListState.canScrollBackward },
                    color = when {
                        !barOpaqueState.value -> colorScheme.surface.copy(alpha = 0f)
                        LocalEnableBlur.current -> Color.Transparent
                        else -> colorScheme.surface
                    },
                    defaultWindowInsetsPadding = false,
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
            dynamicBackground = atTop,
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
            // Logo 采样源仅在头部仍在视口内时挂载；滚出头部后回到普通表面绘制，不再整屏录制。
            bgModifier = if (logoBackdrop != null && headerInView) {
                Modifier.layerBackdrop(logoBackdrop)
            } else {
                Modifier
            },
            effectBackground = true,
            isFullSize = true,
            isDarkTheme = isDark,
            alpha = { (1f - scrollProgressState.value).coerceIn(0f, 1f) },
        ) {
            // 居中 Logo 与标题区域（无背景卡片、无外层光圈、动态流光上色）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aboutReveal(enter, 0f)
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
                    if (logoBackdrop != null && headerInView) {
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
                            if (logoBackdrop != null && headerInView) {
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
                    Column(modifier = Modifier.fillMaxWidth().aboutReveal(enter, 0.18f)) {
                    SmallTitle(text = stringResource(R.string.stg_system_environment))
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
                            title = stringResource(R.string.stg_device_model),
                            summary = stringResource(R.string.stg_device_model_summary, deviceModel, deviceAbi),
                        )
                        BasicComponent(
                            startAction = {
                                Icon(
                                    imageVector = XMilletIcons.AndroidHead,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(24.dp),
                                    tint = colorScheme.onSurface,
                                )
                            },
                            title = stringResource(R.string.stg_android_version),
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
                            title = stringResource(R.string.stg_os_version),
                            summary = osVersion,
                        )
                    }
                    }
                }

                // 更新卡片：检查更新（显示当前版本与最新状态）与更新设置入口
                item {
                    Column(modifier = Modifier.fillMaxWidth().aboutReveal(enter, 0.25f)) {
                        SmallTitle(text = stringResource(R.string.upd_title))
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            ArrowPreference(
                                startAction = {
                                    Icon(
                                        imageVector = AppSymbol.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(24.dp),
                                        tint = colorScheme.onSurface,
                                    )
                                },
                                title = stringResource(R.string.upd_check_update),
                                summary = updateCheckSummary(updateState),
                                onClick = {
                                    if (updateState.mode == UpdateMode.Off) {
                                        Toast.makeText(
                                            context,
                                            R.string.upd_state_disabled,
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    } else {
                                        UpdateController.manualCheck(context)
                                    }
                                },
                            )
                            ArrowPreference(
                                startAction = {
                                    Icon(
                                        imageVector = AppSymbol.Settings,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(24.dp),
                                        tint = colorScheme.onSurface,
                                    )
                                },
                                title = stringResource(R.string.upd_settings),
                                summary = updateSettingsSummary(updateState.channel, updateState.mode),
                                onClick = onOpenUpdate,
                            )
                        }
                    }
                }

                // 核心功能子页入口
                item {
                    Column(modifier = Modifier.fillMaxWidth().aboutReveal(enter, 0.32f)) {
                    SmallTitle(text = stringResource(R.string.stg_content_licenses))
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
                            title = stringResource(R.string.stg_open_source_licenses),
                            summary = stringResource(R.string.stg_licenses_summary),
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
                            title = stringResource(R.string.stg_open_source_address),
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
                            title = stringResource(R.string.stg_privacy_statement),
                            summary = stringResource(R.string.stg_about_privacy_summary),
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
                            .aboutReveal(enter, 0.45f)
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
internal fun AboutLicensesPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val licensesListState = rememberLazyListState()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)

    val licenseSections = remember { LICENSE_SECTIONS }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive = backdrop != null) {
                MilletSmallTopAppBar(
                    title = stringResource(R.string.stg_open_source_licenses),
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { licensesListState.canScrollBackward },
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
                        title = stringResource(R.string.stg_license_title),
                        summary = stringResource(R.string.stg_licenses_intro)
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
                                text = stringResource(R.string.stg_maintainer, project.author),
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
internal fun AboutRepoPage(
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
                    title = stringResource(R.string.stg_open_source_address),
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { repoListState.canScrollBackward },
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
                        title = stringResource(R.string.stg_repo_item_title),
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
                SmallTitle(text = stringResource(R.string.stg_project_overview))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp)
                ) {
                    BasicComponent(
                        title = stringResource(R.string.stg_open_source_license),
                        summary = stringResource(R.string.stg_license_value)
                    )
                    BasicComponent(
                        title = stringResource(R.string.stg_core_tech),
                        summary = "Kotlin · Jetpack Compose · Miuix"
                    )
                    BasicComponent(
                        title = stringResource(R.string.stg_dev_philosophy),
                        summary = stringResource(R.string.stg_dev_philosophy_summary)
                    )
                    BasicComponent(
                        title = stringResource(R.string.stg_related_repos),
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
internal fun AboutPrivacyPage(
    onBack: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val privacyListState = rememberLazyListState()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current)
    val privacyItems = remember { PRIVACY_ITEMS }

    Scaffold(
        topBar = {
            BlurredBar(backdrop, blurActive = backdrop != null) {
                MilletSmallTopAppBar(
                    title = stringResource(R.string.stg_privacy_statement),
                    scrollBehavior = topAppBarScrollBehavior,
                    contentScrolledSignal = { privacyListState.canScrollBackward },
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
                SmallTitle(text = stringResource(R.string.stg_data_permissions))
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
                        privacyItems.forEach { itemText ->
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
        Toast.makeText(context, AppStrings.get(R.string.stg_cannot_open_browser, it.message.orEmpty()), Toast.LENGTH_SHORT).show()
    }
}
