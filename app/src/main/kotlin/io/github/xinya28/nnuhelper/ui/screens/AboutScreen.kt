package io.github.xinya28.nnuhelper.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CardDefaults as M3CardDefaults
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.compose.material3.Text as M3Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.R
import io.github.xinya28.nnuhelper.ui.components.BlurredBar
import io.github.xinya28.nnuhelper.ui.components.MilletBarIconButton
import io.github.xinya28.nnuhelper.ui.components.MilletSmallTopAppBar
import io.github.xinya28.nnuhelper.ui.components.overScrollTopAppBar
import io.github.xinya28.nnuhelper.ui.components.rememberBlurBackdrop
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.LocalEnableBlur
import io.github.xinya28.nnuhelper.ui.theme.LocalUiStyle
import io.github.xinya28.nnuhelper.ui.theme.UiStyle
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Document
import top.yukonga.miuix.kmp.icon.symbol.HtmlViewer
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.SecurityStatus
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private enum class AboutPage { Main, Licenses, Repo, Privacy }

private const val REPO_URL = "https://github.com/xinya28/Nh"
private const val API_REPO_URL = "https://github.com/xinya28/njnu-app-api"

private val IconDevice: ImageVector by lazy { MiuixIcons.Symbol.MyDevice.toImageVector() }
private val IconDocument: ImageVector by lazy { MiuixIcons.Symbol.Document.toImageVector() }
private val IconHtml: ImageVector by lazy { MiuixIcons.Symbol.HtmlViewer.toImageVector() }
private val IconSecurity: ImageVector by lazy { MiuixIcons.Symbol.SecurityStatus.toImageVector() }
private val IconLink: ImageVector by lazy { MiuixIcons.Symbol.Link.toImageVector() }

private data class LicenseProject(
    val name: String,
    val license: String,
    val author: String,
    val description: String,
    val url: String,
)

private data class LicenseSection(
    val title: String,
    val projects: List<LicenseProject>,
)

private val LICENSE_SECTIONS = listOf(
    LicenseSection(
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
        title = "界面移植与参考实现",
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
                description = "Miuix 管理器界面参考",
                url = "https://github.com/tiann/KernelSU",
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
    BackHandler(enabled = page != AboutPage.Main) { page = AboutPage.Main }
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val uriHandler = LocalUriHandler.current
    val openUrl: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    when (page) {
        AboutPage.Main -> AboutMainPage(
            isDark = isDark,
            onBack = onBack,
            onOpenPage = { page = it },
        )
        AboutPage.Licenses -> AboutLicensesPage(
            isDark = isDark,
            onBack = { page = AboutPage.Main },
            onOpenUrl = openUrl,
        )
        AboutPage.Repo -> AboutRepoPage(
            isDark = isDark,
            onBack = { page = AboutPage.Main },
            onOpenUrl = openUrl,
        )
        AboutPage.Privacy -> AboutPrivacyPage(
            isDark = isDark,
            onBack = { page = AboutPage.Main },
        )
    }
}

// region 主页面

@Composable
private fun AboutMainPage(
    isDark: Boolean,
    onBack: () -> Unit,
    onOpenPage: (AboutPage) -> Unit,
) {
    val context = LocalContext.current
    val versionLabel = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val vn = info.versionName ?: "1.0"
            val vc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            "$vn($vc)"
        }.getOrDefault("1.0(1)")
    }
    val deviceModel = remember {
        val maker = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        if (Build.MODEL.startsWith(maker, ignoreCase = true)) Build.MODEL else "$maker ${Build.MODEL}"
    }
    val androidVersion = remember { "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" }
    val osVersion = remember { readOsVersion() }

    AboutPageShell(title = "关于", isDark = isDark, onBack = onBack) {
        // 品牌区
        item(key = "brand") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    if (isDark) Color(0x553A6BFF) else Color(0x336B8DFF),
                                    Color.Transparent,
                                ),
                            ),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_oobe_logo),
                        contentDescription = "NNU Helper",
                        modifier = Modifier.size(84.dp),
                        colorFilter = ColorFilter.tint(
                            if (isDark) Color(0xFFF2F5FF) else Color(0xFF2846B8),
                        ),
                    )
                }
                Spacer(Modifier.height(10.dp))
                AboutText(
                    text = "NNU Helper",
                    color = aboutPrimaryText(isDark),
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                AboutText(
                    text = versionLabel,
                    color = aboutSecondaryText(isDark),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                AboutText(
                    text = "南师大校园助手",
                    color = aboutSecondaryText(isDark).copy(alpha = 0.78f),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // 系统与环境
        item(key = "system_title") {
            AboutSectionTitle("系统与环境", isDark)
        }
        item(key = "system_card") {
            AboutGlassCard(isDark = isDark, modifier = Modifier.padding(horizontal = 12.dp)) {
                AboutInfoRow(
                    icon = IconDevice,
                    title = "设备型号",
                    summary = deviceModel,
                    isDark = isDark,
                )
                AboutInfoRow(
                    icon = AppSymbol.Info,
                    title = "Android 版本",
                    summary = androidVersion,
                    isDark = isDark,
                )
                AboutInfoRow(
                    icon = AppSymbol.Refresh,
                    title = "OS 版本",
                    summary = osVersion,
                    isDark = isDark,
                )
            }
        }

        // 内容与许可
        item(key = "content_title") {
            AboutSectionTitle("内容与许可", isDark)
        }
        item(key = "content_card") {
            AboutGlassCard(isDark = isDark, modifier = Modifier.padding(horizontal = 12.dp)) {
                AboutInfoRow(
                    icon = IconDocument,
                    title = "开源代码许可",
                    summary = "致敬开源社区 · 第三方组件许可",
                    isDark = isDark,
                    showArrow = true,
                    onClick = { onOpenPage(AboutPage.Licenses) },
                )
                AboutInfoRow(
                    icon = IconHtml,
                    title = "开源地址",
                    summary = REPO_URL,
                    isDark = isDark,
                    showArrow = true,
                    onClick = { onOpenPage(AboutPage.Repo) },
                )
                AboutInfoRow(
                    icon = IconSecurity,
                    title = "隐私说明",
                    summary = "数据仅保存在本机 · 不保存统一认证密码",
                    isDark = isDark,
                    showArrow = true,
                    onClick = { onOpenPage(AboutPage.Privacy) },
                )
            }
        }

        // 页脚
        item(key = "footer") {
            AboutText(
                text = "Copyright © 2026 NNU Helper Project",
                color = aboutSecondaryText(isDark).copy(alpha = 0.7f),
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, bottom = 8.dp),
            )
        }
    }
}

// endregion

// region 开源代码许可

@Composable
private fun AboutLicensesPage(
    isDark: Boolean,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    AboutPageShell(title = "开源代码许可", isDark = isDark, onBack = onBack) {
        item(key = "tribute") {
            AboutGlassCard(
                isDark = isDark,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    AboutIcon(IconSecurity, aboutAccent(isDark), size = 24.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AboutText(
                            text = "致敬开源社区",
                            color = aboutPrimaryText(isDark),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(5.dp))
                        AboutText(
                            text = "NNU Helper 的构建与界面交互离不开以下开源项目与上游库，点击卡片可跳转对应项目主页。",
                            color = aboutSecondaryText(isDark),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
            }
        }

        LICENSE_SECTIONS.forEach { section ->
            item(key = "section_${section.title}") {
                AboutSectionTitle(section.title, isDark)
            }
            items(section.projects.size, key = { i -> "${section.title}_${section.projects[i].name}" }) { index ->
                val project = section.projects[index]
                AboutGlassCard(
                    isDark = isDark,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 10.dp),
                    onClick = { onOpenUrl(project.url) },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AboutText(
                                text = project.name,
                                color = aboutPrimaryText(isDark),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            LicenseTag(project.license, isDark)
                        }
                        Spacer(Modifier.height(6.dp))
                        AboutText(
                            text = "维护者：${project.author}",
                            color = aboutSecondaryText(isDark),
                            fontSize = 12.5.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        AboutText(
                            text = project.description,
                            color = aboutSecondaryText(isDark),
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        AboutText(
                            text = project.url,
                            color = aboutAccent(isDark),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        item(key = "gpl_note") {
            AboutGlassCard(
                isDark = isDark,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 12.dp, bottom = 8.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    AboutText(
                        text = "本应用基于 GPL-3.0 发布",
                        color = aboutPrimaryText(isDark),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(5.dp))
                    AboutText(
                        text = "完整许可证文本见仓库 LICENSE 文件：$REPO_URL/blob/main/LICENSE",
                        color = aboutSecondaryText(isDark),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}

// endregion

// region 开源地址

@Composable
private fun AboutRepoPage(
    isDark: Boolean,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    AboutPageShell(title = "开源地址", isDark = isDark, onBack = onBack) {
        item(key = "repo_card") {
            AboutGlassCard(
                isDark = isDark,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(top = 12.dp, bottom = 4.dp),
                onClick = { onOpenUrl(REPO_URL) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AboutIcon(IconHtml, aboutAccent(isDark), size = 28.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        AboutText(
                            text = "NNU Helper 源代码仓库",
                            color = aboutPrimaryText(isDark),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        AboutText(
                            text = REPO_URL,
                            color = aboutAccent(isDark),
                            fontSize = 13.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    AboutIcon(AppSymbol.Arrow, aboutSecondaryText(isDark), size = 20.dp)
                }
            }
        }

        item(key = "overview_title") {
            AboutSectionTitle("项目概览", isDark)
        }
        item(key = "overview_card") {
            AboutGlassCard(
                isDark = isDark,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp),
            ) {
                AboutInfoRow(
                    icon = IconDocument,
                    title = "开源协议",
                    summary = "GNU General Public License v3.0 (GPL-3.0)",
                    isDark = isDark,
                )
                AboutInfoRow(
                    icon = AppSymbol.Theme,
                    title = "核心技术栈",
                    summary = "Kotlin · Jetpack Compose · Miuix · Material 3",
                    isDark = isDark,
                )
                AboutInfoRow(
                    icon = AppSymbol.Schedule,
                    title = "开发理念",
                    summary = "面向南京师范大学的校园助手：一个 App 聚合课表、校园卡、电费与用水码，界面支持 Miuix 与 Material 3 双样式，数据仅保存在本机。",
                    isDark = isDark,
                )
                AboutInfoRow(
                    icon = IconLink,
                    title = "相关仓库",
                    summary = "njnu-app-api · $API_REPO_URL",
                    isDark = isDark,
                    showArrow = true,
                    onClick = { onOpenUrl(API_REPO_URL) },
                )
            }
        }
    }
}

// endregion

// region 隐私说明

@Composable
private fun AboutPrivacyPage(
    isDark: Boolean,
    onBack: () -> Unit,
) {
    AboutPageShell(title = "隐私说明", isDark = isDark, onBack = onBack) {
        item(key = "privacy_title") {
            AboutSectionTitle("数据与权限", isDark)
        }
        item(key = "privacy_card") {
            AboutGlassCard(
                isDark = isDark,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 8.dp),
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
                                    .background(aboutAccent(isDark), CircleShape),
                            )
                            Spacer(Modifier.width(10.dp))
                            AboutText(
                                text = itemText,
                                color = aboutPrimaryText(isDark).copy(alpha = 0.92f),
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

// endregion

// region 页面外壳与背景

@Composable
private fun AboutPageShell(
    title: String,
    isDark: Boolean,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val isMaterial = LocalUiStyle.current.style == UiStyle.Material
    val scrollBehavior = MiuixScrollBehavior()
    val listState: LazyListState = rememberLazyListState()
    val backdrop = rememberBlurBackdrop(LocalEnableBlur.current && !isMaterial)
    val blurActive = backdrop != null
    val barColor = when {
        blurActive -> Color.Transparent
        else -> if (isDark) Color(0xFF0B1238).copy(alpha = 0.9f) else Color.White.copy(alpha = 0.86f)
    }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontalInsets = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Horizontal)
        .asPaddingValues()
    val layoutDirection = LocalLayoutDirection.current
    val hStart = horizontalInsets.calculateStartPadding(layoutDirection)
    val hEnd = horizontalInsets.calculateEndPadding(layoutDirection)
    val bottomInset = if (isMaterial) navBottom else 0.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            AboutGradientBackground(isDark = isDark)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollTopAppBar(scrollBehavior)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = hStart,
                    top = statusTop + 72.dp,
                    end = hEnd,
                    bottom = navBottom + bottomInset + 28.dp,
                ),
                overscrollEffect = null,
                content = content,
            )
        }
        BlurredBar(backdrop, blurActive = blurActive) {
            MilletSmallTopAppBar(
                title = title,
                scrollBehavior = scrollBehavior,
                contentScrolledSignal = { listState.canScrollBackward },
                color = barColor,
                navigationIcon = {
                    MilletBarIconButton(
                        icon = AppSymbol.Back,
                        contentDescription = "返回",
                        onClick = onBack,
                    )
                },
            )
        }
    }
}

@Composable
private fun AboutGradientBackground(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "about-bg")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "about-bg-shift",
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (isDark) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF070E30),
                        Color(0xFF111A4D),
                        Color(0xFF1D1552),
                        Color(0xFF0A1036),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
            )
            val blueCenter = Offset(w * (0.16f + 0.10f * t), h * (0.16f - 0.05f * t))
            val blueRadius = w * 1.0f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xCC16539C), Color(0x6616539C), Color.Transparent),
                    center = blueCenter,
                    radius = blueRadius,
                ),
                radius = blueRadius,
                center = blueCenter,
            )
            val purpleCenter = Offset(w * (0.88f - 0.10f * t), h * (0.14f + 0.06f * t))
            val purpleRadius = w * 0.95f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xAA7B4DFF), Color(0x556B3BD6), Color.Transparent),
                    center = purpleCenter,
                    radius = purpleRadius,
                ),
                radius = purpleRadius,
                center = purpleCenter,
            )
            val indigoCenter = Offset(w * (0.42f + 0.16f * t), h * (0.82f - 0.06f * t))
            val indigoRadius = w * 1.05f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99413BD6), Color(0x552F2A9E), Color.Transparent),
                    center = indigoCenter,
                    radius = indigoRadius,
                ),
                radius = indigoRadius,
                center = indigoCenter,
            )
            val sheenCenter = Offset(w * (0.55f - 0.22f * t), h * (0.42f + 0.08f * t))
            val sheenRadius = w * 0.55f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x335C9BFF), Color.Transparent),
                    center = sheenCenter,
                    radius = sheenRadius,
                ),
                radius = sheenRadius,
                center = sheenCenter,
            )
        } else {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF0F4FF),
                        Color(0xFFE4EAFF),
                        Color(0xFFF1E8FF),
                        Color(0xFFE8F0FF),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
            )
            val blueCenter = Offset(w * (0.14f + 0.10f * t), h * (0.14f - 0.05f * t))
            val blueRadius = w * 0.95f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x884A7DFF), Color(0x334A7DFF), Color.Transparent),
                    center = blueCenter,
                    radius = blueRadius,
                ),
                radius = blueRadius,
                center = blueCenter,
            )
            val purpleCenter = Offset(w * (0.9f - 0.10f * t), h * (0.16f + 0.06f * t))
            val purpleRadius = w * 0.95f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x77906BFF), Color(0x33906BFF), Color.Transparent),
                    center = purpleCenter,
                    radius = purpleRadius,
                ),
                radius = purpleRadius,
                center = purpleCenter,
            )
            val indigoCenter = Offset(w * (0.46f + 0.16f * t), h * (0.84f - 0.06f * t))
            val indigoRadius = w * 1.0f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x665B7BFF), Color(0x2E5B7BFF), Color.Transparent),
                    center = indigoCenter,
                    radius = indigoRadius,
                ),
                radius = indigoRadius,
                center = indigoCenter,
            )
            val sheenCenter = Offset(w * (0.55f - 0.22f * t), h * (0.40f + 0.08f * t))
            val sheenRadius = w * 0.6f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99FFFFFF), Color.Transparent),
                    center = sheenCenter,
                    radius = sheenRadius,
                ),
                radius = sheenRadius,
                center = sheenCenter,
            )
        }
    }
}

// endregion

// region 通用组件

@Composable
private fun AboutGlassCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isMaterial = LocalUiStyle.current.style == UiStyle.Material
    val shape = RoundedCornerShape(if (isMaterial) 16.dp else 20.dp)
    if (isMaterial) {
        val cs = M3MaterialTheme.colorScheme
        val container = if (isDark) {
            cs.surfaceContainer.copy(alpha = 0.84f)
        } else {
            cs.surfaceContainer.copy(alpha = 0.86f)
        }
        if (onClick != null) {
            M3Card(
                onClick = onClick,
                modifier = modifier.fillMaxWidth(),
                shape = shape,
                colors = M3CardDefaults.cardColors(containerColor = container),
            ) {
                Column(modifier = Modifier.fillMaxWidth(), content = content)
            }
        } else {
            M3Card(
                modifier = modifier.fillMaxWidth(),
                shape = shape,
                colors = M3CardDefaults.cardColors(containerColor = container),
            ) {
                Column(modifier = Modifier.fillMaxWidth(), content = content)
            }
        }
        return
    }
    val fill = if (isDark) Color(0xFF101736).copy(alpha = 0.50f) else Color.White.copy(alpha = 0.64f)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.85f)
    var cardMod = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(fill, shape)
        .border(1.dp, borderColor, shape)
    if (onClick != null) {
        cardMod = cardMod.clickable(onClick = onClick)
    }
    Column(modifier = cardMod, content = content)
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    title: String,
    summary: String,
    isDark: Boolean,
    showArrow: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    var rowMod = Modifier.fillMaxWidth()
    if (onClick != null) {
        rowMod = rowMod.clickable(onClick = onClick)
    }
    Row(
        modifier = rowMod.padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AboutIcon(icon, aboutAccent(isDark), size = 22.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            AboutText(
                text = title,
                color = aboutPrimaryText(isDark),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            if (summary.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                AboutText(
                    text = summary,
                    color = aboutSecondaryText(isDark),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            }
        }
        if (showArrow) {
            Spacer(Modifier.width(8.dp))
            AboutIcon(AppSymbol.Arrow, aboutSecondaryText(isDark).copy(alpha = 0.7f), size = 18.dp)
        }
    }
}

@Composable
private fun LicenseTag(label: String, isDark: Boolean) {
    val isMaterial = LocalUiStyle.current.style == UiStyle.Material
    val bg = if (isMaterial) {
        M3MaterialTheme.colorScheme.secondaryContainer
    } else {
        aboutAccent(isDark).copy(alpha = if (isDark) 0.24f else 0.16f)
    }
    val fg = if (isMaterial) {
        M3MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        aboutAccent(isDark)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        AboutText(
            text = label,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun AboutSectionTitle(text: String, isDark: Boolean) {
    AboutText(
        text = text,
        color = if (isDark) Color(0xFFD9E2FF).copy(alpha = 0.82f) else Color(0xFF2B3A67).copy(alpha = 0.78f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 8.dp),
    )
}

@Composable
private fun AboutText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Normal,
    lineHeight: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign? = null,
) {
    if (LocalUiStyle.current.style == UiStyle.Material) {
        M3Text(
            text = text,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            lineHeight = if (lineHeight != TextUnit.Unspecified) lineHeight else M3MaterialTheme.typography.bodyMedium.lineHeight,
            textAlign = textAlign ?: TextAlign.Start,
        )
    } else {
        MiuixText(
            text = text,
            modifier = modifier,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            lineHeight = lineHeight,
            textAlign = textAlign ?: TextAlign.Start,
        )
    }
}

@Composable
private fun AboutIcon(
    imageVector: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    if (LocalUiStyle.current.style == UiStyle.Material) {
        M3Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    } else {
        MiuixIcon(
            imageVector = imageVector,
            contentDescription = null,
            tint = tint,
            modifier = modifier.size(size),
        )
    }
}

private fun aboutPrimaryText(isDark: Boolean): Color =
    if (isDark) Color(0xFFF3F6FF) else Color(0xFF17203A)

private fun aboutSecondaryText(isDark: Boolean): Color =
    if (isDark) Color(0xFFC9D4F5).copy(alpha = 0.78f) else Color(0xFF2A3558).copy(alpha = 0.68f)

private fun aboutAccent(isDark: Boolean): Color =
    if (isDark) Color(0xFF9DB8FF) else Color(0xFF2F5BD3)

private fun readOsVersion(): String {
    val props = listOf("ro.mi.os.version.name", "ro.miui.ui.version.name")
    for (key in props) {
        val value = runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java)
            (method.invoke(null, key) as? String)?.trim()
        }.getOrNull()
        if (!value.isNullOrBlank()) return value
    }
    return Build.DISPLAY.takeIf { it.isNotBlank() }
        ?: Build.VERSION.INCREMENTAL.takeIf { it.isNotBlank() }
        ?: "未知"
}

// endregion
