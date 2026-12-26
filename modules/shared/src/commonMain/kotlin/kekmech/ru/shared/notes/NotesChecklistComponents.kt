package kekmech.ru.shared.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_notes_shared.NoteChecklistItem
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.notes_checklist_add
import kekmech.ru.res_strings_cmp.notes_checklist_add_hint
import kekmech.ru.res_strings_cmp.notes_checklist_progress
import kekmech.ru.res_strings_cmp.notes_checklist_remove_cd
import kekmech.ru.res_strings_cmp.notes_checklist_title
import kekmech.ru.res_strings_cmp.notes_pin
import kekmech.ru.res_strings_cmp.notes_pinned_badge
import kekmech.ru.res_strings_cmp.notes_unpin
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val BadgeBorderWidth = 1.dp
private val BadgeCornerRadius = 8.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 2.dp
private val BadgeIconSize = 12.dp
private val BadgeContentSpacing = 4.dp
private val MetaBadgeSpacing = 6.dp
private val PinIconSize = 20.dp
private val ChecklistRowMinHeight = 48.dp
private val ChecklistRowHorizontalPadding = 8.dp
private val ChecklistRowSpacing = 8.dp
private val ChecklistCheckboxSize = 20.dp
private val ChecklistCheckboxBorderWidth = 1.5.dp
private val ChecklistCheckIconSize = 12.dp
private val ChecklistActionIconSize = 18.dp
private val ChecklistMinTouchTarget = 48.dp
private val EditorSpacing = 8.dp
private val EditorFieldCornerRadius = 12.dp
private val EditorItemCornerRadius = 10.dp
private val EditorItemHorizontalPadding = 4.dp
private const val ChecklistTextMaxLines = 3
private const val TabularNumFeature = "tnum"

@Composable
internal fun NoteCheckboxCircle(
    checked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = ChecklistCheckboxSize,
    iconSize: Dp = ChecklistCheckIconSize,
) {
    val palette = MpeixTheme.palette
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (checked) palette.primary else palette.surface)
            .border(
                width = ChecklistCheckboxBorderWidth,
                color = if (checked) palette.primary else palette.contentVariant,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                imageVector = MpeiIcons.Check,
                contentDescription = null,
                tint = palette.contentAccent,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
internal fun NotePinIconButton(
    isPinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val description = stringResource(if (isPinned) Res.string.notes_unpin else Res.string.notes_pin)

    IconButton(
        onClick = onClick,
        modifier = modifier.size(ChecklistMinTouchTarget),
    ) {
        Icon(
            imageVector = MpeiIcons.Bookmark,
            contentDescription = description,
            tint = if (isPinned) palette.primary else palette.contentVariant,
            modifier = Modifier.size(PinIconSize),
        )
    }
}

@Composable
internal fun NoteMetaBadges(
    isPinned: Boolean,
    checklist: List<NoteChecklistItem>,
    modifier: Modifier = Modifier,
) {
    if (!isPinned && checklist.isEmpty()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MetaBadgeSpacing),
    ) {
        if (isPinned) NotePinnedBadge()
        if (checklist.isNotEmpty()) {
            NoteChecklistProgressBadge(
                done = checklist.count { it.checked },
                total = checklist.size,
            )
        }
    }
}

@Composable
internal fun NotePinnedBadge(modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val shape = RoundedCornerShape(BadgeCornerRadius)

    Row(
        modifier = modifier
            .clip(shape)
            .background(palette.primaryContainer)
            .border(BorderStroke(BadgeBorderWidth, palette.outline), shape)
            .padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BadgeContentSpacing),
    ) {
        Icon(
            imageVector = MpeiIcons.Bookmark,
            contentDescription = null,
            tint = palette.onPrimaryContainer,
            modifier = Modifier.size(BadgeIconSize),
        )
        Text(
            text = stringResource(Res.string.notes_pinned_badge),
            style = typography.labelMini,
            color = palette.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

@Composable
internal fun NoteChecklistProgressBadge(
    done: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val shape = RoundedCornerShape(BadgeCornerRadius)
    val allDone = total > 0 && done >= total
    val bgColor = if (allDone) palette.primaryContainer else palette.surfacePlus2
    val fgColor = if (allDone) palette.onPrimaryContainer else palette.contentVariant

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(BadgeBorderWidth, palette.outline), shape)
            .padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.notes_checklist_progress, done, total),
            style = typography.labelMini.copy(fontFeatureSettings = TabularNumFeature),
            color = fgColor,
            maxLines = 1,
        )
    }
}

@Composable
internal fun NoteChecklistInline(
    items: List<NoteChecklistItem>,
    onToggle: (Long) -> Unit,
    onRemove: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val palette = MpeixTheme.palette

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = BadgeBorderWidth,
            color = palette.outline,
        )
        items.forEach { item ->
            NoteChecklistInlineRow(
                item = item,
                onToggle = { onToggle(item.id) },
                onRemove = onRemove?.let { remove -> { remove(item.id) } },
            )
        }
    }
}

@Composable
private fun NoteChecklistInlineRow(
    item: NoteChecklistItem,
    onToggle: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val textColor = if (item.checked) palette.contentDisabled else palette.content
    val textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ChecklistRowMinHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = ChecklistRowMinHeight)
                .semantics { role = Role.Checkbox }
                .clickable(onClick = onToggle)
                .padding(horizontal = ChecklistRowHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChecklistRowSpacing),
        ) {
            NoteCheckboxCircle(checked = item.checked)
            Text(
                text = item.text,
                style = typography.paragraphNormal,
                color = textColor,
                textDecoration = textDecoration,
                maxLines = ChecklistTextMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(ChecklistMinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Close,
                    contentDescription = stringResource(Res.string.notes_checklist_remove_cd),
                    tint = palette.contentVariant,
                    modifier = Modifier.size(ChecklistActionIconSize),
                )
            }
        }
    }
}

@Composable
internal fun NoteChecklistEditor(
    items: List<NoteChecklistItem>,
    onItemsChange: (List<NoteChecklistItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    var draftItemText by remember { mutableStateOf("") }
    var nextId by remember {
        mutableStateOf((items.maxOfOrNull { it.id } ?: 0L) + 1L)
    }

    val addItem: () -> Unit = {
        val trimmed = draftItemText.trim()
        if (trimmed.isNotEmpty()) {
            val id = maxOf(nextId, (items.maxOfOrNull { it.id } ?: 0L) + 1L)
            nextId = id + 1L
            onItemsChange(items + NoteChecklistItem(id = id, text = trimmed, checked = false))
            draftItemText = ""
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EditorSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EditorSpacing),
        ) {
            Text(
                text = stringResource(Res.string.notes_checklist_title),
                style = typography.labelNormal,
                color = palette.contentVariant,
            )
            if (items.isNotEmpty()) {
                NoteChecklistProgressBadge(
                    done = items.count { it.checked },
                    total = items.size,
                )
            }
        }
        AddChecklistItemRow(
            value = draftItemText,
            onValueChange = { draftItemText = it },
            onAdd = addItem,
        )
        items.forEach { item ->
            EditableChecklistItemRow(
                item = item,
                onToggle = {
                    onItemsChange(
                        items.map { existing ->
                            if (existing.id == item.id) existing.copy(checked = !existing.checked) else existing
                        },
                    )
                },
                onTextChange = { updated ->
                    onItemsChange(
                        items.map { existing ->
                            if (existing.id == item.id) existing.copy(text = updated) else existing
                        },
                    )
                },
                onRemove = {
                    onItemsChange(items.filterNot { it.id == item.id })
                },
            )
        }
    }
}

@Composable
private fun AddChecklistItemRow(
    value: String,
    onValueChange: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val canAdd = value.isNotBlank()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EditorSpacing),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            shape = RoundedCornerShape(EditorFieldCornerRadius),
            textStyle = typography.paragraphNormal.copy(color = palette.content),
            placeholder = {
                Text(
                    text = stringResource(Res.string.notes_checklist_add_hint),
                    style = typography.paragraphNormal,
                    color = palette.contentDisabled,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.content,
                unfocusedTextColor = palette.content,
                focusedContainerColor = palette.surfacePlus1,
                unfocusedContainerColor = palette.surfacePlus1,
                cursorColor = palette.primary,
                focusedBorderColor = palette.primary,
                unfocusedBorderColor = palette.outline,
            ),
        )
        IconButton(
            onClick = onAdd,
            enabled = canAdd,
            modifier = Modifier
                .size(ChecklistMinTouchTarget)
                .clip(RoundedCornerShape(EditorFieldCornerRadius))
                .background(if (canAdd) palette.primaryContainer else palette.surfacePlus1)
                .border(
                    BorderStroke(BadgeBorderWidth, palette.outline),
                    RoundedCornerShape(EditorFieldCornerRadius),
                ),
        ) {
            Icon(
                imageVector = MpeiIcons.Add,
                contentDescription = stringResource(Res.string.notes_checklist_add),
                tint = if (canAdd) palette.onPrimaryContainer else palette.contentDisabled,
                modifier = Modifier.size(ChecklistActionIconSize),
            )
        }
    }
}

@Composable
private fun EditableChecklistItemRow(
    item: NoteChecklistItem,
    onToggle: () -> Unit,
    onTextChange: (String) -> Unit,
    onRemove: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val shape = RoundedCornerShape(EditorItemCornerRadius)
    val textColor = if (item.checked) palette.contentDisabled else palette.content
    val textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ChecklistRowMinHeight)
            .clip(shape)
            .background(palette.surfacePlus1)
            .border(BorderStroke(BadgeBorderWidth, palette.outline), shape)
            .padding(horizontal = EditorItemHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggle,
            modifier = Modifier
                .size(ChecklistMinTouchTarget)
                .semantics { role = Role.Checkbox },
        ) {
            NoteCheckboxCircle(checked = item.checked)
        }
        BasicTextField(
            value = item.text,
            onValueChange = onTextChange,
            modifier = Modifier.weight(1f),
            textStyle = typography.paragraphNormal.copy(
                color = textColor,
                textDecoration = textDecoration,
            ),
            cursorBrush = SolidColor(palette.primary),
            maxLines = ChecklistTextMaxLines,
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(ChecklistMinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Close,
                contentDescription = stringResource(Res.string.notes_checklist_remove_cd),
                tint = palette.contentVariant,
                modifier = Modifier.size(ChecklistActionIconSize),
            )
        }
    }
}
