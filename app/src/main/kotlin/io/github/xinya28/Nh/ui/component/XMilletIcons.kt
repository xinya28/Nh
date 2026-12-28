package io.github.xinya28.Nh.ui.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * XMillet 自定义 MIUI 风格矢量图标集合。
 *
 * 所有图标统一遵循 Miuix Original 的 24dp 视口光学留白规范（主体落在 [2.6..21.4] 区间，约 18.8dp 高度），
 * 避免 Material 部分图标（如 Icons.Rounded.Security 占满 1.4..22.9）在底栏与列表里显得过大或过重。
 */
object XMilletIcons {

    /** 「用水码」水滴图标：Material Symbols water_drop 填充路径（24dp 视口）。 */
    val WaterDrop: ImageVector by lazy {
        ImageVector.Builder(
            name = "WaterDrop",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(
                "M12,2c-5.33,4.55 -8,8.48 -8,11.8c0,4.98 3.8,8.2 8,8.2s8,-3.22 8,-8.2c0,-3.32 -2.67,-7.25 -8,-11.8z"
            ),
            fill = SolidColor(Color.Black),
        ).build()
    }

    /** HyperOS 3 设置图标通用的 28×28dp 超椭圆底色（自包含整块背景）。 */
    private const val HyperosSettingsIconBackgroundPath =
        "M-0.001,11.952C-0.001,7.768 -0.001,5.677 0.813,4.079C1.529,2.673 2.672,1.53 4.078,0.814C5.676,0 7.767,0 11.951,0H16.047C20.231,0 22.322,0 23.92,0.814C25.326,1.53 26.469,2.673 27.185,4.079C27.999,5.677 27.999,7.768 27.999,11.952V16.048C27.999,20.232 27.999,22.323 27.185,23.921C26.469,25.327 25.326,26.47 23.92,27.186C22.322,28 20.231,28 16.047,28H11.951C7.767,28 5.676,28 4.078,27.186C2.672,26.47 1.529,25.327 0.813,23.921C-0.001,22.323 -0.001,20.232 -0.001,16.048V11.952Z"

    /** HyperOS 3 设置图标主色板（日夜相同，来源 com.android.settings res/values/colors.xml）。 */
    private val HyperosSettingsBlue = Color(0xFF3482FF)

    /**
     * 「校园卡」HyperOS 3 设置首页 28dp 自包含分类图标（蓝底超椭圆 + 白色 NFC 支付 glyph）。
     * 背景取真实设置图标通用超椭圆 pathData；glyph 来源 com.android.settings APK
     * res/drawable/ic_settings_nfc_payment.xml（24dp 视口，scale 0.75 + translate 5,5 居中到 28dp）。
     */
    val HyperosSettingsNfcPayment: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperosSettingsNfcPayment",
            defaultWidth = 28.dp,
            defaultHeight = 28.dp,
            viewportWidth = 28f,
            viewportHeight = 28f,
        ).addPath(
            pathData = addPathNodes(HyperosSettingsIconBackgroundPath),
            fill = SolidColor(HyperosSettingsBlue),
        ).addGroup(
            name = "glyph",
            scaleX = 0.75f,
            scaleY = 0.75f,
            translationX = 5f,
            translationY = 5f,
        ).addPath(
            pathData = addPathNodes(
                "M4.7422,21.6746C4.6047,21.6205 4.1754,21.5061 3.7882,21.4204 2.4797,21.1309 2.3672,20.3896 2.3672,12.0568c0,-4.1205 0.1047,-7.7672 0.2328,-8.104 0.3419,-0.8993 2.1763,-1.2692 5.5101,-1.1111 2.904,0.1376 3.6549,0.3894 4.0191,1.3473 0.3107,0.8173 0.3107,15.3698 0,16.187 -0.1309,0.3443 -0.4965,0.7667 -0.8125,0.9385 -0.5355,0.2912 -5.9905,0.59 -6.5745,0.3601zM7.7422,20.2791c0,-0.5359 -0.7264,-0.4585 -0.8318,0.0886 -0.0643,0.3341 0.0375,0.4359 0.3716,0.3716 0.2531,-0.0487 0.4602,-0.2558 0.4602,-0.4602zM11.6172,11.5325v-6.5h-4.25,-4.25v6.5,6.5h4.25,4.25zM19.8405,17.0325c-0.3665,-0.2142 -0.3618,-0.3503 0.0543,-1.5549 0.596,-1.7254 0.5957,-4.4158 -0.0008,-6.1426C19.4486,8.0455 19.449,8.0063 19.9096,7.7597c0.4018,-0.215 0.5258,-0.1249 0.8301,0.6034 0.9392,2.2477 0.941,5.8365 0.0042,8.0787 -0.3921,0.9385 -0.3526,0.9127 -0.9034,0.5907zM17.4039,15.5602c-0.2801,-0.1773 -0.2823,-0.3164 -0.0128,-0.8084 0.4184,-0.7639 0.4225,-3.9174 0.0061,-4.6773 -0.2754,-0.5026 -0.2564,-0.63 0.1378,-0.9241 0.4109,-0.3066 0.492,-0.2601 0.8001,0.458 0.5034,1.1735 0.6184,3.6213 0.2304,4.9051 -0.3526,1.1669 -0.608,1.3971 -1.1615,1.0467zM15.0728,14.2726c-0.3388,-0.1977 -0.3753,-0.3984 -0.1901,-1.0443 0.1384,-0.4825 0.139,-1.1267 0.0016,-1.6244 -0.1944,-0.7041 -0.1543,-0.8642 0.274,-1.0934 0.276,-0.1477 0.5582,-0.2121 0.6272,-0.1431 0.2664,0.2664 0.5519,2.0703 0.4219,2.6651 -0.3596,1.6447 -0.388,1.6757 -1.1346,1.2401z"
            ),
            fill = SolidColor(Color.White),
        ).clearGroup().build()
    }

    /**
     * 「宿舍电表」HyperOS 3 设置首页 28dp 自包含分类图标（绿底超椭圆 + 白色小闪电 glyph）。
     * 背景取真实设置图标通用超椭圆 pathData；glyph 用圆角小闪电（24dp 视口，scale 0.75 + translate 5,5 居中到 28dp）。
     */
    val HyperosSettingsBattery: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperosSettingsBattery",
            defaultWidth = 28.dp,
            defaultHeight = 28.dp,
            viewportWidth = 28f,
            viewportHeight = 28f,
        ).addPath(
            pathData = addPathNodes(HyperosSettingsIconBackgroundPath),
            fill = SolidColor(Color(0xFF1DCD3A)),
        ).addGroup(
            name = "glyph",
            scaleX = 0.75f,
            scaleY = 0.75f,
            translationX = 5f,
            translationY = 5f,
        ).addPath(
            pathData = addPathNodes(
                "M13.2,3.0C13.7,2.4 14.2,3.0 14.4,3.8L13.3,10.4C13.25,10.85 13.5,11.1 13.9,11.1H16.9C17.7,11.1 17.9,11.8 17.35,12.5L10.8,20.9C10.25,21.55 9.7,21.0 9.75,20.1L10.7,13.4C10.75,12.95 10.5,12.7 10.1,12.7H7.1C6.3,12.7 6.1,12.0 6.65,11.3Z"
            ),
            fill = SolidColor(Color.White),
            pathFillType = PathFillType.NonZero,
        ).clearGroup().build()
    }

    /** 「宿舍电表」图标语义别名（与 [HyperosSettingsBattery] 相同）。 */
    val HyperosSettingsElectricity: ImageVector
        get() = HyperosSettingsBattery

    /** 「个性化」刷子图标（Material Symbols brush 填充路径，24dp 视口，主体 2.6..21.4 光学框内）。 */
    val Brush: ImageVector by lazy {
        ImageVector.Builder(
            name = "Brush",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(
                "M7,14c-1.66,0 -3,1.34 -3,3 0,1.31 -1.16,2 -2,2 0.92,1.22 2.49,2 4,2 2.21,0 4,-1.79 4,-4 0,-1.66 -1.34,-3 -3,-3z" +
                    "M20.71,4.63l-1.34,-1.34c-0.39,-0.39 -1.02,-0.39 -1.41,0L9,12.25 11.75,15l8.96,-8.96c0.39,-0.39 0.39,-1.02 0,-1.41z"
            ),
            fill = SolidColor(Color.Black),
        ).build()
    }

    /** 「语言」地球图标：圆 + 经线 + 纬线，1.6dp 圆头描边（24dp 视口，[3.4..20.6] 光学框）。 */
    val Globe: ImageVector by lazy {
        ImageVector.Builder(
            name = "Globe",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // 外圆
                moveTo(12f, 3.4f)
                curveTo(7.25f, 3.4f, 3.4f, 7.25f, 3.4f, 12f)
                curveTo(3.4f, 16.75f, 7.25f, 20.6f, 12f, 20.6f)
                curveTo(16.75f, 20.6f, 20.6f, 16.75f, 20.6f, 12f)
                curveTo(20.6f, 7.25f, 16.75f, 3.4f, 12f, 3.4f)
                close()
                // 经线（竖向椭圆）
                moveTo(12f, 3.4f)
                curveTo(9.3f, 5.3f, 7.9f, 8.3f, 7.9f, 12f)
                curveTo(7.9f, 15.7f, 9.3f, 18.7f, 12f, 20.6f)
                curveTo(14.7f, 18.7f, 16.1f, 15.7f, 16.1f, 12f)
                curveTo(16.1f, 8.3f, 14.7f, 5.3f, 12f, 3.4f)
                close()
                // 赤道与两条纬线
                moveTo(3.4f, 12f)
                lineTo(20.6f, 12f)
                moveTo(4.8f, 7.8f)
                lineTo(19.2f, 7.8f)
                moveTo(4.8f, 16.2f)
                lineTo(19.2f, 16.2f)
            }
        }.build()
    }

    /**
     * 「用水码」HyperOS 3 设置首页 28dp 自包含分类图标（蓝底超椭圆 + 白色水滴 glyph）。
     * 背景为真实设置图标通用超椭圆 pathData；Settings 无水滴 glyph，沿用 [WaterDrop] path。
     */
    val HyperosSettingsWater: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperosSettingsWater",
            defaultWidth = 28.dp,
            defaultHeight = 28.dp,
            viewportWidth = 28f,
            viewportHeight = 28f,
        ).addPath(
            pathData = addPathNodes(HyperosSettingsIconBackgroundPath),
            fill = SolidColor(HyperosSettingsBlue),
        ).addGroup(
            name = "glyph",
            scaleX = 0.75f,
            scaleY = 0.75f,
            translationX = 5f,
            translationY = 5f,
        ).addPath(
            pathData = addPathNodes(
                "M12,2c-5.33,4.55 -8,8.48 -8,11.8c0,4.98 3.8,8.2 8,8.2s8,-3.22 8,-8.2c0,-3.32 -2.67,-7.25 -8,-11.8z"
            ),
            fill = SolidColor(Color.White),
        ).clearGroup().build()
    }

    /**
     * 「校园 VPN」HyperOS 3 设置首页 28dp 自包含分类图标（蓝底超椭圆 + 白色地球 glyph）。
     * 背景为真实设置图标通用超椭圆 pathData；glyph 来源 com.android.settings
     * res/drawable/ic_vpn.xml（28dp 视口，直接使用原 pathData）。
     */
    val HyperosSettingsVpn: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperosSettingsVpn",
            defaultWidth = 28.dp,
            defaultHeight = 28.dp,
            viewportWidth = 28f,
            viewportHeight = 28f,
        ).addPath(
            pathData = addPathNodes(HyperosSettingsIconBackgroundPath),
            fill = SolidColor(HyperosSettingsBlue),
        ).addPath(
            pathData = addPathNodes(
                "M14,5.168C18.877,5.168 22.83,9.122 22.83,14C22.83,18.878 18.877,22.832 14,22.832C9.123,22.832 5.17,18.878 5.17,14C5.17,9.122 9.123,5.168 14,5.168ZM12.141,14.822C12.222,16.734 12.577,18.385 13.063,19.549C13.342,20.217 13.628,20.64 13.853,20.868C13.916,20.931 13.965,20.97 14,20.995C14.035,20.97 14.084,20.931 14.147,20.868C14.372,20.64 14.658,20.217 14.937,19.549C15.423,18.385 15.778,16.734 15.859,14.822H12.141ZM7.026,14.822C7.335,17.477 9.123,19.678 11.545,20.583C10.871,19.137 10.421,17.105 10.333,14.822H7.026ZM17.667,14.822C17.579,17.106 17.128,19.137 16.454,20.583C18.876,19.679 20.665,17.477 20.974,14.822H17.667ZM11.545,7.417C9.123,8.321 7.335,10.524 7.026,13.179H10.333C10.421,10.895 10.87,8.863 11.545,7.417ZM14,7.006C13.965,7.03 13.916,7.07 13.853,7.133C13.628,7.362 13.342,7.784 13.063,8.452C12.577,9.617 12.222,11.268 12.141,13.179H15.859C15.778,11.268 15.423,9.617 14.937,8.452C14.658,7.784 14.372,7.362 14.147,7.133C14.084,7.07 14.035,7.03 14,7.006ZM16.454,7.417C17.128,8.863 17.579,10.895 17.667,13.179H20.974C20.665,10.524 18.876,8.321 16.454,7.417Z"
            ),
            fill = SolidColor(Color.White),
        ).build()
    }

    /** 设置列表行右侧箭头（10×16dp），来源 res/drawable/miuix_appcompat_intent_arrow_right.xml。 */
    val HyperosSettingsArrowRight: ImageVector by lazy {
        ImageVector.Builder(
            name = "HyperosSettingsArrowRight",
            defaultWidth = 10.dp,
            defaultHeight = 16.dp,
            viewportWidth = 10f,
            viewportHeight = 16f,
        ).addPath(
            pathData = addPathNodes(
                "M1.65,1.469C1.929,1.19 2.381,1.19 2.66,1.469L8.721,7.53C9,7.809 9,8.261 8.721,8.54L2.66,14.601C2.381,14.88 1.929,14.88 1.65,14.601C1.371,14.322 1.371,13.87 1.65,13.591L7.205,8.035L1.65,2.479C1.371,2.2 1.371,1.748 1.65,1.469Z"
            ),
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
        ).build()
    }

    /** 「应用策略」盾牌图标：圆润实心盾牌 + EvenOdd 镂空勾选（15.4×18.8dp 光学框）。 */
    val AppPolicy: ImageVector by lazy {
        ImageVector.Builder(
            name = "AppPolicy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                // 圆润盾牌外形：X: 4.3..19.7, Y: 2.6..21.4
                moveTo(11.3f, 2.85f)
                quadTo(12f, 2.6f, 12.7f, 2.85f)
                lineTo(18.9f, 5.15f)
                quadTo(19.7f, 5.45f, 19.7f, 6.3f)
                lineTo(19.7f, 11.2f)
                curveTo(19.7f, 15.8f, 16.55f, 19.65f, 12.65f, 21.2f)
                quadTo(12f, 21.45f, 11.35f, 21.2f)
                curveTo(7.45f, 19.65f, 4.3f, 15.8f, 4.3f, 11.2f)
                lineTo(4.3f, 6.3f)
                quadTo(4.3f, 5.45f, 5.1f, 5.15f)
                close()

                // 居中镂空圆角勾选
                moveTo(9.5f, 11.4f)
                lineTo(11.1f, 13.0f)
                lineTo(14.7f, 9.4f)
                quadTo(15.3f, 8.8f, 15.9f, 9.4f)
                quadTo(16.5f, 10.0f, 15.9f, 10.6f)
                lineTo(11.7f, 14.8f)
                quadTo(11.1f, 15.4f, 10.5f, 14.8f)
                lineTo(8.3f, 12.6f)
                quadTo(7.7f, 12.0f, 8.3f, 11.4f)
                quadTo(8.9f, 10.8f, 9.5f, 11.4f)
                close()
            }
        }.build()
    }

    /** 「进程列表」闪电图标：圆角饱满闪电（X: 6.1..17.9, Y: 2.6..21.4）。 */
    val ProcessBolt: ImageVector by lazy {
        ImageVector.Builder(
            name = "ProcessBolt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
                moveTo(12.6f, 3.2f)
                quadTo(13.3f, 2.3f, 13.7f, 3.4f)
                lineTo(12.8f, 10.6f)
                quadTo(12.7f, 11.1f, 13.2f, 11.1f)
                lineTo(17.1f, 11.1f)
                quadTo(18.2f, 11.1f, 17.5f, 12.0f)
                lineTo(11.1f, 20.8f)
                quadTo(10.3f, 21.7f, 10.0f, 20.6f)
                lineTo(11.1f, 13.3f)
                quadTo(11.2f, 12.8f, 10.7f, 12.8f)
                lineTo(6.9f, 12.8f)
                quadTo(5.8f, 12.8f, 6.5f, 11.9f)
                close()
            }
        }.build()
    }

    /** 主页状态卡「工作中」：描边圆环 + 圆头对勾（还原原项目 110dp 大图标观感，非填充）。 */
    val StatusOkOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "StatusOkOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(
                "M16.29,7.88L10,14.17l-2.29,-2.29c-0.39,-0.39 -1.02,-0.39 -1.41,0 -0.39,0.39 -0.39,1.02 0,1.41l3,3c0.39,0.39 1.02,0.39 1.41,0L17.7,9.29c0.39,-0.39 0.39,-1.02 0,-1.41 -0.39,-0.39 -1.03,-0.39 -1.41,0z" +
                    "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2z" +
                    "M12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8 8,3.59 8,8 -3.59,8 -8,8z"
            ),
            fill = SolidColor(Color.Black),
        ).build()
    }

    /** 主页状态卡「未激活」：描边圆环 + 感叹号（与 [StatusOkOutline] 同规格）。 */
    val StatusErrorOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "StatusErrorOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = addPathNodes(
                "M12,7c0.55,0 1,0.45 1,1v4c0,0.55 -0.45,1 -1,1s-1,-0.45 -1,-1L11,8c0,-0.55 0.45,-1 1,-1z" +
                    "M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2z" +
                    "M12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8z" +
                    "M13,17h-2v-2h2v2z"
            ),
            fill = SolidColor(Color.Black),
        ).build()
    }

    /**
     * 运行环境检测雪花：三向贯穿 + 每臂两道 40° 分叉，1.5dp 圆头描边。
     * 主体落在 24dp 视口的 [3.6..20.4] 区间，与 Miuix Original/Glass 图标的 18.8dp 光学框对齐。
     */
    val Snowflake: ImageVector by lazy {
        ImageVector.Builder(
            name = "Snowflake",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                val center = 12f
                val armLength = 8.4f
                val branchFrom = 5.4f
                val branchLength = 2.3f
                val branchAngle = Math.toRadians(40.0)
                for (i in 0 until 3) {
                    val angle = Math.toRadians(60.0 * i)
                    val ux = sin(angle).toFloat()
                    val uy = -cos(angle).toFloat()
                    moveTo(center - ux * armLength, center - uy * armLength)
                    lineTo(center + ux * armLength, center + uy * armLength)
                }
                for (i in 0 until 6) {
                    val angle = Math.toRadians(60.0 * i)
                    val ux = sin(angle).toFloat()
                    val uy = -cos(angle).toFloat()
                    val fromX = center + ux * branchFrom
                    val fromY = center + uy * branchFrom
                    for (sign in intArrayOf(1, -1)) {
                        val turn = sign * branchAngle
                        val vx = ux * cos(turn).toFloat() - uy * sin(turn).toFloat()
                        val vy = ux * sin(turn).toFloat() + uy * cos(turn).toFloat()
                        moveTo(fromX, fromY)
                        lineTo(fromX + vx * branchLength, fromY + vy * branchLength)
                    }
                }
            }
        }.build()
    }

    /**
     * 安卓小人头轮廓图标：半圆头部 + 30° 双触角 + 双圆眼，1.5dp 圆头描边。
     * 主体落在 24dp 视口的 [3.8..20.2, 6.4..18.0] 区间，与 Miuix Glass Regular 图标粗细与留白一致。
     */
    val AndroidHead: ImageVector by lazy {
        ImageVector.Builder(
            name = "AndroidHead",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // 半圆头轮廓与底边：圆心 (12, 17.2)，半径 8.2
                moveTo(3.8f, 17.2f)
                arcTo(
                    horizontalEllipseRadius = 8.2f,
                    verticalEllipseRadius = 8.2f,
                    theta = 0f,
                    isMoreThanHalf = false,
                    isPositiveArc = true,
                    x1 = 20.2f,
                    y1 = 17.2f,
                )
                close()
                // 左、右触角（相对顶垂线 ±30°）
                moveTo(7.9f, 10.1f)
                lineTo(6.2f, 7.15f)
                moveTo(16.1f, 10.1f)
                lineTo(17.8f, 7.15f)
            }
            path(fill = SolidColor(Color.Black)) {
                // 左眼 (8.8, 13.8)，半径 0.95
                moveTo(9.75f, 13.8f)
                arcTo(0.95f, 0.95f, 0f, true, true, 7.85f, 13.8f)
                arcTo(0.95f, 0.95f, 0f, true, true, 9.75f, 13.8f)
                close()
                // 右眼 (15.2, 13.8)，半径 0.95
                moveTo(16.15f, 13.8f)
                arcTo(0.95f, 0.95f, 0f, true, true, 14.25f, 13.8f)
                arcTo(0.95f, 0.95f, 0f, true, true, 16.15f, 13.8f)
                close()
            }
        }.build()
    }
}