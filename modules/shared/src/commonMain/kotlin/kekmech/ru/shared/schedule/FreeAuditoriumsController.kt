@file:OptIn(ExperimentalTime::class)

package kekmech.ru.shared.schedule

import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.ext_datetime.moscowTime
import kekmech.ru.feature_schedule_shared.Auditorium
import kekmech.ru.feature_schedule_shared.Building
import kekmech.ru.feature_schedule_shared.BuildingClassSlot
import kekmech.ru.feature_schedule_shared.CampusDirectoryService
import kekmech.ru.feature_schedule_shared.FreeAuditoriumResult
import kekmech.ru.feature_schedule_shared.FreeAuditoriumsCalculator
import kekmech.ru.feature_schedule_shared.OccupiedAuditoriumResult
import kekmech.ru.feature_schedule_shared.ScheduleService
import kekmech.ru.feature_schedule_shared.TimeSlot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.concurrent.Volatile
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

public enum class AuditoriumOccupancyFilter {
    FREE,
    OCCUPIED,
    ALL,
}

public data class FreeAuditoriumsUiState(
    val buildings: List<Building> = emptyList(),
    val selectedBuilding: Building? = null,
    val selectedDate: LocalDate,
    val selectedSlot: TimeSlot,
    val query: String = "",
    val requireComputer: Boolean = false,
    val requireMedia: Boolean = false,
    val loadingBuildings: Boolean = false,
    val loadingSlots: Boolean = false,
    val error: String? = null,
    val results: List<FreeAuditoriumResult> = emptyList(),
    val occupancyFilter: AuditoriumOccupancyFilter = AuditoriumOccupancyFilter.FREE,
    val occupiedResults: List<OccupiedAuditoriumResult> = emptyList(),
    val freeCount: Int = 0,
    val occupiedCount: Int = 0,
)

/**
 * Coordinates the Free Auditoriums finder state: loads campus buildings and auditoriums via
 * [directory], fetches day occupancy via [scheduleService] with an in-memory `(buildingOid, date)`
 * cache, and recomputes filtered free and occupied auditoriums immediately on slot, query, or
 * equipment changes.
 */
public class FreeAuditoriumsController(
    private val directory: CampusDirectoryService,
    private val scheduleService: ScheduleService,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.System,
    private val initialBuildingOid: Long? = null,
) {

    private data class SlotCacheKey(
        val buildingOid: Long,
        val date: LocalDate,
    )

    private data class ComputedResults(
        val free: List<FreeAuditoriumResult> = emptyList(),
        val occupied: List<OccupiedAuditoriumResult> = emptyList(),
    )

    @Volatile
    private var allAuditoriums: List<Auditorium> = emptyList()

    @Volatile
    private var slotsCache: Map<SlotCacheKey, List<BuildingClassSlot>> = emptyMap()

    private var buildingsLoaded: Boolean = false
    private var buildingsJob: Job? = null
    private var slotsJob: Job? = null

    private val mutableState = MutableStateFlow(
        FreeAuditoriumsUiState(
            selectedDate = moscowDate(clock),
            selectedSlot = FreeAuditoriumsCalculator.slotForTime(moscowTime(clock)),
        ),
    )

    public val state: StateFlow<FreeAuditoriumsUiState> = mutableState.asStateFlow()

    public fun start() {
        if (buildingsLoaded) {
            val current = mutableState.value
            val building = current.selectedBuilding ?: return
            val cached = slotsCache[SlotCacheKey(building.oid, current.selectedDate)]
            if (cached != null) {
                recomputeResults()
            } else if (slotsJob?.isActive != true) {
                mutableState.update { it.copy(loadingSlots = true, error = null) }
                launchLoadSlots(building, current.selectedDate)
            }
            return
        }
        if (buildingsJob?.isActive == true) return
        launchLoadDirectory(forceRefresh = false)
    }

    public fun selectBuilding(building: Building) {
        val current = mutableState.value
        val key = SlotCacheKey(building.oid, current.selectedDate)
        val cached = slotsCache[key]
        if (current.selectedBuilding?.oid == building.oid &&
            (cached != null || slotsJob?.isActive == true)
        ) {
            return
        }
        slotsJob?.cancel()
        if (cached != null) {
            mutableState.update { state ->
                val next = state.copy(
                    selectedBuilding = building,
                    loadingSlots = false,
                    error = null,
                )
                next.applyResults(computeResults(next))
            }
        } else {
            mutableState.update { state ->
                state.copy(
                    selectedBuilding = building,
                    loadingSlots = true,
                    error = null,
                ).applyResults(ComputedResults())
            }
            launchLoadSlots(building, current.selectedDate)
        }
    }

    public fun selectDate(date: LocalDate) {
        val current = mutableState.value
        if (current.selectedDate == date) return
        slotsJob?.cancel()
        val building = current.selectedBuilding
        if (building == null) {
            mutableState.update { state ->
                state.copy(
                    selectedDate = date,
                    loadingSlots = false,
                    error = null,
                ).applyResults(ComputedResults())
            }
            return
        }
        val cached = slotsCache[SlotCacheKey(building.oid, date)]
        if (cached != null) {
            mutableState.update { state ->
                val next = state.copy(
                    selectedDate = date,
                    loadingSlots = false,
                    error = null,
                )
                next.applyResults(computeResults(next))
            }
        } else {
            mutableState.update { state ->
                state.copy(
                    selectedDate = date,
                    loadingSlots = true,
                    error = null,
                ).applyResults(ComputedResults())
            }
            launchLoadSlots(building, date)
        }
    }

    public fun selectSlot(slot: TimeSlot) {
        mutableState.update { current ->
            if (current.selectedSlot == slot) return@update current
            val next = current.copy(selectedSlot = slot)
            next.applyResults(computeResults(next))
        }
    }

    public fun onQueryChange(query: String) {
        mutableState.update { current ->
            if (current.query == query) return@update current
            val next = current.copy(query = query)
            next.applyResults(computeResults(next))
        }
    }

    public fun toggleComputerFilter() {
        mutableState.update { current ->
            val next = current.copy(requireComputer = !current.requireComputer)
            next.applyResults(computeResults(next))
        }
    }

    public fun toggleMediaFilter() {
        mutableState.update { current ->
            val next = current.copy(requireMedia = !current.requireMedia)
            next.applyResults(computeResults(next))
        }
    }

    public fun selectOccupancyFilter(filter: AuditoriumOccupancyFilter) {
        mutableState.update { current ->
            if (current.occupancyFilter == filter) return@update current
            current.copy(occupancyFilter = filter)
        }
    }

    public fun retry() {
        val current = mutableState.value
        if (!buildingsLoaded || current.buildings.isEmpty() || allAuditoriums.isEmpty()) {
            launchLoadDirectory(forceRefresh = true)
            return
        }
        val building = current.selectedBuilding
        if (building == null) {
            mutableState.update { it.copy(error = null) }
            return
        }
        slotsJob?.cancel()
        mutableState.update { it.copy(loadingSlots = true, error = null) }
        launchLoadSlots(building, current.selectedDate)
    }

    private fun launchLoadDirectory(forceRefresh: Boolean) {
        buildingsJob?.cancel()
        mutableState.update { it.copy(loadingBuildings = true, error = null) }
        buildingsJob = scope.launch {
            try {
                val loadedBuildings = sortBuildings(directory.buildings(forceRefresh = forceRefresh))
                val loadedAuditoriums = directory.auditoriums(forceRefresh = forceRefresh)
                allAuditoriums = loadedAuditoriums
                buildingsLoaded = true

                var buildingToFetch: Building? = null
                var dateToFetch: LocalDate? = null
                mutableState.update { current ->
                    buildingToFetch = null
                    dateToFetch = null
                    val resolvedBuilding = current.selectedBuilding?.let { selected ->
                        loadedBuildings.firstOrNull { it.oid == selected.oid } ?: selected
                    } ?: resolveDefaultBuilding(loadedBuildings)

                    val hasCachedSlots = resolvedBuilding != null &&
                        slotsCache.containsKey(SlotCacheKey(resolvedBuilding.oid, current.selectedDate))
                    val shouldFetchSlots = resolvedBuilding != null &&
                        !hasCachedSlots &&
                        slotsJob?.isActive != true

                    if (shouldFetchSlots) {
                        buildingToFetch = resolvedBuilding
                        dateToFetch = current.selectedDate
                    }

                    val next = current.copy(
                        buildings = loadedBuildings,
                        selectedBuilding = resolvedBuilding,
                        loadingBuildings = false,
                        loadingSlots = if (shouldFetchSlots) true else current.loadingSlots,
                        error = null,
                    )
                    next.applyResults(computeResults(next))
                }

                val targetBuilding = buildingToFetch
                val targetDate = dateToFetch
                if (targetBuilding != null && targetDate != null) {
                    launchLoadSlots(targetBuilding, targetDate)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                val fallbackBuildings = sortBuildings(directory.cachedBuildings())
                val fallbackAuditoriums = directory.cachedAuditoriums()
                if (fallbackAuditoriums.isNotEmpty() && allAuditoriums.isEmpty()) {
                    allAuditoriums = fallbackAuditoriums
                }
                mutableState.update { current ->
                    val nextBuildings = if (fallbackBuildings.isNotEmpty() && current.buildings.isEmpty()) {
                        fallbackBuildings
                    } else {
                        current.buildings
                    }
                    val nextSelected = current.selectedBuilding
                        ?: resolveDefaultBuilding(nextBuildings)
                    val next = current.copy(
                        buildings = nextBuildings,
                        selectedBuilding = nextSelected,
                        loadingBuildings = false,
                        error = describeError(e),
                    )
                    next.applyResults(computeResults(next))
                }
            }
        }
    }

    private fun launchLoadSlots(building: Building, date: LocalDate) {
        val key = SlotCacheKey(building.oid, date)
        slotsJob?.cancel()
        slotsJob = scope.launch {
            try {
                val fetchedSlots = scheduleService.getBuildingDay(building.oid, date)
                slotsCache = slotsCache + (key to fetchedSlots)
                mutableState.update { current ->
                    if (current.selectedBuilding?.oid == building.oid && current.selectedDate == date) {
                        val next = current.copy(loadingSlots = false, error = null)
                        next.applyResults(computeResults(next))
                    } else {
                        current
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                mutableState.update { current ->
                    if (current.selectedBuilding?.oid == building.oid && current.selectedDate == date) {
                        current.copy(
                            loadingSlots = false,
                            error = describeError(e),
                        ).applyResults(ComputedResults())
                    } else {
                        current
                    }
                }
            }
        }
    }

    private fun recomputeResults() {
        mutableState.update { current -> current.applyResults(computeResults(current)) }
    }

    private fun FreeAuditoriumsUiState.applyResults(computed: ComputedResults): FreeAuditoriumsUiState = copy(
        results = computed.free,
        occupiedResults = computed.occupied,
        freeCount = computed.free.size,
        occupiedCount = computed.occupied.size,
    )

    private fun computeResults(current: FreeAuditoriumsUiState): ComputedResults {
        val building = current.selectedBuilding ?: return ComputedResults()
        val slots = slotsCache[SlotCacheKey(building.oid, current.selectedDate)] ?: return ComputedResults()
        val trimmedQuery = current.query.trim()
        val baseAuditoriums = allAuditoriums.filter { auditorium ->
            auditorium.buildingOid == building.oid &&
                (!current.requireComputer || auditorium.hasComputer) &&
                (!current.requireMedia || auditorium.hasMedia)
        }
        val freeAuditoriums = if (trimmedQuery.isEmpty()) {
            baseAuditoriums
        } else {
            baseAuditoriums.filter { matchesAuditoriumQuery(it, trimmedQuery) }
        }
        val freeResults = FreeAuditoriumsCalculator.findFree(
            auditoriums = freeAuditoriums,
            buildingSlots = slots,
            targetStart = current.selectedSlot.start,
            targetEnd = current.selectedSlot.end,
        )
        val occupiedRaw = FreeAuditoriumsCalculator.findOccupied(
            auditoriums = baseAuditoriums,
            buildingSlots = slots,
            targetStart = current.selectedSlot.start,
            targetEnd = current.selectedSlot.end,
        )
        val occupiedResults = if (trimmedQuery.isEmpty()) {
            occupiedRaw
        } else {
            occupiedRaw.filter { result ->
                matchesAuditoriumQuery(result.auditorium, trimmedQuery) ||
                    result.activeSlots.any { matchesSlotQuery(it, trimmedQuery) }
            }
        }
        return ComputedResults(free = freeResults, occupied = occupiedResults)
    }

    private fun resolveDefaultBuilding(buildings: List<Building>): Building? =
        initialBuildingOid?.let { targetOid ->
            buildings.firstOrNull { it.oid == targetOid }
        } ?: buildings.firstOrNull()

    private fun sortBuildings(buildings: List<Building>): List<Building> =
        buildings.sortedWith(
            compareBy<Building> { mainBuildingRank(it) }
                .thenBy { buildingSortLabel(it).lowercase() }
                .thenBy { it.name.lowercase() }
                .thenBy { it.abbr.lowercase() }
                .thenBy { it.oid },
        )

    private fun buildingSortLabel(building: Building): String =
        building.abbr.ifBlank { building.name }.trim()

    private fun mainBuildingRank(building: Building): Int {
        val raw = buildingSortLabel(building)
        if (raw.isEmpty()) return Int.MAX_VALUE
        val candidate = normalizeBuildingCode(raw)
        val exactIndex = MAIN_BUILDING_ORDER.indexOf(candidate)
        if (exactIndex >= 0) return exactIndex
        val prefixIndex = MAIN_BUILDING_ORDER.indexOfFirst { code ->
            matchesMainBuildingPrefix(candidate, code)
        }
        return if (prefixIndex >= 0) prefixIndex else Int.MAX_VALUE
    }

    private fun normalizeBuildingCode(label: String): String {
        val upper = label.trim().uppercase()
        val stripped = BUILDING_PREFIXES.firstOrNull { upper.startsWith(it) }
            ?.let { upper.removePrefix(it).trim() }
            ?: upper
        return if (stripped.length == SHORT_DOTTED_CODE_LENGTH && stripped[1] == '.') {
            stripped.substring(0, 1)
        } else {
            stripped
        }
    }

    private fun matchesMainBuildingPrefix(candidate: String, code: String): Boolean {
        if (!candidate.startsWith(code) || candidate.length <= code.length) return false
        return candidate[code.length] in MAIN_BUILDING_DELIMITERS
    }

    private fun describeError(@Suppress("UNUSED_PARAMETER") error: Exception): String =
        ERROR_LOAD_FAILED

    private companion object {
        const val ERROR_LOAD_FAILED = "Не удалось загрузить данные. Проверьте подключение к интернету"
        const val SHORT_DOTTED_CODE_LENGTH = 2
        val MAIN_BUILDING_ORDER: List<String> = listOf(
            "А", "Б", "В", "Г", "Д", "Е", "Ж", "З", "И", "К", "Л", "М", "Н", "С", "Т", "Х", "Э",
        )
        val BUILDING_PREFIXES: List<String> = listOf(
            "УЧЕБНЫЙ КОРПУС ",
            "КОРПУС ",
            "КОРП. ",
            "КОРП ",
            "К. ",
        )
        val MAIN_BUILDING_DELIMITERS: Set<Char> = setOf(' ', '-', '\u2013', '\u2014', '/', '(')
    }
}

internal fun matchesAuditoriumQuery(auditorium: Auditorium, trimmedQuery: String): Boolean {
    if (trimmedQuery.isEmpty()) return true
    return auditorium.name.contains(trimmedQuery, ignoreCase = true) ||
        auditorium.number.contains(trimmedQuery, ignoreCase = true) ||
        auditorium.type.contains(trimmedQuery, ignoreCase = true)
}

internal fun matchesSlotQuery(slot: BuildingClassSlot, trimmedQuery: String): Boolean {
    if (trimmedQuery.isEmpty()) return true
    val directFields = listOf(slot.discipline, slot.lecturer, slot.groups, slot.rawType.orEmpty())
    return directFields.any { it.contains(trimmedQuery, ignoreCase = true) } ||
        slot.coLecturers.any { it.contains(trimmedQuery, ignoreCase = true) } ||
        slot.groupList.any { it.contains(trimmedQuery, ignoreCase = true) }
}

