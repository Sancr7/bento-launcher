package com.bentolauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.bentolauncher.model.AppEntry
import com.bentolauncher.ui.theme.bentoGlassTile

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchAndDock(
    dockApps: List<AppEntry>,
    glassOpacity: Float,
    themedIcons: Boolean,
    iconPackKey: String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onSearchBarClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onOpenDrawerClick: () -> Unit,
    onDockAppClick: (AppEntry) -> Unit,
    onDockAppLongPress: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Frosted Pill Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .bentoGlassTile(
                    opacity = glassOpacity,
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(onClick = onSearchBarClick)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Search apps or web...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onVoiceSearchClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Voice search",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onOpenDrawerClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "All apps",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Frosted Pill 6-Icon Dock
        if (dockApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bentoGlassTile(
                        opacity = glassOpacity,
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockApps.forEach { app ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                onClick = { onDockAppClick(app) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDockAppLongPress(app)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIconImage(
                            packageName = app.packageName,
                            label = app.label,
                            getCachedIcon = getCachedIcon,
                            loadIcon = loadIcon,
                            themedIcons = themedIcons,
                            iconPackKey = iconPackKey,
                            size = 42.dp
                        )
                    }
                }
            }
        }
    }
}
