package kekmech.ru.feature_schedule_impl.presentation.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

internal class ScheduleGlanceWidgetUpdater(
    context: Context,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
) {
    private val appContext: Context = context.applicationContext ?: context

    fun update() {
        scope.launch {
            updateAll()
        }
    }

    suspend fun updateAll() {
        try {
            ScheduleGlanceWidget().updateAll(appContext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to update ScheduleGlanceWidget")
        }
    }
}
