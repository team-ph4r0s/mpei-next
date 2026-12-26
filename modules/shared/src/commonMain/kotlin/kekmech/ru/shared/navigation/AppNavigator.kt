package kekmech.ru.shared.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Unified A6 root tabs for the application shell. */
public enum class RootTab {
    HOME,
    SCHEDULE,
    BARS,
    MAP,
    PROFILE,
}

/** Immutable navigation destinations reachable inside the shared application shell. */
public sealed interface AppRoute {
    public data class Root(public val tab: RootTab) : AppRoute
    public data object Notes : AppRoute
    public data class NotesFiltered(public val initialQuery: String) : AppRoute
    public data object Favorites : AppRoute
    public data class GlobalSearch(public val initialQuery: String = "") : AppRoute
    public data class SchedulePreview(public val name: String, public val type: String) : AppRoute
    public data object FreeAuditoriums : AppRoute
    public data class AuditoriumSchedule(public val auditoriumOid: String, public val name: String) : AppRoute
    public data class BarsPortal(public val url: String, public val title: String) : AppRoute
    public data object EmployeeSchedules : AppRoute
    public data object BarsDirectory : AppRoute
    public data object QrScanner : AppRoute
    public data object QrPresenter : AppRoute
    public data object NotificationSettings : AppRoute
    public data object AboutPrivacy : AppRoute
    public data object Onboarding : AppRoute
}

/**
 * Pure Kotlin immutable state machine holding the active tab and per-tab back stacks.
 * Contains no Compose runtime dependency so `commonTest` can exercise transitions directly.
 */
public data class AppNavigatorState(
    public val currentTab: RootTab = RootTab.HOME,
    public val stacks: Map<RootTab, List<AppRoute>> = initialStacks(),
) {
    public val currentStack: List<AppRoute>
        get() = stackOf(currentTab)

    public val currentRoute: AppRoute
        get() = currentStack.last()

    public val canPop: Boolean
        get() = currentStack.size > 1

    public fun stackOf(tab: RootTab): List<AppRoute> =
        stacks[tab]?.takeIf { it.isNotEmpty() } ?: listOf(AppRoute.Root(tab))

    public fun selectTab(tab: RootTab): AppNavigatorState =
        if (tab == currentTab) {
            resetTab(tab)
        } else {
            copy(currentTab = tab)
        }

    public fun push(route: AppRoute): AppNavigatorState {
        val stack = currentStack
        if (stack.last() == route) return this
        return copy(stacks = stacks + (currentTab to (stack + route)))
    }

    public fun pop(): AppNavigatorState {
        val stack = currentStack
        if (stack.size <= 1) return this
        return copy(stacks = stacks + (currentTab to stack.dropLast(1)))
    }

    public fun replaceRoot(tab: RootTab): AppNavigatorState =
        copy(
            currentTab = tab,
            stacks = stacks + (tab to listOf(AppRoute.Root(tab))),
        )

    public fun handleBack(): AppNavigatorState =
        when {
            canPop -> pop()
            currentTab != RootTab.HOME -> selectTab(RootTab.HOME)
            else -> this
        }

    public fun resetTab(tab: RootTab): AppNavigatorState =
        copy(stacks = stacks + (tab to listOf(AppRoute.Root(tab))))

    public companion object {
        public fun initialStacks(): Map<RootTab, List<AppRoute>> =
            RootTab.entries.associateWith { tab -> listOf(AppRoute.Root(tab)) }
    }
}

/** Compose-observable wrapper around [AppNavigatorState]. */
@Stable
public class AppNavigator(
    initialState: AppNavigatorState = AppNavigatorState(),
) {
    public var state: AppNavigatorState by mutableStateOf(initialState)
        private set

    public val currentTab: RootTab
        get() = state.currentTab

    public val currentStack: List<AppRoute>
        get() = state.currentStack

    public val currentRoute: AppRoute
        get() = state.currentRoute

    public val canPop: Boolean
        get() = state.canPop

    public fun stackOf(tab: RootTab): List<AppRoute> = state.stackOf(tab)

    public fun selectTab(tab: RootTab) {
        state = state.selectTab(tab)
    }

    public fun push(route: AppRoute) {
        state = state.push(route)
    }

    public fun pop(): Boolean {
        if (!state.canPop) return false
        state = state.pop()
        return true
    }

    public fun replaceRoot(tab: RootTab) {
        state = state.replaceRoot(tab)
    }

    public fun handleBack(): Boolean {
        if (pop()) return true
        if (currentTab != RootTab.HOME) {
            selectTab(RootTab.HOME)
            return true
        }
        return false
    }

    public fun resetTab(tab: RootTab) {
        state = state.resetTab(tab)
    }
}
