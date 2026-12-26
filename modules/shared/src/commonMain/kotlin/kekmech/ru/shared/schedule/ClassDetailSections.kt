@file:OptIn(ExperimentalLayoutApi::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.cdet_link_fallback_indexed
import kekmech.ru.res_strings_cmp.cdet_notes_add
import kekmech.ru.res_strings_cmp.cdet_notes_count
import kekmech.ru.res_strings_cmp.cdet_notes_count_zero
import kekmech.ru.res_strings_cmp.cdet_notes_empty_hint
import kekmech.ru.res_strings_cmp.cdet_notes_label
import kekmech.ru.res_strings_cmp.cdet_notes_open
import kekmech.ru.res_strings_cmp.cdet_open_auditorium_schedule
import kekmech.ru.res_strings_cmp.cdet_open_building_free_rooms
import kekmech.ru.res_strings_cmp.cdet_section_details
import kekmech.ru.res_strings_cmp.cdet_section_group_multiple
import kekmech.ru.res_strings_cmp.cdet_section_group_single
import kekmech.ru.res_strings_cmp.cdet_section_lecturer_multiple
import kekmech.ru.res_strings_cmp.cdet_section_lecturer_single
import kekmech.ru.res_strings_cmp.cdet_section_link_multiple
import kekmech.ru.res_strings_cmp.cdet_section_link_single
import kekmech.ru.res_strings_cmp.cdet_section_location
import kekmech.ru.shared.bars.EmailCopyChip
import kekmech.ru.shared.bars.validateSafeEmail
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CardCornerRadius = 12.dp
private val ChipCornerRadius = 10.dp
private val BorderWidth = 1.dp
private val SectionItemSpacing = 6.dp
private val BlockContentPadding = 12.dp
private val RowVerticalPadding = 10.dp
private val ChipSpacing = 8.dp
private val ChipMinHeight = 40.dp
private val TouchTargetSize = 48.dp
private val RowIconSize = 18.dp
private val ChipIconSize = 15.dp
private const val NotePreviewMaxLines = 2

@Immutable
internal data class ClassDetailMeetingLink(
    val url: String,
    val label: String?,
    val host: String,
)

@Composable
internal fun ClassDetailLocationSection(
    place: String?,
    building: String?,
    onOpenAuditorium: (() -> Unit)? = null,
    onOpenBuildingFreeRooms: (() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val icon = if (place != null) MpeiIcons.Room else MpeiIcons.Building

    Column(verticalArrangement = Arrangement.spacedBy(SectionItemSpacing)) {
        SectionLabel(text = stringResource(Res.string.cdet_section_location))
        if (place != null || building != null) {
            InfoCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(BlockContentPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(RowIconSize),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = place ?: building.orEmpty(),
                            style = typography.paragraphNormalAccent,
                            color = palette.content,
                        )
                        if (building != null && !building.equals(place, ignoreCase = true)) {
                            Text(
                                text = building,
                                style = typography.labelNormal,
                                color = palette.contentVariant,
                            )
                        }
                    }
                }
            }
        }
        if (onOpenAuditorium != null) {
            DetailActionCard(
                icon = MpeiIcons.Room,
                iconTint = palette.primary,
                onClick = onOpenAuditorium,
            ) {
                Text(
                    text = stringResource(Res.string.cdet_open_auditorium_schedule),
                    style = typography.paragraphNormalAccent,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onOpenBuildingFreeRooms != null) {
            DetailActionCard(
                icon = MpeiIcons.Building,
                iconTint = palette.primary,
                onClick = onOpenBuildingFreeRooms,
            ) {
                Text(
                    text = stringResource(Res.string.cdet_open_building_free_rooms),
                    style = typography.paragraphNormalAccent,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DetailActionCard(
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    verticalPadding: Dp = RowVerticalPadding,
    content: @Composable () -> Unit,
) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TouchTargetSize)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surfacePlus1,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BlockContentPadding, vertical = verticalPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(RowIconSize))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                content()
            }
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(RowIconSize),
            )
        }
    }
}

@Composable
internal fun ClassDetailMeetingLinksSection(
    links: List<ClassDetailMeetingLink>,
    onOpenLink: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SectionItemSpacing)) {
        val sectionTitleRes = if (links.size == 1) {
            Res.string.cdet_section_link_single
        } else {
            Res.string.cdet_section_link_multiple
        }
        SectionLabel(text = stringResource(sectionTitleRes))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            links.forEachIndexed { index, link ->
                val displayLabel = link.label ?: if (links.size > 1) {
                    stringResource(Res.string.cdet_link_fallback_indexed, index + 1)
                } else {
                    stringResource(Res.string.cdet_section_link_single)
                }
                MeetingLinkRow(
                    label = displayLabel,
                    host = link.host,
                    onClick = { onOpenLink(link.url) },
                )
            }
        }
    }
}

@Composable
private fun MeetingLinkRow(
    label: String,
    host: String,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TouchTargetSize)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.primaryContainer,
        contentColor = palette.onPrimaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BlockContentPadding, vertical = RowVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.ExternalLink,
                contentDescription = null,
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(RowIconSize),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = label,
                    style = typography.labelBig,
                    color = palette.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = host,
                    style = typography.labelNormal,
                    color = palette.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = null,
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(RowIconSize),
            )
        }
    }
}

@Composable
internal fun ClassDetailGroupsSection(
    groups: List<String>,
    onPreviewGroup: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SectionItemSpacing)) {
        val sectionTitleRes = if (groups.size == 1) {
            Res.string.cdet_section_group_single
        } else {
            Res.string.cdet_section_group_multiple
        }
        SectionLabel(text = stringResource(sectionTitleRes))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
            verticalArrangement = Arrangement.spacedBy(ChipSpacing),
        ) {
            groups.forEach { groupName ->
                PreviewChip(
                    label = groupName,
                    icon = MpeiIcons.Group,
                    onClick = { onPreviewGroup(groupName) },
                )
            }
        }
    }
}

@Composable
internal fun ClassDetailLecturersSection(
    primaryName: String?,
    primaryMeta: String?,
    lecturerEmail: String?,
    coLecturers: List<String>,
    onPreviewTeacher: (String) -> Unit,
    onEmailCopied: () -> Unit,
    onOpenMailto: (String) -> Unit,
) {
    val safeEmail = remember(lecturerEmail) { validateSafeEmail(lecturerEmail) }
    val isPlural = (if (primaryName != null) 1 else 0) + coLecturers.size > 1

    Column(verticalArrangement = Arrangement.spacedBy(SectionItemSpacing)) {
        val sectionTitleRes = if (isPlural) {
            Res.string.cdet_section_lecturer_multiple
        } else {
            Res.string.cdet_section_lecturer_single
        }
        SectionLabel(text = stringResource(sectionTitleRes))
        if (primaryName != null) {
            PrimaryLecturerCard(
                name = primaryName,
                meta = primaryMeta,
                onClick = { onPreviewTeacher(primaryName) },
            )
        }
        if (safeEmail != null) {
            EmailCopyChip(
                email = safeEmail,
                modifier = Modifier.fillMaxWidth(),
                onCopied = { onEmailCopied() },
                onOpenMailto = onOpenMailto,
                fullWidth = true,
            )
        }
        if (coLecturers.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
                verticalArrangement = Arrangement.spacedBy(ChipSpacing),
            ) {
                coLecturers.forEach { teacherName ->
                    PreviewChip(
                        label = teacherName,
                        icon = MpeiIcons.Person,
                        onClick = { onPreviewTeacher(teacherName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryLecturerCard(
    name: String,
    meta: String?,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    DetailActionCard(
        icon = MpeiIcons.Person,
        iconTint = palette.contentVariant,
        onClick = onClick,
        verticalPadding = BlockContentPadding,
    ) {
        Text(text = name, style = typography.paragraphNormalAccent, color = palette.content)
        if (meta != null) {
            Text(text = meta, style = typography.labelNormal, color = palette.contentVariant)
        }
    }
}

@Composable
internal fun ClassDetailDetailInfoSection(detailInfo: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(SectionItemSpacing)) {
        SectionLabel(text = stringResource(Res.string.cdet_section_details))
        InfoCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(BlockContentPadding),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = MpeiIcons.Info,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(RowIconSize),
                )
                Text(
                    text = detailInfo,
                    style = typography.paragraphNormal,
                    color = palette.content,
                )
            }
        }
    }
}

@Composable
internal fun ClassDetailNotesSummarySection(
    noteCount: Int,
    latestNote: Note?,
    onOpenNotes: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(SectionItemSpacing)) {
        SectionLabel(text = stringResource(Res.string.cdet_notes_label))
        Surface(
            onClick = onOpenNotes,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { role = Role.Button },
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
                    .padding(start = BlockContentPadding, end = 4.dp, top = 4.dp, bottom = BlockContentPadding),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Note,
                        contentDescription = null,
                        tint = if (noteCount > 0) palette.primary else palette.contentVariant,
                        modifier = Modifier.size(RowIconSize),
                    )
                    Text(
                        text = notesCountLabel(noteCount),
                        style = typography.paragraphNormalAccent,
                        color = palette.content,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MpeiGhostButton(
                        text = stringResource(
                            if (noteCount > 0) Res.string.cdet_notes_open else Res.string.cdet_notes_add,
                        ),
                        onClick = onOpenNotes,
                    )
                }
                val previewText = if (latestNote != null) {
                    NotesController.preview(latestNote)
                } else {
                    stringResource(Res.string.cdet_notes_empty_hint)
                }
                Text(
                    text = previewText,
                    style = typography.paragraphNormal,
                    color = if (latestNote != null) palette.content else palette.contentVariant,
                    maxLines = NotePreviewMaxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MpeixTheme.typography.labelNormal.copy(fontWeight = FontWeight.SemiBold),
        color = MpeixTheme.palette.contentVariant,
    )
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surfacePlus1,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
        content = content,
    )
}

@Composable
private fun PreviewChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = ChipMinHeight)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(ChipCornerRadius),
        color = palette.surfacePlus1,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(ChipIconSize),
            )
            Text(
                text = label,
                style = MpeixTheme.typography.labelBig,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun notesCountLabel(count: Int): String = if (count == 0) {
    stringResource(Res.string.cdet_notes_count_zero)
} else {
    pluralStringResource(Res.plurals.cdet_notes_count, count, count)
}
