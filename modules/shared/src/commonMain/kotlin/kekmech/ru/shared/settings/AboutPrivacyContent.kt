package kekmech.ru.shared.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme

private const val RepoUrl = "https://github.com/team-ph4r0s/mpei-next"
private const val IssuesUrl = "https://github.com/team-ph4r0s/mpei-next/issues"
private const val OriginalRepoUrl = "https://github.com/tonykolomeytsev/mpeiapp"
private val CardRowVerticalPadding = 12.dp
private val LinkIconSize = 18.dp

internal enum class AboutPrivacyLanguage(val code: String, val accessibilityLabel: String) {
    RU("RU", "Русский язык"),
    EN("EN", "English language"),
}

@Immutable
internal data class AboutPolicyItem(
    val label: String?,
    val text: String,
)

@Immutable
internal data class AboutPolicyEndpoint(
    val url: String,
    val description: String,
)

@Immutable
internal data class AboutPolicyLink(
    val title: String,
    val subtitle: String,
    val url: String,
)

@Immutable
internal data class AboutPrivacyContent(
    val screenTitle: String,
    val backDescription: String,
    val appTitle: String,
    val appMeta: String,
    val offlineLabel: String,
    val intro: String,
    val noTrackingTitle: String,
    val noTrackingItems: List<AboutPolicyItem>,
    val complianceTitle: String,
    val complianceIntro: String,
    val complianceItems: List<AboutPolicyItem>,
    val complianceFootnote: String,
    val endpointsTitle: String,
    val endpoints: List<AboutPolicyEndpoint>,
    val endpointsFootnote: String,
    val permissionsTitle: String,
    val permissionsItems: List<AboutPolicyItem>,
    val deletionTitle: String,
    val deletionItems: List<AboutPolicyItem>,
    val externalTitle: String,
    val externalItems: List<AboutPolicyItem>,
    val linksTitle: String,
    val links: List<AboutPolicyLink>,
)

internal val AboutPrivacyRussianContent = AboutPrivacyContent(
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
        AboutPolicyItem(null, "Сторонние системы аналитики и телеметрии отсутствуют."),
        AboutPolicyItem(null, "Отчёты о сбоях на внешние серверы не отправляются (нет Firebase и Crashlytics)."),
        AboutPolicyItem(
            null,
            "Рекламные SDK, трекеры и идентификаторы рекламы отсутствуют; разрешения ACCESS_ADSERVICES_AD_ID " +
                "и ACCESS_ADSERVICES_ATTRIBUTION явно удалены из манифеста Android.",
        ),
        AboutPolicyItem(null, "Профилирование пользователей и передача данных для маркетинга не ведутся."),
    ),
    complianceTitle = "Соответствие 152-ФЗ и локальное шифрование",
    complianceIntro = "Разработчики «МЭИ.Хаб» не собирают, не получают и не хранят персональные данные на собственных серверах " +
        "(таких серверов нет). В понимании Федерального закона от 27.07.2006 № 152-ФЗ разработчики не выступают " +
        "оператором баз данных с вашими персональными данными.",
    complianceItems = listOf(
        AboutPolicyItem(
            "Учётные данные БАРС: ",
            "логин, пароль и код 2FA не сохраняются на устройстве и передаются исключительно на https://bars.mpei.ru по HTTPS/TLS.",
        ),
        AboutPolicyItem(
            "Cookies сессии: ",
            "хранятся только на устройстве — на Android зашифрованы с помощью AES-256-GCM с ключом в Android Keystore " +
                "(ключ не покидает хранилище), на iOS — в системном iOS Keychain.",
        ),
        AboutPolicyItem(
            "Защита транспорта и копий: ",
            "на Android отключён незашифрованный HTTP (usesCleartextTraffic=\"false\") и системное резервное " +
                "копирование (allowBackup=\"false\").",
        ),
        AboutPolicyItem(
            "Локальные данные: ",
            "расписание, заметки к парам, избранные группы и преподаватели, настройки темы и уведомлений остаются только на устройстве.",
        ),
    ),
    complianceFootnote = "Обработка данных на стороне серверов НИУ «МЭИ» (ts.mpei.ru, bars.mpei.ru) регулируется " +
        "правилами и политиками самого университета.",
    endpointsTitle = "Прямые сетевые запросы",
    endpoints = listOf(
        AboutPolicyEndpoint(
            url = "https://ts.mpei.ru/api/",
            description = "Официальное API расписания НИУ «МЭИ»: поиск групп, преподавателей, аудиторий и загрузка расписания.",
        ),
        AboutPolicyEndpoint(
            url = "https://bars.mpei.ru",
            description = "Официальный портал БАРС (только после входа): авторизация, 2FA, выбор студента, оценки, посещаемость и выход.",
        ),
        AboutPolicyEndpoint(
            url = "https://tile.openstreetmap.org/",
            description = "Тайлы схемы карты кампуса OpenStreetMap. Отдельный HTTP-клиент без cookies и идентификаторов устройства; " +
                "передаётся только стандартный User-Agent с названием и версией приложения.",
        ),
        AboutPolicyEndpoint(
            url = "https://server.arcgisonline.com/ArcGIS/rest/services/",
            description = "Спутниковые тайлы Esri с подписями для карты кампуса через тот же изолированный клиент без cookies и идентификаторов.",
        ),
        AboutPolicyEndpoint(
            url = "https://raw.githubusercontent.com/team-ph4r0s/mpei-next/",
            description = "Статические метки кампуса и конфигурация приложения без передачи персональных данных.",
        ),
        AboutPolicyEndpoint(
            url = "https://api.github.com/",
            description = "Только на Android при открытии списка участников исходного проекта (tonykolomeytsev/mpeiapp).",
        ),
    ),
    endpointsFootnote = "К API расписания, GitHub и статической конфигурации передаются только технические заголовки: " +
        "User-Agent, тип ОС и текущая локаль интерфейса.",
    permissionsTitle = "Разрешения и локальные уведомления",
    permissionsItems = listOf(
        AboutPolicyItem(
            "Базовые разрешения: ",
            "только минимально необходимые — сеть, проверка соединения, вибрация и уведомления по вашему выбору.",
        ),
        AboutPolicyItem(
            "Опциональная камера (QR-сканер БАРС): ",
            "запрашивается только по вашему действию для сканирования QR-кода посещаемости. " +
                "Кадры обрабатываются строго на устройстве, без записи, сохранения и отправки на серверы разработчиков.",
        ),
        AboutPolicyItem(
            "Опциональная геолокация «При использовании»: ",
            "запрашивается только при нажатии кнопки местоположения на карте кампуса. " +
                "Координаты обрабатываются строго на устройстве, без фонового отслеживания и без отправки на серверы разработчиков " +
                "(передаются во внешний навигатор только при вашем явном выборе маршрута).",
        ),
        AboutPolicyItem(
            "Никогда не запрашиваются: ",
            "контакты, микрофон, звонки, SMS и общее файловое хранилище устройства.",
        ),
        AboutPolicyItem(
            "Уведомления: ",
            "формируются локально без push-серверов разработчиков. Проверка посещаемости (если включена) выполняется " +
                "устройством напрямую через https://bars.mpei.ru.",
        ),
    ),
    deletionTitle = "Удаление данных",
    deletionItems = listOf(
        AboutPolicyItem(
            "Выход из БАРС: ",
            "отправляется запрос завершения сессии на bars.mpei.ru и удаляются зашифрованные cookies (Android Keystore / iOS Keychain). " +
                "На Android также очищаются профили, кэш оценок и снимки посещаемости, а фоновая проверка останавливается.",
        ),
        AboutPolicyItem(
            "Истечение сессии: ",
            "на Android при сбросе истёкшей сессии удаляются сохранённые cookies, профили, кэш оценок и снимки посещаемости.",
        ),
        AboutPolicyItem(
            "Полное удаление: ",
            "очистка данных приложения в настройках системы или его удаление полностью стирают расписание, заметки, избранное и настройки.",
        ),
    ),
    externalTitle = "Внешние ссылки и обновления политики",
    externalItems = listOf(
        AboutPolicyItem(
            "Внешний браузер: ",
            "ссылки внутри приложения открываются во внешнем браузере и регулируются политиками соответствующих сайтов.",
        ),
        AboutPolicyItem(
            "Актуальная версия: ",
            "полный текст публикуется в репозитории по пути docs/PRIVACY_POLICY.md и обновляется вместе с версиями приложения.",
        ),
    ),
    linksTitle = "Ссылки и контакты",
    links = listOf(
        AboutPolicyLink(
            title = "Репозиторий MPEI.Hub",
            subtitle = "github.com/team-ph4r0s/mpei-next",
            url = RepoUrl,
        ),
        AboutPolicyLink(
            title = "Вопросы и обращения (Issues)",
            subtitle = "github.com/team-ph4r0s/mpei-next/issues",
            url = IssuesUrl,
        ),
        AboutPolicyLink(
            title = "Оригинальный проект (MpeiX)",
            subtitle = "github.com/tonykolomeytsev/mpeiapp",
            url = OriginalRepoUrl,
        ),
    ),
)

internal val AboutPrivacyEnglishContent = AboutPrivacyContent(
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
        AboutPolicyItem(null, "No third-party analytics or telemetry SDKs."),
        AboutPolicyItem(null, "No external crash-reporting services (no Firebase, no Crashlytics)."),
        AboutPolicyItem(
            null,
            "No advertising SDKs, trackers, or ad IDs; Android permissions ACCESS_ADSERVICES_AD_ID " +
                "and ACCESS_ADSERVICES_ATTRIBUTION are explicitly removed from the manifest.",
        ),
        AboutPolicyItem(null, "No user profiling or data sharing for marketing."),
    ),
    complianceTitle = "152-FZ compliance and local encryption",
    complianceIntro = "Developers operate no backend servers and do not collect, receive, or store personal data. " +
        "Under Russian Federal Law No. 152-FZ, the developers do not act as a personal data database operator.",
    complianceItems = listOf(
        AboutPolicyItem(
            "BARS credentials: ",
            "login, password, and 2FA codes are never stored on the device and are sent strictly over HTTPS/TLS directly to https://bars.mpei.ru.",
        ),
        AboutPolicyItem(
            "Session cookies: ",
            "stored exclusively on device — encrypted with AES-256-GCM using a non-exportable Android Keystore key on Android, " +
                "and stored in the iOS Keychain on iOS.",
        ),
        AboutPolicyItem(
            "Transport and backup hardening: ",
            "cleartext HTTP traffic and Android system auto-backup are disabled " +
                "(usesCleartextTraffic=\"false\", allowBackup=\"false\").",
        ),
        AboutPolicyItem(
            "Local data: ",
            "schedules, class notes, favorites, theme preferences, and notification settings stay strictly on the device.",
        ),
    ),
    complianceFootnote = "Server-side processing by official MPEI services (ts.mpei.ru, bars.mpei.ru) is governed " +
        "by the university's own policies.",
    endpointsTitle = "Direct network endpoints",
    endpoints = listOf(
        AboutPolicyEndpoint(
            url = "https://ts.mpei.ru/api/",
            description = "Official MPEI schedule API for searching groups, teachers, rooms, and fetching schedules.",
        ),
        AboutPolicyEndpoint(
            url = "https://bars.mpei.ru",
            description = "Official BARS portal (only when signed in): login, 2FA, student selection, grades, attendance, and logout.",
        ),
        AboutPolicyEndpoint(
            url = "https://tile.openstreetmap.org/",
            description = "OpenStreetMap campus map tiles via a dedicated HTTP client without cookies or user/device identifiers " +
                "(standard User-Agent with app name and version only per OSM tile policy).",
        ),
        AboutPolicyEndpoint(
            url = "https://server.arcgisonline.com/ArcGIS/rest/services/",
            description = "Esri satellite map tiles with labels via the same isolated cookie-free client.",
        ),
        AboutPolicyEndpoint(
            url = "https://raw.githubusercontent.com/team-ph4r0s/mpei-next/",
            description = "Static campus map markers and app configuration with no personal data.",
        ),
        AboutPolicyEndpoint(
            url = "https://api.github.com/",
            description = "Android contributors screen only (public GitHub data for tonykolomeytsev/mpeiapp).",
        ),
    ),
    endpointsFootnote = "Requests to the schedule API, GitHub, and static configuration send only technical headers: " +
        "User-Agent, OS type, and current UI locale.",
    permissionsTitle = "Permissions and local notifications",
    permissionsItems = listOf(
        AboutPolicyItem(
            "Baseline permissions: ",
            "minimal only — network, connectivity status, vibration, and optional notifications.",
        ),
        AboutPolicyItem(
            "Optional camera (BARS QR scanner): ",
            "requested only upon your action to scan an attendance QR code. " +
                "Frames are processed strictly on-device, with no recording, storage, or transfer to developer servers.",
        ),
        AboutPolicyItem(
            "Optional when-in-use location: ",
            "requested only when you tap the location control on the campus map. " +
                "Coordinates are processed strictly on-device, with no background tracking and no transfer to developer servers " +
                "(passed to an external navigator only if you explicitly choose a route).",
        ),
        AboutPolicyItem(
            "Never requested: ",
            "contacts, microphone, calls, SMS, or general file storage.",
        ),
        AboutPolicyItem(
            "Notifications: ",
            "generated locally with no developer push servers. Attendance checks (if enabled) run directly from your device to https://bars.mpei.ru.",
        ),
    ),
    deletionTitle = "Data deletion",
    deletionItems = listOf(
        AboutPolicyItem(
            "BARS sign-out: ",
            "notifies bars.mpei.ru and wipes encrypted session cookies (Android Keystore / iOS Keychain). " +
                "On Android, cached profiles, grades, and attendance snapshots are also cleared and background checks stop immediately.",
        ),
        AboutPolicyItem(
            "Session expiration: ",
            "on Android, resetting an expired session clears encrypted cookies, cached profiles, grades, and attendance snapshots.",
        ),
        AboutPolicyItem(
            "Full removal: ",
            "clearing app data in system settings or uninstalling removes all remaining schedules, notes, favorites, and settings.",
        ),
    ),
    externalTitle = "External links and updates",
    externalItems = listOf(
        AboutPolicyItem(
            "External browser: ",
            "tapping links opens your external browser; third-party sites follow their own privacy policies.",
        ),
        AboutPolicyItem(
            "Canonical document: ",
            "always published at docs/PRIVACY_POLICY.md in the repository and updated alongside releases that change requests or storage.",
        ),
    ),
    linksTitle = "Links and contact",
    links = listOf(
        AboutPolicyLink(
            title = "MPEI.Hub repository",
            subtitle = "github.com/team-ph4r0s/mpei-next",
            url = RepoUrl,
        ),
        AboutPolicyLink(
            title = "Issues and privacy questions",
            subtitle = "github.com/team-ph4r0s/mpei-next/issues",
            url = IssuesUrl,
        ),
        AboutPolicyLink(
            title = "Original project (MpeiX)",
            subtitle = "github.com/tonykolomeytsev/mpeiapp",
            url = OriginalRepoUrl,
        ),
    ),
)

@Composable
internal fun AboutPrivacyEndpointsListContent(
    endpoints: List<AboutPolicyEndpoint>,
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
                    .padding(horizontal = AboutPrivacyCardPadding, vertical = CardRowVerticalPadding),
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
            modifier = Modifier.padding(horizontal = AboutPrivacyCardPadding, vertical = CardRowVerticalPadding),
        )
    }
}

@Composable
internal fun AboutPrivacyLinksListContent(
    links: List<AboutPolicyLink>,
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
                    .heightIn(min = AboutPrivacyMinTouchTarget)
                    .clickable(role = Role.Button, onClick = { onOpenUrl(link.url) })
                    .padding(horizontal = AboutPrivacyCardPadding, vertical = CardRowVerticalPadding),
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
