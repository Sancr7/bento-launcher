package com.bentolauncher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.DrawerSortMode
import com.bentolauncher.model.SwipeDownAction
import com.bentolauncher.system.LauncherSystemActions
import com.bentolauncher.ui.LauncherViewModel
import com.bentolauncher.ui.components.AppContextMenuSheet
import com.bentolauncher.ui.components.AppDrawerOverlay
import com.bentolauncher.ui.components.BentoAppGrid
import com.bentolauncher.ui.components.BentoHeader
import com.bentolauncher.ui.components.BentoSettingsSheet
import com.bentolauncher.ui.components.BentoWidgetsSection
import com.bentolauncher.ui.components.CurrencyPickerSheet
import com.bentolauncher.ui.components.HiddenAppsSheet
import com.bentolauncher.ui.components.HomeCustomizationSheet
import com.bentolauncher.ui.components.IconPackPickerSheet
import com.bentolauncher.ui.components.ManageHomeAppsSheet
import com.bentolauncher.ui.components.SearchAndDock
import com.bentolauncher.ui.components.WidgetPickerSheet
import com.bentolauncher.ui.theme.BentoLauncherTheme
import com.bentolauncher.widgets.LauncherAppWidgetHost
import com.bentolauncher.widgets.WidgetProviderItem
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private lateinit var widgetHost: LauncherAppWidgetHost

    private var pendingWidgetId: Int? = null
    private var pendingWidgetInfo: AppWidgetProviderInfo? = null
    private var pendingWidgetHeightDp: Int = 180

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val info = pendingWidgetInfo
        if (result.resultCode == Activity.RESULT_OK && widgetId != null && info != null) {
            configureOrFinalizeWidget(widgetId, info, pendingWidgetHeightDp)
        } else {
            widgetId?.let { widgetHost.deleteWidgetId(it) }
            clearPendingWidget()
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != null) {
            viewModel.addWidgetId(widgetId, pendingWidgetHeightDp)
        } else {
            widgetId?.let { widgetHost.deleteWidgetId(it) }
        }
        clearPendingWidget()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        widgetHost = LauncherAppWidgetHost(applicationContext)

        setContent {
            BentoLauncherTheme {
                BentoLauncherRoot(
                    viewModel = viewModel,
                    widgetHost = widgetHost,
                    onRequestAddWidget = { item -> startWidgetAddition(item) },
                    onRemoveWidget = { widgetId ->
                        widgetHost.deleteWidgetId(widgetId)
                        viewModel.removeWidgetId(widgetId)
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumeLauncher()
    }

    override fun onStop() {
        super.onStop()
        widgetHost.stopListening()
    }

    private fun startWidgetAddition(item: WidgetProviderItem) {
        val widgetId = widgetHost.allocateWidgetId()
        pendingWidgetId = widgetId
        pendingWidgetInfo = item.providerInfo
        pendingWidgetHeightDp = item.defaultHeightDp

        val allowed = widgetHost.tryBindWidget(widgetId, item.providerInfo)
        if (allowed) {
            configureOrFinalizeWidget(widgetId, item.providerInfo, item.defaultHeightDp)
        } else {
            bindWidgetLauncher.launch(widgetHost.createBindIntent(widgetId, item.providerInfo))
        }
    }

    private fun configureOrFinalizeWidget(
        widgetId: Int,
        info: AppWidgetProviderInfo,
        heightDp: Int
    ) {
        if (info.configure != null) {
            val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            runCatching {
                configureWidgetLauncher.launch(configureIntent)
            }.onFailure {
                viewModel.addWidgetId(widgetId, heightDp)
                clearPendingWidget()
            }
        } else {
            viewModel.addWidgetId(widgetId, heightDp)
            clearPendingWidget()
        }
    }

    private fun clearPendingWidget() {
        pendingWidgetId = null
        pendingWidgetInfo = null
    }
}

@Composable
private fun BentoLauncherRoot(
    viewModel: LauncherViewModel,
    widgetHost: LauncherAppWidgetHost,
    onRequestAddWidget: (WidgetProviderItem) -> Unit,
    onRemoveWidget: (Int) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsState()

    var drawerVisible by remember { mutableStateOf(false) }
    var autoFocusSearch by remember { mutableStateOf(false) }
    var widgetEditMode by remember { mutableStateOf(false) }

    var contextMenuApp by remember { mutableStateOf<AppEntry?>(null) }
    var showHomeMenu by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showManageHomeApps by remember { mutableStateOf(false) }
    var showHiddenApps by remember { mutableStateOf(false) }
    var showIconPackPicker by remember { mutableStateOf(false) }
    var currencyPickerMode by remember { mutableStateOf<Boolean?>(null) } // true = base, false = targets
    var showSettings by remember { mutableStateOf(false) }

    val activeIconPackLabel = remember(uiState.prefs.iconPackPackage, uiState.installedIconPacks) {
        if (uiState.prefs.iconPackPackage.isEmpty()) {
            "System Default"
        } else {
            uiState.installedIconPacks
                .firstOrNull { it.packageName == uiState.prefs.iconPackPackage }
                ?.label ?: uiState.prefs.iconPackPackage
        }
    }

    BackHandler(enabled = true) {
        when {
            contextMenuApp != null -> contextMenuApp = null
            currencyPickerMode != null -> currencyPickerMode = null
            showIconPackPicker -> showIconPackPicker = false
            showSettings -> showSettings = false
            showWidgetPicker -> showWidgetPicker = false
            showManageHomeApps -> showManageHomeApps = false
            showHiddenApps -> showHiddenApps = false
            showHomeMenu -> showHomeMenu = false
            widgetEditMode -> widgetEditMode = false
            drawerVisible -> {
                drawerVisible = false
                viewModel.clearSearchQuery()
            }
        }
    }

    fun openDrawer(focusSearch: Boolean) {
        autoFocusSearch = focusSearch
        drawerVisible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.24f),
                        Color.Black.copy(alpha = 0.12f),
                        Color.Black.copy(alpha = 0.42f)
                    )
                )
            )
            .pointerInput(uiState.prefs.swipeDownAction, widgetEditMode) {
                detectTapGestures(
                    onDoubleTap = {
                        LauncherSystemActions.lockScreenOrPrompt(context)
                    },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (widgetEditMode) {
                            widgetEditMode = false
                        } else {
                            showHomeMenu = true
                        }
                    }
                )
            }
            .pointerInput(uiState.prefs.swipeDownAction) {
                var dragX = 0f
                var dragY = 0f
                var handled = false
                detectDragGestures(
                    onDragStart = {
                        dragX = 0f
                        dragY = 0f
                        handled = false
                    },
                    onDrag = { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                        if (!handled) {
                            val threshold = 92f
                            if (abs(dragY) > abs(dragX) && abs(dragY) > threshold) {
                                handled = true
                                if (dragY < 0f) {
                                    openDrawer(focusSearch = false)
                                } else {
                                    when (uiState.prefs.swipeDownAction) {
                                        SwipeDownAction.SEARCH -> openDrawer(focusSearch = true)
                                        SwipeDownAction.NOTIFICATIONS ->
                                            LauncherSystemActions.expandNotificationShade(context)
                                    }
                                }
                            } else if (abs(dragX) > abs(dragY) && dragX > threshold * 1.25f) {
                                handled = true
                                LauncherSystemActions.openGoogleDiscoverOrSearch(context)
                            }
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                BentoHeader(
                    status = uiState.systemStatus,
                    userName = uiState.prefs.userName,
                    use24HourClock = uiState.prefs.use24HourClock,
                    showWeatherStrip = uiState.prefs.showWeatherStrip,
                    weatherCity = uiState.prefs.weatherCity,
                    weather = uiState.weather,
                    showCurrencyStrip = uiState.prefs.showCurrencyStrip,
                    baseCurrency = uiState.prefs.baseCurrency,
                    currency = uiState.currency,
                    hasUsagePermission = uiState.hasUsagePermission,
                    dynamicUsageRanking = uiState.prefs.dynamicUsageRanking,
                    dismissUsageBanner = uiState.prefs.dismissUsageBanner,
                    totalScreenTimeTodayMs = uiState.totalScreenTimeTodayMs,
                    glassOpacity = uiState.prefs.glassOpacity,
                    onClockClick = { LauncherSystemActions.openClockAlarms(context) },
                    onDateClick = { LauncherSystemActions.openCalendar(context) },
                    onWeatherClick = {
                        LauncherSystemActions.openWeatherApp(
                            context,
                            uiState.weather?.cityName ?: uiState.prefs.weatherCity
                        )
                    },
                    onCurrencyClick = {
                        LauncherSystemActions.openCurrencyConverter(
                            context,
                            uiState.prefs.baseCurrency,
                            uiState.prefs.targetCurrencies.firstOrNull() ?: "EUR"
                        )
                    },
                    onRequestUsageAccess = { LauncherSystemActions.openUsageAccessSettings(context) },
                    onDismissUsageBanner = { viewModel.dismissUsageBanner() },
                    onOpenSettings = { showHomeMenu = true }
                )

                if (widgetEditMode) {
                    TextButton(
                        onClick = { widgetEditMode = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Done editing widgets")
                    }
                }

                BentoWidgetsSection(
                    widgetIds = uiState.prefs.widgetIds,
                    widgetHeightsDp = uiState.prefs.widgetHeightsDp,
                    widgetHost = widgetHost,
                    glassOpacity = uiState.prefs.glassOpacity,
                    editMode = widgetEditMode,
                    onResizeWidget = { id, h -> viewModel.updateWidgetHeight(id, h) },
                    onRemoveWidget = onRemoveWidget
                )

                BentoAppGrid(
                    slots = uiState.bentoSlots,
                    quickActionLabel = uiState.prefs.quickActionLabel,
                    quickActionApp = uiState.quickActionApp,
                    glassOpacity = uiState.prefs.glassOpacity,
                    themedIcons = uiState.prefs.themedIcons,
                    iconPackKey = uiState.prefs.iconPackPackage,
                    showUsageBadges = uiState.prefs.showUsageBadges,
                    loadIcon = { pkg -> viewModel.loadAppIcon(pkg) },
                    onAppClick = { app -> LauncherSystemActions.launchApp(context, app) },
                    onAppLongPress = { app -> contextMenuApp = app },
                    onQuickActionClick = {
                        uiState.quickActionApp?.let { LauncherSystemActions.launchApp(context, it) }
                    },
                    onQuickActionLongPress = { showSettings = true },
                    onAddAppsClick = { showManageHomeApps = true }
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            SearchAndDock(
                dockApps = uiState.dockApps,
                glassOpacity = uiState.prefs.glassOpacity,
                themedIcons = uiState.prefs.themedIcons,
                iconPackKey = uiState.prefs.iconPackPackage,
                loadIcon = { pkg -> viewModel.loadAppIcon(pkg) },
                onSearchBarClick = { openDrawer(focusSearch = true) },
                onVoiceSearchClick = { LauncherSystemActions.openVoiceSearch(context) },
                onOpenDrawerClick = { openDrawer(focusSearch = false) },
                onDockAppClick = { app -> LauncherSystemActions.launchApp(context, app) },
                onDockAppLongPress = { app -> contextMenuApp = app }
            )
        }

        AnimatedVisibility(
            visible = drawerVisible,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            AppDrawerOverlay(
                apps = uiState.visibleDrawerApps,
                hiddenCount = uiState.hiddenApps.size,
                searchQuery = uiState.searchQuery,
                autoFocusSearch = autoFocusSearch,
                columns = uiState.prefs.drawerColumns,
                listMode = uiState.prefs.drawerListMode,
                sortMode = uiState.prefs.drawerSortMode,
                themedIcons = uiState.prefs.themedIcons,
                iconPackKey = uiState.prefs.iconPackPackage,
                showUsageBadges = uiState.prefs.showUsageBadges,
                loadIcon = { pkg -> viewModel.loadAppIcon(pkg) },
                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                onWebSearch = { q ->
                    LauncherSystemActions.openWebSearch(context, q)
                    drawerVisible = false
                    viewModel.clearSearchQuery()
                },
                onToggleListMode = { viewModel.setDrawerListMode(!uiState.prefs.drawerListMode) },
                onToggleSortMode = {
                    val next = if (uiState.prefs.drawerSortMode == DrawerSortMode.ALPHABETICAL) {
                        DrawerSortMode.MOST_USED
                    } else {
                        DrawerSortMode.ALPHABETICAL
                    }
                    viewModel.setDrawerSortMode(next)
                },
                onOpenHiddenApps = { showHiddenApps = true },
                onAppClick = { app ->
                    LauncherSystemActions.launchApp(context, app)
                    drawerVisible = false
                    viewModel.clearSearchQuery()
                },
                onAppLongPress = { app -> contextMenuApp = app },
                onClose = {
                    drawerVisible = false
                    viewModel.clearSearchQuery()
                }
            )
        }
    }

    contextMenuApp?.let { app ->
        AppContextMenuSheet(
            app = app,
            isPinnedHome = app.packageName in uiState.prefs.pinnedHomePackages,
            isInDock = app.packageName in uiState.prefs.dockPackages,
            isHidden = app.packageName in uiState.prefs.hiddenPackages,
            themedIcons = uiState.prefs.themedIcons,
            loadIcon = { pkg -> viewModel.loadAppIcon(pkg) },
            onTogglePinHome = { viewModel.togglePinHome(app.packageName) },
            onToggleDock = { viewModel.toggleDockApp(app.packageName) },
            onSetQuickAction = { viewModel.setQuickAction("+ ${app.label}", app.packageName) },
            onToggleHide = { viewModel.toggleHiddenApp(app.packageName) },
            onAppInfo = { LauncherSystemActions.openAppInfo(context, app.packageName) },
            onUninstall = { LauncherSystemActions.uninstallApp(context, app.packageName) },
            onDismiss = { contextMenuApp = null }
        )
    }

    if (showHomeMenu) {
        HomeCustomizationSheet(
            hasWidgets = uiState.prefs.widgetIds.isNotEmpty(),
            widgetEditMode = widgetEditMode,
            hiddenCount = uiState.hiddenApps.size,
            activeIconPackLabel = activeIconPackLabel,
            onAddWidget = { showWidgetPicker = true },
            onToggleWidgetEditMode = { widgetEditMode = !widgetEditMode },
            onManageHomeApps = { showManageHomeApps = true },
            onManageHiddenApps = { showHiddenApps = true },
            onOpenIconPackPicker = { showIconPackPicker = true },
            onOpenWallpaper = { LauncherSystemActions.openWallpaperPicker(context) },
            onOpenDefaultHome = { LauncherSystemActions.openHomeLauncherSettings(context) },
            onOpenSettings = { showSettings = true },
            onDismiss = { showHomeMenu = false }
        )
    }

    if (showWidgetPicker) {
        WidgetPickerSheet(
            onWidgetSelected = onRequestAddWidget,
            onDismiss = { showWidgetPicker = false }
        )
    }

    if (showManageHomeApps) {
        ManageHomeAppsSheet(
            allApps = uiState.allApps.filterNot { it.packageName in uiState.prefs.hiddenPackages },
            initialPinnedPackages = uiState.prefs.pinnedHomePackages,
            themedIcons = uiState.prefs.themedIcons,
            loadIcon = { pkg -> viewModel.loadAppIcon(pkg) },
            onSave = { selected -> viewModel.setPinnedHomePackages(selected) },
            onDismiss = { showManageHomeApps = false }
        )
    }

    if (showHiddenApps) {
        HiddenAppsSheet(
            hiddenApps = uiState.hiddenApps,
            themedIcons = uiState.prefs.themedIcons,
            loadIcon = { pkg -> viewModel.loadAppIcon(pkg) },
            onUnhide = { pkg -> viewModel.toggleHiddenApp(pkg) },
            onDismiss = { showHiddenApps = false }
        )
    }

    if (showIconPackPicker) {
        IconPackPickerSheet(
            installedPacks = uiState.installedIconPacks,
            selectedPackPackage = uiState.prefs.iconPackPackage,
            loadIcon = { pkg -> viewModel.loadAppIcon(pkg) },
            onSelectPack = { pkg -> viewModel.setIconPackPackage(pkg) },
            onDismiss = { showIconPackPicker = false }
        )
    }

    currencyPickerMode?.let { isBaseMode ->
        CurrencyPickerSheet(
            selectBaseMode = isBaseMode,
            initialBase = uiState.prefs.baseCurrency,
            initialTargets = uiState.prefs.targetCurrencies,
            onSaveBase = { code -> viewModel.setBaseCurrency(code) },
            onSaveTargets = { codes -> viewModel.setTargetCurrencies(codes) },
            onDismiss = { currencyPickerMode = null }
        )
    }

    if (showSettings) {
        BentoSettingsSheet(
            prefs = uiState.prefs,
            hasUsagePermission = uiState.hasUsagePermission,
            activeIconPackLabel = activeIconPackLabel,
            onSetUserName = { viewModel.setUserName(it) },
            onSetShowWeatherStrip = { viewModel.setShowWeatherStrip(it) },
            onSetWeatherCity = { viewModel.setWeatherCity(it) },
            onSetUseFahrenheit = { viewModel.setUseFahrenheit(it) },
            onRefreshWeatherNow = { viewModel.refreshWeather(forceRefresh = true) },
            onSetShowCurrencyStrip = { viewModel.setShowCurrencyStrip(it) },
            onOpenBaseCurrencyPicker = { currencyPickerMode = true },
            onOpenTargetCurrencyPicker = { currencyPickerMode = false },
            onRefreshCurrencyNow = { viewModel.refreshCurrency(forceRefresh = true) },
            onOpenIconPackPicker = { showIconPackPicker = true },
            onSetDynamicUsageRanking = { viewModel.setDynamicUsageRanking(it) },
            onRefreshUsageNow = { viewModel.refreshUsageStats(forceRefresh = true) },
            onOpenUsageAccess = { LauncherSystemActions.openUsageAccessSettings(context) },
            onSetShowUsageBadges = { viewModel.setShowUsageBadges(it) },
            onSetThemedIcons = { viewModel.setThemedIcons(it) },
            onSetGlassOpacity = { viewModel.setGlassOpacity(it) },
            onSetUse24HourClock = { viewModel.setUse24HourClock(it) },
            onSetDrawerColumns = { viewModel.setDrawerColumns(it) },
            onSetSwipeDownAction = { viewModel.setSwipeDownAction(it) },
            onSetQuickActionLabel = { label ->
                viewModel.setQuickAction(label, uiState.prefs.quickActionPackage)
            },
            onClearQuickAction = { viewModel.setQuickAction("Quick Action", "") },
            onOpenAccessibilitySettings = { LauncherSystemActions.openAccessibilitySettings(context) },
            onDismiss = { showSettings = false }
        )
    }
}
