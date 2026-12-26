package kekmech.ru.shared.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_settings.UserRole
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme

// -----------------------------------------------------------------------------
// Schematic preview illustrations: search, campus map, offline notes
// -----------------------------------------------------------------------------

@Composable
internal fun SearchSchematicCard(
    isEnglish: Boolean,
    role: UserRole,
) {
    val palette = MpeixTheme.palette
    SchematicCardShell {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Search,
                title = if (isEnglish) "Quick schedule search" else "Быстрый поиск расписания",
                badge = if (isEnglish) "Live" else "Онлайн",
                badgeContainerColor = palette.greenBgMarkColor,
                badgeContentColor = palette.greenMarkColor,
            )
            // Schematic query bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OnboardingRowCardShape)
                    .background(palette.surfacePlus1)
                    .border(OnboardingHairlineWidth, palette.outline, OnboardingRowCardShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = MpeiIcons.Search,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = when {
                        isEnglish && role == UserRole.STAFF -> "Dept. sample"
                        isEnglish -> "A-01-22"
                        role == UserRole.STAFF -> "Кафедра ВМ"
                        else -> "А-01-22"
                    },
                    style = MpeixTheme.typography.labelBig,
                    color = palette.content,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .size(width = 2.dp, height = 14.dp)
                        .background(palette.primary),
                )
            }
            SchematicSearchSampleRow(
                icon = MpeiIcons.Group,
                title = if (isEnglish) "Study group" else "Учебная группа",
                subtitle = if (isEnglish) "Bachelor · Institute sample" else "Бакалавриат · пример группы",
                badge = if (isEnglish) "Group" else "Группа",
            )
            SchematicSearchSampleRow(
                icon = MpeiIcons.Person,
                title = if (isEnglish) "Faculty schedule" else "Расписание преподавателя",
                subtitle = if (isEnglish) "Department & room timetable" else "Кафедра и аудитории",
                badge = if (isEnglish) "Staff" else "Сотрудник",
            )
        }
    }
}

@Composable
private fun SchematicSearchSampleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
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
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(palette.surfacePlus2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(15.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MpeixTheme.typography.labelBig,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MpeixTheme.typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(OnboardingBadgeShape)
                .background(palette.surfacePlus2)
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = badge,
                style = MpeixTheme.typography.labelMini,
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
    }
}

@Immutable
private data class BuildingPinSpec(
    val labelRu: String,
    val labelEn: String,
    val xFraction: Float,
    val yFraction: Float,
    val selected: Boolean = false,
)

private val OnboardingCampusBuildingPins = listOf(
    BuildingPinSpec(labelRu = "Г", labelEn = "G", xFraction = 0.24f, yFraction = 0.30f, selected = true),
    BuildingPinSpec(labelRu = "Б", labelEn = "B", xFraction = 0.50f, yFraction = 0.42f),
    BuildingPinSpec(labelRu = "А", labelEn = "A", xFraction = 0.74f, yFraction = 0.27f),
    BuildingPinSpec(labelRu = "Э", labelEn = "E", xFraction = 0.67f, yFraction = 0.72f),
)

@Immutable
private data class NoteRowSpec(
    val title: String,
    val lessonTag: String,
    val completed: Boolean,
)

@Composable
internal fun MapSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    SchematicCardShell {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Map,
                title = if (isEnglish) "Offline campus map" else "Офлайн-карта кампуса",
                badge = if (isEnglish) "Lefortovo" else "Лефортово",
                badgeContainerColor = palette.primaryContainer,
                badgeContentColor = palette.onPrimaryContainer,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(OnboardingInnerBlockShape)
                    .background(palette.surfacePlus1)
                    .border(OnboardingHairlineWidth, palette.outline, OnboardingInnerBlockShape),
            ) {
                val gridColor = palette.outline.copy(alpha = 0.45f)
                val roadColor = palette.surface
                val roadBorderColor = palette.outline
                val blockColor = palette.surfacePlus3
                val routeColor = palette.primary

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val gridStep = 26.dp.toPx()

                    var x = gridStep
                    while (x < w) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                        x += gridStep
                    }
                    var y = gridStep
                    while (y < h) {
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                        y += gridStep
                    }

                    val hRoadY = h * 0.56f
                    val vRoadX = w * 0.37f
                    drawLine(roadBorderColor, Offset(0f, hRoadY), Offset(w, hRoadY), 11.dp.toPx())
                    drawLine(roadBorderColor, Offset(vRoadX, 0f), Offset(vRoadX, h), 11.dp.toPx())
                    drawLine(roadColor, Offset(0f, hRoadY), Offset(w, hRoadY), 9.dp.toPx())
                    drawLine(roadColor, Offset(vRoadX, 0f), Offset(vRoadX, h), 9.dp.toPx())

                    val blockStroke = Stroke(width = 1.dp.toPx())
                    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    val footprints = listOf(
                        Offset(w * 0.14f, h * 0.16f) to Size(w * 0.19f, h * 0.30f),
                        Offset(w * 0.42f, h * 0.22f) to Size(w * 0.19f, h * 0.26f),
                        Offset(w * 0.65f, h * 0.13f) to Size(w * 0.21f, h * 0.28f),
                        Offset(w * 0.48f, h * 0.64f) to Size(w * 0.32f, h * 0.24f),
                    )
                    footprints.forEach { (topLeft, blockSize) ->
                        drawRoundRect(blockColor, topLeft, blockSize, corner)
                        drawRoundRect(roadBorderColor, topLeft, blockSize, corner, style = blockStroke)
                    }

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                    val pG = Offset(w * 0.24f, h * 0.30f)
                    val pB = Offset(w * 0.50f, h * 0.42f)
                    val pE = Offset(w * 0.67f, h * 0.72f)
                    drawLine(routeColor, pG, pB, 2.dp.toPx(), StrokeCap.Round, pathEffect = dashEffect)
                    drawLine(routeColor, pB, pE, 2.dp.toPx(), StrokeCap.Round, pathEffect = dashEffect)
                }

                val boxWidth = maxWidth
                val boxHeight = maxHeight
                OnboardingCampusBuildingPins.forEach { pin ->
                    val pinSize = if (pin.selected) 28.dp else 24.dp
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
                            text = if (isEnglish) pin.labelEn else pin.labelRu,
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
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (isEnglish) "4 buildings" else "4 корпуса",
                    style = MpeixTheme.typography.numericSmall,
                    color = palette.content,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun NotesSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val notes = listOf(
        NoteRowSpec(
            title = if (isEnglish) "Lab report summary" else "Отчёт по лабораторной работе",
            lessonTag = if (isEnglish) "Physics · V-302" else "Физика · В-302",
            completed = true,
        ),
        NoteRowSpec(
            title = if (isEnglish) "Lecture notes & problem set" else "Конспект и задачи к семинару",
            lessonTag = if (isEnglish) "Mathematics · B-407" else "Высшая математика · Б-407",
            completed = false,
        ),
    )

    SchematicCardShell {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                        imageVector = MpeiIcons.Note,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = if (isEnglish) "Offline notes" else "Офлайн-заметки",
                    style = MpeixTheme.typography.paragraphNormalAccent,
                    color = palette.content,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(OnboardingBadgeShape)
                        .background(palette.surfacePlus2)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = MpeiIcons.WifiOff,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = if (isEnglish) "Local" else "На устройстве",
                        style = MpeixTheme.typography.labelMini,
                        color = palette.contentVariant,
                        maxLines = 1,
                    )
                }
            }
            notes.forEach { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(OnboardingRowCardShape)
                        .background(palette.surfacePlus1)
                        .border(OnboardingHairlineWidth, palette.outline, OnboardingRowCardShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (note.completed) palette.greenBgMarkColor else palette.surface)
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
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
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
                }
            }
        }
    }
}
