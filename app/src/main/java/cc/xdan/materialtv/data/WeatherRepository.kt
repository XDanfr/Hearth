package cc.xdan.materialtv.data

import cc.xdan.materialtv.model.WeatherState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

class WeatherRepository {
    private var cached: WeatherState? = null
    private var cachedCity: String = ""

    suspend fun fetch(city: String, force: Boolean = false): WeatherState = withContext(Dispatchers.IO) {
        val cleanCity = city.trim().ifBlank { "London" }
        val now = System.currentTimeMillis()
        val prev = cached
        if (!force && prev != null && prev.temperatureC != null && cachedCity.equals(cleanCity, true) && now - prev.updatedAtMs < 30 * 60_000L) {
            return@withContext prev
        }
        try {
            val encoded = URLEncoder.encode(cleanCity, "UTF-8")
            val geoJson = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
            val results = JSONObject(geoJson).optJSONArray("results")
                ?: return@withContext WeatherState(city = cleanCity, condition = "City not found", error = "No match")
            if (results.length() == 0) {
                return@withContext WeatherState(city = cleanCity, condition = "City not found", error = "No match")
            }
            val first = results.getJSONObject(0)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val resolvedName = first.optString("name", cleanCity)

            val wxJson = httpGet(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,wind_speed_10m",
            )
            val current = JSONObject(wxJson).getJSONObject("current")
            val temp = current.getDouble("temperature_2m").roundToInt()
            val wind = current.optDouble("wind_speed_10m", 0.0).roundToInt()
            val code = current.optInt("weather_code", -1)

            val state = WeatherState(
                city = resolvedName,
                temperatureC = temp,
                condition = weatherLabel(code),
                windKmh = wind,
                isLoading = false,
                error = null,
                updatedAtMs = now,
            )
            cached = state
            cachedCity = cleanCity
            state
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            WeatherState(
                city = cleanCity,
                temperatureC = prev?.temperatureC,
                condition = "Offline",
                error = "Unable to reach weather",
                updatedAtMs = prev?.updatedAtMs ?: 0L,
            )
        }
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4500
            readTimeout = 4500
            requestMethod = "GET"
        }
        return try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun weatherLabel(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Variable"
    }
}
