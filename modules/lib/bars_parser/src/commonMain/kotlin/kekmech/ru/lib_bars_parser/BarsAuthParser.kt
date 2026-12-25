package kekmech.ru.lib_bars_parser

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document

private val AF2_CALL = Regex(
    """af2_code_send\(\s*['"]([^'"]*)['"]\s*,\s*['"]([^'"]*)['"]\s*,\s*['"](\d+)['"](?:\s*,\s*['"](\d+)['"])?\s*\)""",
)
private const val MAX_JSON_DEPTH = 64
private val EMPTY_SEND_CODE_RESULT = BarsSendCodeResult(success = null, message = null, error = null)

/**
 * Parser of the pages of the sign-in: the form with the login and the password and the page of the second factor.
 * Like [BarsHtmlParser] it reads text and does nothing else: the requests and the cookies are somebody else's job.
 */
object BarsAuthParser {

    /**
     * The form of the sign-in page.
     * @throws BarsParseException if there is no form with a password input in [html]
     */
    fun parseLoginForm(html: String): BarsLoginForm {
        val document = Ksoup.parse(html)
        val password = document.selectFirst("input[type=password]")
            ?: throw BarsParseException("There is no password input, it is not the sign-in page")
        val form = password.parents().firstOrNull { it.tagName() == "form" }
            ?: throw BarsParseException("The password input is not in a form")
        val account = form.selectFirst("input[type=text][name]")
            ?: throw BarsParseException("There is no login input in the sign-in form")

        return BarsLoginForm(
            action = form.attr("action"),
            method = form.attr("method").ifEmpty { "get" }.lowercase(),
            accountField = account.attr("name"),
            passwordField = password.attr("name"),
            rememberMeField = form.selectFirst("input[type=checkbox][name]")?.attr("name"),
            hiddenFields = form.select("input[type=hidden][name]").associate { it.attr("name") to it.attr("value") },
        )
    }

    /**
     * The page that asks for a code: the way that it starts with and the other ways to get a code.
     * @throws BarsParseException if there is no `af2_code_send` on the page
     */
    fun parseTwoFactorPage(html: String): BarsTwoFactorPage {
        val document = Ksoup.parse(html)

        val buttons = document.select("[onclick*=af2_code_send]").mapNotNull { element ->
            AF2_CALL.find(element.attr("onclick"))?.let { call ->
                val caption = element.attr("data-text").ifEmpty { element.text() }
                Triple(element.id(), call, normalizeBarsText(caption))
            }
        }
        val scriptCall = AF2_CALL.find(document.select("script").joinToString("\n") { it.data() })
        if (buttons.isEmpty() && scriptCall == null) {
            throw BarsParseException("There is no af2_code_send on the page, it is not the second factor page")
        }

        val providers = buttons.map { (id, call, caption) ->
            provider(buttonId = id, tid = call.groupValues[3], length = call.groupValues[4].ifEmpty { "4" }, caption = caption)
        }
        val default = if (scriptCall != null) {
            val tid = scriptCall.groupValues[3]
            val buttonId = scriptCall.groupValues[1]
            val caption = buttons.firstOrNull { it.first == buttonId }?.third
                ?: buttons.firstOrNull { it.second.groupValues[3] == tid }?.third
                .orEmpty()
            provider(buttonId, tid, scriptCall.groupValues[4].ifEmpty { "6" }, caption)
        } else {
            providers.first()
        }

        return BarsTwoFactorPage(
            default = default,
            providers = (listOf(default) + providers).distinctBy { it.tid },
            sendCodeUrl = (scriptCall ?: buttons.first().second).groupValues[2],
            error = findError(document),
            form = parseCodeForm(document),
        )
    }

    private fun parseCodeForm(document: Document): BarsTwoFactorForm? {
        val input = document.selectFirst("input[name=AF2_Code]") ?: return null
        val form = input.parents().firstOrNull { it.tagName() == "form" } ?: return null
        return BarsTwoFactorForm(
            action = form.attr("action"),
            codeField = input.attr("name"),
            codeLength = input.attr("maxlength").toIntOrNull(),
            hiddenFields = form.select("input[type=hidden][name]").associate { it.attr("name") to it.attr("value") },
        )
    }

    /** The error that a page shows under the form ("Пользователь не найден", a wrong code), null if there is none. */
    fun parseFormError(html: String): String? = findError(Ksoup.parse(html))

    /** The answer of the request that sends a code. Anything that is not understood stays null. */
    fun parseSendCodeResult(json: String): BarsSendCodeResult = JsonScanner(json).parseSendCodeResult()

    private fun findError(document: Document): String? =
        document.select(".alert-danger, .field-validation-error, .validation-summary-errors")
            .map { normalizeBarsText(it.text()) }
            .firstOrNull { it.isNotEmpty() }

    private fun provider(buttonId: String, tid: String, length: String, caption: String) = BarsTwoFactorProvider(
        kind = resolveKind(tid = tid, length = length, caption = caption),
        buttonId = buttonId,
        tid = tid,
        codeLength = length.toIntOrNull() ?: 4,
        caption = caption,
    )

    /** What BARS means by a `tid`: it is told by the caption first, because 5 is used for both a TOTP and an e-mail. */
    private fun resolveKind(tid: String, length: String, caption: String): BarsTwoFactorKind {
        val text = caption.lowercase()
        return when {
            "почт" in text || "email" in text || "e-mail" in text -> BarsTwoFactorKind.EMAIL
            "одноразов" in text || "totp" in text || "authenticator" in text -> BarsTwoFactorKind.TOTP
            "макс" in text || "max" in text || tid == "3" -> BarsTwoFactorKind.MAX
            "telegram" in text || "телеграм" in text -> BarsTwoFactorKind.TELEGRAM
            "vk" in text || "вконтакт" in text || tid == "2" -> BarsTwoFactorKind.VK
            tid == "5" -> if (length == "6") BarsTwoFactorKind.TOTP else BarsTwoFactorKind.EMAIL
            tid == "1" -> BarsTwoFactorKind.TELEGRAM
            else -> BarsTwoFactorKind.MAX
        }
    }
}

/**
 * Minimal RFC 8259 JSON object scanner extracting only top-level `success`, `message`, and `error` fields.
 * Nested objects and arrays are fully validated and skipped without leaking duplicate inner keys.
 */
private class JsonScanner(private val input: String) {
    private var pos = 0

    fun parseSendCodeResult(): BarsSendCodeResult {
        skipWhitespace()
        if (!consume('{')) return EMPTY_SEND_CODE_RESULT

        skipWhitespace()
        if (consume('}')) return EMPTY_SEND_CODE_RESULT

        var success: Boolean? = null
        var message: String? = null
        var error: String? = null

        while (true) {
            skipWhitespace()
            val key = readString() ?: return EMPTY_SEND_CODE_RESULT
            skipWhitespace()
            if (!consume(':')) return EMPTY_SEND_CODE_RESULT
            skipWhitespace()

            when (key) {
                "success" -> {
                    val ch = peek() ?: return EMPTY_SEND_CODE_RESULT
                    success = when (ch) {
                        't' -> if (consumeLiteral("true")) true else return EMPTY_SEND_CODE_RESULT
                        'f' -> if (consumeLiteral("false")) false else return EMPTY_SEND_CODE_RESULT
                        else -> {
                            if (!skipValue(depth = 1)) return EMPTY_SEND_CODE_RESULT
                            null
                        }
                    }
                }
                "message" -> {
                    message = readStringOrSkip() ?: if (wasValidNonString) null else return EMPTY_SEND_CODE_RESULT
                }
                "error" -> {
                    error = readStringOrSkip() ?: if (wasValidNonString) null else return EMPTY_SEND_CODE_RESULT
                }
                else -> if (!skipValue(depth = 1)) return EMPTY_SEND_CODE_RESULT
            }

            skipWhitespace()
            when {
                consume(',') -> continue
                consume('}') -> break
                else -> return EMPTY_SEND_CODE_RESULT
            }
        }

        skipWhitespace()
        return if (pos == input.length) {
            BarsSendCodeResult(success = success, message = message, error = error)
        } else {
            EMPTY_SEND_CODE_RESULT
        }
    }

    private var wasValidNonString = false

    private fun readStringOrSkip(): String? {
        wasValidNonString = false
        if (peek() == '"') return readString()
        wasValidNonString = skipValue(depth = 1)
        return null
    }

    private fun readString(): String? {
        val sb = StringBuilder()
        return if (scanString(sb)) sb.toString() else null
    }

    private fun scanString(target: StringBuilder?): Boolean {
        if (!consume('"')) return false
        while (pos < input.length) {
            val ch = input[pos++]
            when {
                ch == '"' -> return true
                ch == '\\' -> if (!readEscape(target)) return false
                ch.code < 0x20 -> return false
                else -> target?.append(ch)
            }
        }
        return false
    }

    private fun readEscape(target: StringBuilder?): Boolean {
        if (pos >= input.length) return false
        return when (input[pos++]) {
            '"' -> { target?.append('"'); true }
            '\\' -> { target?.append('\\'); true }
            '/' -> { target?.append('/'); true }
            'b' -> { target?.append('\b'); true }
            'f' -> { target?.append('\u000C'); true }
            'n' -> { target?.append('\n'); true }
            'r' -> { target?.append('\r'); true }
            't' -> { target?.append('\t'); true }
            'u' -> readUnicodeEscape(target)
            else -> false
        }
    }

    private fun readUnicodeEscape(target: StringBuilder?): Boolean {
        val high = readHex4() ?: return false
        if (high in 0xD800..0xDBFF) {
            if (pos + 2 > input.length || input[pos] != '\\' || input[pos + 1] != 'u') return false
            pos += 2
            val low = readHex4() ?: return false
            if (low !in 0xDC00..0xDFFF) return false
            target?.append(high.toChar())
            target?.append(low.toChar())
        } else if (high in 0xDC00..0xDFFF) {
            return false
        } else {
            target?.append(high.toChar())
        }
        return true
    }

    private fun readHex4(): Int? {
        if (pos + 4 > input.length) return null
        var value = 0
        repeat(4) {
            val digit = input[pos++].digitToIntOrNull(16) ?: return null
            value = (value shl 4) or digit
        }
        return value
    }

    private fun skipValue(depth: Int): Boolean {
        if (depth > MAX_JSON_DEPTH) return false
        val ch = peek() ?: return false
        return when (ch) {
            '"' -> scanString(target = null)
            '{' -> skipObject(depth)
            '[' -> skipArray(depth)
            't' -> consumeLiteral("true")
            'f' -> consumeLiteral("false")
            'n' -> consumeLiteral("null")
            '-', in '0'..'9' -> skipNumber()
            else -> false
        }
    }

    private fun skipObject(depth: Int): Boolean {
        if (!consume('{')) return false
        skipWhitespace()
        if (consume('}')) return true
        while (true) {
            skipWhitespace()
            if (!scanString(target = null)) return false
            skipWhitespace()
            if (!consume(':')) return false
            skipWhitespace()
            if (!skipValue(depth + 1)) return false
            skipWhitespace()
            when {
                consume(',') -> continue
                consume('}') -> return true
                else -> return false
            }
        }
    }

    private fun skipArray(depth: Int): Boolean {
        if (!consume('[')) return false
        skipWhitespace()
        if (consume(']')) return true
        while (true) {
            skipWhitespace()
            if (!skipValue(depth + 1)) return false
            skipWhitespace()
            when {
                consume(',') -> continue
                consume(']') -> return true
                else -> return false
            }
        }
    }

    private fun skipNumber(): Boolean {
        consume('-')
        val first = peek() ?: return false
        when {
            first == '0' -> pos++
            first in '1'..'9' -> {
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            else -> return false
        }
        if (consume('.') && !skipDigits()) return false
        val exp = peek()
        if (exp == 'e' || exp == 'E') {
            pos++
            if (peek() == '+' || peek() == '-') pos++
            if (!skipDigits()) return false
        }
        return true
    }

    private fun skipDigits(): Boolean {
        val start = pos
        while (pos < input.length && input[pos] in '0'..'9') pos++
        return pos > start
    }

    private fun skipWhitespace() {
        while (pos < input.length) {
            when (input[pos]) {
                ' ', '\t', '\r', '\n' -> pos++
                else -> return
            }
        }
    }

    private fun peek(): Char? = if (pos < input.length) input[pos] else null

    private fun consume(expected: Char): Boolean {
        if (pos < input.length && input[pos] == expected) {
            pos++
            return true
        }
        return false
    }

    private fun consumeLiteral(literal: String): Boolean {
        if (input.startsWith(literal, startIndex = pos)) {
            pos += literal.length
            return true
        }
        return false
    }
}
