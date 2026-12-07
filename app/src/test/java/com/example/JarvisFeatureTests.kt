package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.AndroidTvRemoteService
import com.example.data.GoogleHomeService
import com.example.data.JarvisPersona
import com.example.data.JarvisPreferences
import com.example.data.JarvisRepository
import com.example.data.LightScene
import com.example.data.MissingApiKeyException
import com.example.data.WeatherUnitFormatter
import com.example.data.WeatherUnitMode
import com.example.ui.JarvisViewModel
import com.example.util.NetworkErrorFormatter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class JarvisFeatureTests {

    @Test
    fun `three personas have distinct TTS settings and prompts`() {
        val personas = JarvisPersona.entries
        assertEquals(3, personas.size)
        assertEquals(JarvisPersona.JARVIS, JarvisPersona.fromNameOrNull("jarvis"))
        assertEquals(JarvisPersona.FRIDAY, JarvisPersona.fromNameOrNull("F.R.I.D.A.Y."))
        assertEquals(JarvisPersona.ULTRON, JarvisPersona.fromNameOrNull("ultron"))

        assertNotEquals(JarvisPersona.JARVIS.defaultPitch, JarvisPersona.FRIDAY.defaultPitch)
        assertNotEquals(JarvisPersona.FRIDAY.defaultPitch, JarvisPersona.ULTRON.defaultPitch)
        assertTrue(JarvisPersona.ULTRON.defaultPitch < JarvisPersona.JARVIS.defaultPitch)
        assertTrue(JarvisPersona.JARVIS.promptModifier.contains("British butler", ignoreCase = true))
        assertTrue(JarvisPersona.FRIDAY.promptModifier.contains("friendly", ignoreCase = true))
        assertTrue(JarvisPersona.ULTRON.promptModifier.contains("menacing", ignoreCase = true))
    }

    @Test
    fun `api key preferences save retrieve and delete cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val prefs = JarvisPreferences(context)
        prefs.deleteApiKey()
        assertFalse(prefs.hasApiKey())
        assertEquals("", prefs.customApiKey)

        prefs.customApiKey = "AIzaTestKey12345"
        assertTrue(prefs.hasApiKey())
        assertEquals("AIzaTestKey12345", prefs.customApiKey)

        prefs.deleteApiKey()
        assertFalse(prefs.hasApiKey())
        assertEquals("", prefs.customApiKey)
    }

    @Test(expected = MissingApiKeyException::class)
    fun `repository throws MissingApiKeyException when api key blank`() = runBlocking {
        val repo = JarvisRepository()
        repo.sendMessage(
            history = emptyList(),
            newPrompt = "Hello",
            persona = JarvisPersona.JARVIS,
            userApiKey = ""
        )
        Unit
    }

    @Test
    fun `weather unit formatter selects local units properly`() {
        assertTrue(WeatherUnitFormatter.usesImperial(WeatherUnitMode.AUTO, Locale.US))
        assertFalse(WeatherUnitFormatter.usesImperial(WeatherUnitMode.AUTO, Locale.UK))
        assertTrue(WeatherUnitFormatter.usesImperial(WeatherUnitMode.IMPERIAL, Locale.UK))
        assertFalse(WeatherUnitFormatter.usesImperial(WeatherUnitMode.METRIC, Locale.US))

        assertEquals("20.0°C", WeatherUnitFormatter.formatTemp(20f, WeatherUnitMode.METRIC))
        assertEquals("68.0°F", WeatherUnitFormatter.formatTemp(20f, WeatherUnitMode.IMPERIAL))
        assertTrue(WeatherUnitFormatter.formatWind(10f, WeatherUnitMode.IMPERIAL).endsWith("mph"))
        assertTrue(WeatherUnitFormatter.formatWind(10f, WeatherUnitMode.METRIC).endsWith("km/h"))
    }

    @Test
    fun `network error formatter returns plain explanations and next steps`() {
        val haRefused = NetworkErrorFormatter.formatHomeAssistantError(ConnectException("ECONNREFUSED"))
        assertTrue(haRefused.contains("Check", ignoreCase = true))

        val tvTimeout = NetworkErrorFormatter.formatTvError(SocketTimeoutException("timed out"), "192.168.1.40")
        assertTrue(tvTimeout.contains("Wi-Fi", ignoreCase = true))

        val googleDevErr = NetworkErrorFormatter.formatGoogleHomeError(IllegalStateException("10: DEVELOPER_ERROR"))
        assertTrue(googleDevErr.contains("SHA-1", ignoreCase = true))

        val weatherNet = NetworkErrorFormatter.formatWeatherError(UnknownHostException("offline"))
        assertTrue(weatherNet.contains("Refresh", ignoreCase = true))

        val geminiKey = NetworkErrorFormatter.formatGeminiError(IllegalStateException("401 Invalid API key"))
        assertTrue(geminiKey.contains("Settings", ignoreCase = true))
    }

    @Test
    fun `light scenes and color conversion helpers produce valid outputs`() {
        assertEquals(listOf("Movie", "Night", "Bright"), LightScene.entries.map { it.label })
        assertTrue(LightScene.NIGHT.brightnessPct < LightScene.MOVIE.brightnessPct)
        assertTrue(LightScene.MOVIE.brightnessPct < LightScene.BRIGHT.brightnessPct)
        assertEquals(250, GoogleHomeService.kelvinToMireds(4000))
        assertEquals(3, GoogleHomeService.hsvToRgbTriple(180f, 100f).size)
        assertTrue(AndroidTvRemoteService.POPULAR_TV_APPS.any { it.label == "YouTube" })
    }

    @Test
    fun `viewmodel terminal commands and voice commands execute locally without api key prompt`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = JarvisPreferences(app)
        prefs.deleteApiKey()

        val vm = JarvisViewModel(app)

        // Missing API key triggers dialog ONLY on open-ended AI prompt
        vm.sendUserMessage("Explain fusion reactors")
        assertTrue(vm.showApiKeyDialog.value)
        vm.dismissApiKeyDialog()
        assertFalse(vm.showApiKeyDialog.value)

        // Prompt voice commands are intercepted locally
        vm.sendUserMessage("Turn on the bedroom light")
        assertFalse(vm.showApiKeyDialog.value)
        assertTrue(vm.messages.value.last().text.contains("No smart home devices", ignoreCase = true))

        vm.sendUserMessage("Dim the living room to 30 percent")
        assertFalse(vm.showApiKeyDialog.value)

        vm.sendUserMessage("Turn off all lights")
        assertFalse(vm.showApiKeyDialog.value)
        assertTrue(vm.smartHomeActionMessage.value.orEmpty().contains("No smart lights", ignoreCase = true))

        vm.sendUserMessage("Mute the TV")
        assertFalse(vm.showApiKeyDialog.value)
        assertTrue(vm.messages.value.last().text.contains("Connect TV", ignoreCase = true))

        vm.sendUserMessage("Volume up")
        assertFalse(vm.showApiKeyDialog.value)

        // Terminal CLI commands including 'lights'
        vm.executeTerminalCommand("help")
        assertTrue(vm.terminalHistory.value.last().output.contains("lights"))
        assertTrue(vm.terminalHistory.value.last().output.contains("weather"))
        assertTrue(vm.terminalHistory.value.last().output.contains("voice"))

        vm.executeTerminalCommand("time")
        assertTrue(vm.terminalHistory.value.last().output.contains("LOCAL SYSTEM CLOCK"))

        vm.executeTerminalCommand("devices")
        assertTrue(vm.terminalHistory.value.last().output.contains("Google Home"))
        assertTrue(vm.terminalHistory.value.last().output.contains("Android TV"))

        vm.executeTerminalCommand("lights")
        assertTrue(vm.terminalHistory.value.last().output.contains("Phone Flashlight"))

        vm.executeTerminalCommand("lights movie")
        assertTrue(vm.terminalHistory.value.last().output.contains("Movie"))

        vm.executeTerminalCommand("voice friday")
        assertEquals(JarvisPersona.FRIDAY, vm.persona.value)

        vm.executeTerminalCommand("voice ultron")
        assertEquals(JarvisPersona.ULTRON, vm.persona.value)

        vm.executeTerminalCommand("voice jarvis")
        assertEquals(JarvisPersona.JARVIS, vm.persona.value)

        vm.executeTerminalCommand("clear")
        assertEquals(1, vm.terminalHistory.value.size)
    }

    @Test
    fun `device manager toggleFlashlight alternates state cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val deviceManager = com.example.util.DeviceManager(app)
        try {
            assertTrue(deviceManager.toggleFlashlight())
            assertTrue(deviceManager.deviceTelemetry.value.isFlashlightOn)
            assertFalse(deviceManager.toggleFlashlight())
            assertFalse(deviceManager.deviceTelemetry.value.isFlashlightOn)
        } finally {
            deviceManager.shutdown()
        }
    }
}
