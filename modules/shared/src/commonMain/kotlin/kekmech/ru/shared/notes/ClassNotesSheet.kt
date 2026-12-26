package kekmech.ru.shared.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.notes_action_add
import kekmech.ru.res_strings_cmp.notes_action_cancel
import kekmech.ru.res_strings_cmp.notes_action_save
import kekmech.ru.res_strings_cmp.notes_action_undo
import kekmech.ru.res_strings_cmp.notes_cd_close
import kekmech.ru.res_strings_cmp.notes_cd_delete
import kekmech.ru.res_strings_cmp.notes_cd_dismiss_banner
import kekmech.ru.res_strings_cmp.notes_cd_edit
import kekmech.ru.res_strings_cmp.notes_checklist_add
import kekmech.ru.res_strings_cmp.notes_checklist_add_hint
import kekmech.ru.res_strings_cmp.notes_checklist_title
import kekmech.ru.res_strings_cmp.notes_class_empty_subtitle
import kekmech.ru.res_strings_cmp.notes_class_empty_title
import kekmech.ru.res_strings_cmp.notes_deleted_snackbar
import kekmech.ru.res_strings_cmp.notes_edit_field_label
import kekmech.ru.res_strings_cmp.notes_new_field_label
import kekmech.ru.res_strings_cmp.notes_new_field_placeholder
import kekmech.ru.res_strings_cmp.notes_pin
import kekmech.ru.res_strings_cmp.notes_unpin
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

private val SheetCornerRadius = 20.dp
private val CardCornerRadius = 12.dp
private val InputCornerRadius = 12.dp
private val EditInputCornerRadius = 10.dp
private val CheckboxCornerRadius = 6.dp
private val BorderWidth = 1.dp
private val HorizontalPadding = 16.dp
private val SectionVerticalPadding = 12.dp
private val ItemSpacing = 8.dp
private val MinTouchTarget = 48.dp
private val CheckboxSize = 22.dp
private val CheckIconSize = 14.dp
private val ActionIconSize = 20.dp
private val EmptyIconSize = 28.dp
private const val UNDO_TIMEOUT_MS = 5000L
private const val HEADER_TITLE_MAX_LINES = 2
private const val NEW_NOTE_MAX_LINES = 4
private const val EDIT_NOTE_MIN_LINES = 2
private const val EDIT_NOTE_MAX_LINES = 6

/**
 * Reusable modal bottom sheet showing and managing all notes attached to a single class instance
 * identified by [classesName] and [dateTime].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ClassNotesSheet(
    classesName: String,
    dateTime: LocalDateTime,
    controller: NotesController,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allNotes by controller.notes.collectAsState()
    val classNotes = remember(allNotes, classesName, dateTime) {
        NotesController.notesFor(allNotes, classesName, dateTime)
            .sortedByDescending { it.isPinned }
    }

    var editingNoteId by remember(classesName, dateTime) { mutableStateOf<Long?>(null) }
    var editText by remember(classesName, dateTime) { mutableStateOf("") }
    var newText by remember(classesName, dateTime) { mutableStateOf("") }
    var lastDeleted by remember(classesName, dateTime) { mutableStateOf<Note?>(null) }
    var displayedDeleted by remember(classesName, dateTime) { mutableStateOf<Note?>(null) }

    LaunchedEffect(lastDeleted) {
        if (lastDeleted != null) {
            displayedDeleted = lastDeleted
            delay(UNDO_TIMEOUT_MS)
            lastDeleted = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
        containerColor = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        scrimColor = BottomSheetDefaults.ScrimColor,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.outline) },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = HorizontalPadding),
        ) {
            ClassNotesHeader(
                classesName = classesName,
                dateTime = dateTime,
                onDismiss = onDismiss,
            )
            HorizontalDivider(thickness = BorderWidth, color = palette.outline)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(vertical = SectionVerticalPadding),
                verticalArrangement = Arrangement.spacedBy(ItemSpacing),
            ) {
                if (classNotes.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyClassNotesState()
                    }
                } else {
                    itemsIndexed(
                        items = classNotes,
                        key = { index, note -> note.id ?: -(index + 1L) },
                    ) { _, note ->
                        val isEditing = note.id != null && editingNoteId == note.id
                        ClassNoteItem(
                            note = note,
                            isEditing = isEditing,
                            editText = editText,
                            onEditTextChange = { editText = it },
                            onToggleCompleted = { controller.toggleCompleted(note) },
                            onTogglePinned = { controller.togglePinned(note) },
                            onAddChecklistItem = { text -> controller.addChecklistItem(note, text) },
                            onToggleChecklistItem = { itemId -> controller.toggleChecklistItem(note, itemId) },
                            onRemoveChecklistItem = { itemId -> controller.removeChecklistItem(note, itemId) },
                            onStartEdit = {
                                editingNoteId = note.id
                                editText = note.content
                            },
                            onSaveEdit = {
                                controller.updateNoteWithChecklist(note, editText, note.checklist)
                                editingNoteId = null
                                editText = ""
                            },
                            onCancelEdit = {
                                editingNoteId = null
                                editText = ""
                            },
                            onDelete = {
                                if (isEditing) {
                                    editingNoteId = null
                                    editText = ""
                                }
                                lastDeleted = note
                                displayedDeleted = note
                                controller.delete(note)
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = lastDeleted != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (displayedDeleted != null) {
                    UndoDeleteBanner(
                        onUndo = {
                            val toRestore = lastDeleted ?: return@UndoDeleteBanner
                            controller.restoreNote(toRestore)
                            lastDeleted = null
                        },
                        onDismiss = { lastDeleted = null },
                        modifier = Modifier.padding(bottom = ItemSpacing),
                    )
                }
            }

            HorizontalDivider(thickness = BorderWidth, color = palette.outline)
            NewNoteComposer(
                text = newText,
                onTextChange = { newText = it },
                onAdd = {
                    if (controller.addNote(classesName, dateTime, newText) != null) {
                        newText = ""
                    }
                },
            )
        }
    }
}

@Composable
private fun ClassNotesHeader(
    classesName: String,
    dateTime: LocalDateTime,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = SectionVerticalPadding),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = classesName,
                style = typography.header4,
                color = palette.content,
                maxLines = HEADER_TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${dayTitle(dateTime.date)} · ${formatTime(dateTime.time)}",
                style = typography.numericSmall,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Close,
                contentDescription = stringResource(Res.string.notes_cd_close),
                tint = palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun EmptyClassNotesState() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surfacePlus1,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = MpeiIcons.Note,
                contentDescription = null,
                tint = palette.contentDisabled,
                modifier = Modifier.size(EmptyIconSize),
            )
            Text(
                text = stringResource(Res.string.notes_class_empty_title),
                style = typography.paragraphNormalAccent,
                color = palette.content,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.notes_class_empty_subtitle),
                style = typography.labelNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ClassNoteItem(
    note: Note,
    isEditing: Boolean,
    editText: String,
    onEditTextChange: (String) -> Unit,
    onToggleCompleted: () -> Unit,
    onTogglePinned: () -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (Long) -> Unit,
    onRemoveChecklistItem: (Long) -> Unit,
    onStartEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = if (note.completed && !isEditing) palette.surfacePlus1 else palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
    ) {
        if (isEditing) {
            EditNoteContent(
                editText = editText,
                saveEnabled = editText.isNotBlank() || note.checklist.isNotEmpty(),
                onEditTextChange = onEditTextChange,
                onSaveEdit = onSaveEdit,
                onCancelEdit = onCancelEdit,
            )
        } else {
            val hasText = note.content.isNotBlank()
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    CompletedToggle(
                        completed = note.completed,
                        onToggle = onToggleCompleted,
                    )
                    Text(
                        text = if (hasText) note.content else stringResource(Res.string.notes_checklist_title),
                        style = if (hasText) typography.paragraphNormal else typography.labelBig,
                        color = when {
                            !hasText -> palette.contentVariant
                            note.completed -> palette.contentDisabled
                            else -> palette.content
                        },
                        textDecoration = if (hasText && note.completed) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(EditInputCornerRadius))
                            .clickable(enabled = note.id != null, onClick = onStartEdit)
                            .padding(start = 2.dp, end = 12.dp, top = if (hasText) 12.dp else 14.dp, bottom = 8.dp),
                    )
                }
                if (note.checklist.isNotEmpty()) {
                    NoteChecklistInline(
                        items = note.checklist,
                        onToggle = onToggleChecklistItem,
                        onRemove = if (note.id != null) onRemoveChecklistItem else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
                if (note.id != null) {
                    ChecklistQuickAddRow(
                        noteId = note.id,
                        onAdd = onAddChecklistItem,
                    )
                }
                if (note.id != null || note.isPinned || note.checklist.isNotEmpty()) {
                    NoteActionsBar(
                        note = note,
                        onTogglePinned = onTogglePinned,
                        onStartEdit = onStartEdit,
                        onDelete = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditNoteContent(
    editText: String,
    saveEnabled: Boolean,
    onEditTextChange: (String) -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
) {
    val typography = MpeixTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = editText,
            onValueChange = onEditTextChange,
            label = { Text(stringResource(Res.string.notes_edit_field_label), style = typography.labelNormal) },
            textStyle = typography.paragraphNormal,
            minLines = EDIT_NOTE_MIN_LINES,
            maxLines = EDIT_NOTE_MAX_LINES,
            shape = RoundedCornerShape(EditInputCornerRadius),
            colors = mpeiTextFieldColors(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Default,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MpeiSecondaryButton(
                text = stringResource(Res.string.notes_action_cancel),
                onClick = onCancelEdit,
                modifier = Modifier.weight(1f),
            )
            MpeiPrimaryButton(
                text = stringResource(Res.string.notes_action_save),
                onClick = onSaveEdit,
                enabled = saveEnabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NoteActionsBar(
    note: Note,
    onTogglePinned: () -> Unit,
    onStartEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val doneCount = remember(note.checklist) { note.checklist.count { it.checked } }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (note.isPinned) {
                NotePinnedBadge()
            }
            if (note.checklist.isNotEmpty()) {
                NoteChecklistProgressBadge(done = doneCount, total = note.checklist.size)
            }
        }
        if (note.id != null) {
            IconButton(
                onClick = onTogglePinned,
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Bookmark,
                    contentDescription = stringResource(
                        if (note.isPinned) Res.string.notes_unpin else Res.string.notes_pin,
                    ),
                    tint = if (note.isPinned) palette.primary else palette.contentVariant,
                    modifier = Modifier.size(ActionIconSize),
                )
            }
            IconButton(
                onClick = onStartEdit,
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Edit,
                    contentDescription = stringResource(Res.string.notes_cd_edit),
                    tint = palette.contentVariant,
                    modifier = Modifier.size(ActionIconSize),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Delete,
                    contentDescription = stringResource(Res.string.notes_cd_delete),
                    tint = palette.error,
                    modifier = Modifier.size(ActionIconSize),
                )
            }
        }
    }
}

@Composable
private fun ChecklistQuickAddRow(
    noteId: Long?,
    onAdd: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    var draft by remember(noteId) { mutableStateOf("") }
    val submit = {
        val trimmed = draft.trim()
        if (trimmed.isNotEmpty()) {
            onAdd(trimmed)
            draft = ""
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = {
                Text(
                    text = stringResource(Res.string.notes_checklist_add_hint),
                    style = typography.labelNormal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            textStyle = typography.paragraphNormal,
            singleLine = true,
            shape = RoundedCornerShape(EditInputCornerRadius),
            colors = mpeiTextFieldColors(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = submit,
            enabled = draft.isNotBlank(),
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Add,
                contentDescription = stringResource(Res.string.notes_checklist_add),
                tint = if (draft.isNotBlank()) palette.primary else palette.contentDisabled,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun CompletedToggle(
    completed: Boolean,
    onToggle: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val checkboxShape = RoundedCornerShape(CheckboxCornerRadius)
    Box(
        modifier = Modifier
            .size(MinTouchTarget)
            .clip(CircleShape)
            .toggleable(
                value = completed,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(CheckboxSize)
                .clip(checkboxShape)
                .background(if (completed) palette.primary else palette.surface)
                .border(
                    width = BorderWidth,
                    color = if (completed) palette.primary else palette.outline,
                    shape = checkboxShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (completed) {
                Icon(
                    imageVector = MpeiIcons.Check,
                    contentDescription = null,
                    tint = palette.contentAccent,
                    modifier = Modifier.size(CheckIconSize),
                )
            }
        }
    }
}

@Composable
private fun UndoDeleteBanner(
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surfacePlus2,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.notes_deleted_snackbar),
                style = typography.labelBig,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            MpeiGhostButton(
                text = stringResource(Res.string.notes_action_undo),
                onClick = onUndo,
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Close,
                    contentDescription = stringResource(Res.string.notes_cd_dismiss_banner),
                    tint = palette.contentVariant,
                    modifier = Modifier.size(ActionIconSize),
                )
            }
        }
    }
}

@Composable
private fun NewNoteComposer(
    text: String,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val typography = MpeixTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = SectionVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            label = { Text(stringResource(Res.string.notes_new_field_label), style = typography.labelNormal) },
            placeholder = {
                Text(
                    text = stringResource(Res.string.notes_new_field_placeholder),
                    style = typography.paragraphNormal,
                )
            },
            textStyle = typography.paragraphNormal,
            minLines = 1,
            maxLines = NEW_NOTE_MAX_LINES,
            shape = RoundedCornerShape(InputCornerRadius),
            colors = mpeiTextFieldColors(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Default,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        MpeiPrimaryButton(
            text = stringResource(Res.string.notes_action_add),
            onClick = onAdd,
            enabled = text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    imageVector = MpeiIcons.Add,
                    contentDescription = null,
                )
            },
        )
    }
}

@Composable
private fun mpeiTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MpeixTheme.palette.content,
    unfocusedTextColor = MpeixTheme.palette.content,
    focusedContainerColor = MpeixTheme.palette.surfacePlus1,
    unfocusedContainerColor = MpeixTheme.palette.surfacePlus1,
    cursorColor = MpeixTheme.palette.primary,
    focusedBorderColor = MpeixTheme.palette.primary,
    unfocusedBorderColor = MpeixTheme.palette.outline,
    focusedLabelColor = MpeixTheme.palette.primary,
    unfocusedLabelColor = MpeixTheme.palette.contentVariant,
    focusedPlaceholderColor = MpeixTheme.palette.contentDisabled,
    unfocusedPlaceholderColor = MpeixTheme.palette.contentDisabled,
)
