package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Local persistent store for user settings:
 * - Custom Gemini API Key (overrides or supplements default BuildConfig key)
 * - Selected Gemini Model
 * - GitHub Repository URL for In-App Updates
 * - Auto-check updates toggle
 */
class JarvisPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var customApiKey: String
        get() = prefs.getString(KEY_CUSTOM_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_API_KEY, value.trim()).apply()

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
        get() = prefs.getString(KEY_SMART_HOME_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SMART_HOME_TOKEN, value.trim()).apply()

    var smartHomeWebhookUrl: String
        get() = prefs.getString(KEY_SMART_HOME_WEBHOOK, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SMART_HOME_WEBHOOK, value.trim()).apply()

    var smartHomeAutoSync: Boolean
        get() = prefs.getBoolean(KEY_SMART_HOME_AUTOSYNC, true)
        set(value) = prefs.edit().putBoolean(KEY_SMART_HOME_AUTOSYNC, value).apply()

    // Multiple Voice Persona Settings
    var voiceProfile: String
        get() = prefs.getString(KEY_VOICE_PROFILE, DEFAULT_VOICE_PROFILE) ?: DEFAULT_VOICE_PROFILE
        set(value) = prefs.edit().putString(KEY_VOICE_PROFILE, value.trim()).apply()

    var voicePitch: Float
        get() = prefs.getFloat(KEY_VOICE_PITCH, 0.85f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_PITCH, value).apply()

    var voiceRate: Float
        get() = prefs.getFloat(KEY_VOICE_RATE, 0.98f)
        set(value) = prefs.edit().putFloat(KEY_VOICE_RATE, value).apply()

    // Security Permit Phone Calling
    var permitPhoneNumber: String
        get() = prefs.getString(KEY_PERMIT_PHONE, DEFAULT_PERMIT_PHONE) ?: DEFAULT_PERMIT_PHONE
        set(value) = prefs.edit().putString(KEY_PERMIT_PHONE, value.trim()).apply()

    // Google Home & TV settings
    var googleHomeWebhook: String
        get() = prefs.getString(KEY_GOOGLE_HOME_WEBHOOK, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GOOGLE_HOME_WEBHOOK, value.trim()).apply()

    var googleTvDeviceIp: String
        get() = prefs.getString(KEY_GOOGLE_TV_IP, "192.168.1.150") ?: "192.168.1.150"
        set(value) = prefs.edit().putString(KEY_GOOGLE_TV_IP, value.trim()).apply()

    companion object {
        private const val PREFS_NAME = "jarvis_hud_prefs"
        private const val KEY_CUSTOM_API_KEY = "custom_gemini_api_key"
        private const val KEY_SELECTED_MODEL = "selected_gemini_model"
        private const val KEY_GITHUB_REPO = "github_repo_owner_name"
        private const val KEY_LAST_CHECK_TS = "last_check_update_ts"

        private const val KEY_SMART_HOME_TYPE = "smart_home_plugin_type"
        private const val KEY_SMART_HOME_URL = "smart_home_base_url"
        private const val KEY_SMART_HOME_TOKEN = "smart_home_access_token"
        private const val KEY_SMART_HOME_WEBHOOK = "smart_home_webhook_url"
        private const val KEY_SMART_HOME_AUTOSYNC = "smart_home_auto_sync"

        private const val KEY_VOICE_PROFILE = "tts_voice_profile"
        private const val KEY_VOICE_PITCH = "tts_voice_pitch"
        private const val KEY_VOICE_RATE = "tts_voice_rate"
        private const val KEY_PERMIT_PHONE = "security_permit_phone"
        private const val KEY_GOOGLE_HOME_WEBHOOK = "google_home_webhook"
        private const val KEY_GOOGLE_TV_IP = "google_tv_device_ip"

        const val DEFAULT_MODEL = "gemini-2.5-flash"
        const val DEFAULT_REPO = "pawatps080/jarvis-mark-lxxxv"
        const val DEFAULT_SMART_HOME_TYPE = "HOME_ASSISTANT"
        const val DEFAULT_SMART_HOME_URL = "http://homeassistant.local:8123"
        const val DEFAULT_VOICE_PROFILE = "JARVIS_BRITISH_MAN"
        const val DEFAULT_PERMIT_PHONE = "+13105550199"
    }
}
