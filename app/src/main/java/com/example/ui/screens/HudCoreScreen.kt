package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.ChatMessage
import com.example.data.JarvisPersona
import com.example.data.MessageSender
import com.example.ui.JarvisViewModel
import com.example.ui.components.ArcReactorVisualizer
import com.example.ui.components.HudCard
import com.example.ui.components.TypingTerminalText
import com.example.ui.components.VoicePersonaBar
import com.example.ui.components.personaAccentColor
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisPanelBg
import com.example.ui.theme.JarvisPanelBgSemi
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

@Composable
fun HudCoreScreen(
    viewModel: JarvisViewModel,
    onNavigateToScanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsState()
    val activePersona by viewModel.persona.collectAsState()
    val isListening by viewModel.isListening.collectAsState()
    val isSpeaking by viewModel.isSpeaking.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val audioLevel by viewModel.audioLevel.collectAsState()
    val recognizedText by viewModel.recognizedText.collectAsState()
    val speechError by viewModel.speechError.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val accent = personaAccentColor(activePersona)

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleVoiceListening()
        }
    }

    fun handleMicClick() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            viewModel.toggleVoiceListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val quickPrompts = listOf(
        "Turn on lights",
        "Turn off lights",
        "Mute TV",
        "Run diagnostic check",
        "Suit status report",
        "Bitcoin & Market Index",
        "Call phone for permit"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .imePadding()
            .testTag("hud_core_screen")
    ) {
        val isTwoPane = maxWidth >= 720.dp
        val reactorSize = if (isTwoPane) {
            minOf(maxHeight * 0.42f, maxWidth * 0.24f).coerceIn(130.dp, 220.dp)
        } else {
            minOf(maxHeight * 0.23f, maxWidth * 0.42f).coerceIn(112.dp, 175.dp)
        }

        if (isTwoPane) {
            // Tablet / TV / Foldable Side-by-Side Layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .background(Brush.verticalGradient(listOf(JarvisPanelBg, JarvisDarkBg)))
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ArcReactorVisualizer(
                        size = reactorSize,
                        activePersona = activePersona,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isThinking = isThinking,
                        audioLevel = audioLevel,
                        onClick = { handleMicClick() }
                    )

                    ReactorStatusText(
                        activePersona = activePersona,
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isThinking = isThinking,
                        recognizedText = recognizedText,
                        speechError = speechError
                    )

                    Text(
                        text = "LIVE VOICE PERSONA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisGoldLight,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            fontSize = 10.sp
                        )
                    )

                    VoicePersonaBar(
                        activePersona = activePersona,
                        onSelectPersona = { viewModel.setPersona(it, speakConfirmation = true) }
                    )

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickPrompts) { prompt ->
                            QuickPromptChip(
                                prompt = prompt,
                                onClick = { viewModel.sendUserMessage(prompt) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                ) {
                    DialogueAndInputColumn(
                        messages = messages,
                        activePersona = activePersona,
                        isThinking = isThinking,
                        isListening = isListening,
                        textInput = textInput,
                        onTextInputChange = { textInput = it },
                        listState = listState,
                        onNavigateToScanner = onNavigateToScanner,
                        onSend = {
                            val text = textInput.trim()
                            textInput = ""
                            viewModel.sendUserMessage(text)
                        },
                        onMicClick = { handleMicClick() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            // Phone / Compact Vertical Layout
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(JarvisPanelBg, JarvisDarkBg)))
                        .padding(top = 6.dp, bottom = 8.dp, start = 12.dp, end = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ArcReactorVisualizer(
                            size = reactorSize,
                            activePersona = activePersona,
                            isListening = isListening,
                            isSpeaking = isSpeaking,
                            isThinking = isThinking,
                            audioLevel = audioLevel,
                            onClick = { handleMicClick() }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        ReactorStatusText(
                            activePersona = activePersona,
                            isListening = isListening,
                            isSpeaking = isSpeaking,
                            isThinking = isThinking,
                            recognizedText = recognizedText,
                            speechError = speechError
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Live Voice Selector Bar right on Main Screen
                        VoicePersonaBar(
                            activePersona = activePersona,
                            onSelectPersona = { viewModel.setPersona(it, speakConfirmation = true) }
                        )
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(quickPrompts) { prompt ->
                        QuickPromptChip(
                            prompt = prompt,
                            onClick = { viewModel.sendUserMessage(prompt) }
                        )
                    }
                }

                DialogueAndInputColumn(
                    messages = messages,
                    activePersona = activePersona,
                    isThinking = isThinking,
                    isListening = isListening,
                    textInput = textInput,
                    onTextInputChange = { textInput = it },
                    listState = listState,
                    onNavigateToScanner = onNavigateToScanner,
                    onSend = {
                        val text = textInput.trim()
                        textInput = ""
                        viewModel.sendUserMessage(text)
                    },
                    onMicClick = { handleMicClick() },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ReactorStatusText(
    activePersona: JarvisPersona,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    recognizedText: String,
    speechError: String?
) {
    val accent = personaAccentColor(activePersona)
    val statusText = when {
        isListening -> "LISTENING TO VOICE COMMAND..."
        isSpeaking -> "${activePersona.title} VOCALIZING..."
        isThinking -> "PROCESSING NEURAL QUERY..."
        else -> "TAP REACTOR OR MIC TO SPEAK"
    }
    val statusColor = when {
        isListening -> JarvisGold
        isSpeaking -> accent
        isThinking -> JarvisGoldLight
        else -> JarvisTextMuted
    }

    Text(
        text = statusText,
        style = MaterialTheme.typography.labelMedium.copy(
            color = statusColor,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        ),
        textAlign = TextAlign.Center
    )

    if (isListening && recognizedText.isNotBlank()) {
        Text(
            text = "\"$recognizedText\"",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = JarvisGoldLight,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            ),
            modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp),
            textAlign = TextAlign.Center
        )
    }

    if (!speechError.isNullOrBlank()) {
        Text(
            text = speechError,
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisGoldLight,
                fontSize = 10.sp
            ),
            modifier = Modifier.padding(top = 2.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuickPromptChip(
    prompt: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(CutCornerShape(4.dp))
            .background(JarvisSurface)
            .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = prompt.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisCyanLight,
                letterSpacing = 0.8.sp,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}

@Composable
private fun DialogueAndInputColumn(
    messages: List<ChatMessage>,
    activePersona: JarvisPersona,
    isThinking: Boolean,
    isListening: Boolean,
    textInput: String,
    onTextInputChange: (String) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onNavigateToScanner: () -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = personaAccentColor(activePersona)

    Column(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                MessageBubble(message = message, activePersona = activePersona)
            }

            if (isThinking) {
                item {
                    ThinkingIndicator()
                }
            }
        }

        Surface(
            color = JarvisPanelBgSemi,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateToScanner,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CutCornerShape(6.dp))
                        .background(JarvisSurface)
                        .border(1.dp, JarvisBorderMuted, CutCornerShape(6.dp))
                        .testTag("scanner_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Tactical Scanner",
                        tint = JarvisCyan
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedTextField(
                    value = textInput,
                    onValueChange = onTextInputChange,
                    placeholder = {
                        Text(
                            text = "Command ${activePersona.title}...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = JarvisTextMuted,
                                fontSize = 13.sp
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hud_text_input"),
                    shape = CutCornerShape(6.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = JarvisBorderMuted,
                        focusedTextColor = JarvisTextPrimary,
                        unfocusedTextColor = JarvisTextPrimary,
                        focusedContainerColor = JarvisSurface,
                        unfocusedContainerColor = JarvisSurface
                    ),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = JarvisTextPrimary,
                        fontSize = 13.sp
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.width(8.dp))

                if (textInput.isNotBlank()) {
                    IconButton(
                        onClick = onSend,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(accent)
                            .testTag("hud_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Command",
                            tint = JarvisDarkBg
                        )
                    }
                } else {
                    IconButton(
                        onClick = onMicClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isListening) JarvisGold else accent)
                            .border(
                                2.dp,
                                if (isListening) JarvisGoldLight else JarvisCyanLight,
                                CircleShape
                            )
                            .testTag("hud_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicNone,
                            contentDescription = "Voice Input",
                            tint = JarvisDarkBg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    activePersona: JarvisPersona
) {
    val isAi = message.sender == MessageSender.JARVIS
    val isSystem = message.sender == MessageSender.SYSTEM
    val accent = personaAccentColor(activePersona)

    val alignment = if (isAi || isSystem) Alignment.Start else Alignment.End
    val borderColor = when {
        isSystem -> JarvisGold
        isAi -> accent
        else -> JarvisBorderMuted
    }
    val headerTitle = when {
        isSystem -> "SYS // DIRECTIVE"
        isAi -> "${activePersona.title} // AI RESPONSE"
        else -> "OPERATOR // COMMAND"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        HudCard(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 640.dp)
                .testTag("chat_card_${message.id}"),
            borderColor = borderColor,
            backgroundColor = if (isAi) JarvisPanelBgSemi else JarvisSurface
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isAi) accent else JarvisGoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        )
                    )

                    if (message.telemetryTag != null) {
                        Text(
                            text = "[${message.telemetryTag}]",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisTextMuted,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (isAi) {
                    TypingTerminalText(text = message.text)
                } else {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = JarvisTextPrimary,
                            lineHeight = 22.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ThinkingIndicator() {
    HudCard(
        modifier = Modifier
            .fillMaxWidth(0.8f)
            .widthIn(max = 420.dp),
        borderColor = JarvisGoldLight
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = JarvisGoldLight,
                strokeWidth = 2.dp
            )
            Text(
                text = "ACCESSING STARK NEURAL CORES...",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisGoldLight,
                    letterSpacing = 1.sp,
                    fontSize = 10.sp
                )
            )
        }
    }
}
