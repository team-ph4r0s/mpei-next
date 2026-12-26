@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Immutable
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

private const val HttpsScheme = "https://"
private const val RepoUrl = "https://github.com/team-ph4r0s/mpei-next"
private const val IssuesUrl = "https://github.com/team-ph4r0s/mpei-next/issues"
private const val OriginalRepoUrl = "https://github.com/tonykolomeytsev/mpeiapp"

private val ScreenHorizontalPadding = 16.dp
private val ContentVerticalPadding = 12.dp
private val SectionSpacing = 12.dp
private val SectionTitleBottomSpacing = 6.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 16.dp
private val CardRowVerticalPadding = 12.dp
private val BulletDotSize = 5.dp
private val BulletDotTopOffset = 7.dp
private val BulletItemSpacing = 10.dp
private val BulletTextGap = 10.dp
private val MinTouchTarget = 48.dp
private val ToggleTrackRadius = 10.dp
private val ToggleSegmentRadius = 7.dp
private val ToggleSegmentMinHeight = 36.dp
private val ToggleSegmentMinWidth = 44.dp
private val LinkIconSize = 18.dp
private val FooterSpacing = 8.dp
private const val SelectedBorderAlphaOled = 0.55f
private const val SelectedBorderAlphaDefault = 0.35f

private enum class PrivacyLanguage(val code: String, val accessibilityLabel: String) {
    RU("RU", "Русский язык"),
    EN("EN", "English language"),
}

@Immutable
private data class PolicyItem(
    val label: String?,
    val text: String,
)

@Immutable
private data class PolicyEndpoint(
    val url: String,
    val description: String,
)

@Immutable
private data class PolicyLink(
    val title: String,
    val subtitle: String,
    val url: String,
)

@Immutable
private data class PrivacyContent(
    val screenTitle: String,
    val backDescription: String,
    val appTitle: String,
    val appMeta: String,
    val offlineLabel: String,
    val intro: String,
    val noTrackingTitle: String,
    val noTrackingItems: List<PolicyItem>,
    val complianceTitle: String,
    val complianceIntro: String,
    val complianceItems: List<PolicyItem>,
    val complianceFootnote: String,
    val endpointsTitle: String,
    val endpoints: List<PolicyEndpoint>,
    val endpointsFootnote: String,
    val permissionsTitle: String,
    val permissionsItems: List<PolicyItem>,
    val deletionTitle: String,
    val deletionItems: List<PolicyItem>,
    val externalTitle: String,
    val externalItems: List<PolicyItem>,
    val linksTitle: String,
    val links: List<PolicyLink>,
)

private val RussianContent = PrivacyContent(
    screenTitle = "Приватность и 152-ФЗ",
    backDescription = "Назад",
    appTitle = "МЭИ.Хаб",
    appMeta = "ru.mpei.hub · Android и iOS · 26 декабря 2026 года",
    offlineLabel = "Доступно полностью офлайн",
    intro = "Неофициальное клиентское приложение с открытым исходным кодом для студентов НИУ «МЭИ». " +
        "У проекта нет собственных серверов, баз данных пользователей, рекламных сетей и систем аналитики. " +
        "Данные хранятся локально на устройстве либо передаются напрямую между устройством и указанными ниже сервисами.",
    noTrackingTitle = "Без аналитики, трекеров и рекламы",
    noTrackingItems = listOf(
        PolicyItem(null, "Сторонние системы аналитики и телеметрии отсутствуют."),
        PolicyItem(null, "Отчёты о сбоях на внешние серверы не отправляются (нет Firebase и Crashlytics)."),
        PolicyItem(
            null,
            "Рекламные SDK, трекеры и идентификаторы рекламы отсутствуют; разрешения ACCESS_ADSERVICES_AD_ID " +
                "и ACCESS_ADSERVICES_ATTRIBUTION явно удалены из манифеста Android.",
        ),
        PolicyItem(null, "Профилирование пользователей и передача данных для маркетинга не ведутся."),
    ),
    complianceTitle = "Соответствие 152-ФЗ и локальное шифрование",
    complianceIntro = "Разработчики «МЭИ.Хаб» не собирают, не получают и не хранят персональные данные на собственных серверах " +
        "(таких серверов нет). В понимании Федерального закона от 27.07.2006 № 152-ФЗ разработчики не выступают " +
        "оператором баз данных с вашими персональными данными.",
    complianceItems = listOf(
        PolicyItem(
            "Учётные данные БАРС: ",
            "логин, пароль и код 2FA не сохраняются на устройстве и передаются исключительно на https://bars.mpei.ru по HTTPS/TLS.",
        ),
        PolicyItem(
            "Cookies сессии: ",
            "хранятся только на устройстве — на Android зашифрованы с помощью AES-256-GCM с ключом в Android Keystore " +
                "(ключ не покидает хранилище), на iOS — в системном iOS Keychain.",
        ),
        PolicyItem(
            "Защита транспорта и копий: ",
            "на Android отключён незашифрованный HTTP (usesCleartextTraffic=\"false\") и системное резервное " +
                "копирование (allowBackup=\"false\").",
        ),
        PolicyItem(
            "Локальные данные: ",
            "расписание, заметки к парам, избранные группы и преподаватели, настройки темы и уведомлений остаются только на устройстве.",
        ),
    ),
    complianceFootnote = "Обработка данных на стороне серверов НИУ «МЭИ» (ts.mpei.ru, bars.mpei.ru) регулируется " +
        "правилами и политиками самого университета.",
    endpointsTitle = "Прямые сетевые запросы",
    endpoints = listOf(
        PolicyEndpoint(
            url = "https://ts.mpei.ru/api/",
            description = "Официальное API расписания НИУ «МЭИ»: поиск групп, преподавателей, аудиторий и загрузка расписания.",
        ),
        PolicyEndpoint(
            url = "https://bars.mpei.ru",
            description = "Официальный портал БАРС (только после входа): авторизация, 2FA, выбор студента, оценки, посещаемость и выход.",
        ),
        PolicyEndpoint(
            url = "https://tile.openstreetmap.org/",
            description = "Тайлы схемы карты кампуса OpenStreetMap. Отдельный HTTP-клиент без cookies и идентификаторов устройства; " +
                "передаётся только стандартный User-Agent с названием и версией приложения.",
        ),
        PolicyEndpoint(
            url = "https://server.arcgisonline.com/ArcGIS/rest/services/",
            description = "Спутниковые тайлы Esri с подписями для карты кампуса через тот же изолированный клиент без cookies и идентификаторов.",
        ),
        PolicyEndpoint(
            url = "https://raw.githubusercontent.com/team-ph4r0s/mpei-next/",
            description = "Статические метки кампуса и конфигурация приложения без передачи персональных данных.",
        ),
        PolicyEndpoint(
            url = "https://api.github.com/",
            description = "Только на Android при открытии списка участников исходного проекта (tonykolomeytsev/mpeiapp).",
        ),
    ),
    endpointsFootnote = "К API расписания, GitHub и статической конфигурации передаются только технические заголовки: " +
        "User-Agent, тип ОС и текущая локаль интерфейса.",
    permissionsTitle = "Разрешения и локальные уведомления",
    permissionsItems = listOf(
        PolicyItem(
            "Базовые разрешения: ",
            "только минимально необходимые — сеть, проверка соединения, вибрация и уведомления по вашему выбору.",
        ),
        PolicyItem(
            "Опциональная камера (QR-сканер БАРС): ",
            "запрашивается только по вашему действию для сканирования QR-кода посещаемости. " +
                "Кадры обрабатываются строго на устройстве, без записи, сохранения и отправки на серверы разработчиков.",
        ),
        PolicyItem(
            "Опциональная геолокация «При использовании»: ",
            "запрашивается только при нажатии кнопки местоположения на карте кампуса. " +
                "Координаты обрабатываются строго на устройстве, без фонового отслеживания и без отправки на серверы разработчиков " +
                "(передаются во внешний навигатор только при вашем явном выборе маршрута).",
        ),
        PolicyItem(
            "Никогда не запрашиваются: ",
            "контакты, микрофон, звонки, SMS и общее файловое хранилище устройства.",
        ),
        PolicyItem(
            "Уведомления: ",
            "формируются локально без push-серверов разработчиков. Проверка посещаемости (если включена) выполняется " +
                "устройством напрямую через https://bars.mpei.ru.",
        ),
    ),
    deletionTitle = "Удаление данных",
    deletionItems = listOf(
        PolicyItem(
            "Выход из БАРС: ",
            "отправляется запрос завершения сессии на bars.mpei.ru и удаляются зашифрованные cookies (Android Keystore / iOS Keychain). " +
                "На Android также очищаются профили, кэш оценок и снимки посещаемости, а фоновая проверка останавливается.",
        ),
        PolicyItem(
            "Истечение сессии: ",
            "на Android при сбросе истёкшей сессии удаляются сохранённые cookies, профили, кэш оценок и снимки посещаемости.",
        ),
        PolicyItem(
            "Полное удаление: ",
            "очистка данных приложения в настройках системы или его удаление полностью стирают расписание, заметки, избранное и настройки.",
        ),
    ),
    externalTitle = "Внешние ссылки и обновления политики",
    externalItems = listOf(
        PolicyItem(
            "Внешний браузер: ",
            "ссылки внутри приложения открываются во внешнем браузере и регулируются политиками соответствующих сайтов.",
        ),
        PolicyItem(
            "Актуальная версия: ",
            "полный текст публикуется в репозитории по пути docs/PRIVACY_POLICY.md и обновляется вместе с версиями приложения.",
        ),
    ),
    linksTitle = "Ссылки и контакты",
    links = listOf(
        PolicyLink(
            title = "Репозиторий MPEI.Hub",
            subtitle = "github.com/team-ph4r0s/mpei-next",
            url = RepoUrl,
        ),
        PolicyLink(
            title = "Вопросы и обращения (Issues)",
            subtitle = "github.com/team-ph4r0s/mpei-next/issues",
            url = IssuesUrl,
        ),
        PolicyLink(
            title = "Оригинальный проект (MpeiX)",
            subtitle = "github.com/tonykolomeytsev/mpeiapp",
            url = OriginalRepoUrl,
        ),
    ),
)

private val EnglishContent = PrivacyContent(
    screenTitle = "Privacy & 152-FZ",
    backDescription = "Back",
    appTitle = "MPEI.Hub",
    appMeta = "ru.mpei.hub · Android and iOS · December 26, 2026",
    offlineLabel = "Available offline",
    intro = "An unofficial open-source client for MPEI students. The project operates no backend servers, " +
        "user databases, ad networks, or analytics systems. All data either stays on your device or travels " +
        "directly between your device and the endpoints listed below.",
    noTrackingTitle = "Zero trackers, analytics, or ads",
    noTrackingItems = listOf(
        PolicyItem(null, "No third-party analytics or telemetry SDKs."),
        PolicyItem(null, "No external crash-reporting services (no Firebase, no Crashlytics)."),
        PolicyItem(
            null,
            "No advertising SDKs, trackers, or ad IDs; Android permissions ACCESS_ADSERVICES_AD_ID " +
                "and ACCESS_ADSERVICES_ATTRIBUTION are explicitly removed from the manifest.",
        ),
        PolicyItem(null, "No user profiling or data sharing for marketing."),
    ),
    complianceTitle = "152-FZ compliance and local encryption",
    complianceIntro = "Developers operate no backend servers and do not collect, receive, or store personal data. " +
        "Under Russian Federal Law No. 152-FZ, the developers do not act as a personal data database operator.",
    complianceItems = listOf(
        PolicyItem(
            "BARS credentials: ",
            "login, password, and 2FA codes are never stored on the device and are sent strictly over HTTPS/TLS directly to https://bars.mpei.ru.",
        ),
        PolicyItem(
            "Session cookies: ",
            "stored exclusively on device — encrypted with AES-256-GCM using a non-exportable Android Keystore key on Android, " +
                "and stored in the iOS Keychain on iOS.",
        ),
        PolicyItem(
            "Transport and backup hardening: ",
            "cleartext HTTP traffic and Android system auto-backup are disabled " +
                "(usesCleartextTraffic=\"false\", allowBackup=\"false\").",
        ),
        PolicyItem(
            "Local data: ",
            "schedules, class notes, favorites, theme preferences, and notification settings stay strictly on the device.",
        ),
    ),
    complianceFootnote = "Server-side processing by official MPEI services (ts.mpei.ru, bars.mpei.ru) is governed " +
        "by the university's own policies.",
    endpointsTitle = "Direct network endpoints",
    endpoints = listOf(
        PolicyEndpoint(
            url = "https://ts.mpei.ru/api/",
            description = "Official MPEI schedule API for searching groups, teachers, rooms, and fetching schedules.",
        ),
        PolicyEndpoint(
            url = "https://bars.mpei.ru",
            description = "Official BARS portal (only when signed in): login, 2FA, student selection, grades, attendance, and logout.",
        ),
        PolicyEndpoint(
            url = "https://tile.openstreetmap.org/",
            description = "OpenStreetMap campus map tiles via a dedicated HTTP client without cookies or user/device identifiers " +
                "(standard User-Agent with app name and version only per OSM tile policy).",
        ),
        PolicyEndpoint(
            url = "https://server.arcgisonline.com/ArcGIS/rest/services/",
            description = "Esri satellite map tiles with labels via the same isolated cookie-free client.",
        ),
        PolicyEndpoint(
            url = "https://raw.githubusercontent.com/team-ph4r0s/mpei-next/",
            description = "Static campus map markers and app configuration with no personal data.",
        ),
        PolicyEndpoint(
            url = "https://api.github.com/",
            description = "Android contributors screen only (public GitHub data for tonykolomeytsev/mpeiapp).",
        ),
    ),
    endpointsFootnote = "Requests to the schedule API, GitHub, and static configuration send only technical headers: " +
        "User-Agent, OS type, and current UI locale.",
    permissionsTitle = "Permissions and local notifications",
    permissionsItems = listOf(
        PolicyItem(
            "Baseline permissions: ",
            "minimal only — network, connectivity status, vibration, and optional notifications.",
        ),
        PolicyItem(
            "Optional camera (BARS QR scanner): ",
            "requested only upon your action to scan an attendance QR code. " +
                "Frames are processed strictly on-device, with no recording, storage, or transfer to developer servers.",
        ),
        PolicyItem(
            "Optional when-in-use location: ",
            "requested only when you tap the location control on the campus map. " +
                "Coordinates are processed strictly on-device, with no background tracking and no transfer to developer servers " +
                "(passed to an external navigator only if you explicitly choose a route).",
        ),
        PolicyItem(
            "Never requested: ",
            "contacts, microphone, calls, SMS, or general file storage.",
        ),
        PolicyItem(
            "Notifications: ",
            "generated locally with no developer push servers. Attendance checks (if enabled) run directly from your device to https://bars.mpei.ru.",
        ),
    ),
    deletionTitle = "Data deletion",
    deletionItems = listOf(
        PolicyItem(
            "BARS sign-out: ",
            "notifies bars.mpei.ru and wipes encrypted session cookies (Android Keystore / iOS Keychain). " +
                "On Android, cached profiles, grades, and attendance snapshots are also cleared and background checks stop immediately.",
        ),
        PolicyItem(
            "Session expiration: ",
            "on Android, resetting an expired session clears encrypted cookies, cached profiles, grades, and attendance snapshots.",
        ),
        PolicyItem(
            "Full removal: ",
            "clearing app data in system settings or uninstalling removes all remaining schedules, notes, favorites, and settings.",
        ),
    ),
    externalTitle = "External links and updates",
    externalItems = listOf(
        PolicyItem(
            "External browser: ",
            "tapping links opens your external browser; third-party sites follow their own privacy policies.",
        ),
        PolicyItem(
            "Canonical document: ",
            "always published at docs/PRIVACY_POLICY.md in the repository and updated alongside releases that change requests or storage.",
        ),
    ),
    linksTitle = "Links and contact",
    links = listOf(
        PolicyLink(
            title = "MPEI.Hub repository",
            subtitle = "github.com/team-ph4r0s/mpei-next",
            url = RepoUrl,
        ),
        PolicyLink(
            title = "Issues and privacy questions",
            subtitle = "github.com/team-ph4r0s/mpei-next/issues",
            url = IssuesUrl,
        ),
        PolicyLink(
            title = "Original project (MpeiX)",
            subtitle = "github.com/tonykolomeytsev/mpeiapp",
            url = OriginalRepoUrl,
        ),
    ),
)

/**
 * Fully offline privacy and 152-FZ disclosure screen backed by `docs/PRIVACY_POLICY.md`.
 * Renders an embedded Russian or English summary with zero WebView and zero network requests.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AboutPrivacyScreen(onBack: () -> Unit) {
    val palette = MpeixTheme.palette
    val uriHandler = LocalUriHandler.current
    var language by remember { mutableStateOf(PrivacyLanguage.RU) }
    val content = if (language == PrivacyLanguage.RU) RussianContent else EnglishContent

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
                    EndpointsListContent(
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
                    LinksListContent(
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
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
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
    content: PrivacyContent,
    selectedLanguage: PrivacyLanguage,
    onLanguageChange: (PrivacyLanguage) -> Unit,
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
            modifier = Modifier.padding(CardPadding),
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
    selected: PrivacyLanguage,
    onSelect: (PrivacyLanguage) -> Unit,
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
        PrivacyLanguage.entries.forEach { option ->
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
                    .heightIn(min = MinTouchTarget)
                    .widthIn(min = MinTouchTarget)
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
    items: List<PolicyItem>,
    footnote: String,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier.padding(CardPadding),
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
private fun BulletListContent(items: List<PolicyItem>) {
    Column(
        modifier = Modifier.padding(CardPadding),
        verticalArrangement = Arrangement.spacedBy(BulletItemSpacing),
    ) {
        items.forEach { item ->
            BulletRow(item = item)
        }
    }
}

@Composable
private fun BulletRow(item: PolicyItem) {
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

@Composable
private fun EndpointsListContent(
    endpoints: List<PolicyEndpoint>,
    footnote: String,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(modifier = Modifier.fillMaxWidth()) {
        endpoints.forEachIndexed { index, endpoint ->
            if (index > 0) {
                HorizontalDivider(color = palette.outline)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CardPadding, vertical = CardRowVerticalPadding),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = endpoint.url,
                    style = typography.paragraphNormalAccent,
                    color = palette.primary,
                )
                Text(
                    text = endpoint.description,
                    style = typography.paragraphNormal,
                    color = palette.contentVariant,
                )
            }
        }
        HorizontalDivider(color = palette.outline)
        Text(
            text = footnote,
            style = typography.labelNormal,
            color = palette.contentVariant,
            modifier = Modifier.padding(horizontal = CardPadding, vertical = CardRowVerticalPadding),
        )
    }
}

@Composable
private fun LinksListContent(
    links: List<PolicyLink>,
    onOpenUrl: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(modifier = Modifier.fillMaxWidth()) {
        links.forEachIndexed { index, link ->
            if (index > 0) {
                HorizontalDivider(color = palette.outline)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget)
                    .clickable(role = Role.Button, onClick = { onOpenUrl(link.url) })
                    .padding(horizontal = CardPadding, vertical = CardRowVerticalPadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = link.title,
                        style = typography.paragraphNormalAccent,
                        color = palette.content,
                    )
                    Text(
                        text = link.subtitle,
                        style = typography.labelNormal,
                        color = palette.contentVariant,
                    )
                }
                Icon(
                    imageVector = MpeiIcons.ExternalLink,
                    contentDescription = null,
                    modifier = Modifier.size(LinkIconSize),
                    tint = palette.contentVariant,
                )
            }
        }
    }
}
