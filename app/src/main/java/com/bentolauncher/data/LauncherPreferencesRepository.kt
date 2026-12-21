package com.bentolauncher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bentolauncher.model.DrawerSortMode
import com.bentolauncher.model.LauncherPrefs
import com.bentolauncher.model.SwipeDownAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bento_launcher_prefs"
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val INITIALIZED = booleanPreferencesKey("initialized")
        val USER_NAME = stringPreferencesKey("user_name")
        val PINNED_HOME = stringPreferencesKey("pinned_home_packages")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val DYNAMIC_USAGE_RANKING = booleanPreferencesKey("dynamic_usage_ranking")
        val THEMED_ICONS = booleanPreferencesKey("themed_icons")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val DRAWER_LIST_MODE = booleanPreferencesKey("drawer_list_mode")
        val DRAWER_SORT_MODE = stringPreferencesKey("drawer_sort_mode")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val SHOW_USAGE_BADGES = booleanPreferencesKey("show_usage_badges")
        val SHOW_WEATHER_STRIP = booleanPreferencesKey("show_weather_strip")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val SHOW_CURRENCY_STRIP = booleanPreferencesKey("show_currency_strip")
        val BASE_CURRENCY = stringPreferencesKey("base_currency")
        val TARGET_CURRENCIES = stringPreferencesKey("target_currencies")
        val WIDGET_IDS = stringPreferencesKey("widget_ids")
        val WIDGET_HEIGHTS = stringPreferencesKey("widget_heights_dp")
        val QUICK_ACTION_LABEL = stringPreferencesKey("quick_action_label")
        val QUICK_ACTION_PACKAGE = stringPreferencesKey("quick_action_package")
        val DISMISS_USAGE_BANNER = booleanPreferencesKey("dismiss_usage_banner")
    }

    val prefsFlow: Flow<LauncherPrefs> = context.launcherDataStore.data.map { prefs ->
        val decodedTargets = decodeList(prefs[Keys.TARGET_CURRENCIES])
            .takeIf { it.isNotEmpty() }
            ?: DEFAULT_TARGET_CURRENCIES

        LauncherPrefs(
            initialized = prefs[Keys.INITIALIZED] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            pinnedHomePackages = decodeList(prefs[Keys.PINNED_HOME]),
            dockPackages = decodeList(prefs[Keys.DOCK_PACKAGES]),
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            dynamicUsageRanking = prefs[Keys.DYNAMIC_USAGE_RANKING] ?: true,
            themedIcons = prefs[Keys.THEMED_ICONS] ?: false,
            iconPackPackage = prefs[Keys.ICON_PACK_PACKAGE] ?: "",
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.28f).coerceIn(0.10f, 0.72f),
            drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(3, 5),
            drawerListMode = prefs[Keys.DRAWER_LIST_MODE] ?: false,
            drawerSortMode = prefs[Keys.DRAWER_SORT_MODE]
                ?.let { runCatching { DrawerSortMode.valueOf(it) }.getOrNull() }
                ?: DrawerSortMode.ALPHABETICAL,
            swipeDownAction = prefs[Keys.SWIPE_DOWN_ACTION]
                ?.let { runCatching { SwipeDownAction.valueOf(it) }.getOrNull() }
                ?: SwipeDownAction.SEARCH,
            use24HourClock = prefs[Keys.USE_24_HOUR_CLOCK] ?: false,
            showUsageBadges = prefs[Keys.SHOW_USAGE_BADGES] ?: true,
            showWeatherStrip = prefs[Keys.SHOW_WEATHER_STRIP] ?: true,
            weatherCity = prefs[Keys.WEATHER_CITY]?.ifBlank { "Bengaluru" } ?: "Bengaluru",
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: false,
            showCurrencyStrip = prefs[Keys.SHOW_CURRENCY_STRIP] ?: true,
            baseCurrency = prefs[Keys.BASE_CURRENCY]?.ifBlank { "USD" } ?: "USD",
            targetCurrencies = decodedTargets.take(MAX_TARGET_CURRENCIES),
            widgetIds = decodeIntList(prefs[Keys.WIDGET_IDS]),
            widgetHeightsDp = decodeIntMap(prefs[Keys.WIDGET_HEIGHTS]),
            quickActionLabel = prefs[Keys.QUICK_ACTION_LABEL] ?: "Quick Action",
            quickActionPackage = prefs[Keys.QUICK_ACTION_PACKAGE] ?: "",
            dismissUsageBanner = prefs[Keys.DISMISS_USAGE_BANNER] ?: false
        )
    }

    suspend fun initializeDefaultsIfNeeded(
        defaultHomePackages: List<String>,
        defaultDockPackages: List<String>
    ) {
        context.launcherDataStore.edit { prefs ->
            if (prefs[Keys.INITIALIZED] != true) {
                prefs[Keys.INITIALIZED] = true
                prefs[Keys.PINNED_HOME] = encodeList(defaultHomePackages.take(MAX_HOME_APPS))
                prefs[Keys.DOCK_PACKAGES] = encodeList(defaultDockPackages.take(MAX_DOCK_APPS))
            }
        }
    }

    suspend fun togglePinHome(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.PINNED_HOME]).toMutableList()
            if (packageName in current) {
                current.remove(packageName)
            } else if (current.size < MAX_HOME_APPS) {
                current.add(packageName)
            } else {
                current[current.lastIndex] = packageName
            }
            prefs[Keys.PINNED_HOME] = encodeList(current)
        }
    }

    suspend fun setPinnedHomePackages(packages: List<String>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PINNED_HOME] = encodeList(packages.distinct().take(MAX_HOME_APPS))
        }
    }

    suspend fun toggleDockApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeList(prefs[Keys.DOCK_PACKAGES]).toMutableList()
            if (packageName in current) {
                current.remove(packageName)
            } else if (current.size < MAX_DOCK_APPS) {
                current.add(packageName)
            } else {
                current[current.lastIndex] = packageName
            }
            prefs[Keys.DOCK_PACKAGES] = encodeList(current)
        }
    }

    suspend fun toggleHiddenApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val hidden = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            if (packageName in hidden) {
                hidden.remove(packageName)
            } else {
                hidden.add(packageName)
                val home = decodeList(prefs[Keys.PINNED_HOME]).filterNot { it == packageName }
                val dock = decodeList(prefs[Keys.DOCK_PACKAGES]).filterNot { it == packageName }
                prefs[Keys.PINNED_HOME] = encodeList(home)
                prefs[Keys.DOCK_PACKAGES] = encodeList(dock)
            }
            prefs[Keys.HIDDEN_PACKAGES] = hidden
        }
    }

    suspend fun setUserName(name: String) {
        context.launcherDataStore.edit { it[Keys.USER_NAME] = name.trim().take(28) }
    }

    suspend fun setDynamicUsageRanking(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.DYNAMIC_USAGE_RANKING] = enabled }
    }

    suspend fun setThemedIcons(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.THEMED_ICONS] = enabled }
    }

    suspend fun setIconPackPackage(packageName: String) {
        context.launcherDataStore.edit { it[Keys.ICON_PACK_PACKAGE] = packageName.trim() }
    }

    suspend fun setGlassOpacity(opacity: Float) {
        context.launcherDataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.10f, 0.72f) }
    }

    suspend fun setDrawerColumns(columns: Int) {
        context.launcherDataStore.edit { it[Keys.DRAWER_COLUMNS] = columns.coerceIn(3, 5) }
    }

    suspend fun setDrawerListMode(listMode: Boolean) {
        context.launcherDataStore.edit { it[Keys.DRAWER_LIST_MODE] = listMode }
    }

    suspend fun setDrawerSortMode(mode: DrawerSortMode) {
        context.launcherDataStore.edit { it[Keys.DRAWER_SORT_MODE] = mode.name }
    }

    suspend fun setSwipeDownAction(action: SwipeDownAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_DOWN_ACTION] = action.name }
    }

    suspend fun setUse24HourClock(use24Hour: Boolean) {
        context.launcherDataStore.edit { it[Keys.USE_24_HOUR_CLOCK] = use24Hour }
    }

    suspend fun setShowUsageBadges(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_USAGE_BADGES] = show }
    }

    suspend fun setShowWeatherStrip(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_WEATHER_STRIP] = show }
    }

    suspend fun setWeatherCity(city: String) {
        context.launcherDataStore.edit { it[Keys.WEATHER_CITY] = city.trim().take(48) }
    }

    suspend fun setUseFahrenheit(useFahrenheit: Boolean) {
        context.launcherDataStore.edit { it[Keys.USE_FAHRENHEIT] = useFahrenheit }
    }

    suspend fun setShowCurrencyStrip(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_CURRENCY_STRIP] = show }
    }

    suspend fun setBaseCurrency(code: String) {
        context.launcherDataStore.edit { it[Keys.BASE_CURRENCY] = code.trim().uppercase().take(3) }
    }

    suspend fun setTargetCurrencies(codes: List<String>) {
        context.launcherDataStore.edit { prefs ->
            val cleaned = codes.map { it.trim().uppercase() }
                .filter { it.length == 3 }
                .distinct()
                .take(MAX_TARGET_CURRENCIES)
            prefs[Keys.TARGET_CURRENCIES] = encodeList(cleaned.ifEmpty { DEFAULT_TARGET_CURRENCIES })
        }
    }

    suspend fun setQuickAction(label: String, packageName: String) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.QUICK_ACTION_LABEL] = label.trim().ifEmpty { "Quick Action" }.take(24)
            prefs[Keys.QUICK_ACTION_PACKAGE] = packageName.trim()
        }
    }

    suspend fun setDismissUsageBanner(dismissed: Boolean) {
        context.launcherDataStore.edit { it[Keys.DISMISS_USAGE_BANNER] = dismissed }
    }

    suspend fun addWidgetId(widgetId: Int, defaultHeightDp: Int = 180) {
        context.launcherDataStore.edit { prefs ->
            val ids = decodeIntList(prefs[Keys.WIDGET_IDS]).toMutableList()
            if (widgetId !in ids) {
                ids.add(widgetId)
            }
            val heights = decodeIntMap(prefs[Keys.WIDGET_HEIGHTS]).toMutableMap()
            heights.putIfAbsent(widgetId, defaultHeightDp.coerceIn(96, 360))
            prefs[Keys.WIDGET_IDS] = encodeIntList(ids)
            prefs[Keys.WIDGET_HEIGHTS] = encodeIntMap(heights)
        }
    }

    suspend fun removeWidgetId(widgetId: Int) {
        context.launcherDataStore.edit { prefs ->
            val ids = decodeIntList(prefs[Keys.WIDGET_IDS]).filterNot { it == widgetId }
            val heights = decodeIntMap(prefs[Keys.WIDGET_HEIGHTS]).toMutableMap()
            heights.remove(widgetId)
            prefs[Keys.WIDGET_IDS] = encodeIntList(ids)
            prefs[Keys.WIDGET_HEIGHTS] = encodeIntMap(heights)
        }
    }

    suspend fun updateWidgetHeight(widgetId: Int, heightDp: Int) {
        context.launcherDataStore.edit { prefs ->
            val heights = decodeIntMap(prefs[Keys.WIDGET_HEIGHTS]).toMutableMap()
            heights[widgetId] = heightDp.coerceIn(96, 360)
            prefs[Keys.WIDGET_HEIGHTS] = encodeIntMap(heights)
        }
    }

    companion object {
        const val MAX_HOME_APPS = 12 // 2 Large + 4 Medium + 6 Small
        const val MAX_DOCK_APPS = 6
        const val MAX_TARGET_CURRENCIES = 4
        val DEFAULT_TARGET_CURRENCIES = listOf("INR", "EUR", "GBP", "JPY")
        private const val DELIMITER = "\u001F"

        private fun encodeList(items: List<String>): String = items.joinToString(DELIMITER)
        private fun decodeList(raw: String?): List<String> =
            raw?.split(DELIMITER)?.filter { it.isNotBlank() } ?: emptyList()

        private fun encodeIntList(items: List<Int>): String = items.joinToString(",")
        private fun decodeIntList(raw: String?): List<Int> =
            raw?.split(",")?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()

        private fun encodeIntMap(map: Map<Int, Int>): String =
            map.entries.joinToString(",") { "${it.key}:${it.value}" }

        private fun decodeIntMap(raw: String?): Map<Int, Int> =
            raw?.split(",")
                ?.mapNotNull { entry ->
                    val parts = entry.split(":")
                    if (parts.size == 2) {
                        val k = parts[0].trim().toIntOrNull()
                        val v = parts[1].trim().toIntOrNull()
                        if (k != null && v != null) k to v else null
                    } else null
                }?.toMap() ?: emptyMap()
    }
}
