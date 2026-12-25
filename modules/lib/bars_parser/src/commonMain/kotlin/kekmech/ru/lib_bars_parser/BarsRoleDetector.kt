package kekmech.ru.lib_bars_parser

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element

/** Roles available to an authenticated user inside the BARS portal. */
public enum class BarsRole {
    STUDENT,
    TEACHER,
    CURATOR,
    DEPARTMENT_HEAD,
    GEK,
}

/** Detected BARS portal capabilities and optional user display name. */
public data class BarsPortalCapabilities(
    public val roles: Set<BarsRole>,
    public val displayName: String?,
    public val hasStudentCabinet: Boolean,
    public val hasEmployeeCabinet: Boolean,
)

/**
 * Detects available BARS portal roles and optional user display name from an HTML page.
 * Safe against empty, malformed, or unrecognized HTML and never throws.
 */
public object BarsRoleDetector {

    private const val NAV_SELECTOR = "nav a, nav li, nav button, nav span, .nav-link, .navbar-nav a, .dropdown-item, .sidebar a, [role=navigation] a"
    private const val HEADING_SELECTOR = "h1, h2, h3, h4, h5, h6"
    private const val EXPLICIT_USER_SELECTOR =
        "[data-user-name], .user-name, .user-fio, .account-name, .profile-name, .navbar-user, #user-name, #userName, #lblUserName, #userDropdown, #navbarUserDropdown"
    private const val FORM_HEADER_NAME_SELECTOR = "#div-FormHeader .col-sm > span.fw-bold"
    private const val NAVBAR_CHROME_SELECTOR = ".navbar .dropdown-toggle, nav .dropdown-toggle, header .dropdown-toggle, .navbar-text, nav .navbar-text"
    private const val NAVBAR_LINKS_SELECTOR = "nav a[href], header a[href], .navbar a[href]"

    private const val MIN_NAME_LENGTH = 2
    private const val MAX_NAME_LENGTH = 100

    private val ROLE_RULES: List<RoleRule> = listOf(
        RoleRule(
            role = BarsRole.STUDENT,
            hrefTokens = listOf("/student/", "liststudent"),
            labelSubstrings = listOf("успеваемость", "посещение"),
            labelWords = listOf("лкс"),
        ),
        RoleRule(
            role = BarsRole.TEACHER,
            hrefTokens = listOf("/lecturer/", "/employee/"),
            labelSubstrings = listOf("преподаватель", "ведомости", "журнал"),
            labelWords = listOf("лкп"),
        ),
        RoleRule(
            role = BarsRole.CURATOR,
            hrefTokens = listOf("/curator/"),
            labelSubstrings = listOf("куратор"),
            labelWords = listOf("лкг"),
        ),
        RoleRule(
            role = BarsRole.DEPARTMENT_HEAD,
            hrefTokens = listOf("/department/", "/sf/"),
            labelSubstrings = listOf("подразделение", "кафедра"),
            labelWords = listOf("лкпод"),
        ),
        RoleRule(
            role = BarsRole.GEK,
            hrefTokens = listOf("/gek/", "/gec/"),
            labelSubstrings = emptyList(),
            labelWords = listOf("гэк"),
        ),
    )

    private val DISPLAY_NAME_PREFIXES: List<String> = listOf(
        "вы вошли как:",
        "вы вошли как",
        "пользователь:",
        "фио:",
    )

    private val PROFILE_HREF_TOKENS: List<String> = listOf("profile", "userinfo", "account")
    private val LOGOUT_HREF_TOKENS: List<String> = listOf("logout", "logoff", "signout", "sign_out")

    private val IGNORED_DISPLAY_NAMES: Set<String> = setOf(
        "барс",
        "барс мэи",
        "мэи",
        "выход",
        "выйти",
        "войти",
        "вход",
        "меню",
        "кабинет",
        "кабинеты",
        "личный кабинет",
        "главная",
        "настройки",
        "помощь",
        "справка",
        "уведомления",
        "лкс",
        "лкп",
        "лкг",
        "лкпод",
        "гэк",
        "профиль",
        "учебный год",
        "семестр",
        "сменить роль",
        "сменить",
        "студент",
        "преподаватель",
        "куратор",
        "подразделение",
        "кафедра",
        "ведомости",
        "журнал",
        "успеваемость",
        "посещение",
        "logout",
        "sign out",
        "login",
        "sign in",
        "menu",
        "profile",
        "settings",
        "account",
    )

    private val EMPTY_CAPABILITIES = BarsPortalCapabilities(
        roles = emptySet(),
        displayName = null,
        hasStudentCabinet = false,
        hasEmployeeCabinet = false,
    )

    public fun detect(html: String): BarsPortalCapabilities {
        if (html.isBlank()) return EMPTY_CAPABILITIES

        val document = try {
            Ksoup.parse(html)
        } catch (_: Exception) {
            return EMPTY_CAPABILITIES
        }

        val hrefs = mutableListOf<String>()
        val texts = mutableListOf<String>()

        collectLinkSignals(document, hrefs, texts)
        collectElementTexts(document.select(NAV_SELECTOR), texts)
        collectElementTexts(document.select(HEADING_SELECTOR), texts)

        val title = normalizeBarsText(document.title()).lowercase()
        if (title.isNotEmpty()) texts += title

        val bodyText = normalizeBarsText(document.body().text()).lowercase()
        if (bodyText.isNotEmpty()) texts += bodyText

        val roles = buildSet {
            for (rule in ROLE_RULES) {
                if (rule.matches(hrefs, texts)) {
                    add(rule.role)
                }
            }
        }

        return BarsPortalCapabilities(
            roles = roles,
            displayName = extractDisplayName(document),
            hasStudentCabinet = BarsRole.STUDENT in roles,
            hasEmployeeCabinet = roles.any { it != BarsRole.STUDENT },
        )
    }

    private fun collectLinkSignals(
        document: Document,
        hrefs: MutableList<String>,
        texts: MutableList<String>,
    ) {
        for (link in document.select("a[href]")) {
            val href = link.attr("href").trim().lowercase()
            if (href.isNotEmpty()) hrefs += href
            addNormalizedText(link.text(), texts)
            addNormalizedText(link.attr("title"), texts)
            addNormalizedText(link.attr("aria-label"), texts)
        }
    }

    private fun collectElementTexts(elements: Iterable<Element>, texts: MutableList<String>) {
        for (element in elements) {
            addNormalizedText(element.text(), texts)
            addNormalizedText(element.attr("title"), texts)
            addNormalizedText(element.attr("aria-label"), texts)
        }
    }

    private fun addNormalizedText(raw: String, out: MutableList<String>) {
        val normalized = normalizeBarsText(raw).lowercase()
        if (normalized.isNotEmpty()) out += normalized
    }

    private fun extractDisplayName(document: Document): String? {
        for (element in document.select(EXPLICIT_USER_SELECTOR)) {
            val candidate = element.attr("data-user-name").ifBlank { element.text() }
            cleanDisplayName(candidate, requireMultiWord = false)?.let { return it }
        }

        document.selectFirst(FORM_HEADER_NAME_SELECTOR)?.text()?.let { raw ->
            cleanDisplayName(raw, requireMultiWord = false)?.let { return it }
        }

        for (link in document.select(NAVBAR_LINKS_SELECTOR)) {
            val href = link.attr("href").lowercase()
            if (PROFILE_HREF_TOKENS.any { it in href } && LOGOUT_HREF_TOKENS.none { it in href }) {
                cleanDisplayName(link.text(), requireMultiWord = true)?.let { return it }
            }
        }

        for (element in document.select(NAVBAR_CHROME_SELECTOR)) {
            cleanDisplayName(element.text(), requireMultiWord = true)?.let { return it }
        }

        return null
    }

    private fun cleanDisplayName(raw: String, requireMultiWord: Boolean): String? {
        var text = normalizeBarsText(raw)
        if (text.isEmpty()) return null

        val lowerInitial = text.lowercase()
        for (prefix in DISPLAY_NAME_PREFIXES) {
            if (lowerInitial.startsWith(prefix)) {
                text = text.substring(prefix.length).trim()
                break
            }
        }

        text = text.substringBefore('(').trim()
        if (text.length !in MIN_NAME_LENGTH..MAX_NAME_LENGTH) return null
        if (text.none { it.isLetter() }) return null

        val lower = text.lowercase()
        if (lower in IGNORED_DISPLAY_NAMES) return null

        if (requireMultiWord) {
            if (text.any { it.isDigit() }) return null
            val hasMultipleWords = text.count { it == ' ' } >= 1
            val hasInitials = '.' in text
            if (!hasMultipleWords && !hasInitials) return null
        }

        return text
    }

    private fun containsWord(haystack: String, needle: String): Boolean {
        var startIndex = 0
        while (startIndex <= haystack.length - needle.length) {
            val index = haystack.indexOf(needle, startIndex)
            if (index < 0) return false
            val endIndex = index + needle.length
            val leftOk = index == 0 || !haystack[index - 1].isLetterOrDigit()
            val rightOk = endIndex == haystack.length || !haystack[endIndex].isLetterOrDigit()
            if (leftOk && rightOk) return true
            startIndex = index + 1
        }
        return false
    }

    private data class RoleRule(
        val role: BarsRole,
        val hrefTokens: List<String>,
        val labelSubstrings: List<String>,
        val labelWords: List<String>,
    ) {
        fun matches(hrefs: List<String>, texts: List<String>): Boolean {
            if (hrefs.any { href -> hrefTokens.any { token -> token in href } }) return true
            return texts.any { text ->
                labelSubstrings.any { label -> label in text } ||
                    labelWords.any { word -> containsWord(text, word) }
            }
        }
    }
}
