package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BatterySafetyReport
import com.example.domain.model.ChargingDiagnosticsSummary
import com.example.domain.model.CompatibilityEntry
import com.example.domain.model.CompatibilityLevel
import com.example.domain.model.HardwareProfile
import com.example.domain.model.SafetySeverity
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.InfoViolet
import com.example.ui.theme.InfoVioletSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HardwareProfileCard(
    profile: HardwareProfile,
    modifier: Modifier = Modifier
) {
    AmoledCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hardware_profile_card"),
        elevated = true
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = "Hardware profile",
                tint = ElectricCyan,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Automatic Hardware Profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = if (profile.isHuaweiP30Pro) "Target detected: Huawei P30 Pro" else "Auto-detected Android hardware",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (profile.isHuaweiP30Pro) ChargeEmerald else TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        ProfileRow("Device / Model", "${profile.deviceManufacturer} ${profile.deviceModel}".trim())
        ProfileRow("Codename / Product", "${profile.deviceCodeName} / ${profile.product}")
        ProfileRow("Board", profile.board.ifBlank { "N/A" })
        ProfileRow("Android / API", "${profile.androidVersion} (API ${profile.sdkInt})")
        ProfileRow("Security Patch", profile.securityPatch ?: "N/A")
        ProfileRow("EMUI Version", profile.emuiVersion ?: "Not exposed / N/A")
        ProfileRow("Kernel Version", profile.kernelVersion ?: "Not accessible")
        ProfileRow(
            "CPU / SoC",
            buildString {
                append(profile.cpuHardware ?: "Not exposed")
                append(" • ${profile.cpuCoreCount} cores")
                if (profile.cpuAbis.isNotEmpty()) {
                    append(" (${profile.cpuAbis.joinToString(", ")})")
                }
            }
        )
        ProfileRow("GPU (OpenGL ES)", profile.gpuOpenGlVersion ?: "Not accessible")
        Text(
            text = profile.gpuRendererNote,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        HorizontalDivider(color = DividerSubtle)
        val ramText = if (profile.totalRamMb != null && profile.availableRamMb != null) {
            val lowSuffix = if (profile.isLowMemory == true) " • Low Mem" else ""
            "${profile.availableRamMb} MB free / ${profile.totalRamMb} MB total$lowSuffix"
        } else {
            "Not accessible"
        }
        ProfileRow("System RAM", ramText)
        ProfileRow("Battery Tech / Health", "${profile.batteryTechnology ?: "N/A"} • ${profile.batteryHealthLabel}")
        ProfileRow("Charging Interface", profile.chargingInterfaceSummary, isLast = true)

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "ACTIVE BATTERYMANAGER APIS (${profile.availableBatteryApis.size})",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        if (profile.availableBatteryApis.isEmpty()) {
            Text(
                text = "No optional BatteryManager property counters reported on current poll.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                profile.availableBatteryApis.forEach { api ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CyanGlowSoft,
                        border = BorderStroke(0.5.dp, ElectricCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = api,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChargingDiagnosticsCard(
    diag: ChargingDiagnosticsSummary,
    modifier: Modifier = Modifier
) {
    AmoledCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("charging_diagnostics_card"),
        accentBorderColor = ElectricCyan.copy(alpha = 0.35f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Analytics,
                contentDescription = "Charging diagnostics",
                tint = ElectricCyan,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = "Charging Diagnostics Engine",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Signal stability, trends & session consistency",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        val stabilityText = if (diag.currentCoeffOfVariationPct != null) {
            "${diag.currentStabilityLabel} (CV %.1f%%)".format(diag.currentCoeffOfVariationPct)
        } else {
            diag.currentStabilityLabel
        }
        ProfileRow("Current Stability", stabilityText)
        ProfileRow("Voltage Trend", diag.voltageTrendLabel)
        ProfileRow("Temperature State", diag.temperatureSummary)
        ProfileRow("Source Sanity", diag.chargingSourceSanity)
        ProfileRow("Session Consistency", diag.sessionConsistencyLabel, isLast = true)

        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF070C14),
            border = BorderStroke(0.5.dp, CardStroke),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = diag.chargerWattageNote,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@Composable
fun BatterySafetyCard(
    safety: BatterySafetyReport,
    modifier: Modifier = Modifier
) {
    val (severityFg, severityBg, severityIcon) = when (safety.overallSeverity) {
        SafetySeverity.SAFE -> Triple(ChargeEmerald, EmeraldSoft, Icons.Rounded.CheckCircle)
        SafetySeverity.CAUTION -> Triple(WarmAmber, AmberSoft, Icons.Rounded.WarningAmber)
        SafetySeverity.ALERT -> Triple(AlertCrimson, CrimsonSoft, Icons.Rounded.ErrorOutline)
    }

    AmoledCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("battery_safety_card"),
        accentBorderColor = severityFg.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Battery safety engine",
                    tint = severityFg,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Battery Safety Engine",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Thermal, voltage & interruption checks",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = severityBg,
                border = BorderStroke(0.5.dp, severityFg.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = severityIcon,
                        contentDescription = safety.overallSeverity.label,
                        tint = severityFg,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = safety.overallSeverity.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = severityFg
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (safety.findings.isEmpty()) {
            Text(
                text = "Evaluating live battery safety telemetry…",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                safety.findings.forEach { finding ->
                    val (fg, bg) = when (finding.severity) {
                        SafetySeverity.SAFE -> ChargeEmerald to EmeraldSoft
                        SafetySeverity.CAUTION -> WarmAmber to AmberSoft
                        SafetySeverity.ALERT -> AlertCrimson to CrimsonSoft
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF070C14),
                        border = BorderStroke(0.5.dp, fg.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = finding.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = bg
                                ) {
                                    Text(
                                        text = finding.severity.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = finding.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        ProfileRow("Interrupted Sessions", "${safety.interruptedSessionCount} (<5 min, <3% gain)")
        ProfileRow("Health Trend", safety.healthTrendLabel, isLast = true)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = ChargeEmerald,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = safety.thermalProtectionNote,
                style = MaterialTheme.typography.labelSmall,
                color = ChargeEmerald
            )
        }
    }
}

@Composable
fun CompatibilityEngineCard(
    entries: List<CompatibilityEntry>,
    modifier: Modifier = Modifier
) {
    var selectedLevel by remember { mutableStateOf<CompatibilityLevel?>(null) }
    val filtered = remember(entries, selectedLevel) {
        if (selectedLevel == null) entries
        else entries.filter { it.level == selectedLevel }
    }
    val countsByLevel = remember(entries) {
        CompatibilityLevel.entries.associateWith { lvl -> entries.count { it.level == lvl } }
    }

    AmoledCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("compatibility_engine_card")
    ) {
        Text(
            text = "Feature Compatibility Engine",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary
        )
        Text(
            text = "5-tier automatic hardware & Android OS classification (${filtered.size}/${entries.size})",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Summary chips row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedLevel == null,
                onClick = { selectedLevel = null },
                label = { Text("All (${entries.size})") },
                modifier = Modifier.testTag("compat_filter_all"),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CyanGlowSoft,
                    selectedLabelColor = ElectricCyan
                )
            )
            CompatibilityLevel.entries.forEach { level ->
                val count = countsByLevel[level] ?: 0
                val (fg, bg) = compatibilityColors(level)
                FilterChip(
                    selected = selectedLevel == level,
                    onClick = { selectedLevel = if (selectedLevel == level) null else level },
                    label = { Text("${level.shortLabel} ($count)") },
                    modifier = Modifier.testTag("compat_filter_${level.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = bg,
                        selectedLabelColor = fg
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Text(
                text = "No features classified under this tier.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filtered.forEach { entry ->
                    val (fg, bg) = compatibilityColors(entry.level)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF070C14),
                        border = BorderStroke(0.5.dp, CardStroke),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = entry.feature,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.category.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = bg,
                                    border = BorderStroke(0.5.dp, fg.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .background(fg, CircleShape)
                                        )
                                        Text(
                                            text = entry.level.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun compatibilityColors(level: CompatibilityLevel): Pair<Color, Color> = when (level) {
    CompatibilityLevel.FULLY_SUPPORTED -> ChargeEmerald to EmeraldSoft
    CompatibilityLevel.PARTIALLY_SUPPORTED -> ElectricCyan to CyanGlowSoft
    CompatibilityLevel.HARDWARE_DEPENDENT -> InfoViolet to InfoVioletSoft
    CompatibilityLevel.ANDROID_RESTRICTED -> WarmAmber to AmberSoft
    CompatibilityLevel.NOT_AVAILABLE -> AlertCrimson to CrimsonSoft
}

@Composable
private fun ProfileRow(
    label: String,
    value: String,
    isLast: Boolean = false
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.weight(0.42f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = if (value == "N/A" || value.startsWith("Not ")) TextMuted else Color(0xFFE3F2FD),
                modifier = Modifier.weight(0.58f)
            )
        }
        if (!isLast) {
            HorizontalDivider(color = DividerSubtle)
        }
    }
}
