package kekmech.ru.feature_schedule_impl.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import java.time.LocalDate

internal val ShiftDaysKey = ActionParameters.Key<Int>("shift_days")

/**
 * Previous and next day actions of the widget: moves the shown day without opening the app.
 * The click is handled by the widget host, only the widget itself is redrawn.
 */
public class ShiftDayCallback : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val delta = parameters[ShiftDaysKey]?.takeIf { it != 0 } ?: return
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        WidgetDayPrefs.shift(context, appWidgetId, delta, LocalDate.now(MoscowZone))
        ScheduleGlanceWidget().update(context, glanceId)
    }
}

/** "Today": back to the current day */
public class ShowTodayCallback : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        WidgetDayPrefs.reset(context, appWidgetId, LocalDate.now(MoscowZone))
        ScheduleGlanceWidget().update(context, glanceId)
    }
}
