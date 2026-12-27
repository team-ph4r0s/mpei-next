package kekmech.ru.shared.schedule

import kekmech.ru.feature_schedule_shared.Auditorium
import kekmech.ru.feature_schedule_shared.BuildingClassSlot
import kekmech.ru.feature_schedule_shared.ClassesType
import kekmech.ru.feature_schedule_shared.FreeAuditoriumsCalculator
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class FreeAuditoriumsControllerTest {

    @Test
    fun `ui state defaults keep free filter and empty results with zero counts`() {
        val state = FreeAuditoriumsUiState(
            selectedDate = LocalDate(2026, 9, 7),
            selectedSlot = FreeAuditoriumsCalculator.STANDARD_SLOTS.first(),
        )

        assertEquals(AuditoriumOccupancyFilter.FREE, state.occupancyFilter)
        assertEquals(emptyList(), state.results)
        assertEquals(emptyList(), state.occupiedResults)
        assertEquals(0, state.freeCount)
        assertEquals(0, state.occupiedCount)
    }

    @Test
    fun `occupancy filter exposes FREE OCCUPIED and ALL entries`() {
        assertEquals(
            listOf(
                AuditoriumOccupancyFilter.FREE,
                AuditoriumOccupancyFilter.OCCUPIED,
                AuditoriumOccupancyFilter.ALL,
            ),
            AuditoriumOccupancyFilter.entries,
        )
    }

    @Test
    fun `matchesAuditoriumQuery matches name number and type case-insensitively`() {
        val room = testAuditorium()

        assertTrue(matchesAuditoriumQuery(room, ""))
        assertTrue(matchesAuditoriumQuery(room, "е-205"))
        assertTrue(matchesAuditoriumQuery(room, "205"))
        assertTrue(matchesAuditoriumQuery(room, "лекц"))
        assertFalse(matchesAuditoriumQuery(room, "ИЭ-41-24"))
    }

    @Test
    fun `matchesSlotQuery matches discipline lecturer coLecturers groups groupList and rawType`() {
        val slot = testSlot()

        assertTrue(matchesSlotQuery(slot, ""))
        assertTrue(matchesSlotQuery(slot, "электротех"))
        assertTrue(matchesSlotQuery(slot, "иванов"))
        assertTrue(matchesSlotQuery(slot, "преподаватель-2"))
        assertTrue(matchesSlotQuery(slot, "иэ-41-24"))
        assertTrue(matchesSlotQuery(slot, "гр-02-24"))
        assertTrue(matchesSlotQuery(slot, "лекция"))
        assertFalse(matchesSlotQuery(slot, "квантовая"))
    }

    @Test
    fun `matchesSlotQuery handles null rawType and empty lists safely`() {
        val slot = BuildingClassSlot(
            auditorium = "Е-205",
            auditoriumOid = 10L,
            start = LocalTime(9, 20),
            end = LocalTime(10, 55),
            discipline = "Физика",
            lessonNumber = 1,
        )

        assertTrue(matchesSlotQuery(slot, "физ"))
        assertFalse(matchesSlotQuery(slot, "лекция"))
        assertFalse(matchesSlotQuery(slot, "иванов"))
    }

    private fun testAuditorium(): Auditorium = Auditorium(
        oid = 10L,
        name = "Е-205",
        number = "205",
        buildingOid = 7L,
        building = "Е",
        capacity = 60,
        type = "Лекционная",
        hasComputer = true,
        hasMedia = true,
    )

    private fun testSlot(): BuildingClassSlot = BuildingClassSlot(
        auditorium = "Е-205",
        auditoriumOid = 10L,
        start = LocalTime(9, 20),
        end = LocalTime(10, 55),
        discipline = "Электротехника",
        lessonNumber = 1,
        rawType = "Лекция",
        type = ClassesType.LECTURE,
        lecturer = "Иванов Иван Иванович",
        coLecturers = listOf("Преподаватель-2"),
        groups = "ИЭ-41-24",
        groupList = listOf("ИЭ-41-24", "ГР-02-24"),
    )
}
