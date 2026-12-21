package com.bentolauncher

import com.bentolauncher.data.SearchEngine
import com.bentolauncher.data.SystemStatus
import com.bentolauncher.model.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchEngineTest {

    private val sampleApps = listOf(
        AppEntry("com.google.android.gm", "Main", "Gmail", usageMillisToday = 1000L),
        AppEntry("com.google.android.apps.maps", "Main", "Google Maps", usageMillisToday = 5000L),
        AppEntry("com.spotify.music", "Main", "Spotify", usageMillisToday = 9000L),
        AppEntry("com.whatsapp", "Main", "WhatsApp", usageMillisToday = 2000L),
        AppEntry("org.chess", "Main", "Chess", usageMillisToday = 100L),
        AppEntry("com.google.android.apps.photos", "Main", "Google Photos", usageMillisToday = 500L)
    )

    @Test
    fun exactAndPrefixMatchesRankAboveSubstringAndFuzzy() {
        val results = SearchEngine.search(sampleApps, "gm")
        assertEquals("Gmail", results.first().label)
    }

    @Test
    fun wordBoundaryPrefixMatchesSecondWord() {
        val results = SearchEngine.search(sampleApps, "maps")
        assertEquals(listOf("Google Maps"), results.map { it.label })
    }

    @Test
    fun fuzzySubsequenceFindsApp() {
        val results = SearchEngine.search(sampleApps, "wsa")
        assertEquals(listOf("WhatsApp"), results.map { it.label })
    }

    @Test
    fun emptyQueryReturnsOriginalOrder() {
        val results = SearchEngine.search(sampleApps, "   ")
        assertEquals(sampleApps, results)
    }

    @Test
    fun greetingsReflectTimeOfDay() {
        assertEquals("Good morning", SystemStatus.greetingForHour(7))
        assertEquals("Good afternoon", SystemStatus.greetingForHour(14))
        assertEquals("Good evening", SystemStatus.greetingForHour(19))
        assertEquals("Good night", SystemStatus.greetingForHour(23))
        assertEquals("Good night", SystemStatus.greetingForHour(2))
        assertEquals("Good evening, Alex", SystemStatus(hour24 = 19).greeting("Alex"))
    }
}
