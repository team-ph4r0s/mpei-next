package kekmech.ru.feature_notes_shared

import kekmech.ru.lib_settings.InMemoryKeyValueStore
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class NotesRoundtripPersistenceTest {

    private val primarySchedule = "ИЭ-21-24"
    private val secondarySchedule = "ИЭ-41-24"
    private val lectureTime = LocalDateTime(2026, 11, 10, 9, 20)
    private val labTime = LocalDateTime(2026, 11, 11, 13, 45)

    private fun newSession(
        keyValues: InMemoryKeyValueStore,
        scheduleName: String,
    ): Pair<NotesStore, NotesController> {
        val store = NotesStore(keyValues)
        val controller = NotesController(store).also { it.setSchedule(scheduleName) }
        return store to controller
    }

    @Test
    fun `multiple notes on schedule survive fresh store and controller reload with identical fields`() {
        val keyValues = InMemoryKeyValueStore()
        val (store, controller) = newSession(keyValues, primarySchedule)

        val first = assertNotNull(
            controller.addNote(
                classesName = "Электротехника",
                dateTime = lectureTime,
                text = "Принести конспект лекций",
            ),
        )
        val second = store.put(
            primarySchedule,
            Note(
                content = "Подготовить протокол опыта",
                dateTime = lectureTime,
                classesName = "Электротехника",
                target = TARGET_SECOND_SUBGROUP,
                updatedAtMs = EXPLICIT_UPDATED_AT_MS,
                completed = true,
            ),
        )
        controller.setSchedule(primarySchedule)

        val (_, reloadedController) = newSession(keyValues, primarySchedule)
        val reloaded = reloadedController.notesFor("Электротехника", lectureTime)

        assertEquals(2, reloaded.size)
        assertEquals(first.id, reloaded[0].id)
        assertEquals(first.content, reloaded[0].content)
        assertEquals(first.classesName, reloaded[0].classesName)
        assertEquals(first.dateTime, reloaded[0].dateTime)
        assertEquals(first.target, reloaded[0].target)

        assertEquals(second.id, reloaded[1].id)
        assertEquals(second.content, reloaded[1].content)
        assertEquals(second.classesName, reloaded[1].classesName)
        assertEquals(second.dateTime, reloaded[1].dateTime)
        assertEquals(TARGET_SECOND_SUBGROUP, reloaded[1].target)
        assertEquals(EXPLICIT_UPDATED_AT_MS, reloaded[1].updatedAtMs)
        assertTrue(reloaded[1].completed)
    }

    @Test
    fun `editing a note updates content and survives reload without duplicating`() {
        val keyValues = InMemoryKeyValueStore()
        val (_, controller) = newSession(keyValues, primarySchedule)

        val first = assertNotNull(controller.addNote("Физика", lectureTime, "Черновик отчета"))
        val second = assertNotNull(controller.addNote("Физика", lectureTime, "Повторить формулы"))

        controller.updateNote(first, "  Итоговый отчет по ЛР-3  ")

        val (_, reloadedController) = newSession(keyValues, primarySchedule)
        val notes = reloadedController.notesFor("Физика", lectureTime)

        assertEquals(2, notes.size)
        assertEquals(listOf(first.id, second.id), notes.map { it.id })
        assertEquals("Итоговый отчет по ЛР-3", notes[0].content)
        assertEquals("Повторить формулы", notes[1].content)
        assertEquals(notes.size, notes.mapNotNull { it.id }.toSet().size)
    }

    @Test
    fun `deleting a note removes only that note and survives reload`() {
        val keyValues = InMemoryKeyValueStore()
        val (_, controller) = newSession(keyValues, primarySchedule)

        val first = assertNotNull(controller.addNote("Физика", lectureTime, "Первая"))
        val second = assertNotNull(controller.addNote("Физика", lectureTime, "Вторая"))
        val third = assertNotNull(controller.addNote("Высшая математика", labTime, "Третья"))

        controller.delete(second)

        val (_, reloadedController) = newSession(keyValues, primarySchedule)

        assertEquals(listOf(third.id, first.id), reloadedController.notes.value.map { it.id })
        assertEquals(listOf(first.id), reloadedController.notesFor("Физика", lectureTime).map { it.id })
        assertEquals("Первая", reloadedController.noteFor("Физика", lectureTime)?.content)
        assertEquals("Третья", reloadedController.noteFor("Высшая математика", labTime)?.content)
    }

    @Test
    fun `switching schedule to another group isolates notes and switching back restores them`() {
        val keyValues = InMemoryKeyValueStore()
        val (_, controller) = newSession(keyValues, primarySchedule)

        val primaryNote = assertNotNull(controller.addNote("Электротехника", lectureTime, "Группа ИЭ-21-24"))

        controller.setSchedule(secondarySchedule)
        assertEquals(emptyList(), controller.notes.value)

        val secondaryNote = assertNotNull(controller.addNote("Электротехника", lectureTime, "Группа ИЭ-41-24"))
        assertNotEquals(primaryNote.id, secondaryNote.id)

        val (_, reloadedController) = newSession(keyValues, secondarySchedule)
        assertEquals(listOf(secondaryNote.id), reloadedController.notes.value.map { it.id })

        reloadedController.setSchedule(primarySchedule)
        assertEquals(listOf(primaryNote.id), reloadedController.notes.value.map { it.id })
        assertEquals("Группа ИЭ-21-24", reloadedController.notes.value.single().content)

        reloadedController.setSchedule("  иэ-21-24  ")
        assertEquals(listOf(primaryNote.id), reloadedController.notes.value.map { it.id })
    }

    @Test
    fun `search matches saved notes across case and whitespace variants`() {
        val keyValues = InMemoryKeyValueStore()
        val (_, controller) = newSession(keyValues, primarySchedule)

        val electrical = assertNotNull(controller.addNote("Электротехника", lectureTime, "Сдать Лаб-2"))
        val math = assertNotNull(controller.addNote("Высшая математика", labTime, "Решить билеты"))

        val (_, reloadedController) = newSession(keyValues, primarySchedule)

        assertEquals(listOf(electrical), reloadedController.search("  электротехника  "))
        assertEquals(listOf(electrical), reloadedController.search("ЭЛЕКТРОТЕХНИКА"))
        assertEquals(listOf(electrical), reloadedController.search("  лаб-2 "))
        assertEquals(listOf(math), reloadedController.search("МАТЕМАТИКА"))
        assertEquals(listOf(math), reloadedController.search("  билеты\t"))
        assertEquals(emptyList(), reloadedController.search("информатика"))
    }

    @Test
    fun `notesFor and store find match normalized classesName scheduleName and minute precision dateTime`() {
        val keyValues = InMemoryKeyValueStore()
        val (store, controller) = newSession(keyValues, primarySchedule)

        val first = assertNotNull(controller.addNote("Электротехника", lectureTime, "Первая"))
        val second = assertNotNull(controller.addNote("Электротехника", lectureTime, "Вторая"))

        val (reloadedStore, reloadedController) = newSession(keyValues, "  иэ-21-24 ")

        assertEquals(listOf(first, second), reloadedController.notesFor("Электротехника", lectureTime))
        assertEquals(first, reloadedController.noteFor("Электротехника", lectureTime))
        assertEquals(first, reloadedStore.find("  иэ-21-24 ", "Электротехника", lectureTime))
        assertEquals(first, store.find(primarySchedule, "Электротехника", lectureTime))

        // Unified NotesController.matchesClass trims whitespace, preserves case, and compares minute precision
        assertEquals(listOf(first, second), reloadedController.notesFor(" Электротехника ", lectureTime))
        assertEquals(first, reloadedStore.find(primarySchedule, " Электротехника ", lectureTime))
        assertEquals(
            listOf(first, second),
            reloadedController.notesFor("Электротехника", LocalDateTime(2026, 11, 10, 9, 20, 45)),
        )
        assertEquals(emptyList(), reloadedController.notesFor("электротехника", lectureTime))
        assertNull(reloadedStore.find(primarySchedule, "электротехника", lectureTime))

        // Distinct disciplines and different start times remain isolated
        assertEquals(emptyList(), reloadedController.notesFor("Математика", lectureTime))
        assertEquals(emptyList(), reloadedController.notesFor("Электротехника", labTime))
        assertNull(reloadedStore.find(primarySchedule, "Математика", lectureTime))
        assertNull(reloadedStore.find(primarySchedule, "Электротехника", labTime))
    }

    @Test
    fun `pinned flag and checklist items survive full store and controller reload`() {
        val keyValues = InMemoryKeyValueStore()
        val (_, controller) = newSession(keyValues, primarySchedule)

        val older = assertNotNull(
            controller.addNoteWithChecklist(
                classesName = "Электротехника",
                dateTime = lectureTime,
                text = "Подготовка к допуску",
                checklist = listOf(
                    NoteChecklistItem(id = 1L, text = "Схема цепи", checked = false),
                    NoteChecklistItem(id = 2L, text = "Таблица измерений", checked = true),
                ),
            ),
        )
        val newer = assertNotNull(controller.addNote("Высшая математика", labTime, "Обычная заметка"))

        controller.togglePinned(older)
        controller.toggleChecklistItem(older, 1L)
        controller.addChecklistItem(older, "Подпись преподавателя")

        val (reloadedStore, reloadedController) = newSession(keyValues, primarySchedule)
        val reloadedList = reloadedController.notes.value

        assertEquals(listOf(older.id, newer.id), reloadedList.map { it.id })
        assertEquals(listOf(older.id, newer.id), reloadedStore.list(primarySchedule).map { it.id })

        val reloadedOlder = reloadedList.first()
        assertTrue(reloadedOlder.isPinned)
        assertEquals(
            listOf(
                NoteChecklistItem(id = 1L, text = "Схема цепи", checked = true),
                NoteChecklistItem(id = 2L, text = "Таблица измерений", checked = true),
                NoteChecklistItem(id = 3L, text = "Подпись преподавателя", checked = false),
            ),
            reloadedOlder.checklist,
        )
        assertEquals(listOf(reloadedOlder), reloadedController.search("подпись"))
    }

    private companion object {
        const val TARGET_SECOND_SUBGROUP = 2
        const val EXPLICIT_UPDATED_AT_MS = 1_762_766_400_000L
    }
}
