@file:OptIn(ExperimentalLayoutApi::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.Classes
import kekmech.ru.feature_schedule_shared.ClassesType
import kekmech.ru.feature_schedule_shared.expandMpeiGroups
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.cdet_cd_close
import kekmech.ru.res_strings_cmp.cdet_default_class_type
import kekmech.ru.res_strings_cmp.cdet_email_copied
import kekmech.ru.res_strings_cmp.cdet_lesson_number
import kekmech.ru.res_strings_cmp.cdet_link_fallback_indexed
import kekmech.ru.res_strings_cmp.cdet_notes_add
import kekmech.ru.res_strings_cmp.cdet_notes_count
import kekmech.ru.res_strings_cmp.cdet_notes_count_zero
import kekmech.ru.res_strings_cmp.cdet_notes_empty_hint
import kekmech.ru.res_strings_cmp.cdet_notes_label
import kekmech.ru.res_strings_cmp.cdet_notes_open
import kekmech.ru.res_strings_cmp.cdet_open_in_bars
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
import kekmech.ru.shared.typeTitle
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val SheetCornerRadius = 20.dp
private val CardCornerRadius = 12.dp
private val ChipCornerRadius = 10.dp
private val BadgeCornerRadius = 6.dp
private val BorderWidth = 1.dp
private val HorizontalPadding = 16.dp
private val SectionSpacing = 14.dp
private val LecturerItemSpacing = 6.dp
private val SnackbarVerticalPadding = 8.dp
private val BlockContentPadding = 12.dp
private val ChipSpacing = 8.dp
private val ChipMinHeight = 40.dp
private val TouchTargetSize = 48.dp
private val ActionIconSize = 20.dp
private val RowIconSize = 18.dp
private val ChipIconSize = 15.dp
private val FooterVerticalPadding = 12.dp
private val FooterButtonSpacing = 8.dp
private const val FooterSecondaryWeight = 0.9f
private const val FooterPrimaryWeight = 1.25f
private const val TabularNumerals = "tnum"
private const val TimeSeparator = "\u2013"
private const val MetaSeparator = " \u00B7 "
private const val MaxUrlLength = 2048
private const val MaxPortNumber = 65535
private const val HttpsScheme = "https://"
private const val SpaceCode = 0x20
private const val DelCode = 0x7F
private const val NotePreviewMaxLines = 2

@Immutable
private data class TypeBadgeColors(
    val foreground: Color,
    val background: Color,
)

@Immutable
private data class MeetingLink(
    val url: String,
    val label: String?,
    val host: String,
)

/**
 * Reusable modal bottom sheet displaying full metadata for a single class instance:
 * time, type badge, room/building, validated online meeting links, clickable group and
 * teacher preview chips, extra details, notes summary, and quick actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ClassDetailSheet(
    classes: Classes,
    dateTime: LocalDateTime,
    notes: NotesController,
    onOpenNotes: () -> Unit,
    onPreviewGroup: (String) -> Unit,
    onPreviewTeacher: (String) -> Unit,
    onOpenBars: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allNotes by notes.notes.collectAsState()
    val classNotes = remember(allNotes, classes.name, dateTime) {
        notes.notesFor(classes.name, dateTime)
    }
    val latestNote = remember(classNotes) { latestNoteOf(classNotes) }
    val meetingLinks = remember(classes) { extractMeetingLinks(classes) }
    val groups = remember(classes) { extractGroups(classes) }
    val primaryLecturer = remember(classes.person) { classes.person.trim().takeIf(String::isNotEmpty) }
    val safeLecturerEmail = remember(classes.lecturerEmail) { validateSafeEmail(classes.lecturerEmail) }
    val lecturerMeta = remember(classes.lecturerTitle, classes.lecturerRank) { extractLecturerMeta(classes) }
    val coLecturers = remember(classes.coLecturers, primaryLecturer) {
        extractCoLecturers(classes.coLecturers, primaryLecturer)
    }
    val place = classes.place.trim().takeIf(String::isNotEmpty)
    val building = classes.building?.trim()?.takeIf(String::isNotEmpty)
    val detailInfo = classes.detailInfo?.trim()?.takeIf(String::isNotEmpty)
    val emailCopiedMessage = stringResource(Res.string.cdet_email_copied)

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
                .navigationBarsPadding(),
        ) {
            ClassDetailHeader(
                classes = classes,
                dateTime = dateTime,
                onDismiss = onDismiss,
            )
            HorizontalDivider(thickness = BorderWidth, color = palette.outline)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = HorizontalPadding, vertical = SectionSpacing),
                    verticalArrangement = Arrangement.spacedBy(SectionSpacing),
                ) {
                    if (place != null || building != null) {
                        LocationSection(place = place, building = building)
                    }
                    if (meetingLinks.isNotEmpty()) {
                        MeetingLinksSection(
                            links = meetingLinks,
                            onOpenLink = { url ->
                                if (url.startsWith(HttpsScheme, ignoreCase = true)) {
                                    runCatching { uriHandler.openUri(url) }
                                }
                            },
                        )
                    }
                    if (groups.isNotEmpty()) {
                        GroupsSection(
                            groups = groups,
                            onPreviewGroup = onPreviewGroup,
                        )
                    }
                    if (primaryLecturer != null || coLecturers.isNotEmpty() || safeLecturerEmail != null) {
                        LecturersSection(
                            primaryName = primaryLecturer,
                            primaryMeta = lecturerMeta,
                            lecturerEmail = safeLecturerEmail,
                            coLecturers = coLecturers,
                            onPreviewTeacher = onPreviewTeacher,
                            onEmailCopied = {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    snackbarHostState.showSnackbar(
                                        message = emailCopiedMessage,
                                        duration = SnackbarDuration.Short,
                                    )
                                }
                            },
                            onOpenMailto = { email ->
                                runCatching { uriHandler.openUri("mailto:$email") }
                            },
                        )
                    }
                    if (detailInfo != null) {
                        DetailInfoSection(detailInfo = detailInfo)
                    }
                    NotesSummarySection(
                        noteCount = classNotes.size,
                        latestNote = latestNote,
                        onOpenNotes = onOpenNotes,
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) { data ->
                    ClassDetailSnackbar(message = data.visuals.message)
                }
            }

            ClassDetailFooter(
                onOpenNotes = onOpenNotes,
                onOpenBars = onOpenBars,
            )
        }
    }
}

@Composable
private fun ClassDetailHeader(
    classes: Classes,
    dateTime: LocalDateTime,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = HorizontalPadding, end = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                ClassTypeBadge(classes = classes)
                if (classes.number > 0) {
                    LessonNumberBadge(number = classes.number)
                }
                Text(
                    text = "${formatTime(classes.time.start)}$TimeSeparator${formatTime(classes.time.end)}",
                    style = typography.numericSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = TabularNumerals,
                    ),
                    color = palette.content,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(TouchTargetSize),
            ) {
                Icon(
                    imageVector = MpeiIcons.Close,
                    contentDescription = stringResource(Res.string.cdet_cd_close),
                    tint = palette.contentVariant,
                    modifier = Modifier.size(ActionIconSize),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = dayTitle(dateTime.date),
                style = typography.labelNormal.copy(fontFeatureSettings = TabularNumerals),
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = classes.name,
                style = typography.header4.copy(fontWeight = FontWeight.Bold),
                color = palette.content,
            )
        }
    }
}

@Composable
private fun ClassTypeBadge(classes: Classes) {
    val colors = classes.type.detailBadgeColors()
    val defaultTypeLabel = stringResource(Res.string.cdet_default_class_type)
    val label = typeTitle(classes.type, classes.rawType).ifBlank { defaultTypeLabel }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MpeixTheme.typography.labelNormal.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
            ),
            color = colors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LessonNumberBadge(number: Int) {
    val palette = MpeixTheme.palette
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(palette.primaryContainer)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = stringResource(Res.string.cdet_lesson_number, number),
            style = MpeixTheme.typography.numericSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = TabularNumerals,
            ),
            color = palette.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

@Composable
private fun LocationSection(place: String?, building: String?) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val icon = if (place != null) MpeiIcons.Room else MpeiIcons.Building

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(text = stringResource(Res.string.cdet_section_location))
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
}

@Composable
private fun MeetingLinksSection(
    links: List<MeetingLink>,
    onOpenLink: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Surface(
                    onClick = { onOpenLink(link.url) },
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
                            .padding(horizontal = BlockContentPadding, vertical = 10.dp),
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
                                text = displayLabel,
                                style = typography.labelBig,
                                color = palette.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = link.host,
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
        }
    }
}

@Composable
private fun GroupsSection(
    groups: List<String>,
    onPreviewGroup: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
private fun LecturersSection(
    primaryName: String?,
    primaryMeta: String?,
    lecturerEmail: String?,
    coLecturers: List<String>,
    onPreviewTeacher: (String) -> Unit,
    onEmailCopied: () -> Unit,
    onOpenMailto: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val safeEmail = remember(lecturerEmail) { validateSafeEmail(lecturerEmail) }
    val isPlural = (if (primaryName != null) 1 else 0) + coLecturers.size > 1

    Column(verticalArrangement = Arrangement.spacedBy(LecturerItemSpacing)) {
        val sectionTitleRes = if (isPlural) {
            Res.string.cdet_section_lecturer_multiple
        } else {
            Res.string.cdet_section_lecturer_single
        }
        SectionLabel(text = stringResource(sectionTitleRes))
        if (primaryName != null) {
            Surface(
                onClick = { onPreviewTeacher(primaryName) },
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
                        .padding(BlockContentPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = MpeiIcons.Person,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(RowIconSize),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = primaryName,
                            style = typography.paragraphNormalAccent,
                            color = palette.content,
                        )
                        if (primaryMeta != null) {
                            Text(
                                text = primaryMeta,
                                style = typography.labelNormal,
                                color = palette.contentVariant,
                            )
                        }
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
private fun DetailInfoSection(detailInfo: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
private fun NotesSummarySection(
    noteCount: Int,
    latestNote: Note?,
    onOpenNotes: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
private fun ClassDetailFooter(
    onOpenNotes: () -> Unit,
    onOpenBars: () -> Unit,
) {
    val palette = MpeixTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface),
    ) {
        HorizontalDivider(thickness = BorderWidth, color = palette.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HorizontalPadding, vertical = FooterVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(FooterButtonSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MpeiSecondaryButton(
                text = stringResource(Res.string.cdet_notes_label),
                onClick = onOpenNotes,
                modifier = Modifier.weight(FooterSecondaryWeight),
            )
            MpeiPrimaryButton(
                text = stringResource(Res.string.cdet_open_in_bars),
                onClick = onOpenBars,
                modifier = Modifier.weight(FooterPrimaryWeight),
            )
        }
    }
}

@Composable
private fun ClassDetailSnackbar(message: String) {
    val palette = MpeixTheme.palette
    val shape = RoundedCornerShape(ChipCornerRadius)
    Snackbar(
        modifier = Modifier
            .padding(horizontal = HorizontalPadding, vertical = SnackbarVerticalPadding)
            .border(BorderStroke(BorderWidth, palette.outline), shape),
        shape = shape,
        containerColor = palette.surfacePlus3,
        contentColor = palette.content,
    ) {
        Text(
            text = message,
            style = MpeixTheme.typography.paragraphNormal,
            color = palette.content,
        )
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

private fun extractGroups(classes: Classes): List<String> {
    val fromList = classes.groupList
        .flatMap(::expandMpeiGroups)
        .distinct()
    if (fromList.isNotEmpty()) return fromList
    return expandMpeiGroups(classes.groups)
}

private fun extractLecturerMeta(classes: Classes): String? =
    listOfNotNull(classes.lecturerTitle, classes.lecturerRank)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()
        .joinToString(MetaSeparator)
        .takeIf(String::isNotEmpty)

private fun extractCoLecturers(
    rawCoLecturers: List<String>,
    primaryLecturer: String?,
): List<String> = rawCoLecturers
    .map(String::trim)
    .filter(String::isNotEmpty)
    .filterNot { primaryLecturer != null && it.equals(primaryLecturer, ignoreCase = true) }
    .distinctBy(String::lowercase)

private fun extractMeetingLinks(classes: Classes): List<MeetingLink> {
    val candidates = listOf(
        classes.url1 to classes.url1Description,
        classes.url2 to classes.url2Description,
    )
    val sanitized = buildList {
        candidates.forEach { (rawUrl, rawDescription) ->
            val url = sanitizeHttpsUrl(rawUrl) ?: return@forEach
            val host = extractHost(url) ?: return@forEach
            val description = rawDescription?.trim()?.takeIf(String::isNotEmpty)
            add(Triple(url, description, host))
        }
    }.distinctBy { it.first }

    return sanitized.map { (url, description, host) ->
        MeetingLink(
            url = url,
            label = description,
            host = host,
        )
    }
}

private fun sanitizeHttpsUrl(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed.length > MaxUrlLength) return null
    if (trimmed.any { ch -> ch.code <= SpaceCode || ch.code == DelCode || ch.isISOControl() }) {
        return null
    }

    if (!trimmed.startsWith(HttpsScheme, ignoreCase = true)) return null

    val rest = trimmed.substring(HttpsScheme.length)
    val authorityEnd = authorityEndIndex(rest)
    val authority = rest.substring(0, authorityEnd)
    if (authority.isEmpty() || authority.contains('\\') || authority.contains('@')) return null
    if (extractHostFromAuthority(authority) == null) return null

    return HttpsScheme + rest
}

private fun extractHost(sanitizedUrl: String): String? {
    val separator = sanitizedUrl.indexOf("://")
    if (separator == -1) return null
    val rest = sanitizedUrl.substring(separator + 3)
    val authority = rest.substring(0, authorityEndIndex(rest))
    return extractHostFromAuthority(authority)
}

private fun authorityEndIndex(rest: String): Int =
    rest.indexOfFirst { it == '/' || it == '?' || it == '#' }.let { index ->
        if (index == -1) rest.length else index
    }

private fun extractHostFromAuthority(authority: String): String? {
    val host: String
    val portPart: String?
    if (authority.startsWith('[')) {
        val closeIndex = authority.indexOf(']')
        if (closeIndex <= 1) return null
        host = authority.substring(0, closeIndex + 1)
        val trailing = authority.substring(closeIndex + 1)
        portPart = when {
            trailing.isEmpty() -> null
            trailing.startsWith(':') -> trailing.substring(1)
            else -> return null
        }
    } else {
        val colonIndex = authority.indexOf(':')
        if (colonIndex == -1) {
            host = authority
            portPart = null
        } else {
            host = authority.substring(0, colonIndex)
            portPart = authority.substring(colonIndex + 1)
        }
    }
    if (host.isEmpty() || host.startsWith('.')) return null
    if (portPart != null && !isValidPort(portPart)) return null
    return host
}

private fun isValidPort(portPart: String): Boolean {
    if (portPart.isEmpty() || !portPart.all { it in '0'..'9' }) return false
    val port = portPart.toIntOrNull() ?: return false
    return port in 1..MaxPortNumber
}

private fun latestNoteOf(classNotes: List<Note>): Note? =
    classNotes.maxWithOrNull(compareBy<Note>({ it.updatedAtMs }, { it.id ?: Long.MIN_VALUE }))

@Composable
private fun notesCountLabel(count: Int): String = if (count == 0) {
    stringResource(Res.string.cdet_notes_count_zero)
} else {
    pluralStringResource(Res.plurals.cdet_notes_count, count, count)
}

@Composable
private fun ClassesType.detailBadgeColors(): TypeBadgeColors {
    val palette = MpeixTheme.palette
    return when (this) {
        ClassesType.LECTURE -> TypeBadgeColors(palette.classesTypeLecture, palette.classesTypeLectureBg)
        ClassesType.PRACTICE, ClassesType.COURSE -> TypeBadgeColors(palette.classesTypePractice, palette.classesTypePracticeBg)
        ClassesType.LAB -> TypeBadgeColors(palette.classesTypeLab, palette.classesTypeLabBg)
        ClassesType.EXAM -> TypeBadgeColors(palette.redMarkColor, palette.redBgMarkColor)
        ClassesType.CONSULTATION -> TypeBadgeColors(palette.primary, palette.primaryContainer)
        ClassesType.UNDEFINED -> TypeBadgeColors(palette.contentVariant, palette.surfacePlus2)
    }
}
