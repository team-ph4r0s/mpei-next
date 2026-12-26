package kekmech.ru.shared.favorites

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.FavoriteSchedules
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.fav_action_cancel
import kekmech.ru.res_strings_cmp.fav_action_delete
import kekmech.ru.res_strings_cmp.fav_action_edit_description
import kekmech.ru.res_strings_cmp.fav_action_move_down
import kekmech.ru.res_strings_cmp.fav_action_move_up
import kekmech.ru.res_strings_cmp.fav_action_save
import kekmech.ru.res_strings_cmp.fav_active_badge
import kekmech.ru.res_strings_cmp.fav_add_schedule
import kekmech.ru.res_strings_cmp.fav_edit_description_label
import kekmech.ru.res_strings_cmp.fav_edit_description_placeholder
import kekmech.ru.res_strings_cmp.fav_edit_description_supporting
import kekmech.ru.res_strings_cmp.fav_edit_dialog_title
import kekmech.ru.res_strings_cmp.fav_empty_subtitle
import kekmech.ru.res_strings_cmp.fav_empty_title
import kekmech.ru.res_strings_cmp.fav_removed_snackbar
import kekmech.ru.res_strings_cmp.fav_screen_title
import kekmech.ru.res_strings_cmp.fav_type_group
import kekmech.ru.res_strings_cmp.fav_type_person
import kekmech.ru.res_strings_cmp.fav_undo
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val ListVerticalPadding = 12.dp
private val CardSpacing = 12.dp
private val CardCornerRadius = 12.dp
private val DialogCornerRadius = 16.dp
private val CardBorderWidth = 1.dp
private val CardContentPadding = 14.dp
private val BadgeCornerRadius = 8.dp
private val BadgeSize = 36.dp
private val BadgeIconSize = 20.dp
private val ActiveBadgeCornerRadius = 6.dp
private val EmptyIconSize = 32.dp
private val ActionButtonSize = 48.dp
private val ActionIconSize = 20.dp
private val FooterVerticalPadding = 12.dp
private val SnackbarCornerRadius = 10.dp
private const val ActiveBorderAlpha = 0.5f
private const val FlipRotationDegrees = 180f
private const val MaxDescriptionLength = 120

@Immutable
private data class FavoriteItem(
    val schedule: SelectedSchedule,
    val description: String,
)

/**
 * Full management screen for favorite schedules: select, reorder, edit optional descriptions,
 * delete with Snackbar Undo, or navigate to add a new schedule.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun FavoritesScreen(
    favorites: FavoriteSchedules,
    selected: SelectedSchedule?,
    onSelect: (SelectedSchedule) -> Unit,
    onAddSchedule: () -> Unit,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var items by remember(favorites) { mutableStateOf(loadItems(favorites)) }
    var editingItem by remember { mutableStateOf<FavoriteItem?>(null) }

    editingItem?.let { target ->
        EditDescriptionDialog(
            item = target,
            onSave = { newDescription ->
                favorites.updateDescription(target.schedule, newDescription)
                items = loadItems(favorites)
                editingItem = null
            },
            onDismiss = { editingItem = null },
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = stringResource(Res.string.fav_screen_title),
                navigationIcon = { BackIconButton(onBack) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                showDivider = true,
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                FavoritesSnackbar(data = data)
            }
        },
        bottomBar = {
            if (items.isNotEmpty()) {
                AddScheduleFooter(onAddSchedule = onAddSchedule)
            }
        },
    ) { innerPadding ->
        if (items.isEmpty()) {
            EmptyFavoritesContent(
                onAddSchedule = onAddSchedule,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    horizontal = ScreenHorizontalPadding,
                    vertical = ListVerticalPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(CardSpacing),
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> scheduleKey(item.schedule) },
                ) { index, item ->
                    val removedMessage = stringResource(Res.string.fav_removed_snackbar, item.schedule.name)
                    val undoLabel = stringResource(Res.string.fav_undo)
                    FavoriteScheduleCard(
                        item = item,
                        isActive = selected != null && sameSchedule(item.schedule, selected),
                        canMoveUp = index > 0,
                        canMoveDown = index < items.lastIndex,
                        onSelect = { onSelect(item.schedule) },
                        onMoveUp = {
                            favorites.moveUp(item.schedule)
                            items = loadItems(favorites)
                        },
                        onMoveDown = {
                            favorites.moveDown(item.schedule)
                            items = loadItems(favorites)
                        },
                        onEditDescription = { editingItem = item },
                        onDelete = {
                            val removedIndex = index
                            val removedDescription = item.description
                            favorites.remove(item.schedule)
                            items = loadItems(favorites)
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val result = snackbarHostState.showSnackbar(
                                    message = removedMessage,
                                    actionLabel = undoLabel,
                                    duration = SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    favorites.restore(
                                        schedule = item.schedule,
                                        index = removedIndex,
                                        description = removedDescription,
                                    )
                                    items = loadItems(favorites)
                                }
                            }
                        },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFavoritesContent(
    onAddSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = ScreenHorizontalPadding),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MpeiEmptyState(
            title = stringResource(Res.string.fav_empty_title),
            subtitle = stringResource(Res.string.fav_empty_subtitle),
            icon = {
                Icon(
                    imageVector = MpeiIcons.Bookmark,
                    contentDescription = null,
                    tint = MpeixTheme.palette.contentVariant,
                    modifier = Modifier.size(EmptyIconSize),
                )
            },
        )
        MpeiPrimaryButton(
            text = stringResource(Res.string.fav_add_schedule),
            onClick = onAddSchedule,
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
private fun AddScheduleFooter(
    onAddSchedule: () -> Unit,
) {
    val palette = MpeixTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.background),
    ) {
        HorizontalDivider(thickness = CardBorderWidth, color = palette.outline)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenHorizontalPadding, vertical = FooterVerticalPadding),
        ) {
            MpeiPrimaryButton(
                text = stringResource(Res.string.fav_add_schedule),
                onClick = onAddSchedule,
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
}

@Suppress("LongParameterList")
@Composable
private fun FavoriteScheduleCard(
    item: FavoriteItem,
    isActive: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onSelect: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEditDescription: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val borderColor = if (isActive) palette.primary.copy(alpha = ActiveBorderAlpha) else palette.outline
    val typeIcon = when (item.schedule.type) {
        ScheduleType.GROUP -> MpeiIcons.Group
        ScheduleType.PERSON -> MpeiIcons.Person
    }
    val typeLabel = when (item.schedule.type) {
        ScheduleType.GROUP -> stringResource(Res.string.fav_type_group)
        ScheduleType.PERSON -> stringResource(Res.string.fav_type_person)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = onSelect,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { role = Role.Button },
                color = palette.surface,
                contentColor = palette.content,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CardContentPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(BadgeSize)
                            .clip(RoundedCornerShape(BadgeCornerRadius))
                            .background(
                                if (isActive) palette.primaryContainer else palette.surfacePlus2,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = typeIcon,
                            contentDescription = typeLabel,
                            tint = if (isActive) palette.onPrimaryContainer else palette.contentVariant,
                            modifier = Modifier.size(BadgeIconSize),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = item.schedule.name,
                                style = MpeixTheme.typography.paragraphBigAccent,
                                color = palette.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isActive) {
                                ActiveBadge()
                            }
                        }
                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MpeixTheme.typography.labelNormal,
                                color = palette.contentVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = typeLabel,
                                style = MpeixTheme.typography.labelNormal,
                                color = palette.contentVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = CardBorderWidth, color = palette.outline)
            FavoriteCardActions(
                canMoveUp = canMoveUp,
                canMoveDown = canMoveDown,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onEditDescription = onEditDescription,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun ActiveBadge() {
    val palette = MpeixTheme.palette
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ActiveBadgeCornerRadius))
            .background(palette.primaryContainer)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = stringResource(Res.string.fav_active_badge),
            style = MpeixTheme.typography.labelNormal,
            color = palette.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

@Composable
private fun FavoriteCardActions(
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEditDescription: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.size(ActionButtonSize),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronDown,
                contentDescription = stringResource(Res.string.fav_action_move_up),
                tint = if (canMoveUp) palette.contentVariant else palette.contentDisabled,
                modifier = Modifier
                    .size(ActionIconSize)
                    .rotate(FlipRotationDegrees),
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.size(ActionButtonSize),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronDown,
                contentDescription = stringResource(Res.string.fav_action_move_down),
                tint = if (canMoveDown) palette.contentVariant else palette.contentDisabled,
                modifier = Modifier.size(ActionIconSize),
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        IconButton(
            onClick = onEditDescription,
            modifier = Modifier.size(ActionButtonSize),
        ) {
            Icon(
                imageVector = MpeiIcons.Edit,
                contentDescription = stringResource(Res.string.fav_action_edit_description),
                tint = palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(ActionButtonSize),
        ) {
            Icon(
                imageVector = MpeiIcons.Delete,
                contentDescription = stringResource(Res.string.fav_action_delete),
                tint = palette.error,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun EditDescriptionDialog(
    item: FavoriteItem,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val dialogShape = RoundedCornerShape(DialogCornerRadius)
    var draft by remember(item) { mutableStateOf(item.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .imePadding()
            .then(
                if (palette.isOled) {
                    Modifier.border(CardBorderWidth, palette.outline, dialogShape)
                } else {
                    Modifier
                },
            ),
        shape = dialogShape,
        containerColor = palette.surface,
        titleContentColor = palette.content,
        textContentColor = palette.content,
        tonalElevation = 0.dp,
        title = {
            Text(
                text = stringResource(Res.string.fav_edit_dialog_title),
                style = MpeixTheme.typography.header4,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = item.schedule.name,
                    style = MpeixTheme.typography.labelBig,
                    color = palette.contentVariant,
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { value ->
                        if (value.length <= MaxDescriptionLength) {
                            draft = value
                        }
                    },
                    label = { Text(stringResource(Res.string.fav_edit_description_label)) },
                    placeholder = { Text(stringResource(Res.string.fav_edit_description_placeholder)) },
                    supportingText = { Text(stringResource(Res.string.fav_edit_description_supporting)) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.outline,
                        focusedLabelColor = palette.primary,
                        unfocusedLabelColor = palette.contentVariant,
                        focusedTextColor = palette.content,
                        unfocusedTextColor = palette.content,
                        cursorColor = palette.primary,
                    ),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) {
                Text(
                    text = stringResource(Res.string.fav_action_save),
                    style = MpeixTheme.typography.labelBig,
                    color = palette.primary,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.fav_action_cancel),
                    style = MpeixTheme.typography.labelBig,
                    color = palette.contentVariant,
                )
            }
        },
    )
}

@Composable
private fun FavoritesSnackbar(data: SnackbarData) {
    val palette = MpeixTheme.palette
    val shape = RoundedCornerShape(SnackbarCornerRadius)
    Snackbar(
        snackbarData = data,
        modifier = Modifier.border(BorderStroke(CardBorderWidth, palette.outline), shape),
        shape = shape,
        containerColor = palette.surfacePlus2,
        contentColor = palette.content,
        actionColor = palette.primary,
    )
}

private fun loadItems(favorites: FavoriteSchedules): List<FavoriteItem> =
    favorites.list().map { schedule ->
        FavoriteItem(
            schedule = schedule,
            description = favorites.descriptionOf(schedule),
        )
    }

private fun scheduleKey(schedule: SelectedSchedule): String =
    "${schedule.type.name}:${schedule.name.trim().lowercase()}"

private fun sameSchedule(first: SelectedSchedule, second: SelectedSchedule): Boolean =
    first.type == second.type && first.name.trim().equals(second.name.trim(), ignoreCase = true)
