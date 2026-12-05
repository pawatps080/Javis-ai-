package com.example.data

import java.util.Locale
import kotlin.math.roundToInt

enum class FlightSafetyStatus(val label: String, val clearanceColor: Long) {
    OPTIMAL("SUPERSONIC CLEARANCE: GRANTED", 0xFF00E5FF),
    CAUTION("FLIGHT CLEARANCE: SUB-MACH ONLY", 0xFFFFD700),
    HAZARD("ATMOSPHERIC STORM: FLIGHT HAZARD", 0xFFFF3B30)
}

enum class WeatherUnitMode(val label: String) {
    AUTO("LOCAL AUTO"),
    METRIC("°C / km/h"),
    IMPERIAL("°F / mph")
}

object WeatherUnitFormatter {
    private val imperialCountries = setOf("US", "BS", "BZ", "KY", "PW", "LR", "MM")

    fun usesImperial(mode: WeatherUnitMode, locale: Locale = Locale.getDefault()): Boolean {
        return when (mode) {
            WeatherUnitMode.IMPERIAL -> true
            WeatherUnitMode.METRIC -> false
            WeatherUnitMode.AUTO -> locale.country.uppercase(Locale.US) in imperialCountries
        }
    }

    fun formatTemp(tempCelsius: Float, mode: WeatherUnitMode): String {
        return if (usesImperial(mode)) {
            val f = (tempCelsius * 9f / 5f) + 32f
            String.format(Locale.US, "%.1f°F", f)
        } else {
            String.format(Locale.US, "%.1f°C", tempCelsius)
        }
    }

    fun formatTempShort(tempCelsius: Int, mode: WeatherUnitMode): String {
        return if (usesImperial(mode)) {
            val f = ((tempCelsius * 9f / 5f) + 32f).roundToInt()
            "${f}°F"
        } else {
            "${tempCelsius}°C"
        }
    }

    fun formatTempDelta(deltaCelsius: Float, mode: WeatherUnitMode): String {
        return if (usesImperial(mode)) {
            val fDelta = deltaCelsius * 9f / 5f
            String.format(Locale.US, "%+.1f°F", fDelta)
        } else {
            String.format(Locale.US, "%+.1f°C", deltaCelsius)
        }
    }

    fun formatWind(windKmh: Float, mode: WeatherUnitMode): String {
        return if (usesImperial(mode)) {
            val mph = windKmh * 0.621371f
            String.format(Locale.US, "%.1f mph", mph)
        } else {
            String.format(Locale.US, "%.1f km/h", windKmh)
        }
    }

    fun formatVisibility(visibilityKm: Float, mode: WeatherUnitMode): String {
        return if (usesImperial(mode)) {
            val miles = visibilityKm * 0.621371f
            String.format(Locale.US, "%.1f mi", miles)
        } else {
            String.format(Locale.US, "%.1f km", visibilityKm)
        }
    }

    fun unitSummary(mode: WeatherUnitMode): String {
        return if (usesImperial(mode)) "Imperial (°F, mph)" else "Metric (°C, km/h)"
    }
}

data class HourlyForecastItem(
    val timeLabel: String,
    val tempC: Int,
    val condition: String,
    val icon: String
)

data class StarkWeatherLocation(
    val id: String,
    val name: String,
    val subRegion: String,
    val coordinates: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val isLiveGps: Boolean = false,
    val lastUpdatedMillis: Long = 0L,
    val tempCelsius: Float,
    val condition: String,
    val conditionSummary: String,
    val feelsLikeCelsius: Float,
    val humidityPercent: Int,
    val windKmh: Float,
    val windDirection: String,
    val pressureHpa: Int,
    val uvIndex: Int,
    val visibilityKm: Float,
    val flightSafety: FlightSafetyStatus,
    val ionChargeDensity: Float,
    val cloudCoverPercent: Int,
    val precipitationChance: Int,
    val hourlyForecast: List<HourlyForecastItem>,
    val microClimateModifierTemp: Float = 0f,
    val isShieldActive: Boolean = false,
    val isCloudSeedingActive: Boolean = false
)
