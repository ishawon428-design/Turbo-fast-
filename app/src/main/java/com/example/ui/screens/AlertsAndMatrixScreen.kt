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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.model.FeatureClassification
import com.example.notification.NotificationHelper
import com.example.optimization.OptimizationController
import com.example.ui.components.AmoledCard
import com.example.ui.components.ClassificationBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CardStroke
import com.example.ui.theme.ChargeEmerald
import com.example.ui.theme.CyanGlowSoft
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmber
import com.example.ui.viewmodel.UltraChargeUiState
import kotlin.math.roundToInt

@Composable
fun AlertsAndMatrixScreen(
    state: UltraChargeUiState,
    onToggleFullAlarm: (Boolean) -> Unit,
    onTargetPercentChange: (Int) -> Unit,
    onToggleThermalAlert: (Boolean) -> Unit,
    onThermalThresholdChange: (Float) -> Unit,
    onToggleLiveNotification: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleAnimation: (Boolean) -> Unit,
    onToggleCareReminder: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit,
    onNotifyTestSent: (String) -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = state.settings
    var filterClass by remember { mutableStateOf<FeatureClassification?>(null) }

    val filteredCatalog = remember(state.featureCatalog, filterClass) {
        if (filterClass == null) state.featureCatalog
        else state.featureCatalog.filter { it.classification == filterClass }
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
                        text = "Alerts & Matrix",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Alarms, notifications, EMUI safety & feature classification",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Full Charge Alarm Card
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    ToggleRow(
                        title = "Full Charge / Target Alarm",
                        subtitle = "Alert when charging hits ${settings.targetChargePercent}%",
                        icon = Icons.Rounded.Alarm,
                        accent = ChargeEmerald,
                        checked = settings.fullChargeAlarmEnabled,
                        onCheckedChange = onToggleFullAlarm,
                        testTag = "full_charge_alarm_switch"
                    )
                    Slider(
                        value = settings.targetChargePercent.toFloat(),
                        onValueChange = { onTargetPercentChange(it.roundToInt()) },
                        valueRange = 70f..100f,
                        steps = 5,
                        enabled = settings.fullChargeAlarmEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = ChargeEmerald,
                            activeTrackColor = ChargeEmerald,
                            inactiveTrackColor = CardStroke
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Target: ${settings.targetChargePercent}% (80–90% favors longevity)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                if (!NotificationHelper.hasNotificationPermission(context)) {
                                    onRequestNotificationPermission()
                                } else {
                                    NotificationHelper.postFullChargeAlarm(
                                        context = context,
                                        percentage = state.snapshot.percentage ?: settings.targetChargePercent,
                                        targetPercent = settings.targetChargePercent,
                                        soundEnabled = settings.customNotificationSound
                                    )
                                    onNotifyTestSent("Test charge alarm sent")
                                }
                            },
                            border = BorderStroke(1.dp, CardStroke),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Test", style = MaterialTheme.typography.labelSmall, color = ChargeEmerald)
                        }
                    }
                }
            }

            // Thermal Warning Alarm Card
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    ToggleRow(
                        title = "Temperature Warning Alert",
                        subtitle = "Warn if battery reaches %.0f°C".format(settings.thermalAlertThresholdC),
                        icon = Icons.Rounded.Thermostat,
                        accent = AlertCrimson,
                        checked = settings.thermalAlertEnabled,
                        onCheckedChange = onToggleThermalAlert,
                        testTag = "thermal_alert_switch"
                    )
                    Slider(
                        value = settings.thermalAlertThresholdC,
                        onValueChange = { onThermalThresholdChange(it.roundToInt().toFloat()) },
                        valueRange = 35f..48f,
                        enabled = settings.thermalAlertEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = AlertCrimson,
                            activeTrackColor = AlertCrimson,
                            inactiveTrackColor = CardStroke
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cooldown: 5 min between alerts",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = {
                                if (!NotificationHelper.hasNotificationPermission(context)) {
                                    onRequestNotificationPermission()
                                } else {
                                    NotificationHelper.postThermalAlert(
                                        context = context,
                                        tempC = state.snapshot.temperatureCelsius ?: settings.thermalAlertThresholdC.toDouble(),
                                        thresholdC = settings.thermalAlertThresholdC,
                                        soundEnabled = settings.customNotificationSound
                                    )
                                    onNotifyTestSent("Test thermal alert sent")
                                }
                            },
                            border = BorderStroke(1.dp, CardStroke),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Test", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                        }
                    }
                }
            }

            // Notification & Display Preferences
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    ToggleRow(
                        title = "Live Telemetry Notification",
                        subtitle = "Update ongoing shade readout with W, °C & mV",
                        icon = Icons.Rounded.NotificationsActive,
                        accent = ElectricCyan,
                        checked = settings.liveNotificationEnabled,
                        onCheckedChange = onToggleLiveNotification,
                        testTag = "live_notif_switch"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ToggleRow(
                        title = "Alarm Sound & Vibration",
                        subtitle = "Disable for vibrate-only silent alarms",
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        accent = ElectricCyan,
                        checked = settings.customNotificationSound,
                        onCheckedChange = onToggleSound,
                        testTag = "alarm_sound_switch"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ToggleRow(
                        title = "Battery Care Reminders",
                        subtitle = "Long-term care alerts only — no artificial cell rejuvenation",
                        icon = Icons.Rounded.Alarm,
                        accent = ChargeEmerald,
                        checked = settings.batteryCareReminderEnabled,
                        onCheckedChange = onToggleCareReminder,
                        testTag = "care_reminder_switch"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ToggleRow(
                        title = "Charging Gauge Animation",
                        subtitle = "Turn off for minimal AMOLED power draw",
                        icon = Icons.Rounded.Animation,
                        accent = WarmAmber,
                        checked = settings.chargingAnimationEnabled,
                        onCheckedChange = onToggleAnimation,
                        testTag = "gauge_animation_switch"
                    )
                }
            }

            // Huawei P30 Pro / Android 10 Compatibility Card
            item {
                AmoledCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Huawei P30 Pro / EMUI Guide",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "On EMUI / Android 10, PowerGenie may stop background monitors. To keep thermal and charge alarms reliable:\n• Open Settings → Battery → App Launch → Ultra Charge Pro.\n• Switch off Automatic management and enable Auto-launch, Secondary launch & Run in background.\n• Built-in EMUI Smart Charge complements this app's alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { OptimizationController.openAppDetailsSettings(context) },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(" App Info", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onOpenDiagnostics,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_diagnostics_from_alerts"),
                            border = BorderStroke(1.dp, ChargeEmerald.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ChargeEmerald)
                        ) {
                            Text("Diagnostics Report", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }

            // Feature Classification Matrix
            item {
                SectionHeader(
                    title = "Feature Classification Matrix",
                    subtitle = "Transparent honesty label for every capability"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterClass == null,
                        onClick = { filterClass = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanGlowSoft,
                            selectedLabelColor = ElectricCyan
                        )
                    )
                    listOf(
                        FeatureClassification.FULLY_FUNCTIONAL to "Full",
                        FeatureClassification.HARDWARE_DEPENDENT to "HW",
                        FeatureClassification.ANDROID_RESTRICTED to "OS",
                        FeatureClassification.INFORMATIONAL_ONLY to "Info"
                    ).forEach { (cls, label) ->
                        FilterChip(
                            selected = filterClass == cls,
                            onClick = { filterClass = if (filterClass == cls) null else cls },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanGlowSoft,
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }
            }

            items(filteredCatalog, key = { it.title }) { entry ->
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
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            ClassificationBadge(entry.classification)
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${entry.category} • ${entry.details}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Ultra Charge Pro v${BuildConfig.VERSION_NAME} • Rootless native Android (API 24–37). No fake sensor simulation, no forced charging current, no thermal bypass.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = AmoledBlack,
                checkedTrackColor = accent
            )
        )
    }
}
