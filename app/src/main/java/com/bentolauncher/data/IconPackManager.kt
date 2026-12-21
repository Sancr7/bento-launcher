package com.bentolauncher.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import com.bentolauncher.model.IconPackInfo
import org.xmlpull.v1.XmlPullParser

data class ParsedAppFilter(
    val byComponent: Map<String, String>,
    val byPackage: Map<String, String>
)

class IconPackManager(private val context: Context) {

    @Volatile
    private var loadedPackageName: String = ""

    @Volatile
    private var loadedResources: Resources? = null

    @Volatile
    private var loadedFilter: ParsedAppFilter = ParsedAppFilter(emptyMap(), emptyMap())

    fun discoverInstalledIconPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        val found = linkedMapOf<String, IconPackInfo>()

        for (action in ICON_PACK_ACTIONS) {
            val resolveInfos = runCatching {
                pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
            }.getOrNull().orEmpty()

            for (info in resolveInfos) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || pkg in found) continue
                val label = runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo).toString().trim()
                }.getOrDefault(pkg)
                found[pkg] = IconPackInfo(packageName = pkg, label = label.ifEmpty { pkg })
            }
        }

        return found.values.sortedBy { it.label.lowercase() }
    }

    @Synchronized
    fun setActiveIconPack(iconPackPackage: String) {
        val trimmed = iconPackPackage.trim()
        if (trimmed == loadedPackageName) return

        loadedPackageName = trimmed
        if (trimmed.isEmpty()) {
            loadedResources = null
            loadedFilter = ParsedAppFilter(emptyMap(), emptyMap())
            return
        }

        val res = runCatching {
            context.packageManager.getResourcesForApplication(trimmed)
        }.getOrNull()

        loadedResources = res
        loadedFilter = if (res != null) loadAppFilter(res, trimmed) else ParsedAppFilter(emptyMap(), emptyMap())
    }

    @SuppressLint("DiscouragedApi")
    fun loadIconFromActivePack(packageName: String, activityName: String): Drawable? {
        val packPkg = loadedPackageName
        val res = loadedResources
        if (packPkg.isEmpty() || res == null) return null

        val componentKey = "$packageName/$activityName"
        val drawableName = loadedFilter.byComponent[componentKey]
            ?: loadedFilter.byPackage[packageName]
            ?: return null

        val resId = res.getIdentifier(drawableName, "drawable", packPkg)
        if (resId == 0) return null

        return runCatching {
            ResourcesCompat.getDrawable(res, resId, null)
        }.getOrNull()
    }

    @SuppressLint("DiscouragedApi")
    private fun loadAppFilter(res: Resources, packPkg: String): ParsedAppFilter {
        // 1) Try res/xml/appfilter.xml
        val xmlResId = res.getIdentifier("appfilter", "xml", packPkg)
        if (xmlResId != 0) {
            runCatching {
                val parser: XmlResourceParser = res.getXml(xmlResId)
                return parseFromXmlPullParser(parser)
            }
        }

        // 2) Fallback: assets/appfilter.xml
        return runCatching {
            res.assets.open("appfilter.xml").bufferedReader().use { reader ->
                parseAppFilterXmlText(reader.readText())
            }
        }.getOrDefault(ParsedAppFilter(emptyMap(), emptyMap()))
    }

    private fun parseFromXmlPullParser(parser: XmlPullParser): ParsedAppFilter {
        val byComponent = mutableMapOf<String, String>()
        val byPackage = mutableMapOf<String, String>()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val componentAttr = parser.getAttributeValue(null, "component")
                val drawableAttr = parser.getAttributeValue(null, "drawable")
                recordMapping(componentAttr, drawableAttr, byComponent, byPackage)
            }
            eventType = parser.next()
        }
        return ParsedAppFilter(byComponent = byComponent, byPackage = byPackage)
    }

    companion object {
        private val ICON_PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.anddoes.launcher.THEME"
        )

        private val ITEM_TAG_REGEX = Regex("<item\\b([^>]*)/?>")
        private val COMPONENT_ATTR_REGEX = Regex("component\\s*=\\s*[\"']([^\"']+)[\"']")
        private val DRAWABLE_ATTR_REGEX = Regex("drawable\\s*=\\s*[\"']([^\"']+)[\"']")

        /**
         * Pure-Kotlin XML text parser for assets/appfilter.xml (and unit tests).
         */
        fun parseAppFilterXmlText(xmlText: String): ParsedAppFilter {
            val byComponent = mutableMapOf<String, String>()
            val byPackage = mutableMapOf<String, String>()

            for (match in ITEM_TAG_REGEX.findAll(xmlText)) {
                val attrs = match.groupValues[1]
                val component = COMPONENT_ATTR_REGEX.find(attrs)?.groupValues?.getOrNull(1)
                val drawable = DRAWABLE_ATTR_REGEX.find(attrs)?.groupValues?.getOrNull(1)
                recordMapping(component, drawable, byComponent, byPackage)
            }
            return ParsedAppFilter(byComponent = byComponent, byPackage = byPackage)
        }

        internal fun recordMapping(
            componentAttr: String?,
            drawableAttr: String?,
            byComponent: MutableMap<String, String>,
            byPackage: MutableMap<String, String>
        ) {
            if (componentAttr.isNullOrBlank() || drawableAttr.isNullOrBlank()) return
            val inner = componentAttr
                .removePrefix("ComponentInfo{")
                .removeSuffix("}")
                .trim()
            val slashIdx = inner.indexOf('/')
            if (slashIdx <= 0 || slashIdx >= inner.lastIndex) return

            val pkg = inner.substring(0, slashIdx)
            val rawActivity = inner.substring(slashIdx + 1)
            val fullActivity = if (rawActivity.startsWith(".")) "$pkg$rawActivity" else rawActivity
            val cleanDrawable = drawableAttr.trim()

            byComponent["$pkg/$fullActivity"] = cleanDrawable
            byPackage.putIfAbsent(pkg, cleanDrawable)
        }
    }
}
