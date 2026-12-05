package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.DefaultMarketData
import com.example.data.DefaultWeatherData
import com.example.data.JarvisPersona
import com.example.data.JarvisRepository
import com.example.data.LightingPreset
import com.example.data.MarketAsset
import com.example.data.MarketCategory
import com.example.data.MessageSender
import com.example.data.RealDeviceTelemetry
import com.example.data.SecurityDefenseMode
import com.example.data.SmartHomeState
import com.example.data.SmartHomePluginConfig
import com.example.data.SmartHomePluginService
import com.example.data.SmartHomePluginType
import com.example.data.SmartDeviceEntity
import com.example.data.SmartSceneProtocol
import com.example.data.PluginConnectionState
import com.example.data.StarkWeatherLocation
import com.example.util.DeviceManager
import com.example.util.HudSoundManager
import com.example.util.HudSoundType
import com.example.util.SpeechManager
import com.example.util.TtsManager
import com.example.util.JarvisVoiceProfile
import com.example.util.SecurityPermitManager
import com.example.util.SecurityCallSession
import com.example.data.JarvisPreferences
import com.example.data.AppUpdateInfo
import com.example.data.UpdateChecker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SuitDiagnostics(
    val arcReactorOutput: Float = 98.4f,
    val coreTempKelvin: Int = 4120,
    val repulsorCharge: Float = 100.0f,
    val nanotechIntegrity: Float = 100.0f,
    val machVelocity: Float = 0.0f,
    val defenseShield: Float = 95.0f,
    val thrusterEfficiency: Float = 99.2f,
    val activeProtocols: List<String> = listOf("STARK_NET_SECURE", "MARK_LXXXV_MAIN", "FLIGHT_STABILIZER_V4")
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JarvisRepository()
    private val ttsManager = TtsManager(application)
    private val speechManager = SpeechManager(application)
    private val deviceManager = DeviceManager(application)
    private val hudSoundManager = HudSoundManager(application)
    val preferences = JarvisPreferences(application)
    private val updateChecker = UpdateChecker()

    // USER API KEY & MODEL SETTINGS STATE
    private val _userApiKey = MutableStateFlow(preferences.customApiKey)
    val userApiKey: StateFlow<String> = _userApiKey.asStateFlow()

    private val _selectedModel = MutableStateFlow(preferences.selectedModel)
    val selectedModel: StateFlow<String> = _selectedModel.asStateFlow()

    // GITHUB IN-APP UPDATE STATE
    private val _githubRepo = MutableStateFlow(preferences.githubRepo)
    val githubRepo: StateFlow<String> = _githubRepo.asStateFlow()

    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateError = MutableStateFlow<String?>(null)
    val updateError: StateFlow<String?> = _updateError.asStateFlow()

    // SECURITY PERMIT CALL SYSTEM
    private val securityPermitManager = SecurityPermitManager(application)
    val securityCallSession: StateFlow<SecurityCallSession> = securityPermitManager.currentSession
    private val _permitPhoneNumber = MutableStateFlow(preferences.permitPhoneNumber)
    val permitPhoneNumber: StateFlow<String> = _permitPhoneNumber.asStateFlow()

    // MULTIPLE VOICE & JARVIS MAN VOICE SYSTEM
    val activeVoiceProfile: StateFlow<JarvisVoiceProfile> = ttsManager.activeVoiceProfile
    private val _voicePitch = MutableStateFlow(preferences.voicePitch)
    val voicePitch: StateFlow<Float> = _voicePitch.asStateFlow()
    private val _voiceRate = MutableStateFlow(preferences.voiceRate)
    val voiceRate: StateFlow<Float> = _voiceRate.asStateFlow()

    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val isMuted: StateFlow<Boolean> = ttsManager.isMuted

    val isListening: StateFlow<Boolean> = speechManager.isListening
    val audioLevel: StateFlow<Float> = speechManager.audioLevel
    val recognizedText: StateFlow<String> = speechManager.recognizedText
    val speechError: StateFlow<String?> = speechManager.speechError

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _persona = MutableStateFlow(JarvisPersona.STARK_BUTLER)
    val persona: StateFlow<JarvisPersona> = _persona.asStateFlow()

    private val _diagnostics = MutableStateFlow(SuitDiagnostics())
    val diagnostics: StateFlow<SuitDiagnostics> = _diagnostics.asStateFlow()

    private val _scannedImage = MutableStateFlow<Bitmap?>(null)
    val scannedImage: StateFlow<Bitmap?> = _scannedImage.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // MARKETS & CRYPTO STATE
    private val _marketAssets = MutableStateFlow(DefaultMarketData.getInitialAssets())
    val marketAssets: StateFlow<List<MarketAsset>> = _marketAssets.asStateFlow()

    private val _selectedMarketCategory = MutableStateFlow(MarketCategory.ALL)
    val selectedMarketCategory: StateFlow<MarketCategory> = _selectedMarketCategory.asStateFlow()

    private val _isMarketsRefreshing = MutableStateFlow(false)
    val isMarketsRefreshing: StateFlow<Boolean> = _isMarketsRefreshing.asStateFlow()

    // WEATHER & ATMOSPHERIC STATE
    private val _weatherLocations = MutableStateFlow(DefaultWeatherData.getInitialLocations())
    val weatherLocations: StateFlow<List<StarkWeatherLocation>> = _weatherLocations.asStateFlow()

    private val _selectedWeatherLocationIndex = MutableStateFlow(0)
    val selectedWeatherLocationIndex: StateFlow<Int> = _selectedWeatherLocationIndex.asStateFlow()

    // DEVICE & SMART HOME STATE
    val deviceTelemetry: StateFlow<RealDeviceTelemetry> = deviceManager.deviceTelemetry

    private val smartHomePluginService = SmartHomePluginService()

    private val _smartHomeEntities = MutableStateFlow(smartHomePluginService.getDefaultEntities())
    val smartHomeEntities: StateFlow<List<SmartDeviceEntity>> = _smartHomeEntities.asStateFlow()

    private val _smartHomeProtocols = MutableStateFlow(smartHomePluginService.getAvailableProtocols())
    val smartHomeProtocols: StateFlow<List<SmartSceneProtocol>> = _smartHomeProtocols.asStateFlow()

    private val _isTestingPlugin = MutableStateFlow(false)
    val isTestingPlugin: StateFlow<Boolean> = _isTestingPlugin.asStateFlow()

    private val _smartHomeState = MutableStateFlow(
        SmartHomeState(
            activePluginConfig = SmartHomePluginConfig(
                type = runCatching { SmartHomePluginType.valueOf(preferences.smartHomePluginType) }
                    .getOrDefault(SmartHomePluginType.HOME_ASSISTANT),
                baseUrl = preferences.smartHomeBaseUrl,
                token = preferences.smartHomeToken,
                webhookUrl = preferences.smartHomeWebhookUrl,
                connectionState = PluginConnectionState.STANDBY
            )
        )
    )
    val smartHomeState: StateFlow<SmartHomeState> = _smartHomeState.asStateFlow()

    init {
        speechManager.onResultListener = { command ->
            sendUserMessage(command)
        }

        // Restore configured voice profile
        runCatching {
            val savedProfile = JarvisVoiceProfile.valueOf(preferences.voiceProfile)
            ttsManager.setVoiceProfile(savedProfile, preferences.voicePitch, preferences.voiceRate)
        }

        // Welcome greeting from J.A.R.V.I.S.
        initJarvisWelcome()

        // Background bridge sync
        if (preferences.smartHomeAutoSync) {
            viewModelScope.launch {
                delay(1200)
                testSmartHomeBridge(showTts = false)
            }
        }
    }

    private fun initJarvisWelcome() {
        val welcomeMsg = "Good day, sir. All Mark LXXXV systems, global market feeds, weather stations, and mansion automation arrays are online. How may I be of assistance?"
        _messages.value = listOf(
            ChatMessage(
                sender = MessageSender.JARVIS,
                text = welcomeMsg,
                telemetryTag = "SYSTEM INITIALIZED"
            )
        )
        viewModelScope.launch {
            delay(400)
            ttsManager.speak(welcomeMsg)
        }
    }

    fun setTab(index: Int) {
        if (_currentTab.value != index) {
            hudSoundManager.playTabSwitch(index)
        }
        _currentTab.value = index
    }

    fun playHudSound(type: HudSoundType) {
        hudSoundManager.playSound(type)
    }

    fun setPersona(newPersona: JarvisPersona) {
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        _persona.value = newPersona
        val confirmation = "Protocol adjusted, sir. Personality matrix updated to ${newPersona.title}."
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = confirmation,
            telemetryTag = "PROTOCOL UPDATE"
        )
        ttsManager.speak(confirmation)
    }

    fun toggleMute() {
        ttsManager.toggleMute()
        hudSoundManager.setSoundEnabled(!ttsManager.isMuted.value)
    }

    fun toggleVoiceListening() {
        if (speechManager.isListening.value) {
            speechManager.stopListening()
        } else {
            ttsManager.stop()
            speechManager.startListening()
        }
    }

    fun sendUserMessage(text: String, image: Bitmap? = null) {
        if (text.isBlank() && image == null) return

        val userMessage = ChatMessage(
            sender = MessageSender.USER,
            text = text.ifBlank { "Analyze this visual schematic, Jarvis." },
            imageBitmap = image,
            telemetryTag = "VOICE/INPUT"
        )
        _messages.value = _messages.value + userMessage

        if (image == null && checkAndExecuteSmartHomeVoiceCommand(text)) {
            return
        }

        _isThinking.value = true

        viewModelScope.launch {
            try {
                val reply = repository.sendMessage(
                    history = _messages.value,
                    newPrompt = text,
                    persona = _persona.value,
                    image = image,
                    userApiKey = _userApiKey.value,
                    modelName = _selectedModel.value
                )
                _isThinking.value = false
                val jarvisMessage = ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = reply,
                    telemetryTag = if (image != null) "OPTICAL ANALYSIS" else "AI SYNTHESIS"
                )
                _messages.value = _messages.value + jarvisMessage
                ttsManager.speak(reply)
            } catch (e: Exception) {
                _isThinking.value = false
                val errorMsg = "Apologies, sir. An anomaly occurred in the neural network: ${e.localizedMessage}"
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = errorMsg,
                    telemetryTag = "ERROR"
                )
                ttsManager.speak(errorMsg)
            }
        }
    }

    fun runDiagnosticCycle() {
        hudSoundManager.playSound(HudSoundType.DIAGNOSTICS_MODE)
        viewModelScope.launch {
            _isThinking.value = true
            val initialNotice = ChatMessage(
                sender = MessageSender.SYSTEM,
                text = "Initiating comprehensive diagnostics for Mark LXXXV Armor...",
                telemetryTag = "DIAG_SEQ_01"
            )
            _messages.value = _messages.value + initialNotice
            ttsManager.speak("Initiating diagnostic cycle, sir. Checking primary Arc Reactor and Repulsor capacitors.")

            delay(1200)
            _diagnostics.value = _diagnostics.value.copy(
                arcReactorOutput = (97.8f + (Math.random() * 2f).toFloat()).coerceAtMost(100f),
                coreTempKelvin = 4120 + (Math.random() * 80).toInt(),
                defenseShield = (94f + (Math.random() * 6f).toFloat()).coerceAtMost(100f),
                repulsorCharge = 100.0f
            )

            val reply = "Diagnostic check complete, sir. Primary Arc Reactor running at ${_diagnostics.value.arcReactorOutput}%. Core temperature is optimal. Nanotech matrix is at 100% integrity."
            _isThinking.value = false
            _messages.value = _messages.value + ChatMessage(
                sender = MessageSender.JARVIS,
                text = reply,
                telemetryTag = "DIAGNOSTICS COMPLETE"
            )
            ttsManager.speak(reply)
        }
    }

    fun triggerProtocol(protocolName: String) {
        hudSoundManager.playSound(HudSoundType.PROTOCOLS_MODE)
        val prompt = when (protocolName) {
            "HOUSE_PARTY" -> "Initiate House Party Protocol."
            "CLEAN_SLATE" -> "Prepare Clean Slate Protocol."
            "VERONICA" -> "Arm Veronica orbital Hulkbuster deployment."
            "IGOR_LIFT" -> "Deploy Mark XXXVIII Igor for heavy structural support."
            "STEALTH_MODE" -> "Engage Mark XV Sneaky cloaking and radar dampening."
            else -> "Execute protocol $protocolName"
        }
        sendUserMessage(prompt)
    }

    fun setScannedImage(bitmap: Bitmap?) {
        hudSoundManager.playSound(HudSoundType.SCANNER_MODE)
        _scannedImage.value = bitmap
    }

    fun clearHistory() {
        hudSoundManager.playSound(HudSoundType.ALERT_CHIME)
        ttsManager.stop()
        initJarvisWelcome()
    }

    // MARKETS & CRYPTO ACTIONS
    fun setMarketCategory(category: MarketCategory) {
        hudSoundManager.playSound(HudSoundType.MARKETS_MODE)
        _selectedMarketCategory.value = category
    }

    fun refreshMarketData() {
        hudSoundManager.playSound(HudSoundType.MARKETS_MODE)
        viewModelScope.launch {
            _isMarketsRefreshing.value = true
            delay(600)
            _marketAssets.value = _marketAssets.value.map { asset ->
                val deltaPercent = ((Math.random() * 1.2) - 0.5)
                val newPrice = (asset.price * (1 + deltaPercent / 100)).coerceAtLeast(1.0)
                val newSparkline = asset.sparkline.drop(1) + newPrice.toFloat()
                asset.copy(
                    price = newPrice,
                    changePercent = asset.changePercent + deltaPercent,
                    sparkline = newSparkline
                )
            }
            _isMarketsRefreshing.value = false
            ttsManager.speak("Global financial indices and crypto feeds refreshed, sir.")
        }
    }

    // WEATHER ACTIONS
    fun selectWeatherLocation(index: Int) {
        if (index in _weatherLocations.value.indices) {
            hudSoundManager.playSound(HudSoundType.WEATHER_MODE)
            _selectedWeatherLocationIndex.value = index
            val loc = _weatherLocations.value[index]
            ttsManager.speak("Atmospheric telemetry synchronized with ${loc.name}, sir.")
        }
    }

    fun toggleWeatherShield() {
        val idx = _selectedWeatherLocationIndex.value
        val list = _weatherLocations.value.toMutableList()
        val current = list[idx]
        val newState = !current.isShieldActive
        list[idx] = current.copy(isShieldActive = newState)
        _weatherLocations.value = list
        val msg = if (newState) "Precipitation dissipation shield engaged for ${current.name}." else "Precipitation shield deactivated."
        ttsManager.speak(msg)
    }

    fun toggleCloudSeeding() {
        val idx = _selectedWeatherLocationIndex.value
        val list = _weatherLocations.value.toMutableList()
        val current = list[idx]
        val newState = !current.isCloudSeedingActive
        list[idx] = current.copy(isCloudSeedingActive = newState)
        _weatherLocations.value = list
        val msg = if (newState) "Ozone cloud seeding flares deployed, sir." else "Cloud seeding protocol terminated."
        ttsManager.speak(msg)
    }

    fun adjustMicroClimateTemp(delta: Float) {
        val idx = _selectedWeatherLocationIndex.value
        val list = _weatherLocations.value.toMutableList()
        val current = list[idx]
        val newMod = (current.microClimateModifierTemp + delta).coerceIn(-10f, 10f)
        list[idx] = current.copy(microClimateModifierTemp = newMod)
        _weatherLocations.value = list
    }

    // DEVICE & SMART HOME ACTIONS
    fun toggleFlashlight() {
        val isOn = deviceManager.toggleFlashlight()
        ttsManager.speak(if (isOn) "Illumination active, sir." else "Illumination disengaged.")
    }

    fun adjustVolume(percent: Int) {
        deviceManager.adjustVolume(percent)
    }

    fun adjustBrightness(percent: Int) {
        deviceManager.adjustBrightness(percent)
    }

    fun toggleWifi() {
        deviceManager.toggleWifi()
    }

    fun toggleBluetooth() {
        deviceManager.toggleBluetooth()
    }

    fun toggleCombatDnd() {
        deviceManager.toggleDndCombat()
        val state = deviceTelemetry.value.isDndCombatActive
        ttsManager.speak(if (state) "Combat silence protocol engaged." else "Normal telemetry alerts restored.")
    }

    // SMART HOME PLUGIN CONTROLS & DISPATCH
    fun toggleWorkshopLight(force: Boolean? = null) {
        val newState = force ?: !_smartHomeState.value.isLightOn
        _smartHomeState.value = _smartHomeState.value.copy(isLightOn = newState)
        updateEntityState("light.workshop_arc_neons", if (newState) "on" else "off")
        ttsManager.speak(if (newState) "Workshop illumination online." else "Workshop illumination offline.")
        dispatchPluginCommand(
            domain = "light",
            service = if (newState) "turn_on" else "turn_off",
            entityId = "light.workshop_arc_neons"
        )
    }

    fun setLightingPreset(preset: LightingPreset) {
        _smartHomeState.value = _smartHomeState.value.copy(lightingPreset = preset, isLightOn = true)
        updateEntityState("light.workshop_arc_neons", "on", colorHex = preset.colorHex)
        ttsManager.speak("Workshop lighting adjusted to ${preset.label}.")
        dispatchPluginCommand(
            domain = "light",
            service = "turn_on",
            entityId = "light.workshop_arc_neons",
            parameters = mapOf("color_name" to preset.label)
        )
    }

    fun setDefenseMode(mode: SecurityDefenseMode) {
        _smartHomeState.value = _smartHomeState.value.copy(defenseMode = mode)
        ttsManager.speak("Stark perimeter security mode set to ${mode.label}, sir.")
        dispatchPluginCommand(
            domain = "alarm_control_panel",
            service = if (mode == SecurityDefenseMode.LOCKDOWN || mode == SecurityDefenseMode.ACTIVE_DEFENSE) "alarm_arm_away" else "alarm_arm_home",
            entityId = "alarm_control_panel.stark_perimeter"
        )
    }

    fun toggleVaultLock() {
        setVaultLocked(!_smartHomeState.value.isVaultLocked)
    }

    fun setVaultLocked(locked: Boolean) {
        _smartHomeState.value = _smartHomeState.value.copy(isVaultLocked = locked)
        updateEntityState("lock.subterranean_vault", if (locked) "locked" else "unlocked")
        ttsManager.speak(if (locked) "Subterranean armor vault hydraulically sealed." else "Armor vault unlocked, sir. Access granted.")
        dispatchPluginCommand(
            domain = "lock",
            service = if (locked) "lock" else "unlock",
            entityId = "lock.subterranean_vault"
        )
    }

    fun toggleGarageDoor() {
        setGarageDoor(!_smartHomeState.value.isGarageDoorOpen)
    }

    fun setGarageDoor(open: Boolean) {
        _smartHomeState.value = _smartHomeState.value.copy(isGarageDoorOpen = open)
        updateEntityState("cover.garage_hydraulic_gate", if (open) "open" else "closed")
        ttsManager.speak(if (open) "Sub-level roll gate opening for vehicle ingress." else "Sub-level roll gate secured.")
        dispatchPluginCommand(
            domain = "cover",
            service = if (open) "open_cover" else "close_cover",
            entityId = "cover.garage_hydraulic_gate"
        )
    }

    fun setTargetTemperature(tempC: Float) {
        val clamped = (tempC * 2).toInt() / 2f
        _smartHomeState.value = _smartHomeState.value.copy(targetIndoorTempC = clamped)
        updateEntityState("climate.mansion_hvac", "${clamped}°C")
        ttsManager.speak("HVAC climate calibrated to $clamped degrees Celsius, sir.")
        dispatchPluginCommand(
            domain = "climate",
            service = "set_temperature",
            entityId = "climate.mansion_hvac",
            parameters = mapOf("temperature" to clamped)
        )
    }

    fun toggleHologramProjector() {
        val newState = !_smartHomeState.value.isHologramActive
        _smartHomeState.value = _smartHomeState.value.copy(isHologramActive = newState)
        updateEntityState("switch.holographic_display", if (newState) "on" else "off")
        ttsManager.speak(if (newState) "3D Holographic projection array active." else "Holographic array switched to standby.")
        dispatchPluginCommand(
            domain = "switch",
            service = if (newState) "turn_on" else "turn_off",
            entityId = "switch.holographic_display"
        )
    }

    fun brewEspresso() {
        viewModelScope.launch {
            _smartHomeState.value = _smartHomeState.value.copy(isBrewingCoffee = true)
            updateEntityState("switch.stark_espresso_barista", "brewing")
            ttsManager.speak("Brewing a double espresso for you immediately, sir.")
            dispatchPluginCommand(
                domain = "switch",
                service = "turn_on",
                entityId = "switch.stark_espresso_barista"
            )
            delay(2500)
            _smartHomeState.value = _smartHomeState.value.copy(
                isBrewingCoffee = false,
                coffeeStatus = "ESPRESSO READY // 92°C PERFECT EXTRACTION"
            )
            updateEntityState("switch.stark_espresso_barista", "ready")
            ttsManager.speak("Your espresso is poured and ready in the workshop, Mr. Stark.")
        }
    }

    fun toggleSmartDevice(entityId: String) {
        val list = _smartHomeEntities.value.toMutableList()
        val index = list.indexOfFirst { it.id == entityId }
        if (index >= 0) {
            val entity = list[index]
            val isCurrentlyOn = entity.state.equals("on", ignoreCase = true) || entity.state.equals("unlocked", ignoreCase = true) || entity.state.equals("open", ignoreCase = true)
            val newState = when (entity.domain) {
                "lock" -> if (isCurrentlyOn) "locked" else "unlocked"
                "cover" -> if (isCurrentlyOn) "closed" else "open"
                else -> if (isCurrentlyOn) "off" else "on"
            }
            list[index] = entity.copy(state = newState)
            _smartHomeEntities.value = list

            // Keep high-level state in sync if matching main components
            when (entityId) {
                "light.workshop_arc_neons" -> _smartHomeState.value = _smartHomeState.value.copy(isLightOn = (newState == "on"))
                "lock.subterranean_vault" -> _smartHomeState.value = _smartHomeState.value.copy(isVaultLocked = (newState == "locked"))
                "cover.garage_hydraulic_gate" -> _smartHomeState.value = _smartHomeState.value.copy(isGarageDoorOpen = (newState == "open"))
                "switch.holographic_display" -> _smartHomeState.value = _smartHomeState.value.copy(isHologramActive = (newState == "on"))
            }

            val serviceName = when (entity.domain) {
                "lock" -> if (newState == "locked") "lock" else "unlock"
                "cover" -> if (newState == "open") "open_cover" else "close_cover"
                else -> if (newState == "on") "turn_on" else "turn_off"
            }
            dispatchPluginCommand(domain = entity.domain, service = serviceName, entityId = entityId)
            ttsManager.speak("${entity.name} is now $newState, sir.")
        }
    }

    // GOOGLE HOME & SMART TV ACTIONS
    fun broadcastToGoogleHome(message: String = "Sir, message broadcast to all Google Home devices throughout the facility.") {
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        ttsManager.speak("Broadcasting announcement through Google Home and Nest speaker grid.")
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.JARVIS,
            text = "GOOGLE HOME BROADCAST: $message",
            telemetryTag = "NEST AUDIO RELAY"
        )
        dispatchPluginCommand(
            domain = "media_player",
            service = "play_media",
            entityId = "media_player.google_nest_hub",
            parameters = mapOf("media_content_type" to "music", "media_content_id" to message)
        )
    }

    fun sendTvRemoteAction(command: String) {
        hudSoundManager.playSound(HudSoundType.BUTTON_TAP)
        val feedback = when (command) {
            "POWER" -> "Toggling TV power state."
            "UP" -> "TV Navigation: UP"
            "DOWN" -> "TV Navigation: DOWN"
            "LEFT" -> "TV Navigation: LEFT"
            "RIGHT" -> "TV Navigation: RIGHT"
            "OK" -> "TV Navigation: SELECT"
            "BACK" -> "TV Navigation: RETURN"
            "HOME" -> "Switching TV to Home Dashboard"
            "VOL_UP" -> "Increasing TV audio volume"
            "VOL_DOWN" -> "Decreasing TV audio volume"
            "MUTE" -> "Muting TV audio"
            "HDMI_1" -> "Switching input to HDMI 1 (Stark Core)"
            "HDMI_2" -> "Switching input to HDMI 2 (Console)"
            "APPS" -> "Launching Smart TV Media Hub"
            "CAST" -> "Casting J.A.R.V.I.S. HUD display to Smart TV"
            else -> "Executing TV command: $command"
        }
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "TV REMOTE: $feedback",
            telemetryTag = "TV IR/IP DISPATCH"
        )
        dispatchPluginCommand(
            domain = "remote",
            service = "send_command",
            entityId = "remote.living_room_tv",
            parameters = mapOf("command" to command)
        )
    }

    private fun updateEntityState(entityId: String, newState: String, colorHex: Long? = null) {
        val list = _smartHomeEntities.value.toMutableList()
        val index = list.indexOfFirst { it.id == entityId }
        if (index >= 0) {
            val entity = list[index]
            list[index] = entity.copy(
                state = newState,
                colorHex = colorHex ?: entity.colorHex
            )
            _smartHomeEntities.value = list
        }
    }

    fun executeSmartSceneProtocol(protocolId: String) {
        val protocol = _smartHomeProtocols.value.firstOrNull { it.id == protocolId } ?: return
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        _smartHomeState.value = _smartHomeState.value.copy(
            isLightOn = true,
            lightingPreset = protocol.targetLighting,
            defenseMode = protocol.targetDefense,
            isVaultLocked = protocol.vaultLocked,
            targetIndoorTempC = protocol.targetTempC
        )
        updateEntityState("light.workshop_arc_neons", "on", protocol.targetLighting.colorHex)
        updateEntityState("lock.subterranean_vault", if (protocol.vaultLocked) "locked" else "unlocked")
        updateEntityState("climate.mansion_hvac", "${protocol.targetTempC}°C")

        val announcement = "Executing ${protocol.name}, sir. ${protocol.subtitle}."
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "PROTOCOL ACTIVATED: ${protocol.name}\n${protocol.subtitle}\n• Lighting: ${protocol.targetLighting.label}\n• Defense: ${protocol.targetDefense.label}\n• Climate: ${protocol.targetTempC}°C",
            telemetryTag = "SMART HOME PROTOCOL"
        )
        ttsManager.speak(announcement)

        dispatchPluginCommand(
            domain = "scene",
            service = "turn_on",
            entityId = "scene.${protocol.id}"
        )
    }

    fun testSmartHomeBridge(showTts: Boolean = true) {
        _isTestingPlugin.value = true
        val config = _smartHomeState.value.activePluginConfig
        _smartHomeState.value = _smartHomeState.value.copy(
            activePluginConfig = config.copy(
                connectionState = PluginConnectionState.CONNECTING,
                errorMessage = null
            )
        )

        viewModelScope.launch {
            val result = smartHomePluginService.pingBridge(
                pluginType = config.type,
                baseUrl = config.baseUrl,
                token = config.token,
                webhookUrl = config.webhookUrl
            )

            _isTestingPlugin.value = false
            result.fold(
                onSuccess = { latency ->
                    hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
                    _smartHomeState.value = _smartHomeState.value.copy(
                        activePluginConfig = config.copy(
                            connectionState = PluginConnectionState.CONNECTED,
                            latencyMs = latency,
                            lastSyncTimestamp = System.currentTimeMillis(),
                            errorMessage = null
                        )
                    )
                    if (showTts) {
                        ttsManager.speak("Smart Home bridge synchronized. Latency is $latency milliseconds, sir.")
                    }
                },
                onFailure = { error ->
                    hudSoundManager.playSound(HudSoundType.ALERT_CHIME)
                    _smartHomeState.value = _smartHomeState.value.copy(
                        activePluginConfig = config.copy(
                            connectionState = PluginConnectionState.OFFLINE,
                            errorMessage = error.localizedMessage ?: "Connection timed out"
                        )
                    )
                    if (showTts) {
                        ttsManager.speak("Unable to synchronize Smart Home bridge: ${error.localizedMessage}")
                    }
                }
            )
        }
    }

    fun saveSmartHomePluginConfig(
        type: SmartHomePluginType,
        baseUrl: String,
        token: String,
        webhookUrl: String,
        autoSync: Boolean
    ) {
        preferences.smartHomePluginType = type.name
        preferences.smartHomeBaseUrl = baseUrl.trim()
        preferences.smartHomeToken = token.trim()
        preferences.smartHomeWebhookUrl = webhookUrl.trim()
        preferences.smartHomeAutoSync = autoSync

        val newConfig = SmartHomePluginConfig(
            type = type,
            baseUrl = baseUrl.trim(),
            token = token.trim(),
            webhookUrl = webhookUrl.trim(),
            connectionState = PluginConnectionState.STANDBY
        )
        _smartHomeState.value = _smartHomeState.value.copy(activePluginConfig = newConfig)
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        ttsManager.speak("Smart Home plugin configuration updated, sir.")
        testSmartHomeBridge(showTts = true)
    }

    private fun dispatchPluginCommand(
        domain: String,
        service: String,
        entityId: String,
        parameters: Map<String, Any> = emptyMap()
    ) {
        val config = _smartHomeState.value.activePluginConfig
        viewModelScope.launch {
            smartHomePluginService.dispatchServiceCall(
                pluginType = config.type,
                baseUrl = config.baseUrl,
                token = config.token,
                webhookUrl = config.webhookUrl,
                domain = domain,
                service = service,
                entityId = entityId,
                parameters = parameters
            )
        }
    }

    private fun checkAndExecuteSmartHomeVoiceCommand(input: String): Boolean {
        val text = input.lowercase().trim()
        when {
            text.contains("party protocol") || text.contains("house party") -> {
                executeSmartSceneProtocol("party_protocol")
                return true
            }
            text.contains("suit up") || text.contains("clean room") -> {
                executeSmartSceneProtocol("suit_up_protocol")
                return true
            }
            text.contains("night standby") || text.contains("good night") || text.contains("sleep protocol") -> {
                executeSmartSceneProtocol("night_standby")
                return true
            }
            text.contains("lockdown") || text.contains("code black") -> {
                executeSmartSceneProtocol("code_black")
                return true
            }
            text.contains("turn on lights") || text.contains("lights on") || text.contains("illuminate workshop") -> {
                toggleWorkshopLight(force = true)
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = "Illumination active across all workshop sectors, sir.",
                    telemetryTag = "SMART HOME ACTION"
                )
                return true
            }
            text.contains("turn off lights") || text.contains("lights off") || text.contains("lights out") || text.contains("darkness") -> {
                toggleWorkshopLight(force = false)
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = "Workshop illumination disengaged. Darkness protocol active.",
                    telemetryTag = "SMART HOME ACTION"
                )
                return true
            }
            text.contains("brew coffee") || text.contains("make espresso") || text.contains("pour coffee") || text.contains("need espresso") -> {
                brewEspresso()
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = "Double espresso extraction in progress at the workshop barista station.",
                    telemetryTag = "BARISTA DISPATCH"
                )
                return true
            }
            text.contains("lock vault") || text.contains("seal vault") -> {
                setVaultLocked(true)
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = "Armor vault hydraulically sealed and locked.",
                    telemetryTag = "VAULT DISPATCH"
                )
                return true
            }
            text.contains("unlock vault") || text.contains("open vault") -> {
                setVaultLocked(false)
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = "Armor vault hydraulic pressure released. Vault unlocked.",
                    telemetryTag = "VAULT DISPATCH"
                )
                return true
            }
            text.contains("open garage") -> {
                setGarageDoor(true)
                return true
            }
            text.contains("close garage") -> {
                setGarageDoor(false)
                return true
            }
            text.contains("ping bridge") || text.contains("test smart home") || text.contains("check bridge") -> {
                testSmartHomeBridge(showTts = true)
                return true
            }
            text.contains("call phone for permit") || text.contains("security call") || text.contains("call my phone") || text.contains("call phone") || text.contains("dial permit") -> {
                callPhoneForPermit("VOICE AUTHORIZATION PROTOCOL")
                return true
            }
            text.contains("jarvis man voice") || text.contains("british voice") || text.contains("jarvis voice") || text.contains("man voice") -> {
                setVoiceProfile(JarvisVoiceProfile.JARVIS_BRITISH_MAN)
                return true
            }
            text.contains("deep voice") || text.contains("baritone voice") -> {
                setVoiceProfile(JarvisVoiceProfile.JARVIS_BARITONE)
                return true
            }
            text.contains("friday voice") -> {
                setVoiceProfile(JarvisVoiceProfile.FRIDAY_IRISH)
                return true
            }
            text.contains("turn on tv") || text.contains("cast to tv") || text.contains("google tv") -> {
                toggleSmartDevice("media_player.living_room_google_tv")
                return true
            }
            text.contains("google home") || text.contains("nest hub") -> {
                toggleSmartDevice("media_player.google_nest_hub")
                return true
            }
            else -> return false
        }
    }

    // MULTIPLE VOICE & JARVIS MAN VOICE ACTIONS
    fun setVoiceProfile(profile: JarvisVoiceProfile) {
        preferences.voiceProfile = profile.name
        ttsManager.setVoiceProfile(profile, _voicePitch.value, _voiceRate.value)
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        ttsManager.speak("Vocal synthesis profile shifted to ${profile.title}, sir.")
    }

    fun previewVoice(profile: JarvisVoiceProfile) {
        ttsManager.previewVoice(profile)
    }

    fun updateVoicePitchAndRate(pitch: Float, rate: Float) {
        preferences.voicePitch = pitch
        preferences.voiceRate = rate
        _voicePitch.value = pitch
        _voiceRate.value = rate
        ttsManager.updatePitchAndRate(pitch, rate)
    }

    // SECURITY PERMIT PHONE CALLING
    fun setPermitPhoneNumber(number: String) {
        val trimmed = number.trim()
        preferences.permitPhoneNumber = trimmed
        _permitPhoneNumber.value = trimmed
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
    }

    fun callPhoneForPermit(reason: String = "LEVEL 7 PROTOCOL CLEARANCE") {
        hudSoundManager.playSound(HudSoundType.ALERT_CHIME)
        val phone = _permitPhoneNumber.value.ifBlank { "+13105550199" }
        ttsManager.speak("Security clearance required, sir. Placing an encrypted authorization call to your mobile phone.")
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "SECURITY PERMIT CALL INITIATED: Dialing $phone for $reason clearance.",
            telemetryTag = "CARRIER PERMIT UPLINK"
        )
        securityPermitManager.initiatePermitCall(phone, reason)
    }

    fun grantSecurityPermit() {
        securityPermitManager.grantPermit()
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        ttsManager.speak("Security permit authorization accepted, sir. Protocol clearance granted.")
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "AUTHORIZATION CONFIRMED: Permit validated. High-level protocol clearance unlocked.",
            telemetryTag = "CLEARANCE CONFIRMED"
        )
    }

    fun dismissSecurityCall() {
        securityPermitManager.dismissSession()
    }

    fun setUserApiKey(key: String) {
        val trimmed = key.trim()
        preferences.customApiKey = trimmed
        _userApiKey.value = trimmed
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        val msg = if (trimmed.isBlank()) {
            "Custom API key removed. Reverting to default Stark network key, sir."
        } else {
            "Neural uplink configured with custom API key, sir. Gemini AI core re-initialized."
        }
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = msg,
            telemetryTag = "API KEY CONFIGURED"
        )
        ttsManager.speak(msg)
    }

    fun setSelectedModel(model: String) {
        val trimmed = model.trim().ifBlank { JarvisPreferences.DEFAULT_MODEL }
        preferences.selectedModel = trimmed
        _selectedModel.value = trimmed
        hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
        ttsManager.speak("Neural model switched to $trimmed, sir.")
    }

    fun setGithubRepo(repo: String) {
        val clean = repo.replace("https://github.com/", "").replace(".git", "").trim('/')
        preferences.githubRepo = clean
        _githubRepo.value = clean
    }

    fun checkForUpdates(manual: Boolean = true) {
        _isCheckingUpdate.value = true
        _updateError.value = null
        hudSoundManager.playSound(HudSoundType.DIAGNOSTICS_MODE)
        if (manual) {
            ttsManager.speak("Querying satellite relay for Mark LXXXV firmware updates...")
        }

        viewModelScope.launch {
            try {
                val currentVersion = "1.0"
                val info = updateChecker.checkLatestRelease(
                    repoOwnerAndName = _githubRepo.value,
                    currentVersionName = currentVersion
                )
                _updateInfo.value = info
                _isCheckingUpdate.value = false
                preferences.lastCheckTimestamp = System.currentTimeMillis()

                if (info.hasUpdate) {
                    hudSoundManager.playSound(HudSoundType.ALERT_CHIME)
                    val vocal = "Update alert, sir. Mark LXXXV firmware ${info.latestVersion} is ready for installation."
                    ttsManager.speak(vocal)
                    _messages.value = _messages.value + ChatMessage(
                        sender = MessageSender.SYSTEM,
                        text = "NEW FIRMWARE DETECTED: ${info.latestVersion} (Current: v$currentVersion)\n${info.releaseNotes.take(160)}...",
                        telemetryTag = "OTA UPDATE"
                    )
                } else if (manual) {
                    hudSoundManager.playSound(HudSoundType.TACTICAL_PING)
                    val vocal = "All Mark LXXXV systems are current. Running latest version 1.0, sir."
                    ttsManager.speak(vocal)
                }
            } catch (e: Exception) {
                _isCheckingUpdate.value = false
                _updateError.value = e.localizedMessage ?: "Failed to query GitHub API"
                hudSoundManager.playSound(HudSoundType.ALERT_CHIME)
                if (manual) {
                    ttsManager.speak("Unable to reach GitHub update server, sir.")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
        hudSoundManager.shutdown()
        speechManager.stopListening()
        deviceManager.shutdown()
    }
}
