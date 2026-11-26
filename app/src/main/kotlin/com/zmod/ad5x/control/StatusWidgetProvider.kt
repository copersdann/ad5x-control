package com.zmod.ad5x.control

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews

/** Home-screen widget showing the last known print state. Updated from MainViewModel polling. */
class StatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, baseViews(context)) }
    }

    companion object {
        fun baseViews(context: Context): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_layout)

        fun update(context: Context, status: String, file: String, progress: Int, temps: String, mode: String = "status") {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, StatusWidgetProvider::class.java))
            if (ids.isEmpty()) return
            ids.forEach { id ->
                val views = baseViews(context)
                when (mode) {
                    "temps" -> {
                        views.setTextViewText(R.id.widget_status, "AD5X · TEMPS")
                        views.setTextViewText(R.id.widget_file, temps)
                        views.setTextViewText(R.id.widget_progress, "")
                        views.setTextViewText(R.id.widget_temps, "")
                    }
                    "file" -> {
                        views.setTextViewText(R.id.widget_status, "AD5X · FILE")
                        views.setTextViewText(R.id.widget_file, file.ifBlank { "—" })
                        views.setTextViewText(R.id.widget_progress, "")
                        views.setTextViewText(R.id.widget_temps, "")
                    }
                    "all" -> {
                        views.setTextViewText(R.id.widget_status, "AD5X · $status")
                        views.setTextViewText(R.id.widget_file, file.ifBlank { "—" })
                        views.setTextViewText(R.id.widget_progress, "$progress%")
                        views.setTextViewText(R.id.widget_temps, temps)
                    }
                    else -> {
                        views.setTextViewText(R.id.widget_status, "AD5X · $status")
                        views.setTextViewText(R.id.widget_file, file.ifBlank { "—" })
                        views.setTextViewText(R.id.widget_progress, "$progress%")
                        views.setTextViewText(R.id.widget_temps, "")
                    }
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
