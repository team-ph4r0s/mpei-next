package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.WeeklyWorkloadSummary
import kekmech.ru.feature_schedule_shared.pluralRu
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme

private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 12.dp
private val SectionSpacing = 10.dp
private val HeaderSpacing = 8.dp
private val HeaderIconSize = 16.dp
private val PillCornerRadius = 8.dp
private val PillHorizontalPadding = 8.dp
private val PillVerticalPadding = 4.dp
private val PillSpacing = 6.dp

private const val TABULAR_NUMERALS = "tnum"
private const val CardTitle = "Нагрузка на неделю"
private const val AcademicHoursSuffix = "ак. ч."
private const val DaysSuffix = "дн."
private const val LectureLabel = "Лекции"
private const val PracticeLabel = "Практики"
private const val LabLabel = "Лаб."
private const val OtherLabel = "Прочее"
private const val GroupsLabel = "Групп"

/**
 * Compact flat card summarizing a teacher's weekly workload: total academic hours,
 * class/day counts, class-type breakdown pills, and distinct student group count.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun TeacherWorkloadCard(
    summary: WeeklyWorkloadSummary,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val pillTextStyle = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS)
    val hoursTextStyle = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = MpeiIcons.Calendar,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(HeaderIconSize),
                    )
                    Text(
                        text = CardTitle,
                        style = typography.paragraphNormalAccent,
                        color = palette.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                WorkloadPill(
                    text = "${summary.totalAcademicHours} $AcademicHoursSuffix",
                    containerColor = palette.primaryContainer,
                    contentColor = palette.onPrimaryContainer,
                    textStyle = hoursTextStyle,
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PillSpacing),
                verticalArrangement = Arrangement.spacedBy(PillSpacing),
            ) {
                WorkloadPill(
                    text = pluralRu(summary.totalClasses.toLong(), "пара", "пары", "пар"),
                    containerColor = palette.surfacePlus2,
                    contentColor = palette.content,
                    textStyle = pillTextStyle,
                )
                WorkloadPill(
                    text = "${summary.busyDays} $DaysSuffix",
                    containerColor = palette.surfacePlus2,
                    contentColor = palette.content,
                    textStyle = pillTextStyle,
                )
                WorkloadPill(
                    text = "$LectureLabel: ${summary.lectureCount}",
                    containerColor = palette.classesTypeLectureBg,
                    contentColor = palette.classesTypeLecture,
                    textStyle = pillTextStyle,
                )
                WorkloadPill(
                    text = "$PracticeLabel: ${summary.practiceCount}",
                    containerColor = palette.classesTypePracticeBg,
                    contentColor = palette.classesTypePractice,
                    textStyle = pillTextStyle,
                )
                WorkloadPill(
                    text = "$LabLabel: ${summary.labCount}",
                    containerColor = palette.classesTypeLabBg,
                    contentColor = palette.classesTypeLab,
                    textStyle = pillTextStyle,
                )
                if (summary.otherCount > 0) {
                    WorkloadPill(
                        text = "$OtherLabel: ${summary.otherCount}",
                        containerColor = palette.surfacePlus2,
                        contentColor = palette.contentVariant,
                        textStyle = pillTextStyle,
                    )
                }
                if (summary.distinctGroups.isNotEmpty()) {
                    WorkloadPill(
                        text = "$GroupsLabel: ${summary.distinctGroups.size}",
                        containerColor = palette.secondaryContainer,
                        contentColor = palette.onSecondaryContainer,
                        textStyle = pillTextStyle,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkloadPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                color = containerColor,
                shape = RoundedCornerShape(PillCornerRadius),
            )
            .padding(
                horizontal = PillHorizontalPadding,
                vertical = PillVerticalPadding,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
