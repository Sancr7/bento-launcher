package com.bentolauncher.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup

class LauncherAppWidgetHost(private val context: Context) {

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    private val viewCache = mutableMapOf<Int, AppWidgetHostView>()
    private var listening = false

    fun startListening() {
        if (!listening) {
            runCatching { appWidgetHost.startListening() }
            listening = true
        }
    }

    fun stopListening() {
        if (listening) {
            runCatching { appWidgetHost.stopListening() }
            listening = false
        }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(widgetId: Int) {
        viewCache.remove(widgetId)
        runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
    }

    fun getProviderInfo(widgetId: Int): AppWidgetProviderInfo? =
        runCatching { appWidgetManager.getAppWidgetInfo(widgetId) }.getOrNull()

    fun tryBindWidget(widgetId: Int, providerInfo: AppWidgetProviderInfo): Boolean =
        runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, providerInfo.provider)
        }.getOrDefault(false)

    fun createBindIntent(widgetId: Int, providerInfo: AppWidgetProviderInfo): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
        }

    fun getOrCreateHostView(
        widgetId: Int,
        widthDp: Int,
        heightDp: Int
    ): AppWidgetHostView? {
        val info = getProviderInfo(widgetId) ?: return null
        val view = viewCache.getOrPut(widgetId) {
            appWidgetHost.createView(context, widgetId, info).apply {
                setAppWidget(widgetId, info)
            }
        }
        // Detach safely if Compose moves or recreates the AndroidView container
        (view.parent as? ViewGroup)?.removeView(view)

        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        }
        runCatching {
            appWidgetManager.updateAppWidgetOptions(widgetId, options)
        }
        return view
    }

    companion object {
        const val HOST_ID = 1024
    }
}
