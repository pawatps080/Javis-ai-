package com.example.util

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class JarvisVoiceProfile(
    val title: String,
    val subtitle: String,
    val locale: Locale,
    val defaultPitch: Float,
    val defaultRate: Float,
    val isMale: Boolean,
    val sampleText: String
) {
    JARVIS_BRITISH_MAN(
        title = "J.A.R.V.I.S. (Classic British Man)",
        subtitle = "Distinguished, calm Paul Bettany butler cadence with deep British resonance",
        locale = Locale.UK,
        defaultPitch = 0.82f,
        defaultRate = 0.98f,
        isMale = true,
        sampleText = "Good day, sir. J.A.R.V.I.S. Mark Eighty-Five audio synthesizer is fully operational."
    ),
    JARVIS_BARITONE(
        title = "J.A.R.V.I.S. (Deep Baritone Combat AI)",
        subtitle = "Deep robotic bass modulation for high-altitude tactical armor synthesis",
        locale = Locale.UK,
        defaultPitch = 0.68f,
        defaultRate = 0.92f,
        isMale = true,
        sampleText = "Combat silence disengaged. All perimeter sentries and repulsors armed, Mr. Stark."
    ),
    FRIDAY_IRISH(
        title = "F.R.I.D.A.Y. (Irish Intelligence)",
        subtitle = "Lively, witty, adaptive female Irish cadence with crisp telemetry feedback",
        locale = Locale.UK,
        defaultPitch = 1.15f,
        defaultRate = 1.05f,
        isMale = false,
        sampleText = "Boss, F.R.I.D.A.Y. is online. We have full satellite telemetry."
    ),
    EDITH_NEUTRAL(
        title = "E.D.I.T.H. (Tactical Matrix)",
        subtitle = "Even Dead I'm The Hero - precision tactical synthesis with clear tonal modulation",
        locale = Locale.US,
        defaultPitch = 1.00f,
        defaultRate = 1.00f,
        isMale = false,
        sampleText = "E.D.I.T.H. security protocol active. Orbital drone relays standing by."
    ),
    STARK_SYNTH_MAN(
        title = "Stark Synth Resonance (Deep Male)",
        subtitle = "Warm harmonic overtone with heavy low-end acoustic presence",
        locale = Locale.US,
        defaultPitch = 0.74f,
        defaultRate = 0.94f,
        isMale = true,
        sampleText = "Stark Industries main server uplink connected. Coffee is brewing in the workshop."
    )
}

class TtsManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _activeVoiceProfile = MutableStateFlow(JarvisVoiceProfile.JARVIS_BRITISH_MAN)
    val activeVoiceProfile: StateFlow<JarvisVoiceProfile> = _activeVoiceProfile.asStateFlow()

    private var currentPitch = 0.82f
    private var currentRate = 0.98f

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            applyVoiceProfileInternal(_activeVoiceProfile.value)

            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                }
            })
        }
    }

    /**
     * Applies voice profile settings, selecting real male engine voice when requested.
     */
    fun setVoiceProfile(
        profile: JarvisVoiceProfile,
        customPitch: Float? = null,
        customRate: Float? = null
    ) {
        _activeVoiceProfile.value = profile
        currentPitch = customPitch ?: profile.defaultPitch
        currentRate = customRate ?: profile.defaultRate
        if (isInitialized) {
            applyVoiceProfileInternal(profile)
        }
    }

    private fun applyVoiceProfileInternal(profile: JarvisVoiceProfile) {
        val engine = tts ?: return
        try {
            // Set locale
            val langResult = engine.setLanguage(profile.locale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }

            // Inspect available voices and select matching male/female engine voice
            val voices: Set<Voice>? = try { engine.voices } catch (_: Exception) { null }
            if (!voices.isNullOrEmpty()) {
                val matchedVoice = findBestVoice(voices, profile)
                if (matchedVoice != null) {
                    try {
                        engine.voice = matchedVoice
                    } catch (_: Exception) { }
                }
            }

            engine.setPitch(currentPitch)
            engine.setSpeechRate(currentRate)
        } catch (_: Exception) { }
    }

    private fun findBestVoice(voices: Set<Voice>, profile: JarvisVoiceProfile): Voice? {
        val targetLocale = profile.locale
        val targetLanguage = targetLocale.language.lowercase()

        val matchingLanguage = voices.filter { voice ->
            voice.locale.language.equals(targetLanguage, ignoreCase = true)
        }

        if (profile.isMale) {
            // Find male voice
            val maleVoice = matchingLanguage.firstOrNull { voice ->
                val name = voice.name.lowercase()
                name.contains("male") || name.contains("#male") ||
                        name.contains("en-gb-x-rjs") || name.contains("en-gb-x-fis") ||
                        name.contains("en-us-x-sfg") || name.contains("en-us-x-iol")
            }
            if (maleVoice != null) return maleVoice
        } else {
            // Find female voice
            val femaleVoice = matchingLanguage.firstOrNull { voice ->
                val name = voice.name.lowercase()
                name.contains("female") || name.contains("#female") ||
                        name.contains("en-gb-x-gba") || name.contains("en-us-x-tpd")
            }
            if (femaleVoice != null) return femaleVoice
        }

        return matchingLanguage.firstOrNull() ?: voices.firstOrNull()
    }

    fun speak(text: String) {
        if (_isMuted.value || !isInitialized) return
        stop()
        val cleanText = text
            .replace(Regex("[*#`_~>]"), "")
            .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")
            .take(650)

        val params = Bundle()
        params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "JARVIS_RESPONSE_${System.currentTimeMillis()}")
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, "JARVIS_UTTERANCE")
    }

    fun previewVoice(profile: JarvisVoiceProfile) {
        if (!isInitialized) return
        setVoiceProfile(profile)
        speak(profile.sampleText)
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun toggleMute() {
        if (!_isMuted.value) {
            stop()
        }
        _isMuted.value = !_isMuted.value
    }

    fun updatePitchAndRate(pitch: Float, rate: Float) {
        currentPitch = pitch
        currentRate = rate
        tts?.setPitch(pitch)
        tts?.setSpeechRate(rate)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
