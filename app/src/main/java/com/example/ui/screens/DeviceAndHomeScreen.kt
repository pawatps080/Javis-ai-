package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.LightingPreset
import com.example.data.PluginConnectionState
import com.example.data.SecurityDefenseMode
import com.example.data.SmartDeviceEntity
import com.example.data.SmartHomePluginType
import com.example.data.SmartSceneProtocol
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDark
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisGreen
import com.example.ui.theme.JarvisPanelBgSemi
import com.example.ui.theme.JarvisRed
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceBright
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import java.util.Locale

@Composable
fun DeviceAndHomeScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val deviceTelemetry by viewModel.deviceTelemetry.collectAsState()
    val smartHomeState by viewModel.smartHomeState.collectAsState()
    val smartHomeEntities by viewModel.smartHomeEntities.collectAsState()
    val smartHomeProtocols by viewModel.smartHomeProtocols.collectAsState()
    val isTestingPlugin by viewModel.isTestingPlugin.collectAsState()

    var showConfigDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("device_home_screen")
    ) {
        // Main Screen Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = "Smart Home",
                        tint = JarvisCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SMART HOME PLUGIN MATRIX",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = JarvisCyanLight,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 14.sp
                        )
                    )
                }
                Text(
                    text = "HOME ASSISTANT // WEBHOOK // STARK IoT BUS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisGoldLight,
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp
                    )
                )
            }

            // Quick Configure Plugin Button
            Box(
                modifier = Modifier
                    .clip(CutCornerShape(4.dp))
                    .background(JarvisCyan.copy(alpha = 0.15f))
                    .border(1.dp, JarvisCyan, CutCornerShape(4.dp))
                    .clickable { showConfigDialog = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("configure_plugin_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Configure",
                        tint = JarvisCyanLight,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "PLUGIN SETUP",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisCyanLight,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Plugin Bridge Status Hero Card
        SmartHomePluginStatusCard(
            config = smartHomeState.activePluginConfig,
            isTesting = isTestingPlugin,
            onTestPing = { viewModel.testSmartHomeBridge(showTts = true) },
            onConfigure = { showConfigDialog = true }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Section: Stark Smart Scene Protocols (1-Tap Automations)
        Text(
            text = "STARK AUTOMATION PROTOCOLS (1-TAP ROUTINES)",
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisGoldLight,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            smartHomeProtocols.forEach { protocol ->
                val isMatching = smartHomeState.lightingPreset == protocol.targetLighting &&
                        smartHomeState.defenseMode == protocol.targetDefense &&
                        smartHomeState.isVaultLocked == protocol.vaultLocked

                SmartSceneProtocolCard(
                    protocol = protocol,
                    isActive = isMatching,
                    onExecute = { viewModel.executeSmartSceneProtocol(protocol.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section: Workshop & Mansion Hardware Controls
        Text(
            text = "MANSION & WORKSHOP HARDWARE MATRIX",
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisCyanLight,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        // 1. Workshop Lighting Card
        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workshop_lighting_card"),
            borderColor = Color(smartHomeState.lightingPreset.colorHex)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = Color(smartHomeState.lightingPreset.colorHex),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "WORKSHOP ARC NEON MATRIX",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                            Text(
                                text = "ACTIVE PRESET: ${smartHomeState.lightingPreset.label}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color(smartHomeState.lightingPreset.colorHex),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Switch(
                        checked = smartHomeState.isLightOn,
                        onCheckedChange = { viewModel.toggleWorkshopLight() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(smartHomeState.lightingPreset.colorHex),
                            checkedTrackColor = Color(smartHomeState.lightingPreset.colorHex).copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("toggle_workshop_light")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Color Preset Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LightingPreset.entries.forEach { preset ->
                        val isSelected = smartHomeState.lightingPreset == preset
                        Box(
                            modifier = Modifier
                                .clip(CutCornerShape(4.dp))
                                .background(if (isSelected) Color(preset.colorHex).copy(alpha = 0.3f) else JarvisSurface)
                                .border(
                                    1.dp,
                                    if (isSelected) Color(preset.colorHex) else JarvisBorderMuted,
                                    CutCornerShape(4.dp)
                                )
                                .clickable { viewModel.setLightingPreset(preset) }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(preset.colorHex))
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSelected) JarvisTextPrimary else JarvisTextSecondary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 9.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Climate HVAC Card
        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("climate_hvac_card"),
            borderColor = JarvisCyan
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = null,
                            tint = JarvisCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "MANSION QUAD-ZONE CLIMATE HVAC",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                            Text(
                                text = "HEPA FILTRATION: ${smartHomeState.airFiltrationQualityPercent}% // AIR OPTIMAL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisCyanLight,
                                    fontSize = 9.sp
                                )
                            )
                        }
                    }

                    // Target Temp Display
                    Text(
                        text = String.format(Locale.US, "%.1f°C", smartHomeState.targetIndoorTempC),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = JarvisCyanLight,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Decrease Temp
                    IconButton(
                        onClick = { viewModel.setTargetTemperature(smartHomeState.targetIndoorTempC - 0.5f) },
                        modifier = Modifier
                            .size(32.dp)
                            .background(JarvisSurface, RoundedCornerShape(4.dp))
                            .border(1.dp, JarvisCyan.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease Temp",
                            tint = JarvisCyanLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Slider(
                        value = smartHomeState.targetIndoorTempC,
                        onValueChange = { viewModel.setTargetTemperature(it) },
                        valueRange = 16.0f..28.0f,
                        steps = 23,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisCyanLight,
                            activeTrackColor = JarvisCyan,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )

                    // Increase Temp
                    IconButton(
                        onClick = { viewModel.setTargetTemperature(smartHomeState.targetIndoorTempC + 0.5f) },
                        modifier = Modifier
                            .size(32.dp)
                            .background(JarvisSurface, RoundedCornerShape(4.dp))
                            .border(1.dp, JarvisCyan.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase Temp",
                            tint = JarvisCyanLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Vault & Garage Door + Hologram Projector + Coffee Machine Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Vault Door
            HudCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.toggleVaultLock() }
                    .testTag("vault_door_tile"),
                borderColor = if (smartHomeState.isVaultLocked) JarvisCyan else JarvisRed
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (smartHomeState.isVaultLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        tint = if (smartHomeState.isVaultLocked) JarvisCyanLight else JarvisRed,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "ARMOR VAULT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                    Text(
                        text = if (smartHomeState.isVaultLocked) "SEALED" else "UNLOCKED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (smartHomeState.isVaultLocked) JarvisCyanLight else JarvisRed,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Sub-level Garage Gate
            HudCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.toggleGarageDoor() }
                    .testTag("garage_gate_tile"),
                borderColor = if (smartHomeState.isGarageDoorOpen) JarvisGold else JarvisCyan
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.MeetingRoom,
                        contentDescription = null,
                        tint = if (smartHomeState.isGarageDoorOpen) JarvisGoldLight else JarvisCyanLight,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "GARAGE GATE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                    Text(
                        text = if (smartHomeState.isGarageDoorOpen) "OPEN" else "CLOSED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (smartHomeState.isGarageDoorOpen) JarvisGoldLight else JarvisCyanLight,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            // Holographic 3D Projector
            HudCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.toggleHologramProjector() }
                    .testTag("hologram_tile"),
                borderColor = JarvisCyan
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ViewInAr,
                        contentDescription = null,
                        tint = if (smartHomeState.isHologramActive) JarvisCyanLight else JarvisTextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "HOLOGRAM 3D",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                    Text(
                        text = if (smartHomeState.isHologramActive) "PROJECTING" else "STANDBY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (smartHomeState.isHologramActive) JarvisCyanLight else JarvisTextMuted,
                            fontSize = 9.sp
                        )
                    )
                }
            }

            // Espresso Protocol
            HudCard(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.brewEspresso() }
                    .testTag("espresso_tile"),
                borderColor = JarvisGold
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Coffee,
                        contentDescription = null,
                        tint = if (smartHomeState.isBrewingCoffee) JarvisGoldLight else JarvisGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "BARISTA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                    Text(
                        text = if (smartHomeState.isBrewingCoffee) "BREWING..." else "ESPRESSO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisGoldLight,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Perimeter Defense & Sentry Turrets
        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("perimeter_defense_card"),
            borderColor = if (smartHomeState.defenseMode == SecurityDefenseMode.LOCKDOWN) JarvisRed else JarvisGold
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = JarvisGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "PERIMETER DEFENSE MATRIX",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                            Text(
                                text = smartHomeState.defenseMode.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisGoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(JarvisDarkBg)
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "0 BREACHES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = smartHomeState.defenseMode.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = JarvisTextSecondary,
                        fontSize = 11.sp
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Security Mode selector buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SecurityDefenseMode.entries.forEach { mode ->
                        val isCurrent = smartHomeState.defenseMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(4.dp))
                                .background(if (isCurrent) JarvisGold.copy(alpha = 0.25f) else JarvisSurface)
                                .border(
                                    1.dp,
                                    if (isCurrent) JarvisGold else JarvisBorderMuted,
                                    CutCornerShape(4.dp)
                                )
                                .clickable { viewModel.setDefenseMode(mode) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.name.replace("_", " ").take(8),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isCurrent) JarvisGoldLight else JarvisTextSecondary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section: Connected IoT Devices Explorer (Home Assistant / Bridge Entities)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CONNECTED IoT ENTITIES (${smartHomeEntities.size})",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisGoldLight,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    fontSize = 10.sp
                )
            )

            Text(
                text = "BRIDGE: ${smartHomeState.activePluginConfig.type.name}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisCyanLight,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            smartHomeEntities.forEach { entity ->
                SmartDeviceEntityRow(
                    entity = entity,
                    onToggle = { viewModel.toggleSmartDevice(entity.id) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Section: Android Device Hardware Telemetry
        Text(
            text = "ANDROID DEVICE TELEMETRY & HARDWARE",
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisCyanLight,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("battery_device_card"),
            borderColor = JarvisCyan
        ) {
            Column {
                // Battery Hero Banner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(JarvisSurface)
                                .border(1.dp, JarvisCyan, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (deviceTelemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                                contentDescription = "Battery Status",
                                tint = if (deviceTelemetry.isCharging) JarvisGoldLight else JarvisCyanLight,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${deviceTelemetry.batteryPercent}%",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = JarvisCyanLight,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 22.sp
                                    )
                                )
                                if (deviceTelemetry.isCharging) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(JarvisGold.copy(alpha = 0.2f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "CHARGING",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = JarvisGoldLight,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "CORE HEALTH: ${deviceTelemetry.batteryHealth} // ${deviceTelemetry.batteryVoltageMv} mV",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisTextSecondary,
                                    fontSize = 9.sp
                                )
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = String.format(Locale.US, "%.1f°C", deviceTelemetry.batteryTempCelsius),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 16.sp
                            )
                        )
                        Text(
                            text = "CELL TEMP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisTextMuted,
                                fontSize = 8.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Hardware Quick Toggle Tiles (Flashlight, Wi-Fi, BT, DND)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DeviceToggleTile(
                        icon = Icons.Default.FlashlightOn,
                        title = "FLASHLIGHT",
                        subtitle = if (deviceTelemetry.isFlashlightOn) "ACTIVE" else "OFFLINE",
                        isActive = deviceTelemetry.isFlashlightOn,
                        activeColor = JarvisGoldLight,
                        onClick = { viewModel.toggleFlashlight() },
                        modifier = Modifier.weight(1f),
                        testTag = "toggle_flashlight_btn"
                    )

                    DeviceToggleTile(
                        icon = Icons.Default.Wifi,
                        title = "WI-FI LINK",
                        subtitle = if (deviceTelemetry.isWifiActive) "ONLINE" else "OFFLINE",
                        isActive = deviceTelemetry.isWifiActive,
                        activeColor = JarvisCyanLight,
                        onClick = { viewModel.toggleWifi() },
                        modifier = Modifier.weight(1f),
                        testTag = "toggle_wifi_btn"
                    )

                    DeviceToggleTile(
                        icon = Icons.Default.Bluetooth,
                        title = "BLUETOOTH",
                        subtitle = if (deviceTelemetry.isBluetoothActive) "PAIRED" else "STANDBY",
                        isActive = deviceTelemetry.isBluetoothActive,
                        activeColor = JarvisCyanLight,
                        onClick = { viewModel.toggleBluetooth() },
                        modifier = Modifier.weight(1f),
                        testTag = "toggle_bt_btn"
                    )

                    DeviceToggleTile(
                        icon = Icons.Default.NotificationsOff,
                        title = "COMBAT DND",
                        subtitle = if (deviceTelemetry.isDndCombatActive) "ACTIVE" else "SILENT",
                        isActive = deviceTelemetry.isDndCombatActive,
                        activeColor = JarvisRed,
                        onClick = { viewModel.toggleCombatDnd() },
                        modifier = Modifier.weight(1f),
                        testTag = "toggle_dnd_btn"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Audio Volume Gain Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = JarvisCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AUDIO OUTPUT GAIN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                        Text(
                            text = "${deviceTelemetry.volumePercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Slider(
                        value = deviceTelemetry.volumePercent.toFloat(),
                        onValueChange = { viewModel.adjustVolume(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisCyanLight,
                            activeTrackColor = JarvisCyan,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("volume_slider")
                    )
                }

                // Brightness Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.BrightnessMedium,
                                contentDescription = null,
                                tint = JarvisGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "HUD DISPLAY BRIGHTNESS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                        Text(
                            text = "${deviceTelemetry.brightnessPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Slider(
                        value = deviceTelemetry.brightnessPercent.toFloat(),
                        onValueChange = { viewModel.adjustBrightness(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisGoldLight,
                            activeTrackColor = JarvisGold,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brightness_slider")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SECTION: GOOGLE HOME & SMART TV INTEGRATION
        Text(
            text = "GOOGLE HOME & ANDROID TV MATRIX",
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisGoldLight,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        // Google Home / Nest Speaker Relay Card
        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("google_home_card"),
            borderColor = JarvisGold
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(JarvisGold.copy(alpha = 0.2f))
                                .border(1.dp, JarvisGold, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speaker,
                                contentDescription = "Google Home",
                                tint = JarvisGoldLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "GOOGLE HOME // NEST GRID",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = "MULTI-ROOM AUDIO & CAST PROTOCOL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisTextSecondary,
                                    fontSize = 8.sp
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisGreen.copy(alpha = 0.2f))
                            .border(1.dp, JarvisGreen, CutCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "CAST ONLINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.broadcastToGoogleHome("Sir, all Stark Mansion atmospheric sensors and security grids report 100% nominal.") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisGold,
                            contentColor = JarvisDarkBg
                        ),
                        shape = CutCornerShape(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Speaker, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "BROADCAST TO HOME", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { viewModel.sendTvRemoteAction("CAST") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                        shape = CutCornerShape(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "CAST HUD TO TV", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Smart TV / Android TV Remote Hub
        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tv_remote_card"),
            borderColor = JarvisCyan
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(JarvisCyan.copy(alpha = 0.2f))
                                .border(1.dp, JarvisCyan, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = "TV",
                                tint = JarvisCyanLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "STARK SMART TV CONTROLLER",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                            Text(
                                text = "ANDROID TV / GOOGLE TV IR & IP BRIDGE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisTextSecondary,
                                    fontSize = 8.sp
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.sendTvRemoteAction("POWER") },
                        modifier = Modifier
                            .size(32.dp)
                            .background(JarvisRed.copy(alpha = 0.2f), CircleShape)
                            .border(1.dp, JarvisRed, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = "Power",
                            tint = JarvisRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Input Source Chips Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("HDMI_1" to "HDMI 1 (CORE)", "HDMI_2" to "HDMI 2 (GAME)", "APPS" to "SMART APPS", "CAST" to "MIRROR HUD").forEach { (cmd, label) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CutCornerShape(4.dp))
                                .background(JarvisSurface)
                                .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
                                .clickable { viewModel.sendTvRemoteAction(cmd) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisCyanLight,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Directional D-Pad & Controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // UP
                    IconButton(
                        onClick = { viewModel.sendTvRemoteAction("UP") },
                        modifier = Modifier
                            .size(36.dp)
                            .background(JarvisSurface, CutCornerShape(4.dp))
                            .border(1.dp, JarvisCyan.copy(alpha = 0.6f), CutCornerShape(4.dp))
                    ) {
                        Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = "Up", tint = JarvisCyanLight, modifier = Modifier.size(18.dp))
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // LEFT
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("LEFT") },
                            modifier = Modifier
                                .size(36.dp)
                                .background(JarvisSurface, CutCornerShape(4.dp))
                                .border(1.dp, JarvisCyan.copy(alpha = 0.6f), CutCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Left", tint = JarvisCyanLight, modifier = Modifier.size(18.dp))
                        }

                        // OK / SELECT
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CutCornerShape(6.dp))
                                .background(JarvisCyan.copy(alpha = 0.25f))
                                .border(1.5.dp, JarvisCyan, CutCornerShape(6.dp))
                                .clickable { viewModel.sendTvRemoteAction("OK") },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "OK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                        }

                        // RIGHT
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("RIGHT") },
                            modifier = Modifier
                                .size(36.dp)
                                .background(JarvisSurface, CutCornerShape(4.dp))
                                .border(1.dp, JarvisCyan.copy(alpha = 0.6f), CutCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Right", tint = JarvisCyanLight, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // DOWN
                    IconButton(
                        onClick = { viewModel.sendTvRemoteAction("DOWN") },
                        modifier = Modifier
                            .size(36.dp)
                            .background(JarvisSurface, CutCornerShape(4.dp))
                            .border(1.dp, JarvisCyan.copy(alpha = 0.6f), CutCornerShape(4.dp))
                    ) {
                        Icon(imageVector = Icons.Default.ArrowDownward, contentDescription = "Down", tint = JarvisCyanLight, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Media & Volume Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("BACK") },
                            modifier = Modifier.size(32.dp).background(JarvisSurface, RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = JarvisTextSecondary, modifier = Modifier.size(14.dp))
                        }
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("HOME") },
                            modifier = Modifier.size(32.dp).background(JarvisSurface, RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.Default.Home, contentDescription = "Home", tint = JarvisCyanLight, modifier = Modifier.size(14.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("REWIND") },
                            modifier = Modifier.size(32.dp).background(JarvisSurface, RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.Default.FastRewind, contentDescription = "Rewind", tint = JarvisTextSecondary, modifier = Modifier.size(14.dp))
                        }
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("PLAY_PAUSE") },
                            modifier = Modifier.size(32.dp).background(JarvisGold.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = JarvisGoldLight, modifier = Modifier.size(14.dp))
                        }
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("FAST_FORWARD") },
                            modifier = Modifier.size(32.dp).background(JarvisSurface, RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.Default.FastForward, contentDescription = "Forward", tint = JarvisTextSecondary, modifier = Modifier.size(14.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("VOL_DOWN") },
                            modifier = Modifier.size(32.dp).background(JarvisSurface, RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.Default.VolumeDown, contentDescription = "Vol Down", tint = JarvisCyanLight, modifier = Modifier.size(14.dp))
                        }
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("MUTE") },
                            modifier = Modifier.size(32.dp).background(JarvisSurface, RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.Default.VolumeOff, contentDescription = "Mute", tint = JarvisRed, modifier = Modifier.size(14.dp))
                        }
                        IconButton(
                            onClick = { viewModel.sendTvRemoteAction("VOL_UP") },
                            modifier = Modifier.size(32.dp).background(JarvisSurface, RoundedCornerShape(4.dp))
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Vol Up", tint = JarvisCyanLight, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }

    // Smart Home Plugin Setup Dialog
    if (showConfigDialog) {
        SmartHomeConfigDialog(
            currentConfig = smartHomeState.activePluginConfig,
            isTesting = isTestingPlugin,
            onSave = { type, baseUrl, token, webhook, autoSync ->
                viewModel.saveSmartHomePluginConfig(type, baseUrl, token, webhook, autoSync)
                showConfigDialog = false
            },
            onTestPing = { viewModel.testSmartHomeBridge(showTts = true) },
            onDismiss = { showConfigDialog = false }
        )
    }
}

/**
 * Top Status Card for the Smart Home Plugin
 */
@Composable
fun SmartHomePluginStatusCard(
    config: com.example.data.SmartHomePluginConfig,
    isTesting: Boolean,
    onTestPing: () -> Unit,
    onConfigure: () -> Unit
) {
    val statusColor = when (config.connectionState) {
        PluginConnectionState.CONNECTED -> JarvisGreen
        PluginConnectionState.CONNECTING -> JarvisCyan
        PluginConnectionState.OFFLINE -> JarvisRed
        PluginConnectionState.STANDBY -> JarvisGold
        PluginConnectionState.UNCONFIGURED -> JarvisGoldLight
    }

    HudCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_home_plugin_card"),
        borderColor = statusColor
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusColor.copy(alpha = 0.2f))
                            .border(1.dp, statusColor, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Router,
                            contentDescription = "Bridge",
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = config.type.title.uppercase(),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = JarvisTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = config.connectionState.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = statusColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            if (config.latencyMs != null && config.connectionState == PluginConnectionState.CONNECTED) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "(${config.latencyMs}ms PING)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = JarvisCyanLight,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                )
                            }
                        }
                    }
                }

                // Action Buttons (Ping & Setup)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onTestPing,
                        enabled = !isTesting,
                        modifier = Modifier
                            .size(32.dp)
                            .background(JarvisSurface, RoundedCornerShape(4.dp))
                            .border(1.dp, JarvisBorderMuted, RoundedCornerShape(4.dp))
                            .testTag("ping_bridge_btn")
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = JarvisCyanLight,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Ping Bridge",
                                tint = JarvisCyanLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onConfigure,
                        modifier = Modifier
                            .size(32.dp)
                            .background(JarvisSurface, RoundedCornerShape(4.dp))
                            .border(1.dp, JarvisCyan.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Config",
                            tint = JarvisCyanLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Endpoint description
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ENDPOINT: ${config.baseUrl.ifBlank { "internal://stark-iot-bus.local" }}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisTextMuted,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                ),
                maxLines = 1
            )

            if (config.errorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ANOMALY: ${config.errorMessage}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisRed,
                        fontSize = 9.sp
                    )
                )
            }
        }
    }
}

/**
 * 1-Tap Stark Scene Protocol Card
 */
@Composable
fun SmartSceneProtocolCard(
    protocol: SmartSceneProtocol,
    isActive: Boolean,
    onExecute: () -> Unit
) {
    val borderColor = if (isActive) JarvisGoldLight else JarvisBorderMuted
    val bgColor = if (isActive) JarvisGold.copy(alpha = 0.15f) else JarvisSurface

    Box(
        modifier = Modifier
            .width(180.dp)
            .clip(CutCornerShape(6.dp))
            .background(bgColor)
            .border(1.dp, borderColor, CutCornerShape(6.dp))
            .clickable(onClick = onExecute)
            .padding(10.dp)
            .testTag("protocol_card_${protocol.id}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = protocol.name,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isActive) JarvisGoldLight else JarvisTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    ),
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Execute",
                    tint = if (isActive) JarvisGoldLight else JarvisCyanLight,
                    modifier = Modifier.size(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = protocol.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = JarvisTextSecondary,
                    fontSize = 8.sp,
                    lineHeight = 10.sp
                ),
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(protocol.targetLighting.colorHex))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${protocol.targetLighting.label} // ${protocol.targetTempC}°C",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisCyanLight,
                        fontSize = 7.sp,
                        fontFamily = FontFamily.Monospace
                    )
                )
            }
        }
    }
}

/**
 * Connected IoT Device Entity List Row
 */
@Composable
fun SmartDeviceEntityRow(
    entity: SmartDeviceEntity,
    onToggle: () -> Unit
) {
    val isOn = entity.state.equals("on", ignoreCase = true) ||
            entity.state.equals("unlocked", ignoreCase = true) ||
            entity.state.equals("open", ignoreCase = true)

    val icon: ImageVector = when (entity.domain) {
        "light" -> Icons.Default.Lightbulb
        "lock" -> if (isOn) Icons.Default.LockOpen else Icons.Default.Lock
        "cover" -> Icons.Default.MeetingRoom
        "climate" -> Icons.Default.Thermostat
        "switch" -> Icons.Default.Power
        else -> Icons.Default.Sensors
    }

    val stateColor = if (isOn) (entity.colorHex?.let { Color(it) } ?: JarvisCyanLight) else JarvisTextMuted

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(JarvisSurface)
            .border(1.dp, if (isOn) JarvisCyan.copy(alpha = 0.4f) else JarvisBorderMuted, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = entity.domain,
                    tint = stateColor,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = entity.name,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(JarvisDarkBg)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = entity.room.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisCyanLight,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        if (entity.powerWatts != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${entity.powerWatts}W DRAW",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisGoldLight,
                                    fontSize = 7.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            )
                        }
                    }
                }
            }

            // Quick Switch / Toggle Button
            Box(
                modifier = Modifier
                    .clip(CutCornerShape(4.dp))
                    .background(if (isOn) stateColor.copy(alpha = 0.2f) else JarvisDarkBg)
                    .border(1.dp, if (isOn) stateColor else JarvisBorderMuted, CutCornerShape(4.dp))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = entity.state.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isOn) stateColor else JarvisTextMuted,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                )
            }
        }
    }
}

/**
 * Smart Home Plugin Setup Dialog
 */
@Composable
fun SmartHomeConfigDialog(
    currentConfig: com.example.data.SmartHomePluginConfig,
    isTesting: Boolean,
    onSave: (SmartHomePluginType, String, String, String, Boolean) -> Unit,
    onTestPing: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(currentConfig.type) }
    var baseUrl by remember { mutableStateOf(currentConfig.baseUrl) }
    var token by remember { mutableStateOf(currentConfig.token) }
    var webhookUrl by remember { mutableStateOf(currentConfig.webhookUrl) }
    var autoSync by remember { mutableStateOf(true) }
    var tokenVisible by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        HudCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("smart_home_config_dialog"),
            borderColor = JarvisCyan
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SMART HOME PLUGIN CONFIG",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = JarvisCyanLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = JarvisTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Select Plugin Protocol
                Text(
                    text = "PLUGIN PROTOCOL",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisGoldLight,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SmartHomePluginType.entries.forEach { type ->
                        val isSelected = selectedType == type
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSelected) JarvisCyan.copy(alpha = 0.2f) else JarvisSurface)
                                .border(
                                    1.dp,
                                    if (isSelected) JarvisCyan else JarvisBorderMuted,
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    selectedType = type
                                    if (baseUrl.isBlank()) baseUrl = type.defaultEndpoint
                                }
                                .padding(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) JarvisCyan else JarvisDarkBg)
                                        .border(1.dp, JarvisCyan, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = type.title,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = JarvisTextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    )
                                    Text(
                                        text = type.description,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = JarvisTextSecondary,
                                            fontSize = 8.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Base URL / Endpoint
                Text(
                    text = "BRIDGE BASE URL / ENDPOINT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisCyanLight,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    placeholder = {
                        Text(
                            text = "http://homeassistant.local:8123 or IP",
                            style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextMuted)
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = JarvisTextPrimary,
                        unfocusedTextColor = JarvisTextPrimary,
                        focusedBorderColor = JarvisCyan,
                        unfocusedBorderColor = JarvisBorderMuted,
                        focusedContainerColor = JarvisDarkBg,
                        unfocusedContainerColor = JarvisDarkBg
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Long-Lived Access Token
                if (selectedType == SmartHomePluginType.HOME_ASSISTANT) {
                    Text(
                        text = "LONG-LIVED ACCESS TOKEN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisCyanLight,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        placeholder = {
                            Text(
                                text = "Paste Home Assistant token...",
                                style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextMuted)
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (tokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { tokenVisible = !tokenVisible }) {
                                Icon(
                                    imageVector = if (tokenVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle Token",
                                    tint = JarvisTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedBorderColor = JarvisCyan,
                            unfocusedBorderColor = JarvisBorderMuted,
                            focusedContainerColor = JarvisDarkBg,
                            unfocusedContainerColor = JarvisDarkBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (selectedType == SmartHomePluginType.WEBHOOK_IOT) {
                    Text(
                        text = "WEBHOOK RELAY URL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisCyanLight,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = webhookUrl,
                        onValueChange = { webhookUrl = it },
                        placeholder = {
                            Text(
                                text = "https://maker.ifttt.com/... or local relay",
                                style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextMuted)
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedBorderColor = JarvisCyan,
                            unfocusedBorderColor = JarvisBorderMuted,
                            focusedContainerColor = JarvisDarkBg,
                            unfocusedContainerColor = JarvisDarkBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestPing,
                        enabled = !isTesting,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = JarvisCyanLight,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(text = "TEST PING", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onSave(selectedType, baseUrl, token, webhookUrl, autoSync) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisCyan,
                            contentColor = JarvisDarkBg
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "SAVE CONFIG", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Quick Toggle Tile for Device Hardware (Flashlight, Wi-Fi, Bluetooth, Combat DND)
 */
@Composable
fun DeviceToggleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Box(
        modifier = modifier
            .clip(CutCornerShape(6.dp))
            .background(if (isActive) activeColor.copy(alpha = 0.2f) else JarvisSurface)
            .border(
                1.dp,
                if (isActive) activeColor else JarvisBorderMuted,
                CutCornerShape(6.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isActive) activeColor else JarvisTextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isActive) activeColor else JarvisTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isActive) activeColor.copy(alpha = 0.85f) else JarvisTextMuted,
                    fontSize = 8.sp
                )
            )
        }
    }
}

