package com.bentolauncher.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import com.bentolauncher.data.LauncherPreferencesRepository
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.LauncherPrefs
import com.bentolauncher.model.SwipeDownAction
import com.bentolauncher.system.BentoAccessibilityService
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCustomizationSheet(
    hasWidgets: Boolean,
    widgetEditMode: Boolean,
    hiddenCount: Int,
    activeIconPackLabel: String,
    onAddWidget: () -> Unit,
    onToggleWidgetEditMode: () -> Unit,
    onManageHomeApps: () -> Unit,
    onManageHiddenApps: () -> Unit,
    onOpenIconPackPicker: () -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    onOpenSettings: () -> Unit,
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
            Text(
                text = "Customize Bento Home",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            MenuActionRow(
                icon = Icons.Rounded.Widgets,
                label = "Add Widget",
                subtitle = "Place live Android widgets in Bento frames",
                onClick = {
                    onDismiss()
                    onAddWidget()
                }
            )
            if (hasWidgets) {
                MenuActionRow(
                    icon = Icons.Rounded.Tune,
                    label = if (widgetEditMode) "Done Editing Widgets" else "Resize / Remove Widgets",
                    subtitle = "Toggle widget height & delete controls",
                    onClick = {
                        onToggleWidgetEditMode()
                        onDismiss()
                    }
                )
            }
            MenuActionRow(
                icon = Icons.Rounded.Apps,
                label = "Manage Bento Home Apps",
                subtitle = "Choose up to ${LauncherPreferencesRepository.MAX_HOME_APPS} apps for your single-page grid",
                onClick = {
                    onDismiss()
                    onManageHomeApps()
                }
            )
            MenuActionRow(
                icon = Icons.Rounded.VisibilityOff,
                label = "Hidden Apps ($hiddenCount)",
                subtitle = "View or restore apps hidden from the drawer",
                onClick = {
                    onDismiss()
                    onManageHiddenApps()
                }
            )
            MenuActionRow(
                icon = Icons.Rounded.Tune,
                label = "Icon Pack",
                subtitle = activeIconPackLabel,
                onClick = {
                    onDismiss()
                    onOpenIconPackPicker()
                }
            )
            MenuActionRow(
                icon = Icons.Rounded.Wallpaper,
                label = "Wallpaper & Style",
                subtitle = "Change system wallpaper & Material You colors",
                onClick = {
                    onDismiss()
                    onOpenWallpaper()
                }
            )
            MenuActionRow(
                icon = Icons.Rounded.Home,
                label = "Set as Default Home App",
                subtitle = "Open Android Default Home settings",
                onClick = {
                    onDismiss()
                    onOpenDefaultHome()
                }
            )
            MenuActionRow(
                icon = Icons.Rounded.Settings,
                label = "Bento Launcher Settings",
                subtitle = "Weather, currency rates, usage ranking, gestures, clock",
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageHomeAppsSheet(
    allApps: List<AppEntry>,
    initialPinnedPackages: List<String>,
    themedIcons: Boolean,
    loadIcon: (String) -> ImageBitmap?,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selected = remember(initialPinnedPackages) {
        mutableStateListOf<String>().apply { addAll(initialPinnedPackages) }
    }

    val filtered = remember(allApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141A26),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.80f)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Bento Home Apps", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        "${selected.size} / ${LauncherPreferencesRepository.MAX_HOME_APPS} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Button(onClick = {
                    onSave(selected.toList())
                    onDismiss()
                }) {
                    Text("Save")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter apps...", color = Color.White.copy(alpha = 0.5f)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color(0xFF1D2535),
                    unfocusedContainerColor = Color(0xFF1D2535)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isChecked = app.packageName in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isChecked) {
                                    selected.remove(app.packageName)
                                } else if (selected.size < LauncherPreferencesRepository.MAX_HOME_APPS) {
                                    selected.add(app.packageName)
                                }
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            packageName = app.packageName,
                            label = app.label,
                            loadIcon = loadIcon,
                            themedIcons = themedIcons,
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    if (app.packageName !in selected &&
                                        selected.size < LauncherPreferencesRepository.MAX_HOME_APPS
                                    ) {
                                        selected.add(app.packageName)
                                    }
                                } else {
                                    selected.remove(app.packageName)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenAppsSheet(
    hiddenApps: List<AppEntry>,
    themedIcons: Boolean,
    loadIcon: (String) -> ImageBitmap?,
    onUnhide: (String) -> Unit,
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
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text("Hidden Apps", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(modifier = Modifier.height(10.dp))

            if (hiddenApps.isEmpty()) {
                Text(
                    text = "No apps are hidden. Long-press any app to hide it from the drawer and search.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                hiddenApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            packageName = app.packageName,
                            label = app.label,
                            loadIcon = loadIcon,
                            themedIcons = themedIcons,
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onUnhide(app.packageName) }) {
                            Text("Unhide")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoSettingsSheet(
    prefs: LauncherPrefs,
    hasUsagePermission: Boolean,
    activeIconPackLabel: String,
    onSetUserName: (String) -> Unit,
    onSetShowWeatherStrip: (Boolean) -> Unit,
    onSetWeatherCity: (String) -> Unit,
    onSetUseFahrenheit: (Boolean) -> Unit,
    onRefreshWeatherNow: () -> Unit,
    onSetShowCurrencyStrip: (Boolean) -> Unit,
    onOpenBaseCurrencyPicker: () -> Unit,
    onOpenTargetCurrencyPicker: () -> Unit,
    onRefreshCurrencyNow: () -> Unit,
    onOpenIconPackPicker: () -> Unit,
    onSetDynamicUsageRanking: (Boolean) -> Unit,
    onRefreshUsageNow: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onSetShowUsageBadges: (Boolean) -> Unit,
    onSetThemedIcons: (Boolean) -> Unit,
    onSetGlassOpacity: (Float) -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetDrawerColumns: (Int) -> Unit,
    onSetSwipeDownAction: (SwipeDownAction) -> Unit,
    onSetQuickActionLabel: (String) -> Unit,
    onClearQuickAction: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    var cityInput by remember(prefs.weatherCity) { mutableStateOf(prefs.weatherCity) }
    var quickLabelInput by remember(prefs.quickActionLabel) { mutableStateOf(prefs.quickActionLabel) }
    val accessibilityActive = remember { BentoAccessibilityService.isConnected() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141A26),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Bento Launcher Settings", style = MaterialTheme.typography.titleLarge, color = Color.White)

            // Personalization: Greeting Name
            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    onSetUserName(it)
                },
                label = { Text("Greeting name (optional)") },
                placeholder = { Text("e.g. Alex") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Action Tile Label (when configured)
            if (prefs.quickActionPackage.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quickLabelInput,
                        onValueChange = {
                            quickLabelInput = it
                            onSetQuickActionLabel(it)
                        },
                        label = { Text("Quick Action tile label") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearQuickAction) {
                        Text("Remove")
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Live Weather Strip
            SettingToggleRow(
                title = "Live weather strip",
                subtitle = "Hourly Open-Meteo weather summary beside battery % (tap opens Weather)",
                checked = prefs.showWeatherStrip,
                onCheckedChange = onSetShowWeatherStrip
            )
            if (prefs.showWeatherStrip) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("Weather city") },
                        placeholder = { Text("e.g. Bengaluru, London, Lagos") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        onSetWeatherCity(cityInput)
                        onRefreshWeatherNow()
                    }) {
                        Text("Apply")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !prefs.useFahrenheit,
                        onClick = { onSetUseFahrenheit(false) },
                        label = { Text("°C Celsius") }
                    )
                    FilterChip(
                        selected = prefs.useFahrenheit,
                        onClick = { onSetUseFahrenheit(true) },
                        label = { Text("°F Fahrenheit") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = onRefreshWeatherNow,
                        label = { Text("Refresh") },
                        leadingIcon = {
                            androidx.compose.material3.Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.width(16.dp)
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Live Currency Converter Strip
            SettingToggleRow(
                title = "Live currency converter strip",
                subtitle = "Hourly rates for 160+ currencies (tap opens Google converter)",
                checked = prefs.showCurrencyStrip,
                onCheckedChange = onSetShowCurrencyStrip
            )
            if (prefs.showCurrencyStrip) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = true,
                        onClick = onOpenBaseCurrencyPicker,
                        label = { Text("Base: ${prefs.baseCurrency}") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = onOpenTargetCurrencyPicker,
                        label = { Text("Targets: ${prefs.targetCurrencies.joinToString("/")}") }
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = onRefreshCurrencyNow,
                    label = { Text("Refresh rates now") },
                    leadingIcon = {
                        androidx.compose.material3.Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.width(16.dp)
                        )
                    }
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Dynamic Usage Ranking
            SettingToggleRow(
                title = "Usage-based Bento sizing",
                subtitle = "Hourly re-ranking promotes top 2 apps to 2×2 tiles (resets daily at 4:00 AM)",
                checked = prefs.dynamicUsageRanking,
                onCheckedChange = onSetDynamicUsageRanking
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = hasUsagePermission,
                    onClick = onOpenUsageAccess,
                    label = { Text(if (hasUsagePermission) "Usage Access Granted" else "Grant Usage Access") },
                    leadingIcon = {
                        androidx.compose.material3.Icon(
                            Icons.Rounded.QueryStats,
                            contentDescription = null,
                            modifier = Modifier.width(16.dp)
                        )
                    }
                )
                if (hasUsagePermission) {
                    FilterChip(
                        selected = false,
                        onClick = onRefreshUsageNow,
                        label = { Text("Refresh now") },
                        leadingIcon = {
                            androidx.compose.material3.Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.width(16.dp)
                            )
                        }
                    )
                }
            }

            SettingToggleRow(
                title = "Show screen-time badges",
                subtitle = "Display today's duration (e.g. 1h 36m) inside Bento tiles",
                checked = prefs.showUsageBadges,
                onCheckedChange = onSetShowUsageBadges
            )

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Look, Icon Pack & Material You
            MenuActionRow(
                icon = Icons.Rounded.Tune,
                label = "Icon Pack",
                subtitle = activeIconPackLabel,
                onClick = onOpenIconPackPicker
            )

            SettingToggleRow(
                title = "Themed monochrome icons",
                subtitle = "Blend app icons with Material You dynamic accents",
                checked = prefs.themedIcons,
                onCheckedChange = onSetThemedIcons
            )

            SettingToggleRow(
                title = "24-hour clock",
                subtitle = "Use 24-hour format for the DotGothic16 clock",
                checked = prefs.use24HourClock,
                onCheckedChange = onSetUse24HourClock
            )

            Column {
                Text(
                    text = "Glass tile opacity (${(prefs.glassOpacity * 100).roundToInt()}%)",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Slider(
                    value = prefs.glassOpacity,
                    onValueChange = onSetGlassOpacity,
                    valueRange = 0.12f..0.68f
                )
            }

            // Drawer Columns
            Column {
                Text("App drawer grid columns", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 4, 5).forEach { cols ->
                        FilterChip(
                            selected = prefs.drawerColumns == cols,
                            onClick = { onSetDrawerColumns(cols) },
                            label = { Text("$cols columns") }
                        )
                    }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

            // Gestures
            Column {
                Text("Swipe down on home screen", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SwipeDownAction.entries.forEach { action ->
                        FilterChip(
                            selected = prefs.swipeDownAction == action,
                            onClick = { onSetSwipeDownAction(action) },
                            label = { Text(action.displayName) }
                        )
                    }
                }
            }

            MenuActionRow(
                icon = Icons.Rounded.AccessibilityNew,
                label = if (accessibilityActive) "Double-tap to lock is active" else "Enable double-tap to lock screen",
                subtitle = "Optional Accessibility gesture service (never reads screen content)",
                onClick = onOpenAccessibilitySettings
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
