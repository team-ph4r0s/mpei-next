package kekmech.ru.shared.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.ScheduleService
import kekmech.ru.feature_schedule_shared.SearchResult
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.lib_settings.AppLanguage
import kekmech.ru.lib_settings.UserRole
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_theme.theme.ConstrainedContent
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PAGE_COUNT = 4
private const val PAGE_ROLE = 0
private const val PAGE_SEARCH = 1
private const val PAGE_CAMPUS_NOTES = 2
private const val PAGE_BARS_TOOLS = 3

internal const val OnboardingMinQueryLength = 2
private const val SEARCH_DEBOUNCE_MS = 250L
private const val MAX_SEARCH_RESULTS = 5

internal val OnboardingCardShape = RoundedCornerShape(16.dp)
internal val OnboardingInnerBlockShape = RoundedCornerShape(12.dp)
internal val OnboardingRowCardShape = RoundedCornerShape(10.dp)
internal val OnboardingBadgeShape = RoundedCornerShape(6.dp)
internal val OnboardingHairlineWidth = 1.dp
internal val OnboardingMinTouchTarget = 48.dp
private val LanguagePillMinHeight = 32.dp

/**
 * Four-page Compose Multiplatform onboarding flow for MPEI.Hub:
 * 1. Schedule preview & role selector (Student / Staff).
 * 2. Live debounced group/teacher search backed by [scheduleService].
 * 3. Offline campus map & notes schematic preview cards.
 * 4. BARS portal & quick tools schematic preview cards.
 */
@Composable
public fun CmpOnboardingScreen(
    scheduleService: ScheduleService,
    initialRole: UserRole = UserRole.STUDENT,
    initialLanguage: AppLanguage = AppLanguage.SYSTEM,
    onLanguageChange: (AppLanguage) -> Unit = {},
    onComplete: (selected: SelectedSchedule?, role: UserRole, language: AppLanguage) -> Unit,
) {
    val palette = MpeixTheme.palette
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var selectedRole by remember { mutableStateOf(initialRole) }
    var selectedLanguage by remember { mutableStateOf(initialLanguage) }
    var selectedSchedule by remember { mutableStateOf<SelectedSchedule?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchFailed by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }

    val systemLanguage = Locale.current.language
    val isEnglish = when (selectedLanguage) {
        AppLanguage.EN -> true
        AppLanguage.RU -> false
        AppLanguage.SYSTEM -> systemLanguage.equals("en", ignoreCase = true)
    }
    val isFirstPage = pagerState.currentPage == PAGE_ROLE
    val isLastPage = pagerState.currentPage == PAGE_COUNT - 1
    val trimmedQuery = searchQuery.trim()

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != PAGE_SEARCH) {
            focusManager.clearFocus()
        }
    }

    LaunchedEffect(trimmedQuery, retryToken) {
        if (trimmedQuery.length < OnboardingMinQueryLength) {
            searchResults = emptyList()
            isSearching = false
            searchFailed = false
            return@LaunchedEffect
        }
        isSearching = true
        searchFailed = false
        delay(SEARCH_DEBOUNCE_MS)
        try {
            val found = scheduleService.search(trimmedQuery, type = null)
            searchResults = found.take(MAX_SEARCH_RESULTS)
            searchFailed = false
            isSearching = false
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
            searchResults = emptyList()
            searchFailed = true
            isSearching = false
        }
    }

    val finishOnboarding = {
        focusManager.clearFocus()
        onComplete(selectedSchedule, selectedRole, selectedLanguage)
    }

    ConstrainedContent {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingTopBar(
                isEnglish = isEnglish,
                showSkip = !isLastPage,
                onSelectLanguage = { lang ->
                    if (selectedLanguage != lang) {
                        selectedLanguage = lang
                        onLanguageChange(lang)
                    }
                },
                onSkipClick = finishOnboarding,
            )

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                pageSpacing = 16.dp,
                verticalAlignment = Alignment.Top,
            ) { pageIndex ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(4.dp))
                    when (pageIndex) {
                        PAGE_ROLE -> RoleAndSchedulePage(
                            isEnglish = isEnglish,
                            selectedRole = selectedRole,
                            onSelectRole = { selectedRole = it },
                        )

                        PAGE_SEARCH -> ScheduleSearchPage(
                            isEnglish = isEnglish,
                            role = selectedRole,
                            query = searchQuery,
                            results = searchResults,
                            isSearching = isSearching,
                            searchFailed = searchFailed,
                            selectedSchedule = selectedSchedule,
                            onQueryChange = { searchQuery = it },
                            onClearQuery = { searchQuery = "" },
                            onRetry = { retryToken += 1 },
                            onSelectResult = { result ->
                                selectedSchedule = SelectedSchedule(
                                    type = result.type,
                                    name = result.name,
                                )
                                focusManager.clearFocus()
                            },
                            onClearSelection = { selectedSchedule = null },
                        )

                        PAGE_CAMPUS_NOTES -> CampusAndNotesPage(isEnglish = isEnglish)

                        PAGE_BARS_TOOLS -> BarsAndToolsPage(isEnglish = isEnglish)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            PillPagerIndicator(
                pageCount = PAGE_COUNT,
                currentPage = pagerState.currentPage,
                isEnglish = isEnglish,
                onPageSelected = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
            )

            Spacer(modifier = Modifier.height(14.dp))

            OnboardingBottomControls(
                isEnglish = isEnglish,
                isFirstPage = isFirstPage,
                isLastPage = isLastPage,
                onBack = {
                    scope.launch {
                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                    }
                },
                onNext = {
                    if (isLastPage) {
                        finishOnboarding()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Top bar, pager indicator, bottom navigation
// -----------------------------------------------------------------------------

@Composable
private fun OnboardingTopBar(
    isEnglish: Boolean,
    showSkip: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSkipClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = OnboardingMinTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MpeiIcons.Building,
                    contentDescription = null,
                    tint = palette.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = if (isEnglish) "MPEI.Hub" else "МЭИ.Хаб",
                style = MpeixTheme.typography.header4,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        LanguageTogglePill(
            isEnglish = isEnglish,
            onSelectLanguage = onSelectLanguage,
        )

        Spacer(modifier = Modifier.width(4.dp))

        MpeiGhostButton(
            text = if (isEnglish) "Skip" else "Пропустить",
            onClick = onSkipClick,
            enabled = showSkip,
            modifier = Modifier
                .alpha(if (showSkip) 1f else 0f)
                .then(if (!showSkip) Modifier.clearAndSetSemantics {} else Modifier),
        )
    }
}

@Composable
private fun LanguageTogglePill(
    isEnglish: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val palette = MpeixTheme.palette
    val trackShape = RoundedCornerShape(8.dp)
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(vertical = 6.dp)
                .clip(trackShape)
                .background(palette.surfacePlus1)
                .border(OnboardingHairlineWidth, palette.outline, trackShape),
        )
        Row(
            modifier = Modifier.padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LanguageSegment(
                label = "RU",
                active = !isEnglish,
                description = "Русский язык",
                onClick = { onSelectLanguage(AppLanguage.RU) },
            )
            LanguageSegment(
                label = "EN",
                active = isEnglish,
                description = "English language",
                onClick = { onSelectLanguage(AppLanguage.EN) },
            )
        }
    }
}

@Composable
private fun LanguageSegment(
    label: String,
    active: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val interactionSource = remember(label) { MutableInteractionSource() }
    val segmentShape = RoundedCornerShape(6.dp)
    val indication = LocalIndication.current
    Box(
        modifier = Modifier
            .heightIn(min = OnboardingMinTouchTarget)
            .widthIn(min = OnboardingMinTouchTarget)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics {
                selected = active
                contentDescription = description
            }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = LanguagePillMinHeight)
                .widthIn(min = 44.dp)
                .clip(segmentShape)
                .background(if (active) palette.primaryContainer else Color.Transparent)
                .indication(interactionSource = interactionSource, indication = indication)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MpeixTheme.typography.labelNormal.copy(
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (active) palette.onPrimaryContainer else palette.contentVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PillPagerIndicator(
    pageCount: Int,
    currentPage: Int,
    isEnglish: Boolean,
    onPageSelected: (Int) -> Unit,
) {
    val palette = MpeixTheme.palette
    Row(
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isSelected) 24.dp else 6.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "onboardingIndicatorWidth",
            )
            val color by animateColorAsState(
                targetValue = if (isSelected) palette.primary else palette.outline,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "onboardingIndicatorColor",
            )
            val description = if (isEnglish) {
                "Page ${index + 1} of $pageCount"
            } else {
                "Страница ${index + 1} из $pageCount"
            }
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = OnboardingMinTouchTarget, minHeight = OnboardingMinTouchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = { onPageSelected(index) })
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}

@Composable
private fun OnboardingBottomControls(
    isEnglish: Boolean,
    isFirstPage: Boolean,
    isLastPage: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val primaryLabel = when {
        isLastPage && isEnglish -> "Get started"
        isLastPage -> "Начать"
        isEnglish -> "Next"
        else -> "Далее"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!isFirstPage) {
            MpeiSecondaryButton(
                text = if (isEnglish) "Back" else "Назад",
                onClick = onBack,
            )
        }
        MpeiPrimaryButton(
            text = primaryLabel,
            onClick = onNext,
            modifier = Modifier.weight(1f),
        )
    }
}
