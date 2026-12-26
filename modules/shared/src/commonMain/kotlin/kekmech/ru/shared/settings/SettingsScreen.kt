package kekmech.ru.shared.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.ReminderKind
import kekmech.ru.feature_schedule_shared.RemindersController
import kekmech.ru.lib_settings.AppLanguage
import kekmech.ru.lib_settings.ThemeMode
import kekmech.ru.lib_settings.UserRole
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.prof_about_privacy_subtitle
import kekmech.ru.res_strings_cmp.prof_about_privacy_title
import kekmech.ru.res_strings_cmp.prof_bars_logout_confirm
import kekmech.ru.res_strings_cmp.prof_bars_logout_dialog_message
import kekmech.ru.res_strings_cmp.prof_bars_logout_dialog_title
import kekmech.ru.res_strings_cmp.prof_bars_logout_subtitle
import kekmech.ru.res_strings_cmp.prof_bars_logout_title
import kekmech.ru.res_strings_cmp.prof_cancel
import kekmech.ru.res_strings_cmp.prof_change_alerts_subtitle
import kekmech.ru.res_strings_cmp.prof_change_alerts_title
import kekmech.ru.res_strings_cmp.prof_clear_cache_confirm
import kekmech.ru.res_strings_cmp.prof_clear_cache_dialog_message
import kekmech.ru.res_strings_cmp.prof_clear_cache_dialog_title
import kekmech.ru.res_strings_cmp.prof_clear_cache_subtitle
import kekmech.ru.res_strings_cmp.prof_clear_cache_title
import kekmech.ru.res_strings_cmp.prof_export_schedule_subtitle_empty
import kekmech.ru.res_strings_cmp.prof_export_schedule_subtitle_ready
import kekmech.ru.res_strings_cmp.prof_export_schedule_title
import kekmech.ru.res_strings_cmp.prof_issues_subtitle
import kekmech.ru.res_strings_cmp.prof_issues_title
import kekmech.ru.res_strings_cmp.prof_language_description
import kekmech.ru.res_strings_cmp.prof_language_en
import kekmech.ru.res_strings_cmp.prof_language_ru
import kekmech.ru.res_strings_cmp.prof_language_system
import kekmech.ru.res_strings_cmp.prof_language_title
import kekmech.ru.res_strings_cmp.prof_notifications_permission_denied
import kekmech.ru.res_strings_cmp.prof_original_repo_title
import kekmech.ru.res_strings_cmp.prof_reminder_day_before
import kekmech.ru.res_strings_cmp.prof_reminder_hours_before
import kekmech.ru.res_strings_cmp.prof_reminders_hint_no_schedule
import kekmech.ru.res_strings_cmp.prof_reminders_hint_none
import kekmech.ru.res_strings_cmp.prof_reminders_hint_planned
import kekmech.ru.res_strings_cmp.prof_reminders_subtitle
import kekmech.ru.res_strings_cmp.prof_reminders_title
import kekmech.ru.res_strings_cmp.prof_repo_title
import kekmech.ru.res_strings_cmp.prof_role_description
import kekmech.ru.res_strings_cmp.prof_role_staff
import kekmech.ru.res_strings_cmp.prof_role_student
import kekmech.ru.res_strings_cmp.prof_role_title
import kekmech.ru.res_strings_cmp.prof_section_about
import kekmech.ru.res_strings_cmp.prof_section_appearance
import kekmech.ru.res_strings_cmp.prof_section_bars
import kekmech.ru.res_strings_cmp.prof_section_data_schedule
import kekmech.ru.res_strings_cmp.prof_section_notifications
import kekmech.ru.res_strings_cmp.prof_section_profile
import kekmech.ru.res_strings_cmp.prof_theme_dark
import kekmech.ru.res_strings_cmp.prof_theme_description
import kekmech.ru.res_strings_cmp.prof_theme_light
import kekmech.ru.res_strings_cmp.prof_theme_oled
import kekmech.ru.res_strings_cmp.prof_theme_system
import kekmech.ru.res_strings_cmp.prof_theme_title
import kekmech.ru.res_strings_cmp.prof_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_kit_switch.MpeiSwitchRow
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private const val REPO_URL = "https://github.com/team-ph4r0s/mpei-next"
private const val ISSUES_URL = "$REPO_URL/issues"
private const val ORIGINAL_REPO_URL = "https://github.com/tonykolomeytsev/mpeiapp"

private val ScreenHorizontalPadding = 16.dp
private val ScreenBottomPadding = 24.dp
private val SectionSpacing = 8.dp
private val CardCornerRadius = 16.dp
private val DialogCornerRadius = 16.dp
private val BorderWidth = 1.dp
private val RowMinHeight = 52.dp
private val RowHorizontalPadding = 16.dp
private val RowVerticalPadding = 12.dp
private val RowIconSize = 20.dp
private val TrailingIconSize = 18.dp
private val StatusBannerRadius = 10.dp

private const val DisabledContentAlpha = 0.5f

/**
 * Unified Profile & Settings tab: role, appearance, language, schedule export/cache,
 * platform-neutral notification controls, BARS session management, and project info links.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun SettingsScreen(
    reminders: RemindersController,
    hasSchedule: Boolean,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    onBack: () -> Unit,
    userRole: UserRole = UserRole.STUDENT,
    onUserRoleChange: (UserRole) -> Unit = {},
    appLanguage: AppLanguage = AppLanguage.SYSTEM,
    onAppLanguageChange: (AppLanguage) -> Unit = {},
    isBarsSignedIn: Boolean = false,
    onBarsLogout: () -> Unit = {},
    onExportSchedule: () -> Unit = {},
    onClearCache: () -> Unit = {},
    onOpenAboutPrivacy: () -> Unit = {},
    statusMessage: String? = null,
    showBackButton: Boolean = true,
) {
    val palette = MpeixTheme.palette
    val state by reminders.state.collectAsState()
    val uriHandler = LocalUriHandler.current

    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showBarsLogoutDialog by remember { mutableStateOf(false) }

    if (showClearCacheDialog) {
        ConfirmActionDialog(
            icon = MpeiIcons.Delete,
            title = stringResource(Res.string.prof_clear_cache_dialog_title),
            message = stringResource(Res.string.prof_clear_cache_dialog_message),
            confirmLabel = stringResource(Res.string.prof_clear_cache_confirm),
            onConfirm = {
                showClearCacheDialog = false
                onClearCache()
            },
            onDismiss = { showClearCacheDialog = false },
        )
    }

    if (showBarsLogoutDialog) {
        ConfirmActionDialog(
            icon = MpeiIcons.Logout,
            title = stringResource(Res.string.prof_bars_logout_dialog_title),
            message = stringResource(Res.string.prof_bars_logout_dialog_message),
            confirmLabel = stringResource(Res.string.prof_bars_logout_confirm),
            onConfirm = {
                showBarsLogoutDialog = false
                onBarsLogout()
            },
            onDismiss = { showBarsLogoutDialog = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
    ) {
        TopAppBar(
            title = stringResource(Res.string.prof_title),
            navigationIcon = {
                if (showBackButton) {
                    BackIconButton(onBack)
                }
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            showDivider = true,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenHorizontalPadding, vertical = SectionSpacing),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            Section(title = stringResource(Res.string.prof_section_profile)) {
                SegmentedSettingBlock(
                    title = stringResource(Res.string.prof_role_title),
                    description = stringResource(Res.string.prof_role_description),
                    options = UserRole.entries,
                    selected = userRole,
                    onSelect = onUserRoleChange,
                    label = { roleTitle(it) },
                )
            }

            Section(title = stringResource(Res.string.prof_section_appearance)) {
                SegmentedSettingBlock(
                    title = stringResource(Res.string.prof_theme_title),
                    description = stringResource(Res.string.prof_theme_description),
                    options = ThemeMode.entries,
                    selected = themeMode,
                    onSelect = onThemeChange,
                    label = { themeTitle(it) },
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                SegmentedSettingBlock(
                    title = stringResource(Res.string.prof_language_title),
                    description = stringResource(Res.string.prof_language_description),
                    options = AppLanguage.entries,
                    selected = appLanguage,
                    onSelect = onAppLanguageChange,
                    label = { languageTitle(it) },
                )
            }

            Section(title = stringResource(Res.string.prof_section_data_schedule)) {
                ActionRow(
                    title = stringResource(Res.string.prof_export_schedule_title),
                    subtitle = if (hasSchedule) {
                        stringResource(Res.string.prof_export_schedule_subtitle_ready)
                    } else {
                        stringResource(Res.string.prof_export_schedule_subtitle_empty)
                    },
                    icon = MpeiIcons.Share,
                    enabled = hasSchedule,
                    onClick = onExportSchedule,
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = stringResource(Res.string.prof_clear_cache_title),
                    subtitle = stringResource(Res.string.prof_clear_cache_subtitle),
                    icon = MpeiIcons.Delete,
                    onClick = { showClearCacheDialog = true },
                )
            }

            if (!statusMessage.isNullOrBlank()) {
                StatusBanner(message = statusMessage)
            }

            Section(title = stringResource(Res.string.prof_section_notifications)) {
                MpeiSwitchRow(
                    title = stringResource(Res.string.prof_change_alerts_title),
                    subtitle = stringResource(Res.string.prof_change_alerts_subtitle),
                    checked = state.changeAlerts,
                    onCheckedChange = reminders::setChangeAlerts,
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                MpeiSwitchRow(
                    title = stringResource(Res.string.prof_reminders_title),
                    subtitle = stringResource(Res.string.prof_reminders_subtitle),
                    checked = state.enabled,
                    onCheckedChange = reminders::setEnabled,
                )
                if (state.enabled) {
                    HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                    MpeiSwitchRow(
                        title = stringResource(Res.string.prof_reminder_day_before),
                        checked = state.dayBefore,
                        onCheckedChange = { reminders.setKindEnabled(ReminderKind.DAY_BEFORE, it) },
                    )
                    HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                    MpeiSwitchRow(
                        title = stringResource(Res.string.prof_reminder_hours_before),
                        checked = state.hoursBefore,
                        onCheckedChange = { reminders.setKindEnabled(ReminderKind.HOURS_BEFORE, it) },
                    )
                }
            }

            if (state.permissionDenied) {
                Hint(
                    text = stringResource(Res.string.prof_notifications_permission_denied),
                    error = true,
                )
            }
            if (state.enabled) {
                Hint(
                    text = when {
                        !hasSchedule -> stringResource(Res.string.prof_reminders_hint_no_schedule)
                        state.planned == 0 -> stringResource(Res.string.prof_reminders_hint_none)
                        else -> stringResource(Res.string.prof_reminders_hint_planned, state.planned)
                    },
                )
            }

            if (isBarsSignedIn) {
                Section(title = stringResource(Res.string.prof_section_bars)) {
                    ActionRow(
                        title = stringResource(Res.string.prof_bars_logout_title),
                        subtitle = stringResource(Res.string.prof_bars_logout_subtitle),
                        icon = MpeiIcons.Logout,
                        tint = palette.error,
                        onClick = { showBarsLogoutDialog = true },
                    )
                }
            }

            Section(title = stringResource(Res.string.prof_section_about)) {
                ActionRow(
                    title = stringResource(Res.string.prof_about_privacy_title),
                    subtitle = stringResource(Res.string.prof_about_privacy_subtitle),
                    icon = MpeiIcons.Info,
                    trailingIcon = MpeiIcons.ChevronRight,
                    onClick = onOpenAboutPrivacy,
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = stringResource(Res.string.prof_repo_title),
                    subtitle = "github.com/team-ph4r0s/mpei-next",
                    icon = MpeiIcons.ExternalLink,
                    onClick = { runCatching { uriHandler.openUri(REPO_URL) } },
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = stringResource(Res.string.prof_issues_title),
                    subtitle = stringResource(Res.string.prof_issues_subtitle),
                    icon = MpeiIcons.ExternalLink,
                    onClick = { runCatching { uriHandler.openUri(ISSUES_URL) } },
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = stringResource(Res.string.prof_original_repo_title),
                    subtitle = "github.com/tonykolomeytsev/mpeiapp",
                    icon = MpeiIcons.ExternalLink,
                    onClick = { runCatching { uriHandler.openUri(ORIGINAL_REPO_URL) } },
                )
            }

            Spacer(modifier = Modifier.height(ScreenBottomPadding))
        }
    }
}

@Composable
private fun roleTitle(role: UserRole): String = when (role) {
    UserRole.STUDENT -> stringResource(Res.string.prof_role_student)
    UserRole.STAFF -> stringResource(Res.string.prof_role_staff)
}

@Composable
private fun themeTitle(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> stringResource(Res.string.prof_theme_system)
    ThemeMode.LIGHT -> stringResource(Res.string.prof_theme_light)
    ThemeMode.DARK -> stringResource(Res.string.prof_theme_dark)
    ThemeMode.OLED -> stringResource(Res.string.prof_theme_oled)
}

@Composable
private fun languageTitle(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(Res.string.prof_language_system)
    AppLanguage.RU -> stringResource(Res.string.prof_language_ru)
    AppLanguage.EN -> stringResource(Res.string.prof_language_en)
}

@Composable
private fun Section(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MpeixTheme.palette
    Text(
        text = title,
        modifier = Modifier.padding(start = 4.dp, top = 12.dp),
        style = MpeixTheme.typography.labelBig.copy(fontWeight = FontWeight.Bold),
        color = palette.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
    ) {
        Column(content = content)
    }
}

@Composable
private fun <T> SegmentedSettingBlock(
    title: String,
    description: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    val palette = MpeixTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(RowHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MpeixTheme.typography.paragraphBigAccent,
            color = palette.content,
        )
        Text(
            text = description,
            style = MpeixTheme.typography.paragraphNormal,
            color = palette.contentVariant,
        )
        SegmentedControl(
            options = options,
            selected = selected,
            onSelect = onSelect,
            label = { option -> label(option) },
            modifier = Modifier.fillMaxWidth(),
            role = Role.RadioButton,
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color? = null,
    trailingIcon: ImageVector? = null,
) {
    val palette = MpeixTheme.palette
    val effectiveTitleColor = when {
        !enabled -> palette.contentDisabled
        tint != null -> tint
        else -> palette.content
    }
    val effectiveIconTint = when {
        !enabled -> palette.contentDisabled
        tint != null -> tint
        else -> palette.contentVariant
    }
    val effectiveSubtitleColor = if (enabled) {
        palette.contentVariant
    } else {
        palette.contentDisabled.copy(alpha = DisabledContentAlpha)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = RowHorizontalPadding, vertical = RowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = effectiveIconTint,
            modifier = Modifier.size(RowIconSize),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MpeixTheme.typography.paragraphBigAccent,
                color = effectiveTitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MpeixTheme.typography.paragraphNormal,
                color = effectiveSubtitleColor,
            )
        }
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = if (enabled) palette.contentVariant else palette.contentDisabled,
                modifier = Modifier.size(TrailingIconSize),
            )
        }
    }
}

@Composable
private fun StatusBanner(message: String) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(StatusBannerRadius),
        color = palette.surfacePlus1,
        border = BorderStroke(BorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = MpeiIcons.Info,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(TrailingIconSize),
            )
            Text(
                text = message,
                style = MpeixTheme.typography.labelBig,
                color = palette.content,
            )
        }
    }
}

@Composable
private fun Hint(
    text: String,
    error: Boolean = false,
) {
    val palette = MpeixTheme.palette
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 4.dp),
        style = MpeixTheme.typography.paragraphNormal,
        color = if (error) palette.error else palette.contentVariant,
    )
}

@Composable
private fun ConfirmActionDialog(
    icon: ImageVector,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val dialogShape = RoundedCornerShape(DialogCornerRadius)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (palette.isOled) {
            Modifier.border(BorderWidth, palette.outline, dialogShape)
        } else {
            Modifier
        },
        shape = dialogShape,
        containerColor = palette.surface,
        titleContentColor = palette.content,
        textContentColor = palette.content,
        tonalElevation = 0.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.error,
                    modifier = Modifier.size(RowIconSize),
                )
                Text(
                    text = title,
                    style = MpeixTheme.typography.header4,
                    color = palette.content,
                )
            }
        },
        text = {
            Text(
                text = message,
                style = MpeixTheme.typography.paragraphNormal,
                color = palette.contentVariant,
            )
        },
        confirmButton = {
            MpeiSecondaryButton(
                text = confirmLabel,
                onClick = onConfirm,
            )
        },
        dismissButton = {
            MpeiGhostButton(
                text = stringResource(Res.string.prof_cancel),
                onClick = onDismiss,
            )
        },
    )
}
