package kekmech.ru.lib_bars_client

public enum class BarsPortalCategory {
    LKS,
    LKP,
    LKG,
    LKPOD,
    GEK,
    COMMON,
}

public data class BarsPortalEntry(
    public val id: String,
    public val title: String,
    public val subtitle: String,
    public val category: BarsPortalCategory,
    public val url: String,
)

/**
 * Strict allowlist validator and curated route catalog for the BARS MPEI web portal.
 *
 * Only HTTPS links to `bars.mpei.ru` (standard port 443, no userinfo, no subdomains,
 * no backslashes, no control characters, and no path traversal) are accepted.
 *
 * Note: the three `LKS` routes mirror the verified paths in [BarsEndpoints]. Routes for
 * `LKP`, `LKG`, `LKPOD`, `GEK`, and `COMMON` are canonical portal placeholders organized
 * by BARS manual section until live role-account verification is available.
 */
public object BarsPortalRouter {
    public const val BASE_URL: String = "https://bars.mpei.ru"
    public const val MAX_URL_LENGTH: Int = 2048
    public val ALLOWED_HOSTS: Set<String> = setOf("bars.mpei.ru")

    private const val HTTPS_PREFIX: String = "https://"
    private const val DEFAULT_HTTPS_PORT: String = "443"
    private const val BARS_WEB_PREFIX: String = "/bars_web"
    private const val ASCII_CONTROL_LIMIT: Int = 0x20
    private const val ASCII_DELETE: Int = 0x7F
    private const val BACKSLASH_CODE: Int = 0x5C
    private val AUTHORITY_DELIMITERS: CharArray = charArrayOf('/', '?', '#')
    private val PATH_END_DELIMITERS: CharArray = charArrayOf('?', '#')

    public val CATALOG: List<BarsPortalEntry> = listOf(
        // LKS: verified paths from BarsEndpoints
        BarsPortalEntry(
            id = "lks_marks",
            title = "Успеваемость",
            subtitle = "Текущие баллы, КМ и оценки за семестр",
            category = BarsPortalCategory.LKS,
            url = "$BASE_URL/bars_web/ST_Study/Main/Main",
        ),
        BarsPortalEntry(
            id = "lks_attendance",
            title = "Посещаемость",
            subtitle = "Журнал посещений и пропусков занятий",
            category = BarsPortalCategory.LKS,
            url = "$BASE_URL/bars_web/ST_Study/Lesson__Student/ListStudent__Lesson__Student",
        ),
        BarsPortalEntry(
            id = "lks_summary",
            title = "Сводка по семестрам",
            subtitle = "Итоговые оценки и зачетная книжка",
            category = BarsPortalCategory.LKS,
            url = "$BASE_URL/bars_web/ST_Study/Main/Summary",
        ),
        // LKP: teacher workspace
        BarsPortalEntry(
            id = "lkp_journal",
            title = "Журнал преподавателя",
            subtitle = "Учет посещаемости и работы студентов на занятиях",
            category = BarsPortalCategory.LKP,
            url = "$BASE_URL/bars_web/LKP/Journal",
        ),
        BarsPortalEntry(
            id = "lkp_km_pa",
            title = "КМ и промежуточная аттестация",
            subtitle = "Ведение контрольных мероприятий и рейтинговых баллов",
            category = BarsPortalCategory.LKP,
            url = "$BASE_URL/bars_web/LKP/ControlMeasures",
        ),
        BarsPortalEntry(
            id = "lkp_statements",
            title = "Ведомости",
            subtitle = "Заполнение и подписание аттестационных ведомостей",
            category = BarsPortalCategory.LKP,
            url = "$BASE_URL/bars_web/LKP/Sheets",
        ),
        BarsPortalEntry(
            id = "lkp_schedule",
            title = "Расписание преподавателя",
            subtitle = "Занятия, аудитории и экзаменационные консультации",
            category = BarsPortalCategory.LKP,
            url = "$BASE_URL/bars_web/LKP/Schedule",
        ),
        BarsPortalEntry(
            id = "lkp_workload",
            title = "Учебная нагрузка",
            subtitle = "Распределение часов по дисциплинам и видам работ",
            category = BarsPortalCategory.LKP,
            url = "$BASE_URL/bars_web/LKP/Workload",
        ),
        BarsPortalEntry(
            id = "lkp_rpd",
            title = "Рабочие программы (РПД)",
            subtitle = "Просмотр и сопровождение рабочих программ дисциплин",
            category = BarsPortalCategory.LKP,
            url = "$BASE_URL/bars_web/LKP/RPD",
        ),
        // LKG: curator / group workspace
        BarsPortalEntry(
            id = "lkg_groups",
            title = "Учебные группы",
            subtitle = "Списки студентов и карточки курируемых групп",
            category = BarsPortalCategory.LKG,
            url = "$BASE_URL/bars_web/LKG/Groups",
        ),
        BarsPortalEntry(
            id = "lkg_summaries",
            title = "Сводки по группам",
            subtitle = "Анализ успеваемости, долгов и посещаемости",
            category = BarsPortalCategory.LKG,
            url = "$BASE_URL/bars_web/LKG/Summary",
        ),
        BarsPortalEntry(
            id = "lkg_orders",
            title = "Приказы и распоряжения",
            subtitle = "Движение контингента и учебные приказы по группам",
            category = BarsPortalCategory.LKG,
            url = "$BASE_URL/bars_web/LKG/Orders",
        ),
        // LKPOD: department workspace
        BarsPortalEntry(
            id = "lkpod_department",
            title = "Подразделение и кафедра",
            subtitle = "Сведения о кафедре, сотрудниках и учебных планах",
            category = BarsPortalCategory.LKPOD,
            url = "$BASE_URL/bars_web/LKPOD/Department",
        ),
        BarsPortalEntry(
            id = "lkpod_tasks",
            title = "Задачи и поручения",
            subtitle = "Контроль исполнения поручений подразделения",
            category = BarsPortalCategory.LKPOD,
            url = "$BASE_URL/bars_web/LKPOD/Tasks",
        ),
        BarsPortalEntry(
            id = "lkpod_approvals",
            title = "Согласования",
            subtitle = "Листы согласования документов и ведомостей",
            category = BarsPortalCategory.LKPOD,
            url = "$BASE_URL/bars_web/LKPOD/Approvals",
        ),
        // GEK: state examination commissions
        BarsPortalEntry(
            id = "gek_commissions",
            title = "Комиссии ГЭК",
            subtitle = "Состав комиссий, заседания и протоколы",
            category = BarsPortalCategory.GEK,
            url = "$BASE_URL/bars_web/GEK/Commissions",
        ),
        BarsPortalEntry(
            id = "gek_vkr",
            title = "Выпускные квалификационные работы",
            subtitle = "Темы, руководители, допуски и результаты защит",
            category = BarsPortalCategory.GEK,
            url = "$BASE_URL/bars_web/GEK/VKR",
        ),
        // COMMON: shared portal services
        BarsPortalEntry(
            id = "common_surveys",
            title = "Опросы и анкетирование",
            subtitle = "Университетские анкеты и оценка качества обучения",
            category = BarsPortalCategory.COMMON,
            url = "$BASE_URL/bars_web/Common/Surveys",
        ),
        BarsPortalEntry(
            id = "common_mailings",
            title = "Рассылки и уведомления",
            subtitle = "Информационные сообщения от подразделений МЭИ",
            category = BarsPortalCategory.COMMON,
            url = "$BASE_URL/bars_web/Common/Mailings",
        ),
        BarsPortalEntry(
            id = "common_2fa",
            title = "Настройки 2FA",
            subtitle = "Управление двухфакторной аутентификацией аккаунта",
            category = BarsPortalCategory.COMMON,
            url = "$BASE_URL/bars_web/Account/TwoFactor",
        ),
        BarsPortalEntry(
            id = "common_employee_schedule",
            title = "Расписание сотрудников",
            subtitle = "График работы и занятий сотрудников университета",
            category = BarsPortalCategory.COMMON,
            url = "$BASE_URL/bars_web/Common/EmployeeSchedule",
        ),
        BarsPortalEntry(
            id = "common_directory",
            title = "Справочник контактов",
            subtitle = "Поиск подразделений и сотрудников МЭИ",
            category = BarsPortalCategory.COMMON,
            url = "$BASE_URL/bars_web/Common/Directory",
        ),
    )

    public fun isAllowedPortalUrl(url: String): Boolean =
        parseAndCanonicalize(url) != null

    public fun resolveSafeUrl(relativeOrFullUrl: String): String? {
        if (relativeOrFullUrl.isEmpty() || relativeOrFullUrl.length > MAX_URL_LENGTH) return null
        if (hasUnsafeRawChars(relativeOrFullUrl)) return null
        if (relativeOrFullUrl.startsWith('/')) {
            if (relativeOrFullUrl.startsWith("//")) return null
            if (!hasBarsWebPrefix(relativeOrFullUrl)) return null
            return parseAndCanonicalize(BASE_URL + relativeOrFullUrl)
        }
        return parseAndCanonicalize(relativeOrFullUrl)
    }

    public fun entriesFor(category: BarsPortalCategory): List<BarsPortalEntry> =
        CATALOG.filter { it.category == category }

    private fun parseAndCanonicalize(url: String): String? {
        if (url.isEmpty() || url.length > MAX_URL_LENGTH) return null
        if (hasUnsafeRawChars(url)) return null
        if (!url.startsWith(HTTPS_PREFIX, ignoreCase = true)) return null

        val afterScheme = url.substring(HTTPS_PREFIX.length)
        val authorityEnd = afterScheme.indexOfAny(AUTHORITY_DELIMITERS)
        val authority = if (authorityEnd == -1) afterScheme else afterScheme.substring(0, authorityEnd)
        val suffix = if (authorityEnd == -1) "" else afterScheme.substring(authorityEnd)

        if (!isAllowedAuthority(authority)) return null
        if (hasTraversalOrUnsafeEncoding(suffix)) return null

        val canonical = BASE_URL + suffix
        return if (canonical.length <= MAX_URL_LENGTH) canonical else null
    }

    private fun isAllowedAuthority(authority: String): Boolean {
        if (authority.isEmpty()) return false
        if (authority.contains('@') || authority.contains("%40", ignoreCase = true)) return false

        val colonIndex = authority.indexOf(':')
        val host = if (colonIndex == -1) {
            authority
        } else {
            if (authority.indexOf(':', colonIndex + 1) != -1) return false
            val port = authority.substring(colonIndex + 1)
            if (port != DEFAULT_HTTPS_PORT) return false
            authority.substring(0, colonIndex)
        }
        return lowercaseAscii(host) in ALLOWED_HOSTS
    }

    private fun hasBarsWebPrefix(relativePath: String): Boolean {
        if (!relativePath.startsWith(BARS_WEB_PREFIX, ignoreCase = true)) return false
        if (relativePath.length == BARS_WEB_PREFIX.length) return true
        val boundary = relativePath[BARS_WEB_PREFIX.length]
        return boundary == '/' || boundary == '?' || boundary == '#'
    }

    private fun hasUnsafeRawChars(value: String): Boolean {
        for (ch in value) {
            if (ch.code < ASCII_CONTROL_LIMIT || ch.code == ASCII_DELETE) return true
            if (ch == '\\' || ch.isWhitespace()) return true
        }
        return false
    }

    private fun hasTraversalOrUnsafeEncoding(suffix: String): Boolean {
        if (suffix.isEmpty()) return false
        if (suffix.contains("..")) return true

        val lowerSuffix = lowercaseAscii(suffix)
        if (
            lowerSuffix.contains("%2e%2e") ||
            lowerSuffix.contains("%252e") ||
            lowerSuffix.contains("%252f") ||
            lowerSuffix.contains("%255c")
        ) {
            return true
        }

        val pathEnd = lowerSuffix.indexOfAny(PATH_END_DELIMITERS)
        val lowerPath = if (pathEnd == -1) lowerSuffix else lowerSuffix.substring(0, pathEnd)
        if (lowerPath.contains("%2e.") || lowerPath.contains(".%2e")) {
            return true
        }

        return containsEncodedControlOrBackslash(suffix)
    }

    private fun containsEncodedControlOrBackslash(value: String): Boolean {
        var i = 0
        while (i + 2 < value.length) {
            if (value[i] == '%') {
                val hi = hexValue(value[i + 1])
                val lo = hexValue(value[i + 2])
                if (hi >= 0 && lo >= 0) {
                    val byte = (hi shl 4) or lo
                    if (byte < ASCII_CONTROL_LIMIT || byte == ASCII_DELETE || byte == BACKSLASH_CODE) {
                        return true
                    }
                    i += 3
                } else {
                    i += 1
                }
            } else {
                i += 1
            }
        }
        return false
    }

    private fun hexValue(ch: Char): Int = when (ch) {
        in '0'..'9' -> ch - '0'
        in 'a'..'f' -> ch - 'a' + 10
        in 'A'..'F' -> ch - 'A' + 10
        else -> -1
    }

    private fun lowercaseAscii(value: String): String = buildString(value.length) {
        for (ch in value) {
            append(if (ch in 'A'..'Z') ch + 32 else ch)
        }
    }
}
