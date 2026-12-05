package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AndroidTvRemoteService
import com.example.data.LightScene
import com.example.data.SmartDeviceEntity
import com.example.data.TvConnectionStatus
import com.example.data.TvRemoteState
import com.example.ui.components.HudCard
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisGreen
import com.example.ui.theme.JarvisPanelBgSemi
import com.example.ui.theme.JarvisRed
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import java.util.Locale

@Composable
fun TvRemoteControlCard(
    tvState: TvRemoteState,
    onScanWifiTvs: () -> Unit,
    onConnectTv: (host: String, name: String, port: Int) -> Unit,
    onSubmitPin: (String) -> Unit,
    onCancelPin: () -> Unit,
    onSendKey: (keyCode: Int, label: String) -> Unit,
    onLaunchApp: (appLink: String, label: String) -> Unit,
    onDisconnectTv: () -> Unit,
    modifier: Modifier = Modifier
) {
    var manualHost by remember(tvState.activeTv?.host) {
        mutableStateOf(tvState.activeTv?.host.orEmpty())
    }
    var customAppLink by remember { mutableStateOf("") }
    var showTvPanel by remember(tvState.status) {
        mutableStateOf(
            tvState.status == TvConnectionStatus.CONNECTED ||
                tvState.discoveredTvs.isNotEmpty() ||
                tvState.status == TvConnectionStatus.ERROR
        )
    }

    val statusColor = when (tvState.status) {
        TvConnectionStatus.CONNECTED -> JarvisGreen
        TvConnectionStatus.ERROR -> JarvisRed
        TvConnectionStatus.SCANNING, TvConnectionStatus.CONNECTING, TvConnectionStatus.PAIRING_PIN_REQUIRED -> JarvisGoldLight
        TvConnectionStatus.DISCONNECTED -> JarvisTextSecondary
    }

    if (tvState.status == TvConnectionStatus.PAIRING_PIN_REQUIRED) {
        TvPairingPinDialog(
            tvName = tvState.activeTv?.name ?: "Android TV",
            errorMessage = tvState.errorMessage,
            onSubmitPin = onSubmitPin,
            onCancel = onCancelPin
        )
    }

    HudCard(
        borderColor = statusColor,
        backgroundColor = JarvisPanelBgSemi,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tv_remote_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = "Android TV Remote",
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "ANDROID TV / GOOGLE TV",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )
                        Text(
                            text = tvState.activeTv?.let { "${it.name} (${it.host}) • ${tvState.status.label}" }
                                ?: tvState.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = statusColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = {
                        showTvPanel = true
                        onScanWifiTvs()
                    },
                    enabled = tvState.status != TvConnectionStatus.SCANNING,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisGold,
                        contentColor = JarvisDarkBg
                    ),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("connect_tv_btn")
                ) {
                    if (tvState.status == TvConnectionStatus.SCANNING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = JarvisDarkBg,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SCANNING...", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CONNECT TV", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }

            if (!tvState.errorMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(4.dp))
                        .background(JarvisRed.copy(alpha = 0.14f))
                        .border(1.dp, JarvisRed, CutCornerShape(4.dp))
                        .padding(10.dp)
                        .testTag("tv_error_banner")
                ) {
                    Text(
                        text = tvState.errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisRed,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    )
                }
            } else if (!tvState.lastActionMessage.isNullOrBlank()) {
                Text(
                    text = tvState.lastActionMessage,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = JarvisCyanLight,
                        fontSize = 11.sp
                    )
                )
            }

            // Discovered TVs on Wi-Fi
            if (tvState.discoveredTvs.isNotEmpty()) {
                Text(
                    text = "TVs FOUND ON WI-FI (TAP TO PAIR / CONNECT)",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisGoldLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tvState.discoveredTvs.forEach { tv ->
                        val isActive = tvState.activeTv?.host == tv.host &&
                            tvState.status == TvConnectionStatus.CONNECTED
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CutCornerShape(6.dp))
                                .background(if (isActive) JarvisGreen.copy(alpha = 0.2f) else JarvisSurface)
                                .border(
                                    1.dp,
                                    if (isActive) JarvisGreen else JarvisCyan,
                                    CutCornerShape(6.dp)
                                )
                                .clickable { onConnectTv(tv.host, tv.name, tv.port) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("discovered_tv_${tv.host}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${tv.name} • ${tv.host}${if (tv.isPaired) " ✓" else ""}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isActive) JarvisGreen else JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            }

            // Manual TV IP fallback row
            AnimatedVisibility(visible = showTvPanel || tvState.status != TvConnectionStatus.CONNECTED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualHost,
                        onValueChange = { manualHost = it },
                        label = { Text("TV Wi-Fi IP Address (e.g. Mi TV)", fontSize = 11.sp) },
                        placeholder = { Text("192.168.1.40") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tv_manual_ip_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JarvisGold,
                            unfocusedBorderColor = JarvisBorderMuted,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedContainerColor = JarvisSurface,
                            unfocusedContainerColor = JarvisSurface
                        ),
                        shape = CutCornerShape(6.dp)
                    )

                    OutlinedButton(
                        onClick = { onConnectTv(manualHost, "Mi / Android TV", AndroidTvRemoteService.REMOTE_PORT) },
                        enabled = manualHost.isNotBlank(),
                        border = BorderStroke(1.dp, JarvisCyan),
                        shape = CutCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tv_manual_connect_btn")
                    ) {
                        Text("CONNECT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }

            // Full Remote Control Pad (Power, Volume, Mute, D-Pad, Home, Back, Apps)
            if (tvState.status == TvConnectionStatus.CONNECTED) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Top Hardware Keys: Power, Vol -, Mute, Vol +
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RemoteKeyButton(
                            label = "POWER",
                            icon = { Icon(Icons.Default.PowerSettingsNew, "TV Power", tint = JarvisRed) },
                            borderColor = JarvisRed,
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_POWER, "Power") },
                            modifier = Modifier.weight(1f).testTag("tv_key_power")
                        )
                        RemoteKeyButton(
                            label = "VOL -",
                            icon = { Icon(Icons.Default.VolumeDown, "Volume Down", tint = JarvisCyanLight) },
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_VOLUME_DOWN, "Volume Down") },
                            modifier = Modifier.weight(1f).testTag("tv_key_vol_down")
                        )
                        RemoteKeyButton(
                            label = if (tvState.isMuted) "UNMUTE" else "MUTE",
                            icon = { Icon(Icons.Default.VolumeOff, "Mute TV", tint = JarvisGoldLight) },
                            borderColor = if (tvState.isMuted) JarvisRed else JarvisBorderMuted,
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_VOLUME_MUTE, "Mute") },
                            modifier = Modifier.weight(1f).testTag("tv_key_mute")
                        )
                        RemoteKeyButton(
                            label = "VOL +",
                            icon = { Icon(Icons.AutoMirrored.Filled.VolumeUp, "Volume Up", tint = JarvisCyanLight) },
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_VOLUME_UP, "Volume Up") },
                            modifier = Modifier.weight(1f).testTag("tv_key_vol_up")
                        )
                    }

                    // D-Pad Cross Cluster
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RemoteKeyButton(
                            label = "UP",
                            icon = { Icon(Icons.Default.KeyboardArrowUp, "D-Pad Up", tint = JarvisCyanLight) },
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_UP, "Up") },
                            modifier = Modifier.width(108.dp).testTag("tv_key_up")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RemoteKeyButton(
                                label = "LEFT",
                                icon = { Icon(Icons.Default.KeyboardArrowLeft, "D-Pad Left", tint = JarvisCyanLight) },
                                onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_LEFT, "Left") },
                                modifier = Modifier.width(88.dp).testTag("tv_key_left")
                            )
                            Button(
                                onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_CENTER, "OK") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JarvisCyan,
                                    contentColor = JarvisDarkBg
                                ),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(64.dp)
                                    .testTag("tv_key_ok")
                            ) {
                                Text("OK", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            RemoteKeyButton(
                                label = "RIGHT",
                                icon = { Icon(Icons.Default.KeyboardArrowRight, "D-Pad Right", tint = JarvisCyanLight) },
                                onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_RIGHT, "Right") },
                                modifier = Modifier.width(88.dp).testTag("tv_key_right")
                            )
                        }
                        RemoteKeyButton(
                            label = "DOWN",
                            icon = { Icon(Icons.Default.KeyboardArrowDown, "D-Pad Down", tint = JarvisCyanLight) },
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_DOWN, "Down") },
                            modifier = Modifier.width(108.dp).testTag("tv_key_down")
                        )
                    }

                    // Back / Home / Play-Pause Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RemoteKeyButton(
                            label = "BACK",
                            icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = JarvisGoldLight) },
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_BACK, "Back") },
                            modifier = Modifier.weight(1f).testTag("tv_key_back")
                        )
                        RemoteKeyButton(
                            label = "HOME",
                            icon = { Icon(Icons.Default.Home, "TV Home", tint = JarvisCyanLight) },
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_HOME, "Home") },
                            modifier = Modifier.weight(1f).testTag("tv_key_home")
                        )
                        RemoteKeyButton(
                            label = "PLAY/PAUSE",
                            icon = { Icon(Icons.Default.PlayArrow, "Play or Pause", tint = JarvisGreen) },
                            onClick = { onSendKey(AndroidTvRemoteService.KEYCODE_MEDIA_PLAY_PAUSE, "Play/Pause") },
                            modifier = Modifier.weight(1f).testTag("tv_key_play_pause")
                        )
                    }

                    // Open TV Apps Row
                    Text(
                        text = "OPEN APP ON TV",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisGoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AndroidTvRemoteService.POPULAR_TV_APPS.forEach { app ->
                            OutlinedButton(
                                onClick = { onLaunchApp(app.deepLink, app.label) },
                                border = BorderStroke(1.dp, JarvisCyan),
                                shape = CutCornerShape(6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tv_app_${app.label.lowercase(Locale.US).replace(" ", "_")}")
                            ) {
                                Text(app.label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customAppLink,
                            onValueChange = { customAppLink = it },
                            label = { Text("Custom app URL / package", fontSize = 10.sp) },
                            placeholder = { Text("https://... or market://launch?id=...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisCyan,
                                unfocusedBorderColor = JarvisBorderMuted,
                                focusedTextColor = JarvisTextPrimary,
                                unfocusedTextColor = JarvisTextPrimary,
                                focusedContainerColor = JarvisSurface,
                                unfocusedContainerColor = JarvisSurface
                            ),
                            shape = CutCornerShape(6.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                if (customAppLink.isNotBlank()) {
                                    onLaunchApp(customAppLink.trim(), "Custom App")
                                }
                            },
                            enabled = customAppLink.isNotBlank(),
                            border = BorderStroke(1.dp, JarvisGold),
                            shape = CutCornerShape(6.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisGoldLight),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("OPEN", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onDisconnectTv,
                        border = BorderStroke(1.dp, JarvisRed.copy(alpha = 0.65f)),
                        shape = CutCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tv_disconnect_btn")
                    ) {
                        Text("DISCONNECT TV", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteKeyButton(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = JarvisBorderMuted
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(CutCornerShape(6.dp))
            .background(JarvisSurface)
            .border(1.dp, borderColor, CutCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisTextPrimary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun TvPairingPinDialog(
    tvName: String,
    errorMessage: String?,
    onSubmitPin: (String) -> Unit,
    onCancel: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = JarvisDarkBg,
        titleContentColor = JarvisCyanLight,
        title = {
            Text(
                text = "PAIR $tvName",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the 6-character pairing code shown on your TV screen (numbers 0-9 and letters A-F).",
                    color = JarvisTextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.uppercase(Locale.US).take(6) },
                    label = { Text("TV Pairing Code") },
                    placeholder = { Text("A1B2C3") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tv_pin_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = JarvisCyan,
                        unfocusedBorderColor = JarvisBorderMuted,
                        focusedTextColor = JarvisTextPrimary,
                        unfocusedTextColor = JarvisTextPrimary,
                        focusedContainerColor = JarvisSurface,
                        unfocusedContainerColor = JarvisSurface
                    )
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = JarvisRed,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitPin(pinInput) },
                enabled = pinInput.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisDarkBg),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("tv_pin_submit_btn")
            ) {
                Text("PAIR & CONNECT", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("CANCEL", color = JarvisTextSecondary)
            }
        }
    )
}

@Composable
fun LightsSectionHeader(
    lightCount: Int,
    isFlashlightOn: Boolean,
    onAllLightsOn: () -> Unit,
    onAllLightsOff: () -> Unit,
    onApplyScene: (LightScene) -> Unit,
    onToggleFlashlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    HudCard(
        borderColor = JarvisGold,
        backgroundColor = JarvisPanelBgSemi,
        modifier = modifier
            .fillMaxWidth()
            .testTag("lights_control_section")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Lights",
                        tint = JarvisGoldLight,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LIGHTS & SCENES ($lightCount)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = JarvisGoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    )
                }

                // Phone Flashlight Button
                OutlinedButton(
                    onClick = onToggleFlashlight,
                    border = BorderStroke(1.dp, if (isFlashlightOn) JarvisGoldLight else JarvisBorderMuted),
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isFlashlightOn) JarvisGold.copy(alpha = 0.2f) else JarvisSurface,
                        contentColor = if (isFlashlightOn) JarvisGoldLight else JarvisCyanLight
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("phone_flashlight_btn")
                ) {
                    Icon(
                        imageVector = if (isFlashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        contentDescription = "Phone Flashlight",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isFlashlightOn) "FLASHLIGHT ON" else "FLASHLIGHT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // All Lights On / All Lights Off Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAllLightsOn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisGold,
                        contentColor = JarvisDarkBg
                    ),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("all_lights_on_btn")
                ) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ALL LIGHTS ON", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = onAllLightsOff,
                    border = BorderStroke(1.dp, JarvisRed),
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisRed),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("all_lights_off_btn")
                ) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ALL LIGHTS OFF", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }

            // Scenes: Movie, Night, Bright
            Text(
                text = "SCENES",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisTextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LightScene.entries.forEach { scene ->
                    val sceneColor = when (scene) {
                        LightScene.MOVIE -> JarvisCyanLight
                        LightScene.NIGHT -> JarvisGoldLight
                        LightScene.BRIGHT -> JarvisGreen
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(JarvisSurface)
                            .border(1.dp, sceneColor.copy(alpha = 0.7f), CutCornerShape(6.dp))
                            .clickable { onApplyScene(scene) }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag("scene_${scene.name.lowercase(Locale.US)}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = scene.label.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = sceneColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = scene.subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisTextMuted,
                                fontSize = 9.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LightEntityCard(
    entity: SmartDeviceEntity,
    onToggle: () -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onColorChange: (Float) -> Unit,
    onColorTempChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isOn = entity.state.equals("on", ignoreCase = true)
    val accent = when {
        !entity.isAvailable -> JarvisTextMuted
        isOn -> JarvisGoldLight
        else -> JarvisBorderMuted
    }
    var sliderBrightness by remember(entity.id, entity.brightnessPercent) {
        mutableFloatStateOf((entity.brightnessPercent ?: if (isOn) 100 else 0).coerceIn(1, 100).toFloat())
    }
    var sliderKelvin by remember(entity.id, entity.colorTempKelvin) {
        mutableFloatStateOf(
            (entity.colorTempKelvin ?: 3500)
                .coerceIn(entity.minColorTempKelvin, entity.maxColorTempKelvin)
                .toFloat()
        )
    }
    var sliderHue by remember(entity.id, entity.colorHue) {
        mutableFloatStateOf((entity.colorHue ?: 190f).coerceIn(0f, 360f))
    }

    HudCard(
        borderColor = accent,
        modifier = modifier
            .fillMaxWidth()
            .testTag("light_card_${entity.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Tap header to toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = entity.isAvailable, onClick = onToggle)
                    .testTag("light_tap_toggle_${entity.id}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isOn) JarvisGold.copy(alpha = 0.2f) else JarvisSurface)
                            .border(1.dp, accent, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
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
                    checked = isOn,
                    onCheckedChange = { onToggle() },
                    enabled = entity.isAvailable,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = JarvisGoldLight,
                        checkedTrackColor = JarvisGold.copy(alpha = 0.45f),
                        uncheckedThumbColor = JarvisTextMuted,
                        uncheckedTrackColor = JarvisSurface
                    ),
                    modifier = Modifier.testTag("switch_${entity.id}")
                )
            }

            // Brightness Slider
            if (entity.supportsBrightness) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "BRIGHTNESS",
                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextSecondary, fontSize = 9.sp)
                        )
                        Text(
                            text = "${sliderBrightness.toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        )
                    }
                    Slider(
                        value = sliderBrightness,
                        onValueChange = { sliderBrightness = it },
                        onValueChangeFinished = { onBrightnessChange(sliderBrightness.toInt()) },
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisGoldLight,
                            activeTrackColor = JarvisGold,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brightness_slider_${entity.id}")
                    )
                }
            }

            // Color Temperature Slider (if supported)
            if (entity.supportsColorTemp) {
                val minK = entity.minColorTempKelvin.toFloat()
                val maxK = entity.maxColorTempKelvin.coerceAtLeast(entity.minColorTempKelvin + 500).toFloat()
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "COLOR TEMPERATURE",
                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextSecondary, fontSize = 9.sp)
                        )
                        Text(
                            text = "${sliderKelvin.toInt()}K",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        )
                    }
                    Slider(
                        value = sliderKelvin.coerceIn(minK, maxK),
                        onValueChange = { sliderKelvin = it },
                        onValueChangeFinished = { onColorTempChange(sliderKelvin.toInt()) },
                        valueRange = minK..maxK,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisCyanLight,
                            activeTrackColor = JarvisCyan,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kelvin_slider_${entity.id}")
                    )
                }
            }

            // Color Hue Slider + Swatches (if supported)
            if (entity.supportsColor) {
                val previewColor = Color.hsv(sliderHue, 0.85f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "COLOR",
                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextSecondary, fontSize = 9.sp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(190f, 38f, 0f, 275f, 120f).forEach { swatchHue ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color.hsv(swatchHue, 0.9f, 1f))
                                        .border(1.dp, JarvisBorderMuted, CircleShape)
                                        .clickable {
                                            sliderHue = swatchHue
                                            onColorChange(swatchHue)
                                        }
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(previewColor)
                            )
                        }
                    }
                    Slider(
                        value = sliderHue,
                        onValueChange = { sliderHue = it },
                        onValueChangeFinished = { onColorChange(sliderHue) },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = previewColor,
                            activeTrackColor = previewColor,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("color_slider_${entity.id}")
                    )
                }
            }
        }
    }
}
