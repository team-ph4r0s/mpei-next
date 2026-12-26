package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_parser.EmployeeScheduleEntry
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bpub_emp_error_title
import kekmech.ru.res_strings_cmp.bpub_emp_fallback_error
import kekmech.ru.res_strings_cmp.bpub_emp_preview_teacher
import kekmech.ru.res_strings_cmp.bpub_emp_results_count
import kekmech.ru.res_strings_cmp.bpub_emp_results_filtered
import kekmech.ru.res_strings_cmp.bpub_emp_schedule_label
import kekmech.ru.res_strings_cmp.bpub_open_portal
import kekmech.ru.res_strings_cmp.bpub_reset_search
import kekmech.ru.res_strings_cmp.bpub_retry
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val EmployeeScreenHorizontalPadding = 16.dp
private val EmployeeListBottomPadding = 24.dp
private val EmployeeItemSpacing = 12.dp
private val EmployeeHeaderIconSpacing = 8.dp
private val EmployeeCardCornerRadius = 12.dp
private val EmployeeScheduleBlockCornerRadius = 8.dp
private val EmployeeBadgeCornerRadius = 6.dp
private val EmployeeActionCornerRadius = 8.dp
private val EmployeeHairlineWidth = 1.dp
private val EmployeeCardPadding = 14.dp
private val EmployeeCardSectionSpacing = 8.dp
private val EmployeeHeaderBadgeSpacing = 6.dp
private val EmployeeScheduleBlockHorizontalPadding = 10.dp
private val EmployeeScheduleBlockVerticalPadding = 8.dp
private val EmployeeScheduleBlockLabelSpacing = 2.dp
private val EmployeeHeaderIconTopOffset = 2.dp
private val EmployeeBadgeHorizontalPadding = 8.dp
private val EmployeeBadgeVerticalPadding = 4.dp
private val EmployeeActionHorizontalPadding = 12.dp
private val EmployeeActionVerticalPadding = 8.dp
private val EmployeeActionSpacing = 8.dp
private val EmployeeInlineIconSpacing = 6.dp
private val EmployeeMetadataIconSize = 16.dp
private val EmployeeActionIconSize = 18.dp
private val EmployeeStateIconSize = 32.dp
private val EmployeeStateButtonTopSpacing = 8.dp
private val EmployeeMinTouchTarget = 48.dp
private val EmployeeCountTopPadding = 8.dp
private val EmployeeCountBottomPadding = 4.dp

private const val EMPLOYEE_SKELETON_CARD_COUNT = 4
private const val EMPLOYEE_SKELETON_LINES_PRIMARY = 4
private const val EMPLOYEE_SKELETON_LINES_SECONDARY = 3
private const val EMPLOYEE_TABULAR_NUMS = "tnum"
private const val EMPLOYEE_SCHEDULE_TYPE_MAX_LINES = 2
private const val EMPLOYEE_HEADER_TITLE_MAX_LINES = 2

@Composable
internal fun ScheduleSkeletonList(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = EmployeeScreenHorizontalPadding,
            end = EmployeeScreenHorizontalPadding,
            top = EmployeeCountTopPadding,
            bottom = EmployeeListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(EmployeeItemSpacing),
    ) {
        items(EMPLOYEE_SKELETON_CARD_COUNT) { index ->
            val lines = if (index % 2 == 0) {
                EMPLOYEE_SKELETON_LINES_PRIMARY
            } else {
                EMPLOYEE_SKELETON_LINES_SECONDARY
            }
            MpeiSkeletonCard(lines = lines)
        }
    }
}

@Composable
internal fun ScheduleErrorView(
    message: String?,
    onRetry: () -> Unit,
    onOpenPortal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EmployeeScreenHorizontalPadding, vertical = EmployeeItemSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MpeiErrorState(
            title = stringResource(Res.string.bpub_emp_error_title),
            message = message ?: stringResource(Res.string.bpub_emp_fallback_error),
            retryLabel = stringResource(Res.string.bpub_retry),
            onRetry = onRetry,
            icon = {
                Icon(
                    imageVector = MpeiIcons.Error,
                    contentDescription = null,
                    tint = palette.error,
                    modifier = Modifier.size(EmployeeStateIconSize),
                )
            },
        )
        Spacer(modifier = Modifier.height(EmployeeStateButtonTopSpacing))
        MpeiSecondaryButton(
            text = stringResource(Res.string.bpub_open_portal),
            onClick = onOpenPortal,
            leadingIcon = {
                Icon(
                    imageVector = MpeiIcons.ExternalLink,
                    contentDescription = null,
                    modifier = Modifier.size(EmployeeActionIconSize),
                )
            },
        )
    }
}

@Composable
internal fun ScheduleEmptyView(
    title: String,
    subtitle: String,
    onOpenPortal: () -> Unit,
    onClearQuery: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = EmployeeScreenHorizontalPadding, vertical = EmployeeItemSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MpeiEmptyState(
            title = title,
            subtitle = subtitle,
            actionLabel = stringResource(Res.string.bpub_open_portal),
            onAction = onOpenPortal,
            icon = {
                Icon(
                    imageVector = MpeiIcons.Info,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(EmployeeStateIconSize),
                )
            },
        )
        if (onClearQuery != null) {
            MpeiGhostButton(
                text = stringResource(Res.string.bpub_reset_search),
                onClick = onClearQuery,
            )
        }
    }
}

@Composable
internal fun ScheduleEntriesList(
    entries: List<EmployeeScheduleEntry>,
    totalCount: Int,
    isFiltered: Boolean,
    onPreviewTeacher: (String) -> Unit,
    onOpenEmail: (String) -> Unit,
    onEmailCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val countLabel = if (isFiltered) {
        stringResource(Res.string.bpub_emp_results_filtered, entries.size, totalCount)
    } else {
        stringResource(Res.string.bpub_emp_results_count, entries.size)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = EmployeeScreenHorizontalPadding,
            end = EmployeeScreenHorizontalPadding,
            bottom = EmployeeListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(EmployeeItemSpacing),
    ) {
        item(key = "results_count") {
            Text(
                text = countLabel,
                style = MpeixTheme.typography.labelNormal.copy(
                    fontFeatureSettings = EMPLOYEE_TABULAR_NUMS,
                ),
                color = MpeixTheme.palette.contentVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = EmployeeCountTopPadding, bottom = EmployeeCountBottomPadding),
            )
        }
        itemsIndexed(
            items = entries,
            key = { index, entry ->
                "${index}_${entry.teacherName}_${entry.discipline}_${entry.period}"
            },
        ) { _, entry ->
            EmployeeScheduleCard(
                entry = entry,
                onPreviewTeacher = onPreviewTeacher,
                onOpenEmail = onOpenEmail,
                onEmailCopied = onEmailCopied,
            )
        }
    }
}

@Composable
internal fun EmployeeScheduleCard(
    entry: EmployeeScheduleEntry,
    onPreviewTeacher: (String) -> Unit,
    onOpenEmail: (String) -> Unit,
    onEmailCopied: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val safeEmail = remember(entry.email) { validateSafeEmail(entry.email) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(EmployeeCardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        border = BorderStroke(EmployeeHairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EmployeeCardPadding),
            verticalArrangement = Arrangement.spacedBy(EmployeeCardSectionSpacing),
        ) {
            EntryHeaderRow(
                teacherName = entry.teacherName,
                scheduleType = entry.scheduleType,
            )
            if (entry.discipline.isNotBlank()) {
                Text(
                    text = entry.discipline.trim(),
                    style = typography.paragraphNormal,
                    color = palette.content,
                )
            }
            if (entry.groups.isNotBlank()) {
                EntryMetadataRow(
                    icon = MpeiIcons.Group,
                    text = entry.groups.trim(),
                    tabularNums = false,
                )
            }
            if (entry.period.isNotBlank()) {
                EntryMetadataRow(
                    icon = MpeiIcons.Calendar,
                    text = entry.period.trim(),
                    tabularNums = true,
                )
            }
            if (entry.schedule.isNotBlank()) {
                ScheduleDetailBlock(scheduleText = entry.schedule.trim())
            }
            EntryActionsRow(
                teacherName = entry.teacherName,
                safeEmail = safeEmail,
                onPreviewTeacher = onPreviewTeacher,
                onOpenEmail = onOpenEmail,
                onEmailCopied = onEmailCopied,
            )
        }
    }
}

@Composable
private fun EntryHeaderRow(
    teacherName: String,
    scheduleType: String,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val cleanType = scheduleType.trim()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EmployeeHeaderBadgeSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(EmployeeHeaderIconSpacing),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = MpeiIcons.Person,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier
                    .padding(top = EmployeeHeaderIconTopOffset)
                    .size(EmployeeActionIconSize),
            )
            Text(
                text = teacherName.trim().ifEmpty { "—" },
                style = typography.paragraphBigAccent.copy(fontWeight = FontWeight.SemiBold),
                color = palette.content,
                maxLines = EMPLOYEE_HEADER_TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (cleanType.isNotEmpty()) {
            ScheduleTypeBadge(label = cleanType)
        }
    }
}

@Composable
private fun ScheduleTypeBadge(label: String) {
    val palette = MpeixTheme.palette

    Surface(
        shape = RoundedCornerShape(EmployeeBadgeCornerRadius),
        color = palette.secondaryContainer,
        contentColor = palette.onSecondaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Text(
            text = label,
            style = MpeixTheme.typography.labelNormal,
            color = palette.onSecondaryContainer,
            maxLines = EMPLOYEE_SCHEDULE_TYPE_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = EmployeeBadgeHorizontalPadding,
                vertical = EmployeeBadgeVerticalPadding,
            ),
        )
    }
}

@Composable
private fun EntryMetadataRow(
    icon: ImageVector,
    text: String,
    tabularNums: Boolean,
) {
    val palette = MpeixTheme.palette
    val baseStyle = MpeixTheme.typography.labelBig
    val textStyle = if (tabularNums) {
        baseStyle.copy(fontFeatureSettings = EMPLOYEE_TABULAR_NUMS)
    } else {
        baseStyle
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EmployeeInlineIconSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier.size(EmployeeMetadataIconSize),
        )
        Text(
            text = text,
            style = textStyle,
            color = palette.contentVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ScheduleDetailBlock(scheduleText: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(EmployeeScheduleBlockCornerRadius),
        color = palette.surfacePlus1,
        border = BorderStroke(EmployeeHairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = EmployeeScheduleBlockHorizontalPadding,
                    vertical = EmployeeScheduleBlockVerticalPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(EmployeeScheduleBlockLabelSpacing),
        ) {
            Text(
                text = stringResource(Res.string.bpub_emp_schedule_label),
                style = typography.labelNormal,
                color = palette.contentVariant,
            )
            Text(
                text = scheduleText,
                style = typography.paragraphNormal.copy(fontFeatureSettings = EMPLOYEE_TABULAR_NUMS),
                color = palette.content,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntryActionsRow(
    teacherName: String,
    safeEmail: String?,
    onPreviewTeacher: (String) -> Unit,
    onOpenEmail: (String) -> Unit,
    onEmailCopied: (String) -> Unit,
) {
    val cleanTeacher = teacherName.trim()
    if (cleanTeacher.isEmpty() && safeEmail == null) return

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EmployeeActionSpacing),
        verticalArrangement = Arrangement.spacedBy(EmployeeActionSpacing),
    ) {
        if (cleanTeacher.isNotEmpty()) {
            PreviewTeacherActionChip(onClick = { onPreviewTeacher(cleanTeacher) })
        }
        if (safeEmail != null) {
            EmailCopyChip(
                email = safeEmail,
                onCopied = onEmailCopied,
                onOpenMailto = onOpenEmail,
            )
        }
    }
}

@Composable
private fun PreviewTeacherActionChip(onClick: () -> Unit) {
    val palette = MpeixTheme.palette

    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = EmployeeMinTouchTarget),
        shape = RoundedCornerShape(EmployeeActionCornerRadius),
        color = palette.primaryContainer,
        contentColor = palette.onPrimaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = EmployeeActionHorizontalPadding,
                vertical = EmployeeActionVerticalPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(EmployeeInlineIconSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Calendar,
                contentDescription = null,
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(EmployeeMetadataIconSize),
            )
            Text(
                text = stringResource(Res.string.bpub_emp_preview_teacher),
                style = MpeixTheme.typography.labelBig,
                color = palette.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
