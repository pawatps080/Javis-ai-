package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.JarvisPersona
import com.example.ui.JarvisViewModel
import com.example.ui.components.ApiKeyPromptDialog
import com.example.ui.components.HudCard
import com.example.ui.components.HudHeader
import com.example.ui.components.HudNavigationRail
import com.example.ui.components.HudNavigationRow
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.SecurityCallPermitDialog
import com.example.ui.components.personaAccentColor
import com.example.ui.screens.DeployHubScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.HudCoreScreen
import com.example.ui.screens.MarketsScreen
import com.example.ui.screens.ProtocolArchiveScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartHomeScreen
import com.example.ui.screens.TacticalScannerScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: JarvisViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                JarvisApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun JarvisApp(
    viewModel: JarvisViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val activePersona by viewModel.persona.collectAsState()
    val deviceTelemetry by viewModel.deviceTelemetry.collectAsState()
    val userApiKey by viewModel.userApiKey.collectAsState()
    val showApiKeyDialog by viewModel.showApiKeyDialog.collectAsState()
    val updateInfo by viewModel.updateInfo.collectAsState()
    val securityCallSession by viewModel.securityCallSession.collectAsState()

    var showPersonaDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = currentTab != 0) {
        viewModel.setTab(0)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val useSideRail = maxWidth >= 600.dp
        val expandedRail = maxWidth >= 960.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = JarvisDarkBg,
            topBar = {
                HudHeader(
                    isMuted = isMuted,
                    onToggleMute = { viewModel.toggleMute() },
                    activePersona = activePersona,
                    onOpenPersonaDialog = { showPersonaDialog = true },
                    onResetProtocols = { viewModel.clearHistory() },
                    batteryPercent = deviceTelemetry.batteryPercent,
                    isCharging = deviceTelemetry.isCharging,
                    onBatteryClick = { viewModel.setTab(6) },
                    onOpenDeployHub = { viewModel.setTab(8) },
                    onOpenApiSettings = {
                        if (updateInfo?.hasUpdate == true) {
                            showUpdateDialog = true
                        } else {
                            viewModel.setTab(9)
                        }
                    },
                    hasCustomApiKey = userApiKey.isNotBlank(),
                    hasUpdateAvailable = updateInfo?.hasUpdate == true
                )
            },
            bottomBar = {
                if (!useSideRail) {
                    HudNavigationRow(
                        selectedTab = currentTab,
                        onTabSelected = { viewModel.setTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(JarvisDarkBg)
            ) {
                if (useSideRail) {
                    HudNavigationRail(
                        selectedTab = currentTab,
                        onTabSelected = { viewModel.setTab(it) },
                        expandedLabels = expandedRail
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(JarvisDarkBg)
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "hud_tab_switch",
                        modifier = Modifier.fillMaxSize()
                    ) { targetTab ->
                        when (targetTab) {
                            0 -> HudCoreScreen(
                                viewModel = viewModel,
                                onNavigateToScanner = { viewModel.setTab(5) }
                            )
                            1 -> SmartHomeScreen(viewModel = viewModel)
                            2 -> TerminalScreen(viewModel = viewModel)
                            3 -> WeatherScreen(viewModel = viewModel)
                            4 -> MarketsScreen(viewModel = viewModel)
                            5 -> TacticalScannerScreen(
                                viewModel = viewModel,
                                onNavigateToCore = { viewModel.setTab(0) }
                            )
                            6 -> DiagnosticsScreen(viewModel = viewModel)
                            7 -> ProtocolArchiveScreen(
                                viewModel = viewModel,
                                onNavigateToCore = { viewModel.setTab(0) }
                            )
                            8 -> DeployHubScreen(viewModel = viewModel)
                            9 -> SettingsScreen(viewModel = viewModel)
                        }
                    }

                    if (showApiKeyDialog) {
                        ApiKeyPromptDialog(
                            initialKey = userApiKey,
                            onSaveKey = { key -> viewModel.submitApiKeyFromDialog(key) },
                            onDismiss = { viewModel.dismissApiKeyDialog() }
                        )
                    }

                    if (showPersonaDialog) {
                        PersonaSelectionDialog(
                            activePersona = activePersona,
                            onSelectPersona = {
                                viewModel.setPersona(it)
                                showPersonaDialog = false
                            },
                            onDismiss = { showPersonaDialog = false }
                        )
                    }

                    if (securityCallSession.isActive) {
                        SecurityCallPermitDialog(
                            session = securityCallSession,
                            onAuthorize = { viewModel.grantSecurityPermit() },
                            onAbort = { viewModel.dismissSecurityCall() }
                        )
                    }

                    if (showUpdateDialog && updateInfo != null) {
                        InAppUpdateDialog(
                            updateInfo = updateInfo!!,
                            onDismiss = { showUpdateDialog = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersonaSelectionDialog(
    activePersona: JarvisPersona,
    onSelectPersona: (JarvisPersona) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        HudCard(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .testTag("persona_dialog"),
            borderColor = JarvisGold
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SELECT VOICE & AI PERSONA",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = JarvisGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = JarvisTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                JarvisPersona.entries.forEach { persona ->
                    val isSelected = activePersona == persona
                    val accent = personaAccentColor(persona)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(vertical = 4.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.2f) else JarvisSurface)
                            .border(
                                1.dp,
                                if (isSelected) accent else JarvisBorderMuted,
                                CutCornerShape(6.dp)
                            )
                            .clickable { onSelectPersona(persona) }
                            .padding(12.dp)
                            .testTag("dialog_persona_${persona.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${persona.title} — ${persona.subtitle}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = if (isSelected) accent else JarvisTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                )
                                Text(
                                    text = persona.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = JarvisTextSecondary,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
