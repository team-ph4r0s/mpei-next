package kekmech.ru.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.Classes
import kekmech.ru.feature_schedule_shared.ClassesType
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.shell_class_notes_action
import kekmech.ru.res_strings_cmp.shell_class_notes_count_short
import kekmech.ru.res_strings_cmp.shell_class_online
import kekmech.ru.res_strings_cmp.shell_class_type_consultation
import kekmech.ru.res_strings_cmp.shell_class_type_course
import kekmech.ru.res_strings_cmp.shell_class_type_default
import kekmech.ru.res_strings_cmp.shell_class_type_exam
import kekmech.ru.res_strings_cmp.shell_class_type_lab
import kekmech.ru.res_strings_cmp.shell_class_type_lecture
import kekmech.ru.res_strings_cmp.shell_class_type_practice
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardBorderWidthHighlighted = 1.5.dp
private val AccentBarWidth = 3.dp
private val CardContentPadding = 12.dp
private val BadgeCornerRadius = 6.dp
private val NoteBlockCornerRadius = 8.dp
private val LessonNumberCornerRadius = 6.dp
private val LessonNumberSize = 22.dp
private val OnlineIconSize = 11.dp
private val NoteIconSize = 13.dp
private val PinIconSize = 12.dp
private val BadgeSpacing = 6.dp
private val MinNoteTouchTarget = 48.dp
private const val PIN_BG_ALPHA = 0.45f
private const val PIN_BORDER_ALPHA = 0.25f
private const val TABULAR_NUMERALS = "tnum"
private const val TIME_SEPARATOR = "\u2013"
private const val META_SEPARATOR = " \u00B7 "

private data class TypeBadgeColors(
    val foreground: Color,
    val background: Color,
)

/**
 * A class card on the schedule, preview sheet, and home screen.
 *
 * Uses a flat surface fill with a hairline border, a 3dp vertical accent strip colored by
 * [ClassesType], tabular numerals for the lesson index and time interval, an optional online
 * indicator when meeting links are attached, a co-lecturers count suffix, and a note preview
 * with a multi-note pill badge.
 *
 * @param caption optional line above the header row (for example, day label or "in progress")
 * @param highlighted whether the class is currently in progress
 * @param noteCount total number of notes attached to this class
 * @param onNotesClick optional direct action to open/add notes for this class
 * @param notePinned whether any note attached to this class is pinned
 */
@Composable
internal fun ClassCard(
    classes: Classes,
    note: Note?,
    modifier: Modifier = Modifier,
    caption: String? = null,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    noteCount: Int = if (note != null) 1 else 0,
    onNotesClick: (() -> Unit)? = null,
    notePinned: Boolean = note?.isPinned == true,
) {
    val palette = MpeixTheme.palette
    val cardShape = RoundedCornerShape(CardCornerRadius)
    val typeColors = classes.type.badgeColors()
    val isOnline = !classes.url1.isNullOrBlank() || !classes.url2.isNullOrBlank()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = cardShape,
        color = palette.surface,
        border = BorderStroke(
            width = if (highlighted) CardBorderWidthHighlighted else CardBorderWidth,
            color = if (highlighted) palette.primary else palette.outline,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(AccentBarWidth)
                    .fillMaxHeight()
                    .background(typeColors.foreground),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(CardContentPadding),
            ) {
                if (caption != null) {
                    Text(
                        text = caption,
                        style = MpeixTheme.typography.labelNormal,
                        color = if (highlighted) palette.primary else palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                }

                CardHeaderRow(
                    classes = classes,
                    isOnline = isOnline,
                    typeColors = typeColors,
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = classes.name,
                    style = MpeixTheme.typography.header4.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                    ),
                    color = palette.content,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                val place = classes.place.takeIf { it.isNotBlank() }
                val person = classes.person.takeIf { it.isNotBlank() }
                val coLecturerCount = classes.coLecturers.size
                if (place != null || person != null || coLecturerCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    CardMetaRow(
                        place = place,
                        person = person,
                        coLecturerCount = coLecturerCount,
                    )
                }

                if (classes.groups.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = classes.groups,
                        style = MpeixTheme.typography.paragraphNormal.copy(fontSize = 11.sp),
                        color = palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (note != null || noteCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    NotePreviewBlock(
                        note = note,
                        noteCount = noteCount,
                        notePinned = notePinned,
                        onClick = onNotesClick,
                    )
                } else if (onNotesClick != null) {
                    Spacer(Modifier.height(4.dp))
                    AddNoteActionRow(onClick = onNotesClick)
                }
            }
        }
    }
}

@Composable
private fun CardHeaderRow(
    classes: Classes,
    isOnline: Boolean,
    typeColors: TypeBadgeColors,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (classes.number > 0) {
                Box(
                    modifier = Modifier
                        .size(LessonNumberSize)
                        .clip(RoundedCornerShape(LessonNumberCornerRadius))
                        .background(palette.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = classes.number.toString(),
                        style = MpeixTheme.typography.numericSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            fontFeatureSettings = TABULAR_NUMERALS,
                        ),
                        color = palette.onPrimaryContainer,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = "${formatTime(classes.time.start)}$TIME_SEPARATOR${formatTime(classes.time.end)}",
                style = MpeixTheme.typography.numericSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TABULAR_NUMERALS,
                ),
                color = palette.content,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(BadgeSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isOnline) {
                OnlineBadge()
            }
            TypeBadge(
                classes = classes,
                colors = typeColors,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun CardMetaRow(
    place: String?,
    person: String?,
    coLecturerCount: Int,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (place != null) {
            Text(
                text = place,
                modifier = Modifier.weight(1f, fill = false),
                style = MpeixTheme.typography.paragraphNormal.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                ),
                color = palette.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (place != null && (person != null || coLecturerCount > 0)) {
            Text(
                text = META_SEPARATOR,
                style = MpeixTheme.typography.paragraphNormal.copy(fontSize = 12.sp),
                color = palette.contentDisabled,
                maxLines = 1,
            )
        }
        if (person != null || coLecturerCount > 0) {
            Row(
                modifier = Modifier.weight(1.5f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (person != null) {
                    Text(
                        text = person,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MpeixTheme.typography.paragraphNormal.copy(fontSize = 12.sp),
                        color = palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (coLecturerCount > 0) {
                    Text(
                        text = "+$coLecturerCount",
                        modifier = Modifier
                            .clip(RoundedCornerShape(BadgeCornerRadius))
                            .background(palette.surfacePlus2)
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                        style = MpeixTheme.typography.numericSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMERALS,
                        ),
                        color = palette.contentVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnlineBadge() {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(palette.primaryContainer)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = MpeiIcons.ExternalLink,
            contentDescription = null,
            tint = palette.onPrimaryContainer,
            modifier = Modifier.size(OnlineIconSize),
        )
        Text(
            text = stringResource(Res.string.shell_class_online),
            style = MpeixTheme.typography.labelNormal.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
            ),
            color = palette.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

/** The badge with the kind of the class ("Lecture") in its palette colors. */
@Composable
private fun TypeBadge(
    classes: Classes,
    colors: TypeBadgeColors,
    modifier: Modifier = Modifier,
) {
    val label = typeTitle(classes.type, classes.rawType)
        .ifBlank { stringResource(Res.string.shell_class_type_default) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MpeixTheme.typography.labelNormal.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
            ),
            color = colors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NotePreviewBlock(
    note: Note?,
    noteCount: Int,
    notePinned: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    val blockShape = RoundedCornerShape(NoteBlockCornerRadius)
    val isCompleted = note?.completed == true
    val backgroundColor = if (notePinned) {
        palette.primaryContainer.copy(alpha = PIN_BG_ALPHA)
    } else {
        palette.surfacePlus1
    }
    val baseModifier = Modifier
        .fillMaxWidth()
        .clip(blockShape)
        .background(backgroundColor)
        .let { mod ->
            if (notePinned) {
                mod.border(
                    width = CardBorderWidth,
                    color = palette.primary.copy(alpha = PIN_BORDER_ALPHA),
                    shape = blockShape,
                )
            } else {
                mod
            }
        }
    val clickableModifier = if (onClick != null) {
        baseModifier
            .heightIn(min = MinNoteTouchTarget)
            .semantics { role = Role.Button }
            .clickable(onClick = onClick)
    } else {
        baseModifier
    }
    Row(
        modifier = clickableModifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = MpeiIcons.Note,
                contentDescription = if (onClick != null) {
                    stringResource(Res.string.shell_class_notes_action)
                } else {
                    null
                },
                tint = if (notePinned) palette.primary else palette.contentVariant,
                modifier = Modifier.size(NoteIconSize),
            )
            if (notePinned) {
                Icon(
                    imageVector = MpeiIcons.Bookmark,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(PinIconSize),
                )
            }
        }
        if (note != null) {
            Text(
                text = NotesController.preview(note),
                modifier = Modifier.weight(1f),
                style = MpeixTheme.typography.paragraphNormal.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = if (isCompleted) palette.contentDisabled else palette.content,
                textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Spacer(Modifier.weight(1f))
        }
        if (noteCount > 1) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(BadgeCornerRadius))
                    .background(palette.primaryContainer)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.shell_class_notes_count_short, noteCount),
                    style = MpeixTheme.typography.numericSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TABULAR_NUMERALS,
                    ),
                    color = palette.onPrimaryContainer,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AddNoteActionRow(onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    val rowShape = RoundedCornerShape(NoteBlockCornerRadius)
    Row(
        modifier = Modifier
            .clip(rowShape)
            .heightIn(min = MinNoteTouchTarget)
            .semantics { role = Role.Button }
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = MpeiIcons.Note,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier.size(NoteIconSize),
        )
        Text(
            text = stringResource(Res.string.shell_class_notes_action),
            style = MpeixTheme.typography.labelNormal.copy(fontWeight = FontWeight.Medium),
            color = palette.contentVariant,
            maxLines = 1,
        )
    }
}

@Composable
internal fun typeTitle(type: ClassesType, raw: String?): String = when (type) {
    ClassesType.LECTURE -> stringResource(Res.string.shell_class_type_lecture)
    ClassesType.PRACTICE -> stringResource(Res.string.shell_class_type_practice)
    ClassesType.LAB -> stringResource(Res.string.shell_class_type_lab)
    ClassesType.COURSE -> stringResource(Res.string.shell_class_type_course)
    ClassesType.EXAM -> stringResource(Res.string.shell_class_type_exam)
    ClassesType.CONSULTATION -> stringResource(Res.string.shell_class_type_consultation)
    ClassesType.UNDEFINED -> raw.orEmpty()
}

/** Palette foreground/background pairs for each [ClassesType] across Light, Dark, and OLED themes. */
@Composable
private fun ClassesType.badgeColors(): TypeBadgeColors {
    val palette = MpeixTheme.palette
    return when (this) {
        ClassesType.LECTURE -> TypeBadgeColors(palette.classesTypeLecture, palette.classesTypeLectureBg)
        ClassesType.PRACTICE, ClassesType.COURSE -> TypeBadgeColors(palette.classesTypePractice, palette.classesTypePracticeBg)
        ClassesType.LAB -> TypeBadgeColors(palette.classesTypeLab, palette.classesTypeLabBg)
        ClassesType.EXAM -> TypeBadgeColors(palette.redMarkColor, palette.redBgMarkColor)
        ClassesType.CONSULTATION -> TypeBadgeColors(palette.primary, palette.primaryContainer)
        ClassesType.UNDEFINED -> TypeBadgeColors(palette.contentVariant, palette.surfacePlus2)
    }
}
