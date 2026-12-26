package kekmech.ru.shared.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_map_shared.MapMarker
import kekmech.ru.feature_map_shared.MarkerType
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SearchResult
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.search_action_retry
import kekmech.ru.res_strings_cmp.search_category_campus
import kekmech.ru.res_strings_cmp.search_category_groups
import kekmech.ru.res_strings_cmp.search_category_notes
import kekmech.ru.res_strings_cmp.search_category_teachers
import kekmech.ru.res_strings_cmp.search_inline_error_title
import kekmech.ru.res_strings_cmp.search_marker_building
import kekmech.ru.res_strings_cmp.search_marker_food
import kekmech.ru.res_strings_cmp.search_marker_hostel
import kekmech.ru.res_strings_cmp.search_marker_structure
import kekmech.ru.res_strings_cmp.search_result_group
import kekmech.ru.res_strings_cmp.search_result_note
import kekmech.ru.res_strings_cmp.search_result_teacher
import kekmech.ru.res_strings_cmp.search_select_schedule_cd
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ListBottomPadding = 24.dp
private val SectionTopPadding = 6.dp
private val CardContentPadding = 12.dp
private val CardInnerSpacing = 12.dp
private val BadgeSize = 36.dp
private val BadgeCornerRadius = 8.dp
private val BadgeIconSize = 20.dp
private val CountBadgeCornerRadius = 8.dp
private val CountBadgeHorizontalPadding = 8.dp
private val CountBadgeVerticalPadding = 2.dp
private val HeaderSpacing = 8.dp
private const val InlineSkeletonCount = 2
private const val NotePreviewMaxLines = 2

@Suppress("LongParameterList")
@Composable
internal fun GlobalSearchResultsList(
    state: GlobalSearchUiState,
    isNetworkCategory: Boolean,
    showGroups: Boolean,
    showTeachers: Boolean,
    showCampus: Boolean,
    showNotes: Boolean,
    onPreviewSchedule: (SelectedSchedule) -> Unit,
    onSelectSchedule: (SelectedSchedule) -> Unit,
    onSelectMarker: (MapMarker) -> Unit,
    onOpenNotes: () -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = GlobalSearchScreenHorizontalPadding,
            end = GlobalSearchScreenHorizontalPadding,
            top = GlobalSearchListTopPadding,
            bottom = ListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(GlobalSearchItemSpacing),
    ) {
        var hasSectionBefore = false

        if (isNetworkCategory && state.loading) {
            repeat(InlineSkeletonCount) { index ->
                item(key = "inline_skeleton_$index") {
                    MpeiSkeletonCard(lines = 2)
                }
            }
            hasSectionBefore = true
        } else if (isNetworkCategory && state.error != null) {
            item(key = "inline_error") {
                MpeiErrorState(
                    title = stringResource(Res.string.search_inline_error_title),
                    message = localizedGlobalSearchError(state.error),
                    retryLabel = stringResource(Res.string.search_action_retry),
                    onRetry = onRetry,
                )
            }
            hasSectionBefore = true
        }

        if (showGroups) {
            scheduleSection(
                sectionKey = "groups",
                titleRes = Res.string.search_category_groups,
                results = state.groups,
                addTopSpacing = hasSectionBefore,
                onPreviewSchedule = onPreviewSchedule,
                onSelectSchedule = onSelectSchedule,
            )
            hasSectionBefore = true
        }
        if (showTeachers) {
            scheduleSection(
                sectionKey = "teachers",
                titleRes = Res.string.search_category_teachers,
                results = state.teachers,
                addTopSpacing = hasSectionBefore,
                onPreviewSchedule = onPreviewSchedule,
                onSelectSchedule = onSelectSchedule,
            )
            hasSectionBefore = true
        }
        if (showCampus) {
            campusSection(
                markers = state.campus,
                addTopSpacing = hasSectionBefore,
                onSelectMarker = onSelectMarker,
            )
            hasSectionBefore = true
        }
        if (showNotes) {
            notesSection(
                notes = state.notes,
                addTopSpacing = hasSectionBefore,
                onOpenNotes = onOpenNotes,
            )
        }
    }
}

private fun LazyListScope.scheduleSection(
    sectionKey: String,
    titleRes: StringResource,
    results: List<SearchResult>,
    addTopSpacing: Boolean,
    onPreviewSchedule: (SelectedSchedule) -> Unit,
    onSelectSchedule: (SelectedSchedule) -> Unit,
) {
    item(key = "header_$sectionKey") {
        SearchSectionHeader(
            title = stringResource(titleRes),
            count = results.size,
            modifier = if (addTopSpacing) Modifier.padding(top = SectionTopPadding) else Modifier,
        )
    }
    itemsIndexed(
        items = results,
        key = { index, item -> "${sectionKey}_${item.type.name}_${item.id}_$index" },
    ) { _, result ->
        val selected = SelectedSchedule(type = result.type, name = result.name)
        ScheduleResultCard(
            result = result,
            onPreview = { onPreviewSchedule(selected) },
            onSelect = { onSelectSchedule(selected) },
        )
    }
}

private fun LazyListScope.campusSection(
    markers: List<MapMarker>,
    addTopSpacing: Boolean,
    onSelectMarker: (MapMarker) -> Unit,
) {
    item(key = "header_campus") {
        SearchSectionHeader(
            title = stringResource(Res.string.search_category_campus),
            count = markers.size,
            modifier = if (addTopSpacing) Modifier.padding(top = SectionTopPadding) else Modifier,
        )
    }
    itemsIndexed(
        items = markers,
        key = { index, marker -> "marker_${marker.uid}_$index" },
    ) { _, marker ->
        CampusMarkerCard(
            marker = marker,
            onClick = { onSelectMarker(marker) },
        )
    }
}

private fun LazyListScope.notesSection(
    notes: List<Note>,
    addTopSpacing: Boolean,
    onOpenNotes: () -> Unit,
) {
    item(key = "header_notes") {
        SearchSectionHeader(
            title = stringResource(Res.string.search_category_notes),
            count = notes.size,
            modifier = if (addTopSpacing) Modifier.padding(top = SectionTopPadding) else Modifier,
        )
    }
    itemsIndexed(
        items = notes,
        key = { index, note -> "note_${note.id ?: "unsaved"}_$index" },
    ) { _, note ->
        NoteResultCard(
            note = note,
            onClick = onOpenNotes,
        )
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Text(
            text = title,
            style = typography.labelNormal,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(CountBadgeCornerRadius))
                .background(palette.surfacePlus2)
                .border(
                    BorderStroke(GlobalSearchCardBorderWidth, palette.outline),
                    RoundedCornerShape(CountBadgeCornerRadius),
                )
                .padding(horizontal = CountBadgeHorizontalPadding, vertical = CountBadgeVerticalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                style = typography.numericSmall,
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ScheduleResultCard(
    result: SearchResult,
    onPreview: () -> Unit,
    onSelect: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val isGroup = result.type == ScheduleType.GROUP
    val icon = if (isGroup) MpeiIcons.Group else MpeiIcons.Person
    val fallbackSubtitle = stringResource(
        if (isGroup) Res.string.search_result_group else Res.string.search_result_teacher,
    )
    val subtitle = result.description.ifBlank { fallbackSubtitle }

    SearchResultCardShell(
        icon = icon,
        iconContentDescription = fallbackSubtitle,
        onClick = onPreview,
        endPadding = 4.dp,
        trailing = {
            IconButton(
                onClick = onSelect,
                modifier = Modifier.size(GlobalSearchMinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Check,
                    contentDescription = stringResource(Res.string.search_select_schedule_cd, result.name),
                    tint = palette.primary,
                    modifier = Modifier.size(GlobalSearchActionIconSize),
                )
            }
        },
    ) {
        Text(
            text = result.name,
            style = typography.paragraphBigAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = typography.labelNormal,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CampusMarkerCard(
    marker: MapMarker,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val icon = when (marker.type) {
        MarkerType.BUILDING, MarkerType.HOSTEL, MarkerType.STRUCTURE -> MpeiIcons.Building
        MarkerType.FOOD, MarkerType.OTHER, MarkerType.UNDEFINED -> MpeiIcons.Location
    }
    val typeLabel = markerTypeLabel(marker.type)
    val subtitle = listOf(typeLabel, marker.address)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    SearchResultCardShell(
        icon = icon,
        iconContentDescription = typeLabel,
        onClick = onClick,
    ) {
        Text(
            text = marker.name,
            style = typography.paragraphNormalAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NoteResultCard(
    note: Note,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    SearchResultCardShell(
        icon = MpeiIcons.Note,
        iconContentDescription = stringResource(Res.string.search_result_note),
        onClick = onClick,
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = NotesController.preview(note),
            style = typography.paragraphNormal,
            color = palette.contentVariant,
            maxLines = NotePreviewMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchResultCardShell(
    icon: ImageVector,
    iconContentDescription: String,
    onClick: () -> Unit,
    endPadding: Dp = CardContentPadding,
    trailing: @Composable () -> Unit = {
        Icon(
            imageVector = MpeiIcons.ChevronRight,
            contentDescription = null,
            tint = MpeixTheme.palette.contentVariant,
            modifier = Modifier.size(GlobalSearchActionIconSize),
        )
    },
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(GlobalSearchCardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(GlobalSearchCardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = CardContentPadding,
                    top = CardContentPadding,
                    bottom = CardContentPadding,
                    end = endPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        ) {
            ResultIconBadge(
                icon = icon,
                contentDescription = iconContentDescription,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
            trailing()
        }
    }
}

@Composable
private fun ResultIconBadge(
    icon: ImageVector,
    contentDescription: String,
) {
    val palette = MpeixTheme.palette
    Box(
        modifier = Modifier
            .size(BadgeSize)
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(palette.surfacePlus2),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.contentVariant,
            modifier = Modifier.size(BadgeIconSize),
        )
    }
}

@Composable
private fun markerTypeLabel(type: MarkerType): String = stringResource(
    when (type) {
        MarkerType.FOOD -> Res.string.search_marker_food
        MarkerType.BUILDING -> Res.string.search_marker_building
        MarkerType.HOSTEL -> Res.string.search_marker_hostel
        MarkerType.STRUCTURE -> Res.string.search_marker_structure
        MarkerType.OTHER, MarkerType.UNDEFINED -> Res.string.search_category_campus
    },
)
