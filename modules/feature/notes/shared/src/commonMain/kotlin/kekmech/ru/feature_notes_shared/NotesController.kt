package kekmech.ru.feature_notes_shared

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.daysUntil
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * What the notes of the shown schedule do: it keeps the [notes] that the screen draws. The work with the store is quick
 * and local, so it runs at once on the thread of the screen.
 */
public class NotesController(private val store: NotesStore) {

    private var scheduleName: String? = null
    private val mutableNotes = MutableStateFlow<List<Note>>(emptyList())

    /** The notes of the schedule that was given to [setSchedule], pinned first then the newest first. */
    public val notes: StateFlow<List<Note>> = mutableNotes.asStateFlow()

    /** Call it when the shown schedule changes; `null` or blank when no schedule is chosen. */
    public fun setSchedule(name: String?) {
        val normalized = name?.trim()?.takeIf(String::isNotEmpty)
        scheduleName = normalized
        mutableNotes.value = normalized?.let(store::list).orEmpty()
    }

    /** All notes for the class [classesName] that starts at [dateTime], ordered by id ascending. */
    public fun notesFor(classesName: String, dateTime: LocalDateTime): List<Note> =
        notesFor(mutableNotes.value, classesName, dateTime)

    /** The first note for the class [classesName] that starts at [dateTime], or `null`. */
    public fun noteFor(classesName: String, dateTime: LocalDateTime): Note? =
        notesFor(classesName, dateTime).firstOrNull()

    /** Saves the text of the note of the class; a blank text removes the note. */
    public fun save(classesName: String, dateTime: LocalDateTime, text: String) {
        val name = scheduleName ?: return
        val existing = noteFor(classesName, dateTime)
        val trimmed = text.trim()
        when {
            trimmed.isEmpty() -> existing?.id?.let { store.delete(name, it) }
            existing != null -> store.put(name, existing.copy(content = trimmed, updatedAtMs = currentTimeMs()))
            else -> store.put(
                name,
                Note(
                    content = trimmed,
                    dateTime = dateTime,
                    classesName = classesName,
                    updatedAtMs = currentTimeMs(),
                ),
            )
        }
        mutableNotes.value = store.list(name)
    }

    /** Adds a new note with a unique id for the class; ignores blank text and returns `null`. */
    public fun addNote(classesName: String, dateTime: LocalDateTime, text: String): Note? {
        val name = scheduleName ?: return null
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val saved = store.put(
            name,
            Note(
                content = trimmed,
                dateTime = dateTime,
                classesName = classesName,
                updatedAtMs = currentTimeMs(),
            ),
        )
        mutableNotes.value = store.list(name)
        return saved
    }

    /** Updates [note] with [newText] keeping its id; if [newText] is blank, deletes the note by id. */
    public fun updateNote(note: Note, newText: String) {
        val name = scheduleName ?: return
        val noteId = note.id ?: return
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) {
            store.delete(name, noteId)
        } else {
            val current = mutableNotes.value.firstOrNull { it.id == noteId } ?: note
            store.put(name, current.copy(content = trimmed, updatedAtMs = currentTimeMs()))
        }
        mutableNotes.value = store.list(name)
    }

    /** Toggles [Note.completed] preserving the note's id and text. */
    public fun toggleCompleted(note: Note) {
        updateById(note) { current -> current.copy(completed = !current.completed) }
    }

    /** Toggles [Note.isPinned] preserving the note's id and fields. */
    public fun togglePinned(note: Note) {
        updateById(note) { current -> current.copy(isPinned = !current.isPinned) }
    }

    /** Appends a new unchecked checklist item to [note]; ignores blank text. */
    public fun addChecklistItem(note: Note, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        updateById(note) { current ->
            val nextId = (current.checklist.maxOfOrNull { it.id } ?: 0L) + 1L
            current.copy(
                checklist = current.checklist + NoteChecklistItem(id = nextId, text = trimmed, checked = false),
            )
        }
    }

    /** Flips [NoteChecklistItem.checked] on the item matching [itemId] inside [note]. */
    public fun toggleChecklistItem(note: Note, itemId: Long) {
        updateById(note) { current ->
            if (current.checklist.none { it.id == itemId }) {
                current
            } else {
                current.copy(
                    checklist = current.checklist.map { item ->
                        if (item.id == itemId) item.copy(checked = !item.checked) else item
                    },
                )
            }
        }
    }

    /** Removes the item matching [itemId] from [note]; deletes the note only when both text and checklist become empty. */
    public fun removeChecklistItem(note: Note, itemId: Long) {
        val name = scheduleName ?: return
        val noteId = note.id ?: return
        val current = mutableNotes.value.firstOrNull { it.id == noteId } ?: note
        val updatedChecklist = current.checklist.filterNot { it.id == itemId }
        if (updatedChecklist.size == current.checklist.size) return
        if (current.content.trim().isEmpty() && updatedChecklist.isEmpty()) {
            store.delete(name, noteId)
        } else {
            store.put(name, current.copy(checklist = updatedChecklist, updatedAtMs = currentTimeMs()))
        }
        mutableNotes.value = store.list(name)
    }

    /**
     * Adds a new note with optional [checklist] items; ignores only when both trimmed [text] and
     * sanitized [checklist] are empty.
     */
    public fun addNoteWithChecklist(
        classesName: String,
        dateTime: LocalDateTime,
        text: String,
        checklist: List<NoteChecklistItem>,
    ): Note? {
        val name = scheduleName ?: return null
        val trimmed = text.trim()
        val sanitized = sanitizeChecklist(checklist)
        if (trimmed.isEmpty() && sanitized.isEmpty()) return null
        val saved = store.put(
            name,
            Note(
                content = trimmed,
                dateTime = dateTime,
                classesName = classesName,
                updatedAtMs = currentTimeMs(),
                checklist = sanitized,
            ),
        )
        mutableNotes.value = store.list(name)
        return saved
    }

    /**
     * Updates [note] with [newText] and [checklist], keeping its id, [Note.isPinned], and [Note.completed].
     * Deletes the note when both trimmed [newText] and sanitized [checklist] are empty.
     */
    public fun updateNoteWithChecklist(note: Note, newText: String, checklist: List<NoteChecklistItem>) {
        val name = scheduleName ?: return
        val noteId = note.id ?: return
        val trimmed = newText.trim()
        val sanitized = sanitizeChecklist(checklist)
        if (trimmed.isEmpty() && sanitized.isEmpty()) {
            store.delete(name, noteId)
        } else {
            val current = mutableNotes.value.firstOrNull { it.id == noteId } ?: note
            store.put(
                name,
                current.copy(
                    content = trimmed,
                    checklist = sanitized,
                    updatedAtMs = currentTimeMs(),
                ),
            )
        }
        mutableNotes.value = store.list(name)
    }

    /** Re-inserts a deleted [note] with its exact id and fields (for Undo). */
    public fun restoreNote(note: Note) {
        val name = scheduleName ?: return
        store.put(name, note)
        mutableNotes.value = store.list(name)
    }

    public fun delete(note: Note) {
        val name = scheduleName ?: return
        note.id?.let { store.delete(name, it) }
        mutableNotes.value = store.list(name)
    }

    /** Case-insensitive search across [Note.classesName], [Note.content], and [Note.checklist]; blank query returns all notes. */
    public fun search(query: String): List<Note> {
        val trimmed = query.trim()
        val all = mutableNotes.value
        if (trimmed.isEmpty()) return all
        return all.filter { note ->
            note.classesName.contains(trimmed, ignoreCase = true) ||
                note.content.contains(trimmed, ignoreCase = true) ||
                note.checklist.any { it.text.contains(trimmed, ignoreCase = true) }
        }
    }

    private fun updateById(note: Note, transform: (Note) -> Note) {
        val name = scheduleName ?: return
        val noteId = note.id ?: return
        val current = mutableNotes.value.firstOrNull { it.id == noteId } ?: note
        val updated = transform(current)
        if (updated === current) return
        store.put(name, updated.copy(updatedAtMs = currentTimeMs()))
        mutableNotes.value = store.list(name)
    }

    private fun sanitizeChecklist(items: List<NoteChecklistItem>): List<NoteChecklistItem> {
        val cleaned = items
            .map { it.copy(text = it.text.trim()) }
            .filter { it.text.isNotEmpty() }
        if (cleaned.isEmpty()) return emptyList()
        val seen = mutableSetOf<Long>()
        var nextId = (cleaned.maxOfOrNull { it.id } ?: 0L).coerceAtLeast(0L) + 1L
        return cleaned.map { item ->
            val resolvedId = if (item.id > 0L && seen.add(item.id)) {
                item.id
            } else {
                val assigned = nextId
                nextId += 1L
                seen.add(assigned)
                assigned
            }
            if (resolvedId == item.id) item else item.copy(id = resolvedId)
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

    public companion object {

        /** How many days ahead a note is "actual" for the home screen, today included. */
        public const val ACTUAL_DAYS: Int = 7

        private const val ACTUAL_COUNT = 5

        /**
         * Returns `true` when [note] belongs to the class [classesName] starting at [dateTime].
         * Trims class names and compares date/hour/minute so minor API whitespace or legacy seconds never break matching.
         */
        public fun matchesClass(note: Note, classesName: String, dateTime: LocalDateTime): Boolean =
            note.classesName.trim() == classesName.trim() &&
                note.dateTime.date == dateTime.date &&
                note.dateTime.hour == dateTime.hour &&
                note.dateTime.minute == dateTime.minute

        /** Filters [notes] for the class [classesName] starting at [dateTime], ordered by id ascending. */
        public fun notesFor(notes: List<Note>, classesName: String, dateTime: LocalDateTime): List<Note> =
            notes
                .filter { matchesClass(it, classesName, dateTime) }
                .sortedBy { it.id ?: Long.MAX_VALUE }

        /** The notes of today and of the next [ACTUAL_DAYS] days, pinned first then nearest first (at most 5). */
        public fun actual(notes: List<Note>, today: LocalDate): List<Note> =
            notes
                .filter { today.daysUntil(it.dateTime.date) in 0..ACTUAL_DAYS }
                .sortedWith(compareByDescending<Note> { it.isPinned }.thenBy { it.dateTime })
                .take(ACTUAL_COUNT)

        /** The text of a note on one line, for the card of a class. */
        public fun preview(note: Note): String = note.content.replace('\n', ' ')
    }
}
