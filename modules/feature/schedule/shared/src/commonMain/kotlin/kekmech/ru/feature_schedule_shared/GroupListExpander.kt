package kekmech.ru.feature_schedule_shared

private const val CLAUSE_DELIMITER = ';'
private const val GROUP_DELIMITER = ','
private const val SEGMENT_DELIMITER = '-'
private const val MIN_GROUP_DIGITS = 1
private const val MAX_GROUP_DIGITS = 3
private const val MAX_GROUP_LETTERS = 2
private const val SHORT_YEAR_DIGITS = 2
private const val FULL_YEAR_DIGITS = 4
private const val MAX_SUFFIX_LETTERS = 2
private const val FULL_GROUP_MIN_PARTS = 3
private const val PAIR_PARTS = 2

private data class ParsedGroupToken(
    val raw: String,
    val annotation: String,
    val prefix: String?,
    val mid: String?,
    val suffix: String?,
    val isOpaque: Boolean,
) {
    fun render(resolvedPrefix: String?, resolvedSuffix: String?): String {
        if (isOpaque || mid == null) return raw
        val core = buildString {
            resolvedPrefix?.let(::append)
            append(mid)
            resolvedSuffix?.let(::append)
        }
        return core + annotation
    }
}

private data class ResolvedGroupParts(
    val token: ParsedGroupToken,
    val prefix: String?,
    val suffix: String?,
)

/**
 * Splits a raw MPEI group string on `;` and `,` (ignoring delimiters inside parentheses)
 * and expands standard shorthand where a shared prefix (e.g. `ИЭ-`) and/or year suffix
 * (e.g. `-24`) is omitted across comma-separated group numbers.
 *
 * Examples:
 * - `"ИЭ-20,21-24"` -> `["ИЭ-20-24", "ИЭ-21-24"]`
 * - `"ИЭ-20,21,22-24"` -> `["ИЭ-20-24", "ИЭ-21-24", "ИЭ-22-24"]`
 * - `"А-01-22, 02-22"` -> `["А-01-22", "А-02-22"]`
 * - `"ЭЛ-01-23; ИЭ-21-24"` -> `["ЭЛ-01-23", "ИЭ-21-24"]`
 * - `"ИЭ-21-24 (подгр. 1)"` -> `["ИЭ-21-24 (подгр. 1)"]`
 *
 * Blank fragments are skipped and duplicates are removed while preserving order.
 */
public fun expandMpeiGroups(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return splitOutsideParens(raw, CLAUSE_DELIMITER)
        .flatMap(::expandClause)
        .distinct()
}

private fun expandClause(clause: String): List<String> {
    val parsed = splitOutsideParens(clause, GROUP_DELIMITER).map(::parseGroupToken)
    if (parsed.isEmpty()) return emptyList()

    val withPrefixes = propagatePrefixesForward(parsed)
    val withBackwardSuffixes = propagateSuffixesBackward(withPrefixes)
    val resolved = propagateSuffixesForward(withBackwardSuffixes)
    return resolved.map { item -> item.token.render(item.prefix, item.suffix) }
}

private fun propagatePrefixesForward(tokens: List<ParsedGroupToken>): List<ResolvedGroupParts> {
    var activePrefix: String? = null
    return tokens.map { token ->
        if (token.isOpaque) {
            activePrefix = null
            ResolvedGroupParts(token = token, prefix = null, suffix = null)
        } else {
            val resolvedPrefix = token.prefix ?: activePrefix
            if (token.prefix != null) activePrefix = token.prefix
            ResolvedGroupParts(token = token, prefix = resolvedPrefix, suffix = token.suffix)
        }
    }
}

private fun propagateSuffixesBackward(items: List<ResolvedGroupParts>): List<ResolvedGroupParts> {
    var activeSuffix: String? = null
    var activePrefix: String? = null
    val reversed = items.asReversed().map { item ->
        if (item.token.isOpaque) {
            activeSuffix = null
            activePrefix = null
            item
        } else if (item.suffix != null) {
            activeSuffix = item.suffix
            activePrefix = item.prefix
            item
        } else if (activeSuffix != null && prefixesCompatible(item.prefix, activePrefix)) {
            item.copy(suffix = activeSuffix)
        } else {
            item
        }
    }
    return reversed.asReversed()
}

private fun propagateSuffixesForward(items: List<ResolvedGroupParts>): List<ResolvedGroupParts> {
    var activeSuffix: String? = null
    var activePrefix: String? = null
    return items.map { item ->
        if (item.token.isOpaque) {
            activeSuffix = null
            activePrefix = null
            item
        } else if (item.suffix != null) {
            activeSuffix = item.suffix
            activePrefix = item.prefix
            item
        } else if (activeSuffix != null && prefixesCompatible(item.prefix, activePrefix)) {
            item.copy(suffix = activeSuffix)
        } else {
            item
        }
    }
}

private fun prefixesCompatible(left: String?, right: String?): Boolean =
    left == null || right == null || left.equals(right, ignoreCase = true)

private fun splitOutsideParens(input: String, delimiter: Char): List<String> = buildList {
    var depth = 0
    var start = 0
    for (index in input.indices) {
        when (input[index]) {
            '(' -> depth++
            ')' -> if (depth > 0) depth--
            delimiter -> if (depth == 0) {
                input.substring(start, index).trim().takeIf(String::isNotEmpty)?.let(::add)
                start = index + 1
            }
        }
    }
    input.substring(start).trim().takeIf(String::isNotEmpty)?.let(::add)
}

private fun parseGroupToken(raw: String): ParsedGroupToken {
    val (core, annotation) = splitTrailingAnnotation(raw)
    if (core.isEmpty() || core.any(Char::isWhitespace)) {
        return opaqueToken(raw)
    }
    val parts = core.split(SEGMENT_DELIMITER)
    if (parts.any(String::isEmpty)) return opaqueToken(raw)

    return when {
        parts.size == 1 -> parseSinglePart(raw, annotation, parts[0])
        parts.size == PAIR_PARTS -> parsePairParts(raw, annotation, parts[0], parts[1])
        parts.size >= FULL_GROUP_MIN_PARTS -> parseMultiParts(raw, annotation, parts)
        else -> opaqueToken(raw)
    }
}

private fun parseSinglePart(raw: String, annotation: String, part: String): ParsedGroupToken =
    if (isNumberSegment(part)) {
        ParsedGroupToken(raw, annotation, prefix = null, mid = part, suffix = null, isOpaque = false)
    } else {
        opaqueToken(raw)
    }

private fun parsePairParts(
    raw: String,
    annotation: String,
    first: String,
    second: String,
): ParsedGroupToken = when {
    isNumberSegment(first) && isYearSuffixSegment(second) ->
        ParsedGroupToken(raw, annotation, prefix = null, mid = first, suffix = "-$second", isOpaque = false)
    isPrefixSegment(first) && isNumberSegment(second) ->
        ParsedGroupToken(raw, annotation, prefix = "$first-", mid = second, suffix = null, isOpaque = false)
    else -> opaqueToken(raw)
}

private fun parseMultiParts(
    raw: String,
    annotation: String,
    parts: List<String>,
): ParsedGroupToken {
    val last = parts.last()
    val secondLast = parts[parts.size - 2]
    val fullPrefix = parts.dropLast(2).joinToString(SEGMENT_DELIMITER.toString())
    val pairPrefix = parts.dropLast(1).joinToString(SEGMENT_DELIMITER.toString())
    return when {
        isPrefixSegment(fullPrefix) && isNumberSegment(secondLast) && isYearSuffixSegment(last) ->
            ParsedGroupToken(raw, annotation, prefix = "$fullPrefix-", mid = secondLast, suffix = "-$last", isOpaque = false)
        isPrefixSegment(pairPrefix) && isNumberSegment(last) ->
            ParsedGroupToken(raw, annotation, prefix = "$pairPrefix-", mid = last, suffix = null, isOpaque = false)
        else -> opaqueToken(raw)
    }
}

private fun splitTrailingAnnotation(raw: String): Pair<String, String> {
    val openIndex = raw.indexOf('(')
    if (openIndex < 0) return raw to ""
    if (!raw.endsWith(')')) return raw to ""

    var depth = 0
    for (index in openIndex until raw.length) {
        when (raw[index]) {
            '(' -> depth++
            ')' -> {
                depth--
                if (depth == 0 && index < raw.lastIndex) return raw to ""
                if (depth < 0) return raw to ""
            }
        }
    }
    if (depth != 0) return raw to ""

    val core = raw.substring(0, openIndex).trimEnd()
    val annotation = raw.substring(core.length)
    return core to annotation
}

private fun isNumberSegment(segment: String): Boolean {
    val digitCount = countLeadingDigits(segment)
    if (digitCount !in MIN_GROUP_DIGITS..MAX_GROUP_DIGITS) return false
    val tail = segment.substring(digitCount)
    return tail.length <= MAX_GROUP_LETTERS && tail.all(Char::isLetter)
}

private fun isYearSuffixSegment(segment: String): Boolean {
    val digitCount = countLeadingDigits(segment)
    if (digitCount != SHORT_YEAR_DIGITS && digitCount != FULL_YEAR_DIGITS) return false
    val tail = segment.substring(digitCount)
    return tail.length <= MAX_SUFFIX_LETTERS && tail.all(Char::isLetter)
}

private fun isPrefixSegment(segment: String): Boolean =
    segment.isNotEmpty() &&
        !segment.startsWith(SEGMENT_DELIMITER) &&
        !segment.endsWith(SEGMENT_DELIMITER) &&
        segment.none(Char::isWhitespace) &&
        segment.any(Char::isLetter)

private fun countLeadingDigits(value: String): Int {
    var count = 0
    while (count < value.length && value[count].isDigit()) count++
    return count
}

private fun opaqueToken(raw: String): ParsedGroupToken =
    ParsedGroupToken(raw = raw, annotation = "", prefix = null, mid = null, suffix = null, isOpaque = true)
