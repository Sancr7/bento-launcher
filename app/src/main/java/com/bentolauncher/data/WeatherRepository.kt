package com.bentolauncher.data

import android.content.Context
import com.bentolauncher.model.WeatherSnapshot
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class WeatherRepository(context: Context) {

    private val cachePrefs = context.getSharedPreferences("bento_weather_cache", Context.MODE_PRIVATE)

    fun loadCached(expectedCity: String, expectedFahrenheit: Boolean): WeatherSnapshot? {
        val cachedCity = cachePrefs.getString("query_city", null) ?: return null
        val cachedUnit = cachePrefs.getBoolean("use_fahrenheit", false)
        if (!cachedCity.equals(expectedCity.trim(), ignoreCase = true) || cachedUnit != expectedFahrenheit) {
            return null
        }
        val resolvedName = cachePrefs.getString("resolved_name", null) ?: return null
        val condition = cachePrefs.getString("condition", null) ?: return null
        val fetchedAt = cachePrefs.getLong("fetched_at", 0L)
        if (fetchedAt <= 0L) return null

        return WeatherSnapshot(
            cityName = resolvedName,
            tempDisplay = cachePrefs.getInt("temp", 0),
            feelsLikeDisplay = cachePrefs.getInt("feels_like", 0),
            conditionLabel = condition,
            unitSymbol = if (expectedFahrenheit) "°F" else "°",
            fetchedAtMillis = fetchedAt
        )
    }

    /**
     * Fetches current weather for [city] from Open-Meteo (free, no API key required).
     * Respects an hourly cache window unless [forceRefresh] is true.
     */
    fun getWeather(
        city: String,
        useFahrenheit: Boolean,
        forceRefresh: Boolean = false
    ): WeatherSnapshot? {
        val cleanCity = city.trim()
        if (cleanCity.isEmpty()) return null

        val cached = loadCached(cleanCity, useFahrenheit)
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && (now - cached.fetchedAtMillis) < REFRESH_INTERVAL_MS) {
            return cached
        }

        val fetched = runCatching {
            val encoded = URLEncoder.encode(cleanCity, "UTF-8")
            val geoJson = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                ?: return@runCatching null
            val location = parseGeocodingResult(geoJson) ?: return@runCatching null

            val unitParam = if (useFahrenheit) "fahrenheit" else "celsius"
            val forecastUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=${location.latitude}&longitude=${location.longitude}" +
                    "&current=temperature_2m,apparent_temperature,weather_code&temperature_unit=$unitParam"
            val forecastJson = httpGet(forecastUrl) ?: return@runCatching null
            parseForecastResult(
                json = forecastJson,
                cityName = location.name,
                useFahrenheit = useFahrenheit,
                nowMillis = now
            )
        }.getOrNull()

        if (fetched != null) {
            cachePrefs.edit()
                .putString("query_city", cleanCity)
                .putBoolean("use_fahrenheit", useFahrenheit)
                .putString("resolved_name", fetched.cityName)
                .putInt("temp", fetched.tempDisplay)
                .putInt("feels_like", fetched.feelsLikeDisplay)
                .putString("condition", fetched.conditionLabel)
                .putLong("fetched_at", fetched.fetchedAtMillis)
                .apply()
            return fetched
        }

        return cached
    }

    private fun httpGet(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }

    internal data class GeoLocation(
        val name: String,
        val latitude: Double,
        val longitude: Double
    )

    companion object {
        val REFRESH_INTERVAL_MS: Long = TimeUnit.HOURS.toMillis(1)

        private val RESULTS_BLOCK_REGEX = Regex("\"results\"\\s*:\\s*\\[\\s*\\{([^\\}]*)\\}")
        private val CURRENT_BLOCK_REGEX = Regex("\"current\"\\s*:\\s*\\{([^\\}]*)\\}")
        private val NAME_REGEX = Regex("\"name\"\\s*:\\s*\"([^\"]+)\"")
        private val LAT_REGEX = Regex("\"latitude\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        private val LON_REGEX = Regex("\"longitude\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        private val TEMP_REGEX = Regex("\"temperature_2m\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        private val APPARENT_REGEX = Regex("\"apparent_temperature\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
        private val CODE_REGEX = Regex("\"weather_code\"\\s*:\\s*(\\d+)")

        internal fun parseGeocodingResult(json: String): GeoLocation? {
            val block = RESULTS_BLOCK_REGEX.find(json)?.groupValues?.getOrNull(1) ?: return null
            val name = NAME_REGEX.find(block)?.groupValues?.getOrNull(1) ?: return null
            val lat = LAT_REGEX.find(block)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
            val lon = LON_REGEX.find(block)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
            return GeoLocation(name = name, latitude = lat, longitude = lon)
        }

        internal fun parseForecastResult(
            json: String,
            cityName: String,
            useFahrenheit: Boolean,
            nowMillis: Long
        ): WeatherSnapshot? {
            val block = CURRENT_BLOCK_REGEX.find(json)?.groupValues?.getOrNull(1) ?: return null
            val temp = TEMP_REGEX.find(block)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return null
            val feels = APPARENT_REGEX.find(block)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: temp
            val code = CODE_REGEX.find(block)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

            return WeatherSnapshot(
                cityName = cityName,
                tempDisplay = temp.roundToInt(),
                feelsLikeDisplay = feels.roundToInt(),
                conditionLabel = describeWmoCode(code),
                unitSymbol = if (useFahrenheit) "°F" else "°",
                fetchedAtMillis = nowMillis
            )
        }

        fun describeWmoCode(code: Int): String = when (code) {
            0 -> "clear"
            1 -> "mostly clear"
            2 -> "partly cloudy"
            3 -> "overcast"
            45, 48 -> "foggy"
            51, 53, 55, 56, 57 -> "drizzle"
            61, 63, 65, 66, 67 -> "rain"
            71, 73, 75, 77 -> "snow"
            80, 81, 82 -> "showers"
            85, 86 -> "snow showers"
            95, 96, 99 -> "thunderstorm"
            else -> "fair"
        }
    }
}
