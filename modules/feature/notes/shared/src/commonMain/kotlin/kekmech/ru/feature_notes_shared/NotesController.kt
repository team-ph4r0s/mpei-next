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

    /** The notes of the schedule that was given to [setSchedule], the newest first. */
    public val notes: StateFlow<List<Note>> = mutableNotes.asStateFlow()

    /** Call it when the shown schedule changes; `null` when no schedule is chosen. */
    public fun setSchedule(name: String?) {
        scheduleName = name
        mutableNotes.value = name?.let(store::list).orEmpty()
    }

    /** All notes for the class [classesName] that starts at [dateTime], ordered by id ascending. */
    public fun notesFor(classesName: String, dateTime: LocalDateTime): List<Note> =
        mutableNotes.value
            .filter { it.classesName == classesName && it.dateTime == dateTime }
            .sortedBy { it.id ?: Long.MAX_VALUE }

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
            store.put(name, note.copy(content = trimmed, updatedAtMs = currentTimeMs()))
        }
        mutableNotes.value = store.list(name)
    }

    /** Toggles [Note.completed] preserving the note's id and text. */
    public fun toggleCompleted(note: Note) {
        val name = scheduleName ?: return
        val noteId = note.id ?: return
        val current = mutableNotes.value.firstOrNull { it.id == noteId } ?: note
        store.put(name, current.copy(completed = !current.completed, updatedAtMs = currentTimeMs()))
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

    /** Case-insensitive search across [Note.classesName] and [Note.content]; blank query returns all notes. */
    public fun search(query: String): List<Note> {
        val trimmed = query.trim()
        val all = mutableNotes.value
        if (trimmed.isEmpty()) return all
        return all.filter { note ->
            note.classesName.contains(trimmed, ignoreCase = true) ||
                note.content.contains(trimmed, ignoreCase = true)
        }
    }

    @OptIn(ExperimentalTime::class)
    private fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

    public companion object {

        /** How many days ahead a note is "actual" for the home screen, today included. */
        public const val ACTUAL_DAYS: Int = 7

        private const val ACTUAL_COUNT = 5

        /** The notes of today and of the next [ACTUAL_DAYS] days, the nearest first: what the home screen shows (at most 5). */
        public fun actual(notes: List<Note>, today: LocalDate): List<Note> =
            notes
                .filter { today.daysUntil(it.dateTime.date) in 0..ACTUAL_DAYS }
                .sortedBy { it.dateTime }
                .take(ACTUAL_COUNT)

        /** The text of a note on one line, for the card of a class. */
        public fun preview(note: Note): String = note.content.replace('\n', ' ')
    }
}
