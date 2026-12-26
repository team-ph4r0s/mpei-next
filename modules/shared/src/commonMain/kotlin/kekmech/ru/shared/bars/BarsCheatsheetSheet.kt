@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.BarsCheatsheetItem
import kekmech.ru.feature_bars_shared.BarsEmployeeCheatsheet
import kekmech.ru.lib_bars_parser.BarsRole
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bport_cs_clear_search_cd
import kekmech.ru.res_strings_cmp.bport_cs_close_cd
import kekmech.ru.res_strings_cmp.bport_cs_collapse_action
import kekmech.ru.res_strings_cmp.bport_cs_empty_title
import kekmech.ru.res_strings_cmp.bport_cs_expand_action
import kekmech.ru.res_strings_cmp.bport_cs_role_all
import kekmech.ru.res_strings_cmp.bport_cs_role_curator
import kekmech.ru.res_strings_cmp.bport_cs_role_department_head
import kekmech.ru.res_strings_cmp.bport_cs_role_gek
import kekmech.ru.res_strings_cmp.bport_cs_role_teacher
import kekmech.ru.res_strings_cmp.bport_cs_search_placeholder
import kekmech.ru.res_strings_cmp.bport_cs_state_collapsed
import kekmech.ru.res_strings_cmp.bport_cs_state_expanded
import kekmech.ru.res_strings_cmp.bport_cs_subtitle
import kekmech.ru.res_strings_cmp.bport_cs_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val SheetCornerRadius = 20.dp
private val CardCornerRadius = 12.dp
private val InputCornerRadius = 12.dp
private val ChipCornerRadius = 8.dp
private val PillCornerRadius = 6.dp
private val BorderWidth = 1.dp
private val HorizontalPadding = 16.dp
private val HeaderBottomPadding = 10.dp
private val HeaderEndPadding = 4.dp
private val HeaderTextTopPadding = 4.dp
private val HeaderSpacing = 4.dp
private val ControlsSpacing = 10.dp
private val ChipSpacing = 8.dp
private val ListVerticalPadding = 12.dp
private val ListItemSpacing = 10.dp
private val CardHorizontalPadding = 14.dp
private val CardVerticalPadding = 12.dp
private val CardInnerSpacing = 6.dp
private val CardHeaderSpacing = 10.dp
private val PillHorizontalPadding = 8.dp
private val PillVerticalPadding = 2.dp
private val StepsSpacing = 8.dp
private val StepRowSpacing = 8.dp
private val StepNumberMinWidth = 20.dp
private val EmptyVerticalPadding = 28.dp
private val EmptyHorizontalPadding = 16.dp
private val EmptySpacing = 8.dp
private val EmptyIconSize = 28.dp
private val ActionIconSize = 20.dp
private val ChevronSize = 20.dp
private val MinTouchTarget = 48.dp

private const val TABULAR_NUMERALS = "tnum"
private const val EXPAND_DURATION_MS = 180
private const val CHEVRON_ROTATION_COLLAPSED = 0f
private const val CHEVRON_ROTATION_EXPANDED = 180f
private const val SUMMARY_COLLAPSED_MAX_LINES = 2
private const val EMPTY_STATE_KEY = "empty_cheatsheet"

@Immutable
private data class RoleChipOption(
    val key: String,
    val labelRes: StringResource,
    val role: BarsRole?,
)

private val CheatsheetRoleOptions: List<RoleChipOption> = listOf(
    RoleChipOption(key = "all", labelRes = Res.string.bport_cs_role_all, role = null),
    RoleChipOption(key = "teacher", labelRes = Res.string.bport_cs_role_teacher, role = BarsRole.TEACHER),
    RoleChipOption(key = "curator", labelRes = Res.string.bport_cs_role_curator, role = BarsRole.CURATOR),
    RoleChipOption(
        key = "department_head",
        labelRes = Res.string.bport_cs_role_department_head,
        role = BarsRole.DEPARTMENT_HEAD,
    ),
    RoleChipOption(key = "gek", labelRes = Res.string.bport_cs_role_gek, role = BarsRole.GEK),
)

/**
 * Offline modal bottom sheet with searchable, role-filterable step-by-step instructions
 * for BARS employee roles.
 *
 * Defaults the active filter chip to [initialRole] when it represents a staff role,
 * or shows all entries when [initialRole] is `null` or [BarsRole.STUDENT].
 */
@Composable
public fun BarsCheatsheetSheet(
    initialRole: BarsRole?,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultRole = remember(initialRole) { resolveDefaultRole(initialRole) }
    var selectedRole by remember(defaultRole) { mutableStateOf(defaultRole) }
    var query by remember { mutableStateOf("") }
    var expandedIds by remember { mutableStateOf(emptySet<String>()) }

    val items = remember(query, selectedRole) {
        if (query.isBlank()) {
            BarsEmployeeCheatsheet.forRole(selectedRole)
        } else {
            BarsEmployeeCheatsheet.search(query = query, role = selectedRole)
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
        CheatsheetSheetContent(
            query = query,
            selectedRole = selectedRole,
            items = items,
            expandedIds = expandedIds,
            onQueryChange = { query = it },
            onSelectRole = { selectedRole = it },
            onToggleItem = { id -> expandedIds = toggleExpandedId(expandedIds, id) },
            onDismiss = onDismiss,
        )
    }
}

private fun resolveDefaultRole(initialRole: BarsRole?): BarsRole? =
    if (initialRole != null && initialRole != BarsRole.STUDENT) initialRole else null

private fun toggleExpandedId(expandedIds: Set<String>, id: String): Set<String> =
    if (id in expandedIds) expandedIds - id else expandedIds + id

@Composable
private fun CheatsheetSheetContent(
    query: String,
    selectedRole: BarsRole?,
    items: List<BarsCheatsheetItem>,
    expandedIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSelectRole: (BarsRole?) -> Unit,
    onToggleItem: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        CheatsheetSheetHeader(onDismiss = onDismiss)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ControlsSpacing),
        ) {
            CheatsheetSearchField(
                query = query,
                onQueryChange = onQueryChange,
                modifier = Modifier.padding(horizontal = HorizontalPadding),
            )
            CheatsheetRoleChips(
                selectedRole = selectedRole,
                onSelectRole = onSelectRole,
            )
        }
        HorizontalDivider(
            thickness = BorderWidth,
            color = palette.outline,
            modifier = Modifier.padding(top = ControlsSpacing),
        )
        CheatsheetList(
            items = items,
            expandedIds = expandedIds,
            onToggleItem = onToggleItem,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
        )
    }
}

@Composable
private fun CheatsheetSheetHeader(
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = HorizontalPadding,
                end = HeaderEndPadding,
                bottom = HeaderBottomPadding,
            ),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = HeaderTextTopPadding),
            verticalArrangement = Arrangement.spacedBy(HeaderSpacing),
        ) {
            Text(
                text = stringResource(Res.string.bport_cs_title),
                style = typography.header4,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(Res.string.bport_cs_subtitle),
                style = typography.labelNormal,
                color = palette.contentVariant,
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Close,
                contentDescription = stringResource(Res.string.bport_cs_close_cd),
                tint = palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun CheatsheetSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(InputCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = stringResource(Res.string.bport_cs_search_placeholder),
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
        trailingIcon = if (query.isNotBlank()) {
            { ClearSearchButton(onClear = { onQueryChange("") }) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = cheatsheetTextFieldColors(),
    )
}

@Composable
private fun ClearSearchButton(onClear: () -> Unit) {
    IconButton(
        onClick = onClear,
        modifier = Modifier.size(MinTouchTarget),
    ) {
        Icon(
            imageVector = MpeiIcons.Close,
            contentDescription = stringResource(Res.string.bport_cs_clear_search_cd),
            tint = MpeixTheme.palette.contentVariant,
            modifier = Modifier.size(ActionIconSize),
        )
    }
}

@Composable
private fun CheatsheetRoleChips(
    selectedRole: BarsRole?,
    onSelectRole: (BarsRole?) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    LazyRow(
        contentPadding = PaddingValues(horizontal = HorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = CheatsheetRoleOptions,
            key = { option -> option.key },
        ) { option ->
            val selected = option.role == selectedRole
            FilterChip(
                selected = selected,
                onClick = { onSelectRole(option.role) },
                label = {
                    Text(
                        text = stringResource(option.labelRes),
                        style = typography.labelBig,
                        maxLines = 1,
                    )
                },
                shape = RoundedCornerShape(ChipCornerRadius),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = palette.outline,
                    selectedBorderColor = palette.primaryContainer,
                    borderWidth = BorderWidth,
                    selectedBorderWidth = BorderWidth,
                ),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.surface,
                    labelColor = palette.contentVariant,
                    selectedContainerColor = palette.primaryContainer,
                    selectedLabelColor = palette.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun CheatsheetList(
    items: List<BarsCheatsheetItem>,
    expandedIds: Set<String>,
    onToggleItem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            horizontal = HorizontalPadding,
            vertical = ListVerticalPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemSpacing),
    ) {
        if (items.isEmpty()) {
            item(key = EMPTY_STATE_KEY) {
                CheatsheetEmptyState()
            }
        } else {
            items(
                items = items,
                key = { item -> item.id },
            ) { item ->
                CheatsheetAccordionCard(
                    item = item,
                    expanded = item.id in expandedIds,
                    onToggle = { onToggleItem(item.id) },
                )
            }
        }
    }
}

@Composable
private fun CheatsheetAccordionCard(
    item: BarsCheatsheetItem,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val palette = MpeixTheme.palette

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        border = BorderStroke(BorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(durationMillis = EXPAND_DURATION_MS)),
        ) {
            CheatsheetCardHeader(
                item = item,
                expanded = expanded,
                onToggle = onToggle,
            )
            if (expanded && item.steps.isNotEmpty()) {
                HorizontalDivider(
                    thickness = BorderWidth,
                    color = palette.outline,
                )
                CheatsheetStepsBody(steps = item.steps)
            }
        }
    }
}

@Composable
private fun CheatsheetCardHeader(
    item: BarsCheatsheetItem,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val clickLabel = if (expanded) {
        stringResource(Res.string.bport_cs_collapse_action)
    } else {
        stringResource(Res.string.bport_cs_expand_action)
    }
    val expandedStateDesc = if (expanded) {
        stringResource(Res.string.bport_cs_state_expanded)
    } else {
        stringResource(Res.string.bport_cs_state_collapsed)
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) CHEVRON_ROTATION_EXPANDED else CHEVRON_ROTATION_COLLAPSED,
        animationSpec = tween(durationMillis = EXPAND_DURATION_MS),
        label = "cheatsheetChevronRotation",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clickable(
                role = Role.Button,
                onClickLabel = clickLabel,
                onClick = onToggle,
            )
            .semantics {
                stateDescription = expandedStateDesc
            }
            .padding(horizontal = CardHorizontalPadding, vertical = CardVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(CardHeaderSpacing),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        ) {
            SectionLabelPill(section = item.section)
            Text(
                text = item.title,
                style = typography.paragraphNormalAccent,
                color = palette.content,
            )
            Text(
                text = item.summary,
                style = typography.labelNormal,
                color = palette.contentVariant,
                maxLines = if (expanded) Int.MAX_VALUE else SUMMARY_COLLAPSED_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = MpeiIcons.ChevronDown,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier
                .size(ChevronSize)
                .rotate(chevronRotation),
        )
    }
}

@Composable
private fun SectionLabelPill(section: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        shape = RoundedCornerShape(PillCornerRadius),
        color = palette.surfacePlus1,
        contentColor = palette.contentVariant,
        border = BorderStroke(BorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Text(
            text = section,
            style = typography.labelNormal,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = PillHorizontalPadding,
                vertical = PillVerticalPadding,
            ),
        )
    }
}

@Composable
private fun CheatsheetStepsBody(steps: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CardHorizontalPadding, vertical = CardVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(StepsSpacing),
    ) {
        steps.forEachIndexed { index, step ->
            CheatsheetStepRow(
                number = index + 1,
                text = step,
            )
        }
    }
}

@Composable
private fun CheatsheetStepRow(
    number: Int,
    text: String,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val numberStyle = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(StepRowSpacing),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "$number.",
            style = numberStyle,
            color = palette.primary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.widthIn(min = StepNumberMinWidth),
        )
        Text(
            text = text,
            style = typography.paragraphNormal,
            color = palette.content,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CheatsheetEmptyState() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surfacePlus1,
        contentColor = palette.content,
        border = BorderStroke(BorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = EmptyHorizontalPadding,
                    vertical = EmptyVerticalPadding,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EmptySpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.Search,
                contentDescription = null,
                tint = palette.contentDisabled,
                modifier = Modifier.size(EmptyIconSize),
            )
            Text(
                text = stringResource(Res.string.bport_cs_empty_title),
                style = typography.paragraphNormalAccent,
                color = palette.content,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun cheatsheetTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MpeixTheme.palette.content,
    unfocusedTextColor = MpeixTheme.palette.content,
    focusedContainerColor = MpeixTheme.palette.surfacePlus1,
    unfocusedContainerColor = MpeixTheme.palette.surfacePlus1,
    cursorColor = MpeixTheme.palette.primary,
    focusedBorderColor = MpeixTheme.palette.primary,
    unfocusedBorderColor = MpeixTheme.palette.outline,
    focusedLeadingIconColor = MpeixTheme.palette.primary,
    unfocusedLeadingIconColor = MpeixTheme.palette.contentVariant,
    focusedTrailingIconColor = MpeixTheme.palette.contentVariant,
    unfocusedTrailingIconColor = MpeixTheme.palette.contentVariant,
)
