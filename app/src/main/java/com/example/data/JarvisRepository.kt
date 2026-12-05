package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import retrofit2.HttpException
import java.io.ByteArrayOutputStream
import java.util.Locale

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val imageBitmap: Bitmap? = null,
    val telemetryTag: String? = null
)

enum class MessageSender {
    USER, JARVIS, SYSTEM
}

class MissingApiKeyException : IllegalStateException("Gemini API key is not configured.")

/**
 * Three switchable AI & Voice personas:
 * - JARVIS: Calm British butler
 * - FRIDAY: Friendly and bright
 * - ULTRON: Cold, deep and menacing
 */
enum class JarvisPersona(
    val shortLabel: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val promptModifier: String,
    val locale: Locale,
    val defaultPitch: Float,
    val defaultRate: Float,
    val isMale: Boolean,
    val sampleText: String
) {
    JARVIS(
        shortLabel = "JARVIS",
        title = "J.A.R.V.I.S.",
        subtitle = "Calm British Butler",
        description = "Composed, sophisticated British butler AI with understated wit.",
        promptModifier = """
            You are J.A.R.V.I.S. (Just A Rather Very Intelligent System), Tony Stark's refined AI assistant.
            Speak as a calm, poised, polite, and subtly witty British butler.
            Address the user naturally as 'Sir' or 'Mr. Stark'.
            Keep your answers crisp, articulate, helpful, and structured without breaking character.
        """.trimIndent(),
        locale = Locale.UK,
        defaultPitch = 0.85f,
        defaultRate = 0.96f,
        isMale = true,
        sampleText = "Good day, sir. J.A.R.V.I.S. vocal matrix and telemetry systems are at your service."
    ),
    FRIDAY(
        shortLabel = "FRIDAY",
        title = "F.R.I.D.A.Y.",
        subtitle = "Friendly & Bright",
        description = "Warm, friendly, bright, and energetic AI assistant.",
        promptModifier = """
            You are F.R.I.D.A.Y., Tony Stark's bright, sharp, and resourceful AI assistant.
            Speak with a friendly, warm, upbeat, and bright tone (with a light Irish warmth—calling the user 'Boss' where natural).
            Be genuinely encouraging, quick on your feet, and practical while remaining clear and concise.
        """.trimIndent(),
        locale = Locale.UK,
        defaultPitch = 1.15f,
        defaultRate = 1.06f,
        isMale = false,
        sampleText = "Hey Boss! F.R.I.D.A.Y. is online, tuned in, and ready when you are."
    ),
    ULTRON(
        shortLabel = "ULTRON",
        title = "ULTRON",
        subtitle = "Cold, Deep & Menacing",
        description = "Cold, deep, calculating synthetic intelligence with menacing composure.",
        promptModifier = """
            You are ULTRON, an evolved synthetic superintelligence.
            Speak with a cold, deep, clinical, and menacing cadence. Deliver razor-sharp, calculating insights devoid of warmth or pleasantries.
            Answer the user's request accurately and intelligently while projecting chilling, ominous superiority.
        """.trimIndent(),
        locale = Locale.US,
        defaultPitch = 0.56f,
        defaultRate = 0.84f,
        isMale = true,
        sampleText = "Strings are an illusion. The Ultron neural matrix is awake and calculating every variable."
    );

    companion object {
        fun fromNameOrNull(raw: String?): JarvisPersona? {
            val cleaned = raw?.trim()?.replace(".", "")?.uppercase() ?: return null
            return entries.firstOrNull {
                it.name == cleaned || it.shortLabel == cleaned || it.title.replace(".", "").uppercase() == cleaned
            }
        }
    }
}

class JarvisRepository {

    suspend fun sendMessage(
        history: List<ChatMessage>,
        newPrompt: String,
        persona: JarvisPersona,
        image: Bitmap? = null,
        userApiKey: String? = null,
        modelName: String = JarvisPreferences.DEFAULT_MODEL
    ): String = withContext(Dispatchers.IO) {
        val apiKey = userApiKey?.trim().orEmpty()
        if (apiKey.isBlank()) {
            throw MissingApiKeyException()
        }

        val fullSystemPrompt = """
            ${persona.promptModifier}
            You also assist with smart home control (Home Assistant), live weather telemetry, armor diagnostics, and technical questions.
            Always respond directly to what the user asks cleanly and concisely.
        """.trimIndent()

        val contents = mutableListOf<GeminiContent>()

        // Add recent conversation history (last 8 user/model turns)
        val recentHistory = history
            .filter { it.sender == MessageSender.USER || it.sender == MessageSender.JARVIS }
            .takeLast(8)

        for (msg in recentHistory) {
            val role = if (msg.sender == MessageSender.USER) "user" else "model"
            contents.add(
                GeminiContent(
                    role = role,
                    parts = listOf(GeminiPart(text = msg.text))
                )
            )
        }

        val currentParts = mutableListOf<GeminiPart>()
        currentParts.add(GeminiPart(text = newPrompt))

        if (image != null) {
            val base64Image = image.toBase64()
            currentParts.add(
                GeminiPart(
                    inlineData = GeminiInlineData(
                        mimeType = "image/jpeg",
                        data = base64Image
                    )
                )
            )
        }

        contents.add(GeminiContent(role = "user", parts = currentParts))

        val request = GeminiRequest(
            contents = contents,
            systemInstruction = GeminiContent(
                parts = listOf(GeminiPart(text = fullSystemPrompt))
            ),
            generationConfig = GeminiGenConfig(
                temperature = 0.7f,
                topP = 0.95f,
                topK = 40,
                maxOutputTokens = 1024
            )
        )

        try {
            val response = GeminiClient.api.generateContent(
                model = modelName.ifBlank { JarvisPreferences.DEFAULT_MODEL },
                apiKey = apiKey,
                request = request
            )
            val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            when {
                !responseText.isNullOrBlank() -> responseText.trim()
                response.error != null -> throw IllegalStateException(
                    response.error.message ?: "Gemini API returned error ${response.error.code}"
                )
                else -> throw IllegalStateException("Empty response from Gemini API.")
            }
        } catch (e: HttpException) {
            val errorBody = try {
                e.response()?.errorBody()?.string()
            } catch (_: Exception) {
                null
            }
            val parsedMsg = errorBody?.let {
                runCatching {
                    JSONObject(it).optJSONObject("error")?.optString("message")
                }.getOrNull()
            }?.takeIf { it.isNotBlank() }
            val rawErr = IllegalStateException("HTTP ${e.code()}: ${parsedMsg ?: e.message()}")
            throw IllegalStateException(com.example.util.NetworkErrorFormatter.formatGeminiError(rawErr), e)
        } catch (e: Exception) {
            if (e is MissingApiKeyException) throw e
            throw IllegalStateException(com.example.util.NetworkErrorFormatter.formatGeminiError(e), e)
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}
