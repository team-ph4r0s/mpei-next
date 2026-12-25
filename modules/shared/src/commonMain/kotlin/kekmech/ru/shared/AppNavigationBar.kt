package kekmech.ru.shared

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.tab_bars
import kekmech.ru.res_strings_cmp.tab_home
import kekmech.ru.res_strings_cmp.tab_map
import kekmech.ru.res_strings_cmp.tab_profile
import kekmech.ru.res_strings_cmp.tab_schedule
import kekmech.ru.shared.navigation.RootTab
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_navigationbar.MpeiNavigationRail
import kekmech.ru.ui_kit_navigationbar.MpeiNavigationRailItem
import kekmech.ru.ui_kit_navigationbar.NavigationBar
import kekmech.ru.ui_kit_navigationbar.NavigationBarItem
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class RootTabDestination(
    val tab: RootTab,
    val icon: ImageVector,
    val labelRes: StringResource,
)

private val RootTabDestinations: List<RootTabDestination> = listOf(
    RootTabDestination(RootTab.HOME, MpeiIcons.Home, Res.string.tab_home),
    RootTabDestination(RootTab.SCHEDULE, MpeiIcons.Schedule, Res.string.tab_schedule),
    RootTabDestination(RootTab.BARS, MpeiIcons.Bars, Res.string.tab_bars),
    RootTabDestination(RootTab.MAP, MpeiIcons.Map, Res.string.tab_map),
    RootTabDestination(RootTab.PROFILE, MpeiIcons.Profile, Res.string.tab_profile),
)

/** Unified A6 5-tab bottom navigation bar for compact widths. */
@Composable
internal fun AppNavigationBar(
    selectedTab: RootTab,
    onSelect: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        RootTabDestinations.forEach { destination ->
            NavigationBarItem(
                selected = selectedTab == destination.tab,
                onClick = { onSelect(destination.tab) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = stringResource(destination.labelRes),
            )
        }
    }
}

/** Companion navigation rail sharing the unified A6 5-tab model for wide screens. */
@Composable
internal fun AppNavigationRail(
    selectedTab: RootTab,
    onSelect: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    MpeiNavigationRail(modifier = modifier) {
        RootTabDestinations.forEach { destination ->
            MpeiNavigationRailItem(
                selected = selectedTab == destination.tab,
                onClick = { onSelect(destination.tab) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = stringResource(destination.labelRes),
            )
        }
    }
}
