package kekmech.ru.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.notes_checklist_progress
import kekmech.ru.res_strings_cmp.notes_pinned_badge
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardHorizontalPadding = 14.dp
private val CardVerticalPadding = 12.dp
private val CardContentSpacing = 4.dp
private val HeaderItemSpacing = 6.dp
private val PinIconSize = 14.dp
private val PillCornerRadius = 6.dp
private val PillHorizontalPadding = 6.dp
private val PillVerticalPadding = 2.dp
private val MinTouchTarget = 48.dp
private const val TitleMaxLines = 1
private const val PreviewMaxLines = 3
private const val TABULAR_NUMERALS = "tnum"

/** A note of a class: when the class is, its name and the text. Used on the home screen and in the list of the notes. */
@Composable
internal fun NoteCard(note: Note, onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val preview = NotesController.preview(note)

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
        Column(
            modifier = Modifier.padding(horizontal = CardHorizontalPadding, vertical = CardVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(CardContentSpacing),
        ) {
            NoteCardHeaderRow(note = note)
            Text(
                text = note.classesName,
                style = typography.paragraphNormalAccent,
                color = palette.content,
                maxLines = TitleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            if (preview.isNotBlank()) {
                Text(
                    text = preview,
                    style = typography.paragraphNormal,
                    color = palette.contentVariant,
                    maxLines = PreviewMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NoteCardHeaderRow(note: Note) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val hasChecklist = note.checklist.isNotEmpty()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HeaderItemSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${dayTitle(note.dateTime.date)} · ${formatTime(note.dateTime.time)}",
            modifier = Modifier.weight(1f),
            style = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (hasChecklist) {
            ChecklistProgressPill(
                done = note.checklist.count { it.checked },
                total = note.checklist.size,
            )
        }
        if (note.isPinned) {
            Icon(
                imageVector = MpeiIcons.Bookmark,
                contentDescription = stringResource(Res.string.notes_pinned_badge),
                tint = palette.primary,
                modifier = Modifier.size(PinIconSize),
            )
        }
    }
}

@Composable
private fun ChecklistProgressPill(done: Int, total: Int) {
    val palette = MpeixTheme.palette
    val allChecked = done == total
    val containerColor = if (allChecked) palette.primaryContainer else palette.secondaryContainer
    val contentColor = if (allChecked) palette.onPrimaryContainer else palette.onSecondaryContainer
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(PillCornerRadius))
            .background(containerColor)
            .padding(horizontal = PillHorizontalPadding, vertical = PillVerticalPadding),
    ) {
        Text(
            text = stringResource(Res.string.notes_checklist_progress, done, total),
            style = MpeixTheme.typography.numericSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = TABULAR_NUMERALS,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}
