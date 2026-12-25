package kekmech.ru.feature_schedule_shared

import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.ext_datetime.startOfWeek
import kekmech.ru.lib_mpei_api.MpeiScheduleApi
import kekmech.ru.lib_settings.KeyValueStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** There is no group or teacher with this name in the database of MPEI. */
public class ScheduleNotFoundException(name: String) : Exception("Schedule not found in MPEI database for name: $name")

/** A single scheduled class slot inside a building on a given day, decoupled from API DTOs. */
public data class BuildingClassSlot(
    val auditorium: String,
    val auditoriumOid: Long?,
    val start: LocalTime,
    val end: LocalTime,
    val discipline: String,
    val lessonNumber: Int?,
)

/**
 * Searches for the schedules and loads a week of one, through the official API of MPEI. The ids that the search has
 * found are remembered, so a week of a schedule is one request. It can be called from any thread.
 */
@OptIn(ExperimentalTime::class)
public class ScheduleService(
    private val api: MpeiScheduleApi,
    private val clock: Clock = Clock.System,
) {

    private val idCache = mutableMapOf<String, Long>()
    private val idCacheLock = Mutex()

    /** Creates a cached [CampusDirectoryService] sharing this service's API client. */
    public fun createDirectoryService(store: KeyValueStore): CampusDirectoryService =
        CampusDirectoryService(api = api, store = store)

    /** @param type `null` searches both the groups and the teachers. */
    public suspend fun search(query: String, type: ScheduleType? = null): List<SearchResult> {
        // the answer has the students of a group too (type "student"): they have no schedule of their own here
        val results = api.search(term = query, type = type?.pathName).filter { it.type in SEARCHABLE_TYPES }
        idCacheLock.withLock {
            for (result in results) {
                idCache[cacheKey(result.label)] = result.id
            }
        }
        return results.map(MpeiScheduleMapper::mapSearchResult)
    }

    /**
     * The week that is [weekOffset] weeks from the current one (0 is this week, 1 is the next) of the schedule that
     * is called [name].
     */
    public suspend fun getWeek(type: ScheduleType, name: String, weekOffset: Int = 0): Schedule {
        val id = idOf(type, name)
        val monday = moscowDate(clock).startOfWeek().plus(weekOffset, DateTimeUnit.WEEK)
        val classes = api.getWeek(type = type.pathName, id = id, monday = monday)
        return MpeiScheduleMapper.mapWeek(name = name, id = id, type = type, monday = monday, classesList = classes)
    }

    /**
     * Loads the week that is [weekOffset] weeks from the current one for the auditorium identified by
     * [auditoriumOid].
     */
    public suspend fun getAuditoriumWeek(auditoriumOid: Long, name: String, weekOffset: Int = 0): Schedule {
        val monday = moscowDate(clock).startOfWeek().plus(weekOffset, DateTimeUnit.WEEK)
        val classes = api.getAuditoriumWeek(auditoriumOid, monday)
        return MpeiScheduleMapper.mapWeek(
            name = name,
            id = auditoriumOid,
            type = ScheduleType.GROUP,
            monday = monday,
            classesList = classes,
        )
    }

    /** Loads all scheduled class slots in the building [buildingOid] on [date], ordered by start time. */
    public suspend fun getBuildingDay(buildingOid: Long, date: LocalDate): List<BuildingClassSlot> {
        val classesList = api.getBuildingDay(buildingOid, date)
        return classesList
            .mapNotNull { item ->
                val start = runCatching { LocalTime.parse(item.beginLesson) }.getOrNull() ?: return@mapNotNull null
                val end = runCatching { LocalTime.parse(item.endLesson) }.getOrNull() ?: return@mapNotNull null
                BuildingClassSlot(
                    auditorium = item.auditorium.orEmpty(),
                    auditoriumOid = item.auditoriumOid,
                    start = start,
                    end = end,
                    discipline = item.discipline,
                    lessonNumber = item.lessonNumberStart ?: MpeiScheduleMapper.lessonNumber(start).takeIf { it > 0 },
                )
            }
            .sortedWith(compareBy({ it.start }, { it.auditorium }))
    }

    private suspend fun idOf(type: ScheduleType, name: String): Long {
        val key = cacheKey(name)
        idCacheLock.withLock { idCache[key] }?.let { return it }
        val found = api.search(term = name, type = type.pathName)
        val match = found.firstOrNull { it.label.equals(name.trim(), ignoreCase = true) }
            ?: found.firstOrNull()
            ?: throw ScheduleNotFoundException(name)
        idCacheLock.withLock { idCache[key] = match.id }
        return match.id
    }

    private fun cacheKey(name: String): String = name.trim().lowercase()

    private companion object {
        val SEARCHABLE_TYPES = setOf("group", "person")
    }
}
