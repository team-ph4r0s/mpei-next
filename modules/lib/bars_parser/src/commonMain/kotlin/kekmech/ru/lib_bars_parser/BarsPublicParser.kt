package kekmech.ru.lib_bars_parser

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element

private const val MAX_JSON_DEPTH = 64
private const val SCHEDULE_TABLE_ID = "tbl__PartialSchedule"
private const val SCHEDULE_COLUMN_COUNT = 6
private const val MIN_DIRECTORY_COLUMNS = 2
private const val MAILTO_PREFIX = "mailto:"
private const val TEL_PREFIX = "tel:"
private const val JAVASCRIPT_PREFIX = "javascript:"

private const val KEY_INSTITUTE_ID = "id"
private const val KEY_INSTITUTE_NAME = "text"
private const val KEY_INSTITUTE_DISABLED = "disabled"

private const val SCHEDULE_HEADER_LABEL = "преподаватель"
private val DIRECTORY_HEADER_NAMES = setOf("фио", "ф.и.о.", "ф.и.о", "сотрудник", "преподаватель", "руководитель", "name")
private val EMPTY_ROW_MARKERS = setOf("нет данных", "данные отсутствуют", "данные не найдены", "загрузка", "загрузка...")
private val PLACEHOLDER_VALUES = setOf("-", "—", "–")

private val EMAIL_REGEX = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
private val PHONE_REGEX = Regex(
    """(?:\+7|8)[\s(-]*\d{3}[\s)-]*\d{3}[\s-]*\d{2}[\s-]*\d{2}(?:\s*(?:доб\.?|ext\.?)\s*\d+)?""" +
        """|\(\d{3,4}\)\s*\d{2,3}[\s-]*\d{2}[\s-]*\d{2}(?:\s*(?:доб\.?|ext\.?)\s*\d+)?""" +
        """|\b\d{3}-\d{2}-\d{2}\b(?:\s*(?:доб\.?|ext\.?)\s*\d+)?""",
    RegexOption.IGNORE_CASE,
)
private val EMPTY_PARENS_REGEX = Regex("""\(\s*\)""")
private val TRAILING_SEPARATOR_REGEX = Regex("""[\s,;:\-–—]+$""")

/** Institute entry returned by the public BARS institute list endpoint (`JSON_AE_inst`). */
public data class BarsInstitute(
    public val id: String,
    public val name: String,
    public val disabled: Boolean = false,
)

/** Single row parsed from the public BARS employee schedule table (`#tbl__PartialSchedule`). */
public data class EmployeeScheduleEntry(
    public val teacherName: String,
    public val email: String?,
    public val scheduleType: String,
    public val discipline: String,
    public val groups: String,
    public val period: String,
    public val schedule: String,
)

/** Contact entry parsed from a public BARS directory HTML table. */
public data class BarsDirectoryContact(
    public val name: String,
    public val department: String,
    public val role: String,
    public val email: String?,
    public val phone: String?,
    public val note: String? = null,
)

/**
 * Pure Kotlin parser for public (unauthenticated) BARS pages and JSON endpoints.
 * Reads raw response text and returns immutable models without performing network I/O.
 */
public object BarsPublicParser {

    /**
     * Parses a JSON array of institute objects (`JSON_AE_inst`) using a strict RFC 8259 scanner.
     * Supports arbitrary whitespace, escaped strings, reordered keys, optional boolean `disabled`,
     * and unknown keys. Entries with blank `id` or `text` are skipped. Returns an empty list on
     * empty or malformed input.
     */
    public fun parseInstitutesJson(json: String): List<BarsInstitute> {
        if (json.isBlank()) return emptyList()
        return InstituteJsonScanner(json).parseInstitutes()
    }

    /**
     * Parses the public employee schedule HTML (`#tbl__PartialSchedule`) into schedule entries.
     * Falls back to any table row with at least 6 `<td>` cells when `#tbl__PartialSchedule` is absent.
     */
    public fun parseEmployeeScheduleHtml(html: String): List<EmployeeScheduleEntry> {
        if (html.isBlank()) return emptyList()
        val document = Ksoup.parse(html)
        val primaryTable = document.getElementById(SCHEDULE_TABLE_ID)
        val rows = if (primaryTable != null) {
            directBodyRows(primaryTable)
        } else {
            document.select("table").flatMap(::directBodyRows)
        }
        return rows.mapNotNull(::parseScheduleRow)
    }

    /**
     * Parses directory contact rows from HTML tables when present.
     * Returns an empty list for JavaScript-only report shells without data tables or malformed HTML.
     */
    public fun parseDirectoryHtml(html: String, defaultRole: String): List<BarsDirectoryContact> {
        if (html.isBlank()) return emptyList()
        val document = Ksoup.parse(html)
        val fallbackRole = normalizeBarsText(defaultRole)
        return document.select("table").flatMap { table ->
            parseDirectoryTable(table, fallbackRole)
        }
    }

    private fun parseScheduleRow(row: Element): EmployeeScheduleEntry? {
        val cells = row.children().filter { it.tagName() == "td" }
        if (cells.size < SCHEDULE_COLUMN_COUNT) return null

        val (teacherName, email) = extractPersonAndEmail(cells[0])
        val scheduleType = normalizeBarsText(cells[1].text())
        val discipline = normalizeBarsText(cells[2].text())
        val groups = normalizeBarsText(cells[3].text())
        val period = normalizeBarsText(cells[4].text())
        val schedule = normalizeBarsText(cells[5].text())

        if (isScheduleHeaderOrEmpty(teacherName, scheduleType, discipline, groups, period, schedule)) {
            return null
        }
        return EmployeeScheduleEntry(
            teacherName = teacherName,
            email = email,
            scheduleType = scheduleType,
            discipline = discipline,
            groups = groups,
            period = period,
            schedule = schedule,
        )
    }

    private fun isScheduleHeaderOrEmpty(
        teacherName: String,
        scheduleType: String,
        discipline: String,
        groups: String,
        period: String,
        schedule: String,
    ): Boolean {
        val allEmpty = teacherName.isEmpty() &&
            scheduleType.isEmpty() &&
            discipline.isEmpty() &&
            groups.isEmpty() &&
            period.isEmpty() &&
            schedule.isEmpty()
        if (allEmpty) return true
        return teacherName.lowercase() == SCHEDULE_HEADER_LABEL &&
            scheduleType.lowercase().startsWith("тип")
    }

    private fun parseDirectoryTable(table: Element, defaultRole: String): List<BarsDirectoryContact> {
        val bodyRows = directBodyRows(table)
        if (bodyRows.isEmpty()) return emptyList()

        val headerMapping = resolveDirectoryColumns(table, bodyRows)
        return bodyRows.mapNotNull { row ->
            parseDirectoryRow(row, headerMapping, defaultRole)
        }
    }

    private fun parseDirectoryRow(
        row: Element,
        columns: DirectoryColumnMapping,
        defaultRole: String,
    ): BarsDirectoryContact? {
        if (row.selectFirst("input, select, textarea") != null) return null
        val cells = row.children().filter { it.tagName() == "td" }
        if (cells.size < MIN_DIRECTORY_COLUMNS) return null

        val nameCell = cells.getOrNull(columns.nameIndex) ?: return null
        val (name, nameCellEmail) = extractPersonAndEmail(nameCell)
        if (isSkippedDirectoryName(name)) return null

        val department = columns.departmentIndex?.let { idx ->
            cells.getOrNull(idx)?.text()?.let(::normalizeBarsText).orEmpty()
        }.orEmpty()
        val role = columns.roleIndex?.let { idx ->
            cells.getOrNull(idx)?.text()?.let(::normalizeOptionalValue)
        } ?: defaultRole

        val email = extractRowEmail(row, cells, columns.emailIndex, nameCellEmail)
        val phone = extractRowPhone(row, cells, columns.phoneIndex)
        val note = extractRowNote(cells, columns, email, phone)

        return BarsDirectoryContact(
            name = name,
            department = department,
            role = role,
            email = email,
            phone = phone,
            note = note,
        )
    }

    private fun isSkippedDirectoryName(name: String): Boolean {
        if (name.isEmpty()) return true
        val lowered = name.lowercase().trimEnd('.')
        return lowered in DIRECTORY_HEADER_NAMES ||
            lowered in EMPTY_ROW_MARKERS ||
            name in PLACEHOLDER_VALUES
    }

    private fun extractRowEmail(
        row: Element,
        cells: List<Element>,
        emailIndex: Int?,
        fallbackEmail: String?,
    ): String? {
        row.extractFirstHrefEmail()?.let { return it }
        fallbackEmail?.let { return it }
        emailIndex?.let { idx ->
            cells.getOrNull(idx)?.text()?.let { EMAIL_REGEX.find(it)?.value }?.let { return it }
        }
        return EMAIL_REGEX.find(row.text())?.value
    }

    private fun extractRowPhone(
        row: Element,
        cells: List<Element>,
        phoneIndex: Int?,
    ): String? {
        row.extractFirstHrefPhone()?.let { return it }
        phoneIndex?.let { idx ->
            val raw = cells.getOrNull(idx)?.text()?.let(::normalizeOptionalValue)
            if (raw != null) {
                return PHONE_REGEX.find(raw)?.value?.let(::normalizeBarsText) ?: raw
            }
        }
        return PHONE_REGEX.find(row.text())?.value?.let(::normalizeBarsText)
    }

    private fun extractRowNote(
        cells: List<Element>,
        columns: DirectoryColumnMapping,
        email: String?,
        phone: String?,
    ): String? {
        columns.noteIndex?.let { idx ->
            return cells.getOrNull(idx)?.text()?.let(::normalizeOptionalValue)
        }
        if (columns.hasExplicitHeaders) return null
        val consumedIndices = setOfNotNull(
            columns.nameIndex,
            columns.departmentIndex,
            columns.roleIndex,
            columns.emailIndex,
            columns.phoneIndex,
        )
        val extras = cells.indices
            .filter { it !in consumedIndices }
            .mapNotNull { cells[it].text().let(::normalizeOptionalValue) }
            .filter { text ->
                val withoutEmail = email == null || text != email
                val withoutPhone = phone == null || text != phone
                withoutEmail && withoutPhone
            }
        return extras.joinToString("; ").ifEmpty { null }
    }

    private fun resolveDirectoryColumns(table: Element, bodyRows: List<Element>): DirectoryColumnMapping {
        val headerCells = findHeaderCells(table, bodyRows)
        if (headerCells.isEmpty()) {
            return DirectoryColumnMapping(
                nameIndex = 0,
                departmentIndex = 1,
                roleIndex = null,
                emailIndex = null,
                phoneIndex = null,
                noteIndex = null,
                hasExplicitHeaders = false,
            )
        }
        return mapHeadersToColumns(headerCells.map { normalizeBarsText(it.text()).lowercase() })
    }

    private fun findHeaderCells(table: Element, bodyRows: List<Element>): List<Element> {
        val theadRow = table.children()
            .firstOrNull { it.tagName() == "thead" }
            ?.children()
            ?.lastOrNull { it.tagName() == "tr" }
        if (theadRow != null) {
            return theadRow.children().filter { it.tagName() == "th" || it.tagName() == "td" }
        }
        val firstHeaderRow = bodyRows.firstOrNull { row ->
            val children = row.children()
            children.isNotEmpty() && children.all { it.tagName() == "th" }
        }
        return firstHeaderRow?.children()?.filter { it.tagName() == "th" }.orEmpty()
    }

    private fun mapHeadersToColumns(headers: List<String>): DirectoryColumnMapping {
        var nameIndex: Int? = null
        var departmentIndex: Int? = null
        var roleIndex: Int? = null
        var emailIndex: Int? = null
        var phoneIndex: Int? = null
        var noteIndex: Int? = null

        headers.forEachIndexed { index, text ->
            when {
                nameIndex == null && isNameHeader(text) -> nameIndex = index
                departmentIndex == null && isDepartmentHeader(text) -> departmentIndex = index
                roleIndex == null && isRoleHeader(text) -> roleIndex = index
                emailIndex == null && isEmailHeader(text) -> emailIndex = index
                phoneIndex == null && isPhoneHeader(text) -> phoneIndex = index
                noteIndex == null && isNoteHeader(text) -> noteIndex = index
            }
        }
        return DirectoryColumnMapping(
            nameIndex = nameIndex ?: 0,
            departmentIndex = departmentIndex ?: if (headers.size > 1 && nameIndex != 1) 1 else null,
            roleIndex = roleIndex,
            emailIndex = emailIndex,
            phoneIndex = phoneIndex,
            noteIndex = noteIndex,
            hasExplicitHeaders = true,
        )
    }

    private fun isNameHeader(text: String): Boolean =
        "фио" in text || "ф.и.о" in text || "преподав" in text || "сотрудник" in text ||
            "руковод" in text || "начальник" in text || "контактное лицо" in text || "name" in text

    private fun isDepartmentHeader(text: String): Boolean =
        "подразделен" in text || "кафедр" in text || "институт" in text || "отдел" in text ||
            "факультет" in text || "деканат" in text || "служба" in text || "управлен" in text ||
            "department" in text || "faculty" in text

    private fun isRoleHeader(text: String): Boolean =
        "должност" in text || "роль" in text || "позици" in text || "position" in text || "role" in text

    private fun isEmailHeader(text: String): Boolean =
        "почт" in text || "email" in text || "e-mail" in text || "mail" in text || "электронн" in text

    private fun isPhoneHeader(text: String): Boolean =
        "телеф" in text || "тел." in text || text == "тел" || "phone" in text

    private fun isNoteHeader(text: String): Boolean =
        "примеч" in text || "аудитор" in text || "кабинет" in text || "адрес" in text ||
            "коммент" in text || "часы" in text || "график" in text || "note" in text ||
            "office" in text || "room" in text

    private fun extractPersonAndEmail(cell: Element): Pair<String, String?> {
        val email = cell.extractFirstHrefEmail()
        val cleaned = cell.clone()
        cleaned.select("a").filter(::isRemovableAuxiliaryLink).forEach { it.remove() }
        cleaned.select("button, script, style, svg").forEach { it.remove() }
        cleaned.select("i").filter { it.hasClass("bi-clipboard") || it.hasClass("fa-copy") }.forEach { it.remove() }

        val text = normalizeBarsText(cleaned.text())
            .replace(EMPTY_PARENS_REGEX, "")
            .let(::normalizeBarsText)
            .replace(TRAILING_SEPARATOR_REGEX, "")
            .trim()
        return text to email
    }

    private fun isRemovableAuxiliaryLink(link: Element): Boolean {
        val href = link.attr("href").trim()
        return href.startsWith(MAILTO_PREFIX, ignoreCase = true) ||
            href.startsWith(TEL_PREFIX, ignoreCase = true) ||
            href.startsWith(JAVASCRIPT_PREFIX, ignoreCase = true) ||
            link.hasAttr("onclick")
    }

    private fun Element.extractFirstHrefEmail(): String? =
        select("a[href]")
            .firstNotNullOfOrNull { link -> normalizeMailto(link.attr("href")) }

    private fun Element.extractFirstHrefPhone(): String? =
        select("a[href]")
            .firstNotNullOfOrNull { link -> normalizeTel(link.attr("href")) }

    private fun normalizeMailto(rawHref: String): String? {
        val trimmed = rawHref.trim()
        if (!trimmed.startsWith(MAILTO_PREFIX, ignoreCase = true)) return null
        return trimmed.substring(MAILTO_PREFIX.length)
            .substringBefore('?')
            .substringBefore('#')
            .trim()
            .ifEmpty { null }
    }

    private fun normalizeTel(rawHref: String): String? {
        val trimmed = rawHref.trim()
        if (!trimmed.startsWith(TEL_PREFIX, ignoreCase = true)) return null
        return trimmed.substring(TEL_PREFIX.length)
            .substringBefore('?')
            .substringBefore('#')
            .let(::normalizeBarsText)
            .ifEmpty { null }
    }

    private fun normalizeOptionalValue(raw: String): String? {
        val normalized = normalizeBarsText(raw)
        return if (normalized.isEmpty() || normalized in PLACEHOLDER_VALUES) null else normalized
    }

    private fun directBodyRows(table: Element): List<Element> =
        table.children()
            .filter { it.tagName() == "tbody" }
            .flatMap { tbody -> tbody.children().filter { it.tagName() == "tr" } }
}

private data class DirectoryColumnMapping(
    val nameIndex: Int,
    val departmentIndex: Int?,
    val roleIndex: Int?,
    val emailIndex: Int?,
    val phoneIndex: Int?,
    val noteIndex: Int?,
    val hasExplicitHeaders: Boolean,
)

/**
 * Minimal RFC 8259 JSON array scanner for `JSON_AE_inst` institute payloads.
 * Strictly validates syntax, escape sequences, surrogate pairs, numbers, and nesting depth,
 * returning an empty list on any malformed token.
 */
private class InstituteJsonScanner(private val input: String) {
    private var pos = 0
    private var wasValidNonString = false

    fun parseInstitutes(): List<BarsInstitute> {
        skipWhitespace()
        if (!consume('[')) return emptyList()
        skipWhitespace()
        if (consume(']')) {
            return emptyList()
        }

        val items = mutableListOf<BarsInstitute>()
        while (true) {
            skipWhitespace()
            val entry = readInstituteObject() ?: return emptyList()
            if (entry.id.isNotBlank() && entry.name.isNotBlank()) {
                items += entry
            }
            skipWhitespace()
            when {
                consume(',') -> continue
                consume(']') -> break
                else -> return emptyList()
            }
        }
        skipWhitespace()
        return if (pos == input.length) items else emptyList()
    }

    private fun readInstituteObject(): BarsInstitute? {
        if (!consume('{')) return null
        skipWhitespace()
        if (consume('}')) return BarsInstitute(id = "", name = "", disabled = false)

        var id: String? = null
        var name: String? = null
        var disabled = false

        while (true) {
            skipWhitespace()
            val key = readString() ?: return null
            skipWhitespace()
            if (!consume(':')) return null
            skipWhitespace()

            when (key) {
                KEY_INSTITUTE_ID -> {
                    id = readStringOrSkip() ?: if (wasValidNonString) null else return null
                }
                KEY_INSTITUTE_NAME -> {
                    name = readStringOrSkip() ?: if (wasValidNonString) null else return null
                }
                KEY_INSTITUTE_DISABLED -> {
                    val value = readBooleanOrSkip()
                    if (value == null && !wasValidNonString) return null
                    disabled = value ?: false
                }
                else -> if (!skipValue(depth = 1)) return null
            }

            skipWhitespace()
            when {
                consume(',') -> continue
                consume('}') -> break
                else -> return null
            }
        }

        return BarsInstitute(
            id = id?.trim().orEmpty(),
            name = name?.let(::normalizeBarsText).orEmpty(),
            disabled = disabled,
        )
    }

    private fun readBooleanOrSkip(): Boolean? {
        wasValidNonString = false
        val ch = peek() ?: return null
        return when (ch) {
            't' -> if (consumeLiteral("true")) true else null
            'f' -> if (consumeLiteral("false")) false else null
            else -> {
                wasValidNonString = skipValue(depth = 1)
                null
            }
        }
    }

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
