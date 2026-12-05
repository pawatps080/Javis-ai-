package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GoogleHomeState
import com.example.data.GoogleHomeStatus
import com.example.data.PluginConnectionState
import com.example.data.SmartHomePluginConfig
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

@Composable
fun GoogleHomeControlCard(
    googleState: GoogleHomeState,
    onConnectGoogle: () -> Unit,
    onProjectIdChange: (String) -> Unit,
    onSyncGoogleDevices: () -> Unit,
    onLaunchMatterCommissioning: () -> Unit,
    onDisconnectGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var projectIdInput by remember(googleState.deviceAccessProjectId) {
        mutableStateOf(googleState.deviceAccessProjectId)
    }
    var showCloudSteps by remember(googleState.status, googleState.errorMessage) {
        mutableStateOf(
            googleState.status == GoogleHomeStatus.NEEDS_SETUP ||
                !googleState.errorMessage.isNullOrBlank()
        )
    }

    val statusColor = when (googleState.status) {
        GoogleHomeStatus.CONNECTED -> JarvisGreen
        GoogleHomeStatus.ERROR -> JarvisRed
        GoogleHomeStatus.NEEDS_SETUP -> JarvisGoldLight
        GoogleHomeStatus.AUTHORIZING -> JarvisCyanLight
        GoogleHomeStatus.DISCONNECTED -> JarvisTextSecondary
    }

    HudCard(
        borderColor = statusColor,
        backgroundColor = JarvisPanelBgSemi,
        modifier = modifier
            .fillMaxWidth()
            .testTag("google_home_card")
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
                        imageVector = Icons.Default.Home,
                        contentDescription = "Google Home",
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "GOOGLE HOME",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )
                        Text(
                            text = googleState.accountEmail ?: googleState.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = statusColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showCloudSteps = !showCloudSteps },
                    border = BorderStroke(1.dp, JarvisBorderMuted),
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisGoldLight),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("google_cloud_steps_toggle")
                ) {
                    Icon(
                        imageVector = if (showCloudSteps) Icons.Default.ExpandLess else Icons.Default.HelpOutline,
                        contentDescription = "Google Cloud Setup Guide",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SETUP STEPS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (!googleState.errorMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(4.dp))
                        .background(JarvisRed.copy(alpha = 0.14f))
                        .border(1.dp, JarvisRed, CutCornerShape(4.dp))
                        .padding(10.dp)
                        .testTag("google_home_error_banner")
                ) {
                    Text(
                        text = googleState.errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisRed,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    )
                }
            } else if (!googleState.statusMessage.isNullOrBlank()) {
                Text(
                    text = googleState.statusMessage,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = JarvisCyanLight,
                        fontSize = 11.sp
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConnectGoogle,
                    enabled = googleState.status != GoogleHomeStatus.AUTHORIZING,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan,
                        contentColor = JarvisDarkBg
                    ),
                    shape = CutCornerShape(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("connect_with_google_btn")
                ) {
                    if (googleState.status == GoogleHomeStatus.AUTHORIZING) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = JarvisDarkBg,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SIGNING IN...", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (googleState.accessToken.isBlank()) "CONNECT WITH GOOGLE" else "RE-AUTH GOOGLE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onLaunchMatterCommissioning,
                    border = BorderStroke(1.dp, JarvisGold),
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisGoldLight),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("matter_add_device_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = "Add Matter Device",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADD MATTER", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }

            if (googleState.accessToken.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = projectIdInput,
                        onValueChange = {
                            projectIdInput = it
                            onProjectIdChange(it)
                        },
                        label = { Text("Device Access Project ID", fontSize = 11.sp) },
                        placeholder = { Text("00000000-0000-0000-0000-000000000000") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("google_project_id_input"),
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
                        onClick = onSyncGoogleDevices,
                        border = BorderStroke(1.dp, JarvisCyan),
                        shape = CutCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("google_sync_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Sync Google Home", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SYNC", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onDisconnectGoogle,
                    border = BorderStroke(1.dp, JarvisRed.copy(alpha = 0.6f)),
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("google_disconnect_btn")
                ) {
                    Text("DISCONNECT GOOGLE ACCOUNT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Expandable Google Cloud Console Setup Guide
            AnimatedVisibility(visible = showCloudSteps) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(6.dp))
                        .background(JarvisSurface)
                        .border(1.dp, JarvisGold.copy(alpha = 0.55f), CutCornerShape(6.dp))
                        .padding(10.dp)
                        .testTag("google_cloud_setup_guide"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "GOOGLE CLOUD CONSOLE SETUP STEPS",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = JarvisGoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    )
                    Text(
                        text = "1. Open console.cloud.google.com, pick your project, and enable 'Smart Device Management API' (and Home API if enrolled).\n" +
                            "2. Under APIs & Services → OAuth consent screen, add your Google email as a Test User.\n" +
                            "3. Under Credentials → Create OAuth Client ID → Android, paste this Package Name and SHA-1 Fingerprint:\n" +
                            "4. In console.nest.google.com/device-access, create a Project using that OAuth Client ID, then paste the Project ID above.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    )

                    CopyableInfoRow(
                        label = "Package Name",
                        value = googleState.packageName,
                        onCopy = { clipboard.setText(AnnotatedString(googleState.packageName)) },
                        testTag = "copy_package_name_btn"
                    )
                    CopyableInfoRow(
                        label = "SHA-1 Fingerprint",
                        value = googleState.appSha1Fingerprint,
                        onCopy = { clipboard.setText(AnnotatedString(googleState.appSha1Fingerprint)) },
                        testTag = "copy_sha1_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun CopyableInfoRow(
    label: String,
    value: String,
    onCopy: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(4.dp))
            .background(JarvisDarkBg)
            .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisTextMuted,
                    fontSize = 9.sp
                )
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = JarvisCyanLight,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            )
        }
        IconButton(
            onClick = onCopy,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy $label",
                tint = JarvisGoldLight,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun HomeAssistantFallbackCard(
    config: SmartHomePluginConfig,
    isTestingPlugin: Boolean,
    onConnectHa: (baseUrl: String, token: String) -> Unit,
    onSyncHa: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(config.connectionState) {
        mutableStateOf(config.connectionState == PluginConnectionState.CONNECTED)
    }
    var serverUrl by remember(config.baseUrl) { mutableStateOf(config.baseUrl) }
    var accessToken by remember(config.token) { mutableStateOf(config.token) }
    var showToken by remember { mutableStateOf(false) }

    val badgeColor = when (config.connectionState) {
        PluginConnectionState.CONNECTED -> JarvisGreen
        PluginConnectionState.OFFLINE -> JarvisRed
        else -> JarvisGoldLight
    }

    HudCard(
        borderColor = JarvisBorderMuted,
        backgroundColor = JarvisPanelBgSemi,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_assistant_fallback_card")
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
                        imageVector = Icons.Default.Sensors,
                        contentDescription = "Home Assistant Fallback",
                        tint = badgeColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "HOME ASSISTANT (OPTIONAL FALLBACK)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                        Text(
                            text = config.connectionState.label + (config.latencyMs?.let { " • ${it}ms" } ?: ""),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = badgeColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                OutlinedButton(
                    onClick = { expanded = !expanded },
                    border = BorderStroke(1.dp, JarvisBorderMuted),
                    shape = CutCornerShape(6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ha_fallback_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Home Assistant Setup",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (expanded) "HIDE" else "CONFIGURE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Optional local bridge: enter your Home Assistant server URL (e.g. http://192.168.1.50:8123) and a Long-Lived Access Token.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextSecondary,
                            fontSize = 11.sp
                        )
                    )

                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Home Assistant Server URL", fontSize = 11.sp) },
                        placeholder = { Text("http://192.168.1.50:8123") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ha_url_input"),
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

                    OutlinedTextField(
                        value = accessToken,
                        onValueChange = { accessToken = it },
                        label = { Text("Long-Lived Access Token", fontSize = 11.sp) },
                        placeholder = { Text("eyJhbGciOiJIUzI1NiIs...") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showToken = !showToken },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showToken) "Hide Token" else "Show Token",
                                    tint = JarvisCyanLight
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ha_token_input"),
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

                    if (!config.errorMessage.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(4.dp))
                                .background(JarvisRed.copy(alpha = 0.14f))
                                .border(1.dp, JarvisRed, CutCornerShape(4.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = config.errorMessage,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = JarvisRed,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onConnectHa(serverUrl, accessToken) },
                            enabled = !isTestingPlugin && serverUrl.isNotBlank() && accessToken.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ha_connect_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisDarkBg
                            ),
                            shape = CutCornerShape(6.dp)
                        ) {
                            if (isTestingPlugin) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = JarvisDarkBg,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("CONNECTING...", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            } else {
                                Text("CONNECT HA", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = onSyncHa,
                            enabled = !isTestingPlugin && config.token.isNotBlank(),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("ha_refresh_btn"),
                            border = BorderStroke(1.dp, JarvisCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                            shape = CutCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Home Assistant", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SYNC", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
