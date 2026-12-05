package com.example.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import com.example.util.NetworkErrorFormatter
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.home.matter.Matter
import com.google.android.gms.home.matter.commissioning.CommissioningRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * Outcome of initiating "Connect with Google" OAuth authorization.
 */
sealed class GoogleHomeAuthLaunchResult {
    data class Authorized(val accessToken: String, val email: String?) : GoogleHomeAuthLaunchResult()
    data class NeedsConsentUi(val intentSender: IntentSender) : GoogleHomeAuthLaunchResult()
    data class Error(val message: String) : GoogleHomeAuthLaunchResult()
}

/**
 * Integrates Google Home on Android via:
 * 1. Google Play Services OAuth (`Identity.getAuthorizationClient`) with Smart Device Management scope
 * 2. Google Play Services Matter Commissioning (`Matter.getCommissioningClient`)
 * 3. Google Smart Device Management (SDM) REST API for listing & controlling lights, switches, thermostats
 * 4. Dynamic live SHA-1 & package name lookup for the in-app Google Cloud Console setup guide
 */
class GoogleHomeService(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Reads the active signing certificate SHA-1 fingerprint for Google Cloud Console OAuth setup.
     */
    @Suppress("DEPRECATION")
    fun getSigningSha1Fingerprint(): String {
        return try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                    ?: pkgInfo.signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
            } else {
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            } ?: return "Unavailable on this build"

            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        } catch (_: Exception) {
            "Unavailable on this build"
        }
    }

    suspend fun checkMatterCommissioningAvailable(): Boolean = suspendCancellableCoroutine { cont ->
        try {
            val client = Matter.getCommissioningClient(context)
            // Verify client instantiation; full availability triggers when commissioning Matter devices
            if (cont.isActive) {
                cont.resume(client != null)
            }
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(false)
        }
    }

    /**
     * Initiates Google OAuth authorization via Play Services AuthorizationClient.
     */
    suspend fun requestGoogleHomeAuthorization(): GoogleHomeAuthLaunchResult =
        suspendCancellableCoroutine { cont ->
            try {
                val requestedScopes = listOf(
                    Scope(SCOPE_SDM_SERVICE),
                    Scope("email"),
                    Scope("profile")
                )
                val authRequest = AuthorizationRequest.builder()
                    .setRequestedScopes(requestedScopes)
                    .build()

                Identity.getAuthorizationClient(context)
                    .authorize(authRequest)
                    .addOnSuccessListener { result ->
                        if (!cont.isActive) return@addOnSuccessListener
                        val pending = result.pendingIntent
                        if (result.hasResolution() && pending != null) {
                            cont.resume(GoogleHomeAuthLaunchResult.NeedsConsentUi(pending.intentSender))
                        } else {
                            val token = result.accessToken.orEmpty()
                            if (token.isNotBlank()) {
                                cont.resume(GoogleHomeAuthLaunchResult.Authorized(token, result.toEmailOrNull()))
                            } else {
                                cont.resume(
                                    GoogleHomeAuthLaunchResult.Error(
                                        "Google sign-in completed, but no access token was returned. Verify your OAuth client in Google Cloud Console and try again."
                                    )
                                )
                            }
                        }
                    }
                    .addOnFailureListener { exc ->
                        if (!cont.isActive) return@addOnFailureListener
                        cont.resume(
                            GoogleHomeAuthLaunchResult.Error(
                                NetworkErrorFormatter.formatGoogleHomeError(exc, hasProjectId = true)
                            )
                        )
                    }
            } catch (e: Exception) {
                if (cont.isActive) {
                    cont.resume(
                        GoogleHomeAuthLaunchResult.Error(
                            NetworkErrorFormatter.formatGoogleHomeError(e, hasProjectId = true)
                        )
                    )
                }
            }
        }

    fun parseAuthorizationResultFromIntent(data: Intent?): Result<Pair<String, String?>> {
        return try {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken.orEmpty()
            if (token.isBlank()) {
                Result.failure(IllegalStateException("Google did not return an OAuth token. Please try connecting again."))
            } else {
                Result.success(token to authResult.toEmailOrNull())
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkErrorFormatter.formatGoogleHomeError(e, true), e))
        }
    }

    /**
     * Fetches the authenticated user's Google account email via OAuth userinfo endpoint.
     */
    suspend fun fetchUserEmail(accessToken: String): String? = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) return@withContext null
        try {
            val req = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v3/userinfo")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string() ?: return@withContext null
                JSONObject(body).optString("email").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Launches Android's native Google Home Matter device commissioning flow via play-services-home.
     */
    suspend fun launchMatterCommissioning(activity: Activity): Result<IntentSender> =
        suspendCancellableCoroutine { cont ->
            try {
                val request = CommissioningRequest.builder().build()
                Matter.getCommissioningClient(activity)
                    .commissionDevice(request)
                    .addOnSuccessListener { intentSender ->
                        if (cont.isActive) cont.resume(Result.success(intentSender))
                    }
                    .addOnFailureListener { exc ->
                        if (cont.isActive) {
                            cont.resume(
                                Result.failure(
                                    IllegalStateException(
                                        "Could not start Google Home Matter setup. Make sure Google Play Services and the Google Home app are installed."
                                    )
                                )
                            )
                        }
                    }
            } catch (e: Exception) {
                if (cont.isActive) {
                    cont.resume(
                        Result.failure(
                            IllegalStateException(
                                "Matter commissioning isn't available on this device. Install or update the Google Home app and Google Play Services."
                            )
                        )
                    )
                }
            }
        }

    /**
     * Fetches Google Home / Nest devices using the Smart Device Management (SDM) REST API.
     */
    suspend fun fetchSdmDevices(
        accessToken: String,
        projectId: String
    ): Result<List<SmartDeviceEntity>> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not signed in with Google yet. Tap Connect with Google first."))
        }
        val cleanProjectId = projectId.trim()
        if (cleanProjectId.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Connected with Google, but Device Access Project ID is empty. Enter your Project ID from Google Device Access Console or follow the setup guide."
                )
            )
        }

        val url = "https://smartdevicemanagement.googleapis.com/v1/enterprises/$cleanProjectId/devices"
        try {
            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val bodyErr = runCatching {
                        JSONObject(resp.body?.string().orEmpty()).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    return@withContext Result.failure(
                        IllegalStateException(
                            NetworkErrorFormatter.formatGoogleHomeError(
                                IllegalStateException("HTTP ${resp.code}: ${bodyErr ?: resp.message}"),
                                hasProjectId = true
                            )
                        )
                    )
                }

                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("devices") ?: return@withContext Result.success(emptyList())
                val devices = mutableListOf<SmartDeviceEntity>()

                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val fullName = obj.optString("name")
                    val type = obj.optString("type")
                    val traits = obj.optJSONObject("traits")
                    val customName = traits?.optJSONObject("sdm.devices.traits.Info")
                        ?.optString("customName")
                        ?.takeIf { it.isNotBlank() }

                    val parentRelations = obj.optJSONArray("parentRelations")
                    val roomName = parentRelations?.optJSONObject(0)?.optString("displayName")
                        ?.takeIf { it.isNotBlank() } ?: "Google Home"

                    val friendlyName = customName ?: parentRelations?.optJSONObject(0)
                        ?.optString("displayName")
                        ?.let { "$it ${type.substringAfterLast('.').lowercase().replaceFirstChar { c -> c.uppercase() }}" }
                        ?: type.substringAfterLast('.')

                    val domain = when {
                        type.contains("LIGHT", ignoreCase = true) ||
                            traits?.has("sdm.devices.traits.Brightness") == true ||
                            traits?.has("sdm.devices.traits.ColorSetting") == true -> "light"
                        type.contains("TV", ignoreCase = true) ||
                            type.contains("DISPLAY", ignoreCase = true) ||
                            type.contains("SPEAKER", ignoreCase = true) -> "media_player"
                        type.contains("THERMOSTAT", ignoreCase = true) -> "thermostat"
                        else -> "switch"
                    }

                    val onOffTrait = traits?.optJSONObject("sdm.devices.traits.OnOff")
                    val isOn = onOffTrait?.optBoolean("on", false) ?: false
                    val brightnessTrait = traits?.optJSONObject("sdm.devices.traits.Brightness")
                    val brightness = if (brightnessTrait != null) {
                        brightnessTrait.optInt("brightness", if (isOn) 100 else 0).coerceIn(0, 100)
                    } else null

                    val colorTrait = traits?.optJSONObject("sdm.devices.traits.ColorSetting")
                    val colorTemp = colorTrait?.optJSONObject("color")?.optInt("temperatureK")?.takeIf { it > 0 }
                    val spectrumRgb = colorTrait?.optJSONObject("color")?.optInt("spectrumRgb")
                    var hue: Float? = null
                    var sat: Float? = null
                    if (spectrumRgb != null && spectrumRgb > 0) {
                        val hsv = FloatArray(3)
                        Color.colorToHSV(0xFF000000.toInt() or spectrumRgb, hsv)
                        hue = hsv[0]
                        sat = hsv[1] * 100f
                    }

                    devices.add(
                        SmartDeviceEntity(
                            id = fullName,
                            name = friendlyName,
                            room = roomName,
                            domain = domain,
                            state = if (isOn) "on" else "off",
                            provider = SmartHomeProvider.GOOGLE_HOME,
                            isAvailable = true,
                            brightnessPercent = brightness,
                            supportsBrightness = domain == "light",
                            supportsColor = domain == "light" && (colorTrait != null),
                            supportsColorTemp = domain == "light" && (colorTrait != null),
                            colorHue = hue,
                            colorSaturation = sat,
                            colorTempKelvin = colorTemp
                        )
                    )
                }
                Result.success(devices)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkErrorFormatter.formatGoogleHomeError(e, hasProjectId = true), e))
        }
    }

    /**
     * Executes an SDM command on a Google Home device (On/Off, Brightness, Color).
     */
    suspend fun executeSdmCommand(
        accessToken: String,
        deviceName: String,
        command: String,
        params: Map<String, Any> = emptyMap()
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (accessToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Google session missing. Tap Connect with Google."))
        }
        val url = "https://smartdevicemanagement.googleapis.com/v1/$deviceName:executeCommand"
        try {
            val payload = JSONObject().apply {
                put("command", command)
                put("params", JSONObject(params))
            }.toString()

            val req = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(
                        IllegalStateException(
                            NetworkErrorFormatter.formatGoogleHomeError(
                                IllegalStateException("HTTP ${resp.code}: ${resp.message}")
                            )
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(NetworkErrorFormatter.formatGoogleHomeError(e), e))
        }
    }

    companion object {
        const val SCOPE_SDM_SERVICE = "https://www.googleapis.com/auth/sdm.service"

        fun hsvToRgbInt(hue: Float, saturationPct: Float = 100f): Int {
            val hsv = floatArrayOf(hue.coerceIn(0f, 360f), (saturationPct / 100f).coerceIn(0f, 1f), 1f)
            return Color.HSVToColor(hsv) and 0x00FFFFFF
        }

        fun hsvToRgbTriple(hue: Float, saturationPct: Float = 100f): List<Int> {
            val rgb = Color.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), (saturationPct / 100f).coerceIn(0f, 1f), 1f))
            return listOf(Color.red(rgb), Color.green(rgb), Color.blue(rgb))
        }

        fun kelvinToMireds(kelvin: Int): Int {
            val safe = kelvin.coerceIn(2000, 6500)
            return (1_000_000f / safe).roundToInt()
        }
    }
}

private fun AuthorizationResult.toEmailOrNull(): String? {
    return try {
        toGoogleSignInAccount()?.email
    } catch (_: Exception) {
        null
    }
}
