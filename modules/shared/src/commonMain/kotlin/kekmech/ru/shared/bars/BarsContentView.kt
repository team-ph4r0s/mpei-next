@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.BarsTab
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.action_cancel
import kekmech.ru.res_strings_cmp.action_refresh
import kekmech.ru.res_strings_cmp.bars_logout_confirm_body
import kekmech.ru.res_strings_cmp.bars_logout_confirm_title
import kekmech.ru.res_strings_cmp.bars_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiDangerButton
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val HeaderTopPadding = 10.dp
private val HeaderEndPadding = 4.dp
private val HeaderTitleSpacing = 2.dp
private val HeaderActionSpacing = 2.dp
private val ControlsSpacing = 10.dp
private val HeaderIconSize = 20.dp
private val MinTouchTarget = 48.dp
private val BorderWidth = 1.dp
private val PickerCornerRadius = 10.dp
private val PickerHorizontalPadding = 12.dp
private val PickerVerticalPadding = 10.dp
private val PickerIconSize = 18.dp
private val PickerElementSpacing = 8.dp
private val MenuCornerRadius = 12.dp
private val MenuShadowElevation = 4.dp
private val MenuCheckIconSize = 18.dp
private val DialogCornerRadius = 16.dp
private val DialogIconSize = 20.dp
private val DialogTitleSpacing = 10.dp
private val BannerTimestampSpacing = 4.dp
private val BannerTimestampStartPadding = 4.dp

private const val DISABLED_ALPHA = 0.5f
private const val TABULAR_NUMERALS = "tnum"
private const val SNAPSHOT_SAVED_PREFIX = "Сохранено: "
private const val TIMESTAMP_PAD_WIDTH = 2
private const val TIMESTAMP_PAD_CHAR = '0'
private const val TAB_MARKS_LABEL = "Оценки"
private const val TAB_SUMMARY_LABEL = "Сводка"
private const val TAB_ATTENDANCE_LABEL = "Посещаемость"
private const val SEMESTER_PLACEHOLDER = "Семестр"
private const val SIGN_OUT_LABEL = "Выйти"
private const val PORTAL_SERVICES_LABEL = "Сервисы портала"

internal val NoPortalServicesAction: () -> Unit = {}

/**
 * Signed-in BARS cabinet shell with identity header, semester picker pill,
 * segmented tab switcher, and pull-to-refresh tab content.
 */
@Suppress("LongParameterList")
@Composable
internal fun ContentView(
    state: BarsUiState.Content,
    onSemester: (String) -> Unit,
    onTab: (BarsTab) -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    onOpenQrScanner: () -> Unit = {},
    onOpenPortalServices: () -> Unit = NoPortalServicesAction,
    onOpenTeacherSchedule: (String) -> Unit = {},
    onOpenDisciplineNotes: (String) -> Unit = {},
) {
    val palette = MpeixTheme.palette
    var showSignOutDialog by remember { mutableStateOf(false) }

    if (showSignOutDialog) {
        SignOutConfirmDialog(
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = HeaderTopPadding, bottom = ControlsSpacing),
            verticalArrangement = Arrangement.spacedBy(ControlsSpacing),
        ) {
            BarsContentHeader(
                studentName = state.studentName,
                group = state.group,
                loading = state.loading,
                onRefresh = onRefresh,
                onRequestSignOut = { showSignOutDialog = true },
                onOpenPortalServices = onOpenPortalServices,
            )

            SemesterPicker(
                state = state,
                onSemester = onSemester,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenHorizontalPadding),
            )

            SegmentedControl(
                options = BarsTab.entries,
                selected = state.tab,
                onSelect = onTab,
                label = { tab ->
                    when (tab) {
                        BarsTab.MARKS -> TAB_MARKS_LABEL
                        BarsTab.SUMMARY -> TAB_SUMMARY_LABEL
                        BarsTab.ATTENDANCE -> TAB_ATTENDANCE_LABEL
                    }
                },
                modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
            )
        }

        HorizontalDivider(thickness = BorderWidth, color = palette.outline)

        SessionStatusSection(
            offline = state.offline,
            error = state.error,
            snapshotSavedAtEpochMs = state.snapshotSavedAtEpochMs,
            onRetry = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenHorizontalPadding)
                .padding(top = ControlsSpacing),
        )

        PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when (state.tab) {
                BarsTab.MARKS -> BarsMarksTab(
                    state = state,
                    onOpenTeacherSchedule = onOpenTeacherSchedule,
                    onOpenDisciplineNotes = onOpenDisciplineNotes,
                    modifier = Modifier.fillMaxSize(),
                )
                BarsTab.SUMMARY -> BarsSummaryTab(
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                )
                BarsTab.ATTENDANCE -> BarsAttendanceTab(
                    state = state,
                    onOpenQrScanner = onOpenQrScanner,
                    onOpenTeacherSchedule = onOpenTeacherSchedule,
                    onOpenDisciplineNotes = onOpenDisciplineNotes,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun SessionStatusSection(
    offline: Boolean,
    error: String?,
    snapshotSavedAtEpochMs: Long?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasError = !error.isNullOrBlank()
    if (!offline && !hasError) return

    val timestamp = remember(offline, snapshotSavedAtEpochMs) {
        if (offline && snapshotSavedAtEpochMs != null) {
            formatSnapshotTimestamp(snapshotSavedAtEpochMs)
        } else {
            null
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(BannerTimestampSpacing),
    ) {
        BarsSessionBanner(
            offline = offline,
            error = error,
            onRetry = onRetry,
        )
        if (timestamp != null) {
            Text(
                text = "$SNAPSHOT_SAVED_PREFIX$timestamp",
                style = MpeixTheme.typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = MpeixTheme.palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = BannerTimestampStartPadding),
            )
        }
    }
}

@OptIn(ExperimentalTime::class)
private fun formatSnapshotTimestamp(epochMs: Long): String {
    val local = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(TimeZone.currentSystemDefault())
    val day = local.day.toString().padStart(TIMESTAMP_PAD_WIDTH, TIMESTAMP_PAD_CHAR)
    val month = local.month.number.toString().padStart(TIMESTAMP_PAD_WIDTH, TIMESTAMP_PAD_CHAR)
    val hour = local.hour.toString().padStart(TIMESTAMP_PAD_WIDTH, TIMESTAMP_PAD_CHAR)
    val minute = local.minute.toString().padStart(TIMESTAMP_PAD_WIDTH, TIMESTAMP_PAD_CHAR)
    return "$day.$month $hour:$minute"
}

@Composable
private fun BarsContentHeader(
    studentName: String?,
    group: String?,
    loading: Boolean,
    onRefresh: () -> Unit,
    onRequestSignOut: () -> Unit,
    onOpenPortalServices: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val title = studentName?.takeIf(String::isNotBlank) ?: stringResource(Res.string.bars_title)
    val subtitle = group?.takeIf(String::isNotBlank)
    val showPortalServices = onOpenPortalServices !== NoPortalServicesAction

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenHorizontalPadding, end = HeaderEndPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(HeaderTitleSpacing),
        ) {
            Text(
                text = title,
                style = typography.header3.copy(fontWeight = FontWeight.Bold),
                color = palette.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = typography.labelBig,
                    color = palette.contentVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HeaderActionSpacing),
        ) {
            if (showPortalServices) {
                IconButton(
                    onClick = onOpenPortalServices,
                    modifier = Modifier.size(MinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.ExternalLink,
                        contentDescription = PORTAL_SERVICES_LABEL,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(HeaderIconSize),
                    )
                }
            }
            IconButton(
                onClick = onRefresh,
                enabled = !loading,
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Refresh,
                    contentDescription = stringResource(Res.string.action_refresh),
                    tint = if (loading) palette.contentDisabled else palette.contentVariant,
                    modifier = Modifier.size(HeaderIconSize),
                )
            }
            IconButton(
                onClick = onRequestSignOut,
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Logout,
                    contentDescription = SIGN_OUT_LABEL,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(HeaderIconSize),
                )
            }
        }
    }
}

@Composable
private fun SemesterPicker(
    state: BarsUiState.Content,
    onSemester: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    var expanded by remember { mutableStateOf(false) }
    val enabled = !state.loading && state.semesters.isNotEmpty()
    val borderColor = when {
        expanded -> palette.primary
        enabled -> palette.outline
        else -> palette.outline.copy(alpha = DISABLED_ALPHA)
    }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    onClick = { expanded = true },
                ),
            shape = RoundedCornerShape(PickerCornerRadius),
            color = palette.surface,
            border = BorderStroke(BorderWidth, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PickerHorizontalPadding, vertical = PickerVerticalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PickerElementSpacing),
            ) {
                Icon(
                    imageVector = MpeiIcons.Calendar,
                    contentDescription = null,
                    tint = if (enabled) palette.primary else palette.contentDisabled,
                    modifier = Modifier.size(PickerIconSize),
                )
                Text(
                    text = state.semesterName ?: SEMESTER_PLACEHOLDER,
                    style = typography.labelBig,
                    color = if (enabled) palette.content else palette.contentDisabled,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = MpeiIcons.ChevronDown,
                    contentDescription = null,
                    tint = if (enabled) palette.contentVariant else palette.contentDisabled,
                    modifier = Modifier.size(PickerIconSize),
                )
            }
        }

        DropdownMenu(
            expanded = expanded && state.semesters.isNotEmpty(),
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(MenuCornerRadius),
            containerColor = palette.surface,
            tonalElevation = 0.dp,
            shadowElevation = if (palette.isOled) 0.dp else MenuShadowElevation,
            border = if (palette.isOled) BorderStroke(BorderWidth, palette.outline) else null,
        ) {
            state.semesters.forEach { semester ->
                val isSelected = semester.id == state.semesterId
                DropdownMenuItem(
                    text = {
                        Text(
                            text = semester.name,
                            style = typography.labelBig,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) palette.primary else palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = MpeiIcons.Check,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(MenuCheckIconSize),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        if (!isSelected) {
                            onSemester(semester.id)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun SignOutConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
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
                horizontalArrangement = Arrangement.spacedBy(DialogTitleSpacing),
            ) {
                Icon(
                    imageVector = MpeiIcons.Logout,
                    contentDescription = null,
                    tint = palette.error,
                    modifier = Modifier.size(DialogIconSize),
                )
                Text(
                    text = stringResource(Res.string.bars_logout_confirm_title),
                    style = typography.header4,
                    color = palette.content,
                )
            }
        },
        text = {
            Text(
                text = stringResource(Res.string.bars_logout_confirm_body),
                style = typography.paragraphNormal,
                color = palette.contentVariant,
            )
        },
        confirmButton = {
            MpeiDangerButton(
                text = SIGN_OUT_LABEL,
                onClick = onConfirm,
            )
        },
        dismissButton = {
            MpeiGhostButton(
                text = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
            )
        },
    )
}
