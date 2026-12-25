package kekmech.ru.shared.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.Day
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

private val DAY_SHORT_NAMES = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val RowHorizontalPadding = 8.dp
private val RowVerticalPadding = 4.dp
private val ItemVerticalPadding = 4.dp
private val ItemMinHeight = 56.dp
private val ItemCornerRadius = 12.dp
private val DateCircleSize = 36.dp
private val TodayBorderWidth = 1.5.dp
private val InnerSpacing = 4.dp
private val DotSize = 4.dp
private const val DOT_INACTIVE_ALPHA = 0.65f

/** The day to show first: today if it is in the week, else the first day with classes. */
internal fun initialDayIndex(week: Week, today: LocalDate): Int =
    week.days.indexOfFirst { it.date == today }.takeIf { it >= 0 }
        ?: week.days.indexOfFirst { it.classes.isNotEmpty() }.takeIf { it >= 0 }
        ?: 0

/**
 * Full 7-day selector row including Sunday: short weekday label, tabular date inside a circle
 * (filled for selected, outlined for today), and a presence dot below days that have classes.
 * Empty Sunday stays visible with muted contrast and reserved dot space to keep column rhythm stable.
 */
@Composable
internal fun DaySelector(week: Week, today: LocalDate, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(horizontal = RowHorizontalPadding, vertical = RowVerticalPadding),
    ) {
        week.days.forEachIndexed { index, day ->
            DaySelectorItem(
                day = day,
                isSelected = index == selected,
                isToday = day.date == today,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DaySelectorItem(
    day: Day,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val hasClasses = day.classes.isNotEmpty()
    val isEmptySunday = day.date.dayOfWeek == DayOfWeek.SUNDAY && !hasClasses && !isSelected && !isToday
    val dayShortName = DAY_SHORT_NAMES[day.date.dayOfWeek.ordinal]
    val description = dayAccessibilityDescription(day.date, isToday = isToday, hasClasses = hasClasses)

    val labelColor = when {
        isSelected || isToday -> palette.primary
        isEmptySunday -> palette.contentDisabled
        else -> palette.contentVariant
    }
    val numberColor = when {
        isSelected -> palette.contentAccent
        isToday -> palette.primary
        isEmptySunday -> palette.contentDisabled
        else -> palette.content
    }
    val circleModifier = Modifier
        .size(DateCircleSize)
        .clip(CircleShape)
        .background(if (isSelected) palette.primary else Color.Transparent)
        .then(
            if (isToday && !isSelected) {
                Modifier.border(width = TodayBorderWidth, color = palette.primary, shape = CircleShape)
            } else {
                Modifier
            },
        )

    Column(
        modifier = modifier
            .heightIn(min = ItemMinHeight)
            .clip(RoundedCornerShape(ItemCornerRadius))
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = description
            }
            .padding(vertical = ItemVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = dayShortName,
            style = MpeixTheme.typography.labelNormal,
            fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Spacer(Modifier.height(InnerSpacing))
        Box(
            modifier = circleModifier,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.date.day.toString(),
                style = MpeixTheme.typography.numericNormal,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                color = numberColor,
                maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Spacer(Modifier.height(InnerSpacing))
        if (hasClasses) {
            Box(
                modifier = Modifier
                    .size(DotSize)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) palette.primary else palette.primary.copy(alpha = DOT_INACTIVE_ALPHA),
                    ),
            )
        } else {
            Spacer(Modifier.size(DotSize))
        }
    }
}

private fun dayAccessibilityDescription(
    date: LocalDate,
    isToday: Boolean,
    hasClasses: Boolean,
): String = buildString {
    append(dayTitle(date))
    if (isToday) append(", сегодня")
    append(if (hasClasses) ", есть занятия" else ", занятий нет")
}
