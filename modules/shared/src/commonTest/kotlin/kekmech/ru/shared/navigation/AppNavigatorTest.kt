package kekmech.ru.shared.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class AppNavigatorTest {

    @Test
    fun initialStateStartsAtHomeRootWithoutBackStack() {
        val state = AppNavigatorState()

        assertEquals(RootTab.HOME, state.currentTab)
        assertEquals(AppRoute.Root(RootTab.HOME), state.currentRoute)
        assertEquals(listOf(AppRoute.Root(RootTab.HOME)), state.currentStack)
        assertFalse(state.canPop)
        for (tab in RootTab.entries) {
            assertEquals(listOf(AppRoute.Root(tab)), state.stackOf(tab))
        }
    }

    @Test
    fun switchingAcrossAllFiveTabsPreservesIndependentStacks() {
        val perTabSubRoute = mapOf(
            RootTab.HOME to AppRoute.Notes,
            RootTab.SCHEDULE to AppRoute.FreeAuditoriums,
            RootTab.BARS to AppRoute.EmployeeSchedules,
            RootTab.MAP to AppRoute.AuditoriumSchedule(auditoriumOid = "42", name = "A-101"),
            RootTab.PROFILE to AppRoute.AboutPrivacy,
        )

        var state = AppNavigatorState()
        for (tab in RootTab.entries) {
            state = state.selectTab(tab).push(perTabSubRoute.getValue(tab))
        }

        for (tab in RootTab.entries) {
            state = state.selectTab(tab)
            assertEquals(tab, state.currentTab)
            assertEquals(perTabSubRoute.getValue(tab), state.currentRoute)
            assertEquals(
                listOf(AppRoute.Root(tab), perTabSubRoute.getValue(tab)),
                state.currentStack,
            )
            assertTrue(state.canPop)
        }
    }

    @Test
    fun pushingOnHomeAndBarsKeepsNotesOnTopWhenReturningHome() {
        val state = AppNavigatorState()
            .push(AppRoute.Notes)
            .selectTab(RootTab.BARS)
            .push(AppRoute.EmployeeSchedules)
            .selectTab(RootTab.HOME)

        assertEquals(RootTab.HOME, state.currentTab)
        assertEquals(AppRoute.Notes, state.currentRoute)
        assertEquals(listOf(AppRoute.Root(RootTab.HOME), AppRoute.Notes), state.stackOf(RootTab.HOME))
        assertEquals(
            listOf(AppRoute.Root(RootTab.BARS), AppRoute.EmployeeSchedules),
            state.stackOf(RootTab.BARS),
        )
    }

    @Test
    fun reSelectingActiveTabPopsItsStackBackToRoot() {
        val initial = AppNavigatorState()
            .push(AppRoute.Notes)
            .push(AppRoute.Favorites)
            .selectTab(RootTab.BARS)
            .push(AppRoute.BarsDirectory)

        val afterRetap = initial.selectTab(RootTab.BARS)

        assertEquals(RootTab.BARS, afterRetap.currentTab)
        assertEquals(listOf(AppRoute.Root(RootTab.BARS)), afterRetap.currentStack)
        assertEquals(AppRoute.Root(RootTab.BARS), afterRetap.currentRoute)
        assertFalse(afterRetap.canPop)
        assertEquals(
            listOf(AppRoute.Root(RootTab.HOME), AppRoute.Notes, AppRoute.Favorites),
            afterRetap.stackOf(RootTab.HOME),
        )
    }

    @Test
    fun pushingDuplicateConsecutiveTopRouteIsDeduplicated() {
        val atRoot = AppNavigatorState()
        assertEquals(atRoot, atRoot.push(AppRoute.Root(RootTab.HOME)))
        assertEquals(1, atRoot.push(AppRoute.Root(RootTab.HOME)).currentStack.size)

        val withNotes = atRoot.push(AppRoute.Notes)
        val afterDuplicate = withNotes.push(AppRoute.Notes)
        assertEquals(withNotes, afterDuplicate)
        assertEquals(2, afterDuplicate.currentStack.size)

        val withParameterized = withNotes.push(AppRoute.GlobalSearch(initialQuery = "math"))
        val afterDuplicateParameterized = withParameterized.push(AppRoute.GlobalSearch(initialQuery = "math"))
        assertEquals(withParameterized, afterDuplicateParameterized)
        assertEquals(3, afterDuplicateParameterized.currentStack.size)

        val afterDifferentParam = withParameterized.push(AppRoute.GlobalSearch(initialQuery = "physics"))
        assertEquals(4, afterDifferentParam.currentStack.size)
        assertEquals(AppRoute.GlobalSearch(initialQuery = "physics"), afterDifferentParam.currentRoute)
    }

    @Test
    fun pushingNonConsecutiveRouteAppendsToStack() {
        val state = AppNavigatorState()
            .push(AppRoute.Notes)
            .push(AppRoute.Favorites)
            .push(AppRoute.Notes)

        assertEquals(
            listOf(AppRoute.Root(RootTab.HOME), AppRoute.Notes, AppRoute.Favorites, AppRoute.Notes),
            state.currentStack,
        )
    }

    @Test
    fun popStateReturnsOriginalWhenAtRootAndDropsTopSubRouteOtherwise() {
        val root = AppNavigatorState()
        assertEquals(root, root.pop())

        val pushed = root.push(AppRoute.Notes).push(AppRoute.Favorites)
        val poppedOnce = pushed.pop()

        assertEquals(AppRoute.Notes, poppedOnce.currentRoute)
        assertEquals(listOf(AppRoute.Root(RootTab.HOME), AppRoute.Notes), poppedOnce.currentStack)
        assertEquals(3, pushed.currentStack.size)

        val poppedTwice = poppedOnce.pop()
        assertEquals(AppRoute.Root(RootTab.HOME), poppedTwice.currentRoute)
        assertFalse(poppedTwice.canPop)
    }

    @Test
    fun navigatorPopReturnsTrueForSubRouteAndFalseAtRoot() {
        val navigator = AppNavigator()
        assertFalse(navigator.pop())
        assertEquals(AppRoute.Root(RootTab.HOME), navigator.currentRoute)

        navigator.push(AppRoute.Notes)
        assertTrue(navigator.canPop)
        assertTrue(navigator.pop())
        assertEquals(AppRoute.Root(RootTab.HOME), navigator.currentRoute)
        assertFalse(navigator.canPop)
        assertFalse(navigator.pop())
    }

    @Test
    fun handleBackPopsSubRouteThenSwitchesNonHomeRootToHomeThenReturnsFalse() {
        val navigator = AppNavigator()
        navigator.selectTab(RootTab.PROFILE)
        navigator.push(AppRoute.NotificationSettings)
        navigator.push(AppRoute.AboutPrivacy)

        assertTrue(navigator.handleBack())
        assertEquals(RootTab.PROFILE, navigator.currentTab)
        assertEquals(AppRoute.NotificationSettings, navigator.currentRoute)

        assertTrue(navigator.handleBack())
        assertEquals(RootTab.PROFILE, navigator.currentTab)
        assertEquals(AppRoute.Root(RootTab.PROFILE), navigator.currentRoute)

        assertTrue(navigator.handleBack())
        assertEquals(RootTab.HOME, navigator.currentTab)
        assertEquals(AppRoute.Root(RootTab.HOME), navigator.currentRoute)

        assertFalse(navigator.handleBack())
        assertEquals(RootTab.HOME, navigator.currentTab)
        assertEquals(AppRoute.Root(RootTab.HOME), navigator.currentRoute)
    }

    @Test
    fun stateHandleBackPopsSubRouteThenSwitchesToHomeThenStaysAtHome() {
        val initial = AppNavigatorState()
            .selectTab(RootTab.MAP)
            .push(AppRoute.QrScanner)

        val popped = initial.handleBack()
        assertEquals(RootTab.MAP, popped.currentTab)
        assertEquals(AppRoute.Root(RootTab.MAP), popped.currentRoute)

        val home = popped.handleBack()
        assertEquals(RootTab.HOME, home.currentTab)
        assertEquals(AppRoute.Root(RootTab.HOME), home.currentRoute)

        val stillHome = home.handleBack()
        assertEquals(home, stillHome)
    }

    @Test
    fun replaceRootSwitchesTabAndResetsItsStackWithoutAffectingOthers() {
        val initial = AppNavigatorState()
            .push(AppRoute.Notes)
            .selectTab(RootTab.SCHEDULE)
            .push(AppRoute.FreeAuditoriums)
            .push(AppRoute.AuditoriumSchedule(auditoriumOid = "7", name = "B-202"))
            .selectTab(RootTab.HOME)

        val replaced = initial.replaceRoot(RootTab.SCHEDULE)

        assertEquals(RootTab.SCHEDULE, replaced.currentTab)
        assertEquals(listOf(AppRoute.Root(RootTab.SCHEDULE)), replaced.currentStack)
        assertEquals(AppRoute.Root(RootTab.SCHEDULE), replaced.currentRoute)
        assertFalse(replaced.canPop)
        assertEquals(
            listOf(AppRoute.Root(RootTab.HOME), AppRoute.Notes),
            replaced.stackOf(RootTab.HOME),
        )
    }

    @Test
    fun resetTabClearsOtherTabSubStackWithoutChangingCurrentTab() {
        val initial = AppNavigatorState()
            .push(AppRoute.Notes)
            .selectTab(RootTab.BARS)
            .push(AppRoute.BarsDirectory)
            .push(AppRoute.BarsPortal(url = "https://bars.mpei.ru", title = "BARS"))

        val afterResetOther = initial.resetTab(RootTab.HOME)

        assertEquals(RootTab.BARS, afterResetOther.currentTab)
        assertEquals(AppRoute.BarsPortal(url = "https://bars.mpei.ru", title = "BARS"), afterResetOther.currentRoute)
        assertEquals(listOf(AppRoute.Root(RootTab.HOME)), afterResetOther.stackOf(RootTab.HOME))
        assertEquals(3, afterResetOther.currentStack.size)
    }

    @Test
    fun stackOfFallsBackToTabRootWhenStackMapEntryMissingOrEmpty() {
        val state = AppNavigatorState(
            currentTab = RootTab.PROFILE,
            stacks = mapOf(RootTab.PROFILE to emptyList()),
        )

        assertEquals(listOf(AppRoute.Root(RootTab.PROFILE)), state.currentStack)
        assertEquals(AppRoute.Root(RootTab.PROFILE), state.currentRoute)
        assertEquals(listOf(AppRoute.Root(RootTab.BARS)), state.stackOf(RootTab.BARS))
        assertFalse(state.canPop)
    }
}
