package kekmech.ru.feature_schedule_impl.data.datasource

import kekmech.ru.feature_schedule_api.domain.model.Schedule
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType
import kekmech.ru.lib_persistent_cache.api.PersistentCache
import kekmech.ru.lib_persistent_cache.api.PersistentCacheKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal class ScheduleCacheWrapper(
    private val persistentCache: PersistentCache,
) {

    suspend fun save(schedule: Schedule): Result<Unit> =
        persistentCache.save(
            key = schedule.persistentKey(),
            value = schedule,
        )

    suspend fun restore(type: ScheduleType, name: String, weekOffset: Int): Result<Schedule> =
        persistentCache.restore(
            persistentKey(
                type = type,
                name = name,
                weekOffset = weekOffset,
            ),
        )

    @Deprecated(
        message = "Pass ScheduleType explicitly so schedules sharing a name never collide",
        replaceWith = ReplaceWith("restore(type, name, weekOffset)"),
    )
    suspend fun restore(name: String, weekOffset: Int): Result<Schedule> {
        var lastFailure: Result<Schedule>? = null
        for (type in ScheduleType.entries) {
            val result = restore(type = type, name = name, weekOffset = weekOffset)
            if (result.isSuccess) {
                return result
            }
            lastFailure = result
        }
        return lastFailure
            ?: Result.failure(NoSuchElementException("No cached schedule found for $name"))
    }

    private fun Schedule.persistentKey(): PersistentCacheKey {
        val formattedDate = weeks.first().firstDayOfWeek.format(DateTimeFormatter.ISO_LOCAL_DATE)
        return PersistentCacheKey.from(
            name = "${type.name}_${name.uppercase()}_[$formattedDate]",
            valueClass = Schedule::class.java,
        )
    }

    private fun persistentKey(
        type: ScheduleType,
        name: String,
        weekOffset: Int,
    ): PersistentCacheKey {
        val firstDayOfWeek = LocalDate.now()
            .plusWeeks(weekOffset.toLong())
            .with(DayOfWeek.MONDAY)
        val formattedDate = firstDayOfWeek.format(DateTimeFormatter.ISO_LOCAL_DATE)
        return PersistentCacheKey.from(
            name = "${type.name}_${name.uppercase()}_[$formattedDate]",
            valueClass = Schedule::class.java,
        )
    }
}
