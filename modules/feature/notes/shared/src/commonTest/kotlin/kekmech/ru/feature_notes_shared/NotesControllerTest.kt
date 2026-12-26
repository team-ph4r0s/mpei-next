package kekmech.ru.feature_notes_shared

import kekmech.ru.lib_settings.InMemoryKeyValueStore
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class NotesControllerTest {

    private val keyValues = InMemoryKeyValueStore()
    private val store = NotesStore(keyValues)
    private val controller = NotesController(store).also { it.setSchedule("А-01-22") }

    private val physics = LocalDateTime(2026, 10, 27, 9, 20)
    private val math = LocalDateTime(2026, 10, 28, 11, 10)

    @Test
    fun `a saved note is found for its class and gets an id`() {
        controller.save("Физика", physics, "  Принести тетрадь  ")

        val note = assertNotNull(controller.noteFor("Физика", physics))
        assertEquals("Принести тетрадь", note.content)
        assertNotNull(note.id)
        assertEquals(listOf(note), controller.notes.value)
    }

    @Test
    fun `saving again changes the same note`() {
        controller.save("Физика", physics, "первая")
        val first = controller.noteFor("Физика", physics)

        controller.save("Физика", physics, "вторая")

        assertEquals(1, controller.notes.value.size)
        assertEquals(first?.id, controller.notes.value.single().id)
        assertEquals("вторая", controller.notes.value.single().content)
    }

    @Test
    fun `a blank text removes the note`() {
        controller.save("Физика", physics, "текст")

        controller.save("Физика", physics, "   ")

        assertNull(controller.noteFor("Физика", physics))
        assertEquals(emptyList(), controller.notes.value)
    }

    @Test
    fun `the notes are listed with the newest first`() {
        controller.save("Физика", physics, "а")
        controller.save("Математика", math, "б")

        assertEquals(listOf("Математика", "Физика"), controller.notes.value.map { it.classesName })
    }

    @Test
    fun `the notes of one schedule are not in another`() {
        controller.save("Физика", physics, "текст")

        controller.setSchedule("А-02-22")
        assertEquals(emptyList(), controller.notes.value)

        controller.setSchedule("а-01-22 ")
        assertEquals(1, controller.notes.value.size)
    }

    @Test
    fun `the notes stay after the controller is made again`() {
        controller.save("Физика", physics, "текст")

        val again = NotesController(NotesStore(keyValues)).also { it.setSchedule("А-01-22") }

        assertEquals("текст", again.noteFor("Физика", physics)?.content)
    }

    @Test
    fun `ids are not reused after a note is deleted`() {
        controller.save("Физика", physics, "а")
        val firstId = controller.notes.value.single().id
        controller.delete(controller.notes.value.single())

        controller.save("Математика", math, "б")

        assertEquals(1, controller.notes.value.size)
        assertEquals(true, controller.notes.value.single().id != firstId)
    }

    @Test
    fun `no schedule means no notes and nothing is saved`() {
        controller.setSchedule(null)

        controller.save("Физика", physics, "текст")

        assertEquals(emptyList(), controller.notes.value)
    }

    @Test
    fun `actual notes are the ones of the next week and the nearest go first`() {
        val today = LocalDate(2026, 10, 27)
        fun note(day: Int, name: String) = Note(content = "т", dateTime = LocalDateTime(2026, 10, day, 9, 20), classesName = name)
        val notes = listOf(note(30, "в"), note(26, "прошлая"), note(27, "а"), note(3, "далекая").copy(dateTime = LocalDateTime(2026, 11, 3, 9, 20)), note(28, "б"))

        val actual = NotesController.actual(notes, today)

        // 3 November is exactly 7 days ahead: it is still actual; 26 October is in the past
        assertEquals(listOf("а", "б", "в", "далекая"), actual.map { it.classesName })
    }

    @Test
    fun `actual notes are limited to five`() {
        val today = LocalDate(2026, 11, 1)
        val notes = (0..6).map { Note(content = "т", dateTime = LocalDateTime(2026, 11, 1 + it, 9, 20), classesName = "п$it") }

        assertEquals(5, NotesController.actual(notes, today).size)
    }

    @Test
    fun `the preview is on one line`() {
        val note = Note(content = "раз\nдва", dateTime = physics, classesName = "Физика")

        assertEquals("раз два", NotesController.preview(note))
    }

    @Test
    fun `adding multiple notes to the same class keeps all notes and noteFor returns the first`() {
        val first = assertNotNull(controller.addNote("Физика", physics, "  Конспект  "))
        val second = assertNotNull(controller.addNote("Физика", physics, "Лабораторная работа"))

        assertNotEquals(first.id, second.id)
        assertEquals("Конспект", first.content)
        assertEquals("Лабораторная работа", second.content)
        assertTrue(first.updatedAtMs > 0L)
        assertEquals(listOf(first, second), controller.notesFor("Физика", physics))
        assertEquals(first, controller.noteFor("Физика", physics))
    }

    @Test
    fun `addNote ignores blank text and missing schedule`() {
        assertNull(controller.addNote("Физика", physics, "   "))
        assertEquals(emptyList(), controller.notes.value)

        controller.setSchedule(null)
        assertNull(controller.addNote("Физика", physics, "Текст"))
        assertEquals(emptyList(), controller.notes.value)
    }

    @Test
    fun `updating one note by id preserves sibling notes on the same class`() {
        val first = assertNotNull(controller.addNote("Физика", physics, "Первая"))
        val second = assertNotNull(controller.addNote("Физика", physics, "Вторая"))

        controller.updateNote(second, "  Обновленная вторая  ")

        val forClass = controller.notesFor("Физика", physics)
        assertEquals(2, forClass.size)
        assertEquals(first.id, forClass[0].id)
        assertEquals("Первая", forClass[0].content)
        assertEquals(second.id, forClass[1].id)
        assertEquals("Обновленная вторая", forClass[1].content)
        assertEquals(first.id, controller.noteFor("Физика", physics)?.id)
    }

    @Test
    fun `updating a note with blank text deletes only that note by id`() {
        val first = assertNotNull(controller.addNote("Физика", physics, "Первая"))
        val second = assertNotNull(controller.addNote("Физика", physics, "Вторая"))

        controller.updateNote(first, "   ")

        val remaining = controller.notesFor("Физика", physics)
        assertEquals(listOf(second.id), remaining.map { it.id })
        assertEquals("Вторая", controller.noteFor("Физика", physics)?.content)
    }

    @Test
    fun `toggleCompleted flips completed flag keeping id and text`() {
        val note = assertNotNull(controller.addNote("Физика", physics, "Сдать отчет"))
        assertFalse(note.completed)

        controller.toggleCompleted(note)
        val done = assertNotNull(controller.noteFor("Физика", physics))
        assertTrue(done.completed)
        assertEquals(note.id, done.id)
        assertEquals("Сдать отчет", done.content)

        controller.toggleCompleted(note)
        val undone = assertNotNull(controller.noteFor("Физика", physics))
        assertFalse(undone.completed)
        assertEquals(note.id, undone.id)
    }

    @Test
    fun `deleting and restoring a note preserves exact id and fields`() {
        val first = assertNotNull(controller.addNote("Физика", physics, "Первая"))
        val second = assertNotNull(controller.addNote("Физика", physics, "Вторая"))
        controller.toggleCompleted(first)
        val savedFirst = assertNotNull(controller.notesFor("Физика", physics).firstOrNull { it.id == first.id })

        controller.delete(savedFirst)
        assertEquals(listOf(second.id), controller.notesFor("Физика", physics).map { it.id })

        controller.restoreNote(savedFirst)
        val restoredList = controller.notesFor("Физика", physics)
        assertEquals(listOf(savedFirst, second), restoredList)

        val third = assertNotNull(controller.addNote("Математика", math, "Третья"))
        assertTrue(third.id != savedFirst.id && third.id != second.id)
    }

    @Test
    fun `search matches Cyrillic class names and content case insensitively`() {
        val physicsNote = assertNotNull(controller.addNote("Физика", physics, "Подготовить доклад"))
        val mathNote = assertNotNull(controller.addNote("Высшая математика", math, "Решить задачи"))

        assertEquals(controller.notes.value, controller.search("   "))
        assertEquals(listOf(physicsNote), controller.search("физик"))
        assertEquals(listOf(physicsNote), controller.search("ДОКЛАД"))
        assertEquals(listOf(mathNote), controller.search("высшая"))
        assertEquals(listOf(mathNote), controller.search("задач"))
        assertEquals(emptyList(), controller.search("информатика"))
    }

    @Test
    fun `legacy json without updatedAtMs and completed deserializes with defaults`() {
        val legacyJson = """[{"content":"Старая заметка","dateTime":"2026-10-27T09:20","classesName":"Физика","target":0,"id":42}]"""
        val decoded = Json { ignoreUnknownKeys = true }
            .decodeFromString(ListSerializer(Note.serializer()), legacyJson)
            .single()
        assertEquals(42L, decoded.id)
        assertEquals("Старая заметка", decoded.content)
        assertEquals(0L, decoded.updatedAtMs)
        assertFalse(decoded.completed)
        assertFalse(decoded.isPinned)
        assertEquals(emptyList(), decoded.checklist)

        val legacyKeys = InMemoryKeyValueStore()
        legacyKeys.putString("mpeix_notes:а-01-22", legacyJson)
        val legacyController = NotesController(NotesStore(legacyKeys)).also { it.setSchedule("А-01-22") }
        val loaded = assertNotNull(legacyController.noteFor("Физика", physics))
        assertEquals(42L, loaded.id)
        assertEquals(0L, loaded.updatedAtMs)
        assertFalse(loaded.completed)
        assertFalse(loaded.isPinned)
        assertEquals(emptyList(), loaded.checklist)

        legacyController.restoreNote(loaded)
        val next = assertNotNull(legacyController.addNote("Математика", math, "Новая"))
        assertTrue((next.id ?: 0L) > 42L)
    }

    @Test
    fun `togglePinned moves note ahead of newer unpinned notes in store list and controller`() {
        val older = assertNotNull(controller.addNote("Физика", physics, "Старая но важная"))
        val newer = assertNotNull(controller.addNote("Математика", math, "Более новая"))

        assertEquals(listOf(newer.id, older.id), controller.notes.value.map { it.id })

        controller.togglePinned(older)

        val pinned = assertNotNull(controller.notes.value.firstOrNull { it.id == older.id })
        assertTrue(pinned.isPinned)
        assertEquals(listOf(older.id, newer.id), controller.notes.value.map { it.id })
        assertEquals(listOf(older.id, newer.id), store.list("А-01-22").map { it.id })

        controller.togglePinned(pinned)

        val unpinned = assertNotNull(controller.notes.value.firstOrNull { it.id == older.id })
        assertFalse(unpinned.isPinned)
        assertEquals(listOf(newer.id, older.id), controller.notes.value.map { it.id })
    }

    @Test
    fun `actual sorts pinned notes ahead of unpinned notes within upcoming window`() {
        val today = LocalDate(2026, 10, 27)
        val soonUnpinned = Note(
            content = "Скоро",
            dateTime = LocalDateTime(2026, 10, 27, 9, 20),
            classesName = "Физика",
            isPinned = false,
        )
        val laterPinned = Note(
            content = "Позже но закреплено",
            dateTime = LocalDateTime(2026, 10, 30, 9, 20),
            classesName = "Математика",
            isPinned = true,
        )
        val middleUnpinned = Note(
            content = "Середина",
            dateTime = LocalDateTime(2026, 10, 28, 9, 20),
            classesName = "Химия",
            isPinned = false,
        )
        val pastPinned = Note(
            content = "Прошлая закрепленная",
            dateTime = LocalDateTime(2026, 10, 26, 9, 20),
            classesName = "История",
            isPinned = true,
        )

        val actual = NotesController.actual(
            listOf(soonUnpinned, laterPinned, middleUnpinned, pastPinned),
            today,
        )

        assertEquals(listOf("Математика", "Физика", "Химия"), actual.map { it.classesName })
    }

    @Test
    fun `checklist item add toggle and remove update note immutably`() {
        val note = assertNotNull(controller.addNote("Физика", physics, "Лабораторная"))

        controller.addChecklistItem(note, "   ")
        assertEquals(emptyList(), controller.noteFor("Физика", physics)?.checklist)

        controller.addChecklistItem(note, "  Распечатать отчет  ")
        controller.addChecklistItem(note, "Взять зачетку")
        val withItems = assertNotNull(controller.noteFor("Физика", physics))
        assertEquals(
            listOf(
                NoteChecklistItem(id = 1L, text = "Распечатать отчет", checked = false),
                NoteChecklistItem(id = 2L, text = "Взять зачетку", checked = false),
            ),
            withItems.checklist,
        )

        controller.toggleChecklistItem(withItems, 1L)
        val toggled = assertNotNull(controller.noteFor("Физика", physics))
        assertTrue(toggled.checklist[0].checked)
        assertFalse(toggled.checklist[1].checked)

        controller.toggleChecklistItem(toggled, 999L)
        assertEquals(toggled.checklist, controller.noteFor("Физика", physics)?.checklist)

        controller.removeChecklistItem(toggled, 1L)
        val afterRemove = assertNotNull(controller.noteFor("Физика", physics))
        assertEquals(listOf(NoteChecklistItem(id = 2L, text = "Взять зачетку", checked = false)), afterRemove.checklist)

        controller.removeChecklistItem(afterRemove, 2L)
        val stillKeptWithText = assertNotNull(controller.noteFor("Физика", physics))
        assertEquals("Лабораторная", stillKeptWithText.content)
        assertEquals(emptyList(), stillKeptWithText.checklist)
    }

    @Test
    fun `checklist only note stays when text is blank and deletes when both become empty`() {
        assertNull(controller.addNoteWithChecklist("Физика", physics, "   ", listOf(NoteChecklistItem(id = 1L, text = "   "))))
        assertEquals(emptyList(), controller.notes.value)

        val created = assertNotNull(
            controller.addNoteWithChecklist(
                classesName = "Физика",
                dateTime = physics,
                text = "   ",
                checklist = listOf(
                    NoteChecklistItem(id = 0L, text = "  Калькулятор  ", checked = false),
                    NoteChecklistItem(id = 0L, text = "Линейка", checked = true),
                    NoteChecklistItem(id = 5L, text = "  "),
                ),
            ),
        )
        assertEquals("", created.content)
        assertEquals(2, created.checklist.size)
        assertNotEquals(created.checklist[0].id, created.checklist[1].id)

        controller.togglePinned(created)
        controller.toggleCompleted(created)
        val flagged = assertNotNull(controller.noteFor("Физика", physics))

        controller.updateNoteWithChecklist(
            flagged,
            "   ",
            listOf(NoteChecklistItem(id = 10L, text = "  Циркуль  ", checked = false)),
        )
        val updated = assertNotNull(controller.noteFor("Физика", physics))
        assertEquals(created.id, updated.id)
        assertEquals("", updated.content)
        assertTrue(updated.isPinned)
        assertTrue(updated.completed)
        assertEquals(listOf(NoteChecklistItem(id = 10L, text = "Циркуль", checked = false)), updated.checklist)

        controller.updateNoteWithChecklist(updated, "   ", emptyList())
        assertNull(controller.noteFor("Физика", physics))
        assertEquals(emptyList(), controller.notes.value)
    }

    @Test
    fun `removing last checklist item on blank text note deletes the note`() {
        val created = assertNotNull(
            controller.addNoteWithChecklist(
                classesName = "Физика",
                dateTime = physics,
                text = "",
                checklist = listOf(NoteChecklistItem(id = 1L, text = "Единственный пункт")),
            ),
        )

        controller.removeChecklistItem(created, 1L)

        assertNull(controller.noteFor("Физика", physics))
        assertEquals(emptyList(), controller.notes.value)
    }

    @Test
    fun `search matches checklist item text case insensitively`() {
        val withChecklist = assertNotNull(
            controller.addNoteWithChecklist(
                classesName = "Физика",
                dateTime = physics,
                text = "Подготовка к зачету",
                checklist = listOf(NoteChecklistItem(id = 1L, text = "Купить осциллограф")),
            ),
        )
        assertNotNull(controller.addNote("Математика", math, "Повторить интегралы"))

        assertEquals(listOf(withChecklist), controller.search("ОСЦИЛЛОГРАФ"))
        assertEquals(listOf(withChecklist), controller.search("купить"))
        assertEquals(emptyList(), controller.search("микроскоп"))
    }
}
