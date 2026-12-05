package com.example.data

enum class SecurityDefenseMode(val label: String, val description: String) {
    ACTIVE_DEFENSE("ARMED DEFENSE", "Automated perimeter micro-repulsor turrets active"),
    PATROL_SWEEP("TACTICAL PATROL", "Infrared drone sweep & biometric monitoring"),
    STANDBY("STANDBY MONITOR", "Low-power radar & motion detection"),
    LOCKDOWN("CODE BLACK LOCKDOWN", "Blast shutters sealed, localized forcefield up")
}

enum class LightingPreset(val label: String, val colorHex: Long) {
    ARC_CYAN("ARC BLUE", 0xFF00E5FF),
    CRIMSON_MARK("MARK LXXXV RED", 0xFFFF3B30),
    STARK_GOLD("STARK GOLD", 0xFFFFD700),
    STEALTH_DIM("STEALTH PURPLE", 0xFF9D4EDD),
    WHITE_LAB("100% CLEAN ROOM", 0xFFFFFFFF)
}

enum class LightScene(
    val label: String,
    val subtitle: String,
    val brightnessPct: Int,
    val colorTempKelvin: Int,
    val colorHue: Float,
    val colorSat: Float
) {
    MOVIE(
        label = "Movie",
        subtitle = "20% • Warm Amber",
        brightnessPct = 20,
        colorTempKelvin = 2400,
        colorHue = 28f,
        colorSat = 70f
    ),
    NIGHT(
        label = "Night",
        subtitle = "10% • Soft Glow",
        brightnessPct = 10,
        colorTempKelvin = 2000,
        colorHue = 18f,
        colorSat = 85f
    ),
    BRIGHT(
        label = "Bright",
        subtitle = "100% • Daylight",
        brightnessPct = 100,
        colorTempKelvin = 5200,
        colorHue = 45f,
        colorSat = 5f
    )
}

enum class SmartHomeProvider(val label: String) {
    GOOGLE_HOME("Google Home"),
    HOME_ASSISTANT("Home Assistant"),
    ANDROID_TV("Android TV")
}

enum class SmartHomePluginType(
    val title: String,
    val defaultEndpoint: String,
    val description: String
) {
    HOME_ASSISTANT(
        title = "Home Assistant",
        defaultEndpoint = "http://homeassistant.local:8123",
        description = "Optional local fallback connecting to Home Assistant REST API with your server URL and token."
    ),
    WEBHOOK_IOT(
        title = "HTTP Webhook Gateway",
        defaultEndpoint = "https://maker.ifttt.com/trigger/...",
        description = "Dispatches JSON commands to custom webhooks, Node-RED, or ESP32 relays."
    )
}

enum class PluginConnectionState(val label: String) {
    CONNECTED("CONNECTED // LIVE"),
    CONNECTING("CONNECTING // HANDSHAKE..."),
    OFFLINE("OFFLINE // UNREACHABLE"),
    STANDBY("STANDBY // READY"),
    UNCONFIGURED("UNCONFIGURED // ENTER URL & TOKEN")
}

enum class GoogleHomeStatus(val label: String) {
    DISCONNECTED("NOT CONNECTED"),
    AUTHORIZING("WAITING FOR GOOGLE SIGN-IN..."),
    CONNECTED("CONNECTED WITH GOOGLE"),
    NEEDS_SETUP("CLOUD SETUP NEEDED"),
    ERROR("CONNECTION ISSUE")
}

data class GoogleHomeState(
    val status: GoogleHomeStatus = GoogleHomeStatus.DISCONNECTED,
    val accountEmail: String? = null,
    val accessToken: String = "",
    val deviceAccessProjectId: String = "",
    val appSha1Fingerprint: String = "",
    val packageName: String = "com.aistudio.jarvis.k7x9qp",
    val deviceCount: Int = 0,
    val matterCommissionAvailable: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

enum class TvConnectionStatus(val label: String) {
    DISCONNECTED("NOT CONNECTED"),
    SCANNING("SCANNING WI-FI FOR TVs..."),
    PAIRING_PIN_REQUIRED("ENTER TV PIN CODE"),
    CONNECTING("CONNECTING TO TV..."),
    CONNECTED("TV REMOTE CONNECTED"),
    ERROR("TV CONNECTION FAILED")
}

data class DiscoveredTvDevice(
    val name: String,
    val host: String,
    val port: Int = 6466,
    val isPaired: Boolean = false
)

data class TvAppShortcut(
    val label: String,
    val deepLink: String
)

data class TvRemoteState(
    val status: TvConnectionStatus = TvConnectionStatus.DISCONNECTED,
    val discoveredTvs: List<DiscoveredTvDevice> = emptyList(),
    val activeTv: DiscoveredTvDevice? = null,
    val isPoweredOn: Boolean = true,
    val isMuted: Boolean = false,
    val volumeLevel: Int = 0,
    val volumeMax: Int = 100,
    val errorMessage: String? = null,
    val lastActionMessage: String? = null
)

data class SmartDeviceEntity(
    val id: String,
    val name: String,
    val room: String,
    val domain: String, // "light", "switch", "media_player", "thermostat", "lock"
    val state: String, // "on", "off", "playing", "paused", "idle", "unavailable", etc.
    val provider: SmartHomeProvider = SmartHomeProvider.HOME_ASSISTANT,
    val isAvailable: Boolean = true,
    val brightnessPercent: Int? = null,
    val supportsBrightness: Boolean = domain == "light",
    val supportsColor: Boolean = false,
    val supportsColorTemp: Boolean = false,
    val colorHue: Float? = null,
    val colorSaturation: Float? = null,
    val colorTempKelvin: Int? = null,
    val minColorTempKelvin: Int = 2000,
    val maxColorTempKelvin: Int = 6500,
    val volumePercent: Int? = null,
    val isMuted: Boolean = false,
    val source: String? = null,
    val sourceList: List<String> = emptyList(),
    val colorHex: Long? = null
)

data class SmartHomePluginConfig(
    val type: SmartHomePluginType = SmartHomePluginType.HOME_ASSISTANT,
    val baseUrl: String = "http://homeassistant.local:8123",
    val token: String = "",
    val webhookUrl: String = "",
    val connectionState: PluginConnectionState = PluginConnectionState.UNCONFIGURED,
    val latencyMs: Long? = null,
    val lastSyncTimestamp: Long = 0L,
    val errorMessage: String? = null
)

data class SmartHomeState(
    val isLightOn: Boolean = false,
    val lightingPreset: LightingPreset = LightingPreset.ARC_CYAN,
    val defenseMode: SecurityDefenseMode = SecurityDefenseMode.PATROL_SWEEP,
    val targetIndoorTempC: Float = 21.5f,
    val isVaultLocked: Boolean = true,
    val isGarageDoorOpen: Boolean = false,
    val activePluginConfig: SmartHomePluginConfig = SmartHomePluginConfig()
)

data class RealDeviceTelemetry(
    val batteryPercent: Int = 88,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val batteryHealth: String = "GOOD",
    val batteryVoltageMv: Int = 4150,
    val batteryTempCelsius: Float = 31.2f,
    val isFlashlightOn: Boolean = false,
    val volumePercent: Int = 75,
    val brightnessPercent: Int = 80,
    val isWifiActive: Boolean = true,
    val isBluetoothActive: Boolean = true,
    val isDndCombatActive: Boolean = false
)
