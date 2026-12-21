package com.bentolauncher.data

import android.content.Context
import com.bentolauncher.model.CurrencyConversionItem
import com.bentolauncher.model.CurrencySnapshot
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class CurrencyCatalogEntry(
    val code: String,
    val name: String,
    val symbol: String = ""
)

class CurrencyRepository(context: Context) {

    private val cachePrefs = context.getSharedPreferences("bento_currency_cache", Context.MODE_PRIVATE)

    fun loadCached(baseCurrency: String, targets: List<String>): CurrencySnapshot? {
        val base = baseCurrency.trim().uppercase()
        val cachedBase = cachePrefs.getString("base", null) ?: return null
        if (cachedBase != base) return null
        val fetchedAt = cachePrefs.getLong("fetched_at", 0L)
        val rawRates = cachePrefs.getString("raw_rates", null) ?: return null
        if (fetchedAt <= 0L) return null

        val rates = decodeStoredRates(rawRates)
        return buildSnapshot(base, targets, rates, fetchedAt)
    }

    /**
     * Fetches hourly exchange rates for 160+ currencies from open.er-api.com (free, no key).
     * Uses cached rates when offline or within the 1-hour cache window.
     */
    fun getRates(
        baseCurrency: String,
        targets: List<String>,
        forceRefresh: Boolean = false
    ): CurrencySnapshot? {
        val base = baseCurrency.trim().uppercase().ifBlank { "USD" }
        val cached = loadCached(base, targets)
        val now = System.currentTimeMillis()
        if (!forceRefresh && cached != null && (now - cached.fetchedAtMillis) < REFRESH_INTERVAL_MS) {
            return cached
        }

        val fetchedRates = runCatching {
            val json = httpGet("https://open.er-api.com/v6/latest/$base") ?: return@runCatching null
            parseRatesJson(json)
        }.getOrNull()

        if (!fetchedRates.isNullOrEmpty()) {
            cachePrefs.edit()
                .putString("base", base)
                .putString("raw_rates", encodeStoredRates(fetchedRates))
                .putLong("fetched_at", now)
                .apply()
            return buildSnapshot(base, targets, fetchedRates, now)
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

    companion object {
        val REFRESH_INTERVAL_MS: Long = TimeUnit.HOURS.toMillis(1)

        private val RATES_BLOCK_REGEX = Regex("\"rates\"\\s*:\\s*\\{([^\\}]*)\\}")
        private val RATE_PAIR_REGEX = Regex("\"([A-Z]{3})\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)")

        internal fun parseRatesJson(json: String): Map<String, Double> {
            val block = RATES_BLOCK_REGEX.find(json)?.groupValues?.getOrNull(1) ?: return emptyMap()
            val result = linkedMapOf<String, Double>()
            for (match in RATE_PAIR_REGEX.findAll(block)) {
                val code = match.groupValues[1]
                val value = match.groupValues[2].toDoubleOrNull()
                if (value != null && value > 0.0) {
                    result[code] = value
                }
            }
            return result
        }

        internal fun buildSnapshot(
            base: String,
            targets: List<String>,
            rates: Map<String, Double>,
            fetchedAtMillis: Long
        ): CurrencySnapshot? {
            val items = targets.mapNotNull { code ->
                val normalized = code.trim().uppercase()
                val rate = rates[normalized] ?: return@mapNotNull null
                CurrencyConversionItem(
                    code = normalized,
                    formattedValue = formatRate(normalized, rate)
                )
            }
            if (items.isEmpty()) return null
            return CurrencySnapshot(
                baseCurrency = base,
                items = items,
                fetchedAtMillis = fetchedAtMillis
            )
        }

        fun formatRate(code: String, rate: Double): String {
            val symbol = SYMBOL_BY_CODE[code].orEmpty()
            val formattedNumber = when {
                rate >= 1000.0 -> String.format(Locale.US, "%,d", rate.roundToInt())
                rate >= 100.0 -> String.format(Locale.US, "%.1f", rate)
                rate >= 10.0 -> String.format(Locale.US, "%.2f", rate)
                rate >= 1.0 -> String.format(Locale.US, "%.2f", rate)
                else -> String.format(Locale.US, "%.3f", rate)
            }
            return if (symbol.isNotEmpty()) "$symbol$formattedNumber" else formattedNumber
        }

        private fun encodeStoredRates(rates: Map<String, Double>): String =
            rates.entries.joinToString(",") { "${it.key}:${it.value}" }

        private fun decodeStoredRates(raw: String): Map<String, Double> =
            raw.split(",").mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val v = parts[1].toDoubleOrNull()
                    if (v != null) parts[0] to v else null
                } else null
            }.toMap()

        private val SYMBOL_BY_CODE = mapOf(
            "USD" to "$",
            "EUR" to "€",
            "GBP" to "£",
            "INR" to "₹",
            "JPY" to "¥",
            "CNY" to "¥",
            "KRW" to "₩",
            "NGN" to "₦",
            "AUD" to "A$",
            "CAD" to "C$",
            "CHF" to "Fr",
            "BRL" to "R$",
            "TRY" to "₺",
            "PHP" to "₱",
            "THB" to "฿",
            "VND" to "₫",
            "PLN" to "zł",
            "ILS" to "₪"
        )

        /** 160+ world currencies supported by open.er-api.com for searchable selection. */
        val SUPPORTED_CURRENCIES: List<CurrencyCatalogEntry> = listOf(
            CurrencyCatalogEntry("USD", "US Dollar", "$"),
            CurrencyCatalogEntry("EUR", "Euro", "€"),
            CurrencyCatalogEntry("GBP", "British Pound", "£"),
            CurrencyCatalogEntry("INR", "Indian Rupee", "₹"),
            CurrencyCatalogEntry("JPY", "Japanese Yen", "¥"),
            CurrencyCatalogEntry("NGN", "Nigerian Naira", "₦"),
            CurrencyCatalogEntry("CAD", "Canadian Dollar", "C$"),
            CurrencyCatalogEntry("AUD", "Australian Dollar", "A$"),
            CurrencyCatalogEntry("CHF", "Swiss Franc", "Fr"),
            CurrencyCatalogEntry("CNY", "Chinese Yuan", "¥"),
            CurrencyCatalogEntry("AED", "UAE Dirham"),
            CurrencyCatalogEntry("AFN", "Afghan Afghani"),
            CurrencyCatalogEntry("ALL", "Albanian Lek"),
            CurrencyCatalogEntry("AMD", "Armenian Dram"),
            CurrencyCatalogEntry("ANG", "Netherlands Antillean Guilder"),
            CurrencyCatalogEntry("AOA", "Angolan Kwanza"),
            CurrencyCatalogEntry("ARS", "Argentine Peso"),
            CurrencyCatalogEntry("AWG", "Aruban Florin"),
            CurrencyCatalogEntry("AZN", "Azerbaijani Manat"),
            CurrencyCatalogEntry("BAM", "Bosnia-Herzegovina Mark"),
            CurrencyCatalogEntry("BBD", "Barbadian Dollar"),
            CurrencyCatalogEntry("BDT", "Bangladeshi Taka"),
            CurrencyCatalogEntry("BGN", "Bulgarian Lev"),
            CurrencyCatalogEntry("BHD", "Bahraini Dinar"),
            CurrencyCatalogEntry("BIF", "Burundian Franc"),
            CurrencyCatalogEntry("BMD", "Bermudian Dollar"),
            CurrencyCatalogEntry("BND", "Brunei Dollar"),
            CurrencyCatalogEntry("BOB", "Bolivian Boliviano"),
            CurrencyCatalogEntry("BRL", "Brazilian Real", "R$"),
            CurrencyCatalogEntry("BSD", "Bahamian Dollar"),
            CurrencyCatalogEntry("BTN", "Bhutanese Ngultrum"),
            CurrencyCatalogEntry("BWP", "Botswana Pula"),
            CurrencyCatalogEntry("BYN", "Belarusian Ruble"),
            CurrencyCatalogEntry("BZD", "Belize Dollar"),
            CurrencyCatalogEntry("CDF", "Congolese Franc"),
            CurrencyCatalogEntry("CLP", "Chilean Peso"),
            CurrencyCatalogEntry("COP", "Colombian Peso"),
            CurrencyCatalogEntry("CRC", "Costa Rican Colón"),
            CurrencyCatalogEntry("CUP", "Cuban Peso"),
            CurrencyCatalogEntry("CVE", "Cape Verdean Escudo"),
            CurrencyCatalogEntry("CZK", "Czech Koruna"),
            CurrencyCatalogEntry("DJF", "Djiboutian Franc"),
            CurrencyCatalogEntry("DKK", "Danish Krone"),
            CurrencyCatalogEntry("DOP", "Dominican Peso"),
            CurrencyCatalogEntry("DZD", "Algerian Dinar"),
            CurrencyCatalogEntry("EGP", "Egyptian Pound"),
            CurrencyCatalogEntry("ERN", "Eritrean Nakfa"),
            CurrencyCatalogEntry("ETB", "Ethiopian Birr"),
            CurrencyCatalogEntry("FJD", "Fijian Dollar"),
            CurrencyCatalogEntry("FKP", "Falkland Islands Pound"),
            CurrencyCatalogEntry("FOK", "Faroese Króna"),
            CurrencyCatalogEntry("GEL", "Georgian Lari"),
            CurrencyCatalogEntry("GGP", "Guernsey Pound"),
            CurrencyCatalogEntry("GHS", "Ghanaian Cedi"),
            CurrencyCatalogEntry("GIP", "Gibraltar Pound"),
            CurrencyCatalogEntry("GMD", "Gambian Dalasi"),
            CurrencyCatalogEntry("GNF", "Guinean Franc"),
            CurrencyCatalogEntry("GTQ", "Guatemalan Quetzal"),
            CurrencyCatalogEntry("GYD", "Guyanese Dollar"),
            CurrencyCatalogEntry("HKD", "Hong Kong Dollar"),
            CurrencyCatalogEntry("HNL", "Honduran Lempira"),
            CurrencyCatalogEntry("HRK", "Croatian Kuna"),
            CurrencyCatalogEntry("HTG", "Haitian Gourde"),
            CurrencyCatalogEntry("HUF", "Hungarian Forint"),
            CurrencyCatalogEntry("IDR", "Indonesian Rupiah"),
            CurrencyCatalogEntry("ILS", "Israeli New Shekel", "₪"),
            CurrencyCatalogEntry("IMP", "Isle of Man Pound"),
            CurrencyCatalogEntry("IQD", "Iraqi Dinar"),
            CurrencyCatalogEntry("IRR", "Iranian Rial"),
            CurrencyCatalogEntry("ISK", "Icelandic Króna"),
            CurrencyCatalogEntry("JEP", "Jersey Pound"),
            CurrencyCatalogEntry("JMD", "Jamaican Dollar"),
            CurrencyCatalogEntry("JOD", "Jordanian Dinar"),
            CurrencyCatalogEntry("KES", "Kenyan Shilling"),
            CurrencyCatalogEntry("KGS", "Kyrgyzstani Som"),
            CurrencyCatalogEntry("KHR", "Cambodian Riel"),
            CurrencyCatalogEntry("KID", "Kiribati Dollar"),
            CurrencyCatalogEntry("KMF", "Comorian Franc"),
            CurrencyCatalogEntry("KRW", "South Korean Won", "₩"),
            CurrencyCatalogEntry("KWD", "Kuwaiti Dinar"),
            CurrencyCatalogEntry("KYD", "Cayman Islands Dollar"),
            CurrencyCatalogEntry("KZT", "Kazakhstani Tenge"),
            CurrencyCatalogEntry("LAK", "Lao Kip"),
            CurrencyCatalogEntry("LBP", "Lebanese Pound"),
            CurrencyCatalogEntry("LKR", "Sri Lankan Rupee"),
            CurrencyCatalogEntry("LRD", "Liberian Dollar"),
            CurrencyCatalogEntry("LSL", "Lesotho Loti"),
            CurrencyCatalogEntry("LYD", "Libyan Dinar"),
            CurrencyCatalogEntry("MAD", "Moroccan Dirham"),
            CurrencyCatalogEntry("MDL", "Moldovan Leu"),
            CurrencyCatalogEntry("MGA", "Malagasy Ariary"),
            CurrencyCatalogEntry("MKD", "Macedonian Denar"),
            CurrencyCatalogEntry("MMK", "Myanmar Kyat"),
            CurrencyCatalogEntry("MNT", "Mongolian Tögrög"),
            CurrencyCatalogEntry("MOP", "Macanese Pataca"),
            CurrencyCatalogEntry("MRU", "Mauritanian Ouguiya"),
            CurrencyCatalogEntry("MUR", "Mauritian Rupee"),
            CurrencyCatalogEntry("MVR", "Maldivian Rufiyaa"),
            CurrencyCatalogEntry("MWK", "Malawian Kwacha"),
            CurrencyCatalogEntry("MXN", "Mexican Peso"),
            CurrencyCatalogEntry("MYR", "Malaysian Ringgit"),
            CurrencyCatalogEntry("MZN", "Mozambican Metical"),
            CurrencyCatalogEntry("NAD", "Namibian Dollar"),
            CurrencyCatalogEntry("NIO", "Nicaraguan Córdoba"),
            CurrencyCatalogEntry("NOK", "Norwegian Krone"),
            CurrencyCatalogEntry("NPR", "Nepalese Rupee"),
            CurrencyCatalogEntry("NZD", "New Zealand Dollar"),
            CurrencyCatalogEntry("OMR", "Omani Rial"),
            CurrencyCatalogEntry("PAB", "Panamanian Balboa"),
            CurrencyCatalogEntry("PEN", "Peruvian Sol"),
            CurrencyCatalogEntry("PGK", "Papua New Guinean Kina"),
            CurrencyCatalogEntry("PHP", "Philippine Peso", "₱"),
            CurrencyCatalogEntry("PKR", "Pakistani Rupee"),
            CurrencyCatalogEntry("PLN", "Polish Złoty", "zł"),
            CurrencyCatalogEntry("PYG", "Paraguayan Guaraní"),
            CurrencyCatalogEntry("QAR", "Qatari Riyal"),
            CurrencyCatalogEntry("RON", "Romanian Leu"),
            CurrencyCatalogEntry("RSD", "Serbian Dinar"),
            CurrencyCatalogEntry("RUB", "Russian Ruble"),
            CurrencyCatalogEntry("RWF", "Rwandan Franc"),
            CurrencyCatalogEntry("SAR", "Saudi Riyal"),
            CurrencyCatalogEntry("SBD", "Solomon Islands Dollar"),
            CurrencyCatalogEntry("SCR", "Seychellois Rupee"),
            CurrencyCatalogEntry("SDG", "Sudanese Pound"),
            CurrencyCatalogEntry("SEK", "Swedish Krona"),
            CurrencyCatalogEntry("SGD", "Singapore Dollar"),
            CurrencyCatalogEntry("SHP", "Saint Helena Pound"),
            CurrencyCatalogEntry("SLE", "Sierra Leonean Leone"),
            CurrencyCatalogEntry("SOS", "Somali Shilling"),
            CurrencyCatalogEntry("SRD", "Surinamese Dollar"),
            CurrencyCatalogEntry("SSP", "South Sudanese Pound"),
            CurrencyCatalogEntry("STN", "São Tomé Dobra"),
            CurrencyCatalogEntry("SYP", "Syrian Pound"),
            CurrencyCatalogEntry("SZL", "Eswatini Lilangeni"),
            CurrencyCatalogEntry("THB", "Thai Baht", "฿"),
            CurrencyCatalogEntry("TJS", "Tajikistani Somoni"),
            CurrencyCatalogEntry("TMT", "Turkmenistan Manat"),
            CurrencyCatalogEntry("TND", "Tunisian Dinar"),
            CurrencyCatalogEntry("TOP", "Tongan Paʻanga"),
            CurrencyCatalogEntry("TRY", "Turkish Lira", "₺"),
            CurrencyCatalogEntry("TTD", "Trinidad & Tobago Dollar"),
            CurrencyCatalogEntry("TVD", "Tuvaluan Dollar"),
            CurrencyCatalogEntry("TWD", "New Taiwan Dollar"),
            CurrencyCatalogEntry("TZS", "Tanzanian Shilling"),
            CurrencyCatalogEntry("UAH", "Ukrainian Hryvnia"),
            CurrencyCatalogEntry("UGX", "Ugandan Shilling"),
            CurrencyCatalogEntry("UYU", "Uruguayan Peso"),
            CurrencyCatalogEntry("UZS", "Uzbekistani Som"),
            CurrencyCatalogEntry("VES", "Venezuelan Bolívar"),
            CurrencyCatalogEntry("VND", "Vietnamese Đồng", "₫"),
            CurrencyCatalogEntry("VUV", "Vanuatu Vatu"),
            CurrencyCatalogEntry("WST", "Samoan Tālā"),
            CurrencyCatalogEntry("XAF", "Central African CFA Franc"),
            CurrencyCatalogEntry("XCD", "East Caribbean Dollar"),
            CurrencyCatalogEntry("XDR", "IMF Special Drawing Rights"),
            CurrencyCatalogEntry("XOF", "West African CFA Franc"),
            CurrencyCatalogEntry("XPF", "CFP Franc"),
            CurrencyCatalogEntry("YER", "Yemeni Rial"),
            CurrencyCatalogEntry("ZAR", "South African Rand"),
            CurrencyCatalogEntry("ZMW", "Zambian Kwacha"),
            CurrencyCatalogEntry("ZWL", "Zimbabwean Dollar")
        )
    }
}
