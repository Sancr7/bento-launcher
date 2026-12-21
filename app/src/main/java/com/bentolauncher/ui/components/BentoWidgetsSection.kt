package com.bentolauncher.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bentolauncher.ui.theme.bentoGlassTile
import com.bentolauncher.widgets.LauncherAppWidgetHost

@Composable
fun BentoWidgetsSection(
    widgetIds: List<Int>,
    widgetHeightsDp: Map<Int, Int>,
    widgetHost: LauncherAppWidgetHost,
    glassOpacity: Float,
    editMode: Boolean,
    onResizeWidget: (widgetId: Int, nextHeightDp: Int) -> Unit,
    onRemoveWidget: (widgetId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (widgetIds.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        widgetIds.forEach { widgetId ->
            val heightDp = widgetHeightsDp[widgetId] ?: 176
            HostedWidgetCard(
                widgetId = widgetId,
                heightDp = heightDp,
                widgetHost = widgetHost,
                glassOpacity = glassOpacity,
                editMode = editMode,
                onCycleHeight = {
                    val next = when {
                        heightDp < 150 -> 184
                        heightDp < 230 -> 260
                        else -> 120
                    }
                    onResizeWidget(widgetId, next)
                },
                onRemove = { onRemoveWidget(widgetId) }
            )
        }
    }
}

@Composable
private fun HostedWidgetCard(
    widgetId: Int,
    heightDp: Int,
    widgetHost: LauncherAppWidgetHost,
    glassOpacity: Float,
    editMode: Boolean,
    onCycleHeight: () -> Unit,
    onRemove: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .bentoGlassTile(
                opacity = glassOpacity,
                shape = RoundedCornerShape(22.dp),
                accentHighlight = editMode
            )
    ) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(160)

        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { container ->
                val hostView = widgetHost.getOrCreateHostView(widgetId, widthDp, heightDp)
                if (hostView != null) {
                    if (container.childCount != 1 || container.getChildAt(0) !== hostView) {
                        container.removeAllViews()
                        container.addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                } else {
                    container.removeAllViews()
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .padding(6.dp)
        )

        if (editMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .bentoGlassTile(opacity = 0.65f, shape = RoundedCornerShape(12.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${heightDp}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(start = 8.dp)
                )
                IconButton(
                    onClick = onCycleHeight,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Height,
                        contentDescription = "Resize widget",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove widget",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
