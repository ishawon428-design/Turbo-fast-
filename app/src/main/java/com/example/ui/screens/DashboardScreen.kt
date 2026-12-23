package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.FeatureClassification
import com.example.domain.model.ThermalState
import com.example.ui.components.AmoledCard
import com.example.ui.components.BatteryArcGauge
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryTile
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CardStrokeBright
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.UltraChargeUiState
import kotlin.math.abs

@Composable
fun DashboardScreen(
    state: UltraChargeUiState,
    onRefresh: () -> Unit,
    onToggleService: (Boolean) -> Unit,
    onOpenTurbo: () -> Unit,
    onOpenLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val settings = state.settings

    val tempOverLimit = snap.temperatureCelsius != null &&
        snap.temperatureCelsius >= settings.thermalAlertThresholdC

    val sessionStartMs = state.activeSessionStartMs
    var elapsedSeconds by remember(sessionStartMs, snap.isPlugged) {
        mutableLongStateOf(
            if (snap.isPlugged && sessionStartMs != null) {
                ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            }
        )
    }

    LaunchedEffect(snap.isPlugged, sessionStartMs) {
        if (snap.isPlugged && sessionStartMs != null) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
                delay(1_000L)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ULTRA CHARGE PRO",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(
                                        if (settings.serviceEnabled) ChargeEmerald else ElectricCyan,
                                        CircleShape
                                    )
                            )
                            Text(
                                text = if (snap.isHuaweiP30Pro) {
                                    "Huawei P30 Pro • Android ${snap.androidVersion}"
                                } else {
                                    "${snap.deviceManufacturer} ${snap.deviceModel} • Android ${snap.androidVersion}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("dashboard_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh live telemetry",
                            tint = ElectricCyan
                        )
                    }
                }
            }

            // Thermal Warning Banner (shown only when real temp >= user limit)
            item {
                AnimatedVisibility(visible = tempOverLimit) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CrimsonSoft,
                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Temperature warning",
                                tint = AlertCrimson,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cooling Alert: %.1f°C".format(snap.temperatureCelsius ?: 0.0),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AlertCrimson
                                )
                                Text(
                                    text = "Above your %.0f°C threshold. Lower brightness, pause heavy use, or remove phone case.".format(
                                        settings.thermalAlertThresholdC
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Hero Animated Battery Arc Gauge
            item {
                AmoledCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorderColor = if (snap.isCharging) ElectricCyan.copy(alpha = 0.45f) else CardStrokeBright
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        BatteryArcGauge(
                            percentage = snap.percentage,
                            isCharging = snap.isCharging,
                            isFull = snap.isFull,
                            plugType = snap.plugType,
                            statusLabel = snap.statusLabel,
                            powerWatts = snap.powerWatts,
                            thermalState = snap.thermalState,
                            animationEnabled = settings.chargingAnimationEnabled
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Active Mode & ETA Pill Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CyanGlowSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = settings.activeMode.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                            }
                        }

                        Text(
                            text = formatEtaLabel(snap.estimatedTimeToFullMinutes, snap.isFull, snap.isCharging),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (snap.isCharging) ChargeEmerald else TextSecondary
                        )
                    }

                    if (snap.isPlugged && sessionStartMs != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("charging_session_timer"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Session Timer",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = formatElapsedTimer(elapsedSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                    }
                }
            }

            // Prominent TURBO OPTIMIZE Control Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0A1424),
                    border = BorderStroke(
                        1.dp,
                        Brush.horizontalGradient(listOf(ElectricBlue, ElectricCyan))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TURBO OPTIMIZE",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ElectricCyan
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Safe brightness, timeout & Battery Saver shortcuts. Does not alter hardware wattage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onOpenTurbo,
                            modifier = Modifier.testTag("turbo_optimize_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Live Telemetry Section
            item {
                SectionHeader(
                    title = "Live Telemetry",
                    subtitle = "Direct Android BatteryManager values (N/A if unavailable)",
                    trailing = {
                        ClassificationBadge(FeatureClassification.HARDWARE_DEPENDENT)
                    }
                )
            }

            item {
                val powerStr = snap.powerWatts?.let { "%.2f".format(it) } ?: "N/A"
                val voltStr = snap.voltageMv?.toString() ?: "N/A"
                val currStr = snap.currentNowMa?.let {
                    val sign = if (it > 0 && snap.isCharging) "+" else ""
                    "$sign%.0f".format(if (snap.isCharging) abs(it) else it)
                } ?: "N/A"
                val tempStr = snap.temperatureCelsius?.let { "%.1f".format(it) } ?: "N/A"

                val tempAccent = when (snap.thermalState) {
                    ThermalState.CRITICAL -> AlertCrimson
                    ThermalState.ELEVATED, ThermalState.WARM -> WarmAmber
                    ThermalState.OPTIMAL -> ChargeEmerald
                    else -> ElectricCyan
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            label = "Power",
                            value = powerStr,
                            unit = "W",
                            icon = Icons.Rounded.ElectricBolt,
                            accentColor = if (snap.isCharging) ChargeEmerald else ElectricCyan,
                            note = snap.batterySidePowerLabel,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            label = "Voltage",
                            value = voltStr,
                            unit = "mV",
                            icon = Icons.Rounded.ElectricMeter,
                            accentColor = ElectricBlue,
                            note = snap.voltageMv?.let { "%.2f V pack".format(it / 1000.0) } ?: "Unavailable",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            label = "Current",
                            value = currStr,
                            unit = "mA",
                            icon = Icons.Rounded.Bolt,
                            accentColor = ElectricCyan,
                            note = snap.currentUnitNote,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            label = "Temperature",
                            value = tempStr,
                            unit = "°C",
                            icon = Icons.Rounded.Thermostat,
                            accentColor = tempAccent,
                            note = snap.thermalState.label,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            label = "Charge Tech",
                            value = snap.plugType,
                            unit = "",
                            icon = Icons.Rounded.VerifiedUser,
                            accentColor = ElectricBlue,
                            note = snap.detectedChargeTier,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            label = "ETA Full",
                            value = snap.estimatedTimeToFullMinutes?.let {
                                if (it == 0) "Full" else formatMinutesCompact(it)
                            } ?: "N/A",
                            unit = "",
                            icon = Icons.Rounded.Schedule,
                            accentColor = ChargeEmerald,
                            note = snap.etaSourceNote,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Live Foreground Service Toggle Card
            item {
                AmoledCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    accentBorderColor = if (settings.serviceEnabled) ChargeEmerald.copy(alpha = 0.5f) else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (settings.serviceEnabled) EmeraldSoft else CyanGlowSoft,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Live background monitor",
                                    tint = if (settings.serviceEnabled) ChargeEmerald else ElectricCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Live Background Monitor",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (settings.serviceEnabled) {
                                        "Active • Logging sessions & watching alarms"
                                    } else {
                                        "Enable persistent telemetry & thermal alerts"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = settings.serviceEnabled,
                            onCheckedChange = onToggleService,
                            modifier = Modifier.testTag("live_service_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = ChargeEmerald,
                                uncheckedThumbColor = TextSecondary
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ClassificationBadge(FeatureClassification.FULLY_FUNCTIONAL)
                }
            }

            // Dual-Cell Quick Card
            item {
                AmoledCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenLab
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dual-Cell Battery Lab",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.dualCellAnalysis.configurationLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan
                            )
                        }
                        ClassificationBadge(FeatureClassification.HARDWARE_DEPENDENT)
                    }
                }
            }

            // Honest Disclaimer Footer
            item {
                Text(
                    text = "Rootless safety guarantee: Estimated watts reflect battery-side power (V × I), not wall-charger input power. Ultra Charge Pro never fakes sensor values, claims software-enabled 40W SuperCharge, modifies voltage, or bypasses thermal protection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun formatElapsedTimer(totalSeconds: Long): String {
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return if (h > 0L) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

private fun formatMinutesCompact(totalMinutes: Int): String {
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

private fun formatEtaLabel(minutes: Int?, isFull: Boolean, isCharging: Boolean): String {
    return when {
        isFull -> "Battery Full"
        !isCharging -> "On Battery"
        minutes == null -> "ETA: N/A"
        minutes == 0 -> "Almost Full"
        else -> "Est. ${formatMinutesCompact(minutes)} left"
    }
}
