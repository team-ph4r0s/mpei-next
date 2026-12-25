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
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_kit_switch.MpeiSwitchRow
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme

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
            title = "Очистить кэш расписания?",
            message = "Сохранённые офлайн-недели будут удалены. Избранное, заметки и выбранная группа останутся.",
            confirmLabel = "Очистить",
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
            title = "Выйти из БАРС?",
            message = "Текущая сессия будет удалена с устройства. Для просмотра оценок понадобится снова войти.",
            confirmLabel = "Выйти",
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
            title = "Профиль",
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
            Section(title = "Профиль") {
                SegmentedSettingBlock(
                    title = "Роль в университете",
                    description = "Помогает подбирать сценарии расписания и подсказки",
                    options = UserRole.entries,
                    selected = userRole,
                    onSelect = onUserRoleChange,
                    label = ::roleTitle,
                )
            }

            Section(title = "Оформление") {
                SegmentedSettingBlock(
                    title = "Тема оформления",
                    description = "Светлая, тёмная, OLED или как в настройках системы",
                    options = ThemeMode.entries,
                    selected = themeMode,
                    onSelect = onThemeChange,
                    label = ::themeTitle,
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                SegmentedSettingBlock(
                    title = "Язык интерфейса",
                    description = "Выбор сохраняется локально и применяется к поддерживаемым строкам",
                    options = AppLanguage.entries,
                    selected = appLanguage,
                    onSelect = onAppLanguageChange,
                    label = ::languageTitle,
                )
            }

            Section(title = "Данные и расписание") {
                ActionRow(
                    title = "Экспорт расписания (.ics)",
                    subtitle = if (hasSchedule) {
                        "Сохранить текущую неделю и поделиться файлом"
                    } else {
                        "Сначала выберите группу или преподавателя"
                    },
                    icon = MpeiIcons.Share,
                    enabled = hasSchedule,
                    onClick = onExportSchedule,
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = "Очистить кэш",
                    subtitle = "Удалить сохранённые офлайн-копии недель",
                    icon = MpeiIcons.Delete,
                    onClick = { showClearCacheDialog = true },
                )
            }

            if (!statusMessage.isNullOrBlank()) {
                StatusBanner(message = statusMessage)
            }

            Section(title = "Уведомления") {
                MpeiSwitchRow(
                    title = "Изменения в расписании",
                    subtitle = "Уведомление, когда в ближайших трёх неделях пару заменили, отменили или перенесли. " +
                        "Система сама выбирает, когда проверять расписание, обычно несколько раз в день.",
                    checked = state.changeAlerts,
                    onCheckedChange = reminders::setChangeAlerts,
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                MpeiSwitchRow(
                    title = "Напоминания о занятиях",
                    subtitle = "Практические и лабораторные занятия. Ночью (с 23:00 до 07:00) уведомления не приходят: " +
                        "они переносятся на 07:00.",
                    checked = state.enabled,
                    onCheckedChange = reminders::setEnabled,
                )
                if (state.enabled) {
                    HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                    MpeiSwitchRow(
                        title = "За 24 часа до начала",
                        checked = state.dayBefore,
                        onCheckedChange = { reminders.setKindEnabled(ReminderKind.DAY_BEFORE, it) },
                    )
                    HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                    MpeiSwitchRow(
                        title = "За 5 часов до начала",
                        checked = state.hoursBefore,
                        onCheckedChange = { reminders.setKindEnabled(ReminderKind.HOURS_BEFORE, it) },
                    )
                }
            }

            if (state.permissionDenied) {
                Hint(
                    text = "Уведомления для МЭИ.Хаб отключены, напоминания не будут показываться. " +
                        "Включите их в настройках устройства в разделе уведомлений.",
                    error = true,
                )
            }
            if (state.enabled) {
                Hint(
                    text = when {
                        !hasSchedule -> "Выберите группу или преподавателя на вкладке «Расписание»."
                        state.planned == 0 -> "Подходящих занятий в ближайшие три недели нет."
                        else -> "Запланировано напоминаний: ${state.planned}. Они обновляются при каждом открытии приложения."
                    },
                )
            }

            if (isBarsSignedIn) {
                Section(title = "БАРС") {
                    ActionRow(
                        title = "Выйти из БАРС",
                        subtitle = "Удалить сохранённую сессию на устройстве",
                        icon = MpeiIcons.Logout,
                        tint = palette.error,
                        onClick = { showBarsLogoutDialog = true },
                    )
                }
            }

            Section(title = "О приложении") {
                ActionRow(
                    title = "О приложении и конфиденциальность",
                    subtitle = "Локальное хранение данных, исходный код и лицензии",
                    icon = MpeiIcons.Info,
                    trailingIcon = MpeiIcons.ChevronRight,
                    onClick = onOpenAboutPrivacy,
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = "Репозиторий MPEI.Hub",
                    subtitle = "github.com/team-ph4r0s/mpei-next",
                    icon = MpeiIcons.ExternalLink,
                    onClick = { runCatching { uriHandler.openUri(REPO_URL) } },
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = "Завести Issue или Pull Request",
                    subtitle = "Ошибки и пожелания",
                    icon = MpeiIcons.ExternalLink,
                    onClick = { runCatching { uriHandler.openUri(ISSUES_URL) } },
                )
                HorizontalDivider(thickness = BorderWidth, color = palette.outline)
                ActionRow(
                    title = "Оригинальный проект (MpeiX)",
                    subtitle = "github.com/tonykolomeytsev/mpeiapp",
                    icon = MpeiIcons.ExternalLink,
                    onClick = { runCatching { uriHandler.openUri(ORIGINAL_REPO_URL) } },
                )
            }

            Spacer(modifier = Modifier.height(ScreenBottomPadding))
        }
    }
}

private fun roleTitle(role: UserRole): String = when (role) {
    UserRole.STUDENT -> "Студент"
    UserRole.STAFF -> "Сотрудник"
}

private fun themeTitle(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "Система"
    ThemeMode.LIGHT -> "Светлая"
    ThemeMode.DARK -> "Тёмная"
    ThemeMode.OLED -> "OLED"
}

private fun languageTitle(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> "Система"
    AppLanguage.RU -> "Русский"
    AppLanguage.EN -> "English"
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
    label: (T) -> String,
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
                text = "Отмена",
                onClick = onDismiss,
            )
        },
    )
}
