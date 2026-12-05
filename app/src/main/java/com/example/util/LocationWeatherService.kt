package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.example.data.FlightSafetyStatus
import com.example.data.HourlyForecastItem
import com.example.data.StarkWeatherLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Fetches live GPS/network device coordinates and real-time weather telemetry
 * using Open-Meteo (zero API key required) and Android's native LocationManager + Geocoder.
 */
class LocationWeatherService(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationProviderEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }

    /**
     * Resolves the freshest GPS/Network location and fetches real live weather from Open-Meteo.
     */
    suspend fun fetchLiveLocalWeather(): Result<StarkWeatherLocation> {
        if (!hasLocationPermission()) {
            return Result.failure(
                SecurityException("Location permission is off. Tap Grant Location Permission so we can load your local weather.")
            )
        }

        val location = getCurrentOrLastLocation()
            ?: return Result.failure(
                IllegalStateException("Couldn't get your GPS location yet. Turn on Location in Android settings and tap Refresh.")
            )

        val placeLabel = resolvePlaceName(location.latitude, location.longitude)
        return fetchOpenMeteoWeather(
            latitude = location.latitude,
            longitude = location.longitude,
            locationTitle = placeLabel.first,
            regionSubtitle = placeLabel.second
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentOrLastLocation(): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        // First collect any valid last-known fix as fast fallback
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        val lastKnown = providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        // If we have a very fresh fix (< 2 minutes old), use it directly
        if (lastKnown != null && (System.currentTimeMillis() - lastKnown.time) < 120_000L) {
            return lastKnown
        }

        // Request active current location with timeout
        val activeFix = withTimeoutOrNull(6500L) {
            val preferredProvider = when {
                runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.GPS_PROVIDER
                runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                    LocationManager.NETWORK_PROVIDER
                else -> LocationManager.PASSIVE_PROVIDER
            }

            suspendCancellableCoroutine<Location?> { cont ->
                val cancelSignal = CancellationSignal()
                cont.invokeOnCancellation { cancelSignal.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(
                        lm,
                        preferredProvider,
                        cancelSignal,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (cont.isActive) {
                            cont.resume(loc)
                        }
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

        return activeFix ?: lastKnown
    }

    private suspend fun resolvePlaceName(lat: Double, lon: Double): Pair<String, String> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) {
            return@withContext "Current GPS Sector" to "Live Satellite Coordinates"
        }

        val address: Address? = try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(2500L) {
                    suspendCancellableCoroutine<Address?> { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { addresses ->
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
        } catch (_: Exception) {
            null
        }

        if (address != null) {
            val city = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Local Sector"
            val regionParts = listOfNotNull(address.adminArea?.takeIf { it != city }, address.countryName)
            val subtitle = regionParts.joinToString(", ").ifBlank { "Live GPS Telemetry" }
            city to subtitle
        } else {
            "Local GPS Sector" to "Live Satellite Fix"
        }
    }

    private suspend fun fetchOpenMeteoWeather(
        latitude: Double,
        longitude: Double,
        locationTitle: String,
        regionSubtitle: String
    ): Result<StarkWeatherLocation> = withContext(Dispatchers.IO) {
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m" +
                "&hourly=temperature_2m,weather_code,precipitation_probability" +
                "&forecast_days=1&timezone=auto&temperature_unit=celsius&wind_speed_unit=kmh",
            latitude,
            longitude
        )

        try {
            val request = Request.Builder().url(url).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Weather server HTTP ${response.code}: ${response.message}")
                    )
                }

                val body = response.body?.string()
                    ?: return@withContext Result.failure(IllegalStateException("Empty weather payload"))
                val root = JSONObject(body)
                val current = root.getJSONObject("current")

                val tempC = current.optDouble("temperature_2m", 20.0).toFloat()
                val feelsLikeC = current.optDouble("apparent_temperature", tempC.toDouble()).toFloat()
                val humidity = current.optInt("relative_humidity_2m", 50)
                val weatherCode = current.optInt("weather_code", 0)
                val cloudCover = current.optInt("cloud_cover", 0)
                val pressure = current.optDouble("surface_pressure", 1013.0).toInt()
                val windKmh = current.optDouble("wind_speed_10m", 0.0).toFloat()
                val windDeg = current.optDouble("wind_direction_10m", 0.0).toFloat()

                val conditionPair = interpretWmoCode(weatherCode)
                val flightSafety = when {
                    weatherCode >= 95 || windKmh >= 55f -> FlightSafetyStatus.HAZARD
                    weatherCode in 51..86 || windKmh >= 32f || cloudCover >= 85 -> FlightSafetyStatus.CAUTION
                    else -> FlightSafetyStatus.OPTIMAL
                }

                val hourlyList = mutableListOf<HourlyForecastItem>()
                val hourlyObj = root.optJSONObject("hourly")
                val precipProbs = hourlyObj?.optJSONArray("precipitation_probability")
                var currentPrecipChance = 0
                if (hourlyObj != null) {
                    val times = hourlyObj.optJSONArray("time")
                    val temps = hourlyObj.optJSONArray("temperature_2m")
                    val codes = hourlyObj.optJSONArray("weather_code")
                    if (times != null && temps != null && codes != null) {
                        val count = minOf(times.length(), temps.length(), codes.length())
                        // Sample every 3 hours for clean hourly ribbon (max 8 slots)
                        for (i in 0 until count step 3) {
                            val rawTime = times.optString(i, "")
                            val hhmm = rawTime.substringAfter("T", rawTime).take(5)
                            val hTemp = temps.optDouble(i, tempC.toDouble()).toInt()
                            val hCode = codes.optInt(i, weatherCode)
                            val hCond = interpretWmoCode(hCode)
                            hourlyList.add(
                                HourlyForecastItem(
                                    timeLabel = hhmm,
                                    tempC = hTemp,
                                    condition = hCond.first,
                                    icon = hCond.second
                                )
                            )
                        }
                        if (precipProbs != null && precipProbs.length() > 0) {
                            currentPrecipChance = precipProbs.optInt(0, 0)
                        }
                    }
                }

                val latDir = if (latitude >= 0) "N" else "S"
                val lonDir = if (longitude >= 0) "E" else "W"
                val coordText = String.format(
                    Locale.US,
                    "%.4f° %s, %.4f° %s",
                    abs(latitude),
                    latDir,
                    abs(longitude),
                    lonDir
                )

                val summary = "Live meteorological feed for $locationTitle. ${conditionPair.first} with $cloudCover% cloud cover and ${humidity}% relative humidity."

                Result.success(
                    StarkWeatherLocation(
                        id = "LIVE_GPS",
                        name = locationTitle,
                        subRegion = "$regionSubtitle // LIVE GPS",
                        coordinates = coordText,
                        latitude = latitude,
                        longitude = longitude,
                        isLiveGps = true,
                        lastUpdatedMillis = System.currentTimeMillis(),
                        tempCelsius = tempC,
                        condition = conditionPair.first,
                        conditionSummary = summary,
                        feelsLikeCelsius = feelsLikeC,
                        humidityPercent = humidity,
                        windKmh = windKmh,
                        windDirection = degreesToCompass(windDeg),
                        pressureHpa = pressure,
                        uvIndex = if (cloudCover < 30) 6 else 3,
                        visibilityKm = if (weatherCode in 45..48) 4.0f else 20.0f,
                        flightSafety = flightSafety,
                        ionChargeDensity = (10f + (cloudCover * 0.4f)),
                        cloudCoverPercent = cloudCover,
                        precipitationChance = currentPrecipChance,
                        hourlyForecast = hourlyList
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkErrorFormatter.formatWeatherError(e), e))
        }
    }

    private fun degreesToCompass(deg: Float): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
        return dirs[index]
    }

    private fun interpretWmoCode(code: Int): Pair<String, String> = when (code) {
        0 -> "Clear Sky" to "☀️"
        1, 2 -> "Partly Cloudy" to "🌤️"
        3 -> "Overcast" to "☁️"
        45, 48 -> "Fog / Mist" to "🌫️"
        51, 53, 55, 56, 57 -> "Drizzle" to "🌦️"
        61, 63, 65, 66, 67 -> "Rain" to "🌧️"
        71, 73, 75, 77 -> "Snow" to "❄️"
        80, 81, 82 -> "Rain Showers" to "🌦️"
        85, 86 -> "Snow Showers" to "🌨️"
        95, 96, 99 -> "Thunderstorm" to "⛈️"
        else -> "Atmospheric Nominal" to "🌤️"
    }
}
