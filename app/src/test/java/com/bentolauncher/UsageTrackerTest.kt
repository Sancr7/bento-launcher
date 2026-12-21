package com.bentolauncher

import com.bentolauncher.data.UsageTracker
import com.bentolauncher.model.AppEntry
import com.bentolauncher.model.BentoTier
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class UsageTrackerTest {

    @Test
    fun resetWindowBefore4amUsesPreviousDay4am() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 12, 21, 2, 30, 0, 0, zone).toInstant().toEpochMilli()
        val expected = ZonedDateTime.of(2026, 12, 20, 4, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, UsageTracker.computeResetWindowStartMillis(now, zone))
    }

    @Test
    fun resetWindowAfter4amUsesSameDay4am() {
        val zone = ZoneId.of("UTC")
        val now = ZonedDateTime.of(2026, 12, 21, 11, 15, 0, 0, zone).toInstant().toEpochMilli()
        val expected = ZonedDateTime.of(2026, 12, 21, 4, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, UsageTracker.computeResetWindowStartMillis(now, zone))
    }

    @Test
    fun formatUsageDurationHandlesEdgeCases() {
        assertEquals("", UsageTracker.formatUsageDuration(0L))
        assertEquals("<1m", UsageTracker.formatUsageDuration(TimeUnit.SECONDS.toMillis(30)))
        assertEquals("27m", UsageTracker.formatUsageDuration(TimeUnit.MINUTES.toMillis(27)))
        assertEquals("1h", UsageTracker.formatUsageDuration(TimeUnit.HOURS.toMillis(1)))
        assertEquals("1h 36m", UsageTracker.formatUsageDuration(TimeUnit.MINUTES.toMillis(96)))
    }

    @Test
    fun rankAppsForBentoPromotesTopTwoToLargeAndNextFourToMedium() {
        val apps = (1..10).map { i ->
            AppEntry(
                packageName = "com.example.app$i",
                activityName = "Main",
                label = "App $i"
            )
        }
        val usage = mapOf(
            "com.example.app7" to TimeUnit.MINUTES.toMillis(96),
            "com.example.app4" to TimeUnit.MINUTES.toMillis(45),
            "com.example.app9" to TimeUnit.MINUTES.toMillis(20),
            "com.example.app2" to TimeUnit.MINUTES.toMillis(10)
        )

        val slots = UsageTracker.rankAppsForBento(
            pinnedApps = apps,
            usageByPackage = usage,
            dynamicRanking = true
        )

        assertEquals(10, slots.size)
        assertEquals("com.example.app7", slots[0].app.packageName)
        assertEquals(BentoTier.LARGE, slots[0].tier)
        assertEquals("com.example.app4", slots[1].app.packageName)
        assertEquals(BentoTier.LARGE, slots[1].tier)

        assertEquals("com.example.app9", slots[2].app.packageName)
        assertEquals(BentoTier.MEDIUM, slots[2].tier)
        assertEquals("com.example.app2", slots[3].app.packageName)
        assertEquals(BentoTier.MEDIUM, slots[3].tier)
        assertEquals(BentoTier.MEDIUM, slots[5].tier)

        assertEquals(BentoTier.SMALL, slots[6].tier)
        assertEquals(BentoTier.SMALL, slots[9].tier)
    }

    @Test
    fun rankAppsForBentoPreservesPinnedOrderWhenDynamicDisabled() {
        val apps = listOf(
            AppEntry("pkg.a", "Main", "Alpha"),
            AppEntry("pkg.b", "Main", "Beta"),
            AppEntry("pkg.c", "Main", "Gamma")
        )
        val usage = mapOf("pkg.c" to TimeUnit.HOURS.toMillis(3))

        val slots = UsageTracker.rankAppsForBento(apps, usage, dynamicRanking = false)
        assertEquals(listOf("pkg.a", "pkg.b", "pkg.c"), slots.map { it.app.packageName })
    }
}
