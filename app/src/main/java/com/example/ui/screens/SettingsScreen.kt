package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JarvisPersona
import com.example.data.PluginConnectionState
import com.example.data.SmartHomePluginType
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.components.personaAccentColor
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
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import java.util.Locale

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

    val activePersona by viewModel.persona.collectAsState()
    val voicePitch by viewModel.voicePitch.collectAsState()
    val voiceRate by viewModel.voiceRate.collectAsState()
    val permitPhoneNumber by viewModel.permitPhoneNumber.collectAsState()

    var phoneInput by remember(permitPhoneNumber) { mutableStateOf(permitPhoneNumber) }
    var phoneSaveSuccess by remember { mutableStateOf(false) }

    var keyInput by remember(currentApiKey) { mutableStateOf(currentApiKey) }
    var isKeyVisible by remember { mutableStateOf(false) }
    var repoInput by remember(githubRepo) { mutableStateOf(githubRepo) }

    var pluginBaseUrl by remember(smartHomeState.activePluginConfig.baseUrl) {
        mutableStateOf(smartHomeState.activePluginConfig.baseUrl)
    }
    var pluginToken by remember(smartHomeState.activePluginConfig.token) {
        mutableStateOf(smartHomeState.activePluginConfig.token)
    }
    var isPluginTokenVisible by remember { mutableStateOf(false) }

    val availableModels = listOf(
        "gemini-2.5-flash" to "Recommended — Lowest Latency & Multimodal",
        "gemini-2.5-pro" to "Complex Reasoning & Deep Analysis",
        "gemini-2.0-flash" to "Fast Conversational Assistant"
    )

    fun openBrowserUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Cannot open URL: $url", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(12.dp)
            .testTag("settings_screen"),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = JarvisCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "STARK SYSTEM SETTINGS",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            )
                        }
                        Text(
                            text = "ENCRYPTED API KEY, VOICES, HOME ASSISTANT & OTA UPDATES",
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
                            .background(if (currentApiKey.isNotBlank()) JarvisGreen.copy(alpha = 0.2f) else JarvisRed.copy(alpha = 0.2f))
                            .border(
                                1.dp,
                                if (currentApiKey.isNotBlank()) JarvisGreen else JarvisRed,
                                CutCornerShape(4.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (currentApiKey.isNotBlank()) "ENCRYPTED KEY" else "KEY NOT SET",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (currentApiKey.isNotBlank()) JarvisGreen else JarvisRed,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // SECTION 1: ENCRYPTED GEMINI API KEY MANAGEMENT
        item {
            HudCard(
                borderColor = JarvisGold,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                text = "GEMINI API KEY (ENCRYPTED)",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Text(
                            text = if (currentApiKey.isNotBlank()) "AES-256 SAVED" else "REQUIRED FOR AI",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (currentApiKey.isNotBlank()) JarvisGreen else JarvisGoldLight,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }

                    Text(
                        text = "No API key is hardcoded in this app. Your key is stored encrypted in Android EncryptedSharedPreferences and can be updated or deleted anytime.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    )

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("Gemini API Key (AIza...)", fontSize = 11.sp) },
                        placeholder = { Text("Paste your Google AI Studio API key") },
                        singleLine = true,
                        visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { isKeyVisible = !isKeyVisible },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isKeyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (isKeyVisible) "Hide Key" else "Show Key",
                                    tint = JarvisCyanLight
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (keyInput.isNotBlank()) {
                                    viewModel.setUserApiKey(keyInput)
                                    Toast.makeText(context, "API Key encrypted and saved.", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.openApiKeyDialog()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_api_key_btn"),
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisDarkBg
                            )
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (keyInput.isNotBlank()) "SAVE KEY" else "PROMPT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        if (currentApiKey.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    keyInput = ""
                                    viewModel.deleteUserApiKey()
                                    Toast.makeText(context, "Encrypted API key deleted.", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("delete_api_key_btn"),
                                shape = CutCornerShape(4.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisRed),
                                border = BorderStroke(1.dp, JarvisRed.copy(alpha = 0.7f))
                            ) {
                                Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("DELETE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { openBrowserUrl("https://aistudio.google.com/app/apikey") },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                            border = BorderStroke(1.dp, JarvisBorderMuted)
                        ) {
                            Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("GET KEY", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // SECTION 2: SWITCHABLE VOICES & PERSONAS (JARVIS / FRIDAY / ULTRON)
        item {
            HudCard(
                borderColor = personaAccentColor(activePersona),
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = personaAccentColor(activePersona),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "VOICE & AI PERSONAS",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Text(
                            text = "SPOKEN TTS ONLY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }

                    Text(
                        text = "Each persona configures both its spoken Text-to-Speech pitch & speed and its Gemini system personality.",
                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                    )

                    JarvisPersona.entries.forEach { persona ->
                        val isSelected = activePersona == persona
                        val accent = personaAccentColor(persona)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(4.dp))
                                .background(if (isSelected) accent.copy(alpha = 0.2f) else JarvisSurface)
                                .border(1.dp, if (isSelected) accent else JarvisBorderMuted, CutCornerShape(4.dp))
                                .clickable { viewModel.setPersona(persona) }
                                .padding(10.dp)
                                .testTag("voice_persona_${persona.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${persona.title} — ${persona.subtitle}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = if (isSelected) accent else JarvisTextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    )
                                    Text(
                                        text = "${persona.description} (Pitch ${persona.defaultPitch}x, Speed ${persona.defaultRate}x)",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = JarvisTextSecondary,
                                            fontSize = 10.sp
                                        )
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.previewPersona(persona) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(JarvisDarkBg)
                                        .border(1.dp, if (isSelected) accent else JarvisBorderMuted, CircleShape)
                                        .testTag("preview_persona_${persona.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Preview ${persona.shortLabel}",
                                        tint = if (isSelected) accent else JarvisTextMuted
                                    )
                                }
                            }
                        }
                    }

                    // Pitch Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "VOCAL PITCH",
                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", voicePitch),
                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisCyanLight, fontFamily = FontFamily.Monospace)
                        )
                    }
                    Slider(
                        value = voicePitch,
                        onValueChange = { viewModel.updateVoicePitchAndRate(it, voiceRate) },
                        valueRange = 0.45f..1.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = JarvisCyanLight,
                            activeTrackColor = JarvisCyan,
                            inactiveTrackColor = JarvisSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Rate Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SPEECH SPEED",
                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", voiceRate),
                            style = MaterialTheme.typography.labelSmall.copy(color = JarvisGoldLight, fontFamily = FontFamily.Monospace)
                        )
                    }
                    Slider(
                        value = voiceRate,
                        onValueChange = { viewModel.updateVoicePitchAndRate(voicePitch, it) },
                        valueRange = 0.65f..1.45f,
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

        // SECTION 3: GEMINI MODEL MATRIX
        item {
            HudCard(
                borderColor = JarvisCyan,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

                    availableModels.forEach { (modelId, desc) ->
                        val isSelected = selectedModel == modelId
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(4.dp))
                                .background(if (isSelected) JarvisCyan.copy(alpha = 0.2f) else JarvisSurface)
                                .border(1.dp, if (isSelected) JarvisCyan else JarvisBorderMuted, CutCornerShape(4.dp))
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
                                            fontFamily = FontFamily.Monospace
                                        )
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 10.sp)
                                    )
                                }
                                if (isSelected) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Active", tint = JarvisCyan)
                                }
                            }
                        }
                    }
                }
            }
        }

        // SECTION 4: HOME ASSISTANT SMART HOME CONFIG
        item {
            val cfgState = smartHomeState.activePluginConfig.connectionState
            val stateColor = when (cfgState) {
                PluginConnectionState.CONNECTED -> JarvisGreen
                PluginConnectionState.OFFLINE -> JarvisRed
                else -> JarvisGoldLight
            }

            HudCard(
                borderColor = JarvisGold,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Sensors, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "HOME ASSISTANT BRIDGE",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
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

                    OutlinedTextField(
                        value = pluginBaseUrl,
                        onValueChange = { pluginBaseUrl = it },
                        label = { Text("Home Assistant Server URL", fontSize = 11.sp) },
                        placeholder = { Text("http://homeassistant.local:8123") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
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

                    OutlinedTextField(
                        value = pluginToken,
                        onValueChange = { pluginToken = it },
                        label = { Text("Long-Lived Access Token", fontSize = 11.sp) },
                        singleLine = true,
                        visualTransformation = if (isPluginTokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { isPluginTokenVisible = !isPluginTokenVisible },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isPluginTokenVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle Token",
                                    tint = JarvisTextMuted
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveAndConnectHomeAssistant(
                                    baseUrl = pluginBaseUrl,
                                    token = pluginToken,
                                    pluginType = SmartHomePluginType.HOME_ASSISTANT
                                )
                            },
                            enabled = !isTestingPlugin && pluginBaseUrl.isNotBlank() && pluginToken.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisDarkBg)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CONNECT BRIDGE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        OutlinedButton(
                            onClick = { viewModel.setTab(1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                            border = BorderStroke(1.dp, JarvisBorderMuted)
                        ) {
                            Text("SMART HOME", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // SECTION 5: IN-APP FIRMWARE UPDATES
        item {
            HudCard(
                borderColor = if (updateInfo?.hasUpdate == true) JarvisGold else JarvisCyan,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            text = "v1.0",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = repoInput,
                            onValueChange = { repoInput = it },
                            label = { Text("GitHub Repository (owner/repo)", fontSize = 11.sp) },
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

                        Button(
                            onClick = {
                                viewModel.setGithubRepo(repoInput)
                                viewModel.checkForUpdates(manual = true)
                            },
                            enabled = !isCheckingUpdate,
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisDarkBg),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("check_update_btn")
                        ) {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(color = JarvisDarkBg, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("CHECK", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }

                    if (!updateError.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(4.dp))
                                .background(JarvisRed.copy(alpha = 0.15f))
                                .border(1.dp, JarvisRed, CutCornerShape(4.dp))
                                .padding(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = JarvisRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Update Notice: $updateError", style = MaterialTheme.typography.bodySmall.copy(color = JarvisGoldLight, fontSize = 11.sp))
                            }
                        }
                    }

                    updateInfo?.let { info ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CutCornerShape(6.dp))
                                .background(if (info.hasUpdate) JarvisGold.copy(alpha = 0.12f) else JarvisCyan.copy(alpha = 0.08f))
                                .border(1.dp, if (info.hasUpdate) JarvisGold else JarvisCyanDark, CutCornerShape(6.dp))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (info.hasUpdate) Icons.Default.CloudDownload else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (info.hasUpdate) JarvisGoldLight else JarvisGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (info.hasUpdate) "NEW VERSION: ${info.latestVersion}" else "UP TO DATE (${info.currentVersion})",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = if (info.hasUpdate) JarvisGoldLight else JarvisGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (info.downloadApkUrl != null) {
                                        Button(
                                            onClick = { openBrowserUrl(info.downloadApkUrl) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("download_update_apk_btn"),
                                            shape = CutCornerShape(4.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (info.hasUpdate) JarvisGold else JarvisCyan,
                                                contentColor = JarvisDarkBg
                                            )
                                        ) {
                                            Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("DOWNLOAD APK", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { openBrowserUrl(info.releaseUrl) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        shape = CutCornerShape(4.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                                        border = BorderStroke(1.dp, JarvisBorderMuted)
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

        // SECTION 6: SECURITY PERMIT PHONE CALL PROTOCOL
        item {
            HudCard(
                borderColor = JarvisGold,
                backgroundColor = JarvisPanelBgSemi
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Call, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SECURITY PERMIT CALL PROTOCOL",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        )
                    }

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Permit Verification Mobile Number", fontSize = 11.sp) },
                        placeholder = { Text("+13105550199") },
                        singleLine = true,
                        leadingIcon = { Icon(imageVector = Icons.Default.Phone, contentDescription = null, tint = JarvisGold) },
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
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisDarkBg),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SAVE NUMBER", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        Button(
                            onClick = { viewModel.callPhoneForPermit("MANUAL PERMIT TEST") },
                            shape = CutCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisDarkBg),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("call_permit_btn")
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("TEST CALL", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    if (phoneSaveSuccess) {
                        Text(
                            text = "Permit phone number saved.",
                            style = MaterialTheme.typography.bodySmall.copy(color = JarvisGreen, fontSize = 11.sp)
                        )
                    }
                }
            }
        }
    }
}
