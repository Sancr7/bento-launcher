package com.bentolauncher.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bentolauncher.data.AppCatalogRepository
import com.bentolauncher.data.CurrencyRepository
import com.bentolauncher.data.LauncherPreferencesRepository
import com.bentolauncher.data.SearchEngine
import com.bentolauncher.data.SystemStatus
import com.bentolauncher.data.SystemStatusProvider
import com.bentolauncher.data.UsageTracker
import com.bentolauncher.data.WeatherRepository
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.BentoSlot
import com.bentolauncher.model.CurrencySnapshot
import com.bentolauncher.model.DrawerSortMode
import com.bentolauncher.model.IconPackInfo
import com.bentolauncher.model.LauncherPrefs
import com.bentolauncher.model.SwipeDownAction
import com.bentolauncher.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class LauncherUiState(
    val allApps: List<AppEntry> = emptyList(),
    val visibleDrawerApps: List<AppEntry> = emptyList(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val installedIconPacks: List<IconPackInfo> = emptyList(),
    val bentoSlots: List<BentoSlot> = emptyList(),
    val dockApps: List<AppEntry> = emptyList(),
    val quickActionApp: AppEntry? = null,
    val prefs: LauncherPrefs = LauncherPrefs(),
    val systemStatus: SystemStatus = SystemStatus(),
    val weather: WeatherSnapshot? = null,
    val currency: CurrencySnapshot? = null,
    val searchQuery: String = "",
    val hasUsagePermission: Boolean = false,
    val totalScreenTimeTodayMs: Long = 0L
)

private data class LiveFeedsBundle(
    val usageMap: Map<String, Long>,
    val hasUsagePermission: Boolean,
    val weather: WeatherSnapshot?,
    val currency: CurrencySnapshot?,
    val iconPacks: List<IconPackInfo>
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = LauncherPreferencesRepository(appContext)
    private val catalogRepo = AppCatalogRepository(appContext, viewModelScope)
    private val usageTracker = UsageTracker(appContext)
    private val statusProvider = SystemStatusProvider(appContext)
    private val weatherRepo = WeatherRepository(appContext)
    private val currencyRepo = CurrencyRepository(appContext)

    private val searchQuery = MutableStateFlow("")
    private val usageByPackage = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val hasUsagePermission = MutableStateFlow(false)
    private val weatherState = MutableStateFlow<WeatherSnapshot?>(null)
    private val currencyState = MutableStateFlow<CurrencySnapshot?>(null)

    @Volatile
    private var latestPrefs: LauncherPrefs = LauncherPrefs()

    private val liveFeeds = combine(
        usageByPackage,
        hasUsagePermission,
        weatherState,
        currencyState,
        catalogRepo.iconPacks
    ) { usage, perm, weather, currency, packs ->
        LiveFeedsBundle(usage, perm, weather, currency, packs)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        catalogRepo.apps,
        prefsRepo.prefsFlow,
        statusProvider.observeStatus(),
        searchQuery,
        liveFeeds
    ) { installedApps, prefs, status, query, feeds ->
        latestPrefs = prefs
        catalogRepo.setActiveIconPack(prefs.iconPackPackage)

        if (!prefs.initialized && installedApps.isNotEmpty()) {
            val (defaultHome, defaultDock) = catalogRepo.suggestInitialSetup(installedApps)
            viewModelScope.launch {
                prefsRepo.initializeDefaultsIfNeeded(defaultHome, defaultDock)
            }
        }

        val enrichedApps = installedApps.map { app ->
            app.copy(usageMillisToday = feeds.usageMap[app.packageName] ?: 0L)
        }
        val appByPkg = enrichedApps.associateBy { it.packageName }

        val hiddenSet = prefs.hiddenPackages
        val visibleBase = enrichedApps.filterNot { it.packageName in hiddenSet }
        val hiddenList = enrichedApps.filter { it.packageName in hiddenSet }

        val sortedDrawerBase = when (prefs.drawerSortMode) {
            DrawerSortMode.ALPHABETICAL -> visibleBase.sortedBy { it.label.lowercase() }
            DrawerSortMode.MOST_USED -> visibleBase.sortedWith(
                compareByDescending<AppEntry> { it.usageMillisToday }
                    .thenBy { it.label.lowercase() }
            )
        }
        val filteredDrawer = SearchEngine.search(sortedDrawerBase, query)

        val pinnedApps = prefs.pinnedHomePackages.mapNotNull { pkg ->
            if (pkg in hiddenSet) null else appByPkg[pkg]
        }
        val bentoSlots = UsageTracker.rankAppsForBento(
            pinnedApps = pinnedApps,
            usageByPackage = feeds.usageMap,
            dynamicRanking = prefs.dynamicUsageRanking
        )

        val dockApps = prefs.dockPackages
            .mapNotNull { pkg -> if (pkg in hiddenSet) null else appByPkg[pkg] }
            .take(LauncherPreferencesRepository.MAX_DOCK_APPS)

        val quickActionApp = prefs.quickActionPackage
            .takeIf { it.isNotBlank() }
            ?.let { appByPkg[it] }

        val totalUsage = feeds.usageMap.entries
            .filter { (pkg, _) -> pkg in appByPkg }
            .sumOf { it.value }

        LauncherUiState(
            allApps = enrichedApps,
            visibleDrawerApps = filteredDrawer,
            hiddenApps = hiddenList,
            installedIconPacks = feeds.iconPacks,
            bentoSlots = bentoSlots,
            dockApps = dockApps,
            quickActionApp = quickActionApp,
            prefs = prefs,
            systemStatus = status,
            weather = feeds.weather,
            currency = feeds.currency,
            searchQuery = query,
            hasUsagePermission = feeds.hasUsagePermission,
            totalScreenTimeTodayMs = totalUsage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    init {
        catalogRepo.startObserving()
        refreshUsageStats(forceRefresh = true)

        // Observe weather settings changes
        viewModelScope.launch {
            prefsRepo.prefsFlow
                .map { Triple(it.showWeatherStrip, it.weatherCity, it.useFahrenheit) }
                .distinctUntilChanged()
                .collectLatest { (show, city, useF) ->
                    if (show && city.isNotBlank()) {
                        refreshWeather(city, useF, forceRefresh = false)
                    } else {
                        weatherState.value = null
                    }
                }
        }

        // Observe currency settings changes
        viewModelScope.launch {
            prefsRepo.prefsFlow
                .map { Triple(it.showCurrencyStrip, it.baseCurrency, it.targetCurrencies) }
                .distinctUntilChanged()
                .collectLatest { (show, base, targets) ->
                    if (show && targets.isNotEmpty()) {
                        refreshCurrency(base, targets, forceRefresh = false)
                    } else {
                        currencyState.value = null
                    }
                }
        }
    }

    override fun onCleared() {
        catalogRepo.stopObserving()
        super.onCleared()
    }

    fun onResumeLauncher() {
        refreshUsageStats(forceRefresh = false)
        val prefs = latestPrefs
        if (prefs.showWeatherStrip && prefs.weatherCity.isNotBlank()) {
            refreshWeather(prefs.weatherCity, prefs.useFahrenheit, forceRefresh = false)
        }
        if (prefs.showCurrencyStrip && prefs.targetCurrencies.isNotEmpty()) {
            refreshCurrency(prefs.baseCurrency, prefs.targetCurrencies, forceRefresh = false)
        }
    }

    fun refreshUsageStats(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val granted = usageTracker.hasUsageAccessPermission()
            hasUsagePermission.value = granted
            if (granted) {
                usageByPackage.value = usageTracker.getUsageTodayByPackage(forceRefresh = forceRefresh)
            } else {
                usageByPackage.value = emptyMap()
            }
        }
    }

    fun refreshWeather(
        city: String = latestPrefs.weatherCity,
        useFahrenheit: Boolean = latestPrefs.useFahrenheit,
        forceRefresh: Boolean = true
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            weatherState.value = weatherRepo.getWeather(city, useFahrenheit, forceRefresh = forceRefresh)
        }
    }

    fun refreshCurrency(
        base: String = latestPrefs.baseCurrency,
        targets: List<String> = latestPrefs.targetCurrencies,
        forceRefresh: Boolean = true
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            currencyState.value = currencyRepo.getRates(base, targets, forceRefresh = forceRefresh)
        }
    }

    fun loadAppIcon(packageName: String): ImageBitmap? = catalogRepo.loadIcon(packageName)

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun clearSearchQuery() {
        searchQuery.value = ""
    }

    fun togglePinHome(packageName: String) {
        viewModelScope.launch { prefsRepo.togglePinHome(packageName) }
    }

    fun setPinnedHomePackages(packages: List<String>) {
        viewModelScope.launch { prefsRepo.setPinnedHomePackages(packages) }
    }

    fun toggleDockApp(packageName: String) {
        viewModelScope.launch { prefsRepo.toggleDockApp(packageName) }
    }

    fun toggleHiddenApp(packageName: String) {
        viewModelScope.launch { prefsRepo.toggleHiddenApp(packageName) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { prefsRepo.setUserName(name) }
    }

    fun setDynamicUsageRanking(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDynamicUsageRanking(enabled)
            if (enabled) refreshUsageStats(forceRefresh = true)
        }
    }

    fun setThemedIcons(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setThemedIcons(enabled) }
    }

    fun setIconPackPackage(packageName: String) {
        viewModelScope.launch {
            catalogRepo.setActiveIconPack(packageName)
            prefsRepo.setIconPackPackage(packageName)
        }
    }

    fun setGlassOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setGlassOpacity(opacity) }
    }

    fun setDrawerColumns(columns: Int) {
        viewModelScope.launch { prefsRepo.setDrawerColumns(columns) }
    }

    fun setDrawerListMode(listMode: Boolean) {
        viewModelScope.launch { prefsRepo.setDrawerListMode(listMode) }
    }

    fun setDrawerSortMode(mode: DrawerSortMode) {
        viewModelScope.launch { prefsRepo.setDrawerSortMode(mode) }
    }

    fun setSwipeDownAction(action: SwipeDownAction) {
        viewModelScope.launch { prefsRepo.setSwipeDownAction(action) }
    }

    fun setUse24HourClock(use24Hour: Boolean) {
        viewModelScope.launch { prefsRepo.setUse24HourClock(use24Hour) }
    }

    fun setShowUsageBadges(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowUsageBadges(show) }
    }

    fun setShowWeatherStrip(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowWeatherStrip(show) }
    }

    fun setWeatherCity(city: String) {
        viewModelScope.launch { prefsRepo.setWeatherCity(city) }
    }

    fun setUseFahrenheit(useFahrenheit: Boolean) {
        viewModelScope.launch { prefsRepo.setUseFahrenheit(useFahrenheit) }
    }

    fun setShowCurrencyStrip(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowCurrencyStrip(show) }
    }

    fun setBaseCurrency(code: String) {
        viewModelScope.launch { prefsRepo.setBaseCurrency(code) }
    }

    fun setTargetCurrencies(codes: List<String>) {
        viewModelScope.launch { prefsRepo.setTargetCurrencies(codes) }
    }

    fun setQuickAction(label: String, packageName: String) {
        viewModelScope.launch { prefsRepo.setQuickAction(label, packageName) }
    }

    fun dismissUsageBanner() {
        viewModelScope.launch { prefsRepo.setDismissUsageBanner(true) }
    }

    fun addWidgetId(widgetId: Int, defaultHeightDp: Int) {
        viewModelScope.launch { prefsRepo.addWidgetId(widgetId, defaultHeightDp) }
    }

    fun removeWidgetId(widgetId: Int) {
        viewModelScope.launch { prefsRepo.removeWidgetId(widgetId) }
    }

    fun updateWidgetHeight(widgetId: Int, heightDp: Int) {
        viewModelScope.launch { prefsRepo.updateWidgetHeight(widgetId, heightDp) }
    }
}
