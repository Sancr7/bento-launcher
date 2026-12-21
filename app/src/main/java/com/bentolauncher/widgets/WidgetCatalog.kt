package com.bentolauncher.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.ceil

data class WidgetProviderItem(
    val providerInfo: AppWidgetProviderInfo,
    val appName: String,
    val widgetLabel: String,
    val packageName: String,
    val spanColumns: Int,
    val spanRows: Int,
    val defaultHeightDp: Int
)

object WidgetCatalog {

    fun loadInstalledWidgets(context: Context): List<WidgetProviderItem> {
        val manager = AppWidgetManager.getInstance(context)
        val pm = context.packageManager
        val providers = runCatching {
            manager.getInstalledProvidersForProfile(Process.myUserHandle())
        }.getOrNull().orEmpty()

        return providers.mapNotNull { info ->
            val pkg = info.provider?.packageName ?: return@mapNotNull null
            val appName = runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(pkg)

            val label = runCatching {
                info.loadLabel(pm).ifBlank { appName }
            }.getOrDefault(appName)

            val cols = dpToCells(info.minWidth).coerceIn(1, 5)
            val rows = dpToCells(info.minHeight).coerceIn(1, 4)
            val heightDp = (rows * 88).coerceIn(112, 300)

            WidgetProviderItem(
                providerInfo = info,
                appName = appName,
                widgetLabel = label,
                packageName = pkg,
                spanColumns = cols,
                spanRows = rows,
                defaultHeightDp = heightDp
            )
        }.sortedWith(
            compareBy<WidgetProviderItem> { it.appName.lowercase() }
                .thenBy { it.widgetLabel.lowercase() }
        )
    }

    fun loadWidgetPreview(context: Context, info: AppWidgetProviderInfo): ImageBitmap? {
        val density = context.resources.displayMetrics.densityDpi
        val drawable: Drawable? = runCatching {
            info.loadPreviewImage(context, density) ?: info.loadIcon(context, density)
        }.getOrNull()
        return drawable?.let { drawableToBitmap(it, 160)?.asImageBitmap() }
    }

    private fun dpToCells(dp: Int): Int {
        if (dp <= 0) return 2
        return ceil((dp + 30.0) / 70.0).toInt().coerceAtLeast(1)
    }

    private fun drawableToBitmap(drawable: Drawable, maxSidePx: Int): Bitmap? = runCatching {
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSidePx
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxSidePx
        val scale = minOf(maxSidePx.toFloat() / w, maxSidePx.toFloat() / h, 1f)
        val outW = (w * scale).toInt().coerceAtLeast(24)
        val outH = (h * scale).toInt().coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, outW, outH)
        drawable.draw(canvas)
        bitmap
    }.getOrNull()
}
