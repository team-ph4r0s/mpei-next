@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme

internal val AboutPrivacyCardPadding = 16.dp
internal val AboutPrivacyMinTouchTarget = 48.dp

private const val HttpsScheme = "https://"
private val ScreenHorizontalPadding = 16.dp
private val ContentVerticalPadding = 12.dp
private val SectionSpacing = 12.dp
private val SectionTitleBottomSpacing = 6.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val BulletDotSize = 5.dp
private val BulletDotTopOffset = 7.dp
private val BulletItemSpacing = 10.dp
private val BulletTextGap = 10.dp
private val ToggleTrackRadius = 10.dp
private val ToggleSegmentRadius = 7.dp
private val ToggleSegmentMinHeight = 36.dp
private val ToggleSegmentMinWidth = 44.dp
private val FooterSpacing = 8.dp
private const val SelectedBorderAlphaOled = 0.55f
private const val SelectedBorderAlphaDefault = 0.35f

/**
 * Fully offline privacy and 152-FZ disclosure screen backed by `docs/PRIVACY_POLICY.md`.
 * Renders an embedded Russian or English summary with zero WebView and zero network requests.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AboutPrivacyScreen(onBack: () -> Unit) {
    val palette = MpeixTheme.palette
    val uriHandler = LocalUriHandler.current
    var language by remember { mutableStateOf(AboutPrivacyLanguage.RU) }
    val content = if (language == AboutPrivacyLanguage.RU) {
        AboutPrivacyRussianContent
    } else {
        AboutPrivacyEnglishContent
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
        containerColor = palette.background,
        contentColor = palette.content,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            PrivacyTopBar(
                title = content.screenTitle,
                backContentDescription = content.backDescription,
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                horizontal = ScreenHorizontalPadding,
                vertical = ContentVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            item(key = "overview") {
                OverviewHeaderCard(
                    content = content,
                    selectedLanguage = language,
                    onLanguageChange = { language = it },
                )
            }
            item(key = "no_tracking") {
                PolicySectionCard(title = content.noTrackingTitle) {
                    BulletListContent(items = content.noTrackingItems)
                }
            }
            item(key = "compliance") {
                PolicySectionCard(title = content.complianceTitle) {
                    ComplianceContent(
                        intro = content.complianceIntro,
                        items = content.complianceItems,
                        footnote = content.complianceFootnote,
                    )
                }
            }
            item(key = "endpoints") {
                PolicySectionCard(title = content.endpointsTitle) {
                    AboutPrivacyEndpointsListContent(
                        endpoints = content.endpoints,
                        footnote = content.endpointsFootnote,
                    )
                }
            }
            item(key = "permissions") {
                PolicySectionCard(title = content.permissionsTitle) {
                    BulletListContent(items = content.permissionsItems)
                }
            }
            item(key = "deletion") {
                PolicySectionCard(title = content.deletionTitle) {
                    BulletListContent(items = content.deletionItems)
                }
            }
            item(key = "external") {
                PolicySectionCard(title = content.externalTitle) {
                    BulletListContent(items = content.externalItems)
                }
            }
            item(key = "links") {
                PolicySectionCard(title = content.linksTitle) {
                    AboutPrivacyLinksListContent(
                        links = content.links,
                        onOpenUrl = { url ->
                            if (url.startsWith(HttpsScheme, ignoreCase = true)) {
                                runCatching { uriHandler.openUri(url) }
                            }
                        },
                    )
                }
            }
            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(FooterSpacing))
            }
        }
    }
}

@Composable
private fun PrivacyTopBar(
    title: String,
    backContentDescription: String,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    TopAppBar(
        title = title,
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(
                    minWidth = AboutPrivacyMinTouchTarget,
                    minHeight = AboutPrivacyMinTouchTarget,
                ),
            ) {
                Icon(
                    imageVector = MpeiIcons.Back,
                    contentDescription = backContentDescription,
                    tint = palette.content,
                )
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        showDivider = true,
    )
}

@Composable
private fun OverviewHeaderCard(
    content: AboutPrivacyContent,
    selectedLanguage: AboutPrivacyLanguage,
    onLanguageChange: (AboutPrivacyLanguage) -> Unit,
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
            modifier = Modifier.padding(AboutPrivacyCardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = content.appTitle,
                        style = typography.header4,
                        color = palette.content,
                    )
                    Text(
                        text = content.appMeta,
                        style = typography.labelNormal,
                        color = palette.contentVariant,
                    )
                    Text(
                        text = content.offlineLabel,
                        style = typography.labelNormal,
                        color = palette.primary,
                    )
                }
                LanguageTogglePill(
                    selected = selectedLanguage,
                    onSelect = onLanguageChange,
                )
            }
            Text(
                text = content.intro,
                style = typography.paragraphNormal,
                color = palette.content,
            )
        }
    }
}

@Composable
private fun LanguageTogglePill(
    selected: AboutPrivacyLanguage,
    onSelect: (AboutPrivacyLanguage) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val trackShape = RoundedCornerShape(ToggleTrackRadius)
    val segmentShape = RoundedCornerShape(ToggleSegmentRadius)
    val selectedBorderColor = palette.primary.copy(
        alpha = if (palette.isOled) SelectedBorderAlphaOled else SelectedBorderAlphaDefault,
    )
    val indication = LocalIndication.current

    Row(
        modifier = Modifier
            .clip(trackShape)
            .background(color = palette.surfacePlus2, shape = trackShape)
            .border(width = CardBorderWidth, color = palette.outline, shape = trackShape)
            .selectableGroup()
            .padding(horizontal = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AboutPrivacyLanguage.entries.forEach { option ->
            val isSelected = option == selected
            val interactionSource = remember(option) { MutableInteractionSource() }
            val containerColor = if (isSelected) palette.primaryContainer else Color.Transparent
            val textColor = if (isSelected) palette.onPrimaryContainer else palette.contentVariant
            val textStyle = if (isSelected) {
                typography.labelNormal.copy(fontWeight = FontWeight.Bold)
            } else {
                typography.labelNormal
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = AboutPrivacyMinTouchTarget)
                    .widthIn(min = AboutPrivacyMinTouchTarget)
                    .semantics { contentDescription = option.accessibilityLabel }
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .padding(vertical = 6.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .heightIn(min = ToggleSegmentMinHeight)
                        .widthIn(min = ToggleSegmentMinWidth)
                        .clip(segmentShape)
                        .background(color = containerColor, shape = segmentShape)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = CardBorderWidth,
                                    color = selectedBorderColor,
                                    shape = segmentShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .indication(interactionSource = interactionSource, indication = indication)
                        .padding(horizontal = 10.dp),
                ) {
                    Text(
                        text = option.code,
                        style = textStyle,
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = typography.labelBig,
            color = palette.contentVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = SectionTitleBottomSpacing),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(CardCornerRadius),
            color = palette.surface,
            border = BorderStroke(CardBorderWidth, palette.outline),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun ComplianceContent(
    intro: String,
    items: List<AboutPolicyItem>,
    footnote: String,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier.padding(AboutPrivacyCardPadding),
        verticalArrangement = Arrangement.spacedBy(BulletItemSpacing),
    ) {
        Text(
            text = intro,
            style = typography.paragraphNormal,
            color = palette.content,
        )
        HorizontalDivider(color = palette.outline)
        items.forEach { item ->
            BulletRow(item = item)
        }
        HorizontalDivider(color = palette.outline)
        Text(
            text = footnote,
            style = typography.labelNormal,
            color = palette.contentVariant,
        )
    }
}

@Composable
private fun BulletListContent(items: List<AboutPolicyItem>) {
    Column(
        modifier = Modifier.padding(AboutPrivacyCardPadding),
        verticalArrangement = Arrangement.spacedBy(BulletItemSpacing),
    ) {
        items.forEach { item ->
            BulletRow(item = item)
        }
    }
}

@Composable
private fun BulletRow(item: AboutPolicyItem) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BulletTextGap),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = BulletDotTopOffset)
                .size(BulletDotSize)
                .clip(CircleShape)
                .background(palette.primary),
        )
        if (item.label != null) {
            val annotated = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = palette.content)) {
                    append(item.label)
                }
                withStyle(SpanStyle(color = palette.contentVariant)) {
                    append(item.text)
                }
            }
            Text(
                text = annotated,
                style = typography.paragraphNormal,
                modifier = Modifier.weight(1f),
            )
        } else {
            Text(
                text = item.text,
                style = typography.paragraphNormal,
                color = palette.content,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
