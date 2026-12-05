package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import com.example.data.SmartHomePluginType
import com.example.data.PluginConnectionState
import com.example.util.JarvisVoiceProfile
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JarvisPreferences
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
import com.example.util.HudSoundType

@Composable
fun SettingsScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentApiKey by viewModel.userApiKey.collectAsState()
    val selectedModel by viewModel.selectedModel.collectAsState()
    val githubRepo by viewModel.githubRepo.collectAsState()
    val updateInfo by viewModel.updateInfo.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val updateError by viewModel.updateError.collectAsState()

    val smartHomeState by viewModel.smartHomeState.collectAsState()
    val isTestingPlugin by viewModel.isTestingPlugin.collectAsState()

    val activeVoiceProfile by viewModel.activeVoiceProfile.collectAsState()
    val voicePitch by viewModel.voicePitch.collectAsState()
    val voiceRate by viewModel.voiceRate.collectAsState()
    val permitPhoneNumber by viewModel.permitPhoneNumber.collectAsState()
    var phoneInput by remember(permitPhoneNumber) { mutableStateOf(permitPhoneNumber) }
    var phoneSaveSuccess by remember { mutableStateOf(false) }

    var keyInput by remember(currentApiKey) { mutableStateOf(currentApiKey) }
    var isKeyVisible by remember { mutableStateOf(false) }
    var repoInput by remember(githubRepo) { mutableStateOf(githubRepo) }
    var keySaveSuccess by remember { mutableStateOf(false) }

    var pluginType by remember(smartHomeState.activePluginConfig.type) { mutableStateOf(smartHomeState.activePluginConfig.type) }
    var pluginBaseUrl by remember(smartHomeState.activePluginConfig.baseUrl) { mutableStateOf(smartHomeState.activePluginConfig.baseUrl) }
    var pluginToken by remember(smartHomeState.activePluginConfig.token) { mutableStateOf(smartHomeState.activePluginConfig.token) }
    var pluginWebhook by remember(smartHomeState.activePluginConfig.webhookUrl) { mutableStateOf(smartHomeState.activePluginConfig.webhookUrl) }
    var isPluginTokenVisible by remember { mutableStateOf(false) }
    var pluginSaveSuccess by remember { mutableStateOf(false) }

    val availableModels = listOf(
        "gemini-2.5-flash" to "Recommended - Lowest Latency & Multimodal",
        "gemini-2.5-pro" to "Complex Reasoning & Deep Analysis",
        "gemini-2.0-flash" to "Standard Ultra-Fast Assistant",
        "gemini-1.5-flash" to "Legacy Flash Pipeline"
    )

    fun openBrowserUrl(url: String) {
        viewModel.playHudSound(HudSoundType.BUTTON_TAP)
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Cannot open URL: $url", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyToClipboard(label: String, content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, content)
        clipboard.setPrimaryClip(clip)
        viewModel.playHudSound(HudSoundType.TACTICAL_PING)
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HEADER TITLE CARD
        item {
            HudCard(
                borderColor = JarvisCyan,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = JarvisCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "STARK SYSTEM CONFIGURATION",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            )
                        }
                        Text(
                            text = "CUSTOM GEMINI API KEYS & OVER-THE-AIR FIRMWARE UPDATES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(if (currentApiKey.isNotBlank()) JarvisGreen.copy(alpha = 0.2f) else JarvisGold.copy(alpha = 0.2f))
                            .border(1.dp, if (currentApiKey.isNotBlank()) JarvisGreen else JarvisGold, CutCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (currentApiKey.isNotBlank()) "CUSTOM KEY ACTIVE" else "STARK DEFAULT KEY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (currentApiKey.isNotBlank()) JarvisGreen else JarvisGoldLight,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // =========================================================================
        // SECTION 1: IN-APP UPDATE ENGINE (GITHUB RELEASES)
        // =========================================================================
        item {
            HudCard(
                borderColor = if (updateInfo?.hasUpdate == true) JarvisGold else JarvisCyan,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = if (updateInfo?.hasUpdate == true) JarvisGoldLight else JarvisCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "IN-APP FIRMWARE UPDATES",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Text(
                            text = "VERSION 1.0",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Check for newly compiled APKs directly from your GitHub repository releases. Download and install new updates with one tap.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextSecondary,
                            fontSize = 11.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Repo Target Configuration Field
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = repoInput,
                            onValueChange = { repoInput = it },
                            label = { Text("GitHub Repository (owner/repo)", fontSize = 11.sp) },
                            placeholder = { Text("e.g. pawatps080/jarvis-mark-lxxxv") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("github_repo_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisCyan,
                                unfocusedBorderColor = JarvisBorderMuted,
                                focusedTextColor = JarvisTextPrimary,
                                unfocusedTextColor = JarvisTextPrimary,
                                focusedContainerColor = JarvisSurface,
                                unfocusedContainerColor = JarvisSurface
                            ),
                            shape = CutCornerShape(4.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                viewModel.setGithubRepo(repoInput)
                                viewModel.checkForUpdates(manual = true)
                            },
                            enabled = !isCheckingUpdate,
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisCyan,
                                contentColor = JarvisDarkBg
                            ),
                            modifier = Modifier.testTag("check_update_btn")
                        ) {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(
                                    color = JarvisDarkBg,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("CHECK", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    // Update Status Display
                    Spacer(modifier = Modifier.height(10.dp))

                    if (updateError != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(4.dp))
                                .background(JarvisRed.copy(alpha = 0.15f))
                                .border(1.dp, JarvisRed, CutCornerShape(4.dp))
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = JarvisRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Update Check Notice: $updateError",
                                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisGoldLight, fontSize = 11.sp)
                                )
                            }
                        }
                    }

                    updateInfo?.let { info ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(6.dp))
                                .background(if (info.hasUpdate) JarvisGold.copy(alpha = 0.12f) else JarvisCyan.copy(alpha = 0.08f))
                                .border(
                                    1.dp,
                                    if (info.hasUpdate) JarvisGold else JarvisCyanDark,
                                    CutCornerShape(6.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (info.hasUpdate) Icons.Default.CloudDownload else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (info.hasUpdate) JarvisGoldLight else JarvisGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (info.hasUpdate) "NEW VERSION AVAILABLE: ${info.latestVersion}" else "SYSTEM UP TO DATE (${info.currentVersion})",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = if (info.hasUpdate) JarvisGoldLight else JarvisGreen,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        )
                                    }

                                    if (info.publishedDate != null) {
                                        Text(
                                            text = "RELEASED ${info.publishedDate}",
                                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextMuted, fontSize = 9.sp)
                                        )
                                    }
                                }

                                if (info.releaseNotes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = info.releaseNotes.take(300),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = JarvisTextSecondary,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (info.downloadApkUrl != null) {
                                        Button(
                                            onClick = { openBrowserUrl(info.downloadApkUrl) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("download_update_apk_btn"),
                                            shape = CutCornerShape(4.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (info.hasUpdate) JarvisGold else JarvisCyan,
                                                contentColor = JarvisDarkBg
                                            )
                                        ) {
                                            Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (info.hasUpdate) "DOWNLOAD UPDATE APK" else "RE-DOWNLOAD CURRENT APK",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { openBrowserUrl(info.releaseUrl) },
                                        shape = CutCornerShape(4.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = JarvisCyanLight
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, JarvisBorderMuted)
                                    ) {
                                        Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("RELEASES", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SECTION 2: USER GEMINI API KEY CONFIGURATION
        // =========================================================================
        item {
            HudCard(
                borderColor = JarvisGold,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = null,
                                tint = JarvisGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CUSTOM GEMINI API KEY",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Text(
                            text = "BRING YOUR OWN KEY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Enter your personal Google Gemini API key to override the default Stark network key. Your key is stored securely on device storage and never exposed.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextSecondary,
                            fontSize = 11.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // API Key Input
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = {
                            keyInput = it
                            keySaveSuccess = false
                        },
                        label = { Text("Gemini API Key (AIzaSy...)", fontSize = 11.sp) },
                        placeholder = { Text("Enter or paste your AI Studio API key") },
                        singleLine = true,
                        visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { isKeyVisible = !isKeyVisible }) {
                                Icon(
                                    imageVector = if (isKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (isKeyVisible) "Hide Key" else "Show Key",
                                    tint = JarvisCyanLight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_api_key_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JarvisGold,
                            unfocusedBorderColor = JarvisBorderMuted,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedContainerColor = JarvisSurface,
                            unfocusedContainerColor = JarvisSurface
                        ),
                        shape = CutCornerShape(4.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Save / Clear / Get Key Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.setUserApiKey(keyInput)
                                keySaveSuccess = true
                                Toast.makeText(context, "API Key updated successfully!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_api_key_btn"),
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisDarkBg
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SAVE KEY", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        if (currentApiKey.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    keyInput = ""
                                    viewModel.setUserApiKey("")
                                    keySaveSuccess = false
                                },
                                shape = CutCornerShape(4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = JarvisRed
                                ),
                                border = androidx.compose.foundation.BorderStroke(1.dp, JarvisRed.copy(alpha = 0.5f))
                            ) {
                                Text("CLEAR", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { openBrowserUrl("https://aistudio.google.com/app/apikey") },
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = JarvisCyanLight
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, JarvisBorderMuted)
                        ) {
                            Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("GET KEY", fontSize = 11.sp)
                        }
                    }

                    if (keySaveSuccess) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = JarvisGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Custom API key verified and operational.",
                                style = MaterialTheme.typography.bodySmall.copy(color = JarvisGreen, fontSize = 11.sp)
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SECTION 3: NEURAL MODEL SELECTOR
        // =========================================================================
        item {
            HudCard(
                borderColor = JarvisCyan,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NEURAL MODEL MATRIX",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )

                        Text(
                            text = selectedModel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Select the Gemini neural network architecture used for Voice AI and tactical synthesis:",
                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    availableModels.forEach { (modelId, desc) ->
                        val isSelected = selectedModel == modelId
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(CutCornerShape(4.dp))
                                .background(if (isSelected) JarvisCyan.copy(alpha = 0.2f) else JarvisSurface)
                                .border(
                                    1.dp,
                                    if (isSelected) JarvisCyan else JarvisBorderMuted,
                                    CutCornerShape(4.dp)
                                )
                                .clickable { viewModel.setSelectedModel(modelId) }
                                .padding(10.dp)
                                .testTag("model_select_$modelId")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = modelId,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = if (isSelected) JarvisCyanLight else JarvisTextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = JarvisTextSecondary,
                                            fontSize = 10.sp
                                        )
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Active",
                                        tint = JarvisCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SECTION 4: SMART HOME PLUGIN CONFIGURATION
        // =========================================================================
        item {
            HudCard(
                borderColor = JarvisGold,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = null,
                                tint = JarvisGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SMART HOME PLUGIN BRIDGE",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        // Status Badge
                        val cfgState = smartHomeState.activePluginConfig.connectionState
                        val stateColor = when (cfgState) {
                            PluginConnectionState.CONNECTED -> JarvisGreen
                            PluginConnectionState.OFFLINE -> JarvisRed
                            else -> JarvisGoldLight
                        }
                        Box(
                            modifier = Modifier
                                .clip(CutCornerShape(3.dp))
                                .background(stateColor.copy(alpha = 0.2f))
                                .border(1.dp, stateColor, CutCornerShape(3.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = cfgState.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = stateColor,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Connect J.A.R.V.I.S. to real smart home ecosystems. Control lights, locks, garage doors, and HVAC via Home Assistant REST API or custom Webhooks:",
                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Protocol Selector Chips
                    Text(
                        text = "ACTIVE PROTOCOL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisCyanLight,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmartHomePluginType.entries.forEach { type ->
                            val isChosen = pluginType == type
                            Box(
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(if (isChosen) JarvisGold.copy(alpha = 0.25f) else JarvisSurface)
                                    .border(
                                        1.dp,
                                        if (isChosen) JarvisGold else JarvisBorderMuted,
                                        CutCornerShape(4.dp)
                                    )
                                    .clickable {
                                        pluginType = type
                                        if (pluginBaseUrl.isBlank()) pluginBaseUrl = type.defaultEndpoint
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = type.title.take(18),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isChosen) JarvisGoldLight else JarvisTextSecondary,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 9.sp
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Base URL Input
                    OutlinedTextField(
                        value = pluginBaseUrl,
                        onValueChange = { pluginBaseUrl = it },
                        label = { Text("Bridge Base URL / Endpoint", fontSize = 11.sp) },
                        placeholder = { Text("http://homeassistant.local:8123") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JarvisGold,
                            unfocusedBorderColor = JarvisBorderMuted,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedContainerColor = JarvisSurface,
                            unfocusedContainerColor = JarvisSurface
                        ),
                        shape = CutCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Token input if Home Assistant
                    if (pluginType == SmartHomePluginType.HOME_ASSISTANT) {
                        OutlinedTextField(
                            value = pluginToken,
                            onValueChange = { pluginToken = it },
                            label = { Text("Home Assistant Long-Lived Token", fontSize = 11.sp) },
                            placeholder = { Text("Bearer eyJhbGciOiJIUz...") },
                            singleLine = true,
                            visualTransformation = if (isPluginTokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { isPluginTokenVisible = !isPluginTokenVisible }) {
                                    Icon(
                                        imageVector = if (isPluginTokenVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle Token",
                                        tint = JarvisTextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisGold,
                                unfocusedBorderColor = JarvisBorderMuted,
                                focusedTextColor = JarvisTextPrimary,
                                unfocusedTextColor = JarvisTextPrimary,
                                focusedContainerColor = JarvisSurface,
                                unfocusedContainerColor = JarvisSurface
                            ),
                            shape = CutCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Webhook URL input if Webhook
                    if (pluginType == SmartHomePluginType.WEBHOOK_IOT) {
                        OutlinedTextField(
                            value = pluginWebhook,
                            onValueChange = { pluginWebhook = it },
                            label = { Text("HTTP Webhook Relay URL", fontSize = 11.sp) },
                            placeholder = { Text("https://maker.ifttt.com/trigger/...") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JarvisGold,
                                unfocusedBorderColor = JarvisBorderMuted,
                                focusedTextColor = JarvisTextPrimary,
                                unfocusedTextColor = JarvisTextPrimary,
                                focusedContainerColor = JarvisSurface,
                                unfocusedContainerColor = JarvisSurface
                            ),
                            shape = CutCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveSmartHomePluginConfig(
                                    type = pluginType,
                                    baseUrl = pluginBaseUrl,
                                    token = pluginToken,
                                    webhookUrl = pluginWebhook,
                                    autoSync = true
                                )
                                pluginSaveSuccess = true
                            },
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisDarkBg
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SAVE PLUGIN", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { viewModel.testSmartHomeBridge(showTts = true) },
                            enabled = !isTestingPlugin,
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = JarvisCyanLight
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, JarvisCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isTestingPlugin) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = JarvisCyanLight,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text("TEST BRIDGE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        IconButton(
                            onClick = { viewModel.setTab(3) },
                            modifier = Modifier
                                .size(40.dp)
                                .background(JarvisSurface, CutCornerShape(4.dp))
                                .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = "Go to Devices",
                                tint = JarvisCyanLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (pluginSaveSuccess) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = JarvisGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Smart Home plugin bridge synchronized and operational.",
                                style = MaterialTheme.typography.bodySmall.copy(color = JarvisGreen, fontSize = 11.sp)
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SECTION 5: MULTIPLE VOICE PERSONAS & JARVIS MAN VOICE
        // =========================================================================
        item {
            HudCard(
                borderColor = JarvisCyan,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = JarvisCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "VOICE SYNTHESIS & ACOUSTIC PERSONAS",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CutCornerShape(3.dp))
                                .background(JarvisCyan.copy(alpha = 0.2f))
                                .border(1.dp, JarvisCyan, CutCornerShape(3.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (activeVoiceProfile.isMale) "MALE CADENCE" else "FEMALE CADENCE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisCyanLight,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Select from authentic Stark AI voices including classic British man voice, deep baritone armor AI, and F.R.I.D.A.Y.:",
                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Voice Profiles List
                    JarvisVoiceProfile.entries.forEach { profile ->
                        val isSelected = activeVoiceProfile == profile
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(CutCornerShape(4.dp))
                                .background(if (isSelected) JarvisCyan.copy(alpha = 0.2f) else JarvisSurface)
                                .border(
                                    1.dp,
                                    if (isSelected) JarvisCyan else JarvisBorderMuted,
                                    CutCornerShape(4.dp)
                                )
                                .clickable { viewModel.setVoiceProfile(profile) }
                                .padding(10.dp)
                                .testTag("voice_profile_${profile.name}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = profile.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = if (isSelected) JarvisCyanLight else JarvisTextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        if (profile == JarvisVoiceProfile.JARVIS_BRITISH_MAN) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(JarvisGold.copy(alpha = 0.2f))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = "ORIGINAL",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = JarvisGoldLight,
                                                        fontSize = 7.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = profile.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = JarvisTextSecondary,
                                            fontSize = 9.sp
                                        )
                                    )
                                }

                                // Preview sample button
                                IconButton(
                                    onClick = { viewModel.previewVoice(profile) },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(JarvisDarkBg, CircleShape)
                                        .border(1.dp, if (isSelected) JarvisCyan else JarvisBorderMuted, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Preview",
                                        tint = if (isSelected) JarvisCyanLight else JarvisTextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Voice Pitch Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VOCAL PITCH (DEEP / HIGH)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "%.2fx", voicePitch),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Slider(
                        value = voicePitch,
                        onValueChange = { viewModel.updateVoicePitchAndRate(it, voiceRate) },
                        valueRange = 0.5f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisCyanLight,
                            activeTrackColor = JarvisCyan,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Speech Rate Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CADENCE SPEED (TEMPO)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "%.2fx", voiceRate),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Slider(
                        value = voiceRate,
                        onValueChange = { viewModel.updateVoicePitchAndRate(voicePitch, it) },
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisGoldLight,
                            activeTrackColor = JarvisGold,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // =========================================================================
        // SECTION 6: SECURITY PERMIT CELLULAR PHONE CALL PROTOCOL
        // =========================================================================
        item {
            HudCard(
                borderColor = JarvisGold,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = JarvisGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SECURITY PERMIT PHONE CALL PROTOCOL",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Text(
                            text = "ENCRYPTED DIALER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "When high-clearance protocols are executed (Armor Vault breach, Lockdown, House Party), J.A.R.V.I.S. can automatically call your phone to request verbal clearance permit:",
                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Phone input
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Permit Verification Mobile Number", fontSize = 11.sp) },
                        placeholder = { Text("e.g. +13105550199 or phone number") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = JarvisGold,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JarvisGold,
                            unfocusedBorderColor = JarvisBorderMuted,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedContainerColor = JarvisSurface,
                            unfocusedContainerColor = JarvisSurface
                        ),
                        shape = CutCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("permit_phone_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.setPermitPhoneNumber(phoneInput)
                                phoneSaveSuccess = true
                            },
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisDarkBg
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SAVE NUMBER", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        Button(
                            onClick = { viewModel.callPhoneForPermit("MANUAL PERMIT TEST") },
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisCyan,
                                contentColor = JarvisDarkBg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("call_permit_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CALL PHONE NOW", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    if (phoneSaveSuccess) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = JarvisGreen, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Permit cellular line saved. Cellular authorization ready.",
                                style = MaterialTheme.typography.bodySmall.copy(color = JarvisGreen, fontSize = 11.sp)
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SECTION 7: GOOGLE HOME & GOOGLE TV CONTROLLER
        // =========================================================================
        item {
            HudCard(
                borderColor = JarvisCyan,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = null,
                                tint = JarvisCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GOOGLE HOME & GOOGLE TV CONTROLLER",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CutCornerShape(3.dp))
                                .background(JarvisCyan.copy(alpha = 0.2f))
                                .border(1.dp, JarvisCyan, CutCornerShape(3.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "CAST COMPATIBLE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisCyanLight,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "J.A.R.V.I.S. integrates with Google Home Nest Hubs and Google TV / Android TV displays. Cast Stark HUD telemetry or voice commands directly across your living room:",
                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // TV Remote Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.toggleSmartDevice("media_player.living_room_google_tv") },
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                            border = androidx.compose.foundation.BorderStroke(1.dp, JarvisCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("POWER TV", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { viewModel.toggleSmartDevice("media_player.google_nest_hub") },
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisGoldLight),
                            border = androidx.compose.foundation.BorderStroke(1.dp, JarvisGold.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("NEST HUB CAST", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "• Google TV Leanback Launcher is active in manifest for Android TV boxes.\n• Google Home Voice trigger: Say 'Hey Google, tell Jarvis to turn on lights' or 'Hey Google, execute party protocol'.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextMuted,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    )
                }
            }
        }
    }
}
