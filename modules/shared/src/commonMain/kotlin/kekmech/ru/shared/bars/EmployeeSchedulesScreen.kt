@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kekmech.ru.lib_bars_client.BarsPublicService
import kekmech.ru.lib_bars_parser.BarsInstitute
import kekmech.ru.lib_bars_parser.EmployeeScheduleEntry
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bpub_cd_back
import kekmech.ru.res_strings_cmp.bpub_cd_clear_search
import kekmech.ru.res_strings_cmp.bpub_cd_refresh
import kekmech.ru.res_strings_cmp.bpub_email_copied
import kekmech.ru.res_strings_cmp.bpub_emp_empty_subtitle
import kekmech.ru.res_strings_cmp.bpub_emp_empty_title
import kekmech.ru.res_strings_cmp.bpub_emp_fallback_error
import kekmech.ru.res_strings_cmp.bpub_emp_search_empty_subtitle
import kekmech.ru.res_strings_cmp.bpub_emp_search_placeholder
import kekmech.ru.res_strings_cmp.bpub_emp_title
import kekmech.ru.res_strings_cmp.bpub_search_empty_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val FilterTopPadding = 10.dp
private val SearchTopPadding = 8.dp
private val SearchBottomPadding = 8.dp
private val BannerVerticalPadding = 4.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 8.dp
private val InputCornerRadius = 12.dp
private val HairlineWidth = 1.dp
private val ActionIconSize = 18.dp
private val TopIconSize = 20.dp
private val MinTouchTarget = 48.dp
private val SnackbarBottomPadding = 16.dp

private const val PREFERRED_INSTITUTE_NAME = "ИнЭИ"
private const val EMPLOYEE_SCHEDULE_PATH = "/bars_web/Open/EmployeeSchedule/Schedule"
private const val BADGE_MAX_LINES = 1
private const val MAILTO_SCHEME = "mailto:"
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
    val screenTitle = stringResource(Res.string.bpub_emp_title)
    val fallbackErrorMessage = stringResource(Res.string.bpub_emp_fallback_error)
    val emailCopiedMessage = stringResource(Res.string.bpub_email_copied)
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
                    institutesError = error.message ?: fallbackErrorMessage,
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
                    entriesError = error.message ?: fallbackErrorMessage,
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
        onOpenPortal(EmployeeSchedulePortalUrl, screenTitle)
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
                message = emailCopiedMessage,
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
        title = stringResource(Res.string.bpub_emp_title),
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Back,
                    contentDescription = stringResource(Res.string.bpub_cd_back),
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
                    contentDescription = stringResource(Res.string.bpub_cd_refresh),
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
                text = stringResource(Res.string.bpub_emp_search_placeholder),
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
                        contentDescription = stringResource(Res.string.bpub_cd_clear_search),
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
            title = stringResource(Res.string.bpub_emp_empty_title),
            subtitle = stringResource(Res.string.bpub_emp_empty_subtitle),
            onOpenPortal = onOpenPortal,
            onClearQuery = null,
            modifier = modifier,
        )
        filteredEntries.isEmpty() -> ScheduleEmptyView(
            title = stringResource(Res.string.bpub_search_empty_title),
            subtitle = stringResource(Res.string.bpub_emp_search_empty_subtitle, searchQuery.trim()),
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
