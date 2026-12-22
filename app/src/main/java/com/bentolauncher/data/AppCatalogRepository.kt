package com.bentolauncher.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.IconPackInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class AppCatalogRepository(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val launcherApps =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val iconPackManager = IconPackManager(context)

    // Large cache so scrolling through 200-400 apps never evicts or re-decodes icons
    private val iconCache = LruCache<String, ImageBitmap>(450)
    private val activityInfoByPackage = ConcurrentHashMap<String, LauncherActivityInfo>()
    private val activityNameByPackage = ConcurrentHashMap<String, String>()

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    @Volatile
    private var activeIconPackPkg: String = ""
    private var prewarmJob: Job? = null

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            evictIconsForPackage(packageName)
            refreshApps()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            refreshApps()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            evictIconsForPackage(packageName)
            refreshApps()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            refreshApps()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            refreshApps()
        }
    }

    private var registered = false

    fun startObserving() {
        if (!registered) {
            runCatching { launcherApps.registerCallback(callback) }
            registered = true
        }
        refreshApps()
    }

    fun stopObserving() {
        prewarmJob?.cancel()
        if (registered) {
            runCatching { launcherApps.unregisterCallback(callback) }
            registered = false
        }
    }

    fun setActiveIconPack(iconPackPackage: String) {
        val trimmed = iconPackPackage.trim()
        if (trimmed == activeIconPackPkg) return
        activeIconPackPkg = trimmed
        iconPackManager.setActiveIconPack(trimmed)
        iconCache.evictAll()
        prewarmIcons(_apps.value)
    }

    fun refreshApps() {
        scope.launch(Dispatchers.IO) {
            val myPackage = context.packageName
            val activities = runCatching {
                launcherApps.getActivityList(null, Process.myUserHandle())
            }.getOrNull().orEmpty()

            activityInfoByPackage.clear()
            activityNameByPackage.clear()

            val loaded = activities
                .filter { it.applicationInfo.packageName != myPackage }
                .distinctBy { it.applicationInfo.packageName }
                .map { info ->
                    val pkg = info.applicationInfo.packageName
                    val cls = info.componentName.className
                    activityInfoByPackage[pkg] = info
                    activityNameByPackage[pkg] = cls
                    val flags = info.applicationInfo.flags
                    val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    AppEntry(
                        packageName = pkg,
                        activityName = cls,
                        label = info.label.toString().trim().ifEmpty { pkg },
                        isSystemApp = isSystem
                    )
                }
                .sortedBy { it.label.lowercase() }

            _apps.value = loaded
            _iconPacks.value = iconPackManager.discoverInstalledIconPacks()
            prewarmIcons(loaded)
        }
    }

    /**
     * Fast O(1) synchronous memory cache lookup so Compose never flashes placeholders
     * or spawns coroutines while scrolling cached items.
     */
    fun getCachedIcon(packageName: String): ImageBitmap? {
        return iconCache.get("$activeIconPackPkg|$packageName")
    }

    fun loadIcon(packageName: String): ImageBitmap? {
        val packSnapshot = activeIconPackPkg
        val cacheKey = "$packSnapshot|$packageName"
        iconCache.get(cacheKey)?.let { return it }

        val activityName = activityNameByPackage[packageName] ?: ""
        val customDrawable = if (packSnapshot.isNotEmpty()) {
            iconPackManager.loadIconFromActivePack(packageName, activityName)
        } else {
            null
        }

        val drawable: Drawable = customDrawable ?: runCatching {
            val cachedInfo = activityInfoByPackage[packageName]
            cachedInfo?.getBadgedIcon(0) ?: context.packageManager.getApplicationIcon(packageName)
        }.getOrNull() ?: return null

        val bitmap = drawableToBitmap(drawable, ICON_SIZE_PX)
        val imageBitmap = bitmap.asImageBitmap()
        iconCache.put(cacheKey, imageBitmap)
        return imageBitmap
    }

    /**
     * Background icon pre-warming so opening & scrolling the app drawer is instant at 120Hz.
     */
    private fun prewarmIcons(apps: List<AppEntry>) {
        if (apps.isEmpty()) return
        prewarmJob?.cancel()
        prewarmJob = scope.launch(Dispatchers.IO) {
            for (app in apps) {
                if (!isActive) break
                if (getCachedIcon(app.packageName) == null) {
                    loadIcon(app.packageName)
                }
            }
        }
    }

    private fun evictIconsForPackage(packageName: String) {
        iconCache.remove("$activeIconPackPkg|$packageName")
        iconCache.remove("|$packageName")
    }

    /**
     * Picks sensible first-run dock & home defaults from the user's actually installed apps.
     */
    fun suggestInitialSetup(installed: List<AppEntry>): Pair<List<String>, List<String>> {
        if (installed.isEmpty()) return emptyList<String>() to emptyList()

        val byPkg = installed.associateBy { it.packageName }
        fun findMatching(vararg hints: String): String? {
            for (hint in hints) {
                installed.firstOrNull {
                    it.packageName.contains(hint, ignoreCase = true) ||
                        it.label.equals(hint, ignoreCase = true)
                }?.let { return it.packageName }
            }
            return null
        }

        val preferredDock = listOfNotNull(
            findMatching("dialer", "phone", "contacts.dialer"),
            findMatching("messaging", "messages", "mms", "whatsapp"),
            findMatching("camera"),
            findMatching("chrome", "browser", "firefox", "brave"),
            findMatching("calculator"),
            findMatching("contacts")
        ).distinct().toMutableList()

        for (app in installed) {
            if (preferredDock.size >= LauncherPreferencesRepository.MAX_DOCK_APPS) break
            if (app.packageName !in preferredDock) preferredDock.add(app.packageName)
        }

        val dockSet = preferredDock.toSet()
        val preferredHome = listOfNotNull(
            findMatching("youtube", "spotify", "music"),
            findMatching("gmail", "mail", "outlook"),
            findMatching("calendar"),
            findMatching("photos", "gallery"),
            findMatching("maps"),
            findMatching("vending", "play store"),
            findMatching("settings"),
            findMatching("notes", "keep"),
            findMatching("clock", "deskclock"),
            findMatching("files", "documents")
        ).distinct().filter { it in byPkg && it !in dockSet }.toMutableList()

        for (app in installed) {
            if (preferredHome.size >= 10) break
            if (app.packageName !in preferredHome && app.packageName !in dockSet) {
                preferredHome.add(app.packageName)
            }
        }

        return preferredHome to preferredDock
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        private const val ICON_SIZE_PX = 128
    }
}
