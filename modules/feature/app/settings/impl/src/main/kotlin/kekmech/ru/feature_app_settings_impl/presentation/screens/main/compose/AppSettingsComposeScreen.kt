package kekmech.ru.feature_app_settings_impl.presentation.screens.main.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_app_settings_api.domain.model.AppTheme
import kekmech.ru.feature_app_settings_impl.presentation.screens.main.elm.AppSettingsEffect
import kekmech.ru.feature_app_settings_impl.presentation.screens.main.elm.AppSettingsEvent
import kekmech.ru.feature_app_settings_impl.presentation.screens.main.elm.AppSettingsEvent.Ui
import kekmech.ru.feature_app_settings_impl.presentation.screens.main.elm.AppSettingsState
import kekmech.ru.feature_bars_api.BarsNotificationSettings
import kekmech.ru.feature_schedule_api.ScheduleNotificationSettings
import kekmech.ru.res_strings.R.string as Strings
import kekmech.ru.ui_kit_lists.ListItem
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_kit_switch.Switch
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.flow.Flow

@Composable
internal fun AppSettingsComposeScreen(
    state: AppSettingsState,
    effects: Flow<AppSettingsEffect>,
    onAccept: (AppSettingsEvent) -> Unit,
    onBackClick: (() -> Unit)? = null,
    onOpenFavorites: () -> Unit,
    onOpenScheduleNotifications: () -> Unit,
    notificationSettings: ScheduleNotificationSettings,
    barsNotificationSettings: BarsNotificationSettings,
    onOpenGithub: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenLanguageSelection: (String) -> Unit,
    onOpenMapTypeSelection: (String) -> Unit,
    onRecreateActivity: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(effects) {
        effects.collect { effect ->
            when (effect) {
                is AppSettingsEffect.RecreateActivity -> onRecreateActivity()
                is AppSettingsEffect.OpenLanguageSelectionDialog -> onOpenLanguageSelection(effect.selectedLanguage)
                is AppSettingsEffect.OpenMapTypeDialog -> onOpenMapTypeSelection(effect.mapType)
            }
        }
    }

    var isBarsLogoutDialogVisible by rememberSaveable { mutableStateOf(false) }
    if (isBarsLogoutDialogVisible) {
        BarsLogoutDialog(
            onConfirm = {
                isBarsLogoutDialogVisible = false
                onAccept(Ui.Action.LogoutBars)
            },
            onDismiss = { isBarsLogoutDialogVisible = false },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = stringResource(Strings.app_settings_screen_title),
                navigationIcon = {
                    onBackClick?.let { BackIconButton(onClick = it) }
                },
            )
        },
        containerColor = MpeixTheme.palette.background,
        modifier = modifier.fillMaxSize(),
    ) { innerPadding ->
        val appSettings = state.appSettings
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (appSettings != null) {
                // Section 1: Appearance
                item {
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_theme_title),
                        supportingText = stringResource(Strings.app_settings_theme_description),
                    )
                    SegmentedControl(
                        options = AppTheme.entries,
                        selected = appSettings.appTheme,
                        onSelect = { onAccept(Ui.Action.SetTheme(it)) },
                        label = { theme ->
                            when (theme) {
                                AppTheme.Light -> stringResource(Strings.app_settings_theme_light)
                                AppTheme.Dark -> stringResource(Strings.app_settings_theme_dark)
                                AppTheme.Oled -> "OLED"
                                AppTheme.System -> stringResource(Strings.app_settings_theme_system)
                            }
                        },
                        role = Role.RadioButton,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }

                item {
                    val langLabel = when (appSettings.languageCode) {
                        "ru_RU" -> "РУССКИЙ"
                        "en_US" -> "ENGLISH"
                        else -> ""
                    }
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_section_lang),
                        supportingText = stringResource(Strings.app_settings_section_lang_description),
                        trailingContent = {
                            SupportingText(text = langLabel)
                        },
                        modifier = Modifier.clickable {
                            onAccept(Ui.Click.Language)
                        },
                    )
                }

                if (state.isFeatureToggleSnowFlakesEnabled) {
                    item {
                        ListItem(
                            headlineText = stringResource(Strings.app_settings_snowy_mood),
                            trailingContent = {
                                Switch(
                                    checked = appSettings.isSnowEnabled,
                                    onCheckedChange = { isChecked ->
                                        onAccept(Ui.Action.SetSnowEnabled(isChecked))
                                    },
                                )
                            },
                        )
                    }
                }

                // Notifications: on / off right here
                item {
                    NotificationSettingsSection(
                        settings = notificationSettings,
                        barsSettings = barsNotificationSettings,
                        onOpenDetails = onOpenScheduleNotifications,
                    )
                }

                // Section 2: Schedule
                item {
                    SettingsSectionHeader(title = stringResource(Strings.app_settings_header_schedule))
                }
                item {
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_favorite_schedule_title),
                        supportingText = stringResource(Strings.app_settings_favorite_schedule_description),
                        modifier = Modifier.clickable {
                            onOpenFavorites()
                        },
                    )
                }
                item {
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_show_navigation_fab),
                        supportingText = stringResource(Strings.app_settings_show_navigation_fab_description),
                        trailingContent = {
                            Switch(
                                checked = appSettings.showNavigationButton,
                                onCheckedChange = { isChecked ->
                                    onAccept(Ui.Action.SetShowQuickNavigationFab(isChecked))
                                },
                            )
                        },
                    )
                }

                // Section 3: Map
                item {
                    SettingsSectionHeader(title = stringResource(Strings.app_settings_header_map))
                }
                item {
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_auto_hide_bottom_sheet),
                        supportingText = stringResource(Strings.app_settings_auto_hide_bottom_sheet_description),
                        trailingContent = {
                            Switch(
                                checked = appSettings.autoHideBottomSheet,
                                onCheckedChange = { isChecked ->
                                    onAccept(Ui.Action.SetAutoHideBottomSheet(isChecked))
                                },
                            )
                        },
                    )
                }
                item {
                    val mapTypeLabel = when (appSettings.mapAppearanceType) {
                        "hybrid" -> stringResource(Strings.change_map_type_hybrid).uppercase()
                        "scheme" -> stringResource(Strings.change_map_type_scheme).uppercase()
                        else -> ""
                    }
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_map_appearance_type),
                        trailingContent = {
                            SupportingText(text = mapTypeLabel)
                        },
                        modifier = Modifier.clickable {
                            onAccept(Ui.Click.MapType)
                        },
                    )
                }

                // Section 4: BARS, only while the student is signed in
                if (state.isBarsSignedIn) {
                    item {
                        SettingsSectionHeader(title = stringResource(Strings.app_settings_header_bars))
                    }
                    item {
                        ListItem(
                            headlineText = stringResource(Strings.app_settings_bars_logout_title),
                            supportingText = stringResource(Strings.app_settings_bars_logout_description),
                            modifier = Modifier.clickable { isBarsLogoutDialogVisible = true },
                        )
                    }
                }

                // Section 5: Support & Fork
                item {
                    SettingsSectionHeader(title = stringResource(Strings.app_settings_header_support))
                }
                item {
                    SupportCoffeeCard(
                        onOpen = onOpenLink,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                item {
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_repo_title),
                        supportingText = "github.com/team-ph4r0s/mpei-next",
                        modifier = Modifier.clickable {
                            onOpenGithub()
                        },
                    )
                }
                item {
                    ListItem(
                        headlineText = stringResource(Strings.app_settings_original_repo_title),
                        supportingText = "Форк от github.com/tonykolomeytsev/mpeiapp",
                        modifier = Modifier.clickable {
                            onOpenLink("https://github.com/tonykolomeytsev/mpeiapp")
                        },
                    )
                }

                // Section 6: Developers
                item {
                    DevelopersSection(onOpenProfile = onOpenLink)
                }

                // Version
                item {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = stringResource(
                            Strings.app_settings_app_version,
                            state.appVersionName.versionName.removePrefix("v"),
                        ),
                        style = MpeixTheme.typography.paragraphNormal,
                        color = MpeixTheme.palette.contentVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
internal fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MpeixTheme.typography.header4,
        color = MpeixTheme.palette.content,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
    )
}
