package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

open class BaseA2zWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { WidgetUpdater.updateSingleWidget(context, it) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetPrefs.delete(context, it) }
    }
}

class CompactPillWidgetProvider : BaseA2zWidgetProvider()
class DualBatteryCardWidgetProvider : BaseA2zWidgetProvider()
class AudioControlBarWidgetProvider : BaseA2zWidgetProvider()
class MinimalRingWidgetProvider : BaseA2zWidgetProvider()
class ProDashboardWidgetProvider : BaseA2zWidgetProvider()
