@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_client.BarsDirectoryKind
import kekmech.ru.lib_bars_client.BarsPublicService
import kekmech.ru.lib_bars_parser.BarsDirectoryContact
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.launch

private val ScreenHorizontalPadding = 16.dp
private val ControlsTopPadding = 12.dp
private val ControlsSpacing = 10.dp
private val ListVerticalPadding = 12.dp
private val ListItemSpacing = 12.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 14.dp
private val CardContentSpacing = 8.dp
private val HeaderInnerSpacing = 4.dp
private val MetaRowSpacing = 8.dp
private val MetaIconTopOffset = 2.dp
private val BadgeCornerRadius = 6.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 3.dp
private val ChipCornerRadius = 10.dp
private val ChipHorizontalPadding = 12.dp
private val ChipVerticalPadding = 10.dp
private val ChipIconSpacing = 8.dp
private val BannerCornerRadius = 12.dp
private val BannerHorizontalPadding = 12.dp
private val BannerVerticalPadding = 10.dp
private val BannerIconSpacing = 10.dp
private val EmptyCardPadding = 20.dp
private val EmptyCardSpacing = 12.dp
private val EmptyIconContainerSize = 48.dp
private val EmptyIconContainerRadius = 12.dp
private val ActionIconSize = 20.dp
private val InlineIconSize = 16.dp
private val ButtonIconSize = 18.dp
private val StateIconSize = 32.dp
private val MinTouchTarget = 48.dp
private val TopActionEndPadding = 4.dp
private val SearchCornerRadius = 12.dp
private val SnackbarBottomPadding = 16.dp

private const val SKELETON_CARD_COUNT = 4
private const val SKELETON_LINES = 3
private const val TABULAR_NUMS = "tnum"
private const val BANNER_BORDER_ALPHA = 0.35f
private const val OLED_BANNER_BORDER_ALPHA = 0.6f
private const val DISABLED_ALPHA = 0.38f
private const val MAX_PHONE_LENGTH = 40
private const val MIN_PHONE_DIGITS = 3
private const val MAX_PHONE_DIGITS = 15
private const val MAX_NAME_LINES = 2
private const val MAX_DEPARTMENT_LINES = 3
private const val MAX_NOTE_LINES = 3
private const val MAX_BADGE_LINES = 2

private const val SCREEN_TITLE = "Справочник БАРС"
private const val BACK_DESCRIPTION = "Назад"
private const val REFRESH_DESCRIPTION = "Обновить"
private const val CLEAR_SEARCH_DESCRIPTION = "Очистить поиск"
private const val SEARCH_PLACEHOLDER = "Поиск по ФИО, кафедре или контакту"
private const val OFFLINE_BANNER_TEXT = "Нет сети. Показана сохранённая копия справочника."
private const val EMPTY_DYNAMIC_TITLE = "Данные формируются на портале"
private const val EMPTY_DYNAMIC_BODY =
    "Этот отчёт формируется динамически на портале БАРС. Откройте его в защищённом просмотре приложения."
private const val OPEN_PORTAL_LABEL = "Открыть в портале БАРС"
private const val RETRY_LABEL = "Повторить"
private const val SEARCH_EMPTY_TITLE = "Ничего не найдено"
private const val SEARCH_EMPTY_SUBTITLE = "Измените запрос или сбросьте фильтр поиска."
private const val RESET_SEARCH_LABEL = "Сбросить поиск"
private const val ERROR_TITLE = "Не удалось загрузить справочник"
private const val DEFAULT_ERROR_MESSAGE = "Проверьте подключение к сети или откройте отчёт на портале."
private const val COUNT_PREFIX = "Контактов: "
private const val FILTERED_COUNT_PREFIX = "Найдено: "
private const val COUNT_SEPARATOR = " из "
private const val MAILTO_SCHEME = "mailto:"
private const val TEL_SCHEME = "tel:"

private val SAFE_PHONE_CHARS_REGEX = Regex("^[0-9+()\\s-]+$")
private val SAFE_DIALABLE_REGEX = Regex("^\\+?[0-9]{$MIN_PHONE_DIGITS,$MAX_PHONE_DIGITS}$")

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
    var selectedKind by remember { mutableStateOf(BarsDirectoryKind.COORDINATORS) }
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
                DirectoryUiState.Error(result.error ?: DEFAULT_ERROR_MESSAGE)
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
                onOpenPortal = { onOpenPortal(selectedKind.portalUrl, selectedKind.title) },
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
        title = SCREEN_TITLE,
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Back,
                    contentDescription = BACK_DESCRIPTION,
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
                    contentDescription = REFRESH_DESCRIPTION,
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
            label = { kind -> kind.title },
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
                        contentDescription = CLEAR_SEARCH_DESCRIPTION,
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
            title = ERROR_TITLE,
            message = message,
            retryLabel = RETRY_LABEL,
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
            text = OPEN_PORTAL_LABEL,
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
                OfflineCacheBanner(message = state.error ?: OFFLINE_BANNER_TEXT)
            }
        }
        if (state.contacts.isEmpty()) {
            item(key = "dynamic_empty") {
                DynamicReportEmptyCard(
                    kindTitle = selectedKind.title,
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
                    title = SEARCH_EMPTY_TITLE,
                    subtitle = SEARCH_EMPTY_SUBTITLE,
                    actionLabel = RESET_SEARCH_LABEL,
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
private fun OfflineCacheBanner(message: String) {
    val palette = MpeixTheme.palette
    val borderAlpha = if (palette.isOled) OLED_BANNER_BORDER_ALPHA else BANNER_BORDER_ALPHA
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.yellowBgMarkColor,
        border = BorderStroke(CardBorderWidth, palette.yellowMarkColor.copy(alpha = borderAlpha)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BannerHorizontalPadding, vertical = BannerVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(ButtonIconSize),
                tint = palette.yellowMarkColor,
            )
            Text(
                text = message,
                style = MpeixTheme.typography.labelNormal,
                color = palette.yellowMarkColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DirectoryCountRow(
    filteredCount: Int,
    totalCount: Int,
    isFiltered: Boolean,
) {
    val palette = MpeixTheme.palette
    val label = if (isFiltered) {
        "$FILTERED_COUNT_PREFIX$filteredCount$COUNT_SEPARATOR$totalCount"
    } else {
        "$COUNT_PREFIX$totalCount"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MetaRowSpacing),
    ) {
        Icon(
            imageVector = MpeiIcons.Group,
            contentDescription = null,
            modifier = Modifier.size(InlineIconSize),
            tint = palette.contentVariant,
        )
        Text(
            text = label,
            style = MpeixTheme.typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMS),
            color = palette.contentVariant,
        )
    }
}

@Composable
private fun DynamicReportEmptyCard(
    kindTitle: String,
    onOpenPortal: () -> Unit,
    onRetry: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EmptyCardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EmptyCardSpacing),
        ) {
            Box(
                modifier = Modifier
                    .size(EmptyIconContainerSize)
                    .background(
                        color = palette.primaryContainer,
                        shape = RoundedCornerShape(EmptyIconContainerRadius),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MpeiIcons.Info,
                    contentDescription = null,
                    modifier = Modifier.size(ActionIconSize),
                    tint = palette.onPrimaryContainer,
                )
            }
            Text(
                text = kindTitle,
                style = typography.labelNormal,
                color = palette.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = EMPTY_DYNAMIC_TITLE,
                style = typography.header4,
                color = palette.content,
                textAlign = TextAlign.Center,
            )
            Text(
                text = EMPTY_DYNAMIC_BODY,
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
            MpeiPrimaryButton(
                text = OPEN_PORTAL_LABEL,
                onClick = onOpenPortal,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = MpeiIcons.ExternalLink,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonIconSize),
                    )
                },
            )
            MpeiGhostButton(
                text = RETRY_LABEL,
                onClick = onRetry,
            )
        }
    }
}

@Composable
private fun DirectoryContactCard(
    contact: BarsDirectoryContact,
    onEmailCopied: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val uriHandler = LocalUriHandler.current
    val safeEmail = remember(contact.email) { validateSafeEmail(contact.email) }
    val safeTelUri = remember(contact.phone) { extractSafeTelUri(contact.phone) }
    val rawPhone = contact.phone?.trim()?.takeIf { it.isNotEmpty() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardContentSpacing),
        ) {
            ContactHeader(name = contact.name, role = contact.role)
            if (contact.department.isNotBlank()) {
                ContactMetaRow(
                    icon = MpeiIcons.Building,
                    text = contact.department,
                    maxLines = MAX_DEPARTMENT_LINES,
                )
            }
            val note = contact.note?.trim().orEmpty()
            if (note.isNotEmpty()) {
                ContactMetaRow(
                    icon = MpeiIcons.Info,
                    text = note,
                    maxLines = MAX_NOTE_LINES,
                )
            }
            ContactActionsBlock(
                safeEmail = safeEmail,
                rawPhone = rawPhone,
                safeTelUri = safeTelUri,
                onEmailCopied = onEmailCopied,
                onOpenUri = { uri -> runCatching { uriHandler.openUri(uri) } },
            )
        }
    }
}

@Composable
private fun ContactHeader(name: String, role: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(HeaderInnerSpacing)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(MetaRowSpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.Person,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = MetaIconTopOffset)
                    .size(InlineIconSize),
                tint = palette.primary,
            )
            Text(
                text = name,
                style = typography.paragraphBigAccent,
                color = palette.content,
                maxLines = MAX_NAME_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (role.isNotBlank()) {
            RoleBadge(role = role)
        }
    }
}

@Composable
private fun RoleBadge(role: String) {
    val palette = MpeixTheme.palette
    Surface(
        shape = RoundedCornerShape(BadgeCornerRadius),
        color = palette.primaryContainer,
    ) {
        Text(
            text = role,
            style = MpeixTheme.typography.labelNormal,
            color = palette.onPrimaryContainer,
            maxLines = MAX_BADGE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = BadgeHorizontalPadding,
                vertical = BadgeVerticalPadding,
            ),
        )
    }
}

@Composable
private fun ContactMetaRow(
    icon: ImageVector,
    text: String,
    maxLines: Int,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(MetaRowSpacing),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(top = MetaIconTopOffset)
                .size(InlineIconSize),
            tint = palette.contentVariant,
        )
        Text(
            text = text,
            style = MpeixTheme.typography.paragraphNormal,
            color = palette.contentVariant,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ContactActionsBlock(
    safeEmail: String?,
    rawPhone: String?,
    safeTelUri: String?,
    onEmailCopied: (String) -> Unit,
    onOpenUri: (String) -> Unit,
) {
    if (safeEmail == null && rawPhone == null) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CardContentSpacing),
    ) {
        if (safeEmail != null) {
            EmailCopyChip(
                email = safeEmail,
                onCopied = onEmailCopied,
                onOpenMailto = { validated -> onOpenUri("$MAILTO_SCHEME$validated") },
                fullWidth = true,
            )
        }
        if (rawPhone != null && safeTelUri != null) {
            ContactActionChip(
                label = rawPhone,
                tabularNums = true,
                onClick = { onOpenUri(safeTelUri) },
            )
        } else if (rawPhone != null) {
            Text(
                text = rawPhone,
                style = MpeixTheme.typography.paragraphNormal.copy(fontFeatureSettings = TABULAR_NUMS),
                color = MpeixTheme.palette.contentVariant,
            )
        }
    }
}

@Composable
private fun ContactActionChip(
    label: String,
    tabularNums: Boolean,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val textStyle = if (tabularNums) {
        MpeixTheme.typography.labelBig.copy(fontFeatureSettings = TABULAR_NUMS)
    } else {
        MpeixTheme.typography.labelBig
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(ChipCornerRadius),
        color = palette.surfacePlus2,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChipHorizontalPadding, vertical = ChipVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChipIconSpacing),
        ) {
            Text(
                text = label,
                style = textStyle,
                color = palette.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = MpeiIcons.ExternalLink,
                contentDescription = null,
                modifier = Modifier.size(InlineIconSize),
                tint = palette.primary,
            )
        }
    }
}

private fun filterDirectoryContacts(
    contacts: List<BarsDirectoryContact>,
    query: String,
): List<BarsDirectoryContact> {
    val normalized = query.trim().lowercase()
    if (normalized.isEmpty()) return contacts
    return contacts.filter { contact ->
        contact.name.lowercase().contains(normalized) ||
            contact.department.lowercase().contains(normalized) ||
            contact.role.lowercase().contains(normalized) ||
            contact.email?.lowercase()?.contains(normalized) == true ||
            contact.phone?.lowercase()?.contains(normalized) == true ||
            contact.note?.lowercase()?.contains(normalized) == true
    }
}

private fun extractSafeTelUri(raw: String?): String? {
    val candidate = raw?.trim()?.takeIf { it.isNotEmpty() && it.length <= MAX_PHONE_LENGTH }
        ?: return null
    if (!SAFE_PHONE_CHARS_REGEX.matches(candidate)) return null
    val dialable = StringBuilder()
    for (ch in candidate) {
        when {
            ch == '+' && dialable.isEmpty() -> dialable.append(ch)
            ch == '+' -> return null
            ch in '0'..'9' -> dialable.append(ch)
        }
    }
    val normalized = dialable.toString()
    return if (SAFE_DIALABLE_REGEX.matches(normalized)) "$TEL_SCHEME$normalized" else null
}
