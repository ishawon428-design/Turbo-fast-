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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.model.FeatureClassification
import com.example.ui.components.AmoledCard
import com.example.ui.components.CellTopology
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.DualCellSchematicCanvas
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InfoVioletSoft
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.UltraChargeUiState

@Composable
fun DualCellLabScreen(
    state: UltraChargeUiState,
    onOpenDiagnostics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val snap = state.snapshot
    val dual = state.dualCellAnalysis
    var selectedTopology by remember { mutableStateOf(CellTopology.SINGLE_1S) }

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
                Column {
                    Text(
                        text = "Dual-Cell Lab",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Pack voltage analysis, topology diagrams & hardware diagnostics",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Dual-Cell Detection Readout
            item {
                AmoledCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    accentBorderColor = if (dual.isDualCellVoltageDetected) ChargeEmerald else ElectricCyan.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Science,
                                contentDescription = "Dual-cell analysis",
                                tint = ElectricCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = dual.configurationLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        ClassificationBadge(dual.classification)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = dual.detectionNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    dual.huaweiArchitectureNote?.let { note ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfoVioletSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Independent Cell Measurement Audit (zero fabricated cell readings)
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Independent Cell Measurements",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        ClassificationBadge(FeatureClassification.ANDROID_RESTRICTED)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    DiagnosticRow(
                        label = "Aggregate Pack Voltage",
                        value = dual.measuredVoltageMv?.let { "$it mV (exposed)" } ?: "N/A"
                    )
                    DiagnosticRow(label = "Cell 1 Individual Voltage", value = "NOT EXPOSED")
                    DiagnosticRow(label = "Cell 2 Individual Voltage", value = "NOT EXPOSED")
                    DiagnosticRow(label = "Inter-Cell Balance Delta", value = "NOT EXPOSED")
                    DiagnosticRow(
                        label = "Verified Configuration",
                        value = if (snap.isHuaweiP30Pro) "1S Li-Po 4200 mAh (Model Profile)" else "Unverified (Pack API only)",
                        isLast = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rootless Android exposes only aggregate pack voltage. Individual cell taps are never fabricated or controlled by software.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            // Interactive Series / Parallel Educational Visualization
            item {
                SectionHeader(
                    title = "Series / Parallel Schematic",
                    subtitle = "Educational topology diagram — does not control circuitry",
                    trailing = {
                        ClassificationBadge(FeatureClassification.INFORMATIONAL_ONLY)
                    }
                )
            }

            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CellTopology.entries.forEach { topo ->
                            FilterChip(
                                selected = selectedTopology == topo,
                                onClick = { selectedTopology = topo },
                                label = { Text(topo.label.substringBefore(" ")) },
                                modifier = Modifier.testTag("topology_chip_${topo.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanGlowSoft,
                                    selectedLabelColor = ElectricCyan,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedTopology == topo,
                                    borderColor = CardStroke,
                                    selectedBorderColor = ElectricCyan
                                )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    DualCellSchematicCanvas(
                        topology = selectedTopology,
                        isCharging = snap.isCharging
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${selectedTopology.label}  •  ${selectedTopology.formula}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = selectedTopology.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Voltage & Temperature Analysis Side-by-Side
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AmoledCard(modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.ElectricMeter,
                            contentDescription = "Voltage analysis",
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Voltage Analysis", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dual.measuredVoltageMv?.let { "$it mV" } ?: "N/A",
                            style = MonoMetricMedium,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(dual.voltageStatus, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(dual.nominalVoltageLabel, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        dual.voltageDeltaFromNominalMv?.let { delta ->
                            val sign = if (delta >= 0) "+" else ""
                            Text("Δ nominal: $sign$delta mV", style = MaterialTheme.typography.labelSmall, color = ChargeEmerald)
                        }
                    }

                    AmoledCard(modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = "Temperature analysis",
                            tint = WarmAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Thermal Analysis", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = snap.temperatureCelsius?.let { "%.1f °C".format(it) } ?: "N/A",
                            style = MonoMetricMedium,
                            color = WarmAmber
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(snap.thermalState.label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        state.drainAnalytics.maxTemperatureC?.let { maxT ->
                            Text("Peak logged: %.1f°C".format(maxT), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        state.drainAnalytics.minTemperatureC?.let { minT ->
                            Text("Min logged: %.1f°C".format(minT), style = MaterialTheme.typography.labelSmall, color = ChargeEmerald)
                        }
                    }
                }
            }

            // Battery Diagnostics Matrix
            item {
                SectionHeader(
                    title = "Hardware Diagnostics",
                    subtitle = "Raw values exposed by Android BatteryManager & Build",
                    trailing = {
                        ClassificationBadge(FeatureClassification.HARDWARE_DEPENDENT)
                    }
                )
            }

            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperBoard,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Raw Fuel-Gauge Properties", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    DiagnosticRow("Battery Technology", snap.technology ?: "N/A")
                    DiagnosticRow("BatteryManager Health", snap.healthLabel)
                    DiagnosticRow("Level / Scale Raw", if (snap.levelRaw >= 0) "${snap.levelRaw} / ${snap.scaleRaw}" else "N/A")
                    DiagnosticRow("Current Raw (NOW)", snap.currentRawValue?.toString() ?: "N/A")
                    DiagnosticRow("Current Raw (AVG)", snap.currentAvgRawValue?.toString() ?: "N/A")
                    DiagnosticRow("Current Normalization", snap.currentUnitNote)
                    DiagnosticRow("CHARGE_COUNTER (µAh)", snap.chargeCounterUah?.toString() ?: "N/A")
                    DiagnosticRow("ENERGY_COUNTER (nWh)", snap.energyCounterNwh?.toString() ?: "N/A")
                    DiagnosticRow("Design Capacity (Profile)", snap.designCapacityMah?.let { "$it mAh" } ?: "N/A")
                    DiagnosticRow("Manufacturer / Model", "${snap.deviceManufacturer} / ${snap.deviceModel}")
                    DiagnosticRow("Product / Android SDK", "${snap.deviceProduct} • API ${snap.sdkInt}", isLast = true)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenDiagnostics,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_diagnostics_from_lab"),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "Open Device Diagnostics & Report",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    isLast: Boolean = false
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = if (value == "N/A") TextMuted else Color(0xFFE3F2FD)
            )
        }
        if (!isLast) {
            HorizontalDivider(color = DividerSubtle)
        }
    }
}
