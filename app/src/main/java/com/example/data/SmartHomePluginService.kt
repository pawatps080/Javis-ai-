package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Smart Home Plugin Dispatcher & Bridge.
 * Supports:
 * - Home Assistant REST API (Token-authenticated)
 * - HTTP Webhook / MQTT Gateway
 * - Stark Industries Quantum Bus Simulator
 */
class SmartHomePluginService {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Tests connectivity to the configured Smart Home bridge.
     */
    suspend fun pingBridge(
        pluginType: SmartHomePluginType,
        baseUrl: String,
        token: String,
        webhookUrl: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        when (pluginType) {
            SmartHomePluginType.STARK_MANSION_SIMULATOR -> {
                // High-speed simulated Stark quantum bus
                val latency = 8L + (Math.random() * 14).toLong()
                Result.success(latency)
            }

            SmartHomePluginType.HOME_ASSISTANT -> {
                if (baseUrl.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Home Assistant Base URL is empty"))
                }
                val cleanUrl = baseUrl.trim().trimEnd('/') + "/api/"
                try {
                    val requestBuilder = Request.Builder()
                        .url(cleanUrl)
                        .get()

                    if (token.isNotBlank()) {
                        requestBuilder.addHeader("Authorization", "Bearer ${token.trim()}")
                    }

                    httpClient.newCall(requestBuilder.build()).execute().use { response ->
                        val durationMs = ((System.nanoTime() - startNs) / 1_000_000).coerceAtLeast(1L)
                        if (response.isSuccessful || response.code == 401) {
                            // 401 means bridge exists and responded, but token needs adjustment
                            if (response.code == 401 && token.isBlank()) {
                                Result.failure(IllegalStateException("Bridge detected, but Long-Lived Access Token is required"))
                            } else {
                                Result.success(durationMs)
                            }
                        } else {
                            Result.failure(IllegalStateException("HTTP ${response.code}: ${response.message}"))
                        }
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }

            SmartHomePluginType.WEBHOOK_IOT -> {
                val url = webhookUrl.ifBlank { baseUrl }
                if (url.isBlank()) {
                    return@withContext Result.failure(IllegalArgumentException("Webhook endpoint URL is not configured"))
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
                            Result.failure(IllegalStateException("HTTP ${response.code} from Webhook: ${response.message}"))
                        }
                    }
                } catch (e: Exception) {
                    Result.failure(e)
                }
            }
        }
    }

    /**
     * Dispatches a service command to the Smart Home Plugin.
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
    ): Boolean = withContext(Dispatchers.IO) {
        when (pluginType) {
            SmartHomePluginType.STARK_MANSION_SIMULATOR -> {
                // Instant execution on simulated Stark bus
                true
            }

            SmartHomePluginType.HOME_ASSISTANT -> {
                if (baseUrl.isBlank()) return@withContext false
                val endpoint = "${baseUrl.trim().trimEnd('/')}/api/services/$domain/$service"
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
                        response.isSuccessful
                    }
                } catch (e: Exception) {
                    false
                }
            }

            SmartHomePluginType.WEBHOOK_IOT -> {
                val url = webhookUrl.ifBlank { baseUrl }
                if (url.isBlank()) return@withContext false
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
                        response.isSuccessful
                    }
                } catch (e: Exception) {
                    false
                }
            }
        }
    }

    /**
     * Default Stark Mansion IoT Devices registered in J.A.R.V.I.S.
     */
    fun getDefaultEntities(): List<SmartDeviceEntity> {
        return listOf(
            SmartDeviceEntity(
                id = "light.workshop_arc_neons",
                name = "Arc Neon Overhead Matrix",
                room = "Workshop",
                domain = "light",
                state = "on",
                brightnessPercent = 90,
                powerWatts = 180,
                colorHex = 0xFF00E5FF
            ),
            SmartDeviceEntity(
                id = "switch.holographic_display",
                name = "3D Mark LXXXV Holo-Matrix",
                room = "Workshop",
                domain = "switch",
                state = "on",
                powerWatts = 420
            ),
            SmartDeviceEntity(
                id = "lock.subterranean_vault",
                name = "Subterranean Armor Vault",
                room = "Armor Vault",
                domain = "lock",
                state = "locked"
            ),
            SmartDeviceEntity(
                id = "cover.garage_hydraulic_gate",
                name = "Sub-level Garage Roll Gate",
                room = "Garage",
                domain = "cover",
                state = "closed"
            ),
            SmartDeviceEntity(
                id = "climate.mansion_hvac",
                name = "Mansion Quad-Zone HVAC",
                room = "Living Quarters",
                domain = "climate",
                state = "21.5°C",
                powerWatts = 1200
            ),
            SmartDeviceEntity(
                id = "switch.stark_espresso_barista",
                name = "Workshop Stark Barista",
                room = "Workshop",
                domain = "switch",
                state = "standby",
                powerWatts = 950
            ),
            SmartDeviceEntity(
                id = "light.penthouse_ambient",
                name = "Penthouse Horizon Hue Array",
                room = "Penthouse",
                domain = "light",
                state = "on",
                brightnessPercent = 70,
                powerWatts = 120,
                colorHex = 0xFFFFD700
            ),
            SmartDeviceEntity(
                id = "switch.audi_etron_supercharger",
                name = "Audi e-tron High-Amp Charger",
                room = "Garage",
                domain = "switch",
                state = "charging",
                powerWatts = 11000
            ),
            SmartDeviceEntity(
                id = "media_player.living_room_google_tv",
                name = "Stark Penthouse Google TV / Android TV",
                room = "Living Quarters",
                domain = "media_player",
                state = "playing",
                powerWatts = 145
            ),
            SmartDeviceEntity(
                id = "media_player.google_nest_hub",
                name = "Google Home Nest Hub Max",
                room = "Workshop",
                domain = "media_player",
                state = "online",
                powerWatts = 30
            ),
            SmartDeviceEntity(
                id = "media_player.chromecast_ultra",
                name = "Chromecast Ultra 4K Display Receiver",
                room = "Garage",
                domain = "media_player",
                state = "standby",
                powerWatts = 15
            )
        )
    }

    /**
     * Pre-programmed Stark Smart Home Protocol Scenes
     */
    fun getAvailableProtocols(): List<SmartSceneProtocol> {
        return listOf(
            SmartSceneProtocol(
                id = "party_protocol",
                name = "HOUSE PARTY PROTOCOL",
                subtitle = "Disco arc pulsing, high-bass audio, subterranean garage unlocked",
                codePhrase = "party protocol",
                targetLighting = LightingPreset.STARK_GOLD,
                targetDefense = SecurityDefenseMode.STANDBY,
                vaultLocked = true,
                targetTempC = 20.0f
            ),
            SmartSceneProtocol(
                id = "suit_up_protocol",
                name = "CLEAN ROOM / SUIT UP",
                subtitle = "100% white lab luminescence, maximum HEPA filtration, vault unlocked",
                codePhrase = "suit up",
                targetLighting = LightingPreset.WHITE_LAB,
                targetDefense = SecurityDefenseMode.ACTIVE_DEFENSE,
                vaultLocked = false,
                targetTempC = 19.5f
            ),
            SmartSceneProtocol(
                id = "night_standby",
                name = "NIGHT STEALTH STANDBY",
                subtitle = "Dim purple stealth illumination, doors bolted, perimeter patrol engaged",
                codePhrase = "night standby",
                targetLighting = LightingPreset.STEALTH_DIM,
                targetDefense = SecurityDefenseMode.PATROL_SWEEP,
                vaultLocked = true,
                targetTempC = 20.5f
            ),
            SmartSceneProtocol(
                id = "code_black",
                name = "CODE BLACK LOCKDOWN",
                subtitle = "Crimson alert lighting, micro-repulsors armed, all blast gates sealed",
                codePhrase = "lockdown",
                targetLighting = LightingPreset.CRIMSON_MARK,
                targetDefense = SecurityDefenseMode.LOCKDOWN,
                vaultLocked = true,
                targetTempC = 21.0f
            )
        )
    }
}
