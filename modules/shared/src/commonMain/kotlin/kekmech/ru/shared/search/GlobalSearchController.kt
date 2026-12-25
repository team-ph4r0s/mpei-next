package kekmech.ru.shared.search

import kekmech.ru.feature_map_shared.MapMarker
import kekmech.ru.feature_map_shared.MapMarkersRepository
import kekmech.ru.feature_map_shared.filterMarkers
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.ScheduleNotFoundException
import kekmech.ru.feature_schedule_shared.ScheduleService
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

public enum class SearchCategory {
    ALL,
    GROUPS,
    TEACHERS,
    CAMPUS,
    NOTES,
}

public data class GlobalSearchUiState(
    val query: String = "",
    val category: SearchCategory = SearchCategory.ALL,
    val loading: Boolean = false,
    val error: String? = null,
    val groups: List<SearchResult> = emptyList(),
    val teachers: List<SearchResult> = emptyList(),
    val campus: List<MapMarker> = emptyList(),
    val notes: List<Note> = emptyList(),
)

/**
 * Coordinates global search across MPEI schedules (debounced remote search),
 * campus map markers (cached + single load), and local class notes.
 */
public class GlobalSearchController(
    private val scheduleService: ScheduleService,
    private val markers: MapMarkersRepository,
    private val notes: NotesController,
    private val scope: CoroutineScope,
    initialQuery: String = "",
) {

    private var allMarkers: List<MapMarker> = markers.cached().orEmpty()
    private var markersAttempted: Boolean = false
    private var markersLoaded: Boolean = false
    private var markersJob: Job? = null
    private var searchJob: Job? = null
    private var lastSearchedQuery: String? = null

    private val mutableState = MutableStateFlow(
        GlobalSearchUiState(
            query = initialQuery,
            campus = filterMarkers(allMarkers, type = null, query = initialQuery.trim()),
            notes = searchNotes(initialQuery.trim()),
        ),
    )

    public val state: StateFlow<GlobalSearchUiState> = mutableState.asStateFlow()

    public fun start() {
        if (allMarkers.isEmpty()) {
            allMarkers = markers.cached().orEmpty()
        }
        val trimmed = mutableState.value.query.trim()
        mutableState.update { current ->
            current.copy(
                campus = filterMarkers(allMarkers, type = null, query = trimmed),
                notes = searchNotes(trimmed),
            )
        }
        loadMarkersIfNeeded(force = false)
        if (trimmed.length >= MIN_QUERY_LENGTH && lastSearchedQuery != trimmed && searchJob?.isActive != true) {
            mutableState.update { it.copy(loading = true, error = null) }
            launchSearch(trimmed = trimmed, debounce = false)
        }
    }

    public fun onQueryChange(query: String) {
        searchJob?.cancel()
        val trimmed = query.trim()
        val campusMatches = filterMarkers(allMarkers, type = null, query = trimmed)
        val noteMatches = searchNotes(trimmed)

        if (trimmed.length < MIN_QUERY_LENGTH) {
            lastSearchedQuery = null
            mutableState.update { current ->
                current.copy(
                    query = query,
                    loading = false,
                    error = null,
                    groups = emptyList(),
                    teachers = emptyList(),
                    campus = campusMatches,
                    notes = noteMatches,
                )
            }
            return
        }

        lastSearchedQuery = null
        mutableState.update { current ->
            current.copy(
                query = query,
                loading = true,
                error = null,
                groups = emptyList(),
                teachers = emptyList(),
                campus = campusMatches,
                notes = noteMatches,
            )
        }
        launchSearch(trimmed = trimmed, debounce = true)
    }

    public fun onCategoryChange(category: SearchCategory) {
        mutableState.update { current -> current.copy(category = category) }
    }

    public fun retry() {
        loadMarkersIfNeeded(force = true)
        val trimmed = mutableState.value.query.trim()
        val campusMatches = filterMarkers(allMarkers, type = null, query = trimmed)
        val noteMatches = searchNotes(trimmed)
        if (trimmed.length >= MIN_QUERY_LENGTH) {
            lastSearchedQuery = null
            mutableState.update { current ->
                current.copy(
                    loading = true,
                    error = null,
                    campus = campusMatches,
                    notes = noteMatches,
                )
            }
            launchSearch(trimmed = trimmed, debounce = false)
        } else {
            mutableState.update { current ->
                current.copy(
                    error = null,
                    campus = campusMatches,
                    notes = noteMatches,
                )
            }
        }
    }

    private fun loadMarkersIfNeeded(force: Boolean) {
        if (markersLoaded || markersJob?.isActive == true) return
        if (!force && markersAttempted) return
        markersAttempted = true
        markersJob = scope.launch {
            try {
                val loaded = markers.load()
                allMarkers = loaded.markers
                markersLoaded = !loaded.fromCache
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                val cached = markers.cached()
                if (cached != null) {
                    allMarkers = cached
                }
            }
            mutableState.update { current ->
                current.copy(
                    campus = filterMarkers(allMarkers, type = null, query = current.query.trim()),
                )
            }
        }
    }

    private fun launchSearch(trimmed: String, debounce: Boolean) {
        searchJob?.cancel()
        searchJob = scope.launch {
            if (debounce) {
                delay(SEARCH_DEBOUNCE_MILLIS)
            }
            try {
                val results = scheduleService.search(trimmed, type = null)
                val groups = results.filter { it.type == ScheduleType.GROUP }
                val teachers = results.filter { it.type == ScheduleType.PERSON }
                lastSearchedQuery = trimmed
                mutableState.update { current ->
                    if (current.query.trim() == trimmed) {
                        current.copy(
                            loading = false,
                            error = null,
                            groups = groups,
                            teachers = teachers,
                            campus = filterMarkers(allMarkers, type = null, query = trimmed),
                            notes = searchNotes(trimmed),
                        )
                    } else {
                        current
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
                lastSearchedQuery = null
                mutableState.update { current ->
                    if (current.query.trim() == trimmed) {
                        current.copy(
                            loading = false,
                            error = describeError(e),
                            groups = emptyList(),
                            teachers = emptyList(),
                            campus = filterMarkers(allMarkers, type = null, query = trimmed),
                            notes = searchNotes(trimmed),
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    private fun searchNotes(trimmed: String): List<Note> =
        if (trimmed.isEmpty()) emptyList() else notes.search(trimmed)

    private fun describeError(error: Exception): String = when (error) {
        is ScheduleNotFoundException -> "Расписание не найдено"
        else -> "Не удалось загрузить данные. Проверьте подключение к интернету"
    }

    private companion object {
        const val MIN_QUERY_LENGTH = 2
        const val SEARCH_DEBOUNCE_MILLIS = 250L
    }
}
