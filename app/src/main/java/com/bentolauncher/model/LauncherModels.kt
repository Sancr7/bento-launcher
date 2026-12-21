package com.bentolauncher.model

import androidx.compose.runtime.Immutable

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val usageMillisToday: Long = 0L,
    val isSystemApp: Boolean = false
) {
    val componentKey: String
        get() = "$packageName/$activityName"

    val sectionLetter: Char
        get() {
            val first = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (first in 'A'..'Z') first else '#'
        }
}

enum class BentoTier {
    LARGE,
    MEDIUM,
    SMALL
}

@Immutable
data class BentoSlot(
    val app: AppEntry,
    val tier: BentoTier
)

enum class SwipeDownAction(val displayName: String) {
    SEARCH("Instant App Search"),
    NOTIFICATIONS("Expand Notification Shade")
}

enum class DrawerSortMode(val displayName: String) {
    ALPHABETICAL("A–Z"),
    MOST_USED("Most Used")
}

@Immutable
data class WeatherSnapshot(
    val cityName: String,
    val tempDisplay: Int,
    val feelsLikeDisplay: Int,
    val conditionLabel: String,
    val unitSymbol: String,
    val fetchedAtMillis: Long
) {
    val summaryLine: String
        get() = "$tempDisplay$unitSymbol $conditionLabel in $cityName · feels like $feelsLikeDisplay$unitSymbol"
}

@Immutable
data class CurrencyConversionItem(
    val code: String,
    val formattedValue: String
)

@Immutable
data class CurrencySnapshot(
    val baseCurrency: String,
    val items: List<CurrencyConversionItem>,
    val fetchedAtMillis: Long
)

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String
)

@Immutable
data class LauncherPrefs(
    val initialized: Boolean = false,
    val userName: String = "",
    val pinnedHomePackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val dynamicUsageRanking: Boolean = true,
    val themedIcons: Boolean = false,
    val iconPackPackage: String = "",
    val glassOpacity: Float = 0.28f,
    val drawerColumns: Int = 4,
    val drawerListMode: Boolean = false,
    val drawerSortMode: DrawerSortMode = DrawerSortMode.ALPHABETICAL,
    val swipeDownAction: SwipeDownAction = SwipeDownAction.SEARCH,
    val use24HourClock: Boolean = false,
    val showUsageBadges: Boolean = true,
    val showWeatherStrip: Boolean = true,
    val weatherCity: String = "Bengaluru",
    val useFahrenheit: Boolean = false,
    val showCurrencyStrip: Boolean = true,
    val baseCurrency: String = "USD",
    val targetCurrencies: List<String> = listOf("INR", "EUR", "GBP", "JPY"),
    val widgetIds: List<Int> = emptyList(),
    val widgetHeightsDp: Map<Int, Int> = emptyMap(),
    val quickActionLabel: String = "Quick Action",
    val quickActionPackage: String = "",
    val dismissUsageBanner: Boolean = false
)
