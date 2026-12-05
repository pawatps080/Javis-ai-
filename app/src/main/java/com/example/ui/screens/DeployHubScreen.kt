package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import android.net.Uri
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallDesktop
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppUpdateInfo
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.components.TelemetryPill
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDark
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisGreen
import com.example.ui.theme.JarvisPanelBg
import com.example.ui.theme.JarvisPanelBgSemi
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.util.HudSoundType

enum class TargetPlatform(val title: String, val subtitle: String, val icon: ImageVector) {
    WINDOWS("WINDOWS 10/11", "PC DESKTOP / WSA / EMULATOR", Icons.Default.DesktopWindows),
    LINUX("LINUX", "WAYDROID / UBUNTU / ARCH / DEBIAN", Icons.Default.Terminal),
    ANDROID("ANDROID APK", "PHONE / TABLET / STANDALONE APK", Icons.Default.PhoneAndroid),
    GOOGLE_TV("GOOGLE TV & HOME", "ANDROID TV / CAST / SIDELOAD", Icons.Default.Tv),
    GITHUB("GITHUB DEPLOY", "CI/CD & ONE-COMMAND PUSH", Icons.Default.CloudUpload),
    SCRIPTS("LAUNCHER SCRIPTS", "AUTOMATED RUNNERS & SHORTCUTS", Icons.Default.Code)
}

@Composable
fun DeployHubScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val githubRepo by viewModel.githubRepo.collectAsState()
    val updateInfo by viewModel.updateInfo.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val updateError by viewModel.updateError.collectAsState()
    var selectedPlatform by remember { mutableStateOf(TargetPlatform.ANDROID) }
    var copiedItemMessage by remember { mutableStateOf<String?>(null) }

    fun copyToClipboard(label: String, content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, content)
        clipboard.setPrimaryClip(clip)
        copiedItemMessage = "$label copied to clipboard"
        viewModel.playHudSound(HudSoundType.TACTICAL_PING)
        Toast.makeText(context, "$label copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun shareInstructions(title: String, text: String) {
        viewModel.playHudSound(HudSoundType.BUTTON_TAP)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share $title"))
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .padding(12.dp)
            .testTag("deploy_hub_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Holographic Header Banner
        item {
            HudCard(
                borderColor = JarvisGold,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Devices,
                                contentDescription = null,
                                tint = JarvisGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "STARK CROSS-PLATFORM DEPLOY MATRIX",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.sp
                                )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CutCornerShape(4.dp))
                                .background(JarvisCyan.copy(alpha = 0.2f))
                                .border(1.dp, JarvisCyan, CutCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "3 VERSIONS READY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisCyanLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "J.A.R.V.I.S. is architected to run seamlessly across Windows 10/11, Linux (Waydroid/Debian/Arch/Fedora), and Android devices with unified telemetry and responsive desktop scaling.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextSecondary,
                            lineHeight = 16.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Host Architecture Diagnostics
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val supportedAbis = Build.SUPPORTED_ABIS.joinToString(", ")
                        TelemetryPill(label = "HOST OS", value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", color = JarvisCyan)
                        TelemetryPill(label = "ARCH", value = supportedAbis.take(16), color = JarvisGold)
                        TelemetryPill(label = "DESKTOP MODE", value = "READY", color = JarvisCyanLight)
                    }
                }
            }
        }

        // Platform Switcher Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TargetPlatform.entries.forEach { platform ->
                    val isSelected = selectedPlatform == platform
                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(6.dp))
                            .background(if (isSelected) JarvisCyan.copy(alpha = 0.25f) else JarvisSurface)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) JarvisCyan else JarvisBorderMuted,
                                shape = CutCornerShape(6.dp)
                            )
                            .clickable {
                                viewModel.playHudSound(HudSoundType.BUTTON_TAP)
                                selectedPlatform = platform
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("platform_tab_${platform.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = platform.icon,
                                contentDescription = null,
                                tint = if (isSelected) JarvisCyanLight else JarvisTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = platform.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (isSelected) JarvisCyanLight else JarvisTextSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        // Platform Specific Content
        when (selectedPlatform) {
            TargetPlatform.WINDOWS -> {
                item {
                    WindowsPlatformSection(
                        githubRepo = githubRepo,
                        onCopy = { label, content -> copyToClipboard(label, content) },
                        onShare = { title, text -> shareInstructions(title, text) }
                    )
                }
            }
            TargetPlatform.LINUX -> {
                item {
                    LinuxPlatformSection(
                        onCopy = { label, content -> copyToClipboard(label, content) },
                        onShare = { title, text -> shareInstructions(title, text) }
                    )
                }
            }
            TargetPlatform.ANDROID -> {
                item {
                    AndroidPlatformSection(
                        githubRepo = githubRepo,
                        updateInfo = updateInfo,
                        isCheckingUpdate = isCheckingUpdate,
                        updateError = updateError,
                        onCheckRelease = { viewModel.checkForUpdates(manual = true) },
                        onCopy = { label, content -> copyToClipboard(label, content) },
                        onShare = { title, text -> shareInstructions(title, text) }
                    )
                }
            }
            TargetPlatform.GOOGLE_TV -> {
                item {
                    GoogleTvHomePlatformSection(
                        onCopy = { label, content -> copyToClipboard(label, content) },
                        onShare = { title, text -> shareInstructions(title, text) }
                    )
                }
            }
            TargetPlatform.GITHUB -> {
                item {
                    GitHubPlatformSection(
                        githubRepo = githubRepo,
                        onCopy = { label, content -> copyToClipboard(label, content) },
                        onShare = { title, text -> shareInstructions(title, text) }
                    )
                }
            }
            TargetPlatform.SCRIPTS -> {
                item {
                    LauncherScriptsSection(
                        onCopy = { label, content -> copyToClipboard(label, content) },
                        onShare = { title, text -> shareInstructions(title, text) }
                    )
                }
            }
        }

        // Quick Export Info from AI Studio
        item {
            HudCard(
                borderColor = JarvisCyan.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = JarvisCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HOW TO DOWNLOAD FROM GOOGLE AI STUDIO",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "1. Click the Settings / Three-Dots menu in the top-right corner of Google AI Studio.\n" +
                               "2. Select 'Download Project ZIP' (full source code with Windows/Linux scripts) or 'Generate APK'.\n" +
                               "3. Transfer the generated APK or project to your Windows, Linux, or Android device using the scripts below.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextPrimary,
                            lineHeight = 17.sp,
                            fontSize = 11.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                copyToClipboard(
                                    "ADB Sideload Command",
                                    "adb install -r -d app-release.apk"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisCyanDark,
                                contentColor = JarvisCyanLight
                            ),
                            shape = CutCornerShape(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "COPY ADB CMD", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                shareInstructions(
                                    "JARVIS Cross-Platform Deployment Guide",
                                    """
                                    === JARVIS MARK LXXXV MULTI-PLATFORM DEPLOYMENT ===
                                    Download & run J.A.R.V.I.S. on Windows 10/11, Linux, and Android:
                                    
                                    [1] WINDOWS 10 / 11:
                                    - Via WSA (Windows Subsystem for Android): adb connect 127.0.0.1:58526; adb install app-release.apk
                                    - Via PC Emulator: BlueStacks 5, LDPlayer 9, or Google Play Games PC.
                                    - Run 'download-and-install-windows.bat' or 'install-windows.ps1'
                                    
                                    [2] LINUX (Ubuntu, Debian, Arch, Fedora):
                                    - Via Waydroid: waydroid app install app-release.apk
                                    - Via ADB: adb install app-release.apk
                                    - Desktop Launcher: Run 'bash install-linux.sh'
                                    
                                    [3] ANDROID:
                                    - Export APK directly from AI Studio and install on any Android 7.0+ device.
                                    ===================================================
                                    """.trimIndent()
                                )
                            },
                            border = BorderStroke(1.dp, JarvisGold),
                            shape = CutCornerShape(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = JarvisGoldLight, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "SHARE GUIDE", color = JarvisGoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// WINDOWS 10 / 11 SECTION
// -------------------------------------------------------------------------------------------------
@Composable
private fun WindowsPlatformSection(
    githubRepo: String,
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit
) {
    val context = LocalContext.current
    val cleanRepo = githubRepo.ifBlank { "pawatps080/jarvis-mark-lxxxv" }
    val windowsExeUrl = "https://github.com/$cleanRepo/releases/latest/download/JARVIS-Mark-LXXXV-PC.exe"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Standalone Windows .EXE Hero Card
        HudCard(
            borderColor = JarvisGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "WINDOWS PC STANDALONE (.EXE)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisGold.copy(alpha = 0.2f))
                            .border(1.dp, JarvisGold, CutCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "WIN 10/11 x64 .EXE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Native single-file Windows executable (JARVIS-Mark-LXXXV-PC.exe) with built-in Gemini AI terminal, British male voice synthesis, Smart Home / TV control, and Mobile WSA bridge. No emulator required.",
                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(windowsExeUrl)))
                            } catch (_: Exception) {
                                onCopy("Windows EXE URL", windowsExeUrl)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisGold,
                            contentColor = JarvisDarkBg
                        ),
                        shape = CutCornerShape(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "DOWNLOAD .EXE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { onCopy("Windows EXE URL", windowsExeUrl) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                        shape = CutCornerShape(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "COPY .EXE LINK", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        HudCard(
            borderColor = JarvisCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.DesktopWindows, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "WINDOWS 10 & 11 PC (MOBILE EMULATION)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Text(
                        text = "VER 1.0 (WIN x64)",
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisGoldLight, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Or run the full Android Mobile HUD on your Windows PC:",
                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Method A: Windows Subsystem for Android (Native Windows 11 integration)
                MethodCard(
                    title = "METHOD A: Windows Subsystem for Android (WSA)",
                    badge = "RECOMMENDED FOR WIN 11",
                    badgeColor = JarvisCyan,
                    description = "Runs as a native desktop application with Windows Taskbar, start menu integration, DirectX hardware acceleration, and full multi-monitor support."
                ) {
                    val wsaCmd = "# Enable WSA Developer Mode in Windows Settings\n# Sideload J.A.R.V.I.S. APK:\nadb connect 127.0.0.1:58526\nadb install -r app-release.apk\n# Launch JARVIS on Windows:\nwsaclient.exe /launch /app com.aistudio.jarvis.k7x9qp"
                    CodeBlockWithCopy(
                        code = wsaCmd,
                        label = "WSA PowerShell Command",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Method B: Windows Desktop Emulators (Windows 10 / 11)
                MethodCard(
                    title = "METHOD B: PC Android Emulators (Windows 10 / 11)",
                    badge = "UNIVERSAL WIN 10/11",
                    badgeColor = JarvisGold,
                    description = "Works on any Windows 10 or 11 PC with Intel / AMD processors. Drag and drop the downloaded APK into BlueStacks 5, LDPlayer 9, or Google Play Games PC."
                ) {
                    val emuSteps = "1. Download BlueStacks 5 or LDPlayer 9 on your PC.\n2. In AI Studio, click 'Download APK' or 'Download ZIP'.\n3. Drag and drop the APK file directly into the emulator window.\n4. JARVIS will appear on your Windows desktop with custom Stark UI!"
                    CodeBlockWithCopy(
                        code = emuSteps,
                        label = "PC Emulator Instructions",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Method C: One-Click Windows Batch Script
                MethodCard(
                    title = "METHOD C: One-Click Windows Batch Script",
                    badge = "AUTOMATED",
                    badgeColor = JarvisCyanLight,
                    description = "Use the bundled 'download-and-install-windows.bat' or 'install-windows.ps1' included in the project repository."
                ) {
                    val batchCmd = "powershell -ExecutionPolicy Bypass -File .\\install-windows.ps1"
                    CodeBlockWithCopy(
                        code = batchCmd,
                        label = "Windows Script Command",
                        onCopy = onCopy
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// LINUX SECTION
// -------------------------------------------------------------------------------------------------
@Composable
private fun LinuxPlatformSection(
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HudCard(
            borderColor = JarvisGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Terminal, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LINUX (UBUNTU / ARCH / DEBIAN / FEDORA)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Text(
                        text = "WAYLAND & X11",
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisCyanLight, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Run J.A.R.V.I.S. natively on Linux distros using container-based Waydroid or standard Android ADB bridge with full GPU acceleration.",
                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Method 1: Waydroid Native Linux Execution
                MethodCard(
                    title = "METHOD 1: Waydroid Container (Native Linux Window)",
                    badge = "BEST PERFORMANCE",
                    badgeColor = JarvisGold,
                    description = "Runs directly on your Linux kernel using LXC containers with native Wayland window management and GPU acceleration."
                ) {
                    val waydroidCmd = "# Start Waydroid session:\nwaydroid session start &\n# Install J.A.R.V.I.S. APK:\nwaydroid app install app-release.apk\n# Launch from Linux terminal or app launcher:\nwaydroid app launch com.aistudio.jarvis.k7x9qp"
                    CodeBlockWithCopy(
                        code = waydroidCmd,
                        label = "Waydroid Linux Commands",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Method 2: Linux .desktop Application Entry
                MethodCard(
                    title = "METHOD 2: Linux Desktop Entry (.desktop)",
                    badge = "GNOME / KDE MENU",
                    badgeColor = JarvisCyan,
                    description = "Integrates J.A.R.V.I.S. into GNOME, KDE Plasma, XFCE, and application launchers like Rofi or Albert."
                ) {
                    val desktopEntry = """
[Desktop Entry]
Name=J.A.R.V.I.S. Mark LXXXV
Comment=Stark Industries Holographic AI HUD
Exec=waydroid app launch com.aistudio.jarvis.k7x9qp
Icon=utilities-terminal
Terminal=false
Type=Application
Categories=Utility;Science;ArtificialIntelligence;
                    """.trimIndent()
                    CodeBlockWithCopy(
                        code = desktopEntry,
                        label = "jarvis-hud.desktop File",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Method 3: Automated Bash Installer
                MethodCard(
                    title = "METHOD 3: Automated Linux Installer Script",
                    badge = "BASH SCRIPT",
                    badgeColor = JarvisCyanLight,
                    description = "Execute 'install-linux.sh' located in the project root."
                ) {
                    val bashCmd = "chmod +x install-linux.sh\n./install-linux.sh"
                    CodeBlockWithCopy(
                        code = bashCmd,
                        label = "Linux Bash Command",
                        onCopy = onCopy
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// ANDROID SECTION (STANDALONE APK DOWNLOAD & SIDELOADING)
// -------------------------------------------------------------------------------------------------
@Composable
private fun AndroidPlatformSection(
    githubRepo: String,
    updateInfo: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    updateError: String?,
    onCheckRelease: () -> Unit,
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit
) {
    val context = LocalContext.current
    val cleanRepo = githubRepo.ifBlank { "pawatps080/jarvis-mark-lxxxv" }
    val directApkUrl = updateInfo?.downloadApkUrl
        ?: "https://github.com/$cleanRepo/releases/latest/download/jarvis-mark-lxxxv-universal.apk"
    val releasesPageUrl = updateInfo?.releaseUrl ?: "https://github.com/$cleanRepo/releases/latest"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Hero APK Download Card
        HudCard(
            borderColor = JarvisGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ANDROID APK DOWNLOAD CENTER",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisGold.copy(alpha = 0.2f))
                            .border(1.dp, JarvisGold, CutCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (updateInfo?.downloadApkUrl != null) "RELEASE APK LIVE" else "GITHUB CI/CD READY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Download J.A.R.V.I.S. Mark LXXXV (jarvis-mark-lxxxv-universal.apk) for Android phones, tablets, Google TV, and Windows/Linux.",
                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(4.dp))
                        .background(JarvisSurface)
                        .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
                        .padding(8.dp)
                ) {
                    Column {
                        Text(
                            text = "GITHUB REPOSITORY: $cleanRepo",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp
                            )
                        )
                        Text(
                            text = if (updateInfo?.downloadApkUrl != null) {
                                "APK Ready: ${updateInfo.latestVersion} (${String.format(java.util.Locale.US, "%.1f", updateInfo.apkSizeMb)} MB)"
                            } else if (updateError != null) {
                                "Status: $updateError"
                            } else {
                                "Push to GitHub via AI Studio Settings -> Push to GitHub to auto-publish the APK to Releases."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisTextSecondary,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Action Buttons for APK
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(directApkUrl))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Opening $releasesPageUrl...", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisGold,
                            contentColor = JarvisDarkBg
                        ),
                        shape = CutCornerShape(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "DOWNLOAD APK", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onCheckRelease,
                        enabled = !isCheckingUpdate,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                        shape = CutCornerShape(4.dp)
                    ) {
                        if (isCheckingUpdate) {
                            CircularProgressIndicator(
                                color = JarvisCyanLight,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "SYNC GITHUB", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(releasesPageUrl)))
                            } catch (_: Exception) {
                                onCopy("GitHub Releases URL", releasesPageUrl)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisGoldLight),
                        shape = CutCornerShape(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "GITHUB RELEASES", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            onCopy("Direct APK Link", directApkUrl)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisCyanLight),
                        shape = CutCornerShape(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "COPY APK URL", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Direct Windows PC .exe Download Shortcut right inside the Download Center
                val windowsExeUrl = "https://github.com/$cleanRepo/releases/latest/download/JARVIS-Mark-LXXXV-PC.exe"
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(windowsExeUrl)))
                        } catch (_: Exception) {
                            onCopy("Windows PC EXE Link", windowsExeUrl)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JarvisGoldLight),
                    shape = CutCornerShape(4.dp)
                ) {
                    Icon(imageVector = Icons.Default.DesktopWindows, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "DOWNLOAD WINDOWS PC VERSION (.EXE)", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        HudCard(
            borderColor = JarvisCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.PhoneAndroid, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SIDELOAD & INSTALLATION OPTIONS",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Text(
                        text = "ARM64 / x86_64",
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisGoldLight, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                MethodCard(
                    title = "OPTION 1: Sideload via USB / Wireless ADB",
                    badge = "FASTEST",
                    badgeColor = JarvisCyan,
                    description = "Connect your Android phone to your computer with USB Debugging enabled:"
                ) {
                    val adbCmd = "# Verify device connection:\nadb devices\n# Install APK without losing data (-r):\nadb install -r app-release.apk\n# Launch JARVIS on device:\nadb shell monkey -p com.aistudio.jarvis.k7x9qp 1"
                    CodeBlockWithCopy(
                        code = adbCmd,
                        label = "Android ADB Commands",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                MethodCard(
                    title = "OPTION 2: Direct Phone Browser Download",
                    badge = "NO PC REQUIRED",
                    badgeColor = JarvisGold,
                    description = "Open Google AI Studio on your mobile browser, click the settings menu -> 'Export APK', download the .apk file, and tap 'Install'."
                ) {
                    val packageInfo = "Package: com.aistudio.jarvis.k7x9qp\nTarget SDK: 36 (Android 16)\nMin SDK: 24 (Android 7.0 Nougat)\nPermissions: Microphone (Voice), Camera (Scanner), Internet, Flashlight"
                    CodeBlockWithCopy(
                        code = packageInfo,
                        label = "Android Package Telemetry",
                        onCopy = onCopy
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// GOOGLE TV & ANDROID TV & GOOGLE HOME SECTION
// -------------------------------------------------------------------------------------------------
@Composable
private fun GoogleTvHomePlatformSection(
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HudCard(
            borderColor = JarvisGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Tv, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GOOGLE TV & ANDROID TV INSTALLATION",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(CutCornerShape(4.dp))
                            .background(JarvisGreen.copy(alpha = 0.2f))
                            .border(1.dp, JarvisGreen, CutCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "BIG SCREEN READY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Transform your living room TV into Tony Stark's Command Center. J.A.R.V.I.S. is optimized for Google TV, Android TV, and Chromecast with responsive widescreen layouts and directional remote support.",
                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // TV Installation Method 1: Downloader App / Send Files to TV
                MethodCard(
                    title = "METHOD 1: Install via 'Send Files to TV' or 'Downloader'",
                    badge = "EASIEST FOR TV",
                    badgeColor = JarvisGold,
                    description = "Install directly from your Android phone or TV browser without cables:"
                ) {
                    val tvGuide = "1. Install 'Send Files to TV' from Google Play on both your phone and Android TV.\n2. In JARVIS on your phone, export or download the APK.\n3. Send the APK to your TV using Send Files to TV.\n4. On TV, open 'File Commander' or any TV file manager and click the APK to install.\n5. Launch J.A.R.V.I.S. using your TV remote!"
                    CodeBlockWithCopy(
                        code = tvGuide,
                        label = "TV Sideload Guide",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // TV Installation Method 2: Wireless ADB Install to TV IP
                MethodCard(
                    title = "METHOD 2: Wireless ADB Direct Install to TV",
                    badge = "NETWORK ADB",
                    badgeColor = JarvisCyan,
                    description = "Install remotely over Wi-Fi directly to your TV's IP address:"
                ) {
                    val tvAdbCmd = "# 1. On your Google TV: Settings -> System -> About -> Click 'Android TV OS build' 7 times\n# 2. Settings -> System -> Developer Options -> Enable 'Network Debugging'\n# 3. From PC or Phone terminal on same Wi-Fi:\nadb connect <TV_IP_ADDRESS>:5555\nadb install -r app-release.apk\nadb shell monkey -p com.aistudio.jarvis.k7x9qp 1"
                    CodeBlockWithCopy(
                        code = tvAdbCmd,
                        label = "Wireless TV ADB Commands",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Google Home Integration Guide
                MethodCard(
                    title = "GOOGLE HOME & NEST INTEGRATION",
                    badge = "VOICE AUTOMATION",
                    badgeColor = JarvisGreen,
                    description = "Connect J.A.R.V.I.S. with Google Home and Nest smart speakers:"
                ) {
                    val homeIntegration = "1. In J.A.R.V.I.S., open 'SMART HOME' tab -> 'GOOGLE HOME // NEST GRID'.\n2. Use 'BROADCAST TO HOME' to relay speech announcements through all Nest Hubs.\n3. Configure Home Assistant or Webhook relay in Settings -> Section 4 to map Google Home devices.\n4. Say: 'Hey Google, tell Jarvis to turn on lights' or 'Jarvis, turn on TV'!"
                    CodeBlockWithCopy(
                        code = homeIntegration,
                        label = "Google Home Bridge Guide",
                        onCopy = onCopy
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// LAUNCHER SCRIPTS SECTION
// -------------------------------------------------------------------------------------------------
@Composable
private fun LauncherScriptsSection(
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HudCard(
            borderColor = JarvisGold,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = JarvisGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CROSS-PLATFORM LAUNCHER SCRIPTS",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Text(
                        text = "3 SCRIPTS BUNDLED",
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisCyanLight, fontSize = 9.sp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "These scripts are stored directly in your project root directory. You can execute them on Windows or Linux to automate downloading, installing, and running J.A.R.V.I.S.:",
                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                MethodCard(
                    title = "1. download-and-install-windows.bat (Windows 10/11)",
                    badge = "CMD BATCH",
                    badgeColor = JarvisCyan,
                    description = "Batch script for Windows Command Prompt that checks ADB, connects to WSA, and installs the APK."
                ) {
                    val batchContent = "@echo off\n" +
                            "echo [J.A.R.V.I.S. MARK LXXXV] Windows 10/11 Deployment Installer...\n" +
                            "where adb >nul 2>nul\n" +
                            "if %errorlevel% neq 0 ( echo [!] ADB not found in PATH. Please install Android Platform Tools. & pause & exit /b 1 )\n" +
                            "echo Connecting to Windows Subsystem for Android (WSA)...\n" +
                            "adb connect 127.0.0.1:58526\n" +
                            "echo Installing J.A.R.V.I.S. APK...\n" +
                            "adb install -r -d app-release.apk\n" +
                            "echo Launching Stark HUD...\n" +
                            "adb shell monkey -p com.aistudio.jarvis.k7x9qp 1\n" +
                            "echo [SUCCESS] J.A.R.V.I.S. online on Windows!"
                    CodeBlockWithCopy(
                        code = batchContent,
                        label = "download-and-install-windows.bat",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                MethodCard(
                    title = "2. install-linux.sh (Linux Ubuntu / Arch / Fedora)",
                    badge = "BASH",
                    badgeColor = JarvisGold,
                    description = "Shell script that detects Waydroid or ADB and installs J.A.R.V.I.S. on Linux."
                ) {
                    val bashContent = "#!/usr/bin/env bash\n" +
                            "set -e\n" +
                            "echo \"=== [J.A.R.V.I.S.] Linux Deployment Engine ===\"\n" +
                            "if command -v waydroid &> /dev/null; then\n" +
                            "    echo \"[+] Waydroid detected! Installing APK...\"\n" +
                            "    waydroid app install app-release.apk\n" +
                            "    echo \"[+] Launching J.A.R.V.I.S. in Waydroid...\"\n" +
                            "    waydroid app launch com.aistudio.jarvis.k7x9qp\n" +
                            "elif command -v adb &> /dev/null; then\n" +
                            "    echo \"[+] ADB detected! Sideloading APK...\"\n" +
                            "    adb install -r -d app-release.apk\n" +
                            "    adb shell monkey -p com.aistudio.jarvis.k7x9qp 1\n" +
                            "else\n" +
                            "    echo \"[!] Please install 'waydroid' or 'adb' to run on Linux.\"\n" +
                            "    exit 1\n" +
                            "fi\n" +
                            "echo \"[SUCCESS] J.A.R.V.I.S. online on Linux!\""
                    CodeBlockWithCopy(
                        code = bashContent,
                        label = "install-linux.sh",
                        onCopy = onCopy
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// GITHUB DEPLOYMENT SECTION
// -------------------------------------------------------------------------------------------------
@Composable
private fun GitHubPlatformSection(
    githubRepo: String,
    onCopy: (String, String) -> Unit,
    onShare: (String, String) -> Unit
) {
    val cleanRepo = githubRepo.ifBlank { "pawatps080/jarvis-mark-lxxxv" }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HudCard(
            borderColor = JarvisCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = JarvisCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GITHUB REPOSITORY & CI/CD DEPLOY",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        )
                    }

                    Text(
                        text = "ACTIONS CI/CD READY",
                        style = MaterialTheme.typography.labelSmall.copy(color = JarvisGoldLight, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Deploy J.A.R.V.I.S. to your personal GitHub repository. GitHub Actions will automatically compile the Android Universal APK and publish cross-platform release artifacts on every push.",
                    style = MaterialTheme.typography.bodySmall.copy(color = JarvisTextSecondary, fontSize = 11.sp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Option A: One-Command Push Script
                MethodCard(
                    title = "OPTION 1: One-Command Automated Deploy Script",
                    badge = "RECOMMENDED",
                    badgeColor = JarvisCyan,
                    description = "Execute the pre-configured deployment script bundled in the workspace root:"
                ) {
                    val scriptCmd = "# On Linux / macOS / Git Bash:\nchmod +x deploy-to-github.sh\n./deploy-to-github.sh https://github.com/$cleanRepo.git\n\n# On Windows Command Prompt:\ndeploy-to-github.bat https://github.com/$cleanRepo.git"
                    CodeBlockWithCopy(
                        code = scriptCmd,
                        label = "One-Command Deploy Script",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Option B: Standard Git CLI Commands
                MethodCard(
                    title = "OPTION 2: Standard Git CLI Commands",
                    badge = "MANUAL GIT",
                    badgeColor = JarvisGold,
                    description = "Run these commands in your project terminal to initialize and push to GitHub:"
                ) {
                    val gitCmds = "git init\ngit add .\ngit commit -m \"Deploy J.A.R.V.I.S. Mark LXXXV to GitHub\"\ngit branch -M main\ngit remote add origin https://github.com/$cleanRepo.git\ngit push -u origin main"
                    CodeBlockWithCopy(
                        code = gitCmds,
                        label = "Git Push Commands",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Option C: AI Studio Export Direct to GitHub
                MethodCard(
                    title = "OPTION 3: Google AI Studio Settings Menu",
                    badge = "ZERO CLI",
                    badgeColor = JarvisCyanLight,
                    description = "Push directly from the AI Studio interface without touching the terminal:"
                ) {
                    val aiStudioSteps = "1. Click the Settings / Three-Dots icon in the top-right corner of AI Studio.\n2. Click 'Push to GitHub' or 'Export to GitHub'.\n3. Select or authorize your GitHub account and target repository.\n4. GitHub Actions workflow (.github/workflows/deploy.yml) will trigger immediately to build your APK!"
                    CodeBlockWithCopy(
                        code = aiStudioSteps,
                        label = "AI Studio Export Steps",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Option D: GitHub Actions CI/CD Secrets
                MethodCard(
                    title = "OPTION 4: GitHub Actions & API Secrets",
                    badge = "AUTOMATION",
                    badgeColor = JarvisGoldLight,
                    description = "How GitHub Actions builds your APK and connects Gemini AI in the cloud:"
                ) {
                    val ciInfo = "Workflow File: .github/workflows/deploy.yml\nTrigger: On every git push or release tag (v1.0.0)\nArtifacts: Universal APK + Windows & Linux installers\nSecrets: Set GEMINI_API_KEY in GitHub Repo Settings -> Secrets -> Actions"
                    CodeBlockWithCopy(
                        code = ciInfo,
                        label = "GitHub Actions Telemetry",
                        onCopy = onCopy
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Option E: In-App OTA Updates
                MethodCard(
                    title = "OPTION 5: In-App OTA Updater (Settings Tab)",
                    badge = "NEW OTA",
                    badgeColor = JarvisGreen,
                    description = "Users can check for and download releases directly inside the app without manual flashing:"
                ) {
                    val otaInfo = "1. Navigate to SETTINGS (or tap the gear icon in the top header).\n2. Set your repository: e.g. pawatps080/jarvis-mark-lxxxv\n3. Tap 'CHECK' to query GitHub Releases API in real-time.\n4. When a new tag/APK is found, download directly with one tap!"
                    CodeBlockWithCopy(
                        code = otaInfo,
                        label = "OTA Update Guide",
                        onCopy = onCopy
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// REUSABLE COMPONENTS
// -------------------------------------------------------------------------------------------------
@Composable
private fun MethodCard(
    title: String,
    badge: String,
    badgeColor: Color,
    description: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CutCornerShape(4.dp))
            .background(JarvisSurface)
            .border(1.dp, JarvisBorderMuted, CutCornerShape(4.dp))
            .padding(10.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .clip(CutCornerShape(3.dp))
                        .background(badgeColor.copy(alpha = 0.2f))
                        .border(1.dp, badgeColor, CutCornerShape(3.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = JarvisTextSecondary,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            content()
        }
    }
}

@Composable
private fun CodeBlockWithCopy(
    code: String,
    label: String,
    onCopy: (String, String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(JarvisDarkBg)
            .border(1.dp, JarvisBorderMuted, RoundedCornerShape(4.dp))
            .padding(8.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = JarvisCyanLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                )

                IconButton(
                    onClick = { onCopy(label, code) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy $label",
                        tint = JarvisCyan,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = code,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = JarvisTextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.5.sp,
                    lineHeight = 14.sp
                )
            )
        }
    }
}
