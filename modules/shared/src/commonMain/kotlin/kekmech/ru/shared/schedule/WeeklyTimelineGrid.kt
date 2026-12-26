package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_schedule_shared.Classes
import kekmech.ru.feature_schedule_shared.ClassesType
import kekmech.ru.feature_schedule_shared.Day
import kekmech.ru.feature_schedule_shared.Time
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.sched_grid_cell_extra
import kekmech.ru.res_strings_cmp.sched_grid_corner_slot
import kekmech.ru.res_strings_cmp.sched_grid_custom_slot
import kekmech.ru.res_strings_cmp.sched_grid_empty_subtitle
import kekmech.ru.res_strings_cmp.sched_grid_empty_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val SUNDAY_DAY_OF_WEEK = 7
private const val TABULAR_NUMERALS = "tnum"
private const val HAIRLINE_ALPHA = 0.4f
private const val TODAY_HEADER_BG_ALPHA = 0.10f
private const val TODAY_CELL_BG_ALPHA = 0.04f
private const val PILL_BORDER_ALPHA = 0.35f
private const val BADGE_BG_ALPHA = 0.18f
private const val BADGE_BORDER_ALPHA = 0.45f
private const val EMPTY_ICON_SIZE_DP = 36

private val GRID_CORNER_RADIUS = 12.dp
private val TIME_COLUMN_WIDTH = 56.dp
private val DAY_COLUMN_MIN_WIDTH = 112.dp
private val HEADER_HEIGHT = 52.dp
private val SLOT_ROW_HEIGHT = 76.dp
private val HAIRLINE_WIDTH = 0.5.dp
private val TODAY_INDICATOR_HEIGHT = 2.dp
private val TODAY_BADGE_SIZE = 22.dp
private val CELL_INNER_PADDING = 3.dp
private val PILL_CORNER_RADIUS = 8.dp
private val PILL_ACCENT_BAR_WIDTH = 3.dp
private val PILL_BORDER_WIDTH = 1.dp
private val PILL_PADDING_H = 6.dp
private val PILL_PADDING_V = 5.dp
private val OVERLAP_BADGE_CORNER = 4.dp

private val STANDARD_SLOTS = listOf(
    StandardSlotSpec(1, LocalTime(9, 20), LocalTime(10, 55)),
    StandardSlotSpec(2, LocalTime(11, 10), LocalTime(12, 45)),
    StandardSlotSpec(3, LocalTime(13, 45), LocalTime(15, 20)),
    StandardSlotSpec(4, LocalTime(15, 35), LocalTime(17, 10)),
    StandardSlotSpec(5, LocalTime(17, 20), LocalTime(18, 50)),
    StandardSlotSpec(6, LocalTime(18, 55), LocalTime(20, 20)),
    StandardSlotSpec(7, LocalTime(20, 25), LocalTime(21, 55)),
)

private val STANDARD_SLOT_NUMBERS = 1..7

/**
 * Compact horizontally scrollable weekly timetable matrix with a fixed left bell-time column,
 * color-coded class blocks, overlap count badges, and today column highlighting.
 */
@Composable
public fun WeeklyTimelineGrid(
    week: Week,
    today: LocalDate,
    onClassClick: (LocalDateTime, Classes) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grid = remember(week, today) { buildTimelineGridModel(week, today) }

    if (!grid.hasClasses) {
        MpeiEmptyState(
            title = stringResource(Res.string.sched_grid_empty_title),
            subtitle = stringResource(Res.string.sched_grid_empty_subtitle),
            icon = {
                Icon(
                    imageVector = MpeiIcons.Calendar,
                    contentDescription = null,
                    modifier = Modifier.size(EMPTY_ICON_SIZE_DP.dp),
                )
            },
            modifier = modifier,
        )
        return
    }

    val palette = MpeixTheme.palette
    val hairlineColor = palette.outline.copy(alpha = HAIRLINE_ALPHA)
    val horizontalScroll = rememberScrollState()
    val verticalScroll = rememberScrollState()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(GRID_CORNER_RADIUS),
        color = palette.surface,
        border = BorderStroke(1.dp, hairlineColor),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val dayCount = grid.days.size.coerceAtLeast(1)
            val dayColumnWidth = if (constraints.hasBoundedWidth) {
                val available = maxWidth - TIME_COLUMN_WIDTH
                val stretched = available / dayCount
                if (stretched > DAY_COLUMN_MIN_WIDTH) stretched else DAY_COLUMN_MIN_WIDTH
            } else {
                DAY_COLUMN_MIN_WIDTH
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Sticky header row: corner label + horizontally synced day headers.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HEADER_HEIGHT),
                ) {
                    TimeColumnCorner(
                        hairlineColor = hairlineColor,
                        modifier = Modifier
                            .width(TIME_COLUMN_WIDTH)
                            .fillMaxHeight(),
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(horizontalScroll),
                    ) {
                        grid.days.forEach { day ->
                            DayHeaderCell(
                                day = day,
                                isToday = day.date == today,
                                width = dayColumnWidth,
                                hairlineColor = hairlineColor,
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = HAIRLINE_WIDTH, color = hairlineColor)

                // Body: fixed left bell-time rail + horizontally synced matrix.
                // Apply verticalScroll only under bounded height so embedding in LazyColumn stays safe.
                val bodyModifier = if (this@BoxWithConstraints.constraints.hasBoundedHeight) {
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(verticalScroll)
                } else {
                    Modifier.fillMaxWidth()
                }

                Row(modifier = bodyModifier) {
                    Column(modifier = Modifier.width(TIME_COLUMN_WIDTH)) {
                        grid.rows.forEach { row ->
                            TimeSlotLabelCell(
                                row = row,
                                hairlineColor = hairlineColor,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScroll),
                    ) {
                        grid.rows.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .height(SLOT_ROW_HEIGHT),
                            ) {
                                grid.days.forEach { day ->
                                    val slotClasses = grid.cells[CellKey(day.date, row.key)].orEmpty()
                                    TimelineCell(
                                        day = day,
                                        isToday = day.date == today,
                                        classes = slotClasses,
                                        width = dayColumnWidth,
                                        hairlineColor = hairlineColor,
                                        onClassClick = onClassClick,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeColumnCorner(
    hairlineColor: Color,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Box(
        modifier = modifier
            .background(palette.surfacePlus1)
            .border(BorderStroke(HAIRLINE_WIDTH, hairlineColor)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.sched_grid_corner_slot),
            style = MpeixTheme.typography.labelMini.copy(fontWeight = FontWeight.Medium),
            color = palette.contentVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun DayHeaderCell(
    day: Day,
    isToday: Boolean,
    width: Dp,
    hairlineColor: Color,
) {
    val palette = MpeixTheme.palette
    val weekdayName = weekdayShortName(day.date.dayOfWeek)
    val bgColor = if (isToday) palette.primary.copy(alpha = TODAY_HEADER_BG_ALPHA) else palette.surfacePlus1

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(bgColor)
            .border(BorderStroke(HAIRLINE_WIDTH, hairlineColor)),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = weekdayName,
                style = MpeixTheme.typography.labelMini.copy(
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                    lineHeight = 12.sp,
                ),
                color = if (isToday) palette.primary else palette.contentVariant,
                maxLines = 1,
            )
            if (isToday) {
                Box(
                    modifier = Modifier
                        .size(TODAY_BADGE_SIZE)
                        .clip(CircleShape)
                        .background(palette.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = day.date.day.toString(),
                        style = tabularStyle(
                            base = MpeixTheme.typography.labelNormal,
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.contentAccent,
                        maxLines = 1,
                    )
                }
            } else {
                Box(
                    modifier = Modifier.height(TODAY_BADGE_SIZE),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = day.date.day.toString(),
                        style = tabularStyle(
                            base = MpeixTheme.typography.labelNormal,
                            fontSize = 12.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.content,
                        maxLines = 1,
                    )
                }
            }
        }
        if (isToday) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(TODAY_INDICATOR_HEIGHT)
                    .background(palette.primary),
            )
        }
    }
}

@Composable
private fun TimeSlotLabelCell(
    row: TimelineRow,
    hairlineColor: Color,
) {
    val palette = MpeixTheme.palette
    Column(
        modifier = Modifier
            .width(TIME_COLUMN_WIDTH)
            .height(SLOT_ROW_HEIGHT)
            .background(palette.surfacePlus1)
            .border(BorderStroke(HAIRLINE_WIDTH, hairlineColor))
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (row.number != null) {
            Text(
                text = row.number.toString(),
                style = MpeixTheme.typography.numericSmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 14.sp,
                ),
                color = palette.content,
                maxLines = 1,
            )
        } else {
            Text(
                text = stringResource(Res.string.sched_grid_custom_slot),
                style = MpeixTheme.typography.labelMini.copy(
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatTime(row.start),
            style = tabularStyle(
                base = MpeixTheme.typography.labelMini,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = palette.content,
            maxLines = 1,
        )
        Text(
            text = formatTime(row.end),
            style = tabularStyle(
                base = MpeixTheme.typography.labelMini,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = palette.contentVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun TimelineCell(
    day: Day,
    isToday: Boolean,
    classes: List<Classes>,
    width: Dp,
    hairlineColor: Color,
    onClassClick: (LocalDateTime, Classes) -> Unit,
) {
    val palette = MpeixTheme.palette
    val cellBg = if (isToday) palette.primary.copy(alpha = TODAY_CELL_BG_ALPHA) else Color.Transparent

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(cellBg)
            .border(BorderStroke(HAIRLINE_WIDTH, hairlineColor))
            .padding(CELL_INNER_PADDING),
    ) {
        if (classes.isNotEmpty()) {
            ClassSlotPill(
                dayDate = day.date,
                classes = classes,
                onClassClick = onClassClick,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ClassSlotPill(
    dayDate: LocalDate,
    classes: List<Classes>,
    onClassClick: (LocalDateTime, Classes) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val primary = classes.first()
    val extraCount = classes.size - 1
    val colors = slotColors(palette, primary.type)
    val startDateTime = LocalDateTime(dayDate, primary.time.start)
    val shape = RoundedCornerShape(PILL_CORNER_RADIUS)
    val description = buildCellDescription(primary, extraCount)

    Row(
        modifier = modifier
            .clip(shape)
            .background(colors.background)
            .border(BorderStroke(PILL_BORDER_WIDTH, colors.accent.copy(alpha = PILL_BORDER_ALPHA)), shape)
            .clickable { onClassClick(startDateTime, primary) }
            .semantics {
                role = Role.Button
                contentDescription = description
            },
    ) {
        Box(
            modifier = Modifier
                .width(PILL_ACCENT_BAR_WIDTH)
                .fillMaxHeight()
                .background(colors.accent),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = PILL_PADDING_H, vertical = PILL_PADDING_V),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = primary.name,
                style = MpeixTheme.typography.labelMini.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                ),
                color = palette.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val room = primary.place.trim()
            if (room.isNotEmpty() || extraCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (room.isNotEmpty()) {
                        Text(
                            text = room,
                            style = tabularStyle(
                                base = MpeixTheme.typography.labelMini,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (extraCount > 0) {
                        Spacer(modifier = Modifier.width(4.dp))
                        OverlapBadge(
                            extraCount = extraCount,
                            accent = colors.accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlapBadge(
    extraCount: Int,
    accent: Color,
) {
    val shape = RoundedCornerShape(OVERLAP_BADGE_CORNER)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(accent.copy(alpha = BADGE_BG_ALPHA))
            .border(BorderStroke(HAIRLINE_WIDTH, accent.copy(alpha = BADGE_BORDER_ALPHA)), shape)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+$extraCount",
            style = tabularStyle(
                base = MpeixTheme.typography.labelMini,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}

private fun slotColors(palette: MpeixPalette, type: ClassesType): SlotColors = when (type) {
    ClassesType.LECTURE -> SlotColors(palette.classesTypeLecture, palette.classesTypeLectureBg)
    ClassesType.PRACTICE, ClassesType.COURSE -> SlotColors(palette.classesTypePractice, palette.classesTypePracticeBg)
    ClassesType.LAB -> SlotColors(palette.classesTypeLab, palette.classesTypeLabBg)
    ClassesType.EXAM -> SlotColors(palette.redMarkColor, palette.redBgMarkColor)
    ClassesType.CONSULTATION -> SlotColors(palette.primary, palette.primaryContainer)
    ClassesType.UNDEFINED -> SlotColors(palette.contentVariant, palette.surfacePlus2)
}

private fun tabularStyle(
    base: TextStyle,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight,
): TextStyle = base.copy(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontWeight = fontWeight,
    fontFeatureSettings = TABULAR_NUMERALS,
)

@Composable
private fun buildCellDescription(primary: Classes, extraCount: Int): String {
    val base = listOfNotNull(
        primary.name,
        primary.place.trim().takeIf(String::isNotEmpty),
        "${formatTime(primary.time.start)} - ${formatTime(primary.time.end)}",
    ).joinToString(", ")
    return if (extraCount > 0) {
        stringResource(Res.string.sched_grid_cell_extra, base, extraCount)
    } else {
        base
    }
}

private fun buildTimelineGridModel(week: Week, today: LocalDate): TimelineGridModel {
    val hasClasses = week.days.any { it.classes.isNotEmpty() }
    if (!hasClasses) {
        return TimelineGridModel(
            days = emptyList(),
            rows = emptyList(),
            cells = emptyMap(),
            hasClasses = false,
        )
    }

    val visibleDays = week.days
        .filter { it.dayOfWeek != SUNDAY_DAY_OF_WEEK || it.classes.isNotEmpty() || it.date == today }
        .sortedBy { it.dayOfWeek }

    val cells = mutableMapOf<CellKey, MutableList<Classes>>()
    val customTimes = linkedSetOf<Time>()

    visibleDays.forEach { day ->
        day.classes.forEach { classes ->
            val key = if (classes.number in STANDARD_SLOT_NUMBERS) {
                SlotKey.Standard(classes.number)
            } else {
                customTimes.add(classes.time)
                SlotKey.Custom(classes.time)
            }
            cells.getOrPut(CellKey(day.date, key)) { mutableListOf() }.add(classes)
        }
    }

    val standardRows = STANDARD_SLOTS.map { spec ->
        TimelineRow(
            key = SlotKey.Standard(spec.number),
            number = spec.number,
            start = spec.start,
            end = spec.end,
        )
    }
    val customRows = customTimes.map { time ->
        TimelineRow(
            key = SlotKey.Custom(time),
            number = null,
            start = time.start,
            end = time.end,
        )
    }
    val sortedRows = (standardRows + customRows).sortedWith(
        compareBy<TimelineRow>({ it.start }, { it.end }, { it.number ?: Int.MAX_VALUE }),
    )
    val immutableCells = cells.mapValues { (_, list) ->
        list.sortedWith(compareBy<Classes>({ it.time.start }, { it.name }))
    }

    return TimelineGridModel(
        days = visibleDays,
        rows = sortedRows,
        cells = immutableCells,
        hasClasses = true,
    )
}

@Immutable
private data class StandardSlotSpec(
    val number: Int,
    val start: LocalTime,
    val end: LocalTime,
)

@Immutable
private sealed interface SlotKey {
    @Immutable
    data class Standard(val number: Int) : SlotKey

    @Immutable
    data class Custom(val time: Time) : SlotKey
}

@Immutable
private data class CellKey(
    val date: LocalDate,
    val slot: SlotKey,
)

@Immutable
private data class TimelineRow(
    val key: SlotKey,
    val number: Int?,
    val start: LocalTime,
    val end: LocalTime,
)

@Immutable
private data class TimelineGridModel(
    val days: List<Day>,
    val rows: List<TimelineRow>,
    val cells: Map<CellKey, List<Classes>>,
    val hasClasses: Boolean,
)

@Immutable
private data class SlotColors(
    val accent: Color,
    val background: Color,
)
