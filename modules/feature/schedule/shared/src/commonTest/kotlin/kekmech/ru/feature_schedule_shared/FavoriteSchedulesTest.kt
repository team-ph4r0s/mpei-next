package kekmech.ru.feature_schedule_shared

import kekmech.ru.lib_settings.InMemoryKeyValueStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class FavoriteSchedulesTest {

    private val groupA = SelectedSchedule(ScheduleType.GROUP, "А-01-22")
    private val groupB = SelectedSchedule(ScheduleType.GROUP, "А-02-22")
    private val personA = SelectedSchedule(ScheduleType.PERSON, "Иванов И.И.")

    @Test
    fun `add keeps order and deduplicates ignoring case and whitespace`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())

        favorites.add(groupA)
        favorites.add(personA)
        favorites.add(SelectedSchedule(ScheduleType.GROUP, "  а-01-22  "))

        assertEquals(listOf(groupA, personA), favorites.list())
    }

    @Test
    fun `contains matches ignoring case and surrounding whitespace`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)

        assertTrue(favorites.contains(SelectedSchedule(ScheduleType.GROUP, "  а-01-22 ")))
        assertFalse(favorites.contains(SelectedSchedule(ScheduleType.PERSON, "А-01-22")))
        assertFalse(favorites.contains(groupB))
    }

    @Test
    fun `toggle adds missing schedule and removes existing schedule`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())

        assertTrue(favorites.toggle(groupA))
        assertTrue(favorites.contains(groupA))
        assertFalse(favorites.toggle(SelectedSchedule(ScheduleType.GROUP, " а-01-22 ")))
        assertFalse(favorites.contains(groupA))
    }

    @Test
    fun `remove deletes matching entry and cleans up its description`() {
        val store = InMemoryKeyValueStore()
        val favorites = FavoriteSchedules(store)
        favorites.add(groupA)
        favorites.add(personA)
        favorites.updateDescription(groupA, "Основная группа")

        favorites.remove(SelectedSchedule(ScheduleType.GROUP, "  а-01-22"))

        assertEquals(listOf(personA), favorites.list())
        assertEquals("", favorites.descriptionOf(groupA))
        assertNull(store.getString("mpeix_schedule_favorite_descriptions"))
    }

    @Test
    fun `remove preserves descriptions of other favorites`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)
        favorites.add(personA)
        favorites.updateDescription(groupA, "Основная")
        favorites.updateDescription(personA, "Научный руководитель")

        favorites.remove(groupA)

        assertEquals("", favorites.descriptionOf(groupA))
        assertEquals("Научный руководитель", favorites.descriptionOf(personA))
    }

    @Test
    fun `moveUp swaps with previous item and respects boundaries`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)
        favorites.add(groupB)
        favorites.add(personA)

        favorites.moveUp(groupA)
        assertEquals(listOf(groupA, groupB, personA), favorites.list())

        favorites.moveUp(personA)
        assertEquals(listOf(groupA, personA, groupB), favorites.list())

        favorites.moveUp(SelectedSchedule(ScheduleType.PERSON, "Неизвестный"))
        assertEquals(listOf(groupA, personA, groupB), favorites.list())
    }

    @Test
    fun `moveDown swaps with next item and respects boundaries`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)
        favorites.add(groupB)
        favorites.add(personA)

        favorites.moveDown(personA)
        assertEquals(listOf(groupA, groupB, personA), favorites.list())

        favorites.moveDown(groupA)
        assertEquals(listOf(groupB, groupA, personA), favorites.list())

        favorites.moveDown(SelectedSchedule(ScheduleType.GROUP, "Б-99-99"))
        assertEquals(listOf(groupB, groupA, personA), favorites.list())
    }

    @Test
    fun `updateDescription saves trimmed text and clears entry when blank`() {
        val store = InMemoryKeyValueStore()
        val favorites = FavoriteSchedules(store)
        favorites.add(groupA)

        favorites.updateDescription(groupA, "  Основная группа  ")
        assertEquals("Основная группа", favorites.descriptionOf(groupA))

        favorites.updateDescription(groupA, "   ")
        assertEquals("", favorites.descriptionOf(groupA))
        assertNull(store.getString("mpeix_schedule_favorite_descriptions"))
    }

    @Test
    fun `descriptionOf matches schedule ignoring case and whitespace`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(personA)
        favorites.updateDescription(personA, "Физика")

        assertEquals("Физика", favorites.descriptionOf(SelectedSchedule(ScheduleType.PERSON, "  иванов и.и. ")))
        assertEquals("", favorites.descriptionOf(SelectedSchedule(ScheduleType.GROUP, "Иванов И.И.")))
    }

    @Test
    fun `descriptions are stored under separate key with type and lowercase name`() {
        val store = InMemoryKeyValueStore()
        val favorites = FavoriteSchedules(store)
        favorites.add(groupA)
        favorites.updateDescription(groupA, "Бакалавриат")

        val rawDescriptions = store.getString("mpeix_schedule_favorite_descriptions")
        assertEquals("""{"GROUP:а-01-22":"Бакалавриат"}""", rawDescriptions)
    }

    @Test
    fun `restore inserts at original index and restores description`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)
        favorites.add(groupB)
        favorites.add(personA)
        favorites.updateDescription(groupB, "Соседняя группа")

        favorites.remove(groupB)
        assertEquals(listOf(groupA, personA), favorites.list())
        assertEquals("", favorites.descriptionOf(groupB))

        favorites.restore(groupB, index = 1, description = "  Соседняя группа  ")
        assertEquals(listOf(groupA, groupB, personA), favorites.list())
        assertEquals("Соседняя группа", favorites.descriptionOf(groupB))
    }

    @Test
    fun `restore appends when index is null and clamps out of bounds index`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)

        favorites.restore(groupB, index = null)
        assertEquals(listOf(groupA, groupB), favorites.list())

        favorites.remove(personA)
        favorites.restore(personA, index = -5)
        assertEquals(listOf(personA, groupA, groupB), favorites.list())

        favorites.remove(groupA)
        favorites.restore(groupA, index = 99)
        assertEquals(listOf(personA, groupB, groupA), favorites.list())
    }

    @Test
    fun `restore does not duplicate an existing favorite`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)
        favorites.add(groupB)

        favorites.restore(SelectedSchedule(ScheduleType.GROUP, " а-01-22 "), index = 1)

        assertEquals(listOf(groupA, groupB), favorites.list())
    }

    @Test
    fun `restore preserves existing description when called with blank description on duplicate`() {
        val favorites = FavoriteSchedules(InMemoryKeyValueStore())
        favorites.add(groupA)
        favorites.updateDescription(groupA, "Основная")

        favorites.restore(groupA, index = 0, description = "")

        assertEquals("Основная", favorites.descriptionOf(groupA))
    }

    @Test
    fun `reads pre existing favorites json without descriptions key`() {
        val store = InMemoryKeyValueStore()
        store.putString(
            "mpeix_schedule_favorites",
            """[{"type":"GROUP","name":"А-01-22"},{"type":"PERSON","name":"Иванов И.И."}]""",
        )

        val favorites = FavoriteSchedules(store)

        assertEquals(listOf(groupA, personA), favorites.list())
        assertEquals("", favorites.descriptionOf(groupA))
        assertEquals("", favorites.descriptionOf(personA))
    }

    @Test
    fun `corrupted descriptions json does not break favorites list`() {
        val store = InMemoryKeyValueStore()
        store.putString(
            "mpeix_schedule_favorites",
            """[{"type":"GROUP","name":"А-01-22"}]""",
        )
        store.putString("mpeix_schedule_favorite_descriptions", "{not valid json")

        val favorites = FavoriteSchedules(store)

        assertEquals(listOf(groupA), favorites.list())
        assertEquals("", favorites.descriptionOf(groupA))
    }
}
