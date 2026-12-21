package com.bentolauncher

import com.bentolauncher.data.CurrencyRepository
import com.bentolauncher.data.IconPackManager
import com.bentolauncher.data.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherCurrencyIconPackTest {

    @Test
    fun parsesOpenMeteoGeocodingAndForecastJson() {
        val geoJson = """
            {"results":[{"id":1277333,"name":"Bengaluru","latitude":12.97194,"longitude":77.59369}]}
        """.trimIndent()
        val loc = WeatherRepository.parseGeocodingResult(geoJson)
        assertNotNull(loc)
        assertEquals("Bengaluru", loc!!.name)
        assertEquals(12.97194, loc.latitude, 0.0001)
        assertEquals(77.59369, loc.longitude, 0.0001)

        val forecastJson = """
            {"current":{"time":"2026-12-21T19:45","temperature_2m":28.6,"apparent_temperature":31.2,"weather_code":0}}
        """.trimIndent()
        val snapshot = WeatherRepository.parseForecastResult(
            json = forecastJson,
            cityName = loc.name,
            useFahrenheit = false,
            nowMillis = 123456L
        )
        assertNotNull(snapshot)
        assertEquals("29° clear in Bengaluru · feels like 31°", snapshot!!.summaryLine)
        assertEquals("thunderstorm", WeatherRepository.describeWmoCode(95))
    }

    @Test
    fun parsesExchangeRatesAndFormatsSmartDecimals() {
        val json = """
            {"result":"success","base_code":"USD","rates":{"USD":1,"INR":84.92,"EUR":0.952,"GBP":0.791,"JPY":154.34,"NGN":1585.6}}
        """.trimIndent()

        val rates = CurrencyRepository.parseRatesJson(json)
        assertEquals(6, rates.size)
        assertEquals(84.92, rates["INR"]!!, 0.001)

        val snapshot = CurrencyRepository.buildSnapshot(
            base = "USD",
            targets = listOf("INR", "EUR", "GBP", "NGN"),
            rates = rates,
            fetchedAtMillis = 999L
        )
        assertNotNull(snapshot)
        assertEquals("₹84.92", snapshot!!.items[0].formattedValue)
        assertEquals("€0.952", snapshot.items[1].formattedValue)
        assertEquals("£0.791", snapshot.items[2].formattedValue)
        assertEquals("₦1,586", snapshot.items[3].formattedValue)
        assertTrue(CurrencyRepository.SUPPORTED_CURRENCIES.size >= 160)
    }

    @Test
    fun parsesAppFilterXmlMappingsWithRelativeActivitiesAndAttributeOrders() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <item component="ComponentInfo{com.whatsapp/com.whatsapp.Main}" drawable="ic_whatsapp" />
                <item drawable="ic_maps" component="ComponentInfo{com.google.android.apps.maps/.MapsActivity}" />
            </resources>
        """.trimIndent()

        val parsed = IconPackManager.parseAppFilterXmlText(xml)
        assertEquals("ic_whatsapp", parsed.byComponent["com.whatsapp/com.whatsapp.Main"])
        assertEquals("ic_whatsapp", parsed.byPackage["com.whatsapp"])
        assertEquals(
            "ic_maps",
            parsed.byComponent["com.google.android.apps.maps/com.google.android.apps.maps.MapsActivity"]
        )
        assertEquals("ic_maps", parsed.byPackage["com.google.android.apps.maps"])
    }
}
