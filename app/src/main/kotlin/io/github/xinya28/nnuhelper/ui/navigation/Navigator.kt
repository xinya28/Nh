package io.github.xinya28.nnuhelper.ui.navigation

import androidx.compose.runtime.remember
import io.github.xinya28.nnuhelper.ui.util.CardClickLock
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack

/**
 * Thin wrapper over [NavBackStack] that keeps the click lock policy in one place.
 */
class Navigator(
    val backStack: NavBackStack,
    private val clickLock: CardClickLock,
) {
    /**
     * Pushes a route. Navigation triggered inside the transition window
     * ([CardClickLock.NavigationWindowMillis]) is dropped so a double tap on a
     * card cannot open a second page while the first transition is running.
     */
    fun push(key: NavKey) {
        val identity = routeIdentity(key)
        if (backStack.any { routeIdentity(it) == identity }) return
        if (!clickLock.tryAcquire(CardClickLock.NavigationWindowMillis)) return
        backStack.add(key)
    }

    fun routeIdentity(key: NavKey): Any = key

    fun pop() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun current() = backStack.lastOrNull()
}
