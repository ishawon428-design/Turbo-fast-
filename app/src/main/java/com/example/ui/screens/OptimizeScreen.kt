package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ChargingMode
import com.example.domain.model.FeatureClassification
import com.example.optimization.OptimizationController
import com.example.ui.components.AmoledCard
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.UltraChargeUiState
import kotlin.math.roundToInt

@Composable
fun OptimizeScreen(
    state: UltraChargeUiState,
    onSelectMode: (ChargingMode) -> Unit,
    onUpdatePreviewBrightness: (Int?) -> Unit,
    onApplySystemBrightness: (Int) -> Boolean,
    onApplyScreenTimeout: (Int) -> Boolean,
    onRefreshSystemState: () -> Unit,
    onRunTurboEngine: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val opt = state.optimizationState
    var brightnessSlider by remember(opt.systemBrightnessPercent, state.previewWindowBrightnessPct) {
        mutableFloatStateOf(
            (state.previewWindowBrightnessPct ?: opt.systemBrightnessPercent ?: 50).toFloat()
        )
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
                Column {
                    Text(
                        text = "Modes & Turbo",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Safe, rootless power-load controls & charging alert profiles",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Honest Safety Notice
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AmberSoft,
                    border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = WarmAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "No software can raise hardware-supported charging wattage (e.g., Huawei 40W SuperCharge). These controls safely cut screen and background draw while charging.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // TURBO OPTIMIZE Quick Panel
            item {
                SectionHeader(
                    title = "Turbo Optimize Engine",
                    subtitle = "Scan accessible power draw & apply permitted reductions",
                    trailing = {
                        ClassificationBadge(FeatureClassification.ANDROID_RESTRICTED)
                    }
                )
            }

            // Functional Turbo Engine Scan & Optimization Results Card
            item {
                val audit = state.turboAuditResult
                AmoledCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true,
                    accentBorderColor = ElectricCyan.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = "Power Consumption Audit",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = audit?.summary ?: "Tap Scan & Optimize to inspect Battery Saver, brightness, timeout, radios, memory pressure, and temperature.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onRunTurboEngine(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("turbo_scan_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanGlowSoft,
                                contentColor = ElectricCyan
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Scan Draw", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                if (!opt.canWriteSystemSettings) {
                                    OptimizationController.applyWindowBrightness(activity, 30)
                                    onUpdatePreviewBrightness(30)
                                }
                                onRunTurboEngine(true)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("turbo_apply_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Optimize Safe", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (audit != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            audit.items.forEach { check ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF070C14),
                                    border = BorderStroke(1.dp, if (check.isOptimal) ChargeEmerald.copy(alpha = 0.35f) else CardStroke),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(check.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                            Text(check.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = check.statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (check.isOptimal) ChargeEmerald else WarmAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Brightness Control Card
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BrightnessMedium,
                                contentDescription = "Brightness control",
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Display Brightness",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "${brightnessSlider.roundToInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (opt.canWriteSystemSettings) {
                            "Global brightness permission granted. Slide and tap Apply System."
                        } else {
                            "In-app preview works immediately. Grant Modify System Settings for global brightness."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Slider(
                        value = brightnessSlider,
                        onValueChange = {
                            brightnessSlider = it
                            val pct = it.roundToInt()
                            onUpdatePreviewBrightness(pct)
                            OptimizationController.applyWindowBrightness(activity, pct)
                        },
                        valueRange = 5f..100f,
                        modifier = Modifier.testTag("brightness_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan,
                            inactiveTrackColor = CardStroke
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val pct = brightnessSlider.roundToInt()
                                if (opt.canWriteSystemSettings) {
                                    onApplySystemBrightness(pct)
                                } else {
                                    OptimizationController.openWriteSettingsPermission(context)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("apply_brightness_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = AmoledBlack
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (opt.canWriteSystemSettings) "Apply System" else "Grant Permission",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onUpdatePreviewBrightness(null)
                                OptimizationController.applyWindowBrightness(activity, null)
                                onRefreshSystemState()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardStroke)
                        ) {
                            Text("Reset", color = TextPrimary)
                        }
                    }
                }
            }

            // Screen Timeout Card
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Screen timeout",
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Screen Timeout",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Current: ${opt.screenTimeoutSeconds?.let { if (it >= 60) "${it / 60} min" else "${it} sec" } ?: "N/A"} • Shorter timeout reduces screen-on heat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15 to "15s", 30 to "30s", 60 to "1m", 120 to "2m", 300 to "5m").forEach { (sec, label) ->
                            FilterChip(
                                selected = opt.screenTimeoutSeconds == sec,
                                onClick = {
                                    if (opt.canWriteSystemSettings) {
                                        onApplyScreenTimeout(sec)
                                    } else {
                                        OptimizationController.openDisplaySettings(context)
                                    }
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanGlowSoft,
                                    selectedLabelColor = ElectricCyan,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = opt.screenTimeoutSeconds == sec,
                                    borderColor = CardStroke,
                                    selectedBorderColor = ElectricCyan
                                )
                            )
                        }
                    }
                }
            }

            // System & Connectivity Shortcuts
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Safe System Shortcuts",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Battery Saver is currently: ${if (opt.isPowerSaveMode) "ON" else "OFF"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (opt.isPowerSaveMode) ChargeEmerald else TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShortcutTile(
                                label = "Battery Saver",
                                icon = Icons.Rounded.BatterySaver,
                                accent = ChargeEmerald,
                                onClick = { OptimizationController.openBatterySaverSettings(context) },
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutTile(
                                label = "Power Usage",
                                icon = Icons.Rounded.Memory,
                                accent = ElectricCyan,
                                onClick = { OptimizationController.openBatteryUsageSettings(context) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShortcutTile(
                                label = "Wi-Fi Panel",
                                icon = Icons.Rounded.Wifi,
                                accent = ElectricBlue,
                                onClick = { OptimizationController.openWifiPanel(context) },
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutTile(
                                label = "Bluetooth",
                                icon = Icons.Rounded.Bluetooth,
                                accent = ElectricBlue,
                                onClick = { OptimizationController.openBluetoothSettings(context) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShortcutTile(
                                label = "Airplane Mode",
                                icon = Icons.Rounded.AirplanemodeActive,
                                accent = WarmAmber,
                                onClick = { OptimizationController.openAirplaneModeSettings(context) },
                                modifier = Modifier.weight(1f)
                            )
                            ShortcutTile(
                                label = "Location",
                                icon = Icons.Rounded.LocationOn,
                                accent = WarmAmber,
                                onClick = { OptimizationController.openLocationSettings(context) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5 Charging Modes
            item {
                SectionHeader(
                    title = "Charging Modes",
                    subtitle = "Each profile configures polling, thermal limit & target alert"
                )
            }

            items(ChargingMode.entries, key = { it.id }) { mode ->
                val isSelected = state.settings.activeMode == mode
                AmoledCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mode_card_${mode.id}"),
                    elevated = isSelected,
                    accentBorderColor = if (isSelected) ElectricCyan else CardStroke,
                    onClick = { onSelectMode(mode) }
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
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Speed,
                                contentDescription = mode.displayName,
                                tint = if (isSelected) ElectricCyan else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = mode.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) ElectricCyan else TextPrimary
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        ClassificationBadge(mode.classification)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = mode.behaviorSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Defaults: Alert ${mode.defaultTargetPercent}% • Thermal ${mode.defaultTempAlertC.roundToInt()}°C • Poll ${mode.pollingIntervalChargingMs / 1000.0}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val permNote = when (mode) {
                        ChargingMode.TURBO_OPTIMIZATION -> "Permission: Optional Modify System Settings (brightness/timeout)"
                        ChargingMode.COOLING_ALERT, ChargingMode.BATTERY_CARE, ChargingMode.SMART -> "Permission: Optional Notifications (Android 13+)"
                        ChargingMode.NORMAL -> "Permission: None required for in-app monitoring"
                    }
                    Text(
                        text = permNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChargeEmerald
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Limitation: ${mode.limitations}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A1220),
        border = BorderStroke(1.dp, CardStroke)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}
