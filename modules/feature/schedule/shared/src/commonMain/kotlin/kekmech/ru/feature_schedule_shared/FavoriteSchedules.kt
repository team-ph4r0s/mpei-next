package kekmech.ru.feature_schedule_shared

import kekmech.ru.lib_settings.KeyValueStore
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * The groups and the teachers that the student has marked, in user-defined order. Two entries are the same
 * when the type and the name (ignoring case and surrounding whitespace) are the same.
 *
 * Optional per-favorite descriptions are stored separately under [KEY_FAVORITE_DESCRIPTIONS] so the existing
 * [KEY_FAVORITES] JSON format remains backwards-compatible.
 */
public class FavoriteSchedules(
    private val store: KeyValueStore,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    public fun list(): List<SelectedSchedule> {
        val text = store.getString(KEY_FAVORITES) ?: return emptyList()
        return runCatching { json.decodeFromString(serializer, text) }.getOrDefault(emptyList())
    }

    public fun contains(schedule: SelectedSchedule): Boolean = list().any { it.sameAs(schedule) }

    public fun add(schedule: SelectedSchedule) {
        if (contains(schedule)) return
        write(list() + schedule)
    }

    public fun remove(schedule: SelectedSchedule) {
        write(list().filterNot { it.sameAs(schedule) })
        removeDescription(schedule)
    }

    /** @return `true` when [schedule] is a favorite after the call. */
    public fun toggle(schedule: SelectedSchedule): Boolean {
        if (contains(schedule)) {
            remove(schedule)
            return false
        }
        add(schedule)
        return true
    }

    /** Returns the optional user description for [schedule], or an empty string if none is saved. */
    public fun descriptionOf(schedule: SelectedSchedule): String =
        readDescriptions()[descriptionKey(schedule)].orEmpty()

    /** Saves a trimmed description for [schedule], or removes it when [description] is blank. */
    public fun updateDescription(schedule: SelectedSchedule, description: String) {
        val key = descriptionKey(schedule)
        val trimmed = description.trim()
        val current = readDescriptions()
        val updated = if (trimmed.isEmpty()) {
            if (key !in current) return
            current - key
        } else {
            current + (key to trimmed)
        }
        writeDescriptions(updated)
    }

    /** Moves [schedule] one position toward the start of the list, if present and not already first. */
    public fun moveUp(schedule: SelectedSchedule) {
        val current = list()
        val index = current.indexOfFirst { it.sameAs(schedule) }
        if (index <= 0) return
        write(swap(current, index - 1, index))
    }

    /** Moves [schedule] one position toward the end of the list, if present and not already last. */
    public fun moveDown(schedule: SelectedSchedule) {
        val current = list()
        val index = current.indexOfFirst { it.sameAs(schedule) }
        if (index < 0 || index >= current.lastIndex) return
        write(swap(current, index, index + 1))
    }

    /**
     * Restores a previously removed [schedule] at [index] (clamped to valid bounds, or appended when `null`)
     * along with its optional [description]. Does not duplicate an already present schedule.
     */
    public fun restore(schedule: SelectedSchedule, index: Int? = null, description: String = "") {
        val current = list()
        if (current.none { it.sameAs(schedule) }) {
            val targetIndex = index?.coerceIn(0, current.size) ?: current.size
            val updated = buildList(current.size + 1) {
                addAll(current.subList(0, targetIndex))
                add(schedule)
                addAll(current.subList(targetIndex, current.size))
            }
            write(updated)
        }
        val trimmed = description.trim()
        if (trimmed.isNotEmpty()) {
            updateDescription(schedule, trimmed)
        }
    }

    private fun removeDescription(schedule: SelectedSchedule) {
        val key = descriptionKey(schedule)
        val current = readDescriptions()
        if (key !in current) return
        writeDescriptions(current - key)
    }

    private fun readDescriptions(): Map<String, String> {
        val text = store.getString(KEY_FAVORITE_DESCRIPTIONS) ?: return emptyMap()
        return runCatching { json.decodeFromString(descriptionsSerializer, text) }.getOrDefault(emptyMap())
    }

    private fun writeDescriptions(value: Map<String, String>) {
        if (value.isEmpty()) {
            store.remove(KEY_FAVORITE_DESCRIPTIONS)
        } else {
            store.putString(KEY_FAVORITE_DESCRIPTIONS, json.encodeToString(descriptionsSerializer, value))
        }
    }

    private fun write(value: List<SelectedSchedule>) {
        store.putString(KEY_FAVORITES, json.encodeToString(serializer, value))
    }

    private fun swap(items: List<SelectedSchedule>, firstIndex: Int, secondIndex: Int): List<SelectedSchedule> =
        items.mapIndexed { index, item ->
            when (index) {
                firstIndex -> items[secondIndex]
                secondIndex -> items[firstIndex]
                else -> item
            }
        }

    private fun descriptionKey(schedule: SelectedSchedule): String =
        "${schedule.type.name}:${schedule.name.trim().lowercase()}"

    private fun SelectedSchedule.sameAs(other: SelectedSchedule): Boolean =
        type == other.type && name.trim().equals(other.name.trim(), ignoreCase = true)

    private companion object {
        const val KEY_FAVORITES = "mpeix_schedule_favorites"
        const val KEY_FAVORITE_DESCRIPTIONS = "mpeix_schedule_favorite_descriptions"
        val serializer = ListSerializer(SelectedSchedule.serializer())
        val descriptionsSerializer = MapSerializer(String.serializer(), String.serializer())
    }
}
