package si.hafnar.entalt.data

import java.io.IOException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class WeatherLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

val WEATHER_PRESET_LOCATIONS = listOf(
    WeatherLocation("Ljubljana", 46.0569, 14.5058),
    WeatherLocation("Maribor", 46.5547, 15.6459),
    WeatherLocation("Celje", 46.2397, 15.2677),
    WeatherLocation("Kranj", 46.2389, 14.3556),
    WeatherLocation("Koper", 45.5481, 13.7302),
    WeatherLocation("Novo mesto", 45.8040, 15.1689),
    WeatherLocation("Nova Gorica", 45.9560, 13.6484),
    WeatherLocation("Murska Sobota", 46.6625, 16.1664),
)

interface WeatherGateway {
    suspend fun fetchTemperature(latitude: Double, longitude: Double): Double
    suspend fun searchLocations(query: String): List<WeatherLocation>
}

/**
 * Fetches current outside air temperature from Open-Meteo (HTTPS, no API key required).
 */
class OpenMeteoApi(
    private val client: OkHttpClient = EntiaApi.sharedClient(),
    private val forecastBaseUrl: String = "https://api.open-meteo.com/",
    private val geocodingBaseUrl: String = "https://geocoding-api.open-meteo.com/",
) : WeatherGateway {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun fetchTemperature(latitude: Double, longitude: Double): Double {
        val base = forecastBaseUrl.toHttpUrlOrNull() ?: throw IOException("Invalid weather URL.")
        val url = base.newBuilder()
            .addPathSegments("v1/forecast")
            .addQueryParameter("latitude", latitude.toString())
            .addQueryParameter("longitude", longitude.toString())
            .addQueryParameter("current", "temperature_2m")
            .addQueryParameter("timezone", "auto")
            .build()
        val body = executeGet(url.toString())
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
            ?: throw IOException("Weather service returned an unreadable response.")
        val current = root["current"] as? JsonObject
            ?: throw IOException("Weather response is missing current temperature.")
        val temp = (current["temperature_2m"] as? JsonPrimitive)?.doubleOrNull
            ?: throw IOException("Weather response has invalid temperature.")
        if (!temp.isFinite() || temp !in -90.0..70.0) {
            throw IOException("Weather temperature out of valid range.")
        }
        return temp
    }

    override suspend fun searchLocations(query: String): List<WeatherLocation> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        val base = geocodingBaseUrl.toHttpUrlOrNull() ?: throw IOException("Invalid geocoding URL.")
        val url = base.newBuilder()
            .addPathSegments("v1/search")
            .addQueryParameter("name", trimmed)
            .addQueryParameter("count", "6")
            .addQueryParameter("language", "en")
            .addQueryParameter("format", "json")
            .build()
        val body = executeGet(url.toString())
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
            ?: throw IOException("Location search returned an unreadable response.")
        val results = root["results"] as? JsonArray ?: return emptyList()
        return results.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val name = (obj["name"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            val lat = (obj["latitude"] as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            val lon = (obj["longitude"] as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                return@mapNotNull null
            }
            val country = (obj["country_code"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val displayName = if (country.isNotEmpty()) "$name, $country" else name
            WeatherLocation(displayName, lat, lon)
        }
    }

    private suspend fun executeGet(url: String): String = suspendCancellableCoroutine { cont ->
        val request = Request.Builder().url(url).get().build()
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(IOException("Could not reach weather service."))
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use {
                        if (it.code !in 200..299) {
                            if (cont.isActive) cont.resumeWithException(IOException("Weather service error (HTTP ${it.code})."))
                            return
                        }
                        val text = it.body?.string().orEmpty()
                        if (cont.isActive) cont.resume(text)
                    }
                } catch (_: IOException) {
                    if (cont.isActive) cont.resumeWithException(IOException("Weather response interrupted."))
                }
            }
        })
    }
}
