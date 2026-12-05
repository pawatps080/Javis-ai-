package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FlightSafetyStatus
import com.example.data.HourlyForecastItem
import com.example.data.StarkWeatherLocation
import com.example.data.WeatherUnitFormatter
import com.example.data.WeatherUnitMode
import com.example.ui.JarvisViewModel
import com.example.ui.components.HudCard
import com.example.ui.theme.JarvisBorderMuted
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanLight
import com.example.ui.theme.JarvisDarkBg
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldLight
import com.example.ui.theme.JarvisGreen
import com.example.ui.theme.JarvisRed
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val hasPermission by viewModel.hasLocationPermission.collectAsState()
    val liveWeather by viewModel.liveWeather.collectAsState()
    val isRefreshing by viewModel.isWeatherRefreshing.collectAsState()
    val weatherError by viewModel.weatherError.collectAsState()
    val unitMode by viewModel.weatherUnitMode.collectAsState()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
    }

    fun requestGpsPermission() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisDarkBg)
            .testTag("weather_screen")
    ) {
        val isWide = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Refresh Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Air,
                            contentDescription = "Weather Station",
                            tint = JarvisCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LIVE GPS WEATHER TELEMETRY",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = JarvisCyanLight,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                fontSize = 14.sp
                            )
                        )
                    }
                    Text(
                        text = "AUTO-REFRESH EVERY 5 MIN • ${WeatherUnitFormatter.unitSummary(unitMode).uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisGoldLight,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    )
                }

                IconButton(
                    onClick = {
                        if (hasPermission) {
                            viewModel.refreshLiveWeather(silent = false)
                        } else {
                            requestGpsPermission()
                        }
                    },
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("weather_refresh_btn")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = JarvisCyanLight,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Local GPS Weather",
                            tint = JarvisCyanLight
                        )
                    }
                }
            }

            // Unit Mode Selector (AUTO / METRIC / IMPERIAL)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeatherUnitMode.entries.forEach { mode ->
                    val isSelected = unitMode == mode
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(CutCornerShape(4.dp))
                            .background(if (isSelected) JarvisCyan.copy(alpha = 0.24f) else JarvisSurface)
                            .border(
                                1.dp,
                                if (isSelected) JarvisCyan else JarvisBorderMuted,
                                CutCornerShape(4.dp)
                            )
                            .clickable { viewModel.setWeatherUnitMode(mode) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("weather_unit_${mode.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isSelected) JarvisCyanLight else JarvisTextSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        )
                    }
                }
            }

            // Location Permission Needed Card
            if (!hasPermission) {
                HudCard(
                    borderColor = JarvisGold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_permission_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.GpsFixed,
                                contentDescription = null,
                                tint = JarvisGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "GPS LOCATION PERMISSION REQUIRED",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        Text(
                            text = "Allow location access so J.A.R.V.I.S. can pinpoint your GPS coordinates, display live weather & temperature in your local units, and refresh automatically.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = JarvisTextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        )

                        Button(
                            onClick = { requestGpsPermission() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("grant_location_permission_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisGold,
                                contentColor = JarvisDarkBg
                            ),
                            shape = CutCornerShape(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "ALLOW GPS LOCATION", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (!weatherError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CutCornerShape(4.dp))
                        .background(JarvisRed.copy(alpha = 0.15f))
                        .border(1.dp, JarvisRed, CutCornerShape(4.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = weatherError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(color = JarvisGoldLight, fontSize = 11.sp)
                    )
                }
            }

            val currentWeather = liveWeather
            if (hasPermission && currentWeather == null && isRefreshing) {
                HudCard(
                    borderColor = JarvisCyan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = JarvisCyanLight, strokeWidth = 2.dp)
                        Text(
                            text = "ACQUIRING GPS LOCK & METEOROLOGICAL FEED...",
                            style = MaterialTheme.typography.labelMedium.copy(color = JarvisCyanLight)
                        )
                    }
                }
            }

            if (currentWeather != null) {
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
                            WeatherHeroCard(weather = currentWeather, unitMode = unitMode)
                            HourlyForecastRibbon(hourly = currentWeather.hourlyForecast, unitMode = unitMode)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AtmosphericManipulatorCard(
                                weather = currentWeather,
                                unitMode = unitMode,
                                viewModel = viewModel
                            )
                        }
                    }
                } else {
                    WeatherHeroCard(weather = currentWeather, unitMode = unitMode)
                    HourlyForecastRibbon(hourly = currentWeather.hourlyForecast, unitMode = unitMode)
                    AtmosphericManipulatorCard(
                        weather = currentWeather,
                        unitMode = unitMode,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherHeroCard(
    weather: StarkWeatherLocation,
    unitMode: WeatherUnitMode
) {
    val effectiveTempC = weather.tempCelsius + weather.microClimateModifierTemp
    val effectiveFeelsC = weather.feelsLikeCelsius + weather.microClimateModifierTemp
    val updatedStr = if (weather.lastUpdatedMillis > 0L) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(weather.lastUpdatedMillis))
    } else {
        "LIVE"
    }

    HudCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_hero_card"),
        borderColor = when (weather.flightSafety) {
            FlightSafetyStatus.OPTIMAL -> JarvisCyan
            FlightSafetyStatus.CAUTION -> JarvisGold
            FlightSafetyStatus.HAZARD -> JarvisRed
        }
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(JarvisGreen.copy(alpha = 0.2f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "GPS LIVE • $updatedStr",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisGreen,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = weather.name,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                    )
                    Text(
                        text = weather.subRegion,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = JarvisTextSecondary,
                            fontSize = 11.sp
                        )
                    )
                    Text(
                        text = weather.coordinates,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisCyanLight,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp
                        )
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = WeatherUnitFormatter.formatTemp(effectiveTempC, unitMode),
                        style = MaterialTheme.typography.displaySmall.copy(
                            color = JarvisCyanLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 30.sp
                        )
                    )
                    Text(
                        text = "Feels like ${WeatherUnitFormatter.formatTemp(effectiveFeelsC, unitMode)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisTextSecondary,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(weather.flightSafety.clearanceColor).copy(alpha = 0.15f))
                    .border(1.dp, Color(weather.flightSafety.clearanceColor).copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FlightTakeoff,
                            contentDescription = null,
                            tint = Color(weather.flightSafety.clearanceColor),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = weather.flightSafety.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(weather.flightSafety.clearanceColor),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Text(
                        text = weather.condition,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = JarvisTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = weather.conditionSummary,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = JarvisTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeatherTelemetryBadge(
                    title = "WIND",
                    value = "${WeatherUnitFormatter.formatWind(weather.windKmh, unitMode)} ${weather.windDirection}",
                    modifier = Modifier.weight(1f)
                )
                WeatherTelemetryBadge(
                    title = "HUMIDITY",
                    value = "${weather.humidityPercent}%",
                    modifier = Modifier.weight(1f)
                )
                WeatherTelemetryBadge(
                    title = "PRESSURE",
                    value = "${weather.pressureHpa} hPa",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeatherTelemetryBadge(
                    title = "UV INDEX",
                    value = "${weather.uvIndex} / 15",
                    modifier = Modifier.weight(1f)
                )
                WeatherTelemetryBadge(
                    title = "VISIBILITY",
                    value = WeatherUnitFormatter.formatVisibility(weather.visibilityKm, unitMode),
                    modifier = Modifier.weight(1f)
                )
                WeatherTelemetryBadge(
                    title = "CLOUD",
                    value = "${weather.cloudCoverPercent}%",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HourlyForecastRibbon(
    hourly: List<HourlyForecastItem>,
    unitMode: WeatherUnitMode
) {
    Column {
        Text(
            text = "HOURLY LOCAL FORECAST",
            style = MaterialTheme.typography.labelSmall.copy(
                color = JarvisGoldLight,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontSize = 10.sp
            )
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(hourly) { item ->
                HourlyForecastCard(item = item, unitMode = unitMode)
            }
        }
    }
}

@Composable
private fun AtmosphericManipulatorCard(
    weather: StarkWeatherLocation,
    unitMode: WeatherUnitMode,
    viewModel: JarvisViewModel
) {
    Column {
        Text(
            text = "STARK ATMOSPHERIC BRIEFING & CONTROLS",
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
                .testTag("weather_controls_card"),
            borderColor = JarvisCyan
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = if (weather.isShieldActive) JarvisCyanLight else JarvisTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PRECIPITATION DISSIPATION SHIELD",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                        }
                        Text(
                            text = if (weather.isShieldActive) "Storm deflection field active." else "Deflection field offline.",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (weather.isShieldActive) JarvisCyanLight else JarvisTextSecondary,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Switch(
                        checked = weather.isShieldActive,
                        onCheckedChange = { viewModel.toggleWeatherShield() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = JarvisCyanLight,
                            checkedTrackColor = JarvisCyan.copy(alpha = 0.5f),
                            uncheckedThumbColor = JarvisTextMuted,
                            uncheckedTrackColor = JarvisSurface
                        ),
                        modifier = Modifier.testTag("toggle_weather_shield")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Thunderstorm,
                                contentDescription = null,
                                tint = if (weather.isCloudSeedingActive) JarvisGoldLight else JarvisTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OZONE CLOUD SEEDING",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = JarvisTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            )
                        }
                        Text(
                            text = if (weather.isCloudSeedingActive) "Ionization emitters active." else "Emitters in standby.",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (weather.isCloudSeedingActive) JarvisGoldLight else JarvisTextSecondary,
                                fontSize = 10.sp
                            )
                        )
                    }

                    Switch(
                        checked = weather.isCloudSeedingActive,
                        onCheckedChange = { viewModel.toggleCloudSeeding() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = JarvisGoldLight,
                            checkedTrackColor = JarvisGold.copy(alpha = 0.5f),
                            uncheckedThumbColor = JarvisTextMuted,
                            uncheckedTrackColor = JarvisSurface
                        ),
                        modifier = Modifier.testTag("toggle_cloud_seeding")
                    )
                }

                // Micro-climate regulator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(JarvisDarkBg.copy(alpha = 0.5f))
                        .border(1.dp, JarvisBorderMuted, RoundedCornerShape(4.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "MICRO-CLIMATE THERMAL OFFSET",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = JarvisGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                            Text(
                                text = "Offset: ${WeatherUnitFormatter.formatTempDelta(weather.microClimateModifierTemp, unitMode)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = JarvisCyanLight,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(JarvisSurface)
                                    .border(1.dp, JarvisCyan, RoundedCornerShape(4.dp))
                                    .clickable { viewModel.adjustMicroClimateTemp(-1f) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("-1°", color = JarvisCyanLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(JarvisSurface)
                                    .border(1.dp, JarvisGold, RoundedCornerShape(4.dp))
                                    .clickable { viewModel.adjustMicroClimateTemp(1f) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+1°", color = JarvisGoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val tempStr = WeatherUnitFormatter.formatTemp(weather.tempCelsius, unitMode)
                        val windStr = WeatherUnitFormatter.formatWind(weather.windKmh, unitMode)
                        viewModel.sendUserMessage(
                            "Give me a concise flight and weather briefing for ${weather.name} (${weather.coordinates}): " +
                                "$tempStr, ${weather.condition}, wind $windStr ${weather.windDirection}."
                        )
                        viewModel.setTab(0)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisCyan.copy(alpha = 0.2f),
                        contentColor = JarvisCyanLight
                    ),
                    border = BorderStroke(1.dp, JarvisCyan),
                    shape = CutCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ask_jarvis_weather_btn")
                ) {
                    Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "AI FLIGHT & WEATHER BRIEFING",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherTelemetryBadge(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(JarvisSurface)
            .border(1.dp, JarvisBorderMuted, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisTextMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = JarvisTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            )
        }
    }
}

@Composable
fun HourlyForecastCard(
    item: HourlyForecastItem,
    unitMode: WeatherUnitMode = WeatherUnitMode.AUTO
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(JarvisSurface)
            .border(1.dp, JarvisBorderMuted, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisTextMuted,
                    fontSize = 9.sp
                )
            )
            Text(text = item.icon, fontSize = 18.sp)
            Text(
                text = WeatherUnitFormatter.formatTempShort(item.tempC, unitMode),
                style = MaterialTheme.typography.bodySmall.copy(
                    color = JarvisCyanLight,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            )
            Text(
                text = item.condition,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = JarvisTextSecondary,
                    fontSize = 8.sp
                )
            )
        }
    }
}
