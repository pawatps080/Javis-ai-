package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.SmartDeviceEntity
import com.example.data.SmartHomePluginType
import com.example.data.TvConnectionStatus
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisGreen
import com.example.ui.theme.JarvisRed
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import java.util.Locale

private enum class OtherDevicesFilter(val label: String) {
    ALL("ALL"),
    SWITCHES("SWITCHES"),
    TV_MEDIA("TV & MEDIA")
}

@Composable
fun SmartHomeScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val smartHomeState by viewModel.smartHomeState.collectAsState()
    val smartHomeEntities by viewModel.smartHomeEntities.collectAsState()
    val googleHomeState by viewModel.googleHomeState.collectAsState()
    val tvRemoteState by viewModel.tvRemoteState.collectAsState()
    val deviceTelemetry by viewModel.deviceTelemetry.collectAsState()
    val isTestingPlugin by viewModel.isTestingPlugin.collectAsState()
    val actionMessage by viewModel.smartHomeActionMessage.collectAsState()
    val isListening by viewModel.isListening.collectAsState()

    val googleConsentSender by viewModel.googleConsentIntentSender.collectAsState()
    val matterCommissionSender by viewModel.matterCommissionIntentSender.collectAsState()

    val googleAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.handleGoogleAuthIntentResult(result.data, result.resultCode)
    }

    val matterLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.syncGoogleHomeDevices(showTts = true)
        }
    }

    LaunchedEffect(googleConsentSender) {
        val sender = googleConsentSender ?: return@LaunchedEffect
        viewModel.consumeGoogleConsentIntentSender()
        runCatching {
            googleAuthLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    LaunchedEffect(matterCommissionSender) {
        val sender = matterCommissionSender ?: return@LaunchedEffect
        viewModel.consumeMatterCommissionIntentSender()
        runCatching {
            matterLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.toggleVoiceListening()
    }

    fun triggerVoiceControl() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.toggleVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val lightEntities = remember(smartHomeEntities) {
        smartHomeEntities.filter { it.domain == "light" }
    }
    val nonLightEntities = remember(smartHomeEntities) {
        smartHomeEntities.filter { it.domain != "light" }
    }
    var otherFilter by remember { mutableStateOf(OtherDevicesFilter.ALL) }
    val filteredOtherEntities = remember(nonLightEntities, otherFilter) {
        when (otherFilter) {
            OtherDevicesFilter.ALL -> nonLightEntities
            OtherDevicesFilter.SWITCHES -> nonLightEntities.filter { it.domain == "switch" }
            OtherDevicesFilter.TV_MEDIA -> nonLightEntities.filter { it.domain == "media_player" }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .testTag("smart_home_screen")
    ) {
        val isWideScreen = maxWidth >= 840.dp
        val columns = when {
            maxWidth >= 1000.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }
        val chunkedLights = remember(lightEntities, columns) { lightEntities.chunked(columns) }
        val chunkedOthers = remember(filteredOtherEntities, columns) { filteredOtherEntities.chunked(columns) }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Header + Voice Command Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Smart Home",
                                tint = JarvisCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SMART HOME & TV",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontSize = 15.sp
                                )
                            )
                        }
                        val tvBadge = if (tvRemoteState.status == TvConnectionStatus.CONNECTED) "TV ON" else "TV OFF"
                        Text(
                            text = "${lightEntities.size} LIGHTS • ${nonLightEntities.size} OTHER • $tvBadge",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Button(
                        onClick = { triggerVoiceControl() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isListening) JarvisGoldLight else JarvisCyan,
                            contentColor = JarvisDarkBg
                        ),
                        shape = CutCornerShape(6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("smart_home_voice_btn")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicNone,
                            contentDescription = "Voice Command Smart Home",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isListening) "LISTENING" else "VOICE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Voice Tip Banner
            item {
                Text(
                    text = "VOICE: \"Turn on the bedroom light\" • \"Dim the living room to 30 percent\" • \"Mute the TV\" • \"Volume up\" • \"Turn off all lights\"",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisTextMuted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                )
            }

            // Live Action Feedback Banner
            if (!actionMessage.isNullOrBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisCyan.copy(alpha = 0.12f))
                            .border(1.dp, JarvisCyan.copy(alpha = 0.55f), CutCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = actionMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = JarvisCyanLight,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }

            // 2. Primary Bridges: Google Home + Android TV ("Connect TV")
            if (isWideScreen) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        GoogleHomeControlCard(
                            googleState = googleHomeState,
                            onConnectGoogle = { viewModel.connectWithGoogle() },
                            onProjectIdChange = { viewModel.setGoogleDeviceAccessProjectId(it) },
                            onSyncGoogleDevices = { viewModel.syncGoogleHomeDevices(showTts = true) },
                            onLaunchMatterCommissioning = {
                                if (activity != null) viewModel.launchMatterCommissioning(activity)
                            },
                            onDisconnectGoogle = { viewModel.disconnectGoogleHome() },
                            modifier = Modifier.weight(1f)
                        )
                        TvRemoteControlCard(
                            tvState = tvRemoteState,
                            onScanWifiTvs = { viewModel.scanForTvs() },
                            onConnectTv = { host, name, port -> viewModel.connectOrPairTv(host, name, port) },
                            onSubmitPin = { pin -> viewModel.submitTvPairingPin(pin) },
                            onCancelPin = { viewModel.cancelTvPairing() },
                            onSendKey = { key, label -> viewModel.sendTvKey(key, label) },
                            onLaunchApp = { link, label -> viewModel.launchTvApp(link, label) },
                            onDisconnectTv = { viewModel.disconnectTv() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                item {
                    GoogleHomeControlCard(
                        googleState = googleHomeState,
                        onConnectGoogle = { viewModel.connectWithGoogle() },
                        onProjectIdChange = { viewModel.setGoogleDeviceAccessProjectId(it) },
                        onSyncGoogleDevices = { viewModel.syncGoogleHomeDevices(showTts = true) },
                        onLaunchMatterCommissioning = {
                            if (activity != null) viewModel.launchMatterCommissioning(activity)
                        },
                        onDisconnectGoogle = { viewModel.disconnectGoogleHome() }
                    )
                }
                item {
                    TvRemoteControlCard(
                        tvState = tvRemoteState,
                        onScanWifiTvs = { viewModel.scanForTvs() },
                        onConnectTv = { host, name, port -> viewModel.connectOrPairTv(host, name, port) },
                        onSubmitPin = { pin -> viewModel.submitTvPairingPin(pin) },
                        onCancelPin = { viewModel.cancelTvPairing() },
                        onSendKey = { key, label -> viewModel.sendTvKey(key, label) },
                        onLaunchApp = { link, label -> viewModel.launchTvApp(link, label) },
                        onDisconnectTv = { viewModel.disconnectTv() }
                    )
                }
            }

            // 3. Dedicated LIGHTS & SCENES Section
            item {
                LightsSectionHeader(
                    lightCount = lightEntities.size,
                    isFlashlightOn = deviceTelemetry.isFlashlightOn,
                    onAllLightsOn = { viewModel.setAllLights(turnOn = true) },
                    onAllLightsOff = { viewModel.setAllLights(turnOn = false) },
                    onApplyScene = { scene -> viewModel.applyLightScene(scene) },
                    onToggleFlashlight = { viewModel.toggleFlashlight() }
                )
            }

            if (lightEntities.isEmpty()) {
                item {
                    HudCard(
                        borderColor = JarvisBorderMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lights_empty_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = JarvisGoldLight,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "NO SMART LIGHTS LINKED YET",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Connect with Google above (or open Home Assistant Fallback) to load smart bulbs with brightness, color, and color temperature sliders. You can also toggle your phone Flashlight right above.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = JarvisTextSecondary,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            } else {
                items(chunkedLights) { rowLights ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowLights.forEach { light ->
                            Box(modifier = Modifier.weight(1f)) {
                                LightEntityCard(
                                    entity = light,
                                    onToggle = { viewModel.toggleSmartDevice(light.id) },
                                    onBrightnessChange = { pct -> viewModel.setLightBrightness(light.id, pct) },
                                    onColorChange = { hue -> viewModel.setLightColor(light.id, hue) },
                                    onColorTempChange = { kelvin -> viewModel.setLightColorTemp(light.id, kelvin) }
                                )
                            }
                        }
                        repeat(columns - rowLights.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 4. Other Switches & Media Entities (when present)
            if (nonLightEntities.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SWITCHES & MEDIA PLAYERS (${nonLightEntities.size})",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OtherDevicesFilter.entries.forEach { filter ->
                                val selected = otherFilter == filter
                                val count = when (filter) {
                                    OtherDevicesFilter.ALL -> nonLightEntities.size
                                    OtherDevicesFilter.SWITCHES -> nonLightEntities.count { it.domain == "switch" }
                                    OtherDevicesFilter.TV_MEDIA -> nonLightEntities.count { it.domain == "media_player" }
                                }
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CutCornerShape(6.dp))
                                        .background(if (selected) JarvisCyan.copy(alpha = 0.22f) else JarvisSurface)
                                        .border(
                                            1.dp,
                                            if (selected) JarvisCyan else JarvisBorderMuted,
                                            CutCornerShape(6.dp)
                                        )
                                        .clickable { otherFilter = filter }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${filter.label} ($count)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) JarvisCyanLight else JarvisTextSecondary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                items(chunkedOthers) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { entity ->
                            Box(modifier = Modifier.weight(1f)) {
                                OtherSmartEntityCard(
                                    entity = entity,
                                    onToggle = { viewModel.toggleSmartDevice(entity.id) },
                                    onMediaAction = { service, params, label ->
                                        viewModel.sendMediaPlayerAction(entity.id, service, params, label)
                                    }
                                )
                            }
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // 5. Optional Home Assistant Fallback Card
            item {
                HomeAssistantFallbackCard(
                    config = smartHomeState.activePluginConfig,
                    isTestingPlugin = isTestingPlugin,
                    onConnectHa = { baseUrl, token ->
                        viewModel.saveAndConnectHomeAssistant(
                            baseUrl = baseUrl,
                            token = token,
                            pluginType = SmartHomePluginType.HOME_ASSISTANT
                        )
                    },
                    onSyncHa = { viewModel.syncHomeAssistant(showTts = true) }
                )
            }
        }
    }
}

@Composable
private fun OtherSmartEntityCard(
    entity: SmartDeviceEntity,
    onToggle: () -> Unit,
    onMediaAction: (service: String, params: Map<String, Any>, label: String) -> Unit
) {
    val isActive = entity.state.equals("on", true) ||
        entity.state.equals("playing", true) ||
        entity.state.equals("idle", true) ||
        entity.state.equals("paused", true)
    val accent = when {
        !entity.isAvailable -> JarvisTextMuted
        entity.domain == "media_player" && isActive -> JarvisCyanLight
        isActive -> JarvisGreen
        else -> JarvisBorderMuted
    }
    val icon = if (entity.domain == "media_player") Icons.Default.Tv else Icons.Default.Power

    HudCard(
        borderColor = accent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("entity_card_${entity.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = entity.isAvailable, onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(JarvisSurface)
                            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = entity.name,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entity.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${entity.room.uppercase(Locale.US)} • ${entity.state.uppercase(Locale.US)} • ${entity.provider.label}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accent,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = entity.state.equals("on", true) || entity.state.equals("playing", true),
                    onCheckedChange = { onToggle() },
                    enabled = entity.isAvailable,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = accent,
                        checkedTrackColor = accent.copy(alpha = 0.4f),
                        uncheckedThumbColor = JarvisTextMuted,
                        uncheckedTrackColor = JarvisSurface
                    ),
                    modifier = Modifier.testTag("switch_${entity.id}")
                )
            }

            if (entity.domain == "media_player") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onToggle,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisSurface)
                            .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
                    ) {
                        Icon(Icons.Default.PowerSettingsNew, contentDescription = "Power TV", tint = accent)
                    }

                    IconButton(
                        onClick = {
                            onMediaAction("media_play_pause", emptyMap(), "Toggled playback on ${entity.name}")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisSurface)
                            .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
                    ) {
                        Icon(
                            imageVector = if (entity.state.equals("playing", true)) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = JarvisCyanLight
                        )
                    }

                    IconButton(
                        onClick = {
                            onMediaAction("volume_down", emptyMap(), "${entity.name} volume down")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisSurface)
                            .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
                    ) {
                        Icon(Icons.Default.VolumeDown, contentDescription = "Volume Down", tint = JarvisCyanLight)
                    }

                    IconButton(
                        onClick = {
                            onMediaAction(
                                "volume_mute",
                                mapOf("is_volume_muted" to !entity.isMuted),
                                if (!entity.isMuted) "${entity.name} muted" else "${entity.name} unmuted"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(if (entity.isMuted) JarvisRed.copy(alpha = 0.25f) else JarvisSurface)
                            .border(1.dp, if (entity.isMuted) JarvisRed else JarvisBorderMuted, CutCornerShape(4.dp))
                    ) {
                        Icon(
                            Icons.Default.VolumeOff,
                            contentDescription = "Mute TV",
                            tint = if (entity.isMuted) JarvisRed else JarvisGoldLight
                        )
                    }

                    IconButton(
                        onClick = {
                            onMediaAction("volume_up", emptyMap(), "${entity.name} volume up")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisSurface)
                            .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume Up", tint = JarvisCyanLight)
                    }
                }
            }
        }
    }
}
