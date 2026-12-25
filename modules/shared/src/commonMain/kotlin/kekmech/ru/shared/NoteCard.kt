package kekmech.ru.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.ui_theme.theme.MpeixTheme

private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardHorizontalPadding = 14.dp
private val CardVerticalPadding = 12.dp
private val CardContentSpacing = 4.dp
private const val TitleMaxLines = 1
private const val PreviewMaxLines = 3

/** A note of a class: when the class is, its name and the text. Used on the home screen and in the list of the notes. */
@Composable
internal fun NoteCard(note: Note, onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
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
            Text(
                text = "${dayTitle(note.dateTime.date)} · ${formatTime(note.dateTime.time)}",
                style = typography.numericSmall,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = note.classesName,
                style = typography.paragraphNormalAccent,
                color = palette.content,
                maxLines = TitleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = NotesController.preview(note),
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                maxLines = PreviewMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
