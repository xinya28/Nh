package io.github.xinya28.nnuhelper.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AuthenticityCheck
import top.yukonga.miuix.kmp.icon.symbol.BankCard
import top.yukonga.miuix.kmp.icon.symbol.BookCourseSchedule
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Log1
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.icon.symbol.Notifications
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Power
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.PrivacySecurity
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.icon.symbol.Wallet
import top.yukonga.miuix.kmp.symbol.toImageVector

/** Miuix Symbol 图标的 ImageVector 封装（供 NavigationBar / Icon 使用）。 */
object AppSymbol {
    val Schedule: ImageVector by lazy { MiuixIcons.Symbol.BookCourseSchedule.toImageVector() }
    val CampusCard: ImageVector by lazy { MiuixIcons.Symbol.BankCard.toImageVector() }
    val Electricity: ImageVector by lazy { MiuixIcons.Symbol.Power.toImageVector() }
    val Wallet: ImageVector by lazy { MiuixIcons.Symbol.Wallet.toImageVector() }
    val Settings: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector() }
    val Info: ImageVector by lazy { MiuixIcons.Symbol.Info.toImageVector() }
    val Privacy: ImageVector by lazy { MiuixIcons.Symbol.PrivacySecurity.toImageVector() }
    val Notifications: ImageVector by lazy { MiuixIcons.Symbol.Notifications.toImageVector() }
    val Theme: ImageVector by lazy { MiuixIcons.Symbol.Theme.toImageVector() }
    val Next: ImageVector by lazy { MiuixIcons.Symbol.Next.toImageVector() }
    val Back: ImageVector by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector() }
    val Arrow: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector() }
    val Check: ImageVector by lazy { MiuixIcons.Symbol.Ok.toImageVector() }
    val AuthCheck: ImageVector by lazy { MiuixIcons.Symbol.AuthenticityCheck.toImageVector() }
    val Refresh: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector() }
    val Debug: ImageVector by lazy { MiuixIcons.Symbol.Log1.toImageVector() }
}
