package kekmech.ru.feature_onboarding_impl.presentation.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_theme.theme.ConstrainedContent
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import kotlinx.coroutines.launch

@Immutable
internal enum class OnboardingPageKind {
    SCHEDULE,
    MAP,
    BARS,
    NOTES,
}

@Immutable
internal data class OnboardingPage(
    val kind: OnboardingPageKind,
    val title: String,
    val subtitle: String,
)

@Composable
internal fun OnboardingScreen(
    pages: List<OnboardingPage>,
    isEnglish: Boolean,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleLanguage: (() -> Unit)? = null,
    logo: (@Composable () -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex

    val skipLabel = if (isEnglish) "Skip" else "Пропустить"
    val nextLabel = if (isEnglish) "Next" else "Далее"
    val startLabel = if (isEnglish) "Get started" else "Начать"

    ConstrainedContent(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingTopBar(
                brandTitle = if (isEnglish) "MPEI.Hub" else "МЭИ.Хаб",
                skipLabel = skipLabel,
                showSkip = !isLastPage,
                isEnglish = isEnglish,
                onSkipClick = onFinish,
                onToggleLanguage = onToggleLanguage,
                logo = logo,
            )

            Spacer(modifier = Modifier.weight(1f))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
                pageSpacing = 16.dp,
            ) { pageIndex ->
                val page = pages[pageIndex]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OnboardingSchematicCard(
                        kind = page.kind,
                        isEnglish = isEnglish,
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(
                        text = page.title,
                        style = MpeixTheme.typography.header3,
                        color = palette.content,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = page.subtitle,
                        style = MpeixTheme.typography.paragraphNormal,
                        color = palette.contentVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            PillPagerIndicator(
                pageCount = pages.size,
                currentPage = pagerState.currentPage,
                isEnglish = isEnglish,
                onPageSelected = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
            )

            Spacer(modifier = Modifier.weight(1f))

            MpeiPrimaryButton(
                text = if (isLastPage) startLabel else nextLabel,
                onClick = {
                    if (isLastPage) {
                        onFinish()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun OnboardingTopBar(
    brandTitle: String,
    skipLabel: String,
    showSkip: Boolean,
    isEnglish: Boolean,
    onSkipClick: () -> Unit,
    onToggleLanguage: (() -> Unit)?,
    logo: (@Composable () -> Unit)?,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (logo != null) {
                Box(modifier = Modifier.size(32.dp)) {
                    logo()
                }
            }
            Text(
                text = brandTitle,
                style = MpeixTheme.typography.header4,
                color = palette.content,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (onToggleLanguage != null) {
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(8.dp),
                color = palette.surfacePlus1,
                border = BorderStroke(1.dp, palette.outline),
                modifier = Modifier
                    .padding(end = 6.dp)
                    .semantics {
                        contentDescription = if (isEnglish) "Switch language to Russian" else "Переключить язык на английский"
                    },
            ) {
                Text(
                    text = if (isEnglish) "EN" else "RU",
                    style = MpeixTheme.typography.labelNormal,
                    color = palette.content,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        MpeiGhostButton(
            text = skipLabel,
            onClick = onSkipClick,
            enabled = showSkip,
            modifier = Modifier.alpha(if (showSkip) 1f else 0f),
        )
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            val selected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (selected) 24.dp else 6.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "indicatorWidth",
            )
            val color by animateColorAsState(
                targetValue = if (selected) palette.primary else palette.outline,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "indicatorColor",
            )
            val description = if (isEnglish) {
                "Page ${index + 1} of $pageCount"
            } else {
                "Страница ${index + 1} из $pageCount"
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = { onPageSelected(index) },
                    )
                    .semantics { contentDescription = description }
                    .padding(vertical = 8.dp, horizontal = 2.dp),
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

private fun previewPagesRu(): List<OnboardingPage> = listOf(
    OnboardingPage(
        kind = OnboardingPageKind.SCHEDULE,
        title = "Расписание и аудитории",
        subtitle = "Просмотренные расписания доступны даже без интернета",
    ),
    OnboardingPage(
        kind = OnboardingPageKind.MAP,
        title = "Офлайн-карта кампуса",
        subtitle = "Корпуса, аудитории, столовые и общежития всегда под рукой",
    ),
    OnboardingPage(
        kind = OnboardingPageKind.BARS,
        title = "БАРС",
        subtitle = "Успеваемость, контрольные точки и посещаемость в одном месте",
    ),
    OnboardingPage(
        kind = OnboardingPageKind.NOTES,
        title = "Заметки",
        subtitle = "Привязывайте задачи и конспекты прямо к нужным парам",
    ),
)

@Preview(showBackground = true)
@Composable
private fun OnboardingLightPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.LIGHT) {
        OnboardingScreen(
            pages = previewPagesRu(),
            isEnglish = false,
            onFinish = { /* no-op */ },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingDarkPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.DARK) {
        OnboardingScreen(
            pages = previewPagesRu(),
            isEnglish = false,
            onFinish = { /* no-op */ },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        OnboardingScreen(
            pages = previewPagesRu(),
            isEnglish = false,
            onFinish = { /* no-op */ },
        )
    }
}
