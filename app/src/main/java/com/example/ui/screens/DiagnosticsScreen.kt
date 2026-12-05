package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RealDeviceTelemetry
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDark
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisRed
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val diagnostics by viewModel.diagnostics.collectAsState()
    val deviceTelemetry by viewModel.deviceTelemetry.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .testTag("diagnostics_screen")
    ) {
        val isWide = maxWidth >= 720.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArmorOverviewCard(
                                arcOutput = diagnostics.arcReactorOutput,
                                hullIntegrity = diagnostics.nanotechIntegrity
                            )
                            SubsystemsTileRow(
                                coreTempKelvin = diagnostics.coreTempKelvin,
                                thrusterEfficiency = diagnostics.thrusterEfficiency
                            )
                            ActiveProtocolsCard(protocols = diagnostics.activeProtocols)
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DeviceHardwareTelemetryCard(
                                deviceTelemetry = deviceTelemetry,
                                viewModel = viewModel
                            )
                            RunDiagnosticButton(
                                isThinking = isThinking,
                                onRun = { viewModel.runDiagnosticCycle() }
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ArmorOverviewCard(
                            arcOutput = diagnostics.arcReactorOutput,
                            hullIntegrity = diagnostics.nanotechIntegrity
                        )
                        SubsystemsTileRow(
                            coreTempKelvin = diagnostics.coreTempKelvin,
                            thrusterEfficiency = diagnostics.thrusterEfficiency
                        )
                        DeviceHardwareTelemetryCard(
                            deviceTelemetry = deviceTelemetry,
                            viewModel = viewModel
                        )
                        ActiveProtocolsCard(protocols = diagnostics.activeProtocols)
                        RunDiagnosticButton(
                            isThinking = isThinking,
                            onRun = { viewModel.runDiagnosticCycle() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmorOverviewCard(
    arcOutput: Float,
    hullIntegrity: Float
) {
    HudCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("armor_overview_card"),
        borderColor = JarvisCyan
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MARK LXXXV // NANOTECH",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = JarvisCyan
                        )
                    )
                    Text(
                        text = "STARK MAIN TELEMETRY HUD",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisGoldLight,
                            fontSize = 9.sp
                        )
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CutCornerShape(4.dp))
                        .background(JarvisCyan.copy(alpha = 0.2f))
                        .border(1.dp, JarvisCyan, CutCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "ONLINE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisCyanLight,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            DiagnosticProgressBar(
                icon = Icons.Default.BatteryChargingFull,
                title = "ARC REACTOR CORE POWER",
                value = "${String.format(Locale.US, "%.1f", arcOutput)}%",
                progress = arcOutput / 100f,
                color = JarvisCyan
            )

            Spacer(modifier = Modifier.height(10.dp))

            DiagnosticProgressBar(
                icon = Icons.Default.Security,
                title = "NANOTECH HULL INTEGRITY",
                value = "${String.format(Locale.US, "%.1f", hullIntegrity)}%",
                progress = hullIntegrity / 100f,
                color = JarvisGold
            )
        }
    }
}

@Composable
private fun SubsystemsTileRow(
    coreTempKelvin: Int,
    thrusterEfficiency: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HudCard(
            modifier = Modifier.weight(1f),
            borderColor = JarvisGold
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = JarvisGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CORE TEMP",
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisGoldLight, fontSize = 9.sp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$coreTempKelvin K",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "OPTIMAL THERMAL FLUX",
                    style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextMuted, fontSize = 8.sp)
                )
            }
        }

        HudCard(
            modifier = Modifier.weight(1f),
            borderColor = JarvisCyan
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FlightTakeoff,
                        contentDescription = null,
                        tint = JarvisCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "THRUST EFFICIENCY",
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisCyanLight, fontSize = 9.sp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$thrusterEfficiency%",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "ION THRUSTER READY",
                    style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextMuted, fontSize = 8.sp)
                )
            }
        }
    }
}

@Composable
private fun DeviceHardwareTelemetryCard(
    deviceTelemetry: RealDeviceTelemetry,
    viewModel: JarvisViewModel
) {
    HudCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("battery_device_card"),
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
                            text = "HEALTH: ${deviceTelemetry.batteryHealth} • ${deviceTelemetry.batteryVoltageMv} mV",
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
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextMuted, fontSize = 8.sp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HardwareToggleTile(
                    icon = Icons.Default.FlashlightOn,
                    title = "TORCH",
                    subtitle = if (deviceTelemetry.isFlashlightOn) "ON" else "OFF",
                    isActive = deviceTelemetry.isFlashlightOn,
                    activeColor = JarvisGoldLight,
                    onClick = { viewModel.toggleFlashlight() },
                    modifier = Modifier.weight(1f),
                    testTag = "toggle_flashlight_btn"
                )
                HardwareToggleTile(
                    icon = Icons.Default.Wifi,
                    title = "WI-FI",
                    subtitle = if (deviceTelemetry.isWifiActive) "ON" else "OFF",
                    isActive = deviceTelemetry.isWifiActive,
                    activeColor = JarvisCyanLight,
                    onClick = { viewModel.toggleWifi() },
                    modifier = Modifier.weight(1f),
                    testTag = "toggle_wifi_btn"
                )
                HardwareToggleTile(
                    icon = Icons.Default.Bluetooth,
                    title = "BT",
                    subtitle = if (deviceTelemetry.isBluetoothActive) "ON" else "OFF",
                    isActive = deviceTelemetry.isBluetoothActive,
                    activeColor = JarvisCyanLight,
                    onClick = { viewModel.toggleBluetooth() },
                    modifier = Modifier.weight(1f),
                    testTag = "toggle_bt_btn"
                )
                HardwareToggleTile(
                    icon = Icons.Default.NotificationsOff,
                    title = "DND",
                    subtitle = if (deviceTelemetry.isDndCombatActive) "ON" else "OFF",
                    isActive = deviceTelemetry.isDndCombatActive,
                    activeColor = JarvisRed,
                    onClick = { viewModel.toggleCombatDnd() },
                    modifier = Modifier.weight(1f),
                    testTag = "toggle_dnd_btn"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("DEVICE VOLUME", style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextPrimary, fontWeight = FontWeight.Bold))
                }
                Text("${deviceTelemetry.volumePercent}%", style = MaterialTheme.typography.labelSmall.copy(color = JarvisCyanLight, fontFamily = FontFamily.Monospace))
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BrightnessMedium, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("DISPLAY BRIGHTNESS", style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextPrimary, fontWeight = FontWeight.Bold))
                }
                Text("${deviceTelemetry.brightnessPercent}%", style = MaterialTheme.typography.labelSmall.copy(color = JarvisGoldLight, fontFamily = FontFamily.Monospace))
            }
            Slider(
                value = deviceTelemetry.brightnessPercent.toFloat(),
                onValueChange = { viewModel.adjustBrightness(it.toInt()) },
                valueRange = 5f..100f,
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

@Composable
private fun HardwareToggleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(CutCornerShape(6.dp))
            .background(if (isActive) activeColor.copy(alpha = 0.16f) else JarvisSurface)
            .border(1.dp, if (isActive) activeColor else JarvisBorderMuted, CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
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
                color = JarvisTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            )
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isActive) activeColor else JarvisTextMuted,
                fontSize = 8.sp
            )
        )
    }
}

@Composable
private fun ActiveProtocolsCard(protocols: List<String>) {
    HudCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = JarvisBorderMuted
    ) {
        Column {
            Text(
                text = "ACTIVE PROTOCOLS & NETWORK UPLINKS",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = JarvisCyanLight,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            protocols.forEach { protocol ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = JarvisCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = protocol,
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextPrimary, fontSize = 11.sp)
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "ENGAGED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisCyanDark,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun RunDiagnosticButton(
    isThinking: Boolean,
    onRun: () -> Unit
) {
    Button(
        onClick = onRun,
        enabled = !isThinking,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(CutCornerShape(8.dp))
            .testTag("run_diagnostic_button"),
        colors = ButtonDefaults.buttonColors(
            containerColor = JarvisCyan,
            contentColor = JarvisDarkBg
        ),
        shape = CutCornerShape(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Run Diagnostics",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isThinking) "DIAGNOSTIC SEQUENCE RUNNING..." else "INITIATE FULL DIAGNOSTIC CYCLE",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )
        }
    }
}

@Composable
private fun DiagnosticProgressBar(
    icon: ImageVector,
    title: String,
    value: String,
    progress: Float,
    color: Color
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "diag_progress"
    )

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = title, style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextSecondary, fontSize = 10.sp))
            }
            Text(text = value, style = MaterialTheme.typography.labelSmall.copy(color = color, fontWeight = FontWeight.Bold, fontSize = 11.sp))
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = JarvisSurface
        )
    }
}
