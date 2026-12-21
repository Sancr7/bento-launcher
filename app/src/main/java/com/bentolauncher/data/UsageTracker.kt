package com.bentolauncher.data

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.BentoSlot
import com.bentolauncher.model.BentoTier
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class UsageTracker(private val context: Context) {

    @Volatile
    private var cachedUsageByPackage: Map<String, Long> = emptyMap()

    @Volatile
    private var lastRefreshMillis: Long = 0L

    fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * Queries foreground usage since the most recent 4:00 AM daily reset boundary.
     * Cached for 1 hour by default to prevent battery drain.
     */
    fun getUsageTodayByPackage(forceRefresh: Boolean = false): Map<String, Long> {
        if (!hasUsageAccessPermission()) {
            cachedUsageByPackage = emptyMap()
            return emptyMap()
        }

        val now = System.currentTimeMillis()
        if (!forceRefresh && lastRefreshMillis > 0L && (now - lastRefreshMillis) < REFRESH_INTERVAL_MS) {
            return cachedUsageByPackage
        }

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return emptyMap()

        val windowStart = computeResetWindowStartMillis(now)
        val stats = runCatching {
            usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                windowStart,
                now
            )
        }.getOrNull().orEmpty()

        val aggregated = mutableMapOf<String, Long>()
        for (stat in stats) {
            val fg = stat.totalTimeInForeground
            if (fg > 0L && stat.lastTimeUsed >= windowStart) {
                aggregated[stat.packageName] = (aggregated[stat.packageName] ?: 0L) + fg
            }
        }

        cachedUsageByPackage = aggregated
        lastRefreshMillis = now
        return aggregated
    }

    companion object {
        const val DAILY_RESET_HOUR = 4
        val REFRESH_INTERVAL_MS: Long = TimeUnit.HOURS.toMillis(1)

        /**
         * Returns epoch millis of the most recent 4:00 AM boundary in [zoneId].
         * If current time is before 4:00 AM, uses 4:00 AM of the previous day.
         */
        fun computeResetWindowStartMillis(
            nowMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
            resetHour: Int = DAILY_RESET_HOUR
        ): Long {
            val nowZoned = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
            val todayReset = nowZoned.toLocalDate().atTime(resetHour, 0).atZone(zoneId)
            val boundary = if (nowZoned.isBefore(todayReset)) {
                todayReset.minusDays(1)
            } else {
                todayReset
            }
            return boundary.toInstant().toEpochMilli()
        }

        /**
         * Formats screen time into concise labels like "1h 36m", "27m", or "<1m".
         */
        fun formatUsageDuration(millis: Long): String {
            if (millis <= 0L) return ""
            val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(millis)
            if (totalMinutes < 1L) return "<1m"
            val hours = totalMinutes / 60
            val minutes = totalMinutes % 60
            return when {
                hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
                hours > 0 -> "${hours}h"
                else -> "${minutes}m"
            }
        }

        /**
         * Assigns apps into the Bento 3-tier layout:
         * - Slots 0..1 -> LARGE (2x2 hero tiles)
         * - Slots 2..5 -> MEDIUM (2x1 medium tiles)
         * - Slots 6..11 -> SMALL (1x1 compact row)
         *
         * When [dynamicRanking] is enabled and usage data exists, apps re-rank by
         * screen time descending, preserving user pinned order as deterministic tiebreaker.
         */
        fun rankAppsForBento(
            pinnedApps: List<AppEntry>,
            usageByPackage: Map<String, Long>,
            dynamicRanking: Boolean
        ): List<BentoSlot> {
            val enriched = pinnedApps.mapIndexed { index, app ->
                val usage = usageByPackage[app.packageName] ?: app.usageMillisToday
                index to app.copy(usageMillisToday = usage)
            }

            val ordered = if (dynamicRanking && enriched.any { it.second.usageMillisToday > 0L }) {
                enriched
                    .sortedWith(
                        compareByDescending<Pair<Int, AppEntry>> { it.second.usageMillisToday }
                            .thenBy { it.first }
                    )
                    .map { it.second }
            } else {
                enriched.map { it.second }
            }

            return ordered.take(LauncherPreferencesRepository.MAX_HOME_APPS).mapIndexed { idx, app ->
                val tier = when {
                    idx < 2 -> BentoTier.LARGE
                    idx < 6 -> BentoTier.MEDIUM
                    else -> BentoTier.SMALL
                }
                BentoSlot(app = app, tier = tier)
            }
        }
    }
}
