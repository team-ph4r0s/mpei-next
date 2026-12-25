package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class FreeAuditoriumsCalculatorTest {

    private fun auditorium(
        oid: Long,
        name: String,
        number: String = name,
        buildingOid: Long = 1L,
        building: String = "А",
    ) = Auditorium(
        oid = oid,
        name = name,
        number = number,
        buildingOid = buildingOid,
        building = building,
        capacity = 30,
        type = "Аудитория",
        hasComputer = false,
        hasMedia = false,
    )

    private fun slot(
        auditorium: String,
        start: LocalTime,
        end: LocalTime,
        auditoriumOid: Long? = null,
        lessonNumber: Int? = null,
    ) = BuildingClassSlot(
        auditorium = auditorium,
        auditoriumOid = auditoriumOid,
        start = start,
        end = end,
        discipline = "Физика",
        lessonNumber = lessonNumber,
    )

    @Test
    fun `empty slots returns all auditoriums free until end of day sorted naturally`() {
        val a10 = auditorium(oid = 10L, name = "А-10")
        val a2 = auditorium(oid = 2L, name = "А-2")
        val b101 = auditorium(oid = 3L, name = "Б-101")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(b101, a10, a2),
            buildingSlots = emptyList(),
            targetStart = LocalTime(9, 20),
            targetEnd = LocalTime(10, 55),
        )

        assertEquals(listOf("А-2", "А-10", "Б-101"), result.map { it.auditorium.name })
        assertTrue(result.all { it.freeUntil == null })
        assertTrue(result.all { it.occupiedSlotsCount == 0 })
    }

    @Test
    fun `exact overlap excludes occupied auditorium`() {
        val a101 = auditorium(oid = 1L, name = "А-101")
        val a102 = auditorium(oid = 2L, name = "А-102")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(a101, a102),
            buildingSlots = listOf(
                slot(auditorium = "А-101", auditoriumOid = 1L, start = LocalTime(11, 10), end = LocalTime(12, 45)),
            ),
            targetStart = LocalTime(11, 10),
            targetEnd = LocalTime(12, 45),
        )

        assertEquals(listOf("А-102"), result.map { it.auditorium.name })
    }

    @Test
    fun `partial and enclosing overlaps exclude occupied auditoriums`() {
        val left = auditorium(oid = 1L, name = "А-1")
        val right = auditorium(oid = 2L, name = "А-2")
        val enclosing = auditorium(oid = 3L, name = "А-3")
        val free = auditorium(oid = 4L, name = "А-4")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(left, right, enclosing, free),
            buildingSlots = listOf(
                slot(auditorium = "А-1", auditoriumOid = 1L, start = LocalTime(10, 0), end = LocalTime(11, 11)),
                slot(auditorium = "А-2", auditoriumOid = 2L, start = LocalTime(12, 44), end = LocalTime(14, 0)),
                slot(auditorium = "А-3", auditoriumOid = 3L, start = LocalTime(9, 20), end = LocalTime(15, 20)),
            ),
            targetStart = LocalTime(11, 10),
            targetEnd = LocalTime(12, 45),
        )

        assertEquals(listOf("А-4"), result.map { it.auditorium.name })
    }

    @Test
    fun `touching boundaries do not overlap`() {
        val a101 = auditorium(oid = 1L, name = "А-101")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(a101),
            buildingSlots = listOf(
                slot(auditorium = "А-101", auditoriumOid = 1L, start = LocalTime(9, 20), end = LocalTime(11, 10)),
                slot(auditorium = "А-101", auditoriumOid = 1L, start = LocalTime(12, 45), end = LocalTime(14, 15)),
            ),
            targetStart = LocalTime(11, 10),
            targetEnd = LocalTime(12, 45),
        )

        assertEquals(1, result.size)
        assertEquals(LocalTime(12, 45), result.single().freeUntil)
        assertEquals(2, result.single().occupiedSlotsCount)
    }

    @Test
    fun `matches by oid when present and does not fall back to name on oid mismatch`() {
        val a101 = auditorium(oid = 101L, name = "А-101", number = "101")
        val a102 = auditorium(oid = 102L, name = "А-102", number = "102")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(a101, a102),
            buildingSlots = listOf(
                // Matches a101 by OID even though auditorium text differs
                slot(auditorium = "OTHER-NAME", auditoriumOid = 101L, start = LocalTime(9, 20), end = LocalTime(10, 55)),
                // Different non-null OID must NOT match a102 by name
                slot(auditorium = "А-102", auditoriumOid = 999L, start = LocalTime(9, 20), end = LocalTime(10, 55)),
            ),
            targetStart = LocalTime(9, 20),
            targetEnd = LocalTime(10, 55),
        )

        assertEquals(listOf("А-102"), result.map { it.auditorium.name })
        assertEquals(0, result.single().occupiedSlotsCount)
    }

    @Test
    fun `falls back to trimmed case insensitive name and number matching when oid is null`() {
        val byName = auditorium(oid = 1L, name = "А-101", number = "101")
        val byNumber = auditorium(oid = 2L, name = "Корпус А комната 202", number = "202")
        val free = auditorium(oid = 3L, name = "А-303", number = "303")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(byName, byNumber, free),
            buildingSlots = listOf(
                slot(auditorium = "  а-101  ", auditoriumOid = null, start = LocalTime(11, 10), end = LocalTime(12, 45)),
                slot(auditorium = " 202 ", auditoriumOid = null, start = LocalTime(11, 10), end = LocalTime(12, 45)),
                slot(auditorium = "   ", auditoriumOid = null, start = LocalTime(11, 10), end = LocalTime(12, 45)),
            ),
            targetStart = LocalTime(11, 10),
            targetEnd = LocalTime(12, 45),
        )

        assertEquals(listOf("А-303"), result.map { it.auditorium.name })
    }

    @Test
    fun `combines oid slot and null oid fallback slot for same auditorium`() {
        val a101 = auditorium(oid = 101L, name = "А-101", number = "А-101")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(a101),
            buildingSlots = listOf(
                slot(auditorium = "А-101", auditoriumOid = 101L, start = LocalTime(9, 20), end = LocalTime(10, 55)),
                slot(auditorium = "а-101", auditoriumOid = null, start = LocalTime(15, 35), end = LocalTime(17, 10)),
            ),
            targetStart = LocalTime(11, 10),
            targetEnd = LocalTime(12, 45),
        )

        assertEquals(1, result.size)
        assertEquals(LocalTime(15, 35), result.single().freeUntil)
        assertEquals(2, result.single().occupiedSlotsCount)
    }

    @Test
    fun `freeUntil picks earliest future slot start or null when only past slots exist`() {
        val onlyPast = auditorium(oid = 1L, name = "А-1")
        val hasMultipleFuture = auditorium(oid = 2L, name = "А-2")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(onlyPast, hasMultipleFuture),
            buildingSlots = listOf(
                slot(auditorium = "А-1", auditoriumOid = 1L, start = LocalTime(9, 20), end = LocalTime(10, 55)),
                slot(auditorium = "А-2", auditoriumOid = 2L, start = LocalTime(17, 20), end = LocalTime(18, 50)),
                slot(auditorium = "А-2", auditoriumOid = 2L, start = LocalTime(13, 45), end = LocalTime(15, 20)),
            ),
            targetStart = LocalTime(11, 10),
            targetEnd = LocalTime(12, 45),
        )

        val byName = result.associateBy { it.auditorium.name }
        assertNull(byName.getValue("А-1").freeUntil)
        assertEquals(1, byName.getValue("А-1").occupiedSlotsCount)
        assertEquals(LocalTime(13, 45), byName.getValue("А-2").freeUntil)
        assertEquals(2, byName.getValue("А-2").occupiedSlotsCount)
    }

    @Test
    fun `sorts free all day first then later freeUntil then fewer occupied then natural name`() {
        val freeAllDayEmpty = auditorium(oid = 1L, name = "В-1")
        val freeAllDayOnePast = auditorium(oid = 2L, name = "А-1")
        val freeUntil1720Two = auditorium(oid = 3L, name = "Б-2")
        val freeUntil1720One = auditorium(oid = 4L, name = "Б-10")
        val freeUntil1720OneEarlier = auditorium(oid = 5L, name = "Б-2a")
        val freeUntil1345 = auditorium(oid = 6L, name = "А-2")

        val result = FreeAuditoriumsCalculator.findFree(
            auditoriums = listOf(
                freeUntil1345,
                freeUntil1720One,
                freeUntil1720Two,
                freeAllDayOnePast,
                freeUntil1720OneEarlier,
                freeAllDayEmpty,
            ),
            buildingSlots = listOf(
                slot(auditorium = "А-1", auditoriumOid = 2L, start = LocalTime(9, 20), end = LocalTime(10, 55)),
                slot(auditorium = "Б-2", auditoriumOid = 3L, start = LocalTime(9, 20), end = LocalTime(10, 55)),
                slot(auditorium = "Б-2", auditoriumOid = 3L, start = LocalTime(17, 20), end = LocalTime(18, 50)),
                slot(auditorium = "Б-10", auditoriumOid = 4L, start = LocalTime(17, 20), end = LocalTime(18, 50)),
                slot(auditorium = "Б-2a", auditoriumOid = 5L, start = LocalTime(17, 20), end = LocalTime(18, 50)),
                slot(auditorium = "А-2", auditoriumOid = 6L, start = LocalTime(13, 45), end = LocalTime(15, 20)),
            ),
            targetStart = LocalTime(11, 10),
            targetEnd = LocalTime(12, 45),
        )

        assertEquals(
            listOf("В-1", "А-1", "Б-2a", "Б-10", "Б-2", "А-2"),
            result.map { it.auditorium.name },
        )
    }

    @Test
    fun `inverted or empty target window returns empty list`() {
        val a101 = auditorium(oid = 1L, name = "А-101")

        assertEquals(
            emptyList(),
            FreeAuditoriumsCalculator.findFree(
                auditoriums = listOf(a101),
                buildingSlots = emptyList(),
                targetStart = LocalTime(12, 0),
                targetEnd = LocalTime(12, 0),
            ),
        )
        assertEquals(
            emptyList(),
            FreeAuditoriumsCalculator.findFree(
                auditoriums = listOf(a101),
                buildingSlots = emptyList(),
                targetStart = LocalTime(13, 0),
                targetEnd = LocalTime(12, 0),
            ),
        )
    }

    @Test
    fun `slotForTime covers morning midday breaks and evening boundaries`() {
        assertEquals(7, FreeAuditoriumsCalculator.STANDARD_SLOTS.size)

        // Morning before and during pair 1
        assertEquals(1, FreeAuditoriumsCalculator.slotForTime(LocalTime(7, 30)).lessonNumber)
        assertEquals(1, FreeAuditoriumsCalculator.slotForTime(LocalTime(9, 20)).lessonNumber)
        assertEquals(1, FreeAuditoriumsCalculator.slotForTime(LocalTime(10, 54)).lessonNumber)

        // Exact end of pair 1 advances to pair 2
        assertEquals(2, FreeAuditoriumsCalculator.slotForTime(LocalTime(10, 55)).lessonNumber)
        assertEquals(2, FreeAuditoriumsCalculator.slotForTime(LocalTime(11, 5)).lessonNumber)

        // Lunch break and midday pair 3
        assertEquals(3, FreeAuditoriumsCalculator.slotForTime(LocalTime(13, 15)).lessonNumber)
        assertEquals(3, FreeAuditoriumsCalculator.slotForTime(LocalTime(14, 0)).lessonNumber)

        // Pair 4 and evening pairs 5..7
        assertEquals(4, FreeAuditoriumsCalculator.slotForTime(LocalTime(16, 0)).lessonNumber)
        assertEquals(5, FreeAuditoriumsCalculator.slotForTime(LocalTime(17, 25)).lessonNumber)
        assertEquals(6, FreeAuditoriumsCalculator.slotForTime(LocalTime(19, 0)).lessonNumber)
        assertEquals(7, FreeAuditoriumsCalculator.slotForTime(LocalTime(21, 0)).lessonNumber)

        // At and after last slot end stays on pair 7
        assertEquals(7, FreeAuditoriumsCalculator.slotForTime(LocalTime(21, 55)).lessonNumber)
        assertEquals(7, FreeAuditoriumsCalculator.slotForTime(LocalTime(23, 30)).lessonNumber)
    }
}
