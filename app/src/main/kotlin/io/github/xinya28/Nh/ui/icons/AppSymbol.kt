package io.github.xinya28.Nh.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AuthenticityCheck
import top.yukonga.miuix.kmp.icon.symbol.BankCard
import top.yukonga.miuix.kmp.icon.symbol.BookCourseSchedule
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.Processor
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.FingerprintFacePassword
import top.yukonga.miuix.kmp.icon.symbol.Repair1
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.symbol.toImageVector
import io.github.xinya28.Nh.ui.component.XMilletIcons

/** Miuix Symbol 图标的 ImageVector 封装（供 NavigationBar / Icon 使用）。 */
object AppSymbol {
    val Schedule: ImageVector by lazy { MiuixIcons.Symbol.BookCourseSchedule.toImageVector() }
    val CampusCard: ImageVector by lazy { MiuixIcons.Symbol.BankCard.toImageVector() }
    val Electricity: ImageVector by lazy { XMilletIcons.ProcessBolt }
    val Water: ImageVector by lazy { XMilletIcons.WaterDrop }
    /** 组件分类入口页专用：HyperOS 3 设置 28dp 自包含彩色分类图标（不改动其它页面的 BankCard / Power 语义）。 */
    val CampusCardSettings: ImageVector by lazy { XMilletIcons.HyperosSettingsNfcPayment }
    val ElectricitySettings: ImageVector by lazy { XMilletIcons.HyperosSettingsElectricity }
    val WaterSettings: ImageVector by lazy { XMilletIcons.HyperosSettingsWater }
    val VpnSettings: ImageVector by lazy { XMilletIcons.HyperosSettingsVpn }
    val SettingsArrow: ImageVector by lazy { XMilletIcons.HyperosSettingsArrowRight }
    val Wallet: ImageVector by lazy { MiuixIcons.Symbol.Wallet.toImageVector() }
    val Settings: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector() }
    val Info: ImageVector by lazy { MiuixIcons.Symbol.Info.toImageVector() }
    /** 设备型号：手机图标（与 XMillet 首页设备型号一致）。 */
    val Device: ImageVector by lazy { MiuixIcons.Symbol.MyDevice.toImageVector() }
    /** 接口配置：小芯片（CPU/chip）图标。 */
    val Chip: ImageVector by lazy { MiuixIcons.Symbol.Processor.toImageVector() }
    val Privacy: ImageVector by lazy { MiuixIcons.Symbol.PrivacySecurity.toImageVector() }
    val Notifications: ImageVector by lazy { MiuixIcons.Symbol.Notifications.toImageVector() }
    val Theme: ImageVector by lazy { MiuixIcons.Symbol.Theme.toImageVector() }
    val Next: ImageVector by lazy { MiuixIcons.Symbol.Next.toImageVector() }
    val Back: ImageVector by lazy { MiuixIcons.Symbol.Back.toImageVector() }
    val Arrow: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val Check: ImageVector by lazy { MiuixIcons.Symbol.Ok.toImageVector() }
    val AuthCheck: ImageVector by lazy { MiuixIcons.Symbol.AuthenticityCheck.toImageVector() }
    val Refresh: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val Debug: ImageVector by lazy { MiuixIcons.Symbol.Log1.toImageVector() }
    val Biometric: ImageVector by lazy { MiuixIcons.Symbol.FingerprintFacePassword.toImageVector() }
    val Brush: ImageVector by lazy { XMilletIcons.Brush }
    val Language: ImageVector by lazy { XMilletIcons.Globe }
    val ClearCache: ImageVector by lazy { MiuixIcons.Symbol.Delete.toImageVector() }
    val Developer: ImageVector by lazy { MiuixIcons.Symbol.Repair1.toImageVector() }
}
