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

enum class SmartHomePluginType(
    val title: String,
    val defaultEndpoint: String,
    val description: String
) {
    HOME_ASSISTANT(
        title = "Home Assistant REST Bridge",
        defaultEndpoint = "http://homeassistant.local:8123",
        description = "Connects to Home Assistant instance via Bearer token to control real lights, switches, covers & climate."
    ),
    WEBHOOK_IOT(
        title = "HTTP Webhook / MQTT Gateway",
        defaultEndpoint = "https://maker.ifttt.com/trigger/... or local relay",
        description = "Dispatches lightweight JSON payloads to custom smart relays, Node-RED, or ESP32 controllers."
    ),
    STARK_MANSION_SIMULATOR(
        title = "Stark Mansion Quantum Bus",
        defaultEndpoint = "internal://stark-iot-bus.local",
        description = "Integrated high-speed simulated mansion automation with zero network latency."
    )
}

enum class PluginConnectionState(val label: String) {
    CONNECTED("ONLINE // SYNCHRONIZED"),
    CONNECTING("CONNECTING // HANDSHAKE..."),
    OFFLINE("OFFLINE // BRIDGE UNREACHABLE"),
    STANDBY("STANDBY // READY"),
    UNCONFIGURED("UNCONFIGURED // SETUP REQUIRED")
}

data class SmartDeviceEntity(
    val id: String,
    val name: String,
    val room: String,
    val domain: String, // "light", "switch", "lock", "climate", "cover", "appliance"
    val state: String, // "on", "off", "locked", "unlocked", "open", "closed", "21.5°C"
    val isAvailable: Boolean = true,
    val brightnessPercent: Int? = null,
    val powerWatts: Int? = null,
    val colorHex: Long? = null
)

data class SmartSceneProtocol(
    val id: String,
    val name: String,
    val subtitle: String,
    val codePhrase: String,
    val targetLighting: LightingPreset,
    val targetDefense: SecurityDefenseMode,
    val vaultLocked: Boolean,
    val targetTempC: Float
)

data class SmartHomePluginConfig(
    val type: SmartHomePluginType = SmartHomePluginType.HOME_ASSISTANT,
    val baseUrl: String = "http://homeassistant.local:8123",
    val token: String = "",
    val webhookUrl: String = "",
    val connectionState: PluginConnectionState = PluginConnectionState.STANDBY,
    val latencyMs: Long? = null,
    val lastSyncTimestamp: Long = 0L,
    val errorMessage: String? = null
)

data class SmartHomeState(
    // Workshop Lighting
    val isLightOn: Boolean = true,
    val lightingBrightness: Float = 0.85f,
    val lightingPreset: LightingPreset = LightingPreset.ARC_CYAN,

    // Security & Defense
    val defenseMode: SecurityDefenseMode = SecurityDefenseMode.PATROL_SWEEP,
    val perimeterBreaches: Int = 0,

    // Climate HVAC
    val hvacActive: Boolean = true,
    val targetIndoorTempC: Float = 21.5f,
    val airFiltrationQualityPercent: Int = 99,

    // Armor Vault & Garage
    val isVaultLocked: Boolean = true,
    val isGarageDoorOpen: Boolean = false,

    // Holographic Display Matrix
    val isHologramActive: Boolean = true,
    val hologramModel: String = "MARK_LXXXV_CHASSIS_3D",

    // Coffee / Espresso
    val isBrewingCoffee: Boolean = false,
    val coffeeStatus: String = "STANDBY // STARK ROAST READY",

    // Power Grid
    val mansionArcPowerKw: Float = 1450.8f,
    val isPowerGridFeedbackOn: Boolean = true,

    // Plugin Status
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
