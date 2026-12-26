@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kekmech.ru.lib_bars_client.BarsPublicService
import kekmech.ru.lib_bars_parser.BarsInstitute
import kekmech.ru.lib_bars_parser.EmployeeScheduleEntry
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val ScreenHorizontalPadding = 16.dp
private val ListBottomPadding = 24.dp
private val FilterTopPadding = 10.dp
private val SearchTopPadding = 8.dp
private val SearchBottomPadding = 8.dp
private val BannerVerticalPadding = 4.dp
private val ItemSpacing = 12.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 8.dp
private val CardCornerRadius = 12.dp
private val ScheduleBlockCornerRadius = 8.dp
private val BadgeCornerRadius = 6.dp
private val ActionCornerRadius = 8.dp
private val InputCornerRadius = 12.dp
private val HairlineWidth = 1.dp
private val CardPadding = 14.dp
private val CardSectionSpacing = 8.dp
private val HeaderBadgeSpacing = 6.dp
private val ScheduleBlockHorizontalPadding = 10.dp
private val ScheduleBlockVerticalPadding = 8.dp
private val ScheduleBlockLabelSpacing = 2.dp
private val HeaderIconTopOffset = 2.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 4.dp
private val ActionHorizontalPadding = 12.dp
private val ActionVerticalPadding = 8.dp
private val ActionSpacing = 8.dp
private val InlineIconSpacing = 6.dp
private val MetadataIconSize = 16.dp
private val ActionIconSize = 18.dp
private val TopIconSize = 20.dp
private val StateIconSize = 32.dp
private val StateButtonTopSpacing = 8.dp
private val MinTouchTarget = 48.dp
private val CountTopPadding = 8.dp
private val CountBottomPadding = 4.dp
private val SnackbarBottomPadding = 16.dp

private const val SKELETON_CARD_COUNT = 4
private const val SKELETON_LINES_PRIMARY = 4
private const val SKELETON_LINES_SECONDARY = 3
private const val TABULAR_NUMS = "tnum"
private const val PREFERRED_INSTITUTE_NAME = "ИнЭИ"
private const val SCREEN_TITLE = "Графики ППС"
private const val EMPLOYEE_SCHEDULE_PATH = "/bars_web/Open/EmployeeSchedule/Schedule"
private const val BACK_DESCRIPTION = "Назад"
private const val REFRESH_DESCRIPTION = "Обновить"
private const val CLEAR_SEARCH_DESCRIPTION = "Очистить поиск"
private const val SEARCH_PLACEHOLDER = "Преподаватель, дисциплина или группа"
private const val SCHEDULE_BLOCK_LABEL = "График"
private const val PREVIEW_TEACHER_LABEL = "Расписание пар"
private const val OPEN_PORTAL_LABEL = "Открыть в портале БАРС"
private const val RETRY_LABEL = "Повторить"
private const val CLEAR_FILTER_LABEL = "Сбросить поиск"
private const val EMPTY_TITLE = "Графики не найдены"
private const val EMPTY_SUBTITLE =
    "Для выбранного института данные о графиках работы и консультациях отсутствуют."
private const val SEARCH_EMPTY_TITLE = "Ничего не найдено"
private const val ERROR_TITLE = "Не удалось загрузить графики"
private const val FALLBACK_ERROR_MESSAGE = "Проверьте подключение к сети и повторите попытку."
private const val RESULTS_COUNT_PREFIX = "Найдено записей: "
private const val RESULTS_FILTERED_PREFIX = "Показано "
private const val RESULTS_FILTERED_SEPARATOR = " из "
private const val BADGE_MAX_LINES = 1
private const val SCHEDULE_TYPE_MAX_LINES = 2
private const val MAILTO_SCHEME = "mailto:"
private const val HEADER_TITLE_MAX_LINES = 2
private const val DISABLED_ALPHA = 0.45f

private val EmployeeSchedulePortalUrl = "${BarsPortalRouter.BASE_URL}$EMPLOYEE_SCHEDULE_PATH"

@Immutable
private data class EmployeeSchedulesUiState(
    val institutes: List<BarsInstitute> = emptyList(),
    val selectedInstituteId: String? = null,
    val entries: List<EmployeeScheduleEntry> = emptyList(),
    val isLoadingInstitutes: Boolean = true,
    val isLoadingEntries: Boolean = false,
    val institutesFromCache: Boolean = false,
    val entriesFromCache: Boolean = false,
    val institutesError: String? = null,
    val entriesError: String? = null,
) {
    val fromCache: Boolean get() = institutesFromCache || entriesFromCache
    val activeError: String? get() = entriesError ?: institutesError
    val isInitialLoading: Boolean
        get() = (isLoadingInstitutes || isLoadingEntries) && entries.isEmpty()
}

/**
 * Native directory of MPEI faculty work and consultation schedules loaded via [publicService].
 *
 * Supports institute switching, instant client-side search, offline cache notices,
 * direct teacher schedule preview via [onPreviewTeacher], validated `mailto:` links,
 * and fallback navigation to the restricted BARS portal viewer via [onOpenPortal].
 */
@Composable
public fun EmployeeSchedulesScreen(
    publicService: BarsPublicService,
    onPreviewTeacher: (teacherName: String) -> Unit,
    onOpenPortal: (url: String, title: String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var state by remember { mutableStateOf(EmployeeSchedulesUiState()) }
    var searchQuery by remember { mutableStateOf("") }
    var institutesRefreshNonce by remember { mutableIntStateOf(0) }
    var entriesRefreshNonce by remember { mutableIntStateOf(0) }

    val triggerRefresh: () -> Unit = {
        if (state.institutes.isEmpty() || state.institutesFromCache) {
            institutesRefreshNonce += 1
        }
        if (state.selectedInstituteId != null) {
            entriesRefreshNonce += 1
        }
    }

    LaunchedEffect(publicService, institutesRefreshNonce) {
        state = state.copy(isLoadingInstitutes = true, institutesError = null)
        val loaded = runCatching { publicService.loadInstitutes(forceRefresh = institutesRefreshNonce > 0) }
            .getOrElse { error ->
                if (error is CancellationException) throw error
                state = state.copy(
                    isLoadingInstitutes = false,
                    institutesError = error.message ?: FALLBACK_ERROR_MESSAGE,
                )
                return@LaunchedEffect
            }
        val nextInstituteId = selectDefaultInstituteId(
            institutes = loaded.data,
            currentId = state.selectedInstituteId,
        )
        val nextLoadingEntries = if (nextInstituteId == null) {
            false
        } else {
            state.isLoadingEntries || nextInstituteId != state.selectedInstituteId
        }
        state = state.copy(
            institutes = loaded.data,
            selectedInstituteId = nextInstituteId,
            isLoadingInstitutes = false,
            isLoadingEntries = nextLoadingEntries,
            institutesFromCache = loaded.fromCache,
            institutesError = loaded.error,
        )
    }

    LaunchedEffect(publicService, state.selectedInstituteId, entriesRefreshNonce) {
        val instituteId = state.selectedInstituteId ?: return@LaunchedEffect
        state = state.copy(isLoadingEntries = true, entriesError = null)
        val loaded = runCatching {
            publicService.loadEmployeeSchedule(
                instituteId = instituteId,
                forceRefresh = entriesRefreshNonce > 0,
            )
        }
            .getOrElse { error ->
                if (error is CancellationException) throw error
                state = state.copy(
                    isLoadingEntries = false,
                    entriesError = error.message ?: FALLBACK_ERROR_MESSAGE,
                )
                return@LaunchedEffect
            }
        state = state.copy(
            entries = loaded.data,
            isLoadingEntries = false,
            entriesFromCache = loaded.fromCache,
            entriesError = loaded.error,
        )
    }

    val filteredEntries = remember(state.entries, searchQuery) {
        filterScheduleEntries(state.entries, searchQuery)
    }
    val openPortalAction: () -> Unit = {
        onOpenPortal(EmployeeSchedulePortalUrl, SCREEN_TITLE)
    }
    val openEmailAction: (String) -> Unit = { email ->
        val safeEmail = validateSafeEmail(email)
        if (safeEmail != null) {
            runCatching { uriHandler.openUri("$MAILTO_SCHEME$safeEmail") }
        }
    }
    val onEmailCopied: (String) -> Unit = {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = EMAIL_COPIED_MESSAGE,
                duration = SnackbarDuration.Short,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            EmployeeSchedulesTopBar(
                onBack = onBack,
                onRefresh = triggerRefresh,
                isRefreshing = state.isLoadingInstitutes || state.isLoadingEntries,
            )
            if (state.institutes.isNotEmpty()) {
                InstituteFilterRow(
                    institutes = state.institutes,
                    selectedInstituteId = state.selectedInstituteId,
                    onSelectInstitute = { instituteId ->
                        if (instituteId != state.selectedInstituteId) {
                            state = state.copy(
                                selectedInstituteId = instituteId,
                                entries = emptyList(),
                                isLoadingEntries = true,
                                entriesError = null,
                                entriesFromCache = false,
                            )
                        }
                    },
                )
            }
            EmployeeScheduleSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
            )
            BarsSessionBanner(
                offline = state.fromCache,
                error = if (state.entries.isNotEmpty()) state.activeError else null,
                onRetry = triggerRefresh,
                modifier = Modifier.padding(
                    horizontal = ScreenHorizontalPadding,
                    vertical = BannerVerticalPadding,
                ),
            )
            EmployeeSchedulesBody(
                state = state,
                filteredEntries = filteredEntries,
                searchQuery = searchQuery,
                onClearQuery = { searchQuery = "" },
                onRetry = triggerRefresh,
                onPreviewTeacher = onPreviewTeacher,
                onOpenEmail = openEmailAction,
                onEmailCopied = onEmailCopied,
                onOpenPortal = openPortalAction,
                modifier = Modifier.weight(1f),
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = ScreenHorizontalPadding, vertical = SnackbarBottomPadding),
        ) { data ->
            EmailCopiedSnackbar(data = data)
        }
    }
}

@Composable
private fun EmployeeSchedulesTopBar(
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean,
) {
    TopAppBar(
        title = SCREEN_TITLE,
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Back,
                    contentDescription = BACK_DESCRIPTION,
                    modifier = Modifier.size(TopIconSize),
                )
            }
        },
        actions = {
            IconButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Refresh,
                    contentDescription = REFRESH_DESCRIPTION,
                    modifier = Modifier.size(TopIconSize),
                )
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        showDivider = true,
    )
}

@Composable
private fun InstituteFilterRow(
    institutes: List<BarsInstitute>,
    selectedInstituteId: String?,
    onSelectInstitute: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = FilterTopPadding),
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(
            items = institutes,
            key = { index, institute -> "${index}_${institute.id}" },
        ) { _, institute ->
            val selected = institute.id == selectedInstituteId
            FilterChip(
                selected = selected,
                enabled = !institute.disabled,
                onClick = { onSelectInstitute(institute.id) },
                label = {
                    Text(
                        text = institute.name,
                        style = typography.labelBig,
                        maxLines = BADGE_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                shape = RoundedCornerShape(ChipCornerRadius),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = !institute.disabled,
                    selected = selected,
                    borderColor = palette.outline,
                    selectedBorderColor = palette.primaryContainer,
                    disabledBorderColor = palette.outline.copy(alpha = DISABLED_ALPHA),
                    borderWidth = HairlineWidth,
                    selectedBorderWidth = HairlineWidth,
                ),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.surface,
                    labelColor = palette.contentVariant,
                    selectedContainerColor = palette.primaryContainer,
                    selectedLabelColor = palette.onPrimaryContainer,
                    disabledContainerColor = palette.surface,
                    disabledLabelColor = palette.contentDisabled,
                ),
            )
        }
    }
}

@Composable
private fun EmployeeScheduleSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = ScreenHorizontalPadding,
                end = ScreenHorizontalPadding,
                top = SearchTopPadding,
                bottom = SearchBottomPadding,
            ),
        singleLine = true,
        shape = RoundedCornerShape(InputCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = SEARCH_PLACEHOLDER,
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
                modifier = Modifier.size(ActionIconSize),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = CLEAR_SEARCH_DESCRIPTION,
                        modifier = Modifier.size(ActionIconSize),
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = employeeScheduleSearchColors(),
    )
}

@Composable
private fun employeeScheduleSearchColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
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

@Composable
private fun EmployeeSchedulesBody(
    state: EmployeeSchedulesUiState,
    filteredEntries: List<EmployeeScheduleEntry>,
    searchQuery: String,
    onClearQuery: () -> Unit,
    onRetry: () -> Unit,
    onPreviewTeacher: (String) -> Unit,
    onOpenEmail: (String) -> Unit,
    onEmailCopied: (String) -> Unit,
    onOpenPortal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isInitialLoading -> ScheduleSkeletonList(modifier = modifier)
        state.entries.isEmpty() && !state.activeError.isNullOrBlank() -> ScheduleErrorView(
            message = state.activeError,
            onRetry = onRetry,
            onOpenPortal = onOpenPortal,
            modifier = modifier,
        )
        state.entries.isEmpty() -> ScheduleEmptyView(
            title = EMPTY_TITLE,
            subtitle = EMPTY_SUBTITLE,
            onOpenPortal = onOpenPortal,
            onClearQuery = null,
            modifier = modifier,
        )
        filteredEntries.isEmpty() -> ScheduleEmptyView(
            title = SEARCH_EMPTY_TITLE,
            subtitle = "По запросу «${searchQuery.trim()}» совпадений нет.",
            onOpenPortal = onOpenPortal,
            onClearQuery = onClearQuery,
            modifier = modifier,
        )
        else -> ScheduleEntriesList(
            entries = filteredEntries,
            totalCount = state.entries.size,
            isFiltered = searchQuery.isNotBlank(),
            onPreviewTeacher = onPreviewTeacher,
            onOpenEmail = onOpenEmail,
            onEmailCopied = onEmailCopied,
            modifier = modifier,
        )
    }
}

@Composable
private fun ScheduleSkeletonList(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            top = CountTopPadding,
            bottom = ListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ItemSpacing),
    ) {
        items(SKELETON_CARD_COUNT) { index ->
            val lines = if (index % 2 == 0) SKELETON_LINES_PRIMARY else SKELETON_LINES_SECONDARY
            MpeiSkeletonCard(lines = lines)
        }
    }
}

@Composable
private fun ScheduleErrorView(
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
            .padding(horizontal = ScreenHorizontalPadding, vertical = ItemSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MpeiErrorState(
            title = ERROR_TITLE,
            message = message ?: FALLBACK_ERROR_MESSAGE,
            retryLabel = RETRY_LABEL,
            onRetry = onRetry,
            icon = {
                Icon(
                    imageVector = MpeiIcons.Error,
                    contentDescription = null,
                    tint = palette.error,
                    modifier = Modifier.size(StateIconSize),
                )
            },
        )
        Spacer(modifier = Modifier.height(StateButtonTopSpacing))
        MpeiSecondaryButton(
            text = OPEN_PORTAL_LABEL,
            onClick = onOpenPortal,
            leadingIcon = {
                Icon(
                    imageVector = MpeiIcons.ExternalLink,
                    contentDescription = null,
                    modifier = Modifier.size(ActionIconSize),
                )
            },
        )
    }
}

@Composable
private fun ScheduleEmptyView(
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
            .padding(horizontal = ScreenHorizontalPadding, vertical = ItemSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MpeiEmptyState(
            title = title,
            subtitle = subtitle,
            actionLabel = OPEN_PORTAL_LABEL,
            onAction = onOpenPortal,
            icon = {
                Icon(
                    imageVector = MpeiIcons.Info,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(StateIconSize),
                )
            },
        )
        if (onClearQuery != null) {
            MpeiGhostButton(
                text = CLEAR_FILTER_LABEL,
                onClick = onClearQuery,
            )
        }
    }
}

@Composable
private fun ScheduleEntriesList(
    entries: List<EmployeeScheduleEntry>,
    totalCount: Int,
    isFiltered: Boolean,
    onPreviewTeacher: (String) -> Unit,
    onOpenEmail: (String) -> Unit,
    onEmailCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val countLabel = if (isFiltered) {
        "$RESULTS_FILTERED_PREFIX${entries.size}$RESULTS_FILTERED_SEPARATOR$totalCount"
    } else {
        "$RESULTS_COUNT_PREFIX${entries.size}"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            bottom = ListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ItemSpacing),
    ) {
        item(key = "results_count") {
            Text(
                text = countLabel,
                style = MpeixTheme.typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMS),
                color = MpeixTheme.palette.contentVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CountTopPadding, bottom = CountBottomPadding),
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
private fun EmployeeScheduleCard(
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
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        border = BorderStroke(HairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardSectionSpacing),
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
        verticalArrangement = Arrangement.spacedBy(HeaderBadgeSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = MpeiIcons.Person,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier
                    .padding(top = HeaderIconTopOffset)
                    .size(ActionIconSize),
            )
            Text(
                text = teacherName.trim().ifEmpty { "—" },
                style = typography.paragraphBigAccent.copy(fontWeight = FontWeight.SemiBold),
                color = palette.content,
                maxLines = HEADER_TITLE_MAX_LINES,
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
        shape = RoundedCornerShape(BadgeCornerRadius),
        color = palette.secondaryContainer,
        contentColor = palette.onSecondaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Text(
            text = label,
            style = MpeixTheme.typography.labelNormal,
            color = palette.onSecondaryContainer,
            maxLines = SCHEDULE_TYPE_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = BadgeHorizontalPadding,
                vertical = BadgeVerticalPadding,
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
    val textStyle = if (tabularNums) baseStyle.copy(fontFeatureSettings = TABULAR_NUMS) else baseStyle

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(InlineIconSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier.size(MetadataIconSize),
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
        shape = RoundedCornerShape(ScheduleBlockCornerRadius),
        color = palette.surfacePlus1,
        border = BorderStroke(HairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ScheduleBlockHorizontalPadding,
                    vertical = ScheduleBlockVerticalPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(ScheduleBlockLabelSpacing),
        ) {
            Text(
                text = SCHEDULE_BLOCK_LABEL,
                style = typography.labelNormal,
                color = palette.contentVariant,
            )
            Text(
                text = scheduleText,
                style = typography.paragraphNormal.copy(fontFeatureSettings = TABULAR_NUMS),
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
        horizontalArrangement = Arrangement.spacedBy(ActionSpacing),
        verticalArrangement = Arrangement.spacedBy(ActionSpacing),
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
        modifier = Modifier.heightIn(min = MinTouchTarget),
        shape = RoundedCornerShape(ActionCornerRadius),
        color = palette.primaryContainer,
        contentColor = palette.onPrimaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = ActionHorizontalPadding,
                vertical = ActionVerticalPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(InlineIconSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Calendar,
                contentDescription = null,
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(MetadataIconSize),
            )
            Text(
                text = PREVIEW_TEACHER_LABEL,
                style = MpeixTheme.typography.labelBig,
                color = palette.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun selectDefaultInstituteId(
    institutes: List<BarsInstitute>,
    currentId: String?,
): String? {
    val stillValid = currentId != null && institutes.any { it.id == currentId && !it.disabled }
    if (stillValid) return currentId
    val preferred = institutes.firstOrNull {
        !it.disabled && it.name.contains(PREFERRED_INSTITUTE_NAME, ignoreCase = true)
    }
    return preferred?.id ?: institutes.firstOrNull { !it.disabled }?.id
}

private fun filterScheduleEntries(
    entries: List<EmployeeScheduleEntry>,
    rawQuery: String,
): List<EmployeeScheduleEntry> {
    val query = rawQuery.trim()
    if (query.isEmpty()) return entries
    return entries.filter { entry ->
        entry.teacherName.contains(query, ignoreCase = true) ||
            entry.discipline.contains(query, ignoreCase = true) ||
            entry.groups.contains(query, ignoreCase = true) ||
            entry.scheduleType.contains(query, ignoreCase = true) ||
            entry.schedule.contains(query, ignoreCase = true)
    }
}
