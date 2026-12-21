package com.bentolauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.bentolauncher.data.UsageTracker
import com.bentolauncher.model.AppEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: AppEntry,
    isPinnedHome: Boolean,
    isInDock: Boolean,
    isHidden: Boolean,
    themedIcons: Boolean,
    loadIcon: (String) -> ImageBitmap?,
    onTogglePinHome: () -> Unit,
    onToggleDock: () -> Unit,
    onSetQuickAction: () -> Unit,
    onToggleHide: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141A26),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            // App identity header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconImage(
                    packageName = app.packageName,
                    label = app.label,
                    loadIcon = loadIcon,
                    themedIcons = themedIcons,
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    val usage = UsageTracker.formatUsageDuration(app.usageMillisToday)
                    Text(
                        text = if (usage.isNotEmpty()) "$usage today · ${app.packageName}" else app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
            Spacer(modifier = Modifier.height(4.dp))

            MenuActionRow(
                icon = Icons.Rounded.PushPin,
                label = if (isPinnedHome) "Remove from Bento Home" else "Pin to Bento Home",
                onClick = {
                    onTogglePinHome()
                    onDismiss()
                }
            )
            MenuActionRow(
                icon = Icons.Rounded.Dock,
                label = if (isInDock) "Remove from Dock" else "Pin to Dock",
                onClick = {
                    onToggleDock()
                    onDismiss()
                }
            )
            MenuActionRow(
                icon = Icons.Rounded.Bolt,
                label = "Set as Bento Quick Action Tile",
                onClick = {
                    onSetQuickAction()
                    onDismiss()
                }
            )
            MenuActionRow(
                icon = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                label = if (isHidden) "Unhide App" else "Hide App",
                onClick = {
                    onToggleHide()
                    onDismiss()
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = Color.White.copy(alpha = 0.10f)
            )

            MenuActionRow(
                icon = Icons.Rounded.Info,
                label = "App Info",
                onClick = {
                    onAppInfo()
                    onDismiss()
                }
            )
            if (!app.isSystemApp) {
                MenuActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Uninstall",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        onUninstall()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
internal fun MenuActionRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = tint
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.62f)
                )
            }
        }
    }
}
