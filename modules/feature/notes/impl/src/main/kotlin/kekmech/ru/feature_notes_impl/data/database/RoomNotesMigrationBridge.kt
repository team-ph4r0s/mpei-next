package kekmech.ru.feature_notes_impl.data.database

import kekmech.ru.feature_notes_api.domain.model.Note
import kekmech.ru.lib_app_database.api.DefaultId
import kekmech.ru.lib_app_database.entity.NormalNote
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Pure Kotlin migration bridge that converts legacy Room [NormalNote] rows from `mpeix.db`
 * into domain [Note] instances grouped by schedule name, plus a JSON export helper matching
 * the `feature_notes_shared.Note` schema used by multiplatform `NotesStore`.
 */
@OptIn(ExperimentalEncodingApi::class)
public object RoomNotesMigrationBridge {

    private const val KEY_NOTES_PREFIX = "mpeix_notes:"
    private const val CONTROL_CHAR_LIMIT = 0x20
    private const val HEX_PAD_WIDTH = 4

    // Legacy android.util.Base64 output may omit padding and wrap lines with LF/CRLF every 76 chars.
    private val urlSafeDecoder = Base64.UrlSafe.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL)

    /**
     * Converts a single Room [NormalNote] row into a `(scheduleName, Note)` pair.
     *
     * Returns `null` when:
     * - [NormalNote.associatedScheduleName] is blank
     * - decoded [NormalNote.content] is blank
     * - [NormalNote.timestamp] cannot be parsed as ISO-8601 local/offset/zoned/instant datetime
     *
     * A row with [DefaultId] (`0L`) maps to `Note.id = null` so the target store allocates a new id.
     */
    public fun convertLegacyNote(row: NormalNote): Pair<String, Note>? {
        val scheduleName = row.associatedScheduleName.trim()
        if (scheduleName.isEmpty()) return null

        val decodedContent = decodeLegacyContent(row.content)
        if (decodedContent.isBlank()) return null

        val dateTime = parseIsoDateTime(row.timestamp) ?: return null

        val note = Note(
            content = decodedContent,
            dateTime = dateTime,
            classesName = row.classesName,
            target = row.target,
            id = row.id.takeIf { it != DefaultId },
        )
        return scheduleName to note
    }

    /**
     * Converts and groups all valid [rows] by schedule name while skipping notes whose non-null id
     * is already present in [existingIdsBySchedule] or was already seen in the same batch.
     *
     * Schedule matching for deduplication is trimmed and case-insensitive to align with `NotesStore`.
     */
    public fun migrateAll(
        rows: List<NormalNote>,
        existingIdsBySchedule: Map<String, Set<Long>> = emptyMap(),
    ): Map<String, List<Note>> {
        val existingByNormalized = normalizeExistingIds(existingIdsBySchedule)
        val seenIdsByNormalized = mutableMapOf<String, MutableSet<Long>>()
        val canonicalScheduleNames = mutableMapOf<String, String>()
        val migratedByNormalized = LinkedHashMap<String, MutableList<Note>>()

        for (row in rows) {
            val (scheduleName, note) = convertLegacyNote(row) ?: continue
            val normalizedKey = scheduleName.lowercase()
            canonicalScheduleNames.getOrPut(normalizedKey) { scheduleName }
            val noteId = note.id

            if (noteId != null) {
                val alreadyMigrated = existingByNormalized[normalizedKey]?.contains(noteId) == true
                val seenIds = seenIdsByNormalized.getOrPut(normalizedKey) { mutableSetOf() }
                if (alreadyMigrated || !seenIds.add(noteId)) continue
            }

            migratedByNormalized.getOrPut(normalizedKey) { mutableListOf() }.add(note)
        }

        return migratedByNormalized.entries.associate { (normalizedKey, notes) ->
            val canonicalName = canonicalScheduleNames.getValue(normalizedKey)
            canonicalName to notes.toList()
        }
    }

    /**
     * Serializes [notes] to a JSON array matching `feature_notes_shared.Note`
     * (`content`, `dateTime`, `classesName`, `target`, `id`).
     */
    public fun exportToSharedJson(notes: List<Note>): String =
        notes.joinToString(prefix = "[", postfix = "]", separator = ",") { note ->
            val idJson = note.id?.toString() ?: "null"
            val formattedDateTime = note.dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            buildString {
                append('{')
                append("\"content\":").append(quoteJson(note.content)).append(',')
                append("\"dateTime\":").append(quoteJson(formattedDateTime)).append(',')
                append("\"classesName\":").append(quoteJson(note.classesName)).append(',')
                append("\"target\":").append(note.target).append(',')
                append("\"id\":").append(idJson)
                append('}')
            }
        }

    /**
     * Computes the `KeyValueStore` key used by `feature_notes_shared.NotesStore`.
     */
    public fun sharedStoreKey(scheduleName: String): String =
        "$KEY_NOTES_PREFIX${scheduleName.trim().lowercase()}"

    private fun decodeLegacyContent(raw: String): String {
        if (raw.isBlank()) return raw
        val compact = raw.trim().filterNot { it == '\n' || it == '\r' }
        return runCatching {
            urlSafeDecoder.decode(compact).decodeToString(throwOnInvalidSequence = true)
        }.getOrDefault(raw)
    }

    private fun parseIsoDateTime(raw: String): LocalDateTime? {
        val value = raw.trim()
        if (value.isEmpty()) return null

        return tryParse { LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
            ?: tryParse { OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toLocalDateTime() }
            ?: tryParse { ZonedDateTime.parse(value, DateTimeFormatter.ISO_ZONED_DATE_TIME).toLocalDateTime() }
            ?: tryParse { Instant.parse(value).atOffset(ZoneOffset.UTC).toLocalDateTime() }
    }

    private inline fun tryParse(block: () -> LocalDateTime): LocalDateTime? =
        try {
            block()
        } catch (_: DateTimeParseException) {
            null
        }

    private fun normalizeExistingIds(
        existingIdsBySchedule: Map<String, Set<Long>>,
    ): Map<String, Set<Long>> {
        val normalized = mutableMapOf<String, MutableSet<Long>>()
        for ((scheduleName, ids) in existingIdsBySchedule) {
            val key = scheduleName.trim().lowercase()
            if (key.isEmpty()) continue
            normalized.getOrPut(key) { mutableSetOf() }.addAll(ids)
        }
        return normalized
    }

    private fun quoteJson(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < CONTROL_CHAR_LIMIT) {
                    append("\\u")
                    append(ch.code.toString(radix = 16).padStart(HEX_PAD_WIDTH, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }
}
