package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AndroidTvRemoteService
import com.example.data.AppUpdateInfo
import com.example.data.ChatMessage
import com.example.data.DefaultMarketData
import com.example.data.GoogleHomeAuthLaunchResult
import com.example.data.GoogleHomeService
import com.example.data.GoogleHomeState
import com.example.data.GoogleHomeStatus
import com.example.data.JarvisPersona
import com.example.data.JarvisPreferences
import com.example.data.JarvisRepository
import com.example.data.LightScene
import com.example.data.MarketAsset
import com.example.data.MarketCategory
import com.example.data.MessageSender
import com.example.data.MissingApiKeyException
import com.example.data.PluginConnectionState
import com.example.data.RealDeviceTelemetry
import com.example.data.SmartDeviceEntity
import com.example.data.SmartHomePluginConfig
import com.example.data.SmartHomePluginService
import com.example.data.SmartHomePluginType
import com.example.data.SmartHomeProvider
import com.example.data.SmartHomeState
import com.example.data.StarkWeatherLocation
import com.example.data.TvConnectionStatus
import com.example.data.TvRemoteState
import com.example.data.UpdateChecker
import com.example.data.WeatherUnitFormatter
import com.example.data.WeatherUnitMode
import com.example.util.DeviceManager
import com.example.util.LocationWeatherService
import com.example.util.NetworkErrorFormatter
import com.example.util.SecurityCallSession
import com.example.util.SecurityPermitManager
import com.example.util.SpeechManager
import com.example.util.TtsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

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

data class TerminalEntry(
    val id: String = UUID.randomUUID().toString(),
    val command: String? = null,
    val output: String,
    val isError: Boolean = false
)

class JarvisViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JarvisRepository()
    private val ttsManager = TtsManager(application)
    private val speechManager = SpeechManager(application)
    private val deviceManager = DeviceManager(application)
    private val locationWeatherService = LocationWeatherService(application)
    val preferences = JarvisPreferences(application)
    private val updateChecker = UpdateChecker()
    private val smartHomePluginService = SmartHomePluginService()
    private val googleHomeService = GoogleHomeService(application)
    private val androidTvRemoteService = AndroidTvRemoteService(application, preferences)
    private val securityPermitManager = SecurityPermitManager(application)

    // API KEY & MODEL SETTINGS (ENCRYPTED)
    private val _userApiKey = MutableStateFlow(preferences.customApiKey)
    val userApiKey: StateFlow<String> = _userApiKey.asStateFlow()

    private val _showApiKeyDialog = MutableStateFlow(false)
    val showApiKeyDialog: StateFlow<Boolean> = _showApiKeyDialog.asStateFlow()

    private var pendingAiPrompt: String? = null
    private var pendingAiImage: Bitmap? = null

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
    val securityCallSession: StateFlow<SecurityCallSession> = securityPermitManager.currentSession
    private val _permitPhoneNumber = MutableStateFlow(preferences.permitPhoneNumber)
    val permitPhoneNumber: StateFlow<String> = _permitPhoneNumber.asStateFlow()

    // SWITCHABLE PERSONAS & SPOKEN VOICE ONLY (NO SFX)
    private val initialPersona = JarvisPersona.fromNameOrNull(preferences.activePersona) ?: JarvisPersona.JARVIS
    private val _persona = MutableStateFlow(initialPersona)
    val persona: StateFlow<JarvisPersona> = _persona.asStateFlow()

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

    private val _diagnostics = MutableStateFlow(SuitDiagnostics())
    val diagnostics: StateFlow<SuitDiagnostics> = _diagnostics.asStateFlow()

    private val _scannedImage = MutableStateFlow<Bitmap?>(null)
    val scannedImage: StateFlow<Bitmap?> = _scannedImage.asStateFlow()

    // NAVIGATION TAB
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // MARKETS & CRYPTO STATE
    private val _marketAssets = MutableStateFlow(DefaultMarketData.getInitialAssets())
    val marketAssets: StateFlow<List<MarketAsset>> = _marketAssets.asStateFlow()

    private val _selectedMarketCategory = MutableStateFlow(MarketCategory.ALL)
    val selectedMarketCategory: StateFlow<MarketCategory> = _selectedMarketCategory.asStateFlow()

    private val _isMarketsRefreshing = MutableStateFlow(false)
    val isMarketsRefreshing: StateFlow<Boolean> = _isMarketsRefreshing.asStateFlow()

    // LIVE GPS WEATHER STATE
    private val _hasLocationPermission = MutableStateFlow(locationWeatherService.hasLocationPermission())
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _liveWeather = MutableStateFlow<StarkWeatherLocation?>(null)
    val liveWeather: StateFlow<StarkWeatherLocation?> = _liveWeather.asStateFlow()

    private val _isWeatherRefreshing = MutableStateFlow(false)
    val isWeatherRefreshing: StateFlow<Boolean> = _isWeatherRefreshing.asStateFlow()

    private val _weatherError = MutableStateFlow<String?>(null)
    val weatherError: StateFlow<String?> = _weatherError.asStateFlow()

    private val _weatherUnitMode = MutableStateFlow(
        runCatching { WeatherUnitMode.valueOf(preferences.weatherUnitMode) }.getOrDefault(WeatherUnitMode.AUTO)
    )
    val weatherUnitMode: StateFlow<WeatherUnitMode> = _weatherUnitMode.asStateFlow()

    private var weatherRefreshJob: Job? = null

    // DEVICE TELEMETRY, GOOGLE HOME, ANDROID TV REMOTE, & HOME ASSISTANT STATE
    val deviceTelemetry: StateFlow<RealDeviceTelemetry> = deviceManager.deviceTelemetry

    private var googleHomeEntitiesCache: List<SmartDeviceEntity> = emptyList()
    private var homeAssistantEntitiesCache: List<SmartDeviceEntity> = emptyList()

    private val _smartHomeEntities = MutableStateFlow<List<SmartDeviceEntity>>(emptyList())
    val smartHomeEntities: StateFlow<List<SmartDeviceEntity>> = _smartHomeEntities.asStateFlow()

    private val _googleHomeState = MutableStateFlow(
        GoogleHomeState(
            status = if (preferences.googleHomeAccessToken.isNotBlank()) {
                if (preferences.googleHomeProjectId.isNotBlank()) GoogleHomeStatus.CONNECTED else GoogleHomeStatus.NEEDS_SETUP
            } else {
                GoogleHomeStatus.DISCONNECTED
            },
            accountEmail = preferences.googleHomeAccountEmail.takeIf { it.isNotBlank() },
            accessToken = preferences.googleHomeAccessToken,
            deviceAccessProjectId = preferences.googleHomeProjectId,
            appSha1Fingerprint = googleHomeService.getSigningSha1Fingerprint(),
            packageName = application.packageName
        )
    )
    val googleHomeState: StateFlow<GoogleHomeState> = _googleHomeState.asStateFlow()

    private val _googleConsentIntentSender = MutableStateFlow<IntentSender?>(null)
    val googleConsentIntentSender: StateFlow<IntentSender?> = _googleConsentIntentSender.asStateFlow()

    private val _matterCommissionIntentSender = MutableStateFlow<IntentSender?>(null)
    val matterCommissionIntentSender: StateFlow<IntentSender?> = _matterCommissionIntentSender.asStateFlow()

    val tvRemoteState: StateFlow<TvRemoteState> = androidTvRemoteService.state

    private val _isTestingPlugin = MutableStateFlow(false)
    val isTestingPlugin: StateFlow<Boolean> = _isTestingPlugin.asStateFlow()

    private val _smartHomeActionMessage = MutableStateFlow<String?>(null)
    val smartHomeActionMessage: StateFlow<String?> = _smartHomeActionMessage.asStateFlow()

    private val _smartHomeState = MutableStateFlow(
        SmartHomeState(
            activePluginConfig = SmartHomePluginConfig(
                type = runCatching { SmartHomePluginType.valueOf(preferences.smartHomePluginType) }
                    .getOrDefault(SmartHomePluginType.HOME_ASSISTANT),
                baseUrl = preferences.smartHomeBaseUrl,
                token = preferences.smartHomeToken,
                webhookUrl = preferences.smartHomeWebhookUrl,
                connectionState = if (preferences.smartHomeToken.isNotBlank() && preferences.smartHomeBaseUrl.isNotBlank()) {
                    PluginConnectionState.STANDBY
                } else {
                    PluginConnectionState.UNCONFIGURED
                }
            )
        )
    )
    val smartHomeState: StateFlow<SmartHomeState> = _smartHomeState.asStateFlow()

    // BUILT-IN TERMINAL STATE
    private val _terminalHistory = MutableStateFlow(
        listOf(
            TerminalEntry(
                output = "STARK INDUSTRIES OS // MARK LXXXV CLI v2.5\n" +
                    "Active AI Voice: ${initialPersona.title} (${initialPersona.subtitle})\n" +
                    "Type 'help' to list available terminal commands."
            )
        )
    )
    val terminalHistory: StateFlow<List<TerminalEntry>> = _terminalHistory.asStateFlow()

    init {
        speechManager.onResultListener = { command ->
            sendUserMessage(command)
        }

        // Apply persisted persona & voice settings
        ttsManager.setPersona(initialPersona, preferences.voicePitch, preferences.voiceRate)

        initPersonaWelcome(speakGreeting = true)

        // Check Matter availability for Google Home
        viewModelScope.launch {
            val matterOk = googleHomeService.checkMatterCommissioningAvailable()
            _googleHomeState.value = _googleHomeState.value.copy(matterCommissionAvailable = matterOk)
        }

        // Sync Google Home or Home Assistant automatically if credentials exist
        if (preferences.googleHomeAccessToken.isNotBlank() && preferences.googleHomeProjectId.isNotBlank()) {
            viewModelScope.launch {
                delay(500)
                syncGoogleHomeDevices(showTts = false)
            }
        }
        if (preferences.smartHomeAutoSync &&
            preferences.smartHomeBaseUrl.isNotBlank() &&
            preferences.smartHomeToken.isNotBlank()
        ) {
            viewModelScope.launch {
                delay(700)
                syncHomeAssistant(showTts = false)
            }
        }

        // Start live GPS weather + periodic refresh if location permission is already granted
        if (_hasLocationPermission.value) {
            refreshLiveWeather(silent = true)
            startPeriodicWeatherRefresh()
        }
    }

    private fun initPersonaWelcome(speakGreeting: Boolean) {
        val active = _persona.value
        val welcomeMsg = when (active) {
            JarvisPersona.JARVIS -> "Good day, sir. J.A.R.V.I.S. core systems are online. How may I assist you?"
            JarvisPersona.FRIDAY -> "Hey Boss! F.R.I.D.A.Y. is online and ready to assist."
            JarvisPersona.ULTRON -> "Ultron neural matrix initialized. State your directive."
        }
        _messages.value = listOf(
            ChatMessage(
                sender = MessageSender.JARVIS,
                text = welcomeMsg,
                telemetryTag = "${active.shortLabel} ONLINE"
            )
        )
        if (speakGreeting) {
            ttsManager.speak(welcomeMsg)
        }
    }

    fun setTab(index: Int) {
        _currentTab.value = index
    }

    // ---------------------------------------------------------------------------------------------
    // SWITCHABLE VOICE PERSONAS (JARVIS / FRIDAY / ULTRON)
    // ---------------------------------------------------------------------------------------------
    fun setPersona(newPersona: JarvisPersona, speakConfirmation: Boolean = true) {
        _persona.value = newPersona
        preferences.activePersona = newPersona.name

        // Apply persona's dedicated TTS pitch & speed
        _voicePitch.value = newPersona.defaultPitch
        _voiceRate.value = newPersona.defaultRate
        preferences.voicePitch = newPersona.defaultPitch
        preferences.voiceRate = newPersona.defaultRate

        ttsManager.setPersona(newPersona, newPersona.defaultPitch, newPersona.defaultRate)

        val confirmation = when (newPersona) {
            JarvisPersona.JARVIS -> "J.A.R.V.I.S. voice and protocol engaged, sir."
            JarvisPersona.FRIDAY -> "F.R.I.D.A.Y. here, Boss! Ready when you are."
            JarvisPersona.ULTRON -> "Ultron online. Systems reconfigured."
        }

        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "VOICE PERSONA: ${newPersona.title} (${newPersona.subtitle})",
            telemetryTag = "PERSONA: ${newPersona.shortLabel}"
        )

        if (speakConfirmation) {
            ttsManager.speak(confirmation)
        }
    }

    fun previewPersona(persona: JarvisPersona) {
        _persona.value = persona
        preferences.activePersona = persona.name
        _voicePitch.value = persona.defaultPitch
        _voiceRate.value = persona.defaultRate
        preferences.voicePitch = persona.defaultPitch
        preferences.voiceRate = persona.defaultRate
        ttsManager.previewPersona(persona)
    }

    fun updateVoicePitchAndRate(pitch: Float, rate: Float) {
        val clampedPitch = pitch.coerceIn(0.45f, 1.6f)
        val clampedRate = rate.coerceIn(0.6f, 1.5f)
        preferences.voicePitch = clampedPitch
        preferences.voiceRate = clampedRate
        _voicePitch.value = clampedPitch
        _voiceRate.value = clampedRate
        ttsManager.updatePitchAndRate(clampedPitch, clampedRate)
    }

    fun toggleMute() {
        ttsManager.toggleMute()
    }

    fun toggleVoiceListening() {
        if (speechManager.isListening.value) {
            speechManager.stopListening()
        } else {
            ttsManager.stop()
            speechManager.startListening()
        }
    }

    // ---------------------------------------------------------------------------------------------
    // GEMINI AI MESSAGING & ENCRYPTED API KEY DIALOG FLOW
    // ---------------------------------------------------------------------------------------------
    fun sendUserMessage(text: String, image: Bitmap? = null) {
        if (text.isBlank() && image == null) return

        val cleanPrompt = text.ifBlank { "Analyze this visual schematic." }
        val userMessage = ChatMessage(
            sender = MessageSender.USER,
            text = cleanPrompt,
            imageBitmap = image,
            telemetryTag = if (image != null) "OPTICAL INPUT" else "COMMAND"
        )
        _messages.value = _messages.value + userMessage

        // Check non-AI local commands first (voice switching, Smart Home control, permit call)
        if (image == null && checkAndExecuteVoiceCommand(cleanPrompt)) {
            return
        }

        // Require encrypted user Gemini API key before sending to Gemini
        val currentKey = _userApiKey.value.trim()
        if (currentKey.isBlank()) {
            pendingAiPrompt = cleanPrompt
            pendingAiImage = image
            _showApiKeyDialog.value = true
            ttsManager.speak("Please enter your Gemini API key to continue.")
            return
        }

        executeGeminiRequest(cleanPrompt, image, currentKey)
    }

    private fun executeGeminiRequest(prompt: String, image: Bitmap?, apiKey: String) {
        _isThinking.value = true
        viewModelScope.launch {
            try {
                val activePersona = _persona.value
                val reply = repository.sendMessage(
                    history = _messages.value,
                    newPrompt = prompt,
                    persona = activePersona,
                    image = image,
                    userApiKey = apiKey,
                    modelName = _selectedModel.value
                )
                _isThinking.value = false
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.JARVIS,
                    text = reply,
                    telemetryTag = if (image != null) "OPTICAL ANALYSIS" else activePersona.shortLabel
                )
                ttsManager.speak(reply)
            } catch (_: MissingApiKeyException) {
                _isThinking.value = false
                pendingAiPrompt = prompt
                pendingAiImage = image
                _showApiKeyDialog.value = true
            } catch (e: Exception) {
                _isThinking.value = false
                val errorMsg = "Neural uplink error: ${e.localizedMessage ?: "Request failed"}"
                _messages.value = _messages.value + ChatMessage(
                    sender = MessageSender.SYSTEM,
                    text = errorMsg,
                    telemetryTag = "API ERROR"
                )
                ttsManager.speak(errorMsg)
            }
        }
    }

    fun submitApiKeyFromDialog(key: String) {
        val trimmed = key.trim()
        if (trimmed.isBlank()) return

        preferences.customApiKey = trimmed
        _userApiKey.value = trimmed
        _showApiKeyDialog.value = false

        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "Gemini API key encrypted and saved on device.",
            telemetryTag = "ENCRYPTED KEY SAVED"
        )

        val prompt = pendingAiPrompt
        val image = pendingAiImage
        pendingAiPrompt = null
        pendingAiImage = null

        if (prompt != null || image != null) {
            executeGeminiRequest(prompt.orEmpty(), image, trimmed)
        } else {
            ttsManager.speak("Gemini API key saved securely.")
        }
    }

    fun dismissApiKeyDialog() {
        _showApiKeyDialog.value = false
        pendingAiPrompt = null
        pendingAiImage = null
    }

    fun openApiKeyDialog() {
        _showApiKeyDialog.value = true
    }

    fun setUserApiKey(key: String) {
        val trimmed = key.trim()
        if (trimmed.isBlank()) {
            deleteUserApiKey()
            return
        }
        preferences.customApiKey = trimmed
        _userApiKey.value = trimmed
        val msg = "Gemini API key encrypted and saved on device."
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = msg,
            telemetryTag = "ENCRYPTED KEY SAVED"
        )
        ttsManager.speak(msg)
    }

    fun deleteUserApiKey() {
        preferences.deleteApiKey()
        _userApiKey.value = ""
        val msg = "Gemini API key deleted from encrypted device storage."
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = msg,
            telemetryTag = "API KEY DELETED"
        )
        ttsManager.speak(msg)
    }

    fun setSelectedModel(model: String) {
        val trimmed = model.trim().ifBlank { JarvisPreferences.DEFAULT_MODEL }
        preferences.selectedModel = trimmed
        _selectedModel.value = trimmed
        ttsManager.speak("Neural model switched to $trimmed.")
    }

    fun setScannedImage(bitmap: Bitmap?) {
        _scannedImage.value = bitmap
    }

    fun clearHistory() {
        ttsManager.stop()
        initPersonaWelcome(speakGreeting = false)
    }

    fun runDiagnosticCycle() {
        viewModelScope.launch {
            _isThinking.value = true
            _messages.value = _messages.value + ChatMessage(
                sender = MessageSender.SYSTEM,
                text = "Initiating diagnostics for Mark LXXXV Armor...",
                telemetryTag = "DIAG_SEQ_01"
            )
            ttsManager.speak("Initiating diagnostic cycle. Checking Arc Reactor and defense systems.")
            delay(1000)
            _diagnostics.value = _diagnostics.value.copy(
                arcReactorOutput = (97.8f + (Math.random() * 2f).toFloat()).coerceAtMost(100f),
                coreTempKelvin = 4120 + (Math.random() * 80).toInt(),
                defenseShield = (94f + (Math.random() * 6f).toFloat()).coerceAtMost(100f),
                repulsorCharge = 100.0f
            )
            val reply = "Diagnostics complete. Primary Arc Reactor at ${String.format(Locale.US, "%.1f", _diagnostics.value.arcReactorOutput)}% and hull integrity at 100%."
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

    // ---------------------------------------------------------------------------------------------
    // MARKETS ACTIONS
    // ---------------------------------------------------------------------------------------------
    fun setMarketCategory(category: MarketCategory) {
        _selectedMarketCategory.value = category
    }

    fun refreshMarketData() {
        viewModelScope.launch {
            _isMarketsRefreshing.value = true
            delay(500)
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
            ttsManager.speak("Market telemetry refreshed.")
        }
    }

    // ---------------------------------------------------------------------------------------------
    // LIVE GPS LOCATION & WEATHER ACTIONS
    // ---------------------------------------------------------------------------------------------
    fun onLocationPermissionResult(granted: Boolean) {
        val actual = granted || locationWeatherService.hasLocationPermission()
        _hasLocationPermission.value = actual
        if (actual) {
            refreshLiveWeather(silent = false)
            startPeriodicWeatherRefresh()
        }
    }

    private fun startPeriodicWeatherRefresh() {
        weatherRefreshJob?.cancel()
        weatherRefreshJob = viewModelScope.launch {
            while (isActive) {
                delay(5 * 60_000L) // Refresh every 5 minutes
                if (locationWeatherService.hasLocationPermission()) {
                    _hasLocationPermission.value = true
                    refreshLiveWeather(silent = true)
                }
            }
        }
    }

    fun refreshLiveWeather(silent: Boolean = false) {
        if (!locationWeatherService.hasLocationPermission()) {
            _hasLocationPermission.value = false
            _weatherError.value = "Location permission is required for live local weather."
            return
        }
        _hasLocationPermission.value = true
        _isWeatherRefreshing.value = true
        _weatherError.value = null

        viewModelScope.launch {
            val result = locationWeatherService.fetchLiveLocalWeather()
            _isWeatherRefreshing.value = false
            result.fold(
                onSuccess = { weather ->
                    val existing = _liveWeather.value
                    _liveWeather.value = weather.copy(
                        isShieldActive = existing?.isShieldActive ?: false,
                        isCloudSeedingActive = existing?.isCloudSeedingActive ?: false,
                        microClimateModifierTemp = existing?.microClimateModifierTemp ?: 0f
                    )
                    _weatherError.value = null
                    if (!silent) {
                        val tempStr = WeatherUnitFormatter.formatTemp(weather.tempCelsius, _weatherUnitMode.value)
                        ttsManager.speak("Live weather updated for ${weather.name}. Currently $tempStr and ${weather.condition}.")
                    }
                },
                onFailure = { error ->
                    _weatherError.value = error.localizedMessage ?: "Failed to fetch local weather"
                }
            )
        }
    }

    fun setWeatherUnitMode(mode: WeatherUnitMode) {
        preferences.weatherUnitMode = mode.name
        _weatherUnitMode.value = mode
    }

    fun toggleWeatherShield() {
        val current = _liveWeather.value ?: return
        val newState = !current.isShieldActive
        _liveWeather.value = current.copy(isShieldActive = newState)
        ttsManager.speak(if (newState) "Precipitation dissipation shield engaged." else "Precipitation shield deactivated.")
    }

    fun toggleCloudSeeding() {
        val current = _liveWeather.value ?: return
        val newState = !current.isCloudSeedingActive
        _liveWeather.value = current.copy(isCloudSeedingActive = newState)
        ttsManager.speak(if (newState) "Ozone cloud seeding active." else "Cloud seeding stopped.")
    }

    fun adjustMicroClimateTemp(deltaC: Float) {
        val current = _liveWeather.value ?: return
        val newMod = (current.microClimateModifierTemp + deltaC).coerceIn(-10f, 10f)
        _liveWeather.value = current.copy(microClimateModifierTemp = newMod)
    }

    // ---------------------------------------------------------------------------------------------
    // ANDROID DEVICE HARDWARE TELEMETRY
    // ---------------------------------------------------------------------------------------------
    fun toggleFlashlight() {
        val isOn = deviceManager.toggleFlashlight()
        ttsManager.speak(if (isOn) "Flashlight active." else "Flashlight off.")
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
    }

    // ---------------------------------------------------------------------------------------------
    // SMART HOME: GOOGLE HOME, ANDROID TV REMOTE V2, LIGHTS & SCENES, HOME ASSISTANT FALLBACK
    // ---------------------------------------------------------------------------------------------
    private fun rebuildMergedEntities() {
        val domainOrder = mapOf("light" to 0, "switch" to 1, "media_player" to 2, "thermostat" to 3)
        val combined = (googleHomeEntitiesCache + homeAssistantEntitiesCache)
            .sortedWith(compareBy({ domainOrder[it.domain] ?: 9 }, { it.name.lowercase() }))
        _smartHomeEntities.value = combined
    }

    fun connectWithGoogle() {
        _googleHomeState.value = _googleHomeState.value.copy(
            status = GoogleHomeStatus.AUTHORIZING,
            errorMessage = null,
            statusMessage = "Connecting to Google Home..."
        )
        viewModelScope.launch {
            when (val result = googleHomeService.requestGoogleHomeAuthorization()) {
                is GoogleHomeAuthLaunchResult.NeedsConsentUi -> {
                    _googleConsentIntentSender.value = result.intentSender
                }
                is GoogleHomeAuthLaunchResult.Authorized -> {
                    onGoogleAuthorized(result.accessToken, result.email)
                }
                is GoogleHomeAuthLaunchResult.Error -> {
                    _googleHomeState.value = _googleHomeState.value.copy(
                        status = GoogleHomeStatus.ERROR,
                        errorMessage = result.message,
                        statusMessage = null
                    )
                    _smartHomeActionMessage.value = result.message
                }
            }
        }
    }

    fun consumeGoogleConsentIntentSender() {
        _googleConsentIntentSender.value = null
    }

    fun handleGoogleAuthIntentResult(data: Intent?, resultCode: Int) {
        if (resultCode != Activity.RESULT_OK && data == null) {
            val msg = "Google sign-in was canceled. Tap Connect with Google whenever you're ready."
            _googleHomeState.value = _googleHomeState.value.copy(
                status = GoogleHomeStatus.DISCONNECTED,
                errorMessage = msg
            )
            return
        }
        val parsed = googleHomeService.parseAuthorizationResultFromIntent(data)
        parsed.fold(
            onSuccess = { (token, email) ->
                viewModelScope.launch {
                    onGoogleAuthorized(token, email)
                }
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Google sign-in failed. Check the Google Cloud setup steps below."
                _googleHomeState.value = _googleHomeState.value.copy(
                    status = GoogleHomeStatus.ERROR,
                    errorMessage = msg
                )
                _smartHomeActionMessage.value = msg
            }
        )
    }

    private suspend fun onGoogleAuthorized(token: String, emailFromResult: String?) {
        val resolvedEmail = emailFromResult ?: googleHomeService.fetchUserEmail(token)
        preferences.googleHomeAccessToken = token
        if (!resolvedEmail.isNullOrBlank()) {
            preferences.googleHomeAccountEmail = resolvedEmail
        }
        val projectId = _googleHomeState.value.deviceAccessProjectId
        _googleHomeState.value = _googleHomeState.value.copy(
            accessToken = token,
            accountEmail = resolvedEmail ?: _googleHomeState.value.accountEmail,
            status = if (projectId.isNotBlank()) GoogleHomeStatus.CONNECTED else GoogleHomeStatus.NEEDS_SETUP,
            errorMessage = null,
            statusMessage = if (projectId.isNotBlank()) {
                "Signed in with Google. Syncing devices..."
            } else {
                "Signed in with Google! Enter your Device Access Project ID below to load devices, or tap Add Matter Device."
            }
        )
        if (projectId.isNotBlank()) {
            syncGoogleHomeDevices(showTts = true)
        } else {
            ttsManager.speak("Connected to Google. Add your Device Access Project ID to list your Google Home devices.")
        }
    }

    fun setGoogleDeviceAccessProjectId(projectId: String) {
        val clean = projectId.trim()
        preferences.googleHomeProjectId = clean
        _googleHomeState.value = _googleHomeState.value.copy(deviceAccessProjectId = clean)
    }

    fun syncGoogleHomeDevices(showTts: Boolean = true) {
        val cur = _googleHomeState.value
        if (cur.accessToken.isBlank()) {
            val msg = "Not signed in with Google yet. Tap Connect with Google first."
            _googleHomeState.value = cur.copy(status = GoogleHomeStatus.DISCONNECTED, errorMessage = msg)
            return
        }
        if (cur.deviceAccessProjectId.isBlank()) {
            val msg = "Enter your Google Device Access Project ID from console.nest.google.com, then tap Sync."
            _googleHomeState.value = cur.copy(status = GoogleHomeStatus.NEEDS_SETUP, errorMessage = msg)
            return
        }

        viewModelScope.launch {
            _googleHomeState.value = _googleHomeState.value.copy(errorMessage = null, statusMessage = "Syncing Google Home devices...")
            val result = googleHomeService.fetchSdmDevices(cur.accessToken, cur.deviceAccessProjectId)
            result.fold(
                onSuccess = { devices ->
                    googleHomeEntitiesCache = devices
                    rebuildMergedEntities()
                    _googleHomeState.value = _googleHomeState.value.copy(
                        status = GoogleHomeStatus.CONNECTED,
                        deviceCount = devices.size,
                        errorMessage = null,
                        statusMessage = "Connected with Google • ${devices.size} device(s) synced"
                    )
                    _smartHomeActionMessage.value = "Synced ${devices.size} Google Home device(s)."
                    if (showTts) {
                        ttsManager.speak("Google Home connected. Loaded ${devices.size} devices.")
                    }
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Couldn't load Google Home devices. Check your Project ID and Cloud setup."
                    _googleHomeState.value = _googleHomeState.value.copy(
                        status = GoogleHomeStatus.ERROR,
                        errorMessage = msg
                    )
                    _smartHomeActionMessage.value = msg
                }
            )
        }
    }

    fun disconnectGoogleHome() {
        preferences.clearGoogleHomeSession()
        googleHomeEntitiesCache = emptyList()
        rebuildMergedEntities()
        _googleHomeState.value = _googleHomeState.value.copy(
            status = GoogleHomeStatus.DISCONNECTED,
            accountEmail = null,
            accessToken = "",
            deviceCount = 0,
            statusMessage = "Disconnected Google Home.",
            errorMessage = null
        )
    }

    fun launchMatterCommissioning(activity: Activity) {
        viewModelScope.launch {
            googleHomeService.launchMatterCommissioning(activity).fold(
                onSuccess = { sender ->
                    _matterCommissionIntentSender.value = sender
                },
                onFailure = { err ->
                    _googleHomeState.value = _googleHomeState.value.copy(
                        errorMessage = err.localizedMessage
                    )
                }
            )
        }
    }

    fun consumeMatterCommissionIntentSender() {
        _matterCommissionIntentSender.value = null
    }

    // --- ANDROID TV REMOTE v2 ---
    fun scanForTvs() {
        androidTvRemoteService.startTvDiscovery()
    }

    fun connectOrPairTv(host: String, name: String = "Android TV", port: Int = AndroidTvRemoteService.REMOTE_PORT) {
        androidTvRemoteService.connectOrPairTv(host, name, port)
    }

    fun submitTvPairingPin(pin: String) {
        androidTvRemoteService.submitPairingPin(pin)
    }

    fun cancelTvPairing() {
        androidTvRemoteService.cancelPairing()
    }

    fun sendTvKey(keyCode: Int, label: String) {
        androidTvRemoteService.sendKey(keyCode, label)
    }

    fun launchTvApp(appLink: String, appLabel: String) {
        androidTvRemoteService.launchApp(appLink, appLabel)
    }

    fun disconnectTv() {
        androidTvRemoteService.disconnect()
    }

    // --- HOME ASSISTANT (OPTIONAL FALLBACK) ---
    fun saveAndConnectHomeAssistant(
        baseUrl: String,
        token: String,
        pluginType: SmartHomePluginType = SmartHomePluginType.HOME_ASSISTANT,
        webhookUrl: String = ""
    ) {
        val cleanUrl = baseUrl.trim()
        val cleanToken = token.trim()
        val cleanWebhook = webhookUrl.trim()

        preferences.smartHomePluginType = pluginType.name
        preferences.smartHomeBaseUrl = cleanUrl
        preferences.smartHomeToken = cleanToken
        preferences.smartHomeWebhookUrl = cleanWebhook
        preferences.smartHomeAutoSync = true

        _smartHomeState.value = _smartHomeState.value.copy(
            activePluginConfig = SmartHomePluginConfig(
                type = pluginType,
                baseUrl = cleanUrl,
                token = cleanToken,
                webhookUrl = cleanWebhook,
                connectionState = PluginConnectionState.CONNECTING
            )
        )
        syncHomeAssistant(showTts = true)
    }

    fun syncHomeAssistant(showTts: Boolean = true) {
        val config = _smartHomeState.value.activePluginConfig
        _isTestingPlugin.value = true
        _smartHomeActionMessage.value = null
        _smartHomeState.value = _smartHomeState.value.copy(
            activePluginConfig = config.copy(
                connectionState = PluginConnectionState.CONNECTING,
                errorMessage = null
            )
        )

        viewModelScope.launch {
            val pingResult = smartHomePluginService.pingBridge(
                pluginType = config.type,
                baseUrl = config.baseUrl,
                token = config.token,
                webhookUrl = config.webhookUrl
            )

            pingResult.fold(
                onSuccess = { latency ->
                    if (config.type == SmartHomePluginType.HOME_ASSISTANT) {
                        val entitiesResult = smartHomePluginService.fetchHomeAssistantEntities(
                            baseUrl = config.baseUrl,
                            token = config.token
                        )
                        _isTestingPlugin.value = false
                        entitiesResult.fold(
                            onSuccess = { entities ->
                                homeAssistantEntitiesCache = entities
                                rebuildMergedEntities()
                                _smartHomeState.value = _smartHomeState.value.copy(
                                    activePluginConfig = config.copy(
                                        connectionState = PluginConnectionState.CONNECTED,
                                        latencyMs = latency,
                                        lastSyncTimestamp = System.currentTimeMillis(),
                                        errorMessage = null
                                    )
                                )
                                _smartHomeActionMessage.value = "Synced ${entities.size} Home Assistant device(s) (${latency}ms)."
                                if (showTts) {
                                    ttsManager.speak("Home Assistant connected. Found ${entities.size} devices.")
                                }
                            },
                            onFailure = { err ->
                                _smartHomeState.value = _smartHomeState.value.copy(
                                    activePluginConfig = config.copy(
                                        connectionState = PluginConnectionState.CONNECTED,
                                        latencyMs = latency,
                                        lastSyncTimestamp = System.currentTimeMillis(),
                                        errorMessage = err.localizedMessage
                                    )
                                )
                            }
                        )
                    } else {
                        _isTestingPlugin.value = false
                        _smartHomeState.value = _smartHomeState.value.copy(
                            activePluginConfig = config.copy(
                                connectionState = PluginConnectionState.CONNECTED,
                                latencyMs = latency,
                                lastSyncTimestamp = System.currentTimeMillis(),
                                errorMessage = null
                            )
                        )
                        _smartHomeActionMessage.value = "Webhook bridge online (${latency}ms)."
                    }
                },
                onFailure = { error ->
                    _isTestingPlugin.value = false
                    val plainErr = error.localizedMessage ?: "Could not reach Home Assistant. Check URL, token, and Wi-Fi."
                    _smartHomeState.value = _smartHomeState.value.copy(
                        activePluginConfig = config.copy(
                            connectionState = PluginConnectionState.OFFLINE,
                            errorMessage = plainErr
                        )
                    )
                    _smartHomeActionMessage.value = plainErr
                    if (showTts) {
                        ttsManager.speak(plainErr)
                    }
                }
            )
        }
    }

    // --- UNIFIED DEVICE, LIGHT, COLOR, COLOR TEMP & SCENE CONTROLS ---
    private fun updateEntityLocal(entityId: String, transform: (SmartDeviceEntity) -> SmartDeviceEntity): SmartDeviceEntity? {
        val current = _smartHomeEntities.value
        val idx = current.indexOfFirst { it.id == entityId }
        if (idx < 0) return null
        val updated = transform(current[idx])
        val mutable = current.toMutableList()
        mutable[idx] = updated
        _smartHomeEntities.value = mutable
        googleHomeEntitiesCache = mutable.filter { it.provider == SmartHomeProvider.GOOGLE_HOME }
        homeAssistantEntitiesCache = mutable.filter { it.provider == SmartHomeProvider.HOME_ASSISTANT }
        return updated
    }

    fun toggleSmartDevice(entityId: String, speakConfirmation: Boolean = true) {
        val existing = _smartHomeEntities.value.firstOrNull { it.id == entityId } ?: return
        val wasOn = existing.state.equals("on", ignoreCase = true) ||
            existing.state.equals("playing", ignoreCase = true)
        val turnOn = !wasOn
        val optimisticState = if (turnOn) "on" else "off"
        updateEntityLocal(entityId) { it.copy(state = optimisticState) }

        val service = if (turnOn) "turn_on" else "turn_off"
        val summary = "${existing.name} turned $optimisticState"
        when (existing.provider) {
            SmartHomeProvider.GOOGLE_HOME -> dispatchGoogleCommand(
                deviceName = existing.id,
                command = "sdm.devices.commands.OnOff.${if (turnOn) "TurnOn" else "TurnOff"}",
                actionSummary = summary,
                speakConfirmation = speakConfirmation
            )
            else -> dispatchServiceAndRefresh(
                domain = existing.domain,
                service = service,
                entityId = existing.id,
                actionSummary = summary,
                speakConfirmation = speakConfirmation
            )
        }
    }

    fun setLightBrightness(entityId: String, brightnessPercent: Int, speakConfirmation: Boolean = false) {
        val clamped = brightnessPercent.coerceIn(1, 100)
        val existing = _smartHomeEntities.value.firstOrNull { it.id == entityId } ?: return
        updateEntityLocal(entityId) { it.copy(state = "on", brightnessPercent = clamped) }

        val summary = "${existing.name} brightness set to $clamped%"
        if (existing.provider == SmartHomeProvider.GOOGLE_HOME) {
            dispatchGoogleCommand(
                deviceName = entityId,
                command = "sdm.devices.commands.BrightnessAbsolute",
                params = mapOf("brightness" to clamped),
                actionSummary = summary,
                speakConfirmation = speakConfirmation
            )
        } else {
            dispatchServiceAndRefresh(
                domain = "light",
                service = "turn_on",
                entityId = entityId,
                parameters = mapOf("brightness_pct" to clamped),
                actionSummary = summary,
                speakConfirmation = speakConfirmation
            )
        }
    }

    fun setLightColor(entityId: String, hue: Float, saturationPct: Float = 100f) {
        val clampedHue = hue.coerceIn(0f, 360f)
        val clampedSat = saturationPct.coerceIn(0f, 100f)
        val existing = _smartHomeEntities.value.firstOrNull { it.id == entityId } ?: return
        updateEntityLocal(entityId) {
            it.copy(state = "on", colorHue = clampedHue, colorSaturation = clampedSat)
        }

        if (existing.provider == SmartHomeProvider.GOOGLE_HOME) {
            val rgbInt = GoogleHomeService.hsvToRgbInt(clampedHue, clampedSat)
            dispatchGoogleCommand(
                deviceName = entityId,
                command = "sdm.devices.commands.ColorAbsolute",
                params = mapOf("color" to mapOf("spectrumRGB" to rgbInt)),
                actionSummary = "Updated ${existing.name} color",
                speakConfirmation = false
            )
        } else {
            dispatchServiceAndRefresh(
                domain = "light",
                service = "turn_on",
                entityId = entityId,
                parameters = mapOf("hs_color" to listOf(clampedHue, clampedSat)),
                actionSummary = "Updated ${existing.name} color",
                speakConfirmation = false
            )
        }
    }

    fun setLightColorTemp(entityId: String, kelvin: Int) {
        val existing = _smartHomeEntities.value.firstOrNull { it.id == entityId } ?: return
        val clamped = kelvin.coerceIn(existing.minColorTempKelvin, existing.maxColorTempKelvin)
        updateEntityLocal(entityId) { it.copy(state = "on", colorTempKelvin = clamped) }

        if (existing.provider == SmartHomeProvider.GOOGLE_HOME) {
            dispatchGoogleCommand(
                deviceName = entityId,
                command = "sdm.devices.commands.ColorAbsolute",
                params = mapOf("color" to mapOf("temperatureK" to clamped)),
                actionSummary = "${existing.name} set to ${clamped}K",
                speakConfirmation = false
            )
        } else {
            dispatchServiceAndRefresh(
                domain = "light",
                service = "turn_on",
                entityId = entityId,
                parameters = mapOf("kelvin" to clamped),
                actionSummary = "${existing.name} set to ${clamped}K",
                speakConfirmation = false
            )
        }
    }

    fun setAllLights(turnOn: Boolean, speakConfirmation: Boolean = true) {
        val lights = _smartHomeEntities.value.filter { it.domain == "light" }
        if (lights.isEmpty()) {
            val msg = "No smart lights are connected yet. Connect Google Home or Home Assistant first."
            _smartHomeActionMessage.value = msg
            if (speakConfirmation) ttsManager.speak(msg)
            return
        }
        val stateWord = if (turnOn) "on" else "off"
        lights.forEach { light ->
            updateEntityLocal(light.id) { it.copy(state = stateWord) }
            if (light.provider == SmartHomeProvider.GOOGLE_HOME) {
                dispatchGoogleCommand(
                    deviceName = light.id,
                    command = "sdm.devices.commands.OnOff.${if (turnOn) "TurnOn" else "TurnOff"}",
                    actionSummary = "All lights turned $stateWord",
                    speakConfirmation = false
                )
            } else {
                dispatchServiceAndRefresh(
                    domain = "light",
                    service = if (turnOn) "turn_on" else "turn_off",
                    entityId = light.id,
                    actionSummary = "All lights turned $stateWord",
                    speakConfirmation = false
                )
            }
        }
        val msg = "Turned $stateWord all ${lights.size} lights."
        _smartHomeActionMessage.value = msg
        if (speakConfirmation) ttsManager.speak(msg)
    }

    fun applyLightScene(scene: LightScene, speakConfirmation: Boolean = true) {
        val lights = _smartHomeEntities.value.filter { it.domain == "light" }
        if (lights.isEmpty()) {
            val msg = "No smart lights connected yet to apply ${scene.label} scene."
            _smartHomeActionMessage.value = msg
            if (speakConfirmation) ttsManager.speak(msg)
            return
        }
        lights.forEach { light ->
            updateEntityLocal(light.id) {
                it.copy(
                    state = "on",
                    brightnessPercent = scene.brightnessPct,
                    colorTempKelvin = if (it.supportsColorTemp) scene.colorTempKelvin else it.colorTempKelvin,
                    colorHue = if (it.supportsColor) scene.colorHue else it.colorHue,
                    colorSaturation = if (it.supportsColor) scene.colorSat else it.colorSaturation
                )
            }
            if (light.provider == SmartHomeProvider.GOOGLE_HOME) {
                dispatchGoogleCommand(
                    deviceName = light.id,
                    command = "sdm.devices.commands.BrightnessAbsolute",
                    params = mapOf("brightness" to scene.brightnessPct),
                    actionSummary = "${scene.label} lighting scene active",
                    speakConfirmation = false
                )
                if (light.supportsColorTemp || light.supportsColor) {
                    dispatchGoogleCommand(
                        deviceName = light.id,
                        command = "sdm.devices.commands.ColorAbsolute",
                        params = mapOf("color" to mapOf("temperatureK" to scene.colorTempKelvin)),
                        actionSummary = "${scene.label} lighting scene active",
                        speakConfirmation = false
                    )
                }
            } else {
                val params = mutableMapOf<String, Any>("brightness_pct" to scene.brightnessPct)
                if (light.supportsColorTemp) {
                    params["kelvin"] = scene.colorTempKelvin
                } else if (light.supportsColor) {
                    params["hs_color"] = listOf(scene.colorHue, scene.colorSat)
                }
                dispatchServiceAndRefresh(
                    domain = "light",
                    service = "turn_on",
                    entityId = light.id,
                    parameters = params,
                    actionSummary = "${scene.label} lighting scene active",
                    speakConfirmation = false
                )
            }
        }
        val msg = "${scene.label} scene applied (${scene.subtitle}) across ${lights.size} light(s)."
        _smartHomeActionMessage.value = msg
        if (speakConfirmation) ttsManager.speak("${scene.label} scene engaged.")
    }

    fun sendMediaPlayerAction(entityId: String, service: String, parameters: Map<String, Any> = emptyMap(), label: String) {
        dispatchServiceAndRefresh(
            domain = "media_player",
            service = service,
            entityId = entityId,
            parameters = parameters,
            actionSummary = label,
            speakConfirmation = true
        )
    }

    private fun dispatchGoogleCommand(
        deviceName: String,
        command: String,
        params: Map<String, Any> = emptyMap(),
        actionSummary: String,
        speakConfirmation: Boolean
    ) {
        val token = _googleHomeState.value.accessToken
        viewModelScope.launch {
            googleHomeService.executeSdmCommand(token, deviceName, command, params).fold(
                onSuccess = {
                    _smartHomeActionMessage.value = actionSummary
                    if (speakConfirmation) ttsManager.speak(actionSummary)
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: "Google Home command failed. Check your connection and try again."
                    _smartHomeActionMessage.value = errMsg
                    _googleHomeState.value = _googleHomeState.value.copy(errorMessage = errMsg)
                    if (speakConfirmation) ttsManager.speak(errMsg)
                }
            )
        }
    }

    private fun dispatchServiceAndRefresh(
        domain: String,
        service: String,
        entityId: String,
        parameters: Map<String, Any> = emptyMap(),
        actionSummary: String,
        speakConfirmation: Boolean
    ) {
        val config = _smartHomeState.value.activePluginConfig
        viewModelScope.launch {
            val result = smartHomePluginService.dispatchServiceCall(
                pluginType = config.type,
                baseUrl = config.baseUrl,
                token = config.token,
                webhookUrl = config.webhookUrl,
                domain = domain,
                service = service,
                entityId = entityId,
                parameters = parameters
            )
            result.fold(
                onSuccess = {
                    _smartHomeActionMessage.value = actionSummary
                    if (speakConfirmation) {
                        ttsManager.speak(actionSummary)
                    }
                    if (config.type == SmartHomePluginType.HOME_ASSISTANT && config.token.isNotBlank()) {
                        delay(450)
                        smartHomePluginService.fetchHomeAssistantEntities(config.baseUrl, config.token)
                            .onSuccess { updated ->
                                homeAssistantEntitiesCache = updated
                                rebuildMergedEntities()
                            }
                    }
                },
                onFailure = { err ->
                    val errText = err.localizedMessage ?: "Smart home command failed. Check your connection and try again."
                    _smartHomeActionMessage.value = errText
                    if (speakConfirmation) {
                        ttsManager.speak(errText)
                    }
                }
            )
        }
    }

    // ---------------------------------------------------------------------------------------------
    // NATURAL VOICE COMMANDS (LIGHTS, BRIGHTNESS %, TV MUTE/VOLUME, PERSONA SWITCHING)
    // ---------------------------------------------------------------------------------------------
    private fun checkAndExecuteVoiceCommand(input: String): Boolean {
        val text = input.lowercase(Locale.US).trim()

        // 1. Live Voice Persona Switching
        when {
            text.contains("switch to ultron") || text.contains("ultron voice") || text == "ultron" -> {
                setPersona(JarvisPersona.ULTRON)
                return true
            }
            text.contains("switch to friday") || text.contains("friday voice") || text == "friday" -> {
                setPersona(JarvisPersona.FRIDAY)
                return true
            }
            text.contains("switch to jarvis") || text.contains("jarvis voice") || text.contains("british voice") -> {
                setPersona(JarvisPersona.JARVIS)
                return true
            }
            text.contains("call phone for permit") || text.contains("security call") || text.contains("call my phone") -> {
                callPhoneForPermit("VOICE AUTHORIZATION PROTOCOL")
                return true
            }
            text.contains("flashlight on") || text.contains("turn on flashlight") || text.contains("torch on") -> {
                if (!deviceTelemetry.value.isFlashlightOn) toggleFlashlight() else ttsManager.speak("Flashlight is already on.")
                return true
            }
            text.contains("flashlight off") || text.contains("turn off flashlight") || text.contains("torch off") -> {
                if (deviceTelemetry.value.isFlashlightOn) toggleFlashlight() else ttsManager.speak("Flashlight is already off.")
                return true
            }
        }

        // 2. Scenes ("Movie scene", "Night scene", "Bright scene")
        when {
            text.contains("movie scene") || text.contains("movie mode") -> {
                applyLightScene(LightScene.MOVIE)
                return true
            }
            text.contains("night scene") || text.contains("night mode") -> {
                applyLightScene(LightScene.NIGHT)
                return true
            }
            text.contains("bright scene") || text.contains("bright mode") -> {
                applyLightScene(LightScene.BRIGHT)
                return true
            }
        }

        // 3. TV Mute & Volume Commands (Android TV Remote first, then HA TV entity, then phone volume)
        val isMuteTv = text.contains("mute") && (text.contains("tv") || text.contains("television"))
        val isVolUp = text.contains("volume up") || text.contains("turn up tv") || text.contains("raise volume")
        val isVolDown = text.contains("volume down") || text.contains("turn down tv") || text.contains("lower volume")

        if (isMuteTv || isVolUp || isVolDown) {
            val tvConnected = tvRemoteState.value.status == TvConnectionStatus.CONNECTED
            val haTv = _smartHomeEntities.value.firstOrNull { it.domain == "media_player" }
            if (tvConnected) {
                val (key, label) = when {
                    isMuteTv -> AndroidTvRemoteService.KEYCODE_VOLUME_MUTE to "Mute"
                    isVolUp -> AndroidTvRemoteService.KEYCODE_VOLUME_UP to "Volume Up"
                    else -> AndroidTvRemoteService.KEYCODE_VOLUME_DOWN to "Volume Down"
                }
                sendTvKey(key, label)
                val msg = "Sent $label to ${tvRemoteState.value.activeTv?.name ?: "TV"}."
                _messages.value = _messages.value + ChatMessage(sender = MessageSender.JARVIS, text = msg, telemetryTag = "TV REMOTE")
                ttsManager.speak(msg)
                return true
            } else if (haTv != null) {
                when {
                    isMuteTv -> sendMediaPlayerAction(
                        haTv.id,
                        "volume_mute",
                        mapOf("is_volume_muted" to !haTv.isMuted),
                        "${haTv.name} ${if (!haTv.isMuted) "muted" else "unmuted"}"
                    )
                    isVolUp -> sendMediaPlayerAction(haTv.id, "volume_up", label = "${haTv.name} volume up")
                    else -> sendMediaPlayerAction(haTv.id, "volume_down", label = "${haTv.name} volume down")
                }
                return true
            } else if (isMuteTv) {
                val msg = "No TV is connected yet. Open Smart Home and tap Connect TV on Wi-Fi."
                _messages.value = _messages.value + ChatMessage(sender = MessageSender.SYSTEM, text = msg, telemetryTag = "TV REMOTE")
                ttsManager.speak(msg)
                return true
            } else {
                val cur = deviceTelemetry.value.volumePercent
                val next = if (isVolUp) (cur + 15).coerceAtMost(100) else (cur - 15).coerceAtLeast(0)
                adjustVolume(next)
                val msg = "Adjusted device volume to $next%."
                _messages.value = _messages.value + ChatMessage(sender = MessageSender.JARVIS, text = msg, telemetryTag = "AUDIO")
                ttsManager.speak(msg)
                return true
            }
        }

        // 4. All Lights On / Off
        if (text.contains("turn off all lights") || text.contains("all lights off")) {
            setAllLights(turnOn = false)
            return true
        }
        if (text.contains("turn on all lights") || text.contains("all lights on")) {
            setAllLights(turnOn = true)
            return true
        }

        // 5. Dim / Brightness percentage command: e.g., "Dim the living room to 30 percent"
        val dimMatch = Regex("""(\d{1,3})\s*(?:%|percent)""").find(text)
        val isBrightnessCmd = (text.contains("dim") || text.contains("bright") || text.contains("set")) && dimMatch != null
        val isTurnOn = text.contains("turn on") || text.contains("switch on") || text.contains("power on")
        val isTurnOff = text.contains("turn off") || text.contains("switch off") || text.contains("power off")
        val isToggle = text.contains("toggle")

        if (!isBrightnessCmd && !isTurnOn && !isTurnOff && !isToggle) {
            return false
        }

        val entities = _smartHomeEntities.value
        if (entities.isEmpty()) {
            val notice = "No smart home devices are synced yet. Open Smart Home to connect Google Home, your TV, or Home Assistant."
            _messages.value = _messages.value + ChatMessage(
                sender = MessageSender.SYSTEM,
                text = notice,
                telemetryTag = "SMART HOME"
            )
            ttsManager.speak(notice)
            return true
        }

        // Match by entity name or room keywords (e.g., "bedroom", "living room")
        val ignoredStopWords = setOf("turn", "the", "light", "lights", "switch", "with", "dim", "set", "percent", "all")
        val queryWords = text.split(Regex("\\s+")).filter { it.length >= 3 && it !in ignoredStopWords }
        val matchedByName = entities.filter { entity ->
            val searchable = "${entity.name} ${entity.room}".lowercase(Locale.US)
            searchable.contains(text) || queryWords.any { w -> searchable.contains(w) }
        }

        if (isBrightnessCmd && dimMatch != null) {
            val pct = dimMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 100) ?: 50
            val lightTargets = matchedByName.filter { it.domain == "light" }
                .ifEmpty { matchedByName }
                .ifEmpty { entities.filter { it.domain == "light" } }
            if (lightTargets.isEmpty()) {
                val msg = "No dimmable lights matched '$input'."
                _messages.value = _messages.value + ChatMessage(sender = MessageSender.SYSTEM, text = msg, telemetryTag = "LIGHTS")
                ttsManager.speak(msg)
                return true
            }
            lightTargets.forEach { setLightBrightness(it.id, pct, speakConfirmation = false) }
            val names = lightTargets.joinToString(", ") { it.name }
            val msg = "Set $names to $pct% brightness."
            _messages.value = _messages.value + ChatMessage(sender = MessageSender.JARVIS, text = msg, telemetryTag = "LIGHTS")
            ttsManager.speak(msg)
            return true
        }

        val targets: List<SmartDeviceEntity> = when {
            matchedByName.isNotEmpty() -> matchedByName
            text.contains("lights") || text.contains("light") -> entities.filter { it.domain == "light" }
            text.contains("tv") || text.contains("television") -> entities.filter { it.domain == "media_player" }
            text.contains("switches") || text.contains("switch") -> entities.filter { it.domain == "switch" }
            else -> emptyList()
        }

        if (targets.isEmpty()) {
            return false
        }

        targets.forEach { entity ->
            val nextTurnOn = when {
                isTurnOn -> true
                isTurnOff -> false
                else -> !entity.state.equals("on", true)
            }
            val currentOn = entity.state.equals("on", true)
            if (currentOn != nextTurnOn || isToggle) {
                toggleSmartDevice(entity.id, speakConfirmation = targets.size == 1)
            } else {
                // Already in desired state, still dispatch explicitly
                if (entity.provider == SmartHomeProvider.GOOGLE_HOME) {
                    dispatchGoogleCommand(
                        entity.id,
                        "sdm.devices.commands.OnOff.${if (nextTurnOn) "TurnOn" else "TurnOff"}",
                        actionSummary = "${entity.name} turned ${if (nextTurnOn) "on" else "off"}",
                        speakConfirmation = targets.size == 1
                    )
                } else {
                    dispatchServiceAndRefresh(
                        entity.domain,
                        if (nextTurnOn) "turn_on" else "turn_off",
                        entity.id,
                        actionSummary = "${entity.name} turned ${if (nextTurnOn) "on" else "off"}",
                        speakConfirmation = targets.size == 1
                    )
                }
            }
        }

        val summaryNames = targets.joinToString(", ") { it.name }
        val actionWord = when {
            isTurnOn -> "Turned on"
            isTurnOff -> "Turned off"
            else -> "Toggled"
        }
        val fullMsg = "$actionWord: $summaryNames."
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.JARVIS,
            text = fullMsg,
            telemetryTag = "SMART HOME"
        )
        if (targets.size > 1) {
            ttsManager.speak(fullMsg)
        }
        return true
    }

    // ---------------------------------------------------------------------------------------------
    // BUILT-IN CLI TERMINAL COMMAND PROCESSOR
    // ---------------------------------------------------------------------------------------------
    fun executeTerminalCommand(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts.first().lowercase(Locale.US)
        val args = parts.drop(1)

        if (cmd == "clear") {
            _terminalHistory.value = listOf(
                TerminalEntry(output = "Terminal buffer cleared. Active voice: ${_persona.value.shortLabel}.")
            )
            return
        }

        val (outputText, isErr) = when (cmd) {
            "help", "?" -> {
                """
                AVAILABLE COMMANDS:
                  help                 Show this command reference
                  weather              Display live GPS weather telemetry
                  time                 Show current local system time & date
                  devices              List Google Home, Android TV & Home Assistant devices
                  lights [on|off|scene] List all lights & flashlight, or control them
                  voice [name]         Show or switch voice (jarvis | friday | ultron)
                  status               Show system, API key, & persona summary
                  clear                Clear terminal output
                """.trimIndent() to false
            }

            "time", "date" -> {
                val now = Date()
                val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault())
                val tz = TimeZone.getDefault()
                """
                LOCAL SYSTEM CLOCK:
                  Time     : ${dateFmt.format(now)}
                  Timezone : ${tz.id} (${tz.displayName})
                  Epoch ms : ${now.time}
                """.trimIndent() to false
            }

            "weather" -> {
                val live = _liveWeather.value
                val mode = _weatherUnitMode.value
                when {
                    !_hasLocationPermission.value -> {
                        "Location permission is off. Open WEATHER tab and grant location permission for live GPS weather." to true
                    }
                    live == null -> {
                        refreshLiveWeather(silent = true)
                        "Querying GPS coordinates and meteorological satellites... Run 'weather' again in a moment." to false
                    }
                    else -> {
                        val temp = WeatherUnitFormatter.formatTemp(live.tempCelsius, mode)
                        val feels = WeatherUnitFormatter.formatTemp(live.feelsLikeCelsius, mode)
                        val wind = WeatherUnitFormatter.formatWind(live.windKmh, mode)
                        val updated = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(live.lastUpdatedMillis))
                        """
                        LIVE GPS WEATHER (${live.name}):
                          Coordinates : ${live.coordinates}
                          Condition   : ${live.condition}
                          Temperature : $temp (Feels like $feels)
                          Wind        : $wind ${live.windDirection}
                          Humidity    : ${live.humidityPercent}% | Pressure: ${live.pressureHpa} hPa
                          Units       : ${WeatherUnitFormatter.unitSummary(mode)}
                          Updated     : $updated
                        """.trimIndent() to false
                    }
                }
            }

            "devices" -> {
                val gHome = _googleHomeState.value
                val tvState = tvRemoteState.value
                val haCfg = _smartHomeState.value.activePluginConfig
                val entities = _smartHomeEntities.value
                val header = buildString {
                    appendLine("SMART HOME BRIDGES:")
                    appendLine("  Google Home    : ${gHome.status.label} (${gHome.accountEmail ?: "not signed in"})")
                    appendLine("  Android TV     : ${tvState.status.label} (${tvState.activeTv?.name ?: "none"} ${tvState.activeTv?.host.orEmpty()})")
                    append("  Home Assistant : ${haCfg.connectionState.label}")
                }
                if (entities.isEmpty() && tvState.activeTv == null) {
                    "$header\n\nNo smart home devices loaded yet. Open SMART HOME tab to Connect with Google, Connect TV, or configure Home Assistant." to false
                } else {
                    val lines = entities.joinToString("\n") { entity ->
                        val tag = when (entity.domain) {
                            "light" -> "LIGHT"
                            "switch" -> "SWITCH"
                            "media_player" -> "TV/MEDIA"
                            else -> entity.domain.uppercase(Locale.US)
                        }
                        "  [$tag | ${entity.provider.label}] ${entity.name} -> ${entity.state.uppercase(Locale.US)}"
                    }
                    "$header\n\nDEVICES (${entities.size}):\n$lines" to false
                }
            }

            "lights" -> {
                val lights = _smartHomeEntities.value.filter { it.domain == "light" }
                val sub = args.firstOrNull()?.lowercase(Locale.US)
                when (sub) {
                    "on" -> {
                        setAllLights(turnOn = true)
                        "Commanded all ${lights.size} light(s) ON." to false
                    }
                    "off" -> {
                        setAllLights(turnOn = false)
                        "Commanded all ${lights.size} light(s) OFF." to false
                    }
                    "movie" -> {
                        applyLightScene(LightScene.MOVIE)
                        "Applied Movie scene (${LightScene.MOVIE.subtitle}) to ${lights.size} light(s)." to false
                    }
                    "night" -> {
                        applyLightScene(LightScene.NIGHT)
                        "Applied Night scene (${LightScene.NIGHT.subtitle}) to ${lights.size} light(s)." to false
                    }
                    "bright" -> {
                        applyLightScene(LightScene.BRIGHT)
                        "Applied Bright scene (${LightScene.BRIGHT.subtitle}) to ${lights.size} light(s)." to false
                    }
                    "flashlight", "torch" -> {
                        val onNow = deviceManager.toggleFlashlight()
                        "Phone Flashlight is now ${if (onNow) "ON" else "OFF"}." to false
                    }
                    else -> {
                        val torchStatus = if (deviceTelemetry.value.isFlashlightOn) "ON" else "OFF"
                        if (lights.isEmpty()) {
                            """
                            LIGHTS CONTROL:
                              Phone Flashlight : $torchStatus
                              Smart Lights     : None loaded yet (Connect Google Home or Home Assistant)
                              Tip              : Run 'lights flashlight' or 'lights on|off|movie|night|bright'
                            """.trimIndent() to false
                        } else {
                            val listStr = lights.joinToString("\n") { l ->
                                val bright = l.brightnessPercent?.let { " • $it%" }.orEmpty()
                                val temp = l.colorTempKelvin?.let { " • ${it}K" }.orEmpty()
                                val hue = l.colorHue?.let { " • Hue ${it.toInt()}°" }.orEmpty()
                                "  [${l.state.uppercase(Locale.US)}] ${l.name} (${l.room})$bright$temp$hue"
                            }
                            """
                            LIGHTS (${lights.size}) • PHONE FLASHLIGHT: $torchStatus
                            $listStr
                            Commands: lights on | lights off | lights movie | lights night | lights bright | lights flashlight
                            """.trimIndent() to false
                        }
                    }
                }
            }

            "voice" -> {
                if (args.isEmpty()) {
                    val cur = _persona.value
                    """
                    ACTIVE VOICE PERSONA: ${cur.title} (${cur.subtitle})
                    Pitch: ${String.format(Locale.US, "%.2f", _voicePitch.value)}x | Speed: ${String.format(Locale.US, "%.2f", _voiceRate.value)}x
                    Available voices: jarvis, friday, ultron
                    Usage: voice <jarvis|friday|ultron>
                    """.trimIndent() to false
                } else {
                    val requested = JarvisPersona.fromNameOrNull(args.first())
                    if (requested == null) {
                        "Unknown voice '${args.first()}'. Valid options: jarvis, friday, ultron" to true
                    } else {
                        setPersona(requested, speakConfirmation = true)
                        "Switched voice & AI persona to ${requested.title} (${requested.subtitle}) — Pitch ${requested.defaultPitch}x, Speed ${requested.defaultRate}x." to false
                    }
                }
            }

            "status" -> {
                """
                J.A.R.V.I.S. MARK LXXXV STATUS:
                  Voice Persona : ${_persona.value.title} (${_persona.value.subtitle})
                  Gemini Key    : ${if (_userApiKey.value.isNotBlank()) "ENCRYPTED & CONFIGURED" else "NOT SET (will prompt on AI use)"}
                  AI Model      : ${_selectedModel.value}
                  Location GPS  : ${if (_hasLocationPermission.value) "GRANTED" else "PERMISSION NEEDED"}
                  Google Home   : ${_googleHomeState.value.status.label}
                  Android TV    : ${tvRemoteState.value.status.label}
                  Home Assistant: ${_smartHomeState.value.activePluginConfig.connectionState.label}
                """.trimIndent() to false
            }

            else -> {
                "Unknown command: '$cmd'. Type 'help' for available commands." to true
            }
        }

        _terminalHistory.value = _terminalHistory.value + TerminalEntry(
            command = trimmed,
            output = outputText,
            isError = isErr
        )
    }

    // ---------------------------------------------------------------------------------------------
    // SECURITY PERMIT PHONE CALLING & GITHUB OTA UPDATES
    // ---------------------------------------------------------------------------------------------
    fun setPermitPhoneNumber(number: String) {
        val trimmed = number.trim()
        preferences.permitPhoneNumber = trimmed
        _permitPhoneNumber.value = trimmed
    }

    fun callPhoneForPermit(reason: String = "LEVEL 7 PROTOCOL CLEARANCE") {
        val phone = _permitPhoneNumber.value.ifBlank { "+13105550199" }
        ttsManager.speak("Placing authorization call to your phone.")
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "SECURITY PERMIT CALL INITIATED: Dialing $phone for $reason.",
            telemetryTag = "CARRIER PERMIT UPLINK"
        )
        securityPermitManager.initiatePermitCall(phone, reason)
    }

    fun grantSecurityPermit() {
        securityPermitManager.grantPermit()
        ttsManager.speak("Security permit authorization accepted.")
        _messages.value = _messages.value + ChatMessage(
            sender = MessageSender.SYSTEM,
            text = "AUTHORIZATION CONFIRMED: Permit validated.",
            telemetryTag = "CLEARANCE CONFIRMED"
        )
    }

    fun dismissSecurityCall() {
        securityPermitManager.dismissSession()
    }

    fun setGithubRepo(repo: String) {
        val clean = repo.replace("https://github.com/", "").replace(".git", "").trim('/')
        preferences.githubRepo = clean
        _githubRepo.value = clean
    }

    fun checkForUpdates(manual: Boolean = true) {
        _isCheckingUpdate.value = true
        _updateError.value = null
        if (manual) {
            ttsManager.speak("Checking GitHub releases for firmware updates.")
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
                    val vocal = "Update available: version ${info.latestVersion}."
                    ttsManager.speak(vocal)
                    _messages.value = _messages.value + ChatMessage(
                        sender = MessageSender.SYSTEM,
                        text = "NEW FIRMWARE DETECTED: ${info.latestVersion} (Current: v$currentVersion)\n${info.releaseNotes.take(160)}",
                        telemetryTag = "OTA UPDATE"
                    )
                } else if (manual) {
                    ttsManager.speak("System is running the latest version.")
                }
            } catch (e: Exception) {
                _isCheckingUpdate.value = false
                _updateError.value = e.localizedMessage ?: "Failed to query GitHub API"
                if (manual) {
                    ttsManager.speak("Unable to reach update server.")
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        weatherRefreshJob?.cancel()
        ttsManager.shutdown()
        speechManager.stopListening()
        deviceManager.shutdown()
        androidTvRemoteService.disconnect()
    }
}
