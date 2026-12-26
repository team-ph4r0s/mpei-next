package kekmech.ru.shared.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NoteChecklistItem
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.notes_action_cancel
import kekmech.ru.res_strings_cmp.notes_action_delete
import kekmech.ru.res_strings_cmp.notes_action_reset_search
import kekmech.ru.res_strings_cmp.notes_action_save
import kekmech.ru.res_strings_cmp.notes_action_undo
import kekmech.ru.res_strings_cmp.notes_cd_clear_search
import kekmech.ru.res_strings_cmp.notes_cd_delete
import kekmech.ru.res_strings_cmp.notes_cd_mark_completed
import kekmech.ru.res_strings_cmp.notes_cd_mark_incomplete
import kekmech.ru.res_strings_cmp.notes_deleted_snackbar
import kekmech.ru.res_strings_cmp.notes_empty_for_schedule_subtitle
import kekmech.ru.res_strings_cmp.notes_empty_for_schedule_title
import kekmech.ru.res_strings_cmp.notes_field_label
import kekmech.ru.res_strings_cmp.notes_no_schedule_subtitle
import kekmech.ru.res_strings_cmp.notes_no_schedule_title
import kekmech.ru.res_strings_cmp.notes_search_empty_subtitle
import kekmech.ru.res_strings_cmp.notes_search_empty_title
import kekmech.ru.res_strings_cmp.notes_search_placeholder
import kekmech.ru.res_strings_cmp.notes_section_past
import kekmech.ru.res_strings_cmp.notes_section_upcoming
import kekmech.ru.res_strings_cmp.notes_state_completed
import kekmech.ru.res_strings_cmp.notes_state_incomplete
import kekmech.ru.res_strings_cmp.sched_day_title
import kekmech.ru.res_strings_cmp.sched_month_short_apr
import kekmech.ru.res_strings_cmp.sched_month_short_aug
import kekmech.ru.res_strings_cmp.sched_month_short_dec
import kekmech.ru.res_strings_cmp.sched_month_short_feb
import kekmech.ru.res_strings_cmp.sched_month_short_jan
import kekmech.ru.res_strings_cmp.sched_month_short_jul
import kekmech.ru.res_strings_cmp.sched_month_short_jun
import kekmech.ru.res_strings_cmp.sched_month_short_mar
import kekmech.ru.res_strings_cmp.sched_month_short_may
import kekmech.ru.res_strings_cmp.sched_month_short_nov
import kekmech.ru.res_strings_cmp.sched_month_short_oct
import kekmech.ru.res_strings_cmp.sched_month_short_sep
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.shared.schedule.weekdayShortName
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val ScreenTopPadding = 12.dp
private val ListBottomPadding = 24.dp
private val SectionSpacing = 12.dp
private val CardCornerRadius = 12.dp
private val DialogCornerRadius = 16.dp
private val CardBorderWidth = 1.dp
private val BadgeCornerRadius = 8.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 2.dp
private val NoteVerticalPadding = 12.dp
private val NoteContentSpacing = 4.dp
private val HeaderTopSpacing = 8.dp
private val HeaderSpacing = 8.dp
private val CheckboxCircleSize = 22.dp
private val CheckIconSize = 14.dp
private val ActionIconSize = 20.dp
private val EmptyIconSize = 32.dp
private val MinTouchTarget = 48.dp
private val EditorSectionSpacing = 12.dp
private val SnackbarVerticalPadding = 8.dp
private val DialogActionHorizontalPadding = 8.dp
private val DialogActionVerticalPadding = 8.dp
private val DialogActionSpacing = 4.dp
private const val TitleMaxLines = 1
private const val DateMaxLines = 2
private const val PreviewMaxLines = 3
private const val DialogTitleMaxLines = 2
private const val EditorMinLines = 3
private const val EditorMaxLines = 8
private const val TabularNumFeature = "tnum"
private val MonthShortResources = listOf(
    Res.string.sched_month_short_jan, Res.string.sched_month_short_feb, Res.string.sched_month_short_mar,
    Res.string.sched_month_short_apr, Res.string.sched_month_short_may, Res.string.sched_month_short_jun,
    Res.string.sched_month_short_jul, Res.string.sched_month_short_aug, Res.string.sched_month_short_sep,
    Res.string.sched_month_short_oct, Res.string.sched_month_short_nov, Res.string.sched_month_short_dec,
)

/**
 * All notes for the selected schedule grouped into upcoming/today ("Актуальные") and past ("Прошедшие"),
 * with live search, completion toggles, inline editing, and undoable deletion.
 */
@OptIn(ExperimentalTime::class)
@Composable
public fun NotesScreen(
    controller: NotesController,
    scheduleName: String?,
    initialQuery: String = "",
) {
    val notes by controller.notes.collectAsState()
    val palette = MpeixTheme.palette
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var searchQuery by remember(scheduleName, initialQuery) { mutableStateOf(initialQuery) }
    var editing by remember(scheduleName) { mutableStateOf<Note?>(null) }

    val today = remember { moscowDate() }
    val trimmedQuery = searchQuery.trim()
    val filteredNotes = remember(notes, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            notes
        } else {
            notes.filter { note ->
                note.classesName.contains(trimmedQuery, ignoreCase = true) ||
                    note.content.contains(trimmedQuery, ignoreCase = true) ||
                    note.checklist.any { it.text.contains(trimmedQuery, ignoreCase = true) }
            }
        }
    }
    val (actualNotes, pastNotes) = remember(filteredNotes, today) {
        val upcoming = filteredNotes
            .filter { it.dateTime.date >= today }
            .sortedWith(
                compareByDescending<Note> { it.isPinned }
                    .thenBy { it.dateTime }
                    .thenBy { it.id ?: Long.MAX_VALUE },
            )
        val past = filteredNotes
            .filter { it.dateTime.date < today }
            .sortedWith(
                compareByDescending<Note> { it.isPinned }
                    .thenByDescending { it.dateTime }
                    .thenBy { it.id ?: Long.MAX_VALUE },
            )
        upcoming to past
    }

    val deletedSnackbarMessage = stringResource(Res.string.notes_deleted_snackbar)
    val undoActionLabel = stringResource(Res.string.notes_action_undo)
    val deleteWithUndo: (Note) -> Unit = { target ->
        controller.delete(target)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = deletedSnackbarMessage,
                actionLabel = undoActionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                controller.restoreNote(target)
            }
        }
    }

    editing?.let { note ->
        EditNoteDialog(
            note = note,
            onSave = { text, checklist ->
                val cleanedChecklist = checklist
                    .map { it.copy(text = it.text.trim()) }
                    .filter { it.text.isNotEmpty() }
                if (text.isBlank() && cleanedChecklist.isEmpty()) {
                    deleteWithUndo(note)
                } else {
                    controller.updateNoteWithChecklist(note, text, cleanedChecklist)
                }
                editing = null
            },
            onDelete = {
                deleteWithUndo(note)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = palette.background,
        contentColor = palette.content,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                NotesSnackbar(
                    message = data.visuals.message,
                    actionLabel = data.visuals.actionLabel,
                    onAction = data::performAction,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = ScreenHorizontalPadding),
        ) {
            when {
                scheduleName.isNullOrBlank() -> NotesEmptyContainer {
                    MpeiEmptyState(
                        title = stringResource(Res.string.notes_no_schedule_title),
                        subtitle = stringResource(Res.string.notes_no_schedule_subtitle),
                        icon = { EmptyNotesIcon() },
                    )
                }
                notes.isEmpty() && searchQuery.isEmpty() -> NotesEmptyContainer {
                    MpeiEmptyState(
                        title = stringResource(Res.string.notes_empty_for_schedule_title, scheduleName),
                        subtitle = stringResource(Res.string.notes_empty_for_schedule_subtitle),
                        icon = { EmptyNotesIcon() },
                    )
                }
                else -> {
                    Spacer(modifier = Modifier.size(ScreenTopPadding))
                    NotesSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                    )
                    when {
                        notes.isEmpty() -> NotesEmptyContainer {
                            MpeiEmptyState(
                                title = stringResource(Res.string.notes_empty_for_schedule_title, scheduleName),
                                subtitle = stringResource(Res.string.notes_empty_for_schedule_subtitle),
                                actionLabel = stringResource(Res.string.notes_action_reset_search),
                                onAction = { searchQuery = "" },
                                icon = { EmptyNotesIcon() },
                            )
                        }
                        filteredNotes.isEmpty() -> NotesEmptyContainer {
                            MpeiEmptyState(
                                title = stringResource(Res.string.notes_search_empty_title),
                                subtitle = stringResource(Res.string.notes_search_empty_subtitle, trimmedQuery),
                                actionLabel = stringResource(Res.string.notes_action_reset_search),
                                onAction = { searchQuery = "" },
                                icon = { EmptySearchIcon() },
                            )
                        }
                        else -> {
                            val upcomingSectionTitle = stringResource(Res.string.notes_section_upcoming)
                            val pastSectionTitle = stringResource(Res.string.notes_section_past)
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    top = SectionSpacing,
                                    bottom = ListBottomPadding,
                                ),
                                verticalArrangement = Arrangement.spacedBy(NoteVerticalPadding),
                            ) {
                                noteSection(
                                    key = "header_actual",
                                    title = upcomingSectionTitle,
                                    count = actualNotes.size,
                                    emphasized = true,
                                    items = actualNotes,
                                    controller = controller,
                                    onEdit = { editing = it },
                                    onDelete = deleteWithUndo,
                                )
                                noteSection(
                                    key = "header_past",
                                    title = pastSectionTitle,
                                    count = pastNotes.size,
                                    emphasized = false,
                                    items = pastNotes,
                                    controller = controller,
                                    onEdit = { editing = it },
                                    onDelete = deleteWithUndo,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.noteSection(
    key: String,
    title: String,
    count: Int,
    emphasized: Boolean,
    items: List<Note>,
    controller: NotesController,
    onEdit: (Note) -> Unit,
    onDelete: (Note) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = key) {
        NotesSectionHeader(
            title = title,
            count = count,
            emphasized = emphasized,
            modifier = if (key == "header_past") Modifier.padding(top = HeaderTopSpacing) else Modifier,
        )
    }
    itemsIndexed(
        items = items,
        key = { index, note -> note.id ?: "${key}_idx_$index" },
    ) { _, note ->
        NoteListItem(
            note = note,
            onClick = { onEdit(note) },
            onToggleCompleted = { controller.toggleCompleted(note) },
            onTogglePinned = { controller.togglePinned(note) },
            onToggleChecklistItem = { itemId -> controller.toggleChecklistItem(note, itemId) },
            onRemoveChecklistItem = { itemId -> controller.removeChecklistItem(note, itemId) },
            onDelete = { onDelete(note) },
        )
    }
}

@Composable
private fun NotesEmptyContainer(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun EmptyNotesIcon() {
    Icon(
        imageVector = MpeiIcons.Note,
        contentDescription = null,
        modifier = Modifier.size(EmptyIconSize),
        tint = MpeixTheme.palette.contentVariant,
    )
}

@Composable
private fun EmptySearchIcon() {
    Icon(
        imageVector = MpeiIcons.Search,
        contentDescription = null,
        modifier = Modifier.size(EmptyIconSize),
        tint = MpeixTheme.palette.contentVariant,
    )
}

@Composable
private fun NotesSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(CardCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = stringResource(Res.string.notes_search_placeholder),
                style = typography.paragraphNormal,
                color = palette.contentDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = MpeiIcons.Search,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(MinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = stringResource(Res.string.notes_cd_clear_search),
                        tint = palette.contentVariant,
                        modifier = Modifier.size(ActionIconSize),
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.content,
            unfocusedTextColor = palette.content,
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            cursorColor = palette.primary,
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = palette.outline,
            focusedLeadingIconColor = palette.primary,
            unfocusedLeadingIconColor = palette.contentVariant,
            focusedTrailingIconColor = palette.contentVariant,
            unfocusedTrailingIconColor = palette.contentVariant,
        ),
    )
}

@Composable
private fun NotesSectionHeader(
    title: String,
    count: Int,
    emphasized: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val badgeBg = if (emphasized) palette.primaryContainer else palette.surfacePlus2
    val badgeFg = if (emphasized) palette.onPrimaryContainer else palette.contentVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Text(
            text = title,
            style = typography.labelNormal,
            color = palette.contentVariant,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(BadgeCornerRadius))
                .background(badgeBg)
                .border(BorderStroke(CardBorderWidth, palette.outline), RoundedCornerShape(BadgeCornerRadius))
                .padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                style = typography.numericSmall,
                color = badgeFg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NoteListItem(
    note: Note,
    onClick: () -> Unit,
    onToggleCompleted: () -> Unit,
    onTogglePinned: () -> Unit,
    onToggleChecklistItem: (Long) -> Unit,
    onRemoveChecklistItem: (Long) -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val completed = note.completed
    val cardColor = if (completed) palette.surfacePlus1 else palette.surface
    val titleColor = if (completed) palette.contentVariant else palette.content
    val bodyColor = if (completed) palette.contentDisabled else palette.contentVariant
    val titleDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
    val completionStateDescription = stringResource(
        if (completed) Res.string.notes_state_completed else Res.string.notes_state_incomplete,
    )
    val completionActionDescription = stringResource(
        if (completed) Res.string.notes_cd_mark_incomplete else Res.string.notes_cd_mark_completed,
    )

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = cardColor,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                IconButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier.size(MinTouchTarget).semantics {
                        role = Role.Checkbox
                        stateDescription = completionStateDescription
                        contentDescription = completionActionDescription
                    },
                ) {
                    NoteCheckboxCircle(checked = completed, size = CheckboxCircleSize, iconSize = CheckIconSize)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = NoteVerticalPadding, bottom = NoteVerticalPadding, end = NoteVerticalPadding),
                    verticalArrangement = Arrangement.spacedBy(NoteContentSpacing),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${compactDayTitle(note.dateTime.date)} · ${formatTime(note.dateTime.time)}",
                            style = typography.numericSmall.copy(fontFeatureSettings = TabularNumFeature),
                            color = bodyColor,
                            maxLines = DateMaxLines,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        NotePinIconButton(isPinned = note.isPinned, onClick = onTogglePinned)
                        IconButton(onClick = onDelete, modifier = Modifier.size(MinTouchTarget)) {
                            Icon(
                                imageVector = MpeiIcons.Delete,
                                contentDescription = stringResource(Res.string.notes_cd_delete),
                                tint = palette.contentVariant,
                                modifier = Modifier.size(ActionIconSize),
                            )
                        }
                    }
                    NoteMetaBadges(isPinned = note.isPinned, checklist = note.checklist)
                    Text(
                        text = note.classesName,
                        style = typography.paragraphNormalAccent,
                        color = titleColor,
                        textDecoration = titleDecoration,
                        maxLines = TitleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (note.content.isNotBlank()) {
                        Text(
                            text = NotesController.preview(note),
                            style = typography.paragraphNormal,
                            color = bodyColor,
                            maxLines = PreviewMaxLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (note.checklist.isNotEmpty()) {
                NoteChecklistInline(
                    items = note.checklist,
                    onToggle = onToggleChecklistItem,
                    onRemove = onRemoveChecklistItem,
                )
            }
        }
    }
}

@Composable
private fun compactDayTitle(date: LocalDate): String = stringResource(
    Res.string.sched_day_title,
    weekdayShortName(date.dayOfWeek),
    date.day,
    stringResource(MonthShortResources.getOrElse(date.month.ordinal) { Res.string.sched_month_short_jan }),
)

@Composable
private fun NotesSnackbar(
    message: String,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val shape = RoundedCornerShape(CardCornerRadius)

    Snackbar(
        modifier = Modifier
            .padding(horizontal = ScreenHorizontalPadding, vertical = SnackbarVerticalPadding)
            .border(BorderStroke(CardBorderWidth, palette.outline), shape),
        shape = shape,
        containerColor = palette.surfacePlus3,
        contentColor = palette.content,
        actionContentColor = palette.primary,
        action = actionLabel?.let { label ->
            {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier.heightIn(min = MinTouchTarget),
                ) {
                    Text(
                        text = label,
                        style = typography.labelBig,
                        color = palette.primary,
                    )
                }
            }
        },
    ) {
        Text(
            text = message,
            style = typography.paragraphNormal,
            color = palette.content,
        )
    }
}

@Composable
private fun EditNoteDialog(
    note: Note,
    onSave: (String, List<NoteChecklistItem>) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    var draftText by remember(note.id, note.content) { mutableStateOf(note.content) }
    var draftChecklist by remember(note.id, note.checklist) { mutableStateOf(note.checklist) }
    val actionPadding = PaddingValues(DialogActionHorizontalPadding, DialogActionVerticalPadding)
    val dialogShape = RoundedCornerShape(DialogCornerRadius)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .imePadding()
            .then(
                if (palette.isOled) Modifier.border(CardBorderWidth, palette.outline, dialogShape) else Modifier,
            ),
        shape = dialogShape,
        containerColor = palette.surface,
        titleContentColor = palette.content,
        textContentColor = palette.content,
        tonalElevation = 0.dp,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(NoteContentSpacing)) {
                Text(
                    text = note.classesName,
                    style = typography.header4,
                    color = palette.content,
                    maxLines = DialogTitleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${dayTitle(note.dateTime.date)} · ${formatTime(note.dateTime.time)}",
                    style = typography.numericSmall.copy(fontFeatureSettings = TabularNumFeature),
                    color = palette.contentVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(EditorSectionSpacing),
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(CardCornerRadius),
                    textStyle = typography.paragraphNormal.copy(color = palette.content),
                    label = {
                        Text(text = stringResource(Res.string.notes_field_label), style = typography.labelNormal)
                    },
                    minLines = EditorMinLines,
                    maxLines = EditorMaxLines,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.content,
                        unfocusedTextColor = palette.content,
                        focusedContainerColor = palette.surfacePlus1,
                        unfocusedContainerColor = palette.surfacePlus1,
                        cursorColor = palette.primary,
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.outline,
                        focusedLabelColor = palette.primary,
                        unfocusedLabelColor = palette.contentVariant,
                    ),
                )
                NoteChecklistEditor(
                    items = draftChecklist,
                    onItemsChange = { draftChecklist = it },
                )
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DialogActionSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDelete,
                    contentPadding = actionPadding,
                    modifier = Modifier.heightIn(min = MinTouchTarget),
                ) {
                    Text(stringResource(Res.string.notes_action_delete), style = typography.labelBig, color = palette.error, maxLines = 1)
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(
                    onClick = onDismiss,
                    contentPadding = actionPadding,
                    modifier = Modifier.heightIn(min = MinTouchTarget),
                ) {
                    Text(stringResource(Res.string.notes_action_cancel), style = typography.labelBig, color = palette.contentVariant, maxLines = 1)
                }
                TextButton(
                    onClick = { onSave(draftText, draftChecklist) },
                    contentPadding = actionPadding,
                    modifier = Modifier.heightIn(min = MinTouchTarget),
                ) {
                    Text(stringResource(Res.string.notes_action_save), style = typography.labelBig, color = palette.primary, maxLines = 1)
                }
            }
        },
    )
}
