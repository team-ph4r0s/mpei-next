package kekmech.ru.feature_schedule_shared

import kekmech.ru.lib_mpei_api.MpeiScheduleApi
import kekmech.ru.lib_settings.KeyValueStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.concurrent.Volatile

/**
 * Provides cached access to MPEI campus directory data (buildings, auditoriums, faculties, and chairs).
 *
 * Each list is held in memory for fast repeat reads and persisted as JSON in [store] for offline fallback.
 * When a refresh fails without throwing [CancellationException], cached data is returned if available.
 */
public class CampusDirectoryService(
    private val api: MpeiScheduleApi,
    private val store: KeyValueStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    private val lock = Mutex()

    @Volatile
    private var buildingsCache: List<Building>? = null

    @Volatile
    private var auditoriumsCache: List<Auditorium>? = null

    @Volatile
    private var facultiesCache: List<Faculty>? = null

    @Volatile
    private var chairsCache: List<Chair>? = null

    public suspend fun buildings(forceRefresh: Boolean = false): List<Building> =
        load(
            key = KEY_BUILDINGS,
            serializer = buildingsSerializer,
            forceRefresh = forceRefresh,
            readMemory = { buildingsCache },
            writeMemory = { buildingsCache = it },
            fetch = { MpeiScheduleMapper.mapBuildings(api.getBuildings()) },
        )

    public suspend fun auditoriums(forceRefresh: Boolean = false): List<Auditorium> =
        load(
            key = KEY_AUDITORIUMS,
            serializer = auditoriumsSerializer,
            forceRefresh = forceRefresh,
            readMemory = { auditoriumsCache },
            writeMemory = { auditoriumsCache = it },
            fetch = { MpeiScheduleMapper.mapAuditoriums(api.getAuditoriums()) },
        )

    public suspend fun faculties(forceRefresh: Boolean = false): List<Faculty> =
        load(
            key = KEY_FACULTIES,
            serializer = facultiesSerializer,
            forceRefresh = forceRefresh,
            readMemory = { facultiesCache },
            writeMemory = { facultiesCache = it },
            fetch = { MpeiScheduleMapper.mapFaculties(api.getFaculties()) },
        )

    public suspend fun chairs(forceRefresh: Boolean = false): List<Chair> =
        load(
            key = KEY_CHAIRS,
            serializer = chairsSerializer,
            forceRefresh = forceRefresh,
            readMemory = { chairsCache },
            writeMemory = { chairsCache = it },
            fetch = { MpeiScheduleMapper.mapChairs(api.getChairs()) },
        )

    public fun cachedBuildings(): List<Building> =
        buildingsCache ?: readFromStore(KEY_BUILDINGS, buildingsSerializer).orEmpty()

    public fun cachedAuditoriums(): List<Auditorium> =
        auditoriumsCache ?: readFromStore(KEY_AUDITORIUMS, auditoriumsSerializer).orEmpty()

    public suspend fun clearCache() {
        lock.withLock {
            buildingsCache = null
            auditoriumsCache = null
            facultiesCache = null
            chairsCache = null
            store.remove(KEY_BUILDINGS)
            store.remove(KEY_AUDITORIUMS)
            store.remove(KEY_FACULTIES)
            store.remove(KEY_CHAIRS)
        }
    }

    private suspend fun <T> load(
        key: String,
        serializer: KSerializer<List<T>>,
        forceRefresh: Boolean,
        readMemory: () -> List<T>?,
        writeMemory: (List<T>) -> Unit,
        fetch: suspend () -> List<T>,
    ): List<T> = lock.withLock {
        val inMemory = readMemory()
        if (!forceRefresh && inMemory != null) return@withLock inMemory
        val persisted = readFromStore(key, serializer)
        if (!forceRefresh && persisted != null) {
            writeMemory(persisted)
            return@withLock persisted
        }
        try {
            val fresh = fetch()
            writeMemory(fresh)
            store.putString(key, json.encodeToString(serializer, fresh))
            fresh
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            inMemory ?: persisted ?: throw e
        }
    }

    private fun <T> readFromStore(key: String, serializer: KSerializer<List<T>>): List<T>? {
        val text = store.getString(key) ?: return null
        return runCatching { json.decodeFromString(serializer, text) }.getOrNull()
    }

    private companion object {
        const val KEY_BUILDINGS = "mpeix_campus_buildings"
        const val KEY_AUDITORIUMS = "mpeix_campus_auditoriums"
        const val KEY_FACULTIES = "mpeix_campus_faculties"
        const val KEY_CHAIRS = "mpeix_campus_chairs"

        val buildingsSerializer = ListSerializer(Building.serializer())
        val auditoriumsSerializer = ListSerializer(Auditorium.serializer())
        val facultiesSerializer = ListSerializer(Faculty.serializer())
        val chairsSerializer = ListSerializer(Chair.serializer())
    }
}
