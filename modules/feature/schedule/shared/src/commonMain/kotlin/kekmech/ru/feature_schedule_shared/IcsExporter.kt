package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Pure-Kotlin RFC 5545 iCalendar (`.ics`) exporter for MPEI schedules.
 */
public object IcsExporter {

    private const val DEFAULT_ZONE_ID = "Europe/Moscow"
    private const val PRODID = "-//MPEI.Hub//Schedule//RU"
    private const val UID_DOMAIN = "mpeihub.ru"
    private const val CRLF = "\r\n"
    private const val MAX_LINE_OCTETS = 75
    private const val COMPACT_DATE_LENGTH = 8
    private const val FALLBACK_DATE = "19700101"
    private const val HEX_HASH_LENGTH = 16
    private const val MAX_FILE_NAME_STEM_LENGTH = 64
    private const val FALLBACK_FILE_NAME_STEM = "schedule"

    private const val FNV_OFFSET_BASIS: ULong = 0xcbf29ce484222325uL
    private const val FNV_PRIME: ULong = 0x100000001b3uL

    private const val UTF8_ONE_BYTE_MAX = 0x7F
    private const val UTF8_TWO_BYTES_MAX = 0x7FF
    private const val UTF8_ONE_BYTE = 1
    private const val UTF8_TWO_BYTES = 2
    private const val UTF8_THREE_BYTES = 3
    private const val UTF8_FOUR_BYTES = 4

    private val CONSECUTIVE_DASHES = Regex("-+")

    /**
     * Exports [schedule] as an RFC 5545 calendar string with CRLF line endings
     * and 75-octet UTF-8 line folding.
     */
    public fun export(schedule: Schedule, zoneId: String = DEFAULT_ZONE_ID): String {
        val normalizedZone = sanitizeZoneId(zoneId)
        val sb = StringBuilder()

        appendFoldedLine(sb, "BEGIN:VCALENDAR")
        appendFoldedLine(sb, "VERSION:2.0")
        appendFoldedLine(sb, "PRODID:$PRODID")
        appendFoldedLine(sb, "CALSCALE:GREGORIAN")
        appendFoldedLine(sb, "METHOD:PUBLISH")
        appendFoldedLine(sb, "X-WR-CALNAME:${escapeText(schedule.name)}")
        appendFoldedLine(sb, "X-WR-TIMEZONE:${escapeText(normalizedZone)}")

        if (normalizedZone == DEFAULT_ZONE_ID) {
            appendMoscowTimezone(sb)
        }

        for (week in schedule.weeks) {
            val dtStamp = "${formatDate(week.firstDayOfWeek)}T000000Z"
            for (day in week.days) {
                val dateToken = formatDate(day.date)
                for (classes in day.classes) {
                    appendEvent(
                        sb = sb,
                        scheduleName = schedule.name,
                        zoneId = normalizedZone,
                        dtStamp = dtStamp,
                        dateToken = dateToken,
                        day = day,
                        classes = classes,
                    )
                }
            }
        }

        appendFoldedLine(sb, "END:VCALENDAR")
        return sb.toString()
    }

    /**
     * Returns a filesystem-safe `.ics` file name derived from [schedule.name].
     */
    public fun suggestedFileName(schedule: Schedule): String {
        val replaced = buildString(schedule.name.length) {
            for (ch in schedule.name) {
                if (ch.isLetterOrDigit() || ch == '-' || ch == '_') {
                    append(ch)
                } else {
                    append('-')
                }
            }
        }
        val collapsed = CONSECUTIVE_DASHES.replace(replaced, "-").trim('-')
        val truncated = truncateStem(collapsed, MAX_FILE_NAME_STEM_LENGTH).trim('-')
        val stem = truncated.ifEmpty { FALLBACK_FILE_NAME_STEM }
        return "$stem.ics"
    }

    private fun appendMoscowTimezone(sb: StringBuilder) {
        appendFoldedLine(sb, "BEGIN:VTIMEZONE")
        appendFoldedLine(sb, "TZID:$DEFAULT_ZONE_ID")
        appendFoldedLine(sb, "BEGIN:STANDARD")
        appendFoldedLine(sb, "DTSTART:20141026T020000")
        appendFoldedLine(sb, "TZOFFSETFROM:+0300")
        appendFoldedLine(sb, "TZOFFSETTO:+0300")
        appendFoldedLine(sb, "TZNAME:MSK")
        appendFoldedLine(sb, "END:STANDARD")
        appendFoldedLine(sb, "END:VTIMEZONE")
    }

    private fun appendEvent(
        sb: StringBuilder,
        scheduleName: String,
        zoneId: String,
        dtStamp: String,
        dateToken: String,
        day: Day,
        classes: Classes,
    ) {
        val startToken = formatTime(classes.time.start)
        val endToken = formatTime(classes.time.end)
        val uid = buildUid(scheduleName, day, classes)
        val summary = formatSummary(classes)
        val description = buildDescription(classes)

        appendFoldedLine(sb, "BEGIN:VEVENT")
        appendFoldedLine(sb, "UID:$uid")
        appendFoldedLine(sb, "DTSTAMP:$dtStamp")
        appendFoldedLine(sb, "DTSTART;TZID=$zoneId:${dateToken}T$startToken")
        appendFoldedLine(sb, "DTEND;TZID=$zoneId:${dateToken}T$endToken")
        appendFoldedLine(sb, "SUMMARY:${escapeText(summary)}")
        if (classes.place.isNotBlank()) {
            appendFoldedLine(sb, "LOCATION:${escapeText(classes.place)}")
        }
        if (description.isNotBlank()) {
            appendFoldedLine(sb, "DESCRIPTION:${escapeText(description)}")
        }
        appendFoldedLine(sb, "STATUS:CONFIRMED")
        appendFoldedLine(sb, "END:VEVENT")
    }

    private fun buildUid(scheduleName: String, day: Day, classes: Classes): String {
        val seed = "$scheduleName|${day.date}|${classes.time.start}|${classes.time.end}|${classes.name}|${classes.place}"
        return "${fnv1a64Hex(seed)}@$UID_DOMAIN"
    }

    private fun fnv1a64Hex(input: String): String {
        var hash = FNV_OFFSET_BASIS
        for (byte in input.encodeToByteArray()) {
            hash = hash xor byte.toUByte().toULong()
            hash *= FNV_PRIME
        }
        return hash.toString(16).padStart(HEX_HASH_LENGTH, '0')
    }

    private fun formatSummary(classes: Classes): String {
        val label = classesTypeLabel(classes.type)
        return if (label != null) "$label · ${classes.name}" else classes.name
    }

    private fun classesTypeLabel(type: ClassesType): String? = when (type) {
        ClassesType.LECTURE -> "Лекция"
        ClassesType.PRACTICE -> "Практика"
        ClassesType.LAB -> "Лабораторная"
        ClassesType.COURSE -> "Курсовая"
        ClassesType.EXAM -> "Экзамен"
        ClassesType.CONSULTATION -> "Консультация"
        ClassesType.UNDEFINED -> null
    }

    private fun buildDescription(classes: Classes): String = listOfNotNull(
        classes.person.takeIf { it.isNotBlank() },
        classes.groups.takeIf { it.isNotBlank() },
        classes.rawType?.takeIf { it.isNotBlank() },
    ).joinToString("\n")

    private fun formatDate(date: LocalDate): String {
        if (date.year <= 0) return FALLBACK_DATE
        val compact = date.toString().replace("-", "")
        return if (compact.length == COMPACT_DATE_LENGTH) compact else FALLBACK_DATE
    }

    private fun formatTime(time: LocalTime): String =
        "${time.hour.toString().padStart(2, '0')}" +
            "${time.minute.toString().padStart(2, '0')}" +
            time.second.toString().padStart(2, '0')

    private fun sanitizeZoneId(zoneId: String): String =
        zoneId.trim().replace("\r", "").replace("\n", "").ifEmpty { DEFAULT_ZONE_ID }

    private fun escapeText(value: String): String = buildString(value.length) {
        var index = 0
        while (index < value.length) {
            val ch = value[index]
            when (ch) {
                '\\' -> append("\\\\")
                ';' -> append("\\;")
                ',' -> append("\\,")
                '\r' -> {
                    append("\\n")
                    if (index + 1 < value.length && value[index + 1] == '\n') {
                        index++
                    }
                }
                '\n' -> append("\\n")
                else -> append(ch)
            }
            index++
        }
    }

    private fun appendFoldedLine(sb: StringBuilder, line: String) {
        var lineBytes = 0
        var index = 0
        while (index < line.length) {
            val ch = line[index]
            val isSurrogatePair = ch.isHighSurrogate() &&
                index + 1 < line.length &&
                line[index + 1].isLowSurrogate()
            val charCount = if (isSurrogatePair) 2 else 1
            val byteCount = when {
                isSurrogatePair -> UTF8_FOUR_BYTES
                ch.code <= UTF8_ONE_BYTE_MAX -> UTF8_ONE_BYTE
                ch.code <= UTF8_TWO_BYTES_MAX -> UTF8_TWO_BYTES
                else -> UTF8_THREE_BYTES
            }
            if (lineBytes > 0 && lineBytes + byteCount > MAX_LINE_OCTETS) {
                sb.append(CRLF)
                sb.append(' ')
                lineBytes = 1
            }
            sb.append(ch)
            if (isSurrogatePair) {
                sb.append(line[index + 1])
            }
            lineBytes += byteCount
            index += charCount
        }
        sb.append(CRLF)
    }

    private fun truncateStem(stem: String, maxChars: Int): String {
        if (stem.length <= maxChars) return stem
        val end = if (stem[maxChars - 1].isHighSurrogate()) maxChars - 1 else maxChars
        return stem.substring(0, end)
    }
}
