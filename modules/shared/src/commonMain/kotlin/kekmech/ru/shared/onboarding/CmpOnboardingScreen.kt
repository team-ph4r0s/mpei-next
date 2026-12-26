package kekmech.ru.shared.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.ScheduleService
import kekmech.ru.feature_schedule_shared.ScheduleType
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

private const val MIN_QUERY_LENGTH = 2
private const val SEARCH_DEBOUNCE_MS = 250L
private const val MAX_SEARCH_RESULTS = 5

private val CardShape = RoundedCornerShape(16.dp)
private val InnerBlockShape = RoundedCornerShape(12.dp)
private val RowCardShape = RoundedCornerShape(10.dp)
private val BadgeShape = RoundedCornerShape(6.dp)
private val HairlineWidth = 1.dp
private val MinTouchTarget = 48.dp
private val LanguagePillMinHeight = 32.dp
private val TimeColumnMinWidth = 42.dp
private val ToolPreviewTileMinHeight = 64.dp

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
        if (trimmedQuery.length < MIN_QUERY_LENGTH) {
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
            .heightIn(min = MinTouchTarget),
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
                .border(HairlineWidth, palette.outline, trackShape),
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
            .heightIn(min = MinTouchTarget)
            .widthIn(min = MinTouchTarget)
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
                    .sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget)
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

// -----------------------------------------------------------------------------
// Shared page chrome & card header
// -----------------------------------------------------------------------------

@Composable
private fun PageHeading(
    title: String,
    subtitle: String,
) {
    val palette = MpeixTheme.palette
    Spacer(modifier = Modifier.height(20.dp))
    Text(
        text = title,
        style = MpeixTheme.typography.header3,
        color = palette.content,
        textAlign = TextAlign.Center,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = subtitle,
        style = MpeixTheme.typography.paragraphNormal,
        color = palette.contentVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun SchematicCardShell(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = palette.surface,
        border = BorderStroke(HairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content,
    )
}

@Composable
private fun CardHeaderRow(
    icon: ImageVector,
    title: String,
    badge: String,
    badgeContainerColor: Color = MpeixTheme.palette.surfacePlus2,
    badgeContentColor: Color = MpeixTheme.palette.contentVariant,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = title,
            style = MpeixTheme.typography.paragraphNormalAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(BadgeShape)
                .background(badgeContainerColor)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = badge,
                style = MpeixTheme.typography.labelMini,
                color = badgeContentColor,
                maxLines = 1,
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Page 1: Schedule schematic & role selector
// -----------------------------------------------------------------------------

private val WeekDaysRu = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val WeekDaysEn = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
private val WeekNumbers = listOf("12", "13", "14", "15", "16", "17", "18")

@Composable
private fun RoleAndSchedulePage(
    isEnglish: Boolean,
    selectedRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
) {
    ScheduleSchematicCard(isEnglish = isEnglish)
    PageHeading(
        title = if (isEnglish) "Schedule & your role" else "Расписание и ваша роль",
        subtitle = if (isEnglish) {
            "Viewed timetables stay available offline. Pick your role to tailor quick tools."
        } else {
            "Просмотренное расписание работает без сети. Выберите роль для быстрой настройки."
        },
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RoleSelectorCard(
            title = if (isEnglish) "Student" else "Студент",
            subtitle = if (isEnglish) "Group & classes" else "Группа и пары",
            icon = MpeiIcons.Group,
            selected = selectedRole == UserRole.STUDENT,
            onClick = { onSelectRole(UserRole.STUDENT) },
            modifier = Modifier.weight(1f),
        )
        RoleSelectorCard(
            title = if (isEnglish) "Staff" else "Сотрудник",
            subtitle = if (isEnglish) "Faculty & rooms" else "Кафедра и графики",
            icon = MpeiIcons.Person,
            selected = selectedRole == UserRole.STAFF,
            onClick = { onSelectRole(UserRole.STAFF) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ScheduleSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val days = if (isEnglish) WeekDaysEn else WeekDaysRu
    SchematicCardShell {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Schedule,
                title = if (isEnglish) "Schedule & rooms" else "Расписание и аудитории",
                badge = if (isEnglish) "Odd week" else "Нечётная",
                badgeContainerColor = palette.primaryContainer,
                badgeContentColor = palette.onPrimaryContainer,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                days.forEachIndexed { index, label ->
                    val isSelected = index == 2
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) palette.primary else palette.surfacePlus1)
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = label,
                            style = MpeixTheme.typography.labelMini,
                            color = if (isSelected) palette.contentAccent else palette.contentVariant,
                            maxLines = 1,
                        )
                        Text(
                            text = WeekNumbers[index],
                            style = MpeixTheme.typography.numericSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isSelected) palette.contentAccent else palette.content,
                            maxLines = 1,
                        )
                    }
                }
            }
            LessonSchematicRow(
                startTime = "09:20",
                endTime = "10:55",
                subject = if (isEnglish) "Electrical Engineering" else "Электротехника",
                meta = if (isEnglish) "Lecture · G-204" else "Лекция · Г-204",
                tag = if (isEnglish) "Dept. TOE" else "Каф. ТОЭ",
                accentColor = palette.classesTypeLecture,
                accentBgColor = palette.classesTypeLectureBg,
            )
            LessonSchematicRow(
                startTime = "11:10",
                endTime = "12:45",
                subject = if (isEnglish) "Applied Mathematics" else "Высшая математика",
                meta = if (isEnglish) "Practice · B-407" else "Практика · Б-407",
                tag = if (isEnglish) "Dept. VM" else "Каф. ВМ",
                accentColor = palette.classesTypePractice,
                accentBgColor = palette.classesTypePracticeBg,
            )
        }
    }
}

@Composable
private fun LessonSchematicRow(
    startTime: String,
    endTime: String,
    subject: String,
    meta: String,
    tag: String,
    accentColor: Color,
    accentBgColor: Color,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RowCardShape)
            .background(palette.surfacePlus1)
            .border(HairlineWidth, palette.outline, RowCardShape)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(min = TimeColumnMinWidth),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = startTime,
                style = MpeixTheme.typography.numericSmall,
                color = palette.content,
                maxLines = 1,
            )
            Text(
                text = endTime,
                style = MpeixTheme.typography.labelMini,
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = subject,
                style = MpeixTheme.typography.labelBig,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = MpeixTheme.typography.labelNormal,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(BadgeShape)
                .background(accentBgColor)
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = tag,
                style = MpeixTheme.typography.labelMini,
                color = accentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RoleSelectorCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val containerColor = if (selected) palette.primaryContainer else palette.surface
    val borderColor = if (selected) palette.primary else palette.outline
    val borderWidth = if (selected) 1.5.dp else HairlineWidth

    Surface(
        onClick = onClick,
        shape = InnerBlockShape,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .heightIn(min = 84.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) palette.primary else palette.surfacePlus2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) palette.contentAccent else palette.contentVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Check,
                            contentDescription = null,
                            tint = palette.contentAccent,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MpeixTheme.typography.paragraphNormalAccent,
                    color = if (selected) palette.onPrimaryContainer else palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MpeixTheme.typography.labelNormal,
                    color = if (selected) palette.onPrimaryContainer.copy(alpha = 0.85f) else palette.contentVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Page 2: Live schedule search with geometric preview card
// -----------------------------------------------------------------------------

@Composable
private fun ScheduleSearchPage(
    isEnglish: Boolean,
    role: UserRole,
    query: String,
    results: List<SearchResult>,
    isSearching: Boolean,
    searchFailed: Boolean,
    selectedSchedule: SelectedSchedule?,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onRetry: () -> Unit,
    onSelectResult: (SearchResult) -> Unit,
    onClearSelection: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val focusManager = LocalFocusManager.current
    val trimmed = query.trim()

    if (trimmed.length < MIN_QUERY_LENGTH) {
        SearchSchematicCard(isEnglish = isEnglish, role = role)
    } else {
        LiveSearchResultsCard(
            isEnglish = isEnglish,
            results = results,
            isSearching = isSearching,
            searchFailed = searchFailed,
            selectedSchedule = selectedSchedule,
            onRetry = onRetry,
            onSelectResult = onSelectResult,
        )
    }

    PageHeading(
        title = if (isEnglish) "Find your schedule" else "Найдите своё расписание",
        subtitle = if (isEnglish) {
            "Search for a study group or lecturer, or skip and pick it later."
        } else {
            "Введите группу или фамилию преподавателя. Этот шаг можно пропустить."
        },
    )

    Spacer(modifier = Modifier.height(14.dp))

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(
                text = when {
                    isEnglish && role == UserRole.STAFF -> "Department name or last name"
                    isEnglish -> "e.g. A-01-22 or last name"
                    role == UserRole.STAFF -> "Фамилия или кафедра"
                    else -> "Например, А-01-22 или фамилия"
                },
                style = MpeixTheme.typography.paragraphNormal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = MpeiIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClearQuery) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = if (isEnglish) "Clear search" else "Очистить поиск",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        shape = RowCardShape,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = palette.outline,
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            focusedTextColor = palette.content,
            unfocusedTextColor = palette.content,
            cursorColor = palette.primary,
            focusedPlaceholderColor = palette.contentDisabled,
            unfocusedPlaceholderColor = palette.contentDisabled,
            focusedLeadingIconColor = palette.primary,
            unfocusedLeadingIconColor = palette.contentVariant,
            focusedTrailingIconColor = palette.contentVariant,
            unfocusedTrailingIconColor = palette.contentVariant,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = Modifier.fillMaxWidth(),
    )

    if (selectedSchedule != null) {
        Spacer(modifier = Modifier.height(10.dp))
        SelectedScheduleBanner(
            selected = selectedSchedule,
            isEnglish = isEnglish,
            onClear = onClearSelection,
        )
    }
}

@Composable
private fun SearchSchematicCard(
    isEnglish: Boolean,
    role: UserRole,
) {
    val palette = MpeixTheme.palette
    SchematicCardShell {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Search,
                title = if (isEnglish) "Quick schedule search" else "Быстрый поиск расписания",
                badge = if (isEnglish) "Live" else "Онлайн",
                badgeContainerColor = palette.greenBgMarkColor,
                badgeContentColor = palette.greenMarkColor,
            )
            // Schematic query bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RowCardShape)
                    .background(palette.surfacePlus1)
                    .border(HairlineWidth, palette.outline, RowCardShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = MpeiIcons.Search,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = when {
                        isEnglish && role == UserRole.STAFF -> "Dept. sample"
                        isEnglish -> "A-01-22"
                        role == UserRole.STAFF -> "Кафедра ВМ"
                        else -> "А-01-22"
                    },
                    style = MpeixTheme.typography.labelBig,
                    color = palette.content,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier
                        .size(width = 2.dp, height = 14.dp)
                        .background(palette.primary),
                )
            }
            SchematicSearchSampleRow(
                icon = MpeiIcons.Group,
                title = if (isEnglish) "Study group" else "Учебная группа",
                subtitle = if (isEnglish) "Bachelor · Institute sample" else "Бакалавриат · пример группы",
                badge = if (isEnglish) "Group" else "Группа",
            )
            SchematicSearchSampleRow(
                icon = MpeiIcons.Person,
                title = if (isEnglish) "Faculty schedule" else "Расписание преподавателя",
                subtitle = if (isEnglish) "Department & room timetable" else "Кафедра и аудитории",
                badge = if (isEnglish) "Staff" else "Сотрудник",
            )
        }
    }
}

@Composable
private fun SchematicSearchSampleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RowCardShape)
            .background(palette.surfacePlus1)
            .border(HairlineWidth, palette.outline, RowCardShape)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(palette.surfacePlus2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(15.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MpeixTheme.typography.labelBig,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MpeixTheme.typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(BadgeShape)
                .background(palette.surfacePlus2)
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = badge,
                style = MpeixTheme.typography.labelMini,
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LiveSearchResultsCard(
    isEnglish: Boolean,
    results: List<SearchResult>,
    isSearching: Boolean,
    searchFailed: Boolean,
    selectedSchedule: SelectedSchedule?,
    onRetry: () -> Unit,
    onSelectResult: (SearchResult) -> Unit,
) {
    val palette = MpeixTheme.palette
    SchematicCardShell {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Search,
                title = if (isEnglish) "Search results" else "Результаты поиска",
                badge = if (isSearching) {
                    if (isEnglish) "Loading" else "Поиск"
                } else {
                    results.size.toString()
                },
            )
            when {
                isSearching -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        color = palette.primary,
                        strokeWidth = 2.5.dp,
                    )
                }

                searchFailed -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isEnglish) {
                            "Could not load search results. Check your connection."
                        } else {
                            "Не удалось загрузить результаты. Проверьте сеть."
                        },
                        style = MpeixTheme.typography.paragraphNormal,
                        color = palette.error,
                        textAlign = TextAlign.Center,
                    )
                    MpeiSecondaryButton(
                        text = if (isEnglish) "Retry" else "Повторить",
                        onClick = onRetry,
                        leadingIcon = {
                            Icon(
                                imageVector = MpeiIcons.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }

                results.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isEnglish) "Nothing found" else "Ничего не найдено",
                        style = MpeixTheme.typography.paragraphNormal,
                        color = palette.contentVariant,
                    )
                }

                else -> results.forEach { result ->
                    val isSelected = selectedSchedule != null &&
                        selectedSchedule.type == result.type &&
                        selectedSchedule.name == result.name
                    SearchResultRow(
                        result = result,
                        isEnglish = isEnglish,
                        selected = isSelected,
                        onClick = { onSelectResult(result) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    result: SearchResult,
    isEnglish: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typeLabel = when (result.type) {
        ScheduleType.GROUP -> if (isEnglish) "Group" else "Группа"
        ScheduleType.PERSON -> if (isEnglish) "Lecturer" else "Преподаватель"
    }
    val meta = listOf(typeLabel, result.description)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RowCardShape)
            .background(if (selected) palette.primaryContainer else palette.surfacePlus1)
            .border(
                width = if (selected) 1.5.dp else HairlineWidth,
                color = if (selected) palette.primary else palette.outline,
                shape = RowCardShape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (result.type == ScheduleType.GROUP) MpeiIcons.Group else MpeiIcons.Person,
            contentDescription = null,
            tint = if (selected) palette.onPrimaryContainer else palette.contentVariant,
            modifier = Modifier.size(18.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = result.name,
                style = MpeixTheme.typography.labelBig,
                color = if (selected) palette.onPrimaryContainer else palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = MpeixTheme.typography.labelNormal,
                color = if (selected) palette.onPrimaryContainer.copy(alpha = 0.85f) else palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = MpeiIcons.Check,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SelectedScheduleBanner(
    selected: SelectedSchedule,
    isEnglish: Boolean,
    onClear: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val kindLabel = when (selected.type) {
        ScheduleType.GROUP -> if (isEnglish) "Group" else "Группа"
        ScheduleType.PERSON -> if (isEnglish) "Lecturer" else "Преподаватель"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RowCardShape)
            .background(palette.primaryContainer)
            .border(HairlineWidth, palette.primary, RowCardShape)
            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = MpeiIcons.Check,
            contentDescription = null,
            tint = palette.onPrimaryContainer,
            modifier = Modifier.size(16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = selected.name,
                style = MpeixTheme.typography.labelBig,
                color = palette.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isEnglish) "Selected · $kindLabel" else "Выбрано · $kindLabel",
                style = MpeixTheme.typography.labelMini,
                color = palette.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 1,
            )
        }
        IconButton(onClick = onClear) {
            Icon(
                imageVector = MpeiIcons.Close,
                contentDescription = if (isEnglish) "Remove selection" else "Сбросить выбор",
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Page 3: Campus map & offline notes schematic preview cards
// -----------------------------------------------------------------------------

@Immutable
private data class BuildingPinSpec(
    val labelRu: String,
    val labelEn: String,
    val xFraction: Float,
    val yFraction: Float,
    val selected: Boolean = false,
)

private val CampusBuildingPins = listOf(
    BuildingPinSpec(labelRu = "Г", labelEn = "G", xFraction = 0.24f, yFraction = 0.30f, selected = true),
    BuildingPinSpec(labelRu = "Б", labelEn = "B", xFraction = 0.50f, yFraction = 0.42f),
    BuildingPinSpec(labelRu = "А", labelEn = "A", xFraction = 0.74f, yFraction = 0.27f),
    BuildingPinSpec(labelRu = "Э", labelEn = "E", xFraction = 0.67f, yFraction = 0.72f),
)

@Immutable
private data class NoteRowSpec(
    val title: String,
    val lessonTag: String,
    val completed: Boolean,
)

@Composable
private fun CampusAndNotesPage(isEnglish: Boolean) {
    MapSchematicCard(isEnglish = isEnglish)
    Spacer(modifier = Modifier.height(10.dp))
    NotesSchematicCard(isEnglish = isEnglish)
    PageHeading(
        title = if (isEnglish) "Campus map & offline notes" else "Карта кампуса и заметки",
        subtitle = if (isEnglish) {
            "Find buildings, rooms and routes in Lefortovo and keep class notes offline."
        } else {
            "Корпуса и маршруты Лефортово, а также конспекты к парам прямо без интернета."
        },
    )
}

@Composable
private fun MapSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    SchematicCardShell {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Map,
                title = if (isEnglish) "Offline campus map" else "Офлайн-карта кампуса",
                badge = if (isEnglish) "Lefortovo" else "Лефортово",
                badgeContainerColor = palette.primaryContainer,
                badgeContentColor = palette.onPrimaryContainer,
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(InnerBlockShape)
                    .background(palette.surfacePlus1)
                    .border(HairlineWidth, palette.outline, InnerBlockShape),
            ) {
                val gridColor = palette.outline.copy(alpha = 0.45f)
                val roadColor = palette.surface
                val roadBorderColor = palette.outline
                val blockColor = palette.surfacePlus3
                val routeColor = palette.primary

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val gridStep = 26.dp.toPx()

                    var x = gridStep
                    while (x < w) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                        x += gridStep
                    }
                    var y = gridStep
                    while (y < h) {
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                        y += gridStep
                    }

                    val hRoadY = h * 0.56f
                    val vRoadX = w * 0.37f
                    drawLine(roadBorderColor, Offset(0f, hRoadY), Offset(w, hRoadY), 11.dp.toPx())
                    drawLine(roadBorderColor, Offset(vRoadX, 0f), Offset(vRoadX, h), 11.dp.toPx())
                    drawLine(roadColor, Offset(0f, hRoadY), Offset(w, hRoadY), 9.dp.toPx())
                    drawLine(roadColor, Offset(vRoadX, 0f), Offset(vRoadX, h), 9.dp.toPx())

                    val blockStroke = Stroke(width = 1.dp.toPx())
                    val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    val footprints = listOf(
                        Offset(w * 0.14f, h * 0.16f) to Size(w * 0.19f, h * 0.30f),
                        Offset(w * 0.42f, h * 0.22f) to Size(w * 0.19f, h * 0.26f),
                        Offset(w * 0.65f, h * 0.13f) to Size(w * 0.21f, h * 0.28f),
                        Offset(w * 0.48f, h * 0.64f) to Size(w * 0.32f, h * 0.24f),
                    )
                    footprints.forEach { (topLeft, blockSize) ->
                        drawRoundRect(blockColor, topLeft, blockSize, corner)
                        drawRoundRect(roadBorderColor, topLeft, blockSize, corner, style = blockStroke)
                    }

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
                    val pG = Offset(w * 0.24f, h * 0.30f)
                    val pB = Offset(w * 0.50f, h * 0.42f)
                    val pE = Offset(w * 0.67f, h * 0.72f)
                    drawLine(routeColor, pG, pB, 2.dp.toPx(), StrokeCap.Round, pathEffect = dashEffect)
                    drawLine(routeColor, pB, pE, 2.dp.toPx(), StrokeCap.Round, pathEffect = dashEffect)
                }

                val boxWidth = maxWidth
                val boxHeight = maxHeight
                CampusBuildingPins.forEach { pin ->
                    val pinSize = if (pin.selected) 28.dp else 24.dp
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (boxWidth * pin.xFraction) - (pinSize / 2),
                                y = (boxHeight * pin.yFraction) - (pinSize / 2),
                            )
                            .size(pinSize)
                            .clip(CircleShape)
                            .background(if (pin.selected) palette.primary else palette.surface)
                            .border(
                                width = if (pin.selected) 2.dp else 1.dp,
                                color = if (pin.selected) palette.primaryContainer else palette.outline,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isEnglish) pin.labelEn else pin.labelRu,
                            style = MpeixTheme.typography.labelNormal.copy(fontWeight = FontWeight.Bold),
                            color = if (pin.selected) palette.contentAccent else palette.content,
                            maxLines = 1,
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = MpeiIcons.Location,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (isEnglish) "Krasnokazarmennaya St., 14" else "Красноказарменная ул., 14",
                    style = MpeixTheme.typography.labelNormal,
                    color = palette.contentVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (isEnglish) "4 buildings" else "4 корпуса",
                    style = MpeixTheme.typography.numericSmall,
                    color = palette.content,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NotesSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val notes = listOf(
        NoteRowSpec(
            title = if (isEnglish) "Lab report summary" else "Отчёт по лабораторной работе",
            lessonTag = if (isEnglish) "Physics · V-302" else "Физика · В-302",
            completed = true,
        ),
        NoteRowSpec(
            title = if (isEnglish) "Lecture notes & problem set" else "Конспект и задачи к семинару",
            lessonTag = if (isEnglish) "Mathematics · B-407" else "Высшая математика · Б-407",
            completed = false,
        ),
    )

    SchematicCardShell {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MpeiIcons.Note,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = if (isEnglish) "Offline notes" else "Офлайн-заметки",
                    style = MpeixTheme.typography.paragraphNormalAccent,
                    color = palette.content,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(BadgeShape)
                        .background(palette.surfacePlus2)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = MpeiIcons.WifiOff,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = if (isEnglish) "Local" else "На устройстве",
                        style = MpeixTheme.typography.labelMini,
                        color = palette.contentVariant,
                        maxLines = 1,
                    )
                }
            }
            notes.forEach { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RowCardShape)
                        .background(palette.surfacePlus1)
                        .border(HairlineWidth, palette.outline, RowCardShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (note.completed) palette.greenBgMarkColor else palette.surface)
                            .border(
                                width = 1.5.dp,
                                color = if (note.completed) palette.greenMarkColor else palette.primary,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (note.completed) {
                            Icon(
                                imageVector = MpeiIcons.Check,
                                contentDescription = null,
                                tint = palette.greenMarkColor,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = note.title,
                            style = MpeixTheme.typography.labelBig.copy(
                                textDecoration = if (note.completed) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                },
                            ),
                            color = if (note.completed) palette.contentVariant else palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = note.lessonTag,
                            style = MpeixTheme.typography.labelNormal,
                            color = palette.contentVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Page 4: BARS portal & quick tools schematic preview
// -----------------------------------------------------------------------------

@Immutable
private data class BarsRowSpec(
    val subject: String,
    val percent: Int,
    val barColor: Color,
    val pillBgColor: Color,
    val pillTextColor: Color,
)

@Immutable
private data class QuickToolPreviewSpec(
    val title: String,
    val icon: ImageVector,
)

@Composable
private fun BarsAndToolsPage(isEnglish: Boolean) {
    BarsSchematicCard(isEnglish = isEnglish)
    Spacer(modifier = Modifier.height(10.dp))
    QuickToolsPreviewGrid(isEnglish = isEnglish)
    PageHeading(
        title = if (isEnglish) "BARS portal & quick tools" else "Портал БАРС и инструменты",
        subtitle = if (isEnglish) {
            "Track checkpoints, attendance and open campus tools in a single tap."
        } else {
            "Успеваемость, контрольные точки и быстрый доступ к нужным сервисам."
        },
    )
}

@Composable
private fun BarsSchematicCard(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val rows = listOf(
        BarsRowSpec(
            subject = if (isEnglish) "Circuit Theory" else "Теория цепей",
            percent = 92,
            barColor = palette.greenMarkColor,
            pillBgColor = palette.greenBgMarkColor,
            pillTextColor = palette.greenMarkColor,
        ),
        BarsRowSpec(
            subject = if (isEnglish) "Physics" else "Физика",
            percent = 86,
            barColor = palette.primary,
            pillBgColor = palette.primaryContainer,
            pillTextColor = palette.onPrimaryContainer,
        ),
        BarsRowSpec(
            subject = if (isEnglish) "Computer Science" else "Информатика",
            percent = 78,
            barColor = palette.yellowMarkColor,
            pillBgColor = palette.yellowBgMarkColor,
            pillTextColor = palette.yellowMarkColor,
        ),
    )

    SchematicCardShell {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            CardHeaderRow(
                icon = MpeiIcons.Bars,
                title = if (isEnglish) "BARS" else "БАРС",
                badge = "85%",
                badgeContainerColor = palette.greenBgMarkColor,
                badgeContentColor = palette.greenMarkColor,
            )
            rows.forEach { row ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RowCardShape)
                        .background(palette.surfacePlus1)
                        .border(HairlineWidth, palette.outline, RowCardShape)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = row.subject,
                            style = MpeixTheme.typography.labelBig,
                            color = palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(BadgeShape)
                                .background(row.pillBgColor)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${row.percent}%",
                                style = MpeixTheme.typography.numericSmall,
                                color = row.pillTextColor,
                                maxLines = 1,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(palette.surfacePlus3),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(row.percent / 100f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(row.barColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolsPreviewGrid(isEnglish: Boolean) {
    val palette = MpeixTheme.palette
    val tools = listOf(
        QuickToolPreviewSpec(
            title = if (isEnglish) "Free rooms" else "Свободные аудитории",
            icon = MpeiIcons.Room,
        ),
        QuickToolPreviewSpec(
            title = if (isEnglish) "Staff hours" else "Графики ППС",
            icon = MpeiIcons.Calendar,
        ),
        QuickToolPreviewSpec(
            title = if (isEnglish) "QR check-in" else "QR-отметка",
            icon = MpeiIcons.QrCode,
        ),
        QuickToolPreviewSpec(
            title = if (isEnglish) "Class notes" else "Заметки",
            icon = MpeiIcons.Note,
        ),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tools.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { tool ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = ToolPreviewTileMinHeight)
                            .clip(InnerBlockShape)
                            .background(palette.surface)
                            .border(HairlineWidth, palette.outline, InnerBlockShape)
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                tint = palette.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = tool.title,
                            style = MpeixTheme.typography.labelNormal,
                            color = palette.content,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
