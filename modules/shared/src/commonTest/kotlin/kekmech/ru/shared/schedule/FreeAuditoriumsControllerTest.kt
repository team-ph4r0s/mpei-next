package kekmech.ru.shared.schedule

import kekmech.ru.feature_schedule_shared.Auditorium
import kekmech.ru.feature_schedule_shared.BuildingClassSlot
import kekmech.ru.feature_schedule_shared.ClassesType
import kekmech.ru.feature_schedule_shared.FreeAuditoriumResult
import kekmech.ru.feature_schedule_shared.FreeAuditoriumsCalculator
import kekmech.ru.feature_schedule_shared.OccupiedAuditoriumResult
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

    @Test
    fun `matchesSlotQuery covers coLecturers groupList cyrillic surname rawType and blank queries`() {
        val lectureSlot = BuildingClassSlot(
            auditorium = "Е-205",
            auditoriumOid = 10L,
            start = LocalTime(9, 20),
            end = LocalTime(10, 55),
            discipline = "Электротехника",
            lessonNumber = 1,
            rawType = "Лекция",
            type = ClassesType.LECTURE,
            lecturer = "Иванов Иван Иванович",
            coLecturers = listOf("Петров Пётр Петрович"),
            groups = "ИЭ-41-24",
            groupList = listOf("ИЭ-41-24", "ИЭ-21-24"),
        )
        val practiceSlot = lectureSlot.copy(rawType = "Практика", type = ClassesType.PRACTICE)

        // Co-lecturer and groupList matches
        assertTrue(matchesSlotQuery(lectureSlot, "ПЕТРОВ"))
        assertTrue(matchesSlotQuery(lectureSlot, "петр"))
        assertTrue(matchesSlotQuery(lectureSlot, "иэ-21-24"))
        assertTrue(matchesSlotQuery(lectureSlot, "ИЭ-41-24"))

        // Partial Cyrillic case-insensitive lecturer surname
        assertTrue(matchesSlotQuery(lectureSlot, "ИВАН"))
        assertTrue(matchesSlotQuery(lectureSlot, "вано"))

        // rawType filtering for lecture vs practice
        assertTrue(matchesSlotQuery(lectureSlot, "лекция"))
        assertTrue(matchesSlotQuery(lectureSlot, "ЛЕКЦ"))
        assertFalse(matchesSlotQuery(lectureSlot, "практика"))
        assertTrue(matchesSlotQuery(practiceSlot, "Практика"))
        assertTrue(matchesSlotQuery(practiceSlot, "ПРАКТ"))
        assertFalse(matchesSlotQuery(practiceSlot, "лекция"))

        // Untrimmed blank-only and non-matching queries are rejected (callers trim before calling)
        assertFalse(matchesSlotQuery(lectureSlot, "   "))
        assertFalse(matchesSlotQuery(lectureSlot, "\t\n"))
        assertFalse(matchesSlotQuery(lectureSlot, "астрономия"))
    }

    @Test
    fun `matchesAuditoriumQuery handles trimmed whitespace and mixed case`() {
        val room = testAuditorium()

        assertTrue(matchesAuditoriumQuery(room, "  Е-205  ".trim()))
        assertTrue(matchesAuditoriumQuery(room, "\tе-205\n".trim()))
        assertTrue(matchesAuditoriumQuery(room, "  лЕкЦиО  ".trim()))
        assertTrue(matchesAuditoriumQuery(room, " 205 ".trim()))
        // Direct calls expect a pre-trimmed query as performed in computeResults
        assertFalse(matchesAuditoriumQuery(room, "  Е-205  "))
        assertFalse(matchesAuditoriumQuery(room, "   "))
    }

    @Test
    fun `ui state copy transitions preserve lists and counts across occupancy filters`() {
        val freeRoom = FreeAuditoriumResult(
            auditorium = testAuditorium(),
            freeUntil = LocalTime(13, 45),
            occupiedSlotsCount = 1,
        )
        val occupiedRoom = OccupiedAuditoriumResult(
            auditorium = testAuditorium().copy(oid = 11L, name = "Е-206", number = "206"),
            activeSlots = listOf(
                BuildingClassSlot(
                    auditorium = "Е-206",
                    auditoriumOid = 11L,
                    start = LocalTime(9, 20),
                    end = LocalTime(10, 55),
                    discipline = "Электротехника",
                    lessonNumber = 1,
                    rawType = "Практика",
                    type = ClassesType.PRACTICE,
                    lecturer = "Иванов Иван Иванович",
                    groups = "ИЭ-41-24",
                    groupList = listOf("ИЭ-41-24"),
                ),
            ),
            freeAfter = LocalTime(10, 55),
            occupiedSlotsCount = 1,
        )
        val freeState = FreeAuditoriumsUiState(
            selectedDate = LocalDate(2026, 9, 7),
            selectedSlot = FreeAuditoriumsCalculator.STANDARD_SLOTS.first(),
            results = listOf(freeRoom),
            occupiedResults = listOf(occupiedRoom),
            occupancyFilter = AuditoriumOccupancyFilter.FREE,
            freeCount = 1,
            occupiedCount = 1,
        )

        val occupiedState = freeState.copy(occupancyFilter = AuditoriumOccupancyFilter.OCCUPIED)
        val allState = occupiedState.copy(occupancyFilter = AuditoriumOccupancyFilter.ALL)

        assertEquals(AuditoriumOccupancyFilter.FREE, freeState.occupancyFilter)
        assertEquals(AuditoriumOccupancyFilter.OCCUPIED, occupiedState.occupancyFilter)
        assertEquals(AuditoriumOccupancyFilter.ALL, allState.occupancyFilter)

        for (state in listOf(freeState, occupiedState, allState)) {
            assertEquals(listOf(freeRoom), state.results)
            assertEquals(listOf(occupiedRoom), state.occupiedResults)
            assertEquals(1, state.freeCount)
            assertEquals(1, state.occupiedCount)
        }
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
