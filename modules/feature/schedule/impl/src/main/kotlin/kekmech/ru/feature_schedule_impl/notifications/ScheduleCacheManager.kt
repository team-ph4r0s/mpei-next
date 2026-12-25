package kekmech.ru.feature_schedule_impl.notifications

import android.content.Context
import kekmech.ru.feature_schedule_api.domain.model.Classes
import kekmech.ru.feature_schedule_api.domain.model.ClassesType
import kekmech.ru.feature_schedule_api.domain.model.Day
import kekmech.ru.feature_schedule_api.domain.model.Schedule
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType
import kekmech.ru.feature_schedule_api.domain.model.Time
import kekmech.ru.feature_schedule_api.domain.model.Week
import kekmech.ru.feature_schedule_api.domain.model.WeekOfSemester
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime

/**
 * Manages caching of schedules for change detection using atomic JSON snapshots.
 */
internal class ScheduleCacheManager(
    private val context: Context,
) {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val cacheDir: File
        get() = File(context.cacheDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    /**
     * Cache schedule for later comparison
     */
    suspend fun cacheSchedule(
        name: String,
        type: ScheduleType,
        schedule: Schedule,
        weekOffset: Int = 0,
    ) = withContext(Dispatchers.IO) {
        try {
            val cacheFile = getCacheFile(name, type, weekOffset)
            val payload = json.encodeToString(
                CachedSchedule.serializer(),
                CachedSchedule.fromDomain(schedule),
            )
            writeFileAtomically(cacheFile, payload.toByteArray(Charsets.UTF_8))
            Timber.d("ScheduleCacheManager: Cached schedule for $name ($type)")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "ScheduleCacheManager: Failed to cache schedule")
        }
    }

    /**
     * Get cached schedule
     */
    suspend fun getCachedSchedule(
        name: String,
        type: ScheduleType,
        weekOffset: Int = 0,
    ): Schedule? = withContext(Dispatchers.IO) {
        val cacheFile = getCacheFile(name, type, weekOffset)
        try {
            if (!cacheFile.exists()) {
                Timber.d("ScheduleCacheManager: No cached schedule for $name ($type)")
                return@withContext null
            }
            val payload = cacheFile.readText(Charsets.UTF_8)
            val schedule = json.decodeFromString(CachedSchedule.serializer(), payload).toDomain()
            Timber.d("ScheduleCacheManager: Retrieved cached schedule for $name ($type)")
            schedule
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "ScheduleCacheManager: Failed to retrieve cached schedule, invalidating corrupted file")
            runCatching {
                if (cacheFile.exists()) cacheFile.delete()
            }
            null
        }
    }

    /**
     * Check if cached schedule exists
     */
    suspend fun hasCachedSchedule(
        name: String,
        type: ScheduleType,
        weekOffset: Int = 0,
    ): Boolean = withContext(Dispatchers.IO) {
        getCacheFile(name, type, weekOffset).exists()
    }

    /**
     * Clear cache for specific schedule
     */
    suspend fun clearCache(
        name: String,
        type: ScheduleType,
        weekOffset: Int = 0,
    ) = withContext(Dispatchers.IO) {
        try {
            val cacheFile = getCacheFile(name, type, weekOffset)
            if (cacheFile.exists()) {
                cacheFile.delete()
                Timber.d("ScheduleCacheManager: Cleared cache for $name ($type)")
            }
            val legacyFile = getLegacyCacheFile(name, type, weekOffset)
            if (legacyFile.exists()) {
                legacyFile.delete()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "ScheduleCacheManager: Failed to clear cache")
        }
    }

    /**
     * Clear all cached schedules
     */
    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        try {
            cacheDir.deleteRecursively()
            cacheDir.mkdirs()
            Timber.d("ScheduleCacheManager: Cleared all cache")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "ScheduleCacheManager: Failed to clear all cache")
        }
    }

    /**
     * Get JSON cache file for schedule
     */
    private fun getCacheFile(name: String, type: ScheduleType, weekOffset: Int): File {
        val sanitizedName = name.replace(SANITIZE_REGEX, "_")
        val fileName = "${type.pathName}_${sanitizedName}_w${weekOffset}.json"
        return File(cacheDir, fileName)
    }

    private fun getLegacyCacheFile(name: String, type: ScheduleType, weekOffset: Int): File {
        val sanitizedName = name.replace(SANITIZE_REGEX, "_")
        val fileName = "${type.pathName}_${sanitizedName}_w${weekOffset}.bin"
        return File(cacheDir, fileName)
    }

    private fun writeFileAtomically(targetFile: File, bytes: ByteArray) {
        val parentDir = targetFile.parentFile
            ?: throw IOException("Cache file has no parent directory: ${targetFile.path}")
        if (!parentDir.exists() && !parentDir.mkdirs()) {
            throw IOException("Failed to create cache directory: ${parentDir.path}")
        }
        val tempPrefix = "sched_${targetFile.name.take(TEMP_PREFIX_MAX_LENGTH)}_"
        val tempFile = File.createTempFile(tempPrefix, ".tmp", parentDir)
        var moved = false
        try {
            FileOutputStream(tempFile).use { fos ->
                fos.write(bytes)
                fos.flush()
                fos.fd.sync()
            }
            moveAtomically(tempFile, targetFile)
            moved = true
        } finally {
            if (!moved && tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun moveAtomically(sourceFile: File, targetFile: File) {
        if (sourceFile.renameTo(targetFile)) {
            return
        }
        val backupFile = File(targetFile.parentFile, "${targetFile.name}.bak")
        if (backupFile.exists()) {
            backupFile.delete()
        }
        val hadExisting = targetFile.exists()
        if (hadExisting && !targetFile.renameTo(backupFile)) {
            throw IOException("Failed to prepare atomic replacement for ${targetFile.name}")
        }
        if (sourceFile.renameTo(targetFile)) {
            if (hadExisting) {
                backupFile.delete()
            }
        } else {
            if (hadExisting) {
                backupFile.renameTo(targetFile)
            }
            throw IOException("Failed to replace cache file ${targetFile.name}")
        }
    }

    @Serializable
    private data class CachedSchedule(
        val name: String,
        val id: String,
        val type: String,
        val weeks: List<CachedWeek>,
    ) {
        fun toDomain(): Schedule = Schedule(
            name = name,
            id = id,
            type = ScheduleType.valueOf(type),
            weeks = weeks.map(CachedWeek::toDomain),
        )

        companion object {
            fun fromDomain(schedule: Schedule): CachedSchedule = CachedSchedule(
                name = schedule.name,
                id = schedule.id,
                type = schedule.type.name,
                weeks = schedule.weeks.map(CachedWeek::fromDomain),
            )
        }
    }

    @Serializable
    private data class CachedWeek(
        val weekOfYear: Int,
        val weekOfSemester: CachedWeekOfSemester,
        val firstDayOfWeek: String,
        val days: List<CachedDay>,
    ) {
        fun toDomain(): Week = Week(
            weekOfYear = weekOfYear,
            weekOfSemester = weekOfSemester.toDomain(),
            firstDayOfWeek = LocalDate.parse(firstDayOfWeek),
            days = days.map(CachedDay::toDomain),
        )

        companion object {
            fun fromDomain(week: Week): CachedWeek = CachedWeek(
                weekOfYear = week.weekOfYear,
                weekOfSemester = CachedWeekOfSemester.fromDomain(week.weekOfSemester),
                firstDayOfWeek = week.firstDayOfWeek.toString(),
                days = week.days.map(CachedDay::fromDomain),
            )
        }
    }

    @Serializable
    private sealed interface CachedWeekOfSemester {
        @Serializable
        @SerialName("non_studying")
        data object NonStudying : CachedWeekOfSemester

        @Serializable
        @SerialName("studying")
        data class Studying(val num: Int) : CachedWeekOfSemester

        fun toDomain(): WeekOfSemester = when (this) {
            NonStudying -> WeekOfSemester.NonStudying
            is Studying -> WeekOfSemester.Studying(num)
        }

        companion object {
            fun fromDomain(value: WeekOfSemester): CachedWeekOfSemester = when (value) {
                WeekOfSemester.NonStudying -> NonStudying
                is WeekOfSemester.Studying -> Studying(value.num)
            }
        }
    }

    @Serializable
    private data class CachedDay(
        val dayOfWeek: Int,
        val date: String,
        val classes: List<CachedClasses>,
    ) {
        fun toDomain(): Day = Day(
            dayOfWeek = dayOfWeek,
            date = LocalDate.parse(date),
            classes = classes.map(CachedClasses::toDomain),
        )

        companion object {
            fun fromDomain(day: Day): CachedDay = CachedDay(
                dayOfWeek = day.dayOfWeek,
                date = day.date.toString(),
                classes = day.classes.map(CachedClasses::fromDomain),
            )
        }
    }

    @Serializable
    private data class CachedClasses(
        val name: String,
        val type: String,
        val rawType: String? = null,
        val place: String,
        val groups: String,
        val person: String,
        val time: CachedTime,
        val number: Int,
        val attachedNotePreview: String? = null,
        val progress: Float? = null,
        val scheduleType: String = ScheduleType.GROUP.name,
    ) {
        fun toDomain(): Classes = Classes(
            name = name,
            type = ClassesType.valueOf(type),
            rawType = rawType,
            place = place,
            groups = groups,
            person = person,
            time = time.toDomain(),
            number = number,
            attachedNotePreview = attachedNotePreview,
            progress = progress,
        ).apply {
            this.scheduleType = ScheduleType.valueOf(this@CachedClasses.scheduleType)
        }

        companion object {
            fun fromDomain(classes: Classes): CachedClasses = CachedClasses(
                name = classes.name,
                type = classes.type.name,
                rawType = classes.rawType,
                place = classes.place,
                groups = classes.groups,
                person = classes.person,
                time = CachedTime.fromDomain(classes.time),
                number = classes.number,
                attachedNotePreview = classes.attachedNotePreview,
                progress = classes.progress,
                scheduleType = classes.scheduleType.name,
            )
        }
    }

    @Serializable
    private data class CachedTime(
        val start: String,
        val end: String,
    ) {
        fun toDomain(): Time = Time(
            start = LocalTime.parse(start),
            end = LocalTime.parse(end),
        )

        companion object {
            fun fromDomain(time: Time): CachedTime = CachedTime(
                start = time.start.toString(),
                end = time.end.toString(),
            )
        }
    }

    private companion object {
        const val CACHE_DIR_NAME = "schedule_changes"
        const val TEMP_PREFIX_MAX_LENGTH = 24
        val SANITIZE_REGEX = Regex("[^\\p{L}\\p{N}_-]")
    }
}
