package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.MetricTrend
import com.example.domain.model.PeriodReport
import com.example.domain.model.SessionComparison
import com.example.domain.model.SmartChargingInsights
import com.example.domain.model.ThermalIntelligence
import com.example.domain.model.TrendDirection
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber

@Composable
fun SmartInsightsCard(
    insights: SmartChargingInsights,
    modifier: Modifier = Modifier
) {
    AmoledCard(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        accentBorderColor = ElectricCyan.copy(alpha = 0.4f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Insights,
                contentDescription = "Smart charging insights",
                tint = ElectricCyan,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Smart Charging Intelligence",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = insights.chargingSpeedLabel,
            style = MaterialTheme.typography.titleSmall,
            color = ElectricCyan
        )
        Text(
            text = "${insights.efficiencyIndicator} — ${insights.efficiencyNote}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrendPill(insights.currentTrend, ElectricCyan, Modifier.weight(1f))
            TrendPill(insights.voltageTrend, ElectricBlue, Modifier.weight(1f))
            TrendPill(insights.temperatureTrend, WarmAmber, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TrendPill(
    trend: MetricTrend,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val icon = when (trend.direction) {
        TrendDirection.RISING -> Icons.AutoMirrored.Rounded.TrendingUp
        TrendDirection.FALLING -> Icons.AutoMirrored.Rounded.TrendingDown
        else -> Icons.AutoMirrored.Rounded.TrendingFlat
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF070C14),
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = trend.direction.label, tint = accent, modifier = Modifier.size(14.dp))
                Text(trend.label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = trend.deltaText,
                style = MonoMetricSmall,
                color = if (trend.direction == TrendDirection.INSUFFICIENT_DATA) TextMuted else TextPrimary,
                maxLines = 1
            )
            Text(
                text = trend.direction.label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ThermalIntelligenceCard(
    thermal: ThermalIntelligence,
    modifier: Modifier = Modifier
) {
    val accent = if (thermal.isSafeForFastCharging) ChargeEmerald else AlertCrimson
    AmoledCard(
        modifier = modifier.fillMaxWidth(),
        accentBorderColor = accent.copy(alpha = 0.4f)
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
                    imageVector = Icons.Rounded.Thermostat,
                    contentDescription = "Thermal intelligence",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text("Thermal Intelligence", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (thermal.isSafeForFastCharging) EmeraldSoft else CrimsonSoft
            ) {
                Text(
                    text = if (thermal.isSafeForFastCharging) "COOL RANGE" else "HEAT CAUTION",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Live: ${thermal.currentTempC?.let { "%.1f °C".format(it) } ?: "N/A"} (${thermal.state.label})",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
            val slopeText = thermal.ratePer10MinC?.let {
                val sign = if (it >= 0) "+" else ""
                "$sign%.1f°C/10m".format(it)
            } ?: "Slope: N/A"
            Text(slopeText, style = MaterialTheme.typography.labelSmall, color = WarmAmber)
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = thermal.recommendation,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
fun SessionComparisonCard(
    comparison: SessionComparison?,
    modifier: Modifier = Modifier
) {
    AmoledCard(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                contentDescription = "Session comparison",
                tint = ElectricCyan,
                modifier = Modifier.size(20.dp)
            )
            Text("Session Comparison", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (comparison == null) {
            Text(
                text = "Log at least 2 charging sessions to compare average wattage, current, temperature, and charge gain.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        } else {
            Text(
                text = "Latest: ${comparison.latestLabel}  vs  Prev: ${comparison.previousLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DeltaStat("Avg Power", formatSigned(comparison.avgPowerDeltaW, "W", 1), ElectricCyan, Modifier.weight(1f))
                DeltaStat("Avg Current", formatSigned(comparison.avgCurrentDeltaMa, "mA", 0), ElectricBlue, Modifier.weight(1f))
                DeltaStat("Avg Temp", formatSigned(comparison.avgTempDeltaC, "°C", 1), WarmAmber, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Charge gain delta: ${if (comparison.gainedPctDelta >= 0) "+" else ""}${comparison.gainedPctDelta}%  •  Duration delta: ${if (comparison.durationDeltaMin >= 0) "+" else ""}${comparison.durationDeltaMin}m",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun DeltaStat(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF070C14),
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(value, style = MonoMetricSmall, color = if (value == "N/A") TextMuted else accent)
        }
    }
}

@Composable
fun PeriodReportsCard(
    daily: PeriodReport,
    weekly: PeriodReport,
    modifier: Modifier = Modifier
) {
    var showWeekly by remember { mutableStateOf(false) }
    val active = if (showWeekly) weekly else daily

    AmoledCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Usage & Charge Reports", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !showWeekly,
                    onClick = { showWeekly = false },
                    label = { Text("24h") },
                    modifier = Modifier.testTag("report_daily_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanGlowSoft,
                        selectedLabelColor = ElectricCyan
                    )
                )
                FilterChip(
                    selected = showWeekly,
                    onClick = { showWeekly = true },
                    label = { Text("7d") },
                    modifier = Modifier.testTag("report_weekly_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanGlowSoft,
                        selectedLabelColor = ElectricCyan
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${active.periodLabel} • ${active.sessionCount} session(s) • ${active.sampleCount} samples",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeltaStat("Charged", "${active.totalChargedPct}%", ChargeEmerald, Modifier.weight(1f))
            DeltaStat("Avg Power", active.avgPowerWatts?.let { "%.1f W".format(it) } ?: "N/A", ElectricCyan, Modifier.weight(1f))
            DeltaStat("Peak Power", active.peakPowerWatts?.let { "%.1f W".format(it) } ?: "N/A", ElectricBlue, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeltaStat("Avg Curr", active.avgCurrentMa?.let { "%.0f mA".format(it) } ?: "N/A", ElectricCyan, Modifier.weight(1f))
            DeltaStat("Avg Temp", active.avgTempCelsius?.let { "%.1f°C".format(it) } ?: "N/A", WarmAmber, Modifier.weight(1f))
            DeltaStat("Avg Volt", active.avgVoltageMv?.let { "$it mV" } ?: "N/A", TextPrimary, Modifier.weight(1f))
        }
    }
}

private fun formatSigned(value: Double?, unit: String, decimals: Int): String {
    if (value == null) return "N/A"
    val sign = if (value >= 0) "+" else ""
    return "$sign%.${decimals}f %s".format(value, unit)
}
