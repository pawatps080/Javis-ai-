package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JarvisPersona
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCrimson
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisPanelBgSemi
import com.example.ui.theme.JarvisRed
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import kotlinx.coroutines.delay

data class HudNavDestination(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

val hudNavDestinations = listOf(
    HudNavDestination(0, "CORE", Icons.Default.GraphicEq),
    HudNavDestination(1, "SMART HOME", Icons.Default.Home),
    HudNavDestination(2, "TERMINAL", Icons.Default.Terminal),
    HudNavDestination(3, "WEATHER", Icons.Default.Cloud),
    HudNavDestination(4, "MARKETS", Icons.Default.CurrencyBitcoin),
    HudNavDestination(5, "SCANNER", Icons.Default.CameraAlt),
    HudNavDestination(6, "DIAGNOSTICS", Icons.Default.Memory),
    HudNavDestination(7, "PROTOCOLS", Icons.Default.Hub),
    HudNavDestination(8, "DEPLOY", Icons.Default.Devices),
    HudNavDestination(9, "SETTINGS", Icons.Default.Settings)
)

fun personaAccentColor(persona: JarvisPersona): Color {
    return when (persona) {
        JarvisPersona.JARVIS -> JarvisCyan
        JarvisPersona.FRIDAY -> JarvisGoldLight
        JarvisPersona.ULTRON -> JarvisCrimson
    }
}

/**
 * Holographic HUD Card with corner cutouts and brackets
 */
@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    borderColor: Color = JarvisBorder,
    backgroundColor: Color = JarvisPanelBgSemi,
    cornerCut: Dp = 10.dp,
    content: @Composable () -> Unit
) {
    val cardShape = remember(cornerCut) { CutCornerShape(topStart = cornerCut, bottomEnd = cornerCut) }
    val borderBrush = remember(borderColor) {
        Brush.linearGradient(
            colors = listOf(borderColor, borderColor.copy(alpha = 0.3f), borderColor)
        )
    }
    Box(
        modifier = modifier
            .clip(cardShape)
            .background(backgroundColor)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = cardShape
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val bracketLen = 14.dp.toPx()
            val strokeW = 2.dp.toPx()

            drawLine(borderColor, androidx.compose.ui.geometry.Offset(0f, bracketLen), androidx.compose.ui.geometry.Offset.Zero, strokeWidth = strokeW)
            drawLine(borderColor, androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.geometry.Offset(bracketLen, 0f), strokeWidth = strokeW)

            val br = androidx.compose.ui.geometry.Offset(size.width, size.height)
            drawLine(borderColor, androidx.compose.ui.geometry.Offset(size.width, size.height - bracketLen), br, strokeWidth = strokeW)
            drawLine(borderColor, br, androidx.compose.ui.geometry.Offset(size.width - bracketLen, size.height), strokeWidth = strokeW)
        }

        Box(modifier = Modifier.padding(12.dp)) {
            content()
        }
    }
}

/**
 * Top Stark Industries HUD Header (adapts to narrow phones, tablets & TVs)
 */
@Composable
fun HudHeader(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    activePersona: JarvisPersona,
    onOpenPersonaDialog: () -> Unit,
    onResetProtocols: () -> Unit,
    batteryPercent: Int = 88,
    isCharging: Boolean = false,
    onBatteryClick: () -> Unit = {},
    onOpenDeployHub: () -> Unit = {},
    onOpenApiSettings: () -> Unit = {},
    hasCustomApiKey: Boolean = false,
    hasUpdateAvailable: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "HeaderGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val accent = personaAccentColor(activePersona)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(JarvisDarkBg, JarvisPanelBgSemi.copy(alpha = 0.85f))
                )
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        val isWideHeader = maxWidth >= 560.dp

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Logo & Persona Identity
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(JarvisSurface)
                            .border(1.dp, accent.copy(alpha = glowAlpha), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Arc Reactor Icon",
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = activePersona.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp,
                                    color = accent,
                                    fontSize = if (isWideHeader) 18.sp else 16.sp
                                )
                            )
                            if (isWideHeader) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(accent.copy(alpha = 0.15f))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "MK-LXXXV",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = accent,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                        Text(
                            text = activePersona.subtitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = JarvisGoldLight,
                                letterSpacing = 0.8.sp,
                                fontSize = 9.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Quick Control Action Icons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState())
                ) {
                    // Battery Indicator Pill
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CutCornerShape(4.dp))
                            .clickable(onClick = onBatteryClick)
                            .padding(horizontal = 2.dp, vertical = 6.dp)
                            .testTag("header_battery_indicator"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CutCornerShape(4.dp))
                                .background(JarvisSurface)
                                .border(1.dp, if (isCharging) JarvisGold else JarvisCyan.copy(alpha = 0.6f), CutCornerShape(4.dp))
                                .padding(horizontal = 7.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    isCharging -> Icons.Default.BatteryChargingFull
                                    batteryPercent <= 15 -> Icons.Default.BatteryAlert
                                    else -> Icons.Default.BatteryFull
                                },
                                contentDescription = "Battery Status",
                                tint = when {
                                    isCharging -> JarvisGoldLight
                                    batteryPercent <= 15 -> JarvisRed
                                    else -> JarvisCyanLight
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "$batteryPercent%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isCharging) JarvisGoldLight else JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }

                    if (isWideHeader) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable(onClick = onOpenDeployHub)
                                .padding(horizontal = 2.dp, vertical = 6.dp)
                                .testTag("header_deploy_hub_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CutCornerShape(4.dp))
                                    .background(JarvisGold.copy(alpha = 0.15f))
                                    .border(1.dp, JarvisGold, CutCornerShape(4.dp))
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Devices,
                                    contentDescription = "Deploy Hub",
                                    tint = JarvisGoldLight,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "DEPLOY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = JarvisGoldLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                )
                            }
                        }
                    }

                    // Persona button
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onOpenPersonaDialog)
                            .padding(horizontal = 2.dp, vertical = 6.dp)
                            .testTag("persona_selector_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CutCornerShape(4.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .border(1.dp, accent, CutCornerShape(4.dp))
                                .padding(horizontal = 7.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = "Switch Voice Persona",
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = activePersona.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }

                    // Settings / API Key Button
                    IconButton(
                        onClick = onOpenApiSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("header_settings_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CutCornerShape(4.dp))
                                .background(if (hasUpdateAvailable) JarvisGold.copy(alpha = 0.25f) else JarvisSurface)
                                .border(
                                    1.dp,
                                    if (hasUpdateAvailable) JarvisGold else if (hasCustomApiKey) JarvisCyan else JarvisBorderMuted,
                                    CutCornerShape(4.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (hasUpdateAvailable) Icons.Default.SystemUpdate else Icons.Default.Settings,
                                contentDescription = "API Configuration & Settings",
                                tint = if (hasUpdateAvailable) JarvisGoldLight else if (hasCustomApiKey) JarvisCyanLight else JarvisCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Mute / Unmute Speech Button
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("audio_mute_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute Spoken Voice" else "Mute Spoken Voice",
                            tint = if (isMuted) JarvisTextMuted else accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Reset Chat Button
                    IconButton(
                        onClick = onResetProtocols,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reset_protocols_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = "Reset Neural Session",
                            tint = JarvisGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live 3-Persona Voice Selector Bar for Main Screen (JARVIS / FRIDAY / ULTRON)
 */
@Composable
fun VoicePersonaBar(
    activePersona: JarvisPersona,
    onSelectPersona: (JarvisPersona) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        JarvisPersona.entries.forEach { persona ->
            val isSelected = activePersona == persona
            val accent = personaAccentColor(persona)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CutCornerShape(6.dp))
                    .background(if (isSelected) accent.copy(alpha = 0.22f) else JarvisSurface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else JarvisBorderMuted,
                        shape = CutCornerShape(6.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = { onSelectPersona(persona) }
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("voice_bar_${persona.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = persona.shortLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isSelected) accent else JarvisTextPrimary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = persona.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSelected) accent.copy(alpha = 0.9f) else JarvisTextMuted,
                            fontSize = 8.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Compact Screen Bottom Tab Bar
 */
@Composable
fun HudNavigationRow(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(JarvisPanelBgSemi)
            .border(BorderStroke(1.dp, JarvisBorderMuted), RoundedCornerShape(0.dp))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        hudNavDestinations.forEach { dest ->
            val isSelected = selectedTab == dest.index
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CutCornerShape(5.dp))
                    .background(if (isSelected) JarvisCyan.copy(alpha = 0.25f) else JarvisSurface)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) JarvisCyan else JarvisBorderMuted,
                        shape = CutCornerShape(5.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = { onTabSelected(dest.index) }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("nav_tab_${dest.index}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = null,
                    tint = if (isSelected) JarvisCyanLight else JarvisTextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = dest.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isSelected) JarvisCyanLight else JarvisTextSecondary,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Tablet / Foldable / TV Side Navigation Rail
 */
@Composable
fun HudNavigationRail(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    expandedLabels: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(if (expandedLabels) 168.dp else 88.dp)
            .background(JarvisPanelBgSemi)
            .border(BorderStroke(1.dp, JarvisBorderMuted), RoundedCornerShape(0.dp))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        hudNavDestinations.forEach { dest ->
            val isSelected = selectedTab == dest.index
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(CutCornerShape(6.dp))
                    .background(if (isSelected) JarvisCyan.copy(alpha = 0.25f) else JarvisSurface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) JarvisCyan else JarvisBorderMuted,
                        shape = CutCornerShape(6.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = { onTabSelected(dest.index) }
                    )
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("nav_tab_${dest.index}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expandedLabels) Arrangement.Start else Arrangement.Center
            ) {
                if (expandedLabels) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint = if (isSelected) JarvisCyanLight else JarvisTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSelected) JarvisCyanLight else JarvisTextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = dest.label,
                            tint = if (isSelected) JarvisCyanLight else JarvisTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dest.label.take(7),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isSelected) JarvisCyanLight else JarvisTextMuted,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 8.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Metric Telemetry Pill
 */
@Composable
fun TelemetryPill(
    label: String,
    value: String,
    color: Color = JarvisCyan,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CutCornerShape(4.dp))
            .background(JarvisSurface)
            .border(1.dp, color.copy(alpha = 0.4f), CutCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisTextMuted,
                    fontSize = 9.sp
                )
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
            )
        }
    }
}

/**
 * Typewriter effect for AI responses
 */
@Composable
fun TypingTerminalText(
    text: String,
    modifier: Modifier = Modifier,
    typingSpeedMs: Long = 10L,
    onComplete: (() -> Unit)? = null
) {
    var displayedLength by remember(text) { mutableIntStateOf(0) }

    LaunchedEffect(text) {
        displayedLength = 0
        while (displayedLength < text.length) {
            val step = if (text.length > 300) 4 else 2
            displayedLength = (displayedLength + step).coerceAtMost(text.length)
            delay(typingSpeedMs)
        }
        onComplete?.invoke()
    }

    Text(
        text = text.take(displayedLength),
        style = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = FontFamily.Default,
            lineHeight = 22.sp,
            color = JarvisTextPrimary
        ),
        modifier = modifier
    )
}
