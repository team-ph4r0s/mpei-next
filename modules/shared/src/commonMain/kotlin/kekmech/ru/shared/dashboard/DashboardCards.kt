package kekmech.ru.shared.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_schedule_shared.ClassCountdown
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.feature_schedule_shared.UpcomingClass
import kekmech.ru.feature_schedule_shared.computeClassCountdown
import kekmech.ru.feature_schedule_shared.formatCountdownMinutes
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.dash_countdown_ends_in_hm
import kekmech.ru.res_strings_cmp.dash_countdown_ends_in_min
import kekmech.ru.res_strings_cmp.dash_countdown_starts_in_hm
import kekmech.ru.res_strings_cmp.dash_countdown_starts_in_min
import kekmech.ru.res_strings_cmp.dash_lunch_subtitle
import kekmech.ru.res_strings_cmp.dash_lunch_title
import kekmech.ru.res_strings_cmp.dash_offline_banner
import kekmech.ru.res_strings_cmp.dash_schedule_group_title
import kekmech.ru.res_strings_cmp.dash_schedule_switch_hint
import kekmech.ru.res_strings_cmp.dash_search_hint
import kekmech.ru.res_strings_cmp.dash_today
import kekmech.ru.res_strings_cmp.dash_upcoming_caption_in_progress
import kekmech.ru.shared.ClassCard
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val BadgeCornerRadius = 8.dp
private val BadgeSize = 36.dp
private val BadgeIconSize = 20.dp
private val SmallIconSize = 18.dp
private val PillIconSize = 14.dp
private val MinTouchTarget = 48.dp
private val PrimaryButtonCornerRadius = 10.dp
private val CountdownCardSpacing = 6.dp
private const val LUNCH_WINDOW_LABEL = "12:45–13:45"
private const val ERROR_BORDER_ALPHA = 0.35f
private const val ACTIVE_BORDER_ALPHA = 0.5f
private const val TABULAR_NUMERALS = "tnum"
private const val PILL_CORNER_PERCENT = 50

/** Search trigger styled with a crisp 1.dp outline; opens schedule search. */
@Composable
internal fun SearchField(onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.contentVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Search,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(BadgeIconSize),
            )
            Text(
                text = stringResource(Res.string.dash_search_hint),
                style = MpeixTheme.typography.paragraphBig,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Currently selected schedule card; tapping opens search to switch schedules. */
@Composable
internal fun ScheduleCard(selected: SelectedSchedule, onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    val icon = when (selected.type) {
        ScheduleType.GROUP -> MpeiIcons.Group
        ScheduleType.PERSON -> MpeiIcons.Person
    }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScheduleTypeBadge(icon = icon)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (selected.type == ScheduleType.GROUP) {
                        stringResource(Res.string.dash_schedule_group_title, selected.name)
                    } else {
                        selected.name
                    },
                    style = MpeixTheme.typography.header4,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.dash_schedule_switch_hint),
                    style = MpeixTheme.typography.labelNormal,
                    color = palette.contentVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = null,
                tint = palette.contentDisabled,
                modifier = Modifier.size(BadgeIconSize),
            )
        }
    }
}

@Composable
private fun ScheduleTypeBadge(icon: ImageVector) {
    val palette = MpeixTheme.palette
    Box(
        modifier = Modifier
            .size(BadgeSize)
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(palette.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onPrimaryContainer,
            modifier = Modifier.size(BadgeIconSize),
        )
    }
}

@Composable
internal fun OfflineBanner() {
    val palette = MpeixTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.errorContainer,
        contentColor = palette.onErrorContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, palette.error.copy(alpha = ERROR_BORDER_ALPHA)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.WifiOff,
                contentDescription = null,
                tint = palette.error,
                modifier = Modifier.size(SmallIconSize),
            )
            Text(
                text = stringResource(Res.string.dash_offline_banner),
                style = MpeixTheme.typography.labelBig,
                color = palette.onErrorContainer,
            )
        }
    }
}

@Composable
internal fun LunchBanner(onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.secondaryContainer,
        contentColor = palette.onSecondaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Location,
                contentDescription = null,
                tint = palette.onSecondaryContainer,
                modifier = Modifier.size(BadgeIconSize),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.dash_lunch_title),
                    style = MpeixTheme.typography.paragraphNormalAccent,
                    color = palette.onSecondaryContainer,
                )
                Text(
                    text = stringResource(Res.string.dash_lunch_subtitle),
                    style = MpeixTheme.typography.labelNormal,
                    color = palette.secondary,
                )
            }
            Text(
                text = LUNCH_WINDOW_LABEL,
                style = MpeixTheme.typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = palette.onSecondaryContainer,
            )
        }
    }
}

@Composable
internal fun UpcomingStatusRow(
    label: String,
    value: String,
    timeRange: String,
    active: Boolean,
) {
    val palette = MpeixTheme.palette
    val borderColor = if (active) palette.primary.copy(alpha = ACTIVE_BORDER_ALPHA) else palette.outline
    val containerColor = if (active) palette.primaryContainer else palette.surface
    val contentColor = if (active) palette.onPrimaryContainer else palette.content
    val accentColor = if (active) palette.onPrimaryContainer else palette.primary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Clock,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(SmallIconSize),
            )
            Text(
                text = label,
                style = MpeixTheme.typography.labelBig,
                color = if (active) palette.onPrimaryContainer else palette.contentVariant,
            )
            Text(
                text = value,
                style = MpeixTheme.typography.numericNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = accentColor,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = timeRange,
                style = MpeixTheme.typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = if (active) palette.onPrimaryContainer else palette.contentVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun EmptySectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(BadgeIconSize),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MpeixTheme.typography.paragraphNormalAccent,
                    color = palette.content,
                )
                Text(
                    text = subtitle,
                    style = MpeixTheme.typography.labelNormal,
                    color = palette.contentVariant,
                )
            }
        }
    }
}

/**
 * Fallback primary button styled to match MpeiPrimaryButton until `:ui_kit_buttons`
 * is added to `modules/shared/build.gradle.kts`.
 */
@Composable
internal fun PrimaryDashboardButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(PrimaryButtonCornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.contentAccent,
            disabledContainerColor = palette.surfacePlus2,
            disabledContentColor = palette.contentDisabled,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget),
    ) {
        Text(
            text = text,
            style = MpeixTheme.typography.labelBig,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun UpcomingView(
    upcoming: UpcomingClass,
    today: Boolean,
    now: LocalDateTime,
    note: Note?,
    noteCount: Int,
    notePinned: Boolean,
    onClick: () -> Unit,
) {
    val dayLabel = if (today) stringResource(Res.string.dash_today) else dayTitle(upcoming.date)
    val countdown = computeClassCountdown(upcoming.classes, upcoming.date, now)
    val classStart = LocalDateTime(upcoming.date, upcoming.classes.time.start)
    val classEnd = LocalDateTime(upcoming.date, upcoming.classes.time.end)
    val isNow = classStart <= now && classEnd > now

    Column(verticalArrangement = Arrangement.spacedBy(CountdownCardSpacing)) {
        if (countdown != null) {
            CountdownPill(countdown = countdown)
        }
        ClassCard(
            classes = upcoming.classes,
            note = note,
            noteCount = noteCount,
            notePinned = notePinned,
            caption = if (isNow) {
                stringResource(Res.string.dash_upcoming_caption_in_progress, dayLabel)
            } else {
                dayLabel
            },
            highlighted = isNow,
            onClick = onClick,
        )
    }
}

@Composable
private fun CountdownPill(countdown: ClassCountdown) {
    val palette = MpeixTheme.palette
    val isActive = countdown is ClassCountdown.EndsIn
    val containerColor = if (isActive) palette.primaryContainer else palette.secondaryContainer
    val contentColor = if (isActive) palette.onPrimaryContainer else palette.onSecondaryContainer
    val borderColor = if (isActive) palette.primary.copy(alpha = ACTIVE_BORDER_ALPHA) else palette.outline

    Surface(
        shape = RoundedCornerShape(percent = PILL_CORNER_PERCENT),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Clock,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(PillIconSize),
            )
            Text(
                text = countdownLabel(countdown),
                style = MpeixTheme.typography.labelNormal.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TABULAR_NUMERALS,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun countdownLabel(countdown: ClassCountdown): String =
    when (countdown) {
        is ClassCountdown.EndsIn -> {
            val (hours, minutes) = formatCountdownMinutes(countdown.minutes)
            if (hours > 0) {
                stringResource(Res.string.dash_countdown_ends_in_hm, hours, minutes)
            } else {
                stringResource(Res.string.dash_countdown_ends_in_min, minutes)
            }
        }
        is ClassCountdown.StartsIn -> {
            val (hours, minutes) = formatCountdownMinutes(countdown.minutes)
            if (hours > 0) {
                stringResource(Res.string.dash_countdown_starts_in_hm, hours, minutes)
            } else {
                stringResource(Res.string.dash_countdown_starts_in_min, minutes)
            }
        }
    }
