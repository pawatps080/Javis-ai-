package com.example.util

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.JarvisPersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class TtsManager(private val context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var pendingSpeech: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _activePersona = MutableStateFlow(JarvisPersona.JARVIS)
    val activePersona: StateFlow<JarvisPersona> = _activePersona.asStateFlow()

    private var currentPitch = JarvisPersona.JARVIS.defaultPitch
    private var currentRate = JarvisPersona.JARVIS.defaultRate

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            applyPersonaInternal(_activePersona.value)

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

            pendingSpeech?.let { queued ->
                pendingSpeech = null
                speak(queued)
            }
        }
    }

    /**
     * Applies persona TTS settings (locale, voice gender preference, pitch, speed).
     */
    fun setPersona(
        persona: JarvisPersona,
        customPitch: Float? = null,
        customRate: Float? = null
    ) {
        _activePersona.value = persona
        currentPitch = (customPitch ?: persona.defaultPitch).coerceIn(0.4f, 1.8f)
        currentRate = (customRate ?: persona.defaultRate).coerceIn(0.5f, 1.8f)
        if (isInitialized) {
            applyPersonaInternal(persona)
        }
    }

    private fun applyPersonaInternal(persona: JarvisPersona) {
        val engine = tts ?: return
        try {
            val langResult = engine.setLanguage(persona.locale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }

            val voices: Set<Voice>? = try {
                engine.voices
            } catch (_: Exception) {
                null
            }
            if (!voices.isNullOrEmpty()) {
                val matchedVoice = findBestVoice(voices, persona)
                if (matchedVoice != null) {
                    try {
                        engine.voice = matchedVoice
                    } catch (_: Exception) {
                    }
                }
            }

            engine.setPitch(currentPitch)
            engine.setSpeechRate(currentRate)
        } catch (_: Exception) {
        }
    }

    private fun findBestVoice(voices: Set<Voice>, persona: JarvisPersona): Voice? {
        val targetLocale = persona.locale
        val targetLanguage = targetLocale.language.lowercase()

        val matchingLanguage = voices.filter { voice ->
            voice.locale.language.equals(targetLanguage, ignoreCase = true)
        }
        val matchingCountry = matchingLanguage.filter { voice ->
            voice.locale.country.equals(targetLocale.country, ignoreCase = true)
        }.ifEmpty { matchingLanguage }

        if (persona.isMale) {
            val maleVoice = matchingCountry.firstOrNull { voice ->
                val name = voice.name.lowercase()
                name.contains("male") || name.contains("#male") ||
                    name.contains("en-gb-x-rjs") || name.contains("en-gb-x-fis") ||
                    name.contains("en-gb-x-gbd") || name.contains("en-us-x-sfg") ||
                    name.contains("en-us-x-iol") || name.contains("en-us-x-iom")
            }
            if (maleVoice != null) return maleVoice
        } else {
            val femaleVoice = matchingCountry.firstOrNull { voice ->
                val name = voice.name.lowercase()
                name.contains("female") || name.contains("#female") ||
                    name.contains("en-gb-x-gba") || name.contains("en-gb-x-gbc") ||
                    name.contains("en-us-x-tpd") || name.contains("en-us-x-sfg#female")
            }
            if (femaleVoice != null) return femaleVoice
        }

        return matchingCountry.firstOrNull() ?: matchingLanguage.firstOrNull() ?: voices.firstOrNull()
    }

    fun speak(text: String) {
        if (_isMuted.value || text.isBlank()) return
        if (!isInitialized) {
            pendingSpeech = text
            return
        }
        stop()
        val cleanText = text
            .replace(Regex("[*#`_~>]"), "")
            .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")
            .take(650)

        val params = Bundle()
        params.putString(
            TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID,
            "JARVIS_RESPONSE_${System.currentTimeMillis()}"
        )
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, "JARVIS_UTTERANCE")
    }

    fun previewPersona(persona: JarvisPersona) {
        setPersona(persona, persona.defaultPitch, persona.defaultRate)
        if (_isMuted.value) {
            _isMuted.value = false
        }
        speak(persona.sampleText)
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun toggleMute() {
        if (!_isMuted.value) {
            stop()
            pendingSpeech = null
        }
        _isMuted.value = !_isMuted.value
    }

    fun updatePitchAndRate(pitch: Float, rate: Float) {
        currentPitch = pitch.coerceIn(0.4f, 1.8f)
        currentRate = rate.coerceIn(0.5f, 1.8f)
        if (isInitialized) {
            tts?.setPitch(currentPitch)
            tts?.setSpeechRate(currentRate)
        }
    }

    fun shutdown() {
        pendingSpeech = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
