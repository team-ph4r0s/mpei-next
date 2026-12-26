package kekmech.ru.shared.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme

private val OnboardingWeekDaysRu = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val OnboardingWeekDaysEn = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
private val OnboardingWeekNumbers = listOf("12", "13", "14", "15", "16", "17", "18")
private val OnboardingTimeColumnMinWidth = 42.dp
private val OnboardingToolPreviewTileMinHeight = 64.dp

// -----------------------------------------------------------------------------
// Shared page chrome & card header
// -----------------------------------------------------------------------------

@Composable
internal fun PageHeading(
    title: String,
    subtitle: String,
) {
    val palette = MpeixTheme.palette
    Spacer(modifier = Modifier.height(20.dp))
    Text(
        text = title,
        style = MpeixTheme.typography.header3,
        color = palette.content,
        textAlign = TextAlign.Center,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = subtitle,
        style = MpeixTheme.typography.paragraphNormal,
        color = palette.contentVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
internal fun SchematicCardShell(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = OnboardingCardShape,
        color = palette.surface,
        border = BorderStroke(OnboardingHairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content,
    )
}

@Composable
internal fun CardHeaderRow(
    icon: ImageVector,
    title: String,
    badge: String,
    badgeContainerColor: Color = MpeixTheme.palette.surfacePlus2,
    badgeContentColor: Color = MpeixTheme.palette.contentVariant,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = title,
            style = MpeixTheme.typography.paragraphNormalAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(OnboardingBadgeShape)
                .background(badgeContainerColor)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = badge,
                style = MpeixTheme.typography.labelMini,
                color = badgeContentColor,
                maxLines = 1,
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Page 1 schematic: Schedule preview card
// -----------------------------------------------------------------------------

@Composable
internal fun ScheduleSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val days = if (isEnglish) OnboardingWeekDaysEn else OnboardingWeekDaysRu
    SchematicCardShell {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Schedule,
                title = if (isEnglish) "Schedule & rooms" else "Расписание и аудитории",
                badge = if (isEnglish) "Odd week" else "Нечётная",
                badgeContainerColor = palette.primaryContainer,
                badgeContentColor = palette.onPrimaryContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                days.forEachIndexed { index, label ->
                    val isSelected = index == 2
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) palette.primary else palette.surfacePlus1)
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = label,
                            style = MpeixTheme.typography.labelMini,
                            color = if (isSelected) palette.contentAccent else palette.contentVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = OnboardingWeekNumbers[index],
                            style = MpeixTheme.typography.numericSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) palette.contentAccent else palette.content,
                            maxLines = 1,
                        )
                    }
                }
            }
            LessonSchematicRow(
                startTime = "09:20",
                endTime = "10:55",
                subject = if (isEnglish) "Electrical Engineering" else "Электротехника",
                meta = if (isEnglish) "Lecture · G-204" else "Лекция · Г-204",
                tag = if (isEnglish) "Dept. TOE" else "Каф. ТОЭ",
                accentColor = palette.classesTypeLecture,
                accentBgColor = palette.classesTypeLectureBg,
            )
            LessonSchematicRow(
                startTime = "11:10",
                endTime = "12:45",
                subject = if (isEnglish) "Applied Mathematics" else "Высшая математика",
                meta = if (isEnglish) "Practice · B-407" else "Практика · Б-407",
                tag = if (isEnglish) "Dept. VM" else "Каф. ВМ",
                accentColor = palette.classesTypePractice,
                accentBgColor = palette.classesTypePracticeBg,
            )
        }
    }
}

@Composable
private fun LessonSchematicRow(
    startTime: String,
    endTime: String,
    subject: String,
    meta: String,
    tag: String,
    accentColor: Color,
    accentBgColor: Color,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = OnboardingMinTouchTarget)
            .clip(OnboardingRowCardShape)
            .background(palette.surfacePlus1)
            .border(OnboardingHairlineWidth, palette.outline, OnboardingRowCardShape)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(min = OnboardingTimeColumnMinWidth),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = startTime,
                style = MpeixTheme.typography.numericSmall,
                color = palette.content,
                maxLines = 1,
            )
            Text(
                text = endTime,
                style = MpeixTheme.typography.labelMini,
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = subject,
                style = MpeixTheme.typography.labelBig,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = MpeixTheme.typography.labelNormal,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(OnboardingBadgeShape)
                .background(accentBgColor)
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = tag,
                style = MpeixTheme.typography.labelMini,
                color = accentColor,
                maxLines = 1,
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Page 3: Campus map & offline notes page
// -----------------------------------------------------------------------------

@Composable
internal fun CampusAndNotesPage(isEnglish: Boolean) {
    MapSchematicCard(isEnglish = isEnglish)
    Spacer(modifier = Modifier.height(10.dp))
    NotesSchematicCard(isEnglish = isEnglish)
    PageHeading(
        title = if (isEnglish) "Campus map & offline notes" else "Карта кампуса и заметки",
        subtitle = if (isEnglish) {
            "Find buildings, rooms and routes in Lefortovo and keep class notes offline."
        } else {
            "Корпуса и маршруты Лефортово, а также конспекты к парам прямо без интернета."
        },
    )
}

// -----------------------------------------------------------------------------
// Page 4: BARS portal & quick tools preview page
// -----------------------------------------------------------------------------

@Immutable
private data class BarsRowSpec(
    val subject: String,
    val percent: Int,
    val barColor: Color,
    val pillBgColor: Color,
    val pillTextColor: Color,
)

@Immutable
private data class QuickToolPreviewSpec(
    val title: String,
    val icon: ImageVector,
)

@Composable
internal fun BarsAndToolsPage(isEnglish: Boolean) {
    BarsSchematicCard(isEnglish = isEnglish)
    Spacer(modifier = Modifier.height(10.dp))
    QuickToolsPreviewGrid(isEnglish = isEnglish)
    PageHeading(
        title = if (isEnglish) "BARS portal & quick tools" else "Портал БАРС и инструменты",
        subtitle = if (isEnglish) {
            "Track checkpoints, attendance and open campus tools in a single tap."
        } else {
            "Успеваемость, контрольные точки и быстрый доступ к нужным сервисам."
        },
    )
}

@Composable
private fun BarsSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val rows = listOf(
        BarsRowSpec(
            subject = if (isEnglish) "Circuit Theory" else "Теория цепей",
            percent = 92,
            barColor = palette.greenMarkColor,
            pillBgColor = palette.greenBgMarkColor,
            pillTextColor = palette.greenMarkColor,
        ),
        BarsRowSpec(
            subject = if (isEnglish) "Physics" else "Физика",
            percent = 86,
            barColor = palette.primary,
            pillBgColor = palette.primaryContainer,
            pillTextColor = palette.onPrimaryContainer,
        ),
        BarsRowSpec(
            subject = if (isEnglish) "Computer Science" else "Информатика",
            percent = 78,
            barColor = palette.yellowMarkColor,
            pillBgColor = palette.yellowBgMarkColor,
            pillTextColor = palette.yellowMarkColor,
        ),
    )

    SchematicCardShell {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Bars,
                title = if (isEnglish) "BARS" else "БАРС",
                badge = "85%",
                badgeContainerColor = palette.greenBgMarkColor,
                badgeContentColor = palette.greenMarkColor,
            )
            rows.forEach { row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(OnboardingRowCardShape)
                        .background(palette.surfacePlus1)
                        .border(OnboardingHairlineWidth, palette.outline, OnboardingRowCardShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = row.subject,
                            style = MpeixTheme.typography.labelBig,
                            color = palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(OnboardingBadgeShape)
                                .background(row.pillBgColor)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${row.percent}%",
                                style = MpeixTheme.typography.numericSmall,
                                color = row.pillTextColor,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surfacePlus3),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(row.percent / 100f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(row.barColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolsPreviewGrid(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val tools = listOf(
        QuickToolPreviewSpec(
            title = if (isEnglish) "Free rooms" else "Свободные аудитории",
            icon = MpeiIcons.Room,
        ),
        QuickToolPreviewSpec(
            title = if (isEnglish) "Staff hours" else "Графики ППС",
            icon = MpeiIcons.Calendar,
        ),
        QuickToolPreviewSpec(
            title = if (isEnglish) "QR check-in" else "QR-отметка",
            icon = MpeiIcons.QrCode,
        ),
        QuickToolPreviewSpec(
            title = if (isEnglish) "Class notes" else "Заметки",
            icon = MpeiIcons.Note,
        ),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tools.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { tool ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = OnboardingToolPreviewTileMinHeight)
                            .clip(OnboardingInnerBlockShape)
                            .background(palette.surface)
                            .border(OnboardingHairlineWidth, palette.outline, OnboardingInnerBlockShape)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                tint = palette.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = tool.title,
                            style = MpeixTheme.typography.labelNormal,
                            color = palette.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
