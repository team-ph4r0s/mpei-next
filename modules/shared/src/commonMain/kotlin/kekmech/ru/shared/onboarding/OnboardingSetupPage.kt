package kekmech.ru.shared.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SearchResult
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.lib_settings.UserRole
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_theme.theme.MpeixTheme

// -----------------------------------------------------------------------------
// Page 1: Role selector
// -----------------------------------------------------------------------------

@Composable
internal fun RoleAndSchedulePage(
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
    val borderWidth = if (selected) 1.5.dp else OnboardingHairlineWidth

    Surface(
        onClick = onClick,
        shape = OnboardingInnerBlockShape,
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
internal fun ScheduleSearchPage(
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

    if (trimmed.length < OnboardingMinQueryLength) {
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
        shape = OnboardingRowCardShape,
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
            .heightIn(min = OnboardingMinTouchTarget)
            .clip(OnboardingRowCardShape)
            .background(if (selected) palette.primaryContainer else palette.surfacePlus1)
            .border(
                width = if (selected) 1.5.dp else OnboardingHairlineWidth,
                color = if (selected) palette.primary else palette.outline,
                shape = OnboardingRowCardShape,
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
            .heightIn(min = OnboardingMinTouchTarget)
            .clip(OnboardingRowCardShape)
            .background(palette.primaryContainer)
            .border(OnboardingHairlineWidth, palette.primary, OnboardingRowCardShape)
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
