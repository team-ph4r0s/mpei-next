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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_client.BarsDirectoryKind
import kekmech.ru.lib_bars_client.BarsPublicService
import kekmech.ru.lib_bars_parser.BarsDirectoryContact
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bpub_cd_back
import kekmech.ru.res_strings_cmp.bpub_cd_clear_search
import kekmech.ru.res_strings_cmp.bpub_cd_refresh
import kekmech.ru.res_strings_cmp.bpub_dir_default_error
import kekmech.ru.res_strings_cmp.bpub_dir_error_title
import kekmech.ru.res_strings_cmp.bpub_dir_kind_coordinators
import kekmech.ru.res_strings_cmp.bpub_dir_kind_sf_responsibles
import kekmech.ru.res_strings_cmp.bpub_dir_offline_banner
import kekmech.ru.res_strings_cmp.bpub_dir_search_empty_subtitle
import kekmech.ru.res_strings_cmp.bpub_dir_search_placeholder
import kekmech.ru.res_strings_cmp.bpub_dir_title
import kekmech.ru.res_strings_cmp.bpub_email_copied
import kekmech.ru.res_strings_cmp.bpub_open_portal
import kekmech.ru.res_strings_cmp.bpub_reset_search
import kekmech.ru.res_strings_cmp.bpub_retry
import kekmech.ru.res_strings_cmp.bpub_search_empty_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val ControlsTopPadding = 12.dp
private val ControlsSpacing = 10.dp
private val ListVerticalPadding = 12.dp
private val ListItemSpacing = 12.dp
private val ActionIconSize = 20.dp
private val ButtonIconSize = 18.dp
private val StateIconSize = 32.dp
private val MinTouchTarget = 48.dp
private val TopActionEndPadding = 4.dp
private val SearchCornerRadius = 12.dp
private val SnackbarBottomPadding = 16.dp

private const val SKELETON_CARD_COUNT = 4
private const val SKELETON_LINES = 3
private const val DISABLED_ALPHA = 0.38f

@Immutable
private data class DirectoryRequest(
    val kind: BarsDirectoryKind,
    val nonce: Int,
    val forceRefresh: Boolean,
)

@Immutable
private sealed interface DirectoryUiState {
    data object Loading : DirectoryUiState

    data class Loaded(
        val contacts: List<BarsDirectoryContact>,
        val fromCache: Boolean,
        val error: String? = null,
    ) : DirectoryUiState

    data class Error(val message: String) : DirectoryUiState
}

/**
 * Unauthenticated BARS contact directory screen for coordinators and SF responsibles.
 *
 * Loads structured contacts via [BarsPublicService.loadDirectory], supports local filtering,
 * shows an offline cache notice when falling back to saved data, and offers a verified handoff
 * into the restricted in-app portal viewer when the remote `icc_report` page is JS-rendered.
 */
@Composable
public fun BarsDirectoryScreen(
    publicService: BarsPublicService,
    onOpenPortal: (url: String, title: String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val defaultErrorMessage = stringResource(Res.string.bpub_dir_default_error)
    val emailCopiedMessage = stringResource(Res.string.bpub_email_copied)
    var selectedKind by remember { mutableStateOf(BarsDirectoryKind.COORDINATORS) }
    val selectedKindLabel = barsDirectoryKindLabel(selectedKind)
    var query by remember { mutableStateOf("") }
    var request by remember {
        mutableStateOf(DirectoryRequest(kind = BarsDirectoryKind.COORDINATORS, nonce = 0, forceRefresh = false))
    }
    var uiState by remember { mutableStateOf<DirectoryUiState>(DirectoryUiState.Loading) }

    LaunchedEffect(request) {
        uiState = DirectoryUiState.Loading
        val result = publicService.loadDirectory(
            kind = request.kind,
            forceRefresh = request.forceRefresh,
        )
        uiState = when {
            result.error != null && result.data.isEmpty() && !result.fromCache ->
                DirectoryUiState.Error(result.error ?: defaultErrorMessage)
            else ->
                DirectoryUiState.Loaded(
                    contacts = result.data,
                    fromCache = result.fromCache,
                    error = result.error,
                )
        }
    }

    val refreshAction: () -> Unit = {
        request = request.copy(nonce = request.nonce + 1, forceRefresh = true)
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
            DirectoryTopBar(
                isLoading = uiState is DirectoryUiState.Loading,
                onBack = onBack,
                onRefresh = refreshAction,
            )
            DirectoryControls(
                selectedKind = selectedKind,
                query = query,
                onSelectKind = { kind ->
                    if (kind != selectedKind) {
                        selectedKind = kind
                        request = DirectoryRequest(kind = kind, nonce = request.nonce + 1, forceRefresh = false)
                    }
                },
                onQueryChange = { query = it },
            )
            DirectoryBody(
                uiState = uiState,
                selectedKind = selectedKind,
                query = query,
                onResetQuery = { query = "" },
                onRetry = refreshAction,
                onOpenPortal = { onOpenPortal(selectedKind.portalUrl, selectedKindLabel) },
                onEmailCopied = onEmailCopied,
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
private fun DirectoryTopBar(
    isLoading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    val palette = MpeixTheme.palette
    TopAppBar(
        title = stringResource(Res.string.bpub_dir_title),
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Back,
                    contentDescription = stringResource(Res.string.bpub_cd_back),
                    modifier = Modifier.size(ActionIconSize),
                    tint = palette.content,
                )
            }
        },
        actions = {
            IconButton(
                onClick = onRefresh,
                enabled = !isLoading,
                modifier = Modifier
                    .padding(end = TopActionEndPadding)
                    .sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Refresh,
                    contentDescription = stringResource(Res.string.bpub_cd_refresh),
                    modifier = Modifier.size(ActionIconSize),
                    tint = if (isLoading) palette.content.copy(alpha = DISABLED_ALPHA) else palette.content,
                )
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        showDivider = true,
    )
}

@Composable
private fun DirectoryControls(
    selectedKind: BarsDirectoryKind,
    query: String,
    onSelectKind: (BarsDirectoryKind) -> Unit,
    onQueryChange: (String) -> Unit,
) {
    val coordinatorsLabel = stringResource(Res.string.bpub_dir_kind_coordinators)
    val sfResponsiblesLabel = stringResource(Res.string.bpub_dir_kind_sf_responsibles)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = ScreenHorizontalPadding,
                end = ScreenHorizontalPadding,
                top = ControlsTopPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(ControlsSpacing),
    ) {
        SegmentedControl(
            options = BarsDirectoryKind.entries,
            selected = selectedKind,
            onSelect = onSelectKind,
            label = { kind ->
                when (kind) {
                    BarsDirectoryKind.COORDINATORS -> coordinatorsLabel
                    BarsDirectoryKind.SF_RESPONSIBLES -> sfResponsiblesLabel
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        DirectorySearchField(
            query = query,
            onQueryChange = onQueryChange,
        )
    }
}

@Composable
private fun DirectorySearchField(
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
        shape = RoundedCornerShape(SearchCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = stringResource(Res.string.bpub_dir_search_placeholder),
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
                tint = palette.contentVariant,
            )
        },
        trailingIcon = if (query.isNotBlank()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = stringResource(Res.string.bpub_cd_clear_search),
                        modifier = Modifier.size(ActionIconSize),
                        tint = palette.contentVariant,
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = directoryTextFieldColors(),
    )
}

@Composable
private fun directoryTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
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
private fun DirectoryBody(
    uiState: DirectoryUiState,
    selectedKind: BarsDirectoryKind,
    query: String,
    onResetQuery: () -> Unit,
    onRetry: () -> Unit,
    onOpenPortal: () -> Unit,
    onEmailCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        DirectoryUiState.Loading -> DirectoryLoadingList(modifier = modifier)
        is DirectoryUiState.Error -> DirectoryErrorContent(
            message = uiState.message,
            onRetry = onRetry,
            onOpenPortal = onOpenPortal,
            modifier = modifier,
        )
        is DirectoryUiState.Loaded -> DirectoryLoadedContent(
            state = uiState,
            selectedKind = selectedKind,
            query = query,
            onResetQuery = onResetQuery,
            onRetry = onRetry,
            onOpenPortal = onOpenPortal,
            onEmailCopied = onEmailCopied,
            modifier = modifier,
        )
    }
}

@Composable
private fun DirectoryLoadingList(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = ScreenHorizontalPadding,
            vertical = ListVerticalPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemSpacing),
        userScrollEnabled = false,
    ) {
        items(SKELETON_CARD_COUNT) {
            MpeiSkeletonCard(lines = SKELETON_LINES)
        }
    }
}

@Composable
private fun DirectoryErrorContent(
    message: String,
    onRetry: () -> Unit,
    onOpenPortal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenHorizontalPadding, vertical = ListVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        MpeiErrorState(
            title = stringResource(Res.string.bpub_dir_error_title),
            message = message,
            retryLabel = stringResource(Res.string.bpub_retry),
            onRetry = onRetry,
            icon = {
                Icon(
                    imageVector = MpeiIcons.Error,
                    contentDescription = null,
                    modifier = Modifier.size(StateIconSize),
                    tint = palette.error,
                )
            },
        )
        MpeiSecondaryButton(
            text = stringResource(Res.string.bpub_open_portal),
            onClick = onOpenPortal,
            leadingIcon = {
                Icon(
                    imageVector = MpeiIcons.ExternalLink,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonIconSize),
                )
            },
        )
    }
}

@Composable
private fun DirectoryLoadedContent(
    state: DirectoryUiState.Loaded,
    selectedKind: BarsDirectoryKind,
    query: String,
    onResetQuery: () -> Unit,
    onRetry: () -> Unit,
    onOpenPortal: () -> Unit,
    onEmailCopied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtered = remember(state.contacts, query) {
        filterDirectoryContacts(contacts = state.contacts, query = query)
    }
    val hasActiveQuery = query.isNotBlank()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = ScreenHorizontalPadding,
            vertical = ListVerticalPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ListItemSpacing),
    ) {
        if (state.fromCache) {
            item(key = "offline_banner") {
                OfflineCacheBanner(message = state.error ?: stringResource(Res.string.bpub_dir_offline_banner))
            }
        }
        if (state.contacts.isEmpty()) {
            item(key = "dynamic_empty") {
                DynamicReportEmptyCard(
                    kindTitle = barsDirectoryKindLabel(selectedKind),
                    onOpenPortal = onOpenPortal,
                    onRetry = onRetry,
                )
            }
            return@LazyColumn
        }
        item(key = "count_summary") {
            DirectoryCountRow(
                filteredCount = filtered.size,
                totalCount = state.contacts.size,
                isFiltered = hasActiveQuery,
            )
        }
        if (filtered.isEmpty()) {
            item(key = "search_empty") {
                MpeiEmptyState(
                    title = stringResource(Res.string.bpub_search_empty_title),
                    subtitle = stringResource(Res.string.bpub_dir_search_empty_subtitle),
                    actionLabel = stringResource(Res.string.bpub_reset_search),
                    onAction = onResetQuery,
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Search,
                            contentDescription = null,
                            modifier = Modifier.size(StateIconSize),
                        )
                    },
                )
            }
            return@LazyColumn
        }
        itemsIndexed(
            items = filtered,
            key = { index, contact -> "${selectedKind.name}:$index:${contact.name}" },
        ) { _, contact ->
            DirectoryContactCard(
                contact = contact,
                onEmailCopied = onEmailCopied,
            )
        }
    }
}

@Composable
private fun barsDirectoryKindLabel(kind: BarsDirectoryKind): String = when (kind) {
    BarsDirectoryKind.COORDINATORS -> stringResource(Res.string.bpub_dir_kind_coordinators)
    BarsDirectoryKind.SF_RESPONSIBLES -> stringResource(Res.string.bpub_dir_kind_sf_responsibles)
}
