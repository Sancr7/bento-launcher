package com.bentolauncher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bentolauncher.data.UsageTracker
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.BentoSlot
import com.bentolauncher.model.BentoTier
import com.bentolauncher.ui.theme.bentoGlassTile

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BentoAppGrid(
    slots: List<BentoSlot>,
    quickActionLabel: String,
    quickActionApp: AppEntry?,
    glassOpacity: Float,
    themedIcons: Boolean,
    iconPackKey: String,
    showUsageBadges: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onQuickActionClick: () -> Unit,
    onQuickActionLongPress: () -> Unit,
    onAddAppsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val largeSlots = slots.filter { it.tier == BentoTier.LARGE }
    val mediumSlots = slots.filter { it.tier == BentoTier.MEDIUM }
    val smallSlots = slots.filter { it.tier == BentoTier.SMALL }

    if (slots.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp)
                .bentoGlassTile(opacity = glassOpacity, shape = RoundedCornerShape(24.dp))
                .combinedClickable(
                    onClick = onAddAppsClick,
                    onLongClick = onAddAppsClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add home apps",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap to pin apps to your Bento grid",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tier 1: Large 2x2 hero tiles (top 2 apps of the day)
        if (largeSlots.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                largeSlots.forEachIndexed { idx, slot ->
                    LargeBentoTile(
                        app = slot.app,
                        isPrimaryLeader = idx == 0 && slot.app.usageMillisToday > 0L,
                        glassOpacity = glassOpacity,
                        themedIcons = themedIcons,
                        iconPackKey = iconPackKey,
                        showUsageBadge = showUsageBadges,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onClick = { onAppClick(slot.app) },
                        onLongPress = { onAppLongPress(slot.app) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (largeSlots.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Tier 2: Medium 2x1 wide tiles (next 4 apps) + optional Quick Action Bento Tile
        val mediumRows = mediumSlots.chunked(2)
        mediumRows.forEachIndexed { rowIdx, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { slot ->
                    MediumBentoTile(
                        app = slot.app,
                        glassOpacity = glassOpacity,
                        themedIcons = themedIcons,
                        iconPackKey = iconPackKey,
                        showUsageBadge = showUsageBadges,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onClick = { onAppClick(slot.app) },
                        onLongPress = { onAppLongPress(slot.app) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    if (quickActionApp != null && rowIdx == mediumRows.lastIndex) {
                        QuickActionBentoTile(
                            label = quickActionLabel,
                            app = quickActionApp,
                            glassOpacity = glassOpacity,
                            onClick = onQuickActionClick,
                            onLongPress = onQuickActionLongPress,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Full-width Quick Action tile if medium rows were completely filled and user set one
        if (quickActionApp != null && mediumSlots.size % 2 == 0) {
            QuickActionBentoTile(
                label = quickActionLabel,
                app = quickActionApp,
                glassOpacity = glassOpacity,
                onClick = onQuickActionClick,
                onLongPress = onQuickActionLongPress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Tier 3: Small 1x1 compact row (remaining pinned apps, up to 6)
        if (smallSlots.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                smallSlots.forEach { slot ->
                    SmallBentoTile(
                        app = slot.app,
                        glassOpacity = glassOpacity,
                        themedIcons = themedIcons,
                        iconPackKey = iconPackKey,
                        getCachedIcon = getCachedIcon,
                        loadIcon = loadIcon,
                        onClick = { onAppClick(slot.app) },
                        onLongPress = { onAppLongPress(slot.app) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LargeBentoTile(
    app: AppEntry,
    isPrimaryLeader: Boolean,
    glassOpacity: Float,
    themedIcons: Boolean,
    iconPackKey: String,
    showUsageBadge: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val usageLabel = if (showUsageBadge) UsageTracker.formatUsageDuration(app.usageMillisToday) else ""

    Box(
        modifier = modifier
            .height(124.dp)
            .bentoGlassTile(
                opacity = glassOpacity,
                shape = RoundedCornerShape(24.dp),
                accentHighlight = isPrimaryLeader
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(14.dp)
    ) {
        if (usageLabel.isNotEmpty()) {
            Text(
                text = usageLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalArrangement = Arrangement.Center
        ) {
            AppIconImage(
                packageName = app.packageName,
                label = app.label,
                getCachedIcon = getCachedIcon,
                loadIcon = loadIcon,
                themedIcons = themedIcons,
                iconPackKey = iconPackKey,
                size = 48.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediumBentoTile(
    app: AppEntry,
    glassOpacity: Float,
    themedIcons: Boolean,
    iconPackKey: String,
    showUsageBadge: Boolean,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val usageLabel = if (showUsageBadge) UsageTracker.formatUsageDuration(app.usageMillisToday) else ""

    Row(
        modifier = modifier
            .height(64.dp)
            .bentoGlassTile(
                opacity = glassOpacity,
                shape = RoundedCornerShape(20.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconImage(
            packageName = app.packageName,
            label = app.label,
            getCachedIcon = getCachedIcon,
            loadIcon = loadIcon,
            themedIcons = themedIcons,
            iconPackKey = iconPackKey,
            size = 36.dp
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (usageLabel.isNotEmpty()) {
                Text(
                    text = usageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.62f),
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickActionBentoTile(
    label: String,
    app: AppEntry,
    glassOpacity: Float,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .height(54.dp)
            .bentoGlassTile(
                opacity = glassOpacity,
                shape = RoundedCornerShape(18.dp),
                accentHighlight = true
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "· ${app.label}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.68f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmallBentoTile(
    app: AppEntry,
    glassOpacity: Float,
    themedIcons: Boolean,
    iconPackKey: String,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: (String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .height(58.dp)
            .bentoGlassTile(
                opacity = glassOpacity,
                shape = RoundedCornerShape(16.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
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
            size = 34.dp
        )
    }
}
