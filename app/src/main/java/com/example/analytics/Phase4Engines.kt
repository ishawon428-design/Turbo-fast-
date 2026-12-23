package com.example.analytics

import com.example.data.db.BatterySampleEntity
import com.example.data.db.ChargingSessionEntity
import com.example.domain.model.BatterySafetyReport
import com.example.domain.model.BatterySnapshot
import com.example.domain.model.ChargingDiagnosticsSummary
import com.example.domain.model.CompatibilityEntry
import com.example.domain.model.CompatibilityLevel
import com.example.domain.model.SafetyFinding
import com.example.domain.model.SafetySeverity
import com.example.domain.model.SmartChargingInsights
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Phase 4 engines for:
 * - Charging Diagnostics (current stability, voltage trends, source sanity, session consistency)
 * - Battery Safety (thermal/voltage anomalies, interruption detection, health trend)
 * - Automatic 5-tier Feature Compatibility Classification
 */
object Phase4Engines {

    fun analyzeChargingDiagnostics(
        snapshot: BatterySnapshot,
        samples: List<BatterySampleEntity>,
        sessions: List<ChargingSessionEntity>,
        insights: SmartChargingInsights
    ): ChargingDiagnosticsSummary {
        val chargingCurrents = samples
            .filter { it.isCharging }
            .mapNotNull { it.currentMa?.let(::abs) }
            .takeLast(20)

        val (stabilityLabel, cvPct) = if (chargingCurrents.size >= 4) {
            val mean = chargingCurrents.average()
            if (mean > 1.0) {
                val variance = chargingCurrents.sumOf { (it - mean) * (it - mean) } / chargingCurrents.size
                val cv = (sqrt(variance) / mean) * 100.0
                val label = when {
                    cv <= 12.0 -> "Stable (Low Ripple)"
                    cv <= 28.0 -> "Moderate Variation"
                    else -> "Fluctuating / Taper"
                }
                label to cv
            } else {
                "Too Low to Measure" to null
            }
        } else {
            "Insufficient Data (≥4 charging samples)" to null
        }

        val voltageTrendLabel = "${insights.voltageTrend.direction.label} (${insights.voltageTrend.deltaText})"

        val tempSummary = when {
            snapshot.temperatureCelsius == null -> "Unavailable (N/A)"
            insights.thermalIntelligence.ratePer10MinC != null -> {
                val r = insights.thermalIntelligence.ratePer10MinC
                val sign = if (r >= 0) "+" else ""
                "%.1f °C • ${snapshot.thermalState.label} ($sign%.1f°C/10m)".format(snapshot.temperatureCelsius, r)
            }
            else -> "%.1f °C • ${snapshot.thermalState.label}".format(snapshot.temperatureCelsius)
        }

        val sourceSanity = when {
            snapshot.isPlugged && snapshot.statusLabel == "Not Charging" ->
                "Warning: Plugged (${snapshot.plugType}) but OS reports Not Charging"
            snapshot.isPlugged && snapshot.isFull ->
                "Normal: Plugged (${snapshot.plugType}) • Charge complete / top-off"
            snapshot.isCharging && snapshot.currentNowMa != null && snapshot.currentNowMa == 0.0 ->
                "Anomaly: Charging state reported with 0 mA current"
            snapshot.isCharging ->
                "Consistent: ${snapshot.plugType} charging active"
            else ->
                "On Battery (${snapshot.statusLabel})"
        }

        val completed = sessions.filter { it.isComplete && it.avgPowerWatts != null }.take(5)
        val sessionConsistency = if (completed.size >= 2) {
            val powers = completed.mapNotNull { it.avgPowerWatts }
            val minP = powers.minOrNull() ?: 0.0
            val maxP = powers.maxOrNull() ?: 0.0
            val spread = maxP - minP
            when {
                spread <= 2.5 -> "Consistent across ${completed.size} sessions (Δ %.1f W)".format(spread)
                spread <= 6.0 -> "Moderate spread across ${completed.size} sessions (Δ %.1f W)".format(spread)
                else -> "Variable across ${completed.size} sessions (Δ %.1f W — different cables/temps)".format(spread)
            }
        } else {
            "Needs ≥2 completed sessions with power data"
        }

        return ChargingDiagnosticsSummary(
            currentStabilityLabel = stabilityLabel,
            currentCoeffOfVariationPct = cvPct,
            voltageTrendLabel = voltageTrendLabel,
            temperatureSummary = tempSummary,
            chargingSourceSanity = sourceSanity,
            sessionConsistencyLabel = sessionConsistency
        )
    }

    fun evaluateBatterySafety(
        snapshot: BatterySnapshot,
        sessions: List<ChargingSessionEntity>,
        samples: List<BatterySampleEntity>,
        thermalThresholdC: Float,
        insights: SmartChargingInsights
    ): BatterySafetyReport {
        val findings = mutableListOf<SafetyFinding>()

        // 1. Temperature safety check
        val tempC = snapshot.temperatureCelsius
        when {
            tempC == null -> findings += SafetyFinding(
                title = "Temperature Sensor",
                severity = SafetySeverity.CAUTION,
                detail = "Temperature reading unavailable on current poll."
            )
            tempC >= 45.0 -> findings += SafetyFinding(
                title = "Critical Overheat Detected",
                severity = SafetySeverity.ALERT,
                detail = "%.1f°C exceeds 45°C safety band. Pause charging and cool device immediately.".format(tempC)
            )
            tempC >= thermalThresholdC -> findings += SafetyFinding(
                title = "Above Configured Thermal Limit",
                severity = SafetySeverity.CAUTION,
                detail = "%.1f°C is above your %.0f°C alert threshold. Lower screen brightness or pause heavy apps.".format(tempC, thermalThresholdC)
            )
            else -> findings += SafetyFinding(
                title = "Temperature Safe",
                severity = SafetySeverity.SAFE,
                detail = "%.1f°C is within your configured %.0f°C limit.".format(tempC, thermalThresholdC)
            )
        }

        // 2. Rapid thermal rise check
        val slope = insights.thermalIntelligence.ratePer10MinC
        if (slope != null && slope >= 3.0) {
            findings += SafetyFinding(
                title = "Rapid Temperature Rise",
                severity = SafetySeverity.CAUTION,
                detail = "Rising at +%.1f°C / 10 min. Check ambient heat, thick case, or background load.".format(slope)
            )
        }

        // 3. Voltage anomaly check
        val voltageMv = snapshot.voltageMv
        if (voltageMv != null) {
            val is2S = voltageMv >= 5_500
            val highLimit = if (is2S) 8_850 else 4_550
            val lowLimit = if (is2S) 6_200 else 3_200
            when {
                voltageMv > highLimit -> findings += SafetyFinding(
                    title = "High Pack Voltage Warning",
                    severity = SafetySeverity.ALERT,
                    detail = "${voltageMv} mV exceeds nominal CV ceiling (${highLimit} mV). Unplug and inspect charger."
                )
                voltageMv < lowLimit -> findings += SafetyFinding(
                    title = "Low Pack Voltage",
                    severity = SafetySeverity.CAUTION,
                    detail = "${voltageMv} mV is deeply discharged. Charge gently before heavy use."
                )
                else -> findings += SafetyFinding(
                    title = "Voltage Nominal",
                    severity = SafetySeverity.SAFE,
                    detail = "${voltageMv} mV is inside safe ${if (is2S) "2S" else "1S"} operating bounds."
                )
            }
        }

        // 4. Plugged-in abnormal charging status
        if (snapshot.isPlugged && snapshot.statusLabel == "Not Charging") {
            findings += SafetyFinding(
                title = "Abnormal Plugged State",
                severity = SafetySeverity.CAUTION,
                detail = "Power source (${snapshot.plugType}) attached, but status is Not Charging. Possible cable, port, or thermal hold."
            )
        }

        // 5. Charging Interruption Detection (short incomplete/flickered sessions < 5m & < 3% gain)
        val interruptedCount = sessions.count { s ->
            val end = s.endTimeMs ?: return@count false
            val durationMin = (end - s.startTimeMs) / 60_000L
            val gained = (s.endPercent - s.startPercent).coerceAtLeast(0)
            s.isComplete && durationMin in 0L..4L && gained < 3
        }
        if (interruptedCount >= 2) {
            findings += SafetyFinding(
                title = "Charging Interruptions Detected",
                severity = SafetySeverity.CAUTION,
                detail = "$interruptedCount short interrupted sessions (<5 min, <3% gain). Inspect cable fit or adapter stability."
            )
        }

        // 6. BatteryManager health warning
        if (snapshot.healthLabel !in listOf("Good", "Unknown")) {
            findings += SafetyFinding(
                title = "OS Battery Health Flag",
                severity = SafetySeverity.ALERT,
                detail = "Android BatteryManager reports '${snapshot.healthLabel}'."
            )
        }

        // 7. Honest long-term health trend
        val healthTrend = when {
            sessions.size < 3 -> "Insufficient history (needs ≥3 sessions)"
            samples.mapNotNull { it.tempCelsius }.any { it >= 42.0 } ->
                "Elevated heat events observed (avoid prolonged charging >40°C)"
            else ->
                "Normal thermal wear profile across ${sessions.size} logged session(s)"
        }

        val overall = when {
            findings.any { it.severity == SafetySeverity.ALERT } -> SafetySeverity.ALERT
            findings.any { it.severity == SafetySeverity.CAUTION } -> SafetySeverity.CAUTION
            else -> SafetySeverity.SAFE
        }

        return BatterySafetyReport(
            overallSeverity = overall,
            findings = findings,
            interruptedSessionCount = interruptedCount,
            healthTrendLabel = healthTrend
        )
    }

    fun evaluateFeatureCompatibility(
        snapshot: BatterySnapshot,
        canWriteSettings: Boolean,
        hasNotificationPermission: Boolean
    ): List<CompatibilityEntry> = listOf(
        CompatibilityEntry(
            feature = "Live Battery Percentage, Voltage & Temperature",
            category = "Monitoring",
            level = if (snapshot.percentage != null && snapshot.voltageMv != null && snapshot.temperatureCelsius != null) {
                CompatibilityLevel.FULLY_SUPPORTED
            } else {
                CompatibilityLevel.PARTIALLY_SUPPORTED
            },
            explanation = "Read via standard ACTION_BATTERY_CHANGED intent extras on rootless Android 7–16+."
        ),
        CompatibilityEntry(
            feature = "Live Charging Current (CURRENT_NOW)",
            category = "Monitoring",
            level = if (snapshot.isCurrentNowSupported) CompatibilityLevel.HARDWARE_DEPENDENT else CompatibilityLevel.NOT_AVAILABLE,
            explanation = if (snapshot.isCurrentNowSupported) {
                "Reporting real values (${snapshot.currentUnitNote}). Unit scaling depends on OEM kernel."
            } else {
                "Fuel gauge returned 0 or unsupported on this poll/device."
            }
        ),
        CompatibilityEntry(
            feature = "Average Current (CURRENT_AVERAGE)",
            category = "Monitoring",
            level = if (snapshot.isCurrentAvgSupported) CompatibilityLevel.FULLY_SUPPORTED else CompatibilityLevel.NOT_AVAILABLE,
            explanation = if (snapshot.isCurrentAvgSupported) {
                "Supported directly by device fuel-gauge driver."
            } else {
                "Not reported by this kernel build; ETA falls back to CURRENT_NOW when available."
            }
        ),
        CompatibilityEntry(
            feature = "Battery-Side Estimated Watts (V × I)",
            category = "Analytics",
            level = if (snapshot.isPowerMeasurable) CompatibilityLevel.HARDWARE_DEPENDENT else CompatibilityLevel.PARTIALLY_SUPPORTED,
            explanation = "Computed at battery terminals; excludes wall-adapter & DC-DC conversion losses."
        ),
        CompatibilityEntry(
            feature = "Room History, 4 Live Charts & Daily/Weekly Reports",
            category = "Database",
            level = CompatibilityLevel.FULLY_SUPPORTED,
            explanation = "Local SQLite storage via Room v2 (with safe MIGRATION_1_2) — no cloud or root required."
        ),
        CompatibilityEntry(
            feature = "Thermal Alerts, Target Alarms & Care Reminders",
            category = "Safety",
            level = if (hasNotificationPermission) CompatibilityLevel.FULLY_SUPPORTED else CompatibilityLevel.ANDROID_RESTRICTED,
            explanation = if (hasNotificationPermission) {
                "Notification permission ready. On EMUI, whitelist Ultra Charge Pro in Battery → App Launch."
            } else {
                "Grant POST_NOTIFICATIONS on Android 13+ so alerts can display."
            }
        ),
        CompatibilityEntry(
            feature = "Turbo Brightness & Timeout Auto-Apply",
            category = "Optimization",
            level = if (canWriteSettings) CompatibilityLevel.FULLY_SUPPORTED else CompatibilityLevel.PARTIALLY_SUPPORTED,
            explanation = if (canWriteSettings) {
                "WRITE_SETTINGS granted — global brightness & timeout apply directly."
            } else {
                "In-app brightness preview works immediately; global changes require optional Modify System Settings permission."
            }
        ),
        CompatibilityEntry(
            feature = "Wi-Fi / Bluetooth Direct One-Tap Toggle",
            category = "Optimization",
            level = CompatibilityLevel.ANDROID_RESTRICTED,
            explanation = "Android 10+ forbids third-party apps from toggling radios silently; app opens official Settings Panels."
        ),
        CompatibilityEntry(
            feature = "EMUI / Kernel / CPU / GLES Auto-Detection",
            category = "Diagnostics",
            level = if (snapshot.kernelVersion != null) CompatibilityLevel.FULLY_SUPPORTED else CompatibilityLevel.PARTIALLY_SUPPORTED,
            explanation = "Reads non-sensitive system properties & ActivityManager only. Excludes IMEI, Serial, and Android ID."
        ),
        CompatibilityEntry(
            feature = "GPU Renderer Name String",
            category = "Diagnostics",
            level = CompatibilityLevel.ANDROID_RESTRICTED,
            explanation = "OpenGL ES version is reported; exact vendor GPU string requires an active GL rendering context."
        ),
        CompatibilityEntry(
            feature = "Charge Counter (µAh) / Energy Counter (nWh)",
            category = "Fuel Gauge",
            level = when {
                snapshot.isChargeCounterSupported && snapshot.isEnergyCounterSupported -> CompatibilityLevel.FULLY_SUPPORTED
                snapshot.isChargeCounterSupported || snapshot.isEnergyCounterSupported -> CompatibilityLevel.PARTIALLY_SUPPORTED
                else -> CompatibilityLevel.NOT_AVAILABLE
            },
            explanation = "Optional kernel fuel-gauge counters; often omitted on select Kirin/EMUI Android 10 builds."
        ),
        CompatibilityEntry(
            feature = "Design Capacity (PowerProfile)",
            category = "Health Center",
            level = if (snapshot.designCapacityMah != null) CompatibilityLevel.HARDWARE_DEPENDENT else CompatibilityLevel.ANDROID_RESTRICTED,
            explanation = "Non-public Android profile lookup; may be blocked by hidden-API restrictions."
        ),
        CompatibilityEntry(
            feature = "Individual Cell Voltages (Cell 1 / Cell 2)",
            category = "Dual-Cell Lab",
            level = CompatibilityLevel.NOT_AVAILABLE,
            explanation = "Rootless Android BatteryManager exposes only aggregate pack voltage; individual cells are NOT EXPOSED."
        ),
        CompatibilityEntry(
            feature = "Huawei 40W SuperCharge / Wall Charger Wattage",
            category = "Charging Hardware",
            level = CompatibilityLevel.ANDROID_RESTRICTED,
            explanation = "Proprietary SCP/PD negotiation is kernel-private and cannot be read or enabled by software."
        ),
        CompatibilityEntry(
            feature = "Physical Charge Cutoff / Thermal Bypass",
            category = "Safety",
            level = CompatibilityLevel.ANDROID_RESTRICTED,
            explanation = "Strictly blocked by Android security and hardware safety limits on rootless devices."
        )
    )
}
