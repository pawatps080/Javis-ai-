package com.example.util

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Formats connection & API failures into a short, plain-language explanation
 * paired with a clear next step for the user.
 */
object NetworkErrorFormatter {

    fun formatHomeAssistantError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            error is UnknownHostException || msg.contains("Unable to resolve host", ignoreCase = true) ->
                "Could not find that Home Assistant address. Check the URL spelling and make sure your phone is on the same Wi-Fi."
            error is ConnectException || msg.contains("Failed to connect", ignoreCase = true) || msg.contains("ECONNREFUSED", ignoreCase = true) ->
                "Home Assistant refused the connection. Check that Home Assistant is running and the port (usually :8123) is right."
            error is SocketTimeoutException || msg.contains("timeout", ignoreCase = true) ->
                "Home Assistant took too long to answer. Move closer to Wi-Fi or verify the server IP address."
            msg.contains("401") || msg.contains("Unauthorized", ignoreCase = true) ->
                "Home Assistant rejected your access token. Create a new Long-Lived Access Token in Home Assistant and paste it here."
            msg.contains("404") ->
                "Home Assistant endpoint not found. Use only the base URL (like http://192.168.1.50:8123) without extra paths."
            error is SSLException ->
                "Secure HTTPS connection failed. Try using http:// for local Wi-Fi or check your SSL certificate."
            else ->
                "${msg.ifBlank { "Home Assistant connection failed." }} Check your server URL, token, and Wi-Fi."
        }
    }

    fun formatGoogleHomeError(error: Throwable, hasProjectId: Boolean = true): String {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("10:") || msg.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                "Google Cloud setup doesn't match this app yet. Add the package name and SHA-1 fingerprint shown below in Google Cloud Console, then try again."
            msg.contains("12501") || msg.contains("canceled", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true) ->
                "Google sign-in was canceled. Tap Connect with Google whenever you're ready to link your account."
            msg.contains("7:") || msg.contains("NETWORK_ERROR", ignoreCase = true) || error is UnknownHostException ->
                "Couldn't reach Google servers. Check your internet connection and tap Connect with Google again."
            msg.contains("403") || msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Google denied device access. Enable the Smart Device Management / Home API in Google Cloud Console and add your email as a Test User."
            msg.contains("401") ->
                "Your Google session expired. Tap Connect with Google to sign in again."
            msg.contains("404") || !hasProjectId ->
                "Google signed in, but no Device Access Project ID was found. Paste your Device Access Project ID from console.nest.google.com, or check the setup guide below."
            else ->
                "${msg.ifBlank { "Google Home connection failed." }} Review the Google Cloud setup steps below and try again."
        }
    }

    fun formatTvError(error: Throwable, host: String? = null): String {
        val msg = error.message.orEmpty()
        val target = host?.let { " ($it)" }.orEmpty()
        return when {
            msg.contains("PIN", ignoreCase = true) || msg.contains("secret", ignoreCase = true) ->
                "That pairing code didn't match the TV. Double-check the 6 characters on your TV screen and try again."
            error is ConnectException || msg.contains("ECONNREFUSED", ignoreCase = true) ->
                "Your TV$target isn't accepting remote connections yet. Make sure the TV is turned on and Android TV Remote Service is enabled."
            error is SocketTimeoutException || msg.contains("timed out", ignoreCase = true) ->
                "The TV$target didn't respond in time. Confirm your phone and TV are on the same Wi-Fi network, then scan again."
            error is UnknownHostException ->
                "Couldn't locate that TV address. Enter your TV's IP address from TV Settings → Network."
            msg.contains("not paired", ignoreCase = true) ->
                "This phone isn't paired with the TV yet. Tap Pair & Connect and enter the 6-character code shown on TV."
            else ->
                "${msg.ifBlank { "TV connection failed." }} Make sure your phone and TV are on the same Wi-Fi and try again."
        }
    }

    fun formatWeatherError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            error is SecurityException || msg.contains("permission", ignoreCase = true) ->
                "Location access is off. Tap Grant Location Permission so we can load your local weather."
            msg.contains("GPS", ignoreCase = true) || msg.contains("location", ignoreCase = true) ->
                "Couldn't get your GPS location yet. Turn on Location in Android settings and tap Refresh."
            error is UnknownHostException || error is SocketTimeoutException || error is ConnectException ->
                "Weather servers couldn't be reached. Check your internet connection and tap Refresh."
            else ->
                "Weather update failed. Check your internet and location settings, then tap Refresh."
        }
    }

    fun formatGeminiError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("401") || msg.contains("403") || msg.contains("API key", ignoreCase = true) ->
                "Your Gemini API key was rejected. Open Settings to check or replace your key."
            msg.contains("429") || msg.contains("quota", ignoreCase = true) ->
                "Gemini rate limit reached. Wait a few seconds or switch models in Settings."
            error is UnknownHostException || error is SocketTimeoutException ->
                "Could not reach Gemini AI servers. Check your internet connection and send again."
            else ->
                "AI request failed: ${msg.ifBlank { "Unknown error" }}. Check your connection or API key in Settings."
        }
    }
}
