package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.ChargingSessionEntity
import com.example.domain.model.FeatureClassification
import com.example.ui.components.AmoledCard
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.PeriodReportsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SessionComparisonCard
import com.example.ui.components.SmartInsightsCard
import com.example.ui.components.TelemetryLineChart
import com.example.ui.components.TelemetryTile
import com.example.ui.components.ThermalIntelligenceCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.UltraChargeUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HealthCenterScreen(
    state: UltraChargeUiState,
    onRecordSnapshot: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val health = state.healthEstimate
    val drain = state.drainAnalytics

    val tempSeries = remember(state.samples) {
        state.samples.sortedBy { it.timestampMs }.mapNotNull { it.tempCelsius }
    }
    val powerSeries = remember(state.samples) {
        state.samples.sortedBy { it.timestampMs }.filter { it.isCharging }.mapNotNull { it.powerWatts }
    }
    val currentSeries = remember(state.samples) {
        state.samples.sortedBy { it.timestampMs }.filter { it.isCharging }.mapNotNull { it.currentMa?.let { ma -> kotlin.math.abs(ma) } }
    }
    val voltageSeries = remember(state.samples) {
        state.samples.sortedBy { it.timestampMs }.mapNotNull { it.voltageMv?.toDouble() }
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery Health",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Local Room analytics, thermal history & charge sessions",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = onRecordSnapshot,
                        modifier = Modifier.testTag("record_snapshot_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = AmoledBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Log", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Battery Health Estimate Card
            item {
                AmoledCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    accentBorderColor = ChargeEmerald.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Battery health",
                                tint = ChargeEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Text("Health Estimate", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        ClassificationBadge(health.classification)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = health.estimatedPercent?.let { "$it%" } ?: "N/A",
                                style = MaterialTheme.typography.displaySmall,
                                color = if (health.estimatedPercent != null) ChargeEmerald else TextMuted
                            )
                            Text(
                                text = "OS Status: ${health.systemHealthLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSoft
                        ) {
                            Text(
                                text = health.accuracyLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChargeEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }

                    health.estimatedPercent?.let { pct ->
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = ChargeEmerald,
                            trackColor = CardStroke
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = health.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Observed Cycles: ${health.estimatedCycles?.let { "%.2f".format(it) } ?: "N/A"}  •  ${health.cycleSourceNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }

            // Drain & Charging Summary Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryTile(
                        label = "Drain Rate",
                        value = drain.dischargeRatePctPerHour?.let { "%.1f".format(it) } ?: "N/A",
                        unit = "%/hr",
                        icon = Icons.AutoMirrored.Rounded.TrendingDown,
                        accentColor = WarmAmber,
                        note = if (drain.dischargeRatePctPerHour != null) "From logged discharge" else "Needs more samples",
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryTile(
                        label = "Peak Power",
                        value = drain.peakChargingPowerWatts?.let { "%.1f".format(it) } ?: "N/A",
                        unit = "W",
                        icon = Icons.Rounded.Bolt,
                        accentColor = ElectricCyan,
                        note = "${drain.sampleCount} total samples",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Smart Charging Intelligence & Daily/Weekly Reports
            item {
                SmartInsightsCard(insights = state.smartInsights)
            }

            item {
                ThermalIntelligenceCard(thermal = state.smartInsights.thermalIntelligence)
            }

            item {
                PeriodReportsCard(
                    daily = state.smartInsights.dailyReport,
                    weekly = state.smartInsights.weeklyReport
                )
            }

            // Temperature History Chart
            item {
                SectionHeader(
                    title = "Temperature History",
                    subtitle = "Recorded from real device thermal sensor",
                    trailing = { ClassificationBadge(FeatureClassification.FULLY_FUNCTIONAL) }
                )
            }

            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    TelemetryLineChart(
                        values = tempSeries,
                        lineColor = WarmAmber,
                        unitSuffix = "°C",
                        emptyTitle = "Collecting temperature samples",
                        emptySubtitle = "Tap 'Log' or turn on Live Background Monitor to plot real °C history."
                    )
                }
            }

            // Charging Power Curve Chart
            item {
                SectionHeader(
                    title = "Charging Power Curve",
                    subtitle = "Battery-side estimated wattage during plugged-in sessions"
                )
            }

            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    TelemetryLineChart(
                        values = powerSeries,
                        lineColor = ElectricCyan,
                        unitSuffix = "W",
                        emptyTitle = "No charging curve yet",
                        emptySubtitle = "Plug in your charger with Live Background Monitor enabled to record real watts."
                    )
                }
            }

            // Current History Chart
            item {
                SectionHeader(
                    title = "Current History (mA)",
                    subtitle = "Measured absolute charging current samples"
                )
            }

            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    TelemetryLineChart(
                        values = currentSeries,
                        lineColor = ChargeEmerald,
                        unitSuffix = "mA",
                        emptyTitle = "No current curve yet",
                        emptySubtitle = "Plug in while monitoring to capture real current samples."
                    )
                }
            }

            // Voltage History Chart
            item {
                SectionHeader(
                    title = "Voltage History (mV)",
                    subtitle = "Aggregate pack terminal voltage trend"
                )
            }

            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    TelemetryLineChart(
                        values = voltageSeries,
                        lineColor = ElectricBlue,
                        unitSuffix = "mV",
                        emptyTitle = "Collecting voltage samples",
                        emptySubtitle = "Tap 'Log' or keep Live Monitor enabled to chart voltage."
                    )
                }
            }

            // Session Comparison Card
            item {
                SessionComparisonCard(comparison = state.smartInsights.sessionComparison)
            }

            // Charging Session History
            item {
                SectionHeader(
                    title = "Session History",
                    subtitle = "${state.sessions.size} session(s) stored in Room database",
                    trailing = {
                        if (state.sessions.isNotEmpty() || state.samples.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearHistory,
                                border = BorderStroke(1.dp, CardStroke),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                            }
                        }
                    }
                )
            }

            if (state.sessions.isEmpty()) {
                item {
                    AmoledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "No charging sessions recorded yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "Enable Live Background Monitor while charging to save real session stats.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(state.sessions, key = { it.id }) { session ->
                    SessionHistoryCard(
                        session = session,
                        onDelete = { onDeleteSession(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryCard(
    session: ChargingSessionEntity,
    onDelete: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    val startStr = dateFmt.format(Date(session.startTimeMs))
    val durationMin = (((session.endTimeMs ?: System.currentTimeMillis()) - session.startTimeMs) / 60_000L).coerceAtLeast(1L)

    AmoledCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${session.startPercent}% → ${session.endPercent}%",
                        style = MonoMetricLarge,
                        color = ElectricCyan
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (session.isComplete) EmeraldSoft else CardStroke
                    ) {
                        Text(
                            text = if (session.isComplete) "Done" else "Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (session.isComplete) ChargeEmerald else TextPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$startStr • ${session.plugType} • ${durationMin}m • ${session.modeName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_session_${session.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete session",
                    tint = TextMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Peak: ${session.maxPowerWatts?.let { "%.1f W".format(it) } ?: "N/A"}",
                style = MaterialTheme.typography.labelSmall,
                color = ChargeEmerald
            )
            Text(
                text = "Avg: ${session.avgPowerWatts?.let { "%.1f W".format(it) } ?: "N/A"}",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricBlue
            )
            Text(
                text = "Max Temp: ${session.maxTempCelsius?.let { "%.1f°C".format(it) } ?: "N/A"}",
                style = MaterialTheme.typography.labelSmall,
                color = WarmAmber
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Avg Curr: ${session.avgCurrentMa?.let { "%.0f mA".format(it) } ?: "N/A"}",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan
            )
            val voltLabel = when {
                session.minVoltageMv != null && session.maxVoltageMv != null && session.minVoltageMv != session.maxVoltageMv ->
                    "${session.minVoltageMv}–${session.maxVoltageMv} mV"
                session.avgVoltageMv != null -> "${session.avgVoltageMv} mV"
                else -> "N/A"
            }
            Text(
                text = "Volt: $voltLabel",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
