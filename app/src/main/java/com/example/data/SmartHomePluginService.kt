package com.example.data

import com.example.util.NetworkErrorFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Smart Home Bridge for Home Assistant REST API & HTTP Webhooks (optional fallback).
 * Supports:
 * - Connection verification (/api/)
 * - Fetching real lights (with brightness/color/color temp), switches, and TVs (/api/states)
 * - Dispatching service commands (/api/services/{domain}/{service})
 */
class SmartHomePluginService {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun pingBridge(
        pluginType: SmartHomePluginType,
        baseUrl: String,
        token: String,
        webhookUrl: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        when (pluginType) {
            SmartHomePluginType.HOME_ASSISTANT -> {
                if (baseUrl.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Enter your Home Assistant server URL first."))
                }
                if (token.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Paste your Home Assistant Long-Lived Access Token first."))
                }
                val normalized = normalizeUrl(baseUrl)
                val cleanUrl = "$normalized/api/"
                try {
                    val request = Request.Builder()
                        .url(cleanUrl)
                        .addHeader("Authorization", "Bearer ${token.trim()}")
                        .get()
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        val durationMs = ((System.nanoTime() - startNs) / 1_000_000).coerceAtLeast(1L)
                        if (response.isSuccessful) {
                            Result.success(durationMs)
                        } else {
                            val err = IllegalStateException("HTTP ${response.code}: ${response.message}")
                            Result.failure(IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(err)))
                        }
                    }
                } catch (e: Exception) {
                    Result.failure(IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(e), e))
                }
            }

            SmartHomePluginType.WEBHOOK_IOT -> {
                val url = webhookUrl.ifBlank { baseUrl }
                if (url.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Enter a webhook URL first."))
                }
                try {
                    val testPayload = JSONObject().apply {
                        put("action", "ping")
                        put("client", "JARVIS_MARK_LXXXV")
                        put("timestamp", System.currentTimeMillis())
                    }.toString()

                    val request = Request.Builder()
                        .url(url.trim())
                        .post(testPayload.toRequestBody(jsonMediaType))
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        val durationMs = ((System.nanoTime() - startNs) / 1_000_000).coerceAtLeast(1L)
                        if (response.isSuccessful || response.code in 200..299) {
                            Result.success(durationMs)
                        } else {
                            Result.failure(
                                IllegalStateException("Webhook returned HTTP ${response.code}. Check the webhook URL and try again.")
                            )
                        }
                    }
                } catch (e: Exception) {
                    Result.failure(IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(e), e))
                }
            }
        }
    }

    suspend fun fetchHomeAssistantEntities(
        baseUrl: String,
        token: String
    ): Result<List<SmartDeviceEntity>> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || token.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter your Home Assistant server URL and token first."))
        }

        val url = "${normalizeUrl(baseUrl)}/api/states"
        try {
            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val err = IllegalStateException("HTTP ${response.code}: ${response.message}")
                    return@withContext Result.failure(
                        IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(err))
                    )
                }

                val body = response.body?.string() ?: "[]"
                val array = JSONArray(body)
                val supportedDomains = setOf("light", "switch", "media_player")
                val parsed = mutableListOf<SmartDeviceEntity>()

                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val entityId = item.optString("entity_id")
                    val domain = entityId.substringBefore('.', "")
                    if (domain !in supportedDomains) continue

                    val state = item.optString("state", "unknown")
                    val attrs = item.optJSONObject("attributes")
                    val friendlyName = attrs?.optString("friendly_name")?.takeIf { it.isNotBlank() }
                        ?: entityId.substringAfter('.').replace('_', ' ').replaceFirstChar { it.uppercase() }

                    val brightnessPct = if (domain == "light" && attrs?.has("brightness") == true) {
                        ((attrs.optInt("brightness", 255) / 255f) * 100f).toInt().coerceIn(0, 100)
                    } else null

                    // Parse Home Assistant supported_color_modes for brightness, color (hs/rgb/xy), and color_temp
                    val colorModes = mutableSetOf<String>()
                    val modesArr = attrs?.optJSONArray("supported_color_modes")
                    if (modesArr != null) {
                        for (mIdx in 0 until modesArr.length()) {
                            modesArr.optString(mIdx).takeIf { it.isNotBlank() }?.let { colorModes.add(it.lowercase()) }
                        }
                    }

                    val hasColor = domain == "light" && (
                        attrs?.has("hs_color") == true ||
                            attrs?.has("rgb_color") == true ||
                            colorModes.any { it in setOf("hs", "rgb", "rgbw", "rgbww", "xy") }
                        )
                    val hasColorTemp = domain == "light" && (
                        attrs?.has("color_temp_kelvin") == true ||
                            attrs?.has("color_temp") == true ||
                            "color_temp" in colorModes
                        )
                    val hasBrightness = domain == "light" && (
                        brightnessPct != null || hasColor || hasColorTemp || "brightness" in colorModes
                        )

                    val hsArray = attrs?.optJSONArray("hs_color")
                    val hue = if (hsArray != null && hsArray.length() >= 1) hsArray.optDouble(0, 0.0).toFloat() else null
                    val sat = if (hsArray != null && hsArray.length() >= 2) hsArray.optDouble(1, 100.0).toFloat() else null

                    val colorTempKelvin = attrs?.optInt("color_temp_kelvin", 0)?.takeIf { it > 0 }
                        ?: attrs?.optInt("color_temp", 0)?.takeIf { it > 0 }?.let { mireds ->
                            (1_000_000 / mireds.coerceAtLeast(150)).coerceIn(2000, 6500)
                        }
                    val minKelvin = attrs?.optInt("min_color_temp_kelvin", 2000)?.takeIf { it in 1500..6000 } ?: 2000
                    val maxKelvin = attrs?.optInt("max_color_temp_kelvin", 6500)?.takeIf { it in 3000..9000 } ?: 6500

                    val volumePct = if (domain == "media_player" && attrs?.has("volume_level") == true) {
                        (attrs.optDouble("volume_level", 0.5) * 100.0).toInt().coerceIn(0, 100)
                    } else null

                    val isMuted = attrs?.optBoolean("is_volume_muted", false) ?: false
                    val currentSource = attrs?.optString("source")?.takeIf { it.isNotBlank() }
                    val sourceList = mutableListOf<String>()
                    val rawSources = attrs?.optJSONArray("source_list")
                    if (rawSources != null) {
                        for (sIdx in 0 until rawSources.length()) {
                            rawSources.optString(sIdx).takeIf { it.isNotBlank() }?.let { sourceList.add(it) }
                        }
                    }

                    val roomGuess = inferRoom(friendlyName, entityId, domain)

                    parsed.add(
                        SmartDeviceEntity(
                            id = entityId,
                            name = friendlyName,
                            room = roomGuess,
                            domain = domain,
                            state = state,
                            provider = SmartHomeProvider.HOME_ASSISTANT,
                            isAvailable = state != "unavailable",
                            brightnessPercent = brightnessPct,
                            supportsBrightness = hasBrightness,
                            supportsColor = hasColor,
                            supportsColorTemp = hasColorTemp,
                            colorHue = hue,
                            colorSaturation = sat,
                            colorTempKelvin = colorTempKelvin,
                            minColorTempKelvin = minKelvin,
                            maxColorTempKelvin = maxKelvin,
                            volumePercent = volumePct,
                            isMuted = isMuted,
                            source = currentSource,
                            sourceList = sourceList
                        )
                    )
                }

                val domainOrder = mapOf("light" to 0, "switch" to 1, "media_player" to 2)
                parsed.sortWith(compareBy({ domainOrder[it.domain] ?: 9 }, { it.name.lowercase() }))

                Result.success(parsed)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(e), e))
        }
    }

    /**
     * Dispatches a Home Assistant or Webhook service call.
     */
    suspend fun dispatchServiceCall(
        pluginType: SmartHomePluginType,
        baseUrl: String,
        token: String,
        webhookUrl: String,
        domain: String,
        service: String,
        entityId: String,
        parameters: Map<String, Any> = emptyMap()
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        when (pluginType) {
            SmartHomePluginType.HOME_ASSISTANT -> {
                if (baseUrl.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Home Assistant URL is empty"))
                }
                val endpoint = "${normalizeUrl(baseUrl)}/api/services/$domain/$service"
                try {
                    val json = JSONObject().apply {
                        put("entity_id", entityId)
                        parameters.forEach { (k, v) -> put(k, v) }
                    }.toString()

                    val requestBuilder = Request.Builder()
                        .url(endpoint)
                        .post(json.toRequestBody(jsonMediaType))

                    if (token.isNotBlank()) {
                        requestBuilder.addHeader("Authorization", "Bearer ${token.trim()}")
                    }

                    httpClient.newCall(requestBuilder.build()).execute().use { response ->
                        if (response.isSuccessful) {
                            Result.success(true)
                        } else {
                            val err = IllegalStateException("HTTP ${response.code}: ${response.message}")
                            Result.failure(IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(err)))
                        }
                    }
                } catch (e: Exception) {
                    Result.failure(IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(e), e))
                }
            }

            SmartHomePluginType.WEBHOOK_IOT -> {
                val url = webhookUrl.ifBlank { baseUrl }
                if (url.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Enter a webhook URL first."))
                }
                try {
                    val payload = JSONObject().apply {
                        put("domain", domain)
                        put("service", service)
                        put("entity_id", entityId)
                        put("parameters", JSONObject(parameters))
                        put("timestamp", System.currentTimeMillis())
                    }.toString()

                    val request = Request.Builder()
                        .url(url.trim())
                        .post(payload.toRequestBody(jsonMediaType))
                        .build()

                    httpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            Result.success(true)
                        } else {
                            Result.failure(
                                IllegalStateException("Webhook returned HTTP ${response.code}. Check the webhook URL and try again.")
                            )
                        }
                    }
                } catch (e: Exception) {
                    Result.failure(IllegalStateException(NetworkErrorFormatter.formatHomeAssistantError(e), e))
                }
            }
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    private fun inferRoom(name: String, entityId: String, domain: String): String {
        val lower = "$name $entityId".lowercase()
        return when {
            lower.contains("living") -> "Living Room"
            lower.contains("bed") -> "Bedroom"
            lower.contains("kitchen") -> "Kitchen"
            lower.contains("office") || lower.contains("desk") -> "Office"
            lower.contains("garage") -> "Garage"
            lower.contains("hall") -> "Hallway"
            lower.contains("bath") -> "Bathroom"
            domain == "media_player" -> "TV & Media"
            else -> domain.replaceFirstChar { it.uppercase() }
        }
    }
}
