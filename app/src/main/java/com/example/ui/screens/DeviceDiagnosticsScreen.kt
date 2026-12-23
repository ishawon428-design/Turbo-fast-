package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.DiagnosticStatus
import com.example.ui.components.AmoledCard
import com.example.ui.components.BatterySafetyCard
import com.example.ui.components.ChargingDiagnosticsCard
import com.example.ui.components.CompatibilityEngineCard
import com.example.ui.components.HardwareProfileCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.UltraChargeUiState

@Composable
fun DeviceDiagnosticsScreen(
    state: UltraChargeUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val report = state.diagnosticsReport
    var selectedFilter by remember { mutableStateOf<DiagnosticStatus?>(null) }

    val filteredItems = remember(report.items, selectedFilter) {
        if (selectedFilter == null) report.items
        else report.items.filter { it.status == selectedFilter }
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header bar with Back, Refresh, Copy, Share
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("diagnostics_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = ElectricCyan
                            )
                        }
                        Column {
                            Text(
                                text = "Device Diagnostics",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Hardware API availability & audit report",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("diagnostics_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh diagnostics",
                                tint = ElectricCyan
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "Ultra Charge Pro Diagnostics",
                                        buildExtendedDiagnosticsText(state)
                                    )
                                )
                                onNotify("Diagnostics report copied")
                            },
                            modifier = Modifier.testTag("diagnostics_copy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy diagnostics report",
                                tint = TextPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Ultra Charge Pro Diagnostics Report")
                                    putExtra(Intent.EXTRA_TEXT, buildExtendedDiagnosticsText(state))
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share diagnostics report"))
                                }
                            },
                            modifier = Modifier.testTag("diagnostics_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share diagnostics report",
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            }

            // Diagnostics Report Summary Counters
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryCounterTile(
                        label = "Available",
                        count = report.availableCount,
                        accent = ChargeEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCounterTile(
                        label = "Estimated",
                        count = report.estimatedCount,
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCounterTile(
                        label = "Restricted",
                        count = report.restrictedCount,
                        accent = WarmAmber,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryCounterTile(
                        label = "Unsupported",
                        count = report.unsupportedCount,
                        accent = AlertCrimson,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Safe Device & Build Information Card
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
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
                        Text(
                            text = "Device & Build Information",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    DiagInfoRow("Manufacturer / Model", "${report.manufacturer} ${report.model}".trim())
                    DiagInfoRow("Android Version", "${report.androidVersion} (API ${report.sdkInt})")
                    DiagInfoRow("EMUI Version", report.emuiVersion ?: "Not exposed / N/A")
                    DiagInfoRow("Security Patch", report.securityPatch ?: "N/A")
                    DiagInfoRow("Device / Board", "${report.deviceCodeName} / ${report.board}")
                    DiagInfoRow("Hardware Platform", report.hardware.ifBlank { "N/A" })
                    DiagInfoRow("Build Display / Type", "${report.buildDisplay} (${report.buildType})")
                    DiagInfoRow("Kernel Version", report.kernelVersion ?: "Not accessible", isLast = true)

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = ChargeEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "No sensitive identifiers (IMEI, Serial, Android ID, MAC) are read or exposed.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChargeEmerald
                        )
                    }
                }
            }

            // Power Calculation Distinction Notice
            item {
                AmoledCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorderColor = ElectricCyan.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = "Battery-Side vs. Charger Input Power",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Displayed watts use P = Voltage (V) × Current (A) measured at the battery terminals. Actual wall-charger input power (e.g., Huawei 40W SuperCharge 10V/4A negotiation) is kernel-private and higher due to ~10–18% cable and DC-DC conversion losses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Phase 4: Automatic Hardware Profile
            state.hardwareProfile?.let { profile ->
                item {
                    HardwareProfileCard(profile = profile)
                }
            }

            // Phase 4: Charging Diagnostics Engine
            state.chargingDiagnostics?.let { diag ->
                item {
                    ChargingDiagnosticsCard(diag = diag)
                }
            }

            // Phase 4: Battery Safety Engine
            item {
                BatterySafetyCard(safety = state.batterySafetyReport)
            }

            // Phase 4: 5-Tier Feature Compatibility Engine
            if (state.compatibilityEntries.isNotEmpty()) {
                item {
                    CompatibilityEngineCard(entries = state.compatibilityEntries)
                }
            }

            // Filter Chips for Diagnostics Report
            item {
                SectionHeader(
                    title = "API & Hardware Report",
                    subtitle = "Showing ${filteredItems.size} of ${report.items.size} checks"
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All (${report.items.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanGlowSoft,
                            selectedLabelColor = ElectricCyan
                        )
                    )
                    DiagnosticStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedFilter == st,
                            onClick = { selectedFilter = if (selectedFilter == st) null else st },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("diag_filter_${st.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanGlowSoft,
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }
            }

            // Report Items List
            items(filteredItems, key = { it.name }) { item ->
                val (fg, bg) = when (item.status) {
                    DiagnosticStatus.AVAILABLE -> ChargeEmerald to EmeraldSoft
                    DiagnosticStatus.ESTIMATED -> ElectricCyan to CyanGlowSoft
                    DiagnosticStatus.RESTRICTED -> WarmAmber to AmberSoft
                    DiagnosticStatus.UNSUPPORTED -> AlertCrimson to CrimsonSoft
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0A1019),
                    border = BorderStroke(1.dp, CardStroke),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = bg,
                                border = BorderStroke(0.5.dp, fg.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .background(fg, CircleShape)
                                    )
                                    Text(
                                        text = item.status.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.valueText,
                            style = MaterialTheme.typography.labelMedium,
                            color = fg
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "API: ${item.apiSource}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (state.snapshot.lastErrorNote != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonSoft,
                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Last read warning: ${state.snapshot.lastErrorNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SummaryCounterTile(
    label: String,
    count: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A1220),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MonoMetricLarge,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DiagInfoRow(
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
                modifier = Modifier.weight(0.45f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = if (value == "N/A" || value.startsWith("Not ")) TextMuted else Color(0xFFE3F2FD),
                modifier = Modifier.weight(0.55f)
            )
        }
        if (!isLast) {
            HorizontalDivider(color = DividerSubtle)
        }
    }
}

private fun buildExtendedDiagnosticsText(state: UltraChargeUiState): String {
    val sb = StringBuilder()
    sb.append(state.diagnosticsReport.toPlainTextReport())

    state.hardwareProfile?.let { hw ->
        sb.appendLine()
        sb.appendLine("--- Automatic Hardware Profile ---")
        sb.appendLine("Device: ${hw.deviceManufacturer} ${hw.deviceModel} (${hw.deviceCodeName}/${hw.product})")
        sb.appendLine("Board: ${hw.board}")
        sb.appendLine("Android: ${hw.androidVersion} (API ${hw.sdkInt}) | Patch: ${hw.securityPatch ?: "N/A"}")
        sb.appendLine("EMUI: ${hw.emuiVersion ?: "N/A"} | Kernel: ${hw.kernelVersion ?: "Not accessible"}")
        sb.appendLine("CPU: ${hw.cpuHardware ?: "N/A"} | Cores: ${hw.cpuCoreCount} | ABIs: ${hw.cpuAbis.joinToString(", ")}")
        sb.appendLine("GPU GLES: ${hw.gpuOpenGlVersion ?: "N/A"}")
        if (hw.totalRamMb != null && hw.availableRamMb != null) {
            sb.appendLine("RAM: ${hw.availableRamMb} MB free / ${hw.totalRamMb} MB total")
        }
        sb.appendLine("Charging Interface: ${hw.chargingInterfaceSummary}")
        sb.appendLine("Active BatteryManager APIs: ${hw.availableBatteryApis.joinToString(", ").ifBlank { "None" }}")
    }

    state.chargingDiagnostics?.let { diag ->
        sb.appendLine()
        sb.appendLine("--- Charging Diagnostics ---")
        val cv = diag.currentCoeffOfVariationPct?.let { " (CV %.1f%%)".format(it) } ?: ""
        sb.appendLine("Current Stability: ${diag.currentStabilityLabel}$cv")
        sb.appendLine("Voltage Trend: ${diag.voltageTrendLabel}")
        sb.appendLine("Temperature: ${diag.temperatureSummary}")
        sb.appendLine("Source Sanity: ${diag.chargingSourceSanity}")
        sb.appendLine("Session Consistency: ${diag.sessionConsistencyLabel}")
        sb.appendLine("Note: ${diag.chargerWattageNote}")
    }

    val safety = state.batterySafetyReport
    sb.appendLine()
    sb.appendLine("--- Battery Safety Engine ---")
    sb.appendLine("Overall Status: ${safety.overallSeverity.label.uppercase()}")
    safety.findings.forEach { f ->
        sb.appendLine("[${f.severity.label.uppercase()}] ${f.title}: ${f.detail}")
    }
    sb.appendLine("Interrupted Sessions: ${safety.interruptedSessionCount}")
    sb.appendLine("Health Trend: ${safety.healthTrendLabel}")
    sb.appendLine(safety.thermalProtectionNote)

    if (state.compatibilityEntries.isNotEmpty()) {
        sb.appendLine()
        sb.appendLine("--- Feature Compatibility Engine ---")
        state.compatibilityEntries.forEach { entry ->
            sb.appendLine("[${entry.level.label}] ${entry.feature} (${entry.category}): ${entry.explanation}")
        }
    }

    return sb.toString()
}
