package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Local persistent store for user settings & encrypted credentials:
 * - Gemini API Key stored encrypted via Android Keystore / EncryptedSharedPreferences
 * - Home Assistant access token stored encrypted via EncryptedSharedPreferences
 * - Persona, TTS pitch/rate, model, update repo, and weather unit preferences
 */
class JarvisPreferences(context: Context) {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val encryptedPrefs: SharedPreferences = createEncryptedPrefs(appContext)

    init {
        // Migrate any legacy plaintext API key or Smart Home token into encrypted storage
        val legacyKey = prefs.getString(KEY_CUSTOM_API_KEY, null)
        if (!legacyKey.isNullOrBlank() && encryptedPrefs.getString(KEY_CUSTOM_API_KEY, "").isNullOrBlank()) {
            encryptedPrefs.edit().putString(KEY_CUSTOM_API_KEY, legacyKey.trim()).apply()
        }
        if (prefs.contains(KEY_CUSTOM_API_KEY)) {
            prefs.edit().remove(KEY_CUSTOM_API_KEY).apply()
        }

        val legacyHaToken = prefs.getString(KEY_SMART_HOME_TOKEN, null)
        if (!legacyHaToken.isNullOrBlank() && encryptedPrefs.getString(KEY_SMART_HOME_TOKEN, "").isNullOrBlank()) {
            encryptedPrefs.edit().putString(KEY_SMART_HOME_TOKEN, legacyHaToken.trim()).apply()
        }
        if (prefs.contains(KEY_SMART_HOME_TOKEN)) {
            prefs.edit().remove(KEY_SMART_HOME_TOKEN).apply()
        }
    }

    private fun createEncryptedPrefs(ctx: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(ctx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                ctx,
                ENCRYPTED_PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            // Fallback only if hardware keystore is unavailable (e.g., JVM Robolectric tests)
            ctx.getSharedPreferences(ENCRYPTED_PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
        }
    }

    var customApiKey: String
        get() = encryptedPrefs.getString(KEY_CUSTOM_API_KEY, "") ?: ""
        set(value) {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) {
                encryptedPrefs.edit().remove(KEY_CUSTOM_API_KEY).apply()
            } else {
                encryptedPrefs.edit().putString(KEY_CUSTOM_API_KEY, trimmed).apply()
            }
        }

    fun hasApiKey(): Boolean = customApiKey.isNotBlank()

    fun deleteApiKey() {
        encryptedPrefs.edit().remove(KEY_CUSTOM_API_KEY).apply()
    }

    var selectedModel: String
        get() = prefs.getString(KEY_SELECTED_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) = prefs.edit().putString(KEY_SELECTED_MODEL, value.trim()).apply()

    var githubRepo: String
        get() = prefs.getString(KEY_GITHUB_REPO, DEFAULT_REPO) ?: DEFAULT_REPO
        set(value) = prefs.edit().putString(KEY_GITHUB_REPO, value.trim()).apply()

    var lastCheckTimestamp: Long
        get() = prefs.getLong(KEY_LAST_CHECK_TS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_CHECK_TS, value).apply()

    // Smart Home Plugin Configurations
    var smartHomePluginType: String
        get() = prefs.getString(KEY_SMART_HOME_TYPE, DEFAULT_SMART_HOME_TYPE) ?: DEFAULT_SMART_HOME_TYPE
        set(value) = prefs.edit().putString(KEY_SMART_HOME_TYPE, value.trim()).apply()

    var smartHomeBaseUrl: String
        get() = prefs.getString(KEY_SMART_HOME_URL, DEFAULT_SMART_HOME_URL) ?: DEFAULT_SMART_HOME_URL
        set(value) = prefs.edit().putString(KEY_SMART_HOME_URL, value.trim()).apply()

    var smartHomeToken: String
        get() = encryptedPrefs.getString(KEY_SMART_HOME_TOKEN, "") ?: ""
        set(value) {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) {
                encryptedPrefs.edit().remove(KEY_SMART_HOME_TOKEN).apply()
            } else {
                encryptedPrefs.edit().putString(KEY_SMART_HOME_TOKEN, trimmed).apply()
            }
        }

    var smartHomeWebhookUrl: String
        get() = prefs.getString(KEY_SMART_HOME_WEBHOOK, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SMART_HOME_WEBHOOK, value.trim()).apply()

    var smartHomeAutoSync: Boolean
        get() = prefs.getBoolean(KEY_SMART_HOME_AUTOSYNC, true)
        set(value) = prefs.edit().putBoolean(KEY_SMART_HOME_AUTOSYNC, value).apply()

    // Switchable Persona & Voice Settings (JARVIS, FRIDAY, ULTRON)
    var activePersona: String
        get() = prefs.getString(KEY_ACTIVE_PERSONA, DEFAULT_PERSONA) ?: DEFAULT_PERSONA
        set(value) = prefs.edit().putString(KEY_ACTIVE_PERSONA, value.trim()).apply()

    var voicePitch: Float
        get() = prefs.getFloat(KEY_VOICE_PITCH, 0.85f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_PITCH, value).apply()

    var voiceRate: Float
        get() = prefs.getFloat(KEY_VOICE_RATE, 0.96f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_RATE, value).apply()

    // Security Permit Phone Calling
    var permitPhoneNumber: String
        get() = prefs.getString(KEY_PERMIT_PHONE, DEFAULT_PERMIT_PHONE) ?: DEFAULT_PERMIT_PHONE
        set(value) = prefs.edit().putString(KEY_PERMIT_PHONE, value.trim()).apply()

    // Weather unit preference: "AUTO", "METRIC", "IMPERIAL"
    var weatherUnitMode: String
        get() = prefs.getString(KEY_WEATHER_UNIT_MODE, "AUTO") ?: "AUTO"
        set(value) = prefs.edit().putString(KEY_WEATHER_UNIT_MODE, value.trim()).apply()

    // Google Home & SDM API Persistence (Token encrypted)
    var googleHomeAccountEmail: String
        get() = prefs.getString(KEY_GOOGLE_HOME_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GOOGLE_HOME_EMAIL, value.trim()).apply()

    var googleHomeProjectId: String
        get() = prefs.getString(KEY_GOOGLE_HOME_PROJECT_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GOOGLE_HOME_PROJECT_ID, value.trim()).apply()

    var googleHomeAccessToken: String
        get() = encryptedPrefs.getString(KEY_GOOGLE_HOME_TOKEN, "") ?: ""
        set(value) {
            val trimmed = value.trim()
            if (trimmed.isEmpty()) {
                encryptedPrefs.edit().remove(KEY_GOOGLE_HOME_TOKEN).apply()
            } else {
                encryptedPrefs.edit().putString(KEY_GOOGLE_HOME_TOKEN, trimmed).apply()
            }
        }

    fun clearGoogleHomeSession() {
        encryptedPrefs.edit().remove(KEY_GOOGLE_HOME_TOKEN).apply()
        prefs.edit().remove(KEY_GOOGLE_HOME_EMAIL).apply()
    }

    // Android TV Remote v2 Persistence (Client mTLS Private Key & Cert stored encrypted)
    var tvSavedHost: String
        get() = prefs.getString(KEY_TV_SAVED_HOST, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TV_SAVED_HOST, value.trim()).apply()

    var tvSavedName: String
        get() = prefs.getString(KEY_TV_SAVED_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TV_SAVED_NAME, value.trim()).apply()

    var tvSavedPort: Int
        get() = prefs.getInt(KEY_TV_SAVED_PORT, 6466)
        set(value) = prefs.edit().putInt(KEY_TV_SAVED_PORT, value).apply()

    var tvPairedHostsCsv: String
        get() = prefs.getString(KEY_TV_PAIRED_HOSTS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TV_PAIRED_HOSTS, value).apply()

    var tvClientCertBase64: String
        get() = encryptedPrefs.getString(KEY_TV_CLIENT_CERT, "") ?: ""
        set(value) = encryptedPrefs.edit().putString(KEY_TV_CLIENT_CERT, value).apply()

    var tvClientPrivateKeyBase64: String
        get() = encryptedPrefs.getString(KEY_TV_CLIENT_KEY, "") ?: ""
        set(value) = encryptedPrefs.edit().putString(KEY_TV_CLIENT_KEY, value).apply()

    companion object {
        private const val PREFS_NAME = "jarvis_hud_prefs"
        private const val ENCRYPTED_PREFS_NAME = "jarvis_secure_encrypted_prefs"
        private const val ENCRYPTED_PREFS_FALLBACK_NAME = "jarvis_secure_fallback_prefs"

        private const val KEY_CUSTOM_API_KEY = "custom_gemini_api_key"
        private const val KEY_SELECTED_MODEL = "selected_gemini_model"
        private const val KEY_GITHUB_REPO = "github_repo_owner_name"
        private const val KEY_LAST_CHECK_TS = "last_check_update_ts"

        private const val KEY_SMART_HOME_TYPE = "smart_home_plugin_type"
        private const val KEY_SMART_HOME_URL = "smart_home_base_url"
        private const val KEY_SMART_HOME_TOKEN = "smart_home_access_token"
        private const val KEY_SMART_HOME_WEBHOOK = "smart_home_webhook_url"
        private const val KEY_SMART_HOME_AUTOSYNC = "smart_home_auto_sync"

        private const val KEY_ACTIVE_PERSONA = "active_voice_persona"
        private const val KEY_VOICE_PITCH = "tts_voice_pitch"
        private const val KEY_VOICE_RATE = "tts_voice_rate"
        private const val KEY_PERMIT_PHONE = "security_permit_phone"
        private const val KEY_WEATHER_UNIT_MODE = "weather_unit_mode"

        private const val KEY_GOOGLE_HOME_EMAIL = "google_home_email"
        private const val KEY_GOOGLE_HOME_PROJECT_ID = "google_home_project_id"
        private const val KEY_GOOGLE_HOME_TOKEN = "google_home_access_token"

        private const val KEY_TV_SAVED_HOST = "tv_saved_host"
        private const val KEY_TV_SAVED_NAME = "tv_saved_name"
        private const val KEY_TV_SAVED_PORT = "tv_saved_port"
        private const val KEY_TV_PAIRED_HOSTS = "tv_paired_hosts_csv"
        private const val KEY_TV_CLIENT_CERT = "tv_client_cert_b64"
        private const val KEY_TV_CLIENT_KEY = "tv_client_key_b64"

        const val DEFAULT_MODEL = "gemini-2.5-flash"
        const val DEFAULT_REPO = "pawatps080/jarvis-mark-lxxxv"
        const val DEFAULT_SMART_HOME_TYPE = "HOME_ASSISTANT"
        const val DEFAULT_SMART_HOME_URL = "http://homeassistant.local:8123"
        const val DEFAULT_PERSONA = "JARVIS"
        const val DEFAULT_PERMIT_PHONE = "+13105550199"
    }
}
