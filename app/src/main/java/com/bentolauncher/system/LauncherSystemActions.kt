package com.bentolauncher.system

import android.annotation.SuppressLint
import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.speech.RecognizerIntent
import android.widget.Toast
import com.bentolauncher.model.AppEntry

object LauncherSystemActions {

    fun launchApp(context: Context, app: AppEntry): Boolean {
        val launcherApps =
            context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        if (launcherApps != null) {
            val started = runCatching {
                launcherApps.startMainActivity(
                    ComponentName(app.packageName, app.activityName),
                    Process.myUserHandle(),
                    null,
                    null
                )
                true
            }.getOrDefault(false)
            if (started) return true
        }

        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun launchPackage(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafely(context, intent)
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun uninstallApp(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun openClockAlarms(context: Context) {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(context, intent)) {
            val fallback = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startSafely(context, fallback)
        }
    }

    fun openCalendar(context: Context) {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        android.content.ContentUris.appendId(builder, System.currentTimeMillis())
        val intent = Intent(Intent.ACTION_VIEW, builder.build()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(context, intent)) {
            val fallback = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startSafely(context, fallback)
        }
    }

    fun openWallpaperPicker(context: Context) {
        val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, Intent.createChooser(intent, "Choose wallpaper").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun openHomeLauncherSettings(context: Context) {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(context, intent)) {
            startSafely(context, Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun openWebSearch(context: Context, query: String) {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(context, intent)) {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startSafely(context, browserIntent)
        }
    }

    fun openVoiceSearch(context: Context) {
        val intent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!startSafely(context, intent)) {
            openGoogleDiscoverOrSearch(context)
        }
    }

    fun openGoogleDiscoverOrSearch(context: Context) {
        val googleAppIntent = context.packageManager.getLaunchIntentForPackage(
            "com.google.android.googlequicksearchbox"
        )
        if (googleAppIntent != null) {
            googleAppIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (startSafely(context, googleAppIntent)) return
        }
        openWebSearch(context, "")
    }

    fun openWeatherApp(context: Context, city: String) {
        val weatherPackages = listOf(
            "com.sec.android.daemonapp",
            "com.google.android.apps.weather",
            "com.miui.weather2",
            "net.oneplus.weather",
            "com.accuweather.android"
        )
        for (pkg in weatherPackages) {
            if (launchPackage(context, pkg)) return
        }
        openWebSearch(context, "weather $city")
    }

    fun openCurrencyConverter(context: Context, baseCurrency: String, firstTarget: String) {
        val target = firstTarget.ifBlank { "EUR" }
        openWebSearch(context, "1 $baseCurrency to $target")
    }

    fun lockScreenOrPrompt(context: Context) {
        if (!BentoAccessibilityService.lockScreen()) {
            Toast.makeText(
                context,
                "Enable 'Bento Launcher Gestures' in Accessibility to double-tap lock",
                Toast.LENGTH_LONG
            ).show()
            openAccessibilitySettings(context)
        }
    }

    @SuppressLint("WrongConstant")
    fun expandNotificationShade(context: Context) {
        if (BentoAccessibilityService.expandNotifications()) return
        val expanded = runCatching {
            val statusBarService = context.getSystemService("statusbar")
            val clazz = Class.forName("android.app.StatusBarManager")
            val method = clazz.getMethod("expandNotificationsPanel")
            method.invoke(statusBarService)
            true
        }.getOrDefault(false)
        if (!expanded) {
            Toast.makeText(
                context,
                "Enable 'Bento Launcher Gestures' in Accessibility for swipe-down notifications",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun startSafely(context: Context, intent: Intent): Boolean =
        runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
}
