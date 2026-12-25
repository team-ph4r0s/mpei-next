package kekmech.ru.lib_bars_client

/**
 * Result of parsing and validating a QR payload intended for the BARS MPEI portal.
 */
public sealed interface QrParseResult {
    /**
     * A validated canonical HTTPS URL on `bars.mpei.ru` with a derived display title.
     */
    public data class ValidPortalUrl(
        public val url: String,
        public val title: String,
    ) : QrParseResult

    /**
     * Rejected QR payload with a static user-facing Russian error reason.
     * Raw payload contents are never echoed into [reason].
     */
    public data class Invalid(
        public val reason: String,
    ) : QrParseResult
}

/**
 * Strict validator for QR attendance links targeting the BARS MPEI web portal.
 *
 * Rejects empty payloads, ASCII control characters, oversized strings, and any URL
 * rejected by [BarsPortalRouter.resolveSafeUrl]. Never echoes untrusted input in errors.
 */
public object QrAttendanceParser {
    public const val MAX_QR_LENGTH: Int = 1024

    private const val ASCII_CONTROL_LIMIT: Int = 0x20
    private const val ASCII_DELETE: Int = 0x7F
    private const val ASCII_CASE_OFFSET: Int = 32
    private const val ASCII_SPACE: Char = ' '

    private const val REASON_EMPTY: String = "Пустой QR-код"
    private const val REASON_CONTROL_CHARS: String = "Недопустимые символы в ссылке"
    private const val REASON_TOO_LONG: String = "Ссылка превышает допустимую длину"
    private const val REASON_DISALLOWED_URL: String =
        "Разрешены только защищённые ссылки https://bars.mpei.ru"

    private const val TITLE_ATTENDANCE: String = "Отметка посещаемости"
    private const val TITLE_PORTAL: String = "Портал БАРС"

    private val PATH_END_DELIMITERS: CharArray = charArrayOf('?', '#')
    private val ATTENDANCE_PATH_KEYWORDS: List<String> = listOf("lesson", "attend", "qr", "mark")

    /**
     * Validates [raw] QR text and returns a canonical [QrParseResult.ValidPortalUrl]
     * or a static [QrParseResult.Invalid] reason.
     */
    public fun parse(raw: String): QrParseResult {
        if (raw.isEmpty()) return QrParseResult.Invalid(REASON_EMPTY)
        if (containsControlChar(raw)) return QrParseResult.Invalid(REASON_CONTROL_CHARS)

        val candidate = raw.trim(ASCII_SPACE)
        if (candidate.isEmpty()) return QrParseResult.Invalid(REASON_EMPTY)
        if (candidate.length > MAX_QR_LENGTH) return QrParseResult.Invalid(REASON_TOO_LONG)

        val canonicalUrl = BarsPortalRouter.resolveSafeUrl(candidate)
            ?: return QrParseResult.Invalid(REASON_DISALLOWED_URL)

        return QrParseResult.ValidPortalUrl(
            url = canonicalUrl,
            title = deriveTitle(canonicalUrl),
        )
    }

    private fun containsControlChar(value: String): Boolean =
        value.any { ch -> ch.code < ASCII_CONTROL_LIMIT || ch.code == ASCII_DELETE }

    private fun deriveTitle(canonicalUrl: String): String {
        val lowerPath = lowercaseAscii(extractPath(canonicalUrl))
        val isAttendance = ATTENDANCE_PATH_KEYWORDS.any { keyword -> lowerPath.contains(keyword) }
        return if (isAttendance) TITLE_ATTENDANCE else TITLE_PORTAL
    }

    private fun extractPath(canonicalUrl: String): String {
        val withoutOrigin = canonicalUrl.removePrefix(BarsPortalRouter.BASE_URL)
        val pathEnd = withoutOrigin.indexOfAny(PATH_END_DELIMITERS)
        return if (pathEnd == -1) withoutOrigin else withoutOrigin.substring(0, pathEnd)
    }

    private fun lowercaseAscii(value: String): String = buildString(value.length) {
        for (ch in value) {
            append(if (ch in 'A'..'Z') ch + ASCII_CASE_OFFSET else ch)
        }
    }
}
