package com.nitinjugal.sutraveda.engine

import android.content.Context
import android.location.Geocoder
import com.nitinjugal.sutraveda.model.CityOption
import com.nitinjugal.sutraveda.model.OfflineCityGazetteer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.round
import kotlin.math.tan

/**
 * Hybrid global city geocoder & OpenStreetMap tile URL builder (ZERO API key required):
 * 1. Instant offline fuzzy match against 120+ bundled cities.
 * 2. Live search via OpenStreetMap Nominatim + Android Geocoder fallback when online.
 * 3. Accurate UTC timezone offset helper (IST +5:30 for India, Nepal +5:45, standard solar zone elsewhere).
 */
object GeocodingClient {

    suspend fun searchCities(context: Context, query: String): List<CityOption> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val offlineHits = OfflineCityGazetteer.searchOffline(trimmed)
        if (trimmed.length < 2) return@withContext offlineHits

        val onlineHits = fetchNominatim(trimmed).ifEmpty {
            fetchAndroidGeocoder(context, trimmed)
        }

        // Combine unique results prioritizing offline gazetteer exact matches + global live hits
        val seen = mutableSetOf<String>()
        buildList {
            (offlineHits + onlineHits).forEach { c ->
                val key = "${c.name.lowercase()}_${round(c.latitude * 10)}"
                if (seen.add(key)) add(c)
            }
        }.take(25)
    }

    private fun fetchNominatim(query: String): List<CityOption> = runCatching {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&addressdetails=1&limit=10"
        val conn = (URI(url).toURL().openConnection() as HttpURLConnection)
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 3500
            conn.readTimeout = 3500
            conn.setRequestProperty("User-Agent", "SutraVeda-Android/1.0")
            if (conn.responseCode !in 200..299) return emptyList()
            val body = conn.inputStream.bufferedReader().use(BufferedReader::readText)
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val lat = obj.optDouble("lat", Double.NaN)
                val lon = obj.optDouble("lon", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) return@mapNotNull null
                val addr = obj.optJSONObject("address")
                val name = addr?.optString("city")
                    ?.ifBlank { addr.optString("town") }
                    ?.ifBlank { addr.optString("village") }
                    ?.ifBlank { obj.optString("name") }
                    ?.ifBlank { query }
                    ?: obj.optString("display_name").substringBefore(",")
                val state = addr?.optString("state").orEmpty()
                val country = addr?.optString("country").orEmpty()
                val label = listOf(state, country).filter { it.isNotBlank() }.joinToString(", ")
                val tz = estimateTimezoneOffset(lat, lon, country)
                CityOption(name, label.ifBlank { "Live Map" }, lat, lon, tz)
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(emptyList())

    @Suppress("DEPRECATION")
    private fun fetchAndroidGeocoder(context: Context, query: String): List<CityOption> = runCatching {
        if (!Geocoder.isPresent()) return emptyList()
        val geocoder = Geocoder(context, Locale.getDefault())
        val results = geocoder.getFromLocationName(query, 6).orEmpty()
        results.mapNotNull { addr ->
            val name = addr.locality ?: addr.subAdminArea ?: addr.featureName ?: return@mapNotNull null
            val country = addr.countryName.orEmpty()
            val label = listOf(addr.adminArea.orEmpty(), country).filter { it.isNotBlank() }.joinToString(", ")
            CityOption(
                name = name,
                country = label.ifBlank { "Geocoder" },
                latitude = addr.latitude,
                longitude = addr.longitude,
                timezoneOffsetHours = estimateTimezoneOffset(addr.latitude, addr.longitude, country)
            )
        }
    }.getOrDefault(emptyList())

    fun estimateTimezoneOffset(lat: Double, lon: Double, country: String): Double {
        val c = country.lowercase()
        return when {
            c.contains("india") || c.contains("sri lanka") -> 5.5
            c.contains("nepal") -> 5.75
            c.contains("bangladesh") -> 6.0
            c.contains("pakistan") -> 5.0
            c.contains("united arab emirates") || c.contains("oman") -> 4.0
            c.contains("united kingdom") || c.contains("ireland") -> 0.0
            c.contains("singapore") || c.contains("malaysia") || c.contains("china") -> 8.0
            c.contains("japan") || c.contains("korea") -> 9.0
            lat in 6.5..37.5 && lon in 68.0..97.5 -> 5.5 // India geographic bounding fallback
            else -> round(lon / 15.0).coerceIn(-12.0, 14.0)
        }
    }

    /**
     * Generates a real OpenStreetMap slippy tile URL centered on (lat, lon) for visual map preview.
     */
    fun osmTileUrl(lat: Double, lon: Double, zoom: Int = 9): String {
        val n = (1 shl zoom).toDouble()
        val x = floor(((lon + 180.0) / 360.0) * n).toInt().coerceIn(0, (1 shl zoom) - 1)
        val latRad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
        val y = floor((1.0 - ln(tan(latRad) + 1.0 / kotlin.math.cos(latRad)) / PI) / 2.0 * n)
            .toInt().coerceIn(0, (1 shl zoom) - 1)
        return "https://tile.openstreetmap.org/$zoom/$x/$y.png"
    }
}
