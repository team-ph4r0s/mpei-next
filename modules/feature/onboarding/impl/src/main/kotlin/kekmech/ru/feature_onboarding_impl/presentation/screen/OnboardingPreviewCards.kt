package kekmech.ru.feature_onboarding_impl.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme

private val CardShape = RoundedCornerShape(16.dp)
private val InnerBlockShape = RoundedCornerShape(12.dp)
private val RowCardShape = RoundedCornerShape(10.dp)
private val BadgeShape = RoundedCornerShape(6.dp)
private val HairlineWidth = 1.dp

@Composable
internal fun OnboardingSchematicCard(
    kind: OnboardingPageKind,
    isEnglish: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(292.dp),
        shape = CardShape,
        color = palette.surface,
        border = BorderStroke(HairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        when (kind) {
            OnboardingPageKind.SCHEDULE -> ScheduleSchematicContent(isEnglish = isEnglish)
            OnboardingPageKind.MAP -> MapSchematicContent(isEnglish = isEnglish)
            OnboardingPageKind.BARS -> BarsSchematicContent(isEnglish = isEnglish)
            OnboardingPageKind.NOTES -> NotesSchematicContent(isEnglish = isEnglish)
        }
    }
}

@Composable
private fun CardHeaderRow(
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
                .clip(BadgeShape)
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
// 1. Schedule schematic
// -----------------------------------------------------------------------------

private val WeekDaysRu = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")
private val WeekDaysEn = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")
private val WeekNumbers = listOf("12", "13", "14", "15", "16", "17", "18")

@Composable
private fun ScheduleSchematicContent(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val days = if (isEnglish) WeekDaysEn else WeekDaysRu
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CardHeaderRow(
            icon = MpeiIcons.Schedule,
            title = if (isEnglish) "Schedule & rooms" else "Расписание и аудитории",
            badge = if (isEnglish) "Odd week" else "Нечетная",
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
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
                            text = WeekNumbers[index],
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
                department = if (isEnglish) "Dept. TOE" else "Каф. ТОЭ",
                accentColor = palette.classesTypeLecture,
                accentBgColor = palette.classesTypeLectureBg,
            )
            LessonSchematicRow(
                startTime = "11:10",
                endTime = "12:45",
                subject = if (isEnglish) "Applied Mathematics" else "Высшая математика",
                meta = if (isEnglish) "Practice · B-407" else "Практика · Б-407",
                department = if (isEnglish) "Dept. VM" else "Каф. ВМ",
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
    department: String,
    accentColor: Color,
    accentBgColor: Color,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RowCardShape)
            .background(palette.surfacePlus1)
            .border(HairlineWidth, palette.outline, RowCardShape)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.width(38.dp),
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
                .height(34.dp)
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
                .clip(BadgeShape)
                .background(accentBgColor)
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = department,
                style = MpeixTheme.typography.labelMini,
                color = accentColor,
                maxLines = 1,
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 2. Offline campus map schematic
// -----------------------------------------------------------------------------

@Immutable
private data class BuildingPinSpec(
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val selected: Boolean = false,
)

private val CampusBuildingPins = listOf(
    BuildingPinSpec(label = "Г", xFraction = 0.24f, yFraction = 0.30f, selected = true),
    BuildingPinSpec(label = "Б", xFraction = 0.50f, yFraction = 0.42f),
    BuildingPinSpec(label = "А", xFraction = 0.74f, yFraction = 0.27f),
    BuildingPinSpec(label = "Э", xFraction = 0.67f, yFraction = 0.70f),
)

@Composable
private fun MapSchematicContent(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CardHeaderRow(
            icon = MpeiIcons.Map,
            title = if (isEnglish) "Offline campus map" else "Офлайн-карта кампуса",
            badge = if (isEnglish) "Lefortovo cache" else "Кэш Лефортово",
            badgeContainerColor = palette.primaryContainer,
            badgeContentColor = palette.onPrimaryContainer,
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(InnerBlockShape)
                .background(palette.surfacePlus1)
                .border(HairlineWidth, palette.outline, InnerBlockShape),
        ) {
            val gridColor = palette.outline.copy(alpha = 0.45f)
            val roadColor = palette.surface
            val roadBorderColor = palette.outline
            val blockColor = palette.surfacePlus3
            val blockStrokeColor = palette.outline
            val routeColor = palette.primary

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gridStep = 28.dp.toPx()

                var x = gridStep
                while (x < w) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 1f,
                    )
                    x += gridStep
                }
                var y = gridStep
                while (y < h) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                    )
                    y += gridStep
                }

                // Schematic campus avenue and courtyard roads
                val avenueStroke = 10.dp.toPx()
                val avenueBorder = 12.dp.toPx()
                val hRoadY = h * 0.56f
                val vRoadX = w * 0.37f

                drawLine(roadBorderColor, Offset(0f, hRoadY), Offset(w, hRoadY), avenueBorder)
                drawLine(roadBorderColor, Offset(vRoadX, 0f), Offset(vRoadX, h), avenueBorder)
                drawLine(roadColor, Offset(0f, hRoadY), Offset(w, hRoadY), avenueStroke)
                drawLine(roadColor, Offset(vRoadX, 0f), Offset(vRoadX, h), avenueStroke)

                // Flat architectural building footprints
                val blockStroke = Stroke(width = 1.dp.toPx())
                val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val footprints = listOf(
                    Offset(w * 0.14f, h * 0.18f) to Size(w * 0.19f, h * 0.28f),
                    Offset(w * 0.42f, h * 0.22f) to Size(w * 0.19f, h * 0.25f),
                    Offset(w * 0.65f, h * 0.14f) to Size(w * 0.21f, h * 0.26f),
                    Offset(w * 0.12f, h * 0.66f) to Size(w * 0.19f, h * 0.20f),
                    Offset(w * 0.48f, h * 0.64f) to Size(w * 0.32f, h * 0.22f),
                )
                footprints.forEach { (topLeft, blockSize) ->
                    drawRoundRect(
                        color = blockColor,
                        topLeft = topLeft,
                        size = blockSize,
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        color = blockStrokeColor,
                        topLeft = topLeft,
                        size = blockSize,
                        cornerRadius = corner,
                        style = blockStroke,
                    )
                }

                // Dashed walking route between buildings G -> B -> E
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                val pG = Offset(w * 0.24f, h * 0.30f)
                val pB = Offset(w * 0.50f, h * 0.42f)
                val pE = Offset(w * 0.67f, h * 0.70f)
                drawLine(
                    color = routeColor,
                    start = pG,
                    end = pB,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = dashEffect,
                )
                drawLine(
                    color = routeColor,
                    start = pB,
                    end = pE,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = dashEffect,
                )
            }

            val boxWidth = maxWidth
            val boxHeight = maxHeight
            CampusBuildingPins.forEach { pin ->
                val pinSize = if (pin.selected) 32.dp else 28.dp
                Box(
                    modifier = Modifier
                        .offset(
                            x = (boxWidth * pin.xFraction) - (pinSize / 2),
                            y = (boxHeight * pin.yFraction) - (pinSize / 2),
                        )
                        .size(pinSize)
                        .clip(CircleShape)
                        .background(if (pin.selected) palette.primary else palette.surface)
                        .border(
                            width = if (pin.selected) 2.dp else 1.dp,
                            color = if (pin.selected) palette.primaryContainer else palette.outline,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pin.label,
                        style = MpeixTheme.typography.labelNormal.copy(fontWeight = FontWeight.Bold),
                        color = if (pin.selected) palette.contentAccent else palette.content,
                        maxLines = 1,
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = MpeiIcons.Location,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (isEnglish) "Krasnokazarmennaya St., 14" else "Красноказарменная ул., 14",
                style = MpeixTheme.typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (isEnglish) "4 buildings" else "4 корпуса",
                style = MpeixTheme.typography.numericSmall,
                color = palette.content,
                maxLines = 1,
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 3. BARS schematic
// -----------------------------------------------------------------------------

@Immutable
private data class BarsRowSpec(
    val subject: String,
    val percent: Int,
    val barColor: Color,
    val pillBgColor: Color,
    val pillTextColor: Color,
)

@Composable
private fun BarsSchematicContent(isEnglish: Boolean) {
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CardHeaderRow(
            icon = MpeiIcons.Bars,
            title = if (isEnglish) "BARS" else "БАРС",
            badge = "89%",
            badgeContainerColor = palette.greenBgMarkColor,
            badgeContentColor = palette.greenMarkColor,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoleChip(
                text = if (isEnglish) "Student" else "Студент",
                selected = true,
            )
            RoleChip(
                text = if (isEnglish) "Faculty" else "Преподаватель",
                selected = false,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            rows.forEach { row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RowCardShape)
                        .background(palette.surfacePlus1)
                        .border(HairlineWidth, palette.outline, RowCardShape)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                .clip(BadgeShape)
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
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surfacePlus3),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(row.percent / 100f)
                                .height(6.dp)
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
private fun RoleChip(
    text: String,
    selected: Boolean,
) {
    val palette = MpeixTheme.palette
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.primaryContainer else palette.surfacePlus1)
            .border(
                width = HairlineWidth,
                color = if (selected) palette.primary else palette.outline,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            style = MpeixTheme.typography.labelNormal,
            color = if (selected) palette.onPrimaryContainer else palette.contentVariant,
            maxLines = 1,
        )
    }
}

// -----------------------------------------------------------------------------
// 4. Notes schematic
// -----------------------------------------------------------------------------

@Immutable
private data class NoteRowSpec(
    val title: String,
    val lessonTag: String,
    val completed: Boolean,
)

@Composable
private fun NotesSchematicContent(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val notes = listOf(
        NoteRowSpec(
            title = if (isEnglish) "Lab report summary" else "Отчет по лабораторной работе",
            lessonTag = if (isEnglish) "Physics · V-302" else "Физика · В-302",
            completed = true,
        ),
        NoteRowSpec(
            title = if (isEnglish) "Lecture notes & problem set" else "Конспект и задачи к семинару",
            lessonTag = if (isEnglish) "Mathematics · B-407" else "Высшая математика · Б-407",
            completed = false,
        ),
        NoteRowSpec(
            title = if (isEnglish) "Prepare schematic drawing" else "Подготовить чертеж схемы",
            lessonTag = if (isEnglish) "Electrical Eng. · G-204" else "Электротехника · Г-204",
            completed = false,
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CardHeaderRow(
            icon = MpeiIcons.Note,
            title = if (isEnglish) "Notes" else "Заметки",
            badge = "1 / 3",
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            notes.forEach { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RowCardShape)
                        .background(palette.surfacePlus1)
                        .border(HairlineWidth, palette.outline, RowCardShape)
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (note.completed) palette.greenBgMarkColor else palette.surface,
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (note.completed) palette.greenMarkColor else palette.primary,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (note.completed) {
                            Icon(
                                imageVector = MpeiIcons.Check,
                                contentDescription = null,
                                tint = palette.greenMarkColor,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = note.title,
                            style = MpeixTheme.typography.labelBig.copy(
                                textDecoration = if (note.completed) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                },
                            ),
                            color = if (note.completed) palette.contentVariant else palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = note.lessonTag,
                            style = MpeixTheme.typography.labelNormal,
                            color = palette.contentVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (note.completed) palette.greenMarkColor else palette.primary,
                            ),
                    )
                }
            }
        }
    }
}
