package kekmech.ru.feature_schedule_shared

import kotlinx.datetime.LocalTime

/** A named time window representing a standard or custom lesson slot. */
public data class TimeSlot(
    val label: String,
    val lessonNumber: Int?,
    val start: LocalTime,
    val end: LocalTime,
)

/** An auditorium that is free during a requested time window, with occupancy context for the day. */
public data class FreeAuditoriumResult(
    val auditorium: Auditorium,
    val freeUntil: LocalTime?,
    val occupiedSlotsCount: Int,
)

/** An auditorium that is occupied during a requested time window, with active class details. */
public data class OccupiedAuditoriumResult(
    val auditorium: Auditorium,
    val activeSlots: List<BuildingClassSlot>,
    val freeAfter: LocalTime?,
    val occupiedSlotsCount: Int,
)

/** Pure calculation helpers for finding free MPEI auditoriums for a given day and time window. */
public object FreeAuditoriumsCalculator {

    public val STANDARD_SLOTS: List<TimeSlot> = listOf(
        TimeSlot(label = "1 пара", lessonNumber = 1, start = LocalTime(9, 20), end = LocalTime(10, 55)),
        TimeSlot(label = "2 пара", lessonNumber = 2, start = LocalTime(11, 10), end = LocalTime(12, 45)),
        TimeSlot(label = "3 пара", lessonNumber = 3, start = LocalTime(13, 45), end = LocalTime(15, 20)),
        TimeSlot(label = "4 пара", lessonNumber = 4, start = LocalTime(15, 35), end = LocalTime(17, 10)),
        TimeSlot(label = "5 пара", lessonNumber = 5, start = LocalTime(17, 20), end = LocalTime(18, 50)),
        TimeSlot(label = "6 пара", lessonNumber = 6, start = LocalTime(18, 55), end = LocalTime(20, 20)),
        TimeSlot(label = "7 пара", lessonNumber = 7, start = LocalTime(20, 25), end = LocalTime(21, 55)),
    )

    /**
     * Returns the current or next upcoming standard MPEI slot for [now].
     * Before the first pair returns pair 1; at or after the end of the last pair returns pair 7.
     */
    public fun slotForTime(now: LocalTime): TimeSlot =
        STANDARD_SLOTS.firstOrNull { now < it.end } ?: STANDARD_SLOTS.last()

    /**
     * Finds all [auditoriums] free during `[targetStart, targetEnd)` given the day's [buildingSlots].
     *
     * Matching uses [BuildingClassSlot.auditoriumOid] when present, falling back to trimmed
     * case-insensitive matching against [Auditorium.name] or [Auditorium.number] when `auditoriumOid` is null.
     * Results are ordered by: free all day (`freeUntil == null`) first, then later `freeUntil` descending,
     * then fewer `occupiedSlotsCount`, then natural name/number order.
     */
    public fun findFree(
        auditoriums: List<Auditorium>,
        buildingSlots: List<BuildingClassSlot>,
        targetStart: LocalTime,
        targetEnd: LocalTime,
    ): List<FreeAuditoriumResult> {
        if (auditoriums.isEmpty() || targetEnd <= targetStart) return emptyList()

        val index = indexSlots(buildingSlots)

        return auditoriums
            .mapNotNull { auditorium ->
                val auditoriumSlots = slotsForAuditorium(auditorium, index)
                val isOccupied = auditoriumSlots.any { it.start < targetEnd && it.end > targetStart }
                if (isOccupied) return@mapNotNull null

                val freeUntil = auditoriumSlots
                    .filter { it.start >= targetEnd }
                    .minOfOrNull { it.start }

                FreeAuditoriumResult(
                    auditorium = auditorium,
                    freeUntil = freeUntil,
                    occupiedSlotsCount = auditoriumSlots.size,
                )
            }
            .sortedWith(RESULT_COMPARATOR)
    }

    /**
     * Finds all [auditoriums] occupied during `[targetStart, targetEnd)` given the day's [buildingSlots].
     *
     * Matching uses [BuildingClassSlot.auditoriumOid] when present, falling back to trimmed
     * case-insensitive matching against [Auditorium.name] or [Auditorium.number] when `auditoriumOid` is null.
     * Active slots are sorted by start time, discipline, and groups. [OccupiedAuditoriumResult.freeAfter]
     * extends across back-to-back or overlapping busy slots. Results are sorted naturally by name and number.
     */
    public fun findOccupied(
        auditoriums: List<Auditorium>,
        buildingSlots: List<BuildingClassSlot>,
        targetStart: LocalTime,
        targetEnd: LocalTime,
    ): List<OccupiedAuditoriumResult> {
        if (auditoriums.isEmpty() || targetEnd <= targetStart) return emptyList()

        val index = indexSlots(buildingSlots)

        return auditoriums
            .mapNotNull { auditorium ->
                val auditoriumSlots = slotsForAuditorium(auditorium, index)
                val activeSlots = auditoriumSlots
                    .filter { it.start < targetEnd && it.end > targetStart }
                    .sortedWith(ACTIVE_SLOT_COMPARATOR)
                if (activeSlots.isEmpty()) return@mapNotNull null

                OccupiedAuditoriumResult(
                    auditorium = auditorium,
                    activeSlots = activeSlots,
                    freeAfter = computeFreeAfter(auditoriumSlots, activeSlots),
                    occupiedSlotsCount = auditoriumSlots.size,
                )
            }
            .sortedWith(OCCUPIED_RESULT_COMPARATOR)
    }

    private class SlotIndex(
        val byOid: Map<Long, List<BuildingClassSlot>>,
        val byName: Map<String, List<BuildingClassSlot>>,
    )

    private fun indexSlots(buildingSlots: List<BuildingClassSlot>): SlotIndex {
        val byOid = mutableMapOf<Long, MutableList<BuildingClassSlot>>()
        val byName = mutableMapOf<String, MutableList<BuildingClassSlot>>()
        for (slot in buildingSlots) {
            val oid = slot.auditoriumOid
            if (oid != null) {
                byOid.getOrPut(oid) { mutableListOf() }.add(slot)
            } else {
                val key = slot.auditorium.trim().lowercase()
                if (key.isNotEmpty()) {
                    byName.getOrPut(key) { mutableListOf() }.add(slot)
                }
            }
        }
        return SlotIndex(byOid = byOid, byName = byName)
    }

    private fun slotsForAuditorium(
        auditorium: Auditorium,
        index: SlotIndex,
    ): List<BuildingClassSlot> {
        val byOid = index.byOid[auditorium.oid].orEmpty()
        val nameKey = auditorium.name.trim().lowercase()
        val numberKey = auditorium.number.trim().lowercase()
        val byName = when {
            nameKey.isNotEmpty() && numberKey.isNotEmpty() && nameKey != numberKey ->
                index.byName[nameKey].orEmpty() + index.byName[numberKey].orEmpty()
            nameKey.isNotEmpty() -> index.byName[nameKey].orEmpty()
            numberKey.isNotEmpty() -> index.byName[numberKey].orEmpty()
            else -> emptyList()
        }
        return if (byOid.isEmpty()) byName else if (byName.isEmpty()) byOid else byOid + byName
    }

    private fun computeFreeAfter(
        auditoriumSlots: List<BuildingClassSlot>,
        activeSlots: List<BuildingClassSlot>,
    ): LocalTime? {
        var chainEnd = activeSlots.maxOfOrNull { it.end } ?: return null
        for (slot in auditoriumSlots.sortedBy { it.start }) {
            if (slot.start > chainEnd) break
            if (slot.end > chainEnd) chainEnd = slot.end
        }
        return chainEnd
    }

    private val ACTIVE_SLOT_COMPARATOR = compareBy<BuildingClassSlot>(
        { it.start },
        { it.discipline.lowercase() },
        { it.groups.lowercase() },
    )

    private val OCCUPIED_RESULT_COMPARATOR = Comparator<OccupiedAuditoriumResult> { a, b ->
        val nameOrder = compareNatural(a.auditorium.name, b.auditorium.name)
        if (nameOrder != 0) nameOrder else compareNatural(a.auditorium.number, b.auditorium.number)
    }

    private val RESULT_COMPARATOR = Comparator<FreeAuditoriumResult> { a, b ->
        val freeUntilOrder = compareFreeUntilDesc(a.freeUntil, b.freeUntil)
        if (freeUntilOrder != 0) return@Comparator freeUntilOrder
        val occupiedOrder = a.occupiedSlotsCount.compareTo(b.occupiedSlotsCount)
        if (occupiedOrder != 0) return@Comparator occupiedOrder
        val nameOrder = compareNatural(a.auditorium.name, b.auditorium.name)
        if (nameOrder != 0) return@Comparator nameOrder
        compareNatural(a.auditorium.number, b.auditorium.number)
    }

    private fun compareFreeUntilDesc(a: LocalTime?, b: LocalTime?): Int = when {
        a == b -> 0
        a == null -> -1
        b == null -> 1
        else -> b.compareTo(a)
    }

    private fun compareNatural(first: String, second: String): Int {
        var i = 0
        var j = 0
        while (i < first.length && j < second.length) {
            val c1 = first[i]
            val c2 = second[j]
            if (c1.isDigit() && c2.isDigit()) {
                val end1 = skipDigits(first, i)
                val end2 = skipDigits(second, j)
                val numOrder = compareNumericSlices(first, i, end1, second, j, end2)
                if (numOrder != 0) return numOrder
                i = end1
                j = end2
            } else {
                val charOrder = c1.lowercaseChar().compareTo(c2.lowercaseChar())
                if (charOrder != 0) return charOrder
                i++
                j++
            }
        }
        return first.length.compareTo(second.length)
    }

    private fun skipDigits(text: String, start: Int): Int {
        var index = start
        while (index < text.length && text[index].isDigit()) index++
        return index
    }

    private fun compareNumericSlices(
        first: String,
        start1: Int,
        end1: Int,
        second: String,
        start2: Int,
        end2: Int,
    ): Int {
        var s1 = start1
        var s2 = start2
        while (s1 < end1 - 1 && first[s1] == '0') s1++
        while (s2 < end2 - 1 && second[s2] == '0') s2++
        val len1 = end1 - s1
        val len2 = end2 - s2
        if (len1 != len2) return len1.compareTo(len2)
        for (offset in 0 until len1) {
            val diff = first[s1 + offset].compareTo(second[s2 + offset])
            if (diff != 0) return diff
        }
        return 0
    }
}
