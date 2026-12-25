package kekmech.ru.feature_schedule_impl.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kekmech.ru.feature_schedule_api.data.repository.ScheduleRepository
import kekmech.ru.feature_schedule_api.domain.model.Schedule
import kekmech.ru.feature_schedule_api.domain.model.Week
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import timber.log.Timber
import java.time.LocalDate
import java.time.ZoneId

/**
 * Background worker that periodically checks for schedule changes
 * and sends notifications to the user
 */
internal class ScheduleChangeWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val scheduleRepository: ScheduleRepository by inject()
    private val notificationManager: ScheduleNotificationManager by inject()
    private val cacheManager: ScheduleCacheManager by inject()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Timber.d("ScheduleChangeWorker: Starting schedule check")

            val currentSchedule = try {
                scheduleRepository.getSelectedSchedule()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "ScheduleChangeWorker: No schedule selected")
                return@withContext Result.success()
            }

            val today = LocalDate.now(MOSCOW_ZONE)
            val cachedWeeks = (0 until WEEKS_TO_CHECK)
                .mapNotNull { offset ->
                    cacheManager.getCachedSchedule(
                        name = currentSchedule.name,
                        type = currentSchedule.type,
                        weekOffset = offset,
                    )
                }
                .flatMap { it.weeks }

            val freshByOffset = mutableListOf<Pair<Int, Schedule>>()
            for (weekOffset in 0 until WEEKS_TO_CHECK) {
                val freshSchedule = scheduleRepository.getSchedule(
                    type = currentSchedule.type,
                    name = currentSchedule.name,
                    weekOffset = weekOffset,
                ).getOrNull()

                if (freshSchedule == null) {
                    Timber.w("ScheduleChangeWorker: Failed to fetch week offset $weekOffset")
                    continue
                }
                freshByOffset += weekOffset to freshSchedule
            }

            if (freshByOffset.isEmpty()) {
                return@withContext Result.retry()
            }

            val futureChanges = mutableListOf<ScheduleChange>()
            for ((_, freshSchedule) in freshByOffset) {
                for (newWeek in freshSchedule.weeks) {
                    val oldWeek = findMatchingCachedWeek(cachedWeeks, newWeek) ?: continue
                    futureChanges += ScheduleChangeDetector
                        .detectChanges(
                            oldSchedule = freshSchedule.copy(
                                weeks = listOf(oldWeek.copy(weekOfYear = newWeek.weekOfYear)),
                            ),
                            newSchedule = freshSchedule.copy(weeks = listOf(newWeek)),
                        )
                        .filter { it.date >= today }
                }
            }

            for ((weekOffset, freshSchedule) in freshByOffset) {
                cacheManager.cacheSchedule(
                    name = currentSchedule.name,
                    type = currentSchedule.type,
                    schedule = freshSchedule,
                    weekOffset = weekOffset,
                )
            }

            if (futureChanges.isNotEmpty()) {
                notificationManager.showScheduleChangesNotification(futureChanges)
                Timber.i("ScheduleChangeWorker: Sent notification for ${futureChanges.size} changes")
            } else {
                Timber.d("ScheduleChangeWorker: No changes detected")
            }
            ScheduleNotificationPrefs.recordCheck(applicationContext, futureChanges.size)

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "ScheduleChangeWorker: Unexpected error")
            Result.failure()
        }
    }

    private fun findMatchingCachedWeek(cachedWeeks: List<Week>, newWeek: Week): Week? {
        cachedWeeks.firstOrNull { it.firstDayOfWeek == newWeek.firstDayOfWeek }?.let { return it }
        val newDates = newWeek.days.mapTo(mutableSetOf()) { it.date }
        if (newDates.isEmpty()) return null
        return cachedWeeks.firstOrNull { candidate ->
            candidate.days.any { it.date in newDates }
        }
    }

    companion object {
        const val WORK_NAME = "schedule_change_check"
        const val IMMEDIATE_WORK_NAME = "schedule_change_check_now"

        /**
         * Unique work tag for this worker
         */
        const val WORK_TAG = "schedule_change_worker"

        /** Current week plus the next two */
        private const val WEEKS_TO_CHECK = 3
        private val MOSCOW_ZONE: ZoneId = ZoneId.of("Europe/Moscow")
    }
}
