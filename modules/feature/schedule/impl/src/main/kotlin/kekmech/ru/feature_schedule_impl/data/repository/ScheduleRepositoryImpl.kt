package kekmech.ru.feature_schedule_impl.data.repository

import kekmech.ru.feature_schedule_api.PreheatSelectedScheduleProvider
import kekmech.ru.feature_schedule_api.data.repository.ScheduleRepository
import kekmech.ru.feature_schedule_api.domain.model.Schedule
import kekmech.ru.feature_schedule_api.domain.model.ScheduleType
import kekmech.ru.feature_schedule_api.domain.model.SelectedSchedule
import kekmech.ru.feature_schedule_impl.data.datasource.ScheduleCacheWrapper
import kekmech.ru.feature_schedule_impl.data.datasource.SelectedScheduleSource
import kekmech.ru.feature_schedule_impl.data.mapper.ScheduleMapper
import kekmech.ru.feature_schedule_impl.data.network.ScheduleService
import kekmech.ru.feature_schedule_impl.notifications.reminders.ClassReminderController
import kekmech.ru.feature_schedule_impl.presentation.widget.ScheduleGlanceWidgetUpdater
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

internal class ScheduleRepositoryImpl(
    private val scheduleService: ScheduleService,
    private val scheduleCacheWrapper: ScheduleCacheWrapper,
    selectedScheduleSource: SelectedScheduleSource,
    private val widgetUpdater: ScheduleGlanceWidgetUpdater? = null,
    private val classReminderController: ClassReminderController? = null,
) :
    ScheduleRepository,
    PreheatSelectedScheduleProvider {

    private var _selectedSchedule: SelectedSchedule by selectedScheduleSource
    private val lastWidgetUpdateNanos = AtomicReference<Long?>(null)

    override suspend fun getSchedule(
        type: ScheduleType,
        name: String,
        weekOffset: Int,
    ): Result<Schedule> {
        val shouldWatchWidget = widgetUpdater != null &&
            weekOffset == 0 &&
            isSelectedSchedule(type, name)
        val previous = if (shouldWatchWidget) {
            scheduleCacheWrapper.restore(type, name, weekOffset).getOrNull()
        } else {
            null
        }
        return runCatching {
            scheduleService.getSchedule(
                type = type.pathName,
                name = name,
                weekOffset = weekOffset,
            )
        }
            .map { ScheduleMapper.dtoToDomain(it) }
            .onSuccess { schedule ->
                scheduleCacheWrapper.save(schedule)
                if (shouldWatchWidget && previous != schedule) {
                    notifyWidgetIfAllowed()
                }
            }
            .recoverCatching { sourceThrowable ->
                previous
                    ?: scheduleCacheWrapper.restore(type, name, weekOffset).getOrNull()
                    ?: throw sourceThrowable
            }
    }

    override fun setSelectedSchedule(selectedSchedule: SelectedSchedule) {
        this._selectedSchedule = selectedSchedule
        lastWidgetUpdateNanos.set(System.nanoTime())
        widgetUpdater?.update()
        // reminders belong to the selected schedule
        classReminderController?.syncNow()
    }

    override fun getSelectedSchedule(): SelectedSchedule = this._selectedSchedule

    override fun getSelectedScheduleImmediately(): SelectedSchedule =
        _selectedSchedule

    private fun isSelectedSchedule(type: ScheduleType, name: String): Boolean =
        runCatching { _selectedSchedule }
            .getOrNull()
            ?.let { it.type == type && it.name.equals(name, ignoreCase = true) }
            ?: false

    private fun notifyWidgetIfAllowed() {
        val updater = widgetUpdater ?: return
        if (tryAcquireWidgetUpdateSlot()) {
            updater.update()
        }
    }

    private fun tryAcquireWidgetUpdateSlot(nowNanos: Long = System.nanoTime()): Boolean {
        while (true) {
            val prev = lastWidgetUpdateNanos.get()
            if (prev != null && nowNanos - prev in 0 until WIDGET_UPDATE_COOLDOWN_NANOS) {
                return false
            }
            if (lastWidgetUpdateNanos.compareAndSet(prev, nowNanos)) {
                return true
            }
        }
    }

    private companion object {
        const val WIDGET_UPDATE_COOLDOWN_MS = 10_000L
        val WIDGET_UPDATE_COOLDOWN_NANOS = TimeUnit.MILLISECONDS.toNanos(WIDGET_UPDATE_COOLDOWN_MS)
    }
}
