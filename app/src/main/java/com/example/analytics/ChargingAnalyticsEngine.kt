package com.example.analytics

import com.example.data.db.BatterySampleEntity
import com.example.data.db.ChargingSessionEntity
import com.example.domain.model.BatteryHealthEstimate
import com.example.domain.model.BatterySnapshot
import com.example.domain.model.DeviceDiagnosticsReport
import com.example.domain.model.DiagnosticItem
import com.example.domain.model.DiagnosticStatus
import com.example.domain.model.DrainAnalytics
import com.example.domain.model.DualCellAnalysis
import com.example.domain.model.FeatureCatalogEntry
import com.example.domain.model.FeatureClassification
import com.example.domain.model.MetricTrend
import com.example.domain.model.PeriodReport
import com.example.domain.model.SessionComparison
import com.example.domain.model.SmartChargingInsights
import com.example.domain.model.ThermalIntelligence
import com.example.domain.model.ThermalState
import com.example.domain.model.TrendDirection
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure analytics engine converting real BatteryManager readings and Room history rows
 * into transparent, non-fabricated insights, health estimates, and classification records.
 */
object ChargingAnalyticsEngine {

    /**
     * Android spec defines BATTERY_PROPERTY_CURRENT_NOW/AVERAGE in microamperes (µA),
     * however select OEM kernels (including some Kirin/EMUI builds) report milliamperes (mA).
     * Converts transparently and documents the assumption.
     */
    fun normalizeCurrentToMa(raw: Long?): Pair<Double?, String> {
        if (raw == null || raw == 0L) return null to "Unavailable / 0 reported"
        val magnitude = abs(raw)
        return when {
            magnitude >= 10_000L -> (raw / 1_000.0) to "µA → mA (Android standard)"
            magnitude in 1L..9_999L -> raw.toDouble() to "mA direct (OEM kernel heuristic)"
            else -> null to "Out of range"
        }
    }

    /**
     * Computes estimated battery-side electrical power using:
     * Power (W) = Voltage (V) × Current (A)
     * Returns null when voltage or current is unavailable, non-positive, or below noise floor.
     */
    fun calculateBatterySidePowerWatts(voltageMv: Int?, currentMa: Double?): Double? {
        if (voltageMv == null || currentMa == null) return null
        if (voltageMv <= 0 || abs(currentMa) <= 0.5) return null
        val volts = voltageMv / 1000.0
        val amps = abs(currentMa) / 1000.0
        val watts = volts * amps
        return if (watts.isFinite() && watts > 0.0 && watts <= 150.0) watts else null
    }

    fun buildDiagnosticsReport(
        snapshot: BatterySnapshot,
        healthEstimate: BatteryHealthEstimate
    ): DeviceDiagnosticsReport {
        val items = listOf(
            DiagnosticItem(
                name = "Battery Percentage",
                apiSource = "ACTION_BATTERY_CHANGED (EXTRA_LEVEL / EXTRA_SCALE)",
                status = if (snapshot.percentage != null) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.percentage?.let { "$it% (${snapshot.levelRaw}/${snapshot.scaleRaw})" } ?: "N/A",
                notes = "Primary OS battery level indicator."
            ),
            DiagnosticItem(
                name = "BATTERY_PROPERTY_CAPACITY",
                apiSource = "BatteryManager.getIntProperty(CAPACITY)",
                status = if (snapshot.isCapacityPropertySupported) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.capacityPropertyPct?.let { "$it%" } ?: "N/A",
                notes = "Direct fuel-gauge capacity property (distinct from broadcast extra)."
            ),
            DiagnosticItem(
                name = "Pack Voltage (mV)",
                apiSource = "ACTION_BATTERY_CHANGED (EXTRA_VOLTAGE)",
                status = if (snapshot.voltageMv != null) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.voltageMv?.let { "$it mV (%.3f V)".format(it / 1000.0) } ?: "N/A",
                notes = "Aggregate battery pack terminal voltage."
            ),
            DiagnosticItem(
                name = "Battery Temperature (°C)",
                apiSource = "ACTION_BATTERY_CHANGED (EXTRA_TEMPERATURE)",
                status = if (snapshot.temperatureCelsius != null) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.temperatureCelsius?.let { "%.1f °C (${snapshot.thermalState.label})".format(it) } ?: "N/A",
                notes = "Read-only thermistor value; hardware thermal protection is never modified."
            ),
            DiagnosticItem(
                name = "Charging Status & Plug Source",
                apiSource = "EXTRA_STATUS / EXTRA_PLUGGED",
                status = if (snapshot.statusCode != -1) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = "${snapshot.statusLabel} • ${snapshot.plugType}",
                notes = "Reports AC, USB, Wireless, Dock, or Battery."
            ),
            DiagnosticItem(
                name = "Battery Health & Technology",
                apiSource = "EXTRA_HEALTH / EXTRA_TECHNOLOGY",
                status = if (snapshot.healthCode != -1 || snapshot.technology != null) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = "${snapshot.healthLabel} • ${snapshot.technology ?: "N/A"}",
                notes = "OS-reported health flag and chemistry string."
            ),
            DiagnosticItem(
                name = "Live Current (CURRENT_NOW)",
                apiSource = "BatteryManager.getLongProperty(CURRENT_NOW)",
                status = if (snapshot.isCurrentNowSupported) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.currentNowMa?.let { "%.0f mA (raw: ${snapshot.currentRawValue})".format(it) } ?: "N/A",
                notes = snapshot.currentUnitNote
            ),
            DiagnosticItem(
                name = "Average Current (CURRENT_AVERAGE)",
                apiSource = "BatteryManager.getLongProperty(CURRENT_AVERAGE)",
                status = if (snapshot.isCurrentAvgSupported) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.currentAvgMa?.let { "%.0f mA (raw: ${snapshot.currentAvgRawValue})".format(it) } ?: "N/A",
                notes = "Smoothed current property; omitted on some EMUI/OEM kernels."
            ),
            DiagnosticItem(
                name = "Charge Counter (CHARGE_COUNTER)",
                apiSource = "BatteryManager.getIntProperty(CHARGE_COUNTER)",
                status = if (snapshot.isChargeCounterSupported) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.chargeCounterUah?.let { "$it µAh (%.0f mAh)".format(it / 1000.0) } ?: "N/A",
                notes = "Remaining charge in microamp-hours when supported by fuel gauge."
            ),
            DiagnosticItem(
                name = "Energy Counter (ENERGY_COUNTER)",
                apiSource = "BatteryManager.getLongProperty(ENERGY_COUNTER)",
                status = if (snapshot.isEnergyCounterSupported) DiagnosticStatus.AVAILABLE else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.energyCounterNwh?.let { "$it nWh" } ?: "N/A",
                notes = "Optional kernel energy counter; unsupported on most Android 10 phones."
            ),
            DiagnosticItem(
                name = "Battery-Side Estimated Power (W)",
                apiSource = "Calculated: Voltage (V) × Current (A)",
                status = if (snapshot.isPowerMeasurable) DiagnosticStatus.ESTIMATED else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.powerWatts?.let { "%.2f W (%s)".format(it, snapshot.batterySidePowerLabel) } ?: "N/A",
                notes = "Battery-terminal estimate only. Excludes cable and DC-DC conversion losses."
            ),
            DiagnosticItem(
                name = "Estimated Time to Full",
                apiSource = "Fuel-gauge / design capacity + current",
                status = if (snapshot.estimatedTimeToFullMinutes != null) DiagnosticStatus.ESTIMATED else DiagnosticStatus.UNSUPPORTED,
                valueText = snapshot.estimatedTimeToFullMinutes?.let { "$it min (${snapshot.etaSourceNote})" } ?: "N/A (${snapshot.etaSourceNote})",
                notes = "Includes lithium-ion CV taper factor above 80%."
            ),
            DiagnosticItem(
                name = "Design Capacity (PowerProfile)",
                apiSource = "com.android.internal.os.PowerProfile",
                status = if (snapshot.designCapacityMah != null) DiagnosticStatus.ESTIMATED else DiagnosticStatus.RESTRICTED,
                valueText = snapshot.designCapacityMah?.let { "$it mAh" } ?: "Restricted / N/A",
                notes = "Non-public Android profile lookup; may be blocked on stricter Android builds."
            ),
            DiagnosticItem(
                name = "Battery Health Percentage (SOH)",
                apiSource = "Inferred CHARGE_COUNTER ÷ Design Capacity",
                status = if (healthEstimate.estimatedPercent != null) DiagnosticStatus.ESTIMATED else DiagnosticStatus.RESTRICTED,
                valueText = healthEstimate.estimatedPercent?.let { "$it% (${healthEstimate.accuracyLabel})" } ?: "N/A",
                notes = "Approximation only. True SOH requires calibrated full-cycle testing."
            ),
            DiagnosticItem(
                name = "Actual Charger Input Power (Wall W)",
                apiSource = "USB-PD / Huawei SCP Handshake",
                status = DiagnosticStatus.RESTRICTED,
                valueText = "Not accessible",
                notes = "Proprietary charger negotiation (e.g., 10V/4A 40W SuperCharge) is kernel-private on rootless Android."
            ),
            DiagnosticItem(
                name = "Hardware Charge Cycle Count",
                apiSource = "OS BatteryStats / Kernel Sysfs",
                status = DiagnosticStatus.RESTRICTED,
                valueText = healthEstimate.estimatedCycles?.let { "App-observed: %.2f".format(it) } ?: "Restricted",
                notes = "Hardware cycle register is restricted on Android 10. App tracks observed sessions instead."
            ),
            DiagnosticItem(
                name = "Dual-Cell Split-Rail Control",
                apiSource = "Charge-pump / 2S BMS IC",
                status = DiagnosticStatus.UNSUPPORTED,
                valueText = "Not supported",
                notes = "Software cannot inspect or switch physical battery cell connections or voltage rails."
            ),
            DiagnosticItem(
                name = "Thermal Throttling / Current Override",
                apiSource = "Kernel Charging Driver",
                status = DiagnosticStatus.RESTRICTED,
                valueText = "Blocked for safety",
                notes = "No rootless API can force charging current or bypass hardware thermal protection."
            ),
            DiagnosticItem(
                name = "Internal Cell Resistance (ESR)",
                apiSource = "Dedicated BMS Hardware",
                status = DiagnosticStatus.UNSUPPORTED,
                valueText = "Not exposed",
                notes = "Not provided by Android BatteryManager APIs."
            ),
            DiagnosticItem(
                name = "Kernel Version (Non-Sensitive)",
                apiSource = "System.getProperty(\"os.version\")",
                status = if (snapshot.kernelVersion != null) DiagnosticStatus.AVAILABLE else DiagnosticStatus.RESTRICTED,
                valueText = snapshot.kernelVersion ?: "Not accessible",
                notes = "Excludes sensitive identifiers (no serial, IMEI, or Android ID)."
            )
        )

        return DeviceDiagnosticsReport(
            androidVersion = snapshot.androidVersion,
            sdkInt = snapshot.sdkInt,
            securityPatch = snapshot.securityPatch,
            manufacturer = snapshot.deviceManufacturer,
            model = snapshot.deviceModel,
            deviceCodeName = snapshot.deviceCodeName,
            board = snapshot.deviceBoard,
            hardware = snapshot.deviceHardware,
            buildDisplay = snapshot.buildDisplay,
            buildType = snapshot.buildType,
            kernelVersion = snapshot.kernelVersion,
            emuiVersion = snapshot.emuiVersion,
            isHuaweiP30Pro = snapshot.isHuaweiP30Pro,
            items = items
        )
    }

    fun classifyTemperature(tempC: Double?): ThermalState {
        if (tempC == null) return ThermalState.UNKNOWN
        return when {
            tempC < 10.0 -> ThermalState.COLD
            tempC <= 35.0 -> ThermalState.OPTIMAL
            tempC <= 40.0 -> ThermalState.WARM
            tempC <= 45.0 -> ThermalState.ELEVATED
            else -> ThermalState.CRITICAL
        }
    }

    fun inferChargeTier(
        isPlugged: Boolean,
        isCharging: Boolean,
        isFull: Boolean,
        plugType: String,
        powerWatts: Double?
    ): String {
        if (isFull) return "Charge Complete"
        if (!isPlugged || !isCharging) return "On Battery"
        return when {
            plugType == "Wireless" && powerWatts != null && powerWatts >= 10.0 -> "Fast Wireless (~%.1fW)".format(powerWatts)
            plugType == "Wireless" -> "Wireless Charging"
            powerWatts != null && powerWatts >= 25.0 -> "Ultra Fast (Measured)"
            powerWatts != null && powerWatts >= 15.0 -> "Fast Charging (Measured)"
            powerWatts != null && powerWatts >= 9.0 -> "High-Current AC"
            plugType == "USB" -> "Standard USB"
            plugType == "AC" -> "Standard AC"
            else -> plugType
        }
    }

    fun estimateTimeToFullMinutes(
        percentage: Int?,
        isCharging: Boolean,
        currentNowMa: Double?,
        currentAvgMa: Double?,
        chargeCounterUah: Int?,
        designCapacityMah: Int?
    ): Pair<Int?, String> {
        if (!isCharging || percentage == null) return null to "Not charging"
        if (percentage >= 100) return 0 to "Full"

        // Use average current when available for smoother ETA, fall back to instantaneous current
        val effectiveMa = listOfNotNull(
            currentAvgMa?.let(::abs)?.takeIf { it >= 50.0 },
            currentNowMa?.let(::abs)?.takeIf { it >= 50.0 }
        ).firstOrNull() ?: return null to "Current reading unavailable or too low"

        val remainingFraction = (100 - percentage) / 100.0

        val (remainingMah, source) = when {
            chargeCounterUah != null && chargeCounterUah > 0 && percentage > 5 -> {
                val estFullMah = (chargeCounterUah / 1000.0) / (percentage / 100.0)
                if (estFullMah in 800.0..20_000.0) {
                    (estFullMah - (chargeCounterUah / 1000.0)) to "Fuel-gauge counter estimate"
                } else {
                    null to ""
                }
            }
            else -> null to ""
        }.let { (computed, label) ->
            if (computed != null) {
                computed to label
            } else if (designCapacityMah != null && designCapacityMah in 500..25_000) {
                (designCapacityMah * remainingFraction) to "Design capacity estimate"
            } else {
                return null to "Capacity counter restricted"
            }
        }

        // Lithium-ion CV taper adds extra time above 80%
        val taperFactor = if (percentage >= 80) 1.35 else 1.12
        val minutes = ((remainingMah / effectiveMa) * 60.0 * taperFactor).roundToInt()
        return if (minutes in 1..1_440) minutes to source else null to "Estimate out of bounds"
    }

    fun analyzeDualCell(snapshot: BatterySnapshot): DualCellAnalysis {
        val voltageMv = snapshot.voltageMv
        val isDualVoltage = voltageMv != null && voltageMv >= 5_500

        val nominalMv = if (isDualVoltage) 7_700 else 3_850
        val delta = voltageMv?.let { it - nominalMv }

        val voltageStatus = when {
            voltageMv == null -> "Unavailable"
            !isDualVoltage && voltageMv > 4_550 -> "High (Check Charging Rail)"
            !isDualVoltage && voltageMv in 4_200..4_550 -> "Near Full CV Ceiling"
            !isDualVoltage && voltageMv in 3_700..4_199 -> "Nominal Operating Range"
            !isDualVoltage && voltageMv < 3_400 -> "Low Voltage Zone"
            isDualVoltage && voltageMv > 8_800 -> "2S Near Full CV Ceiling"
            isDualVoltage && voltageMv in 7_200..8_800 -> "2S Nominal Operating Range"
            else -> "Low Voltage Zone"
        }

        val huaweiNote = if (snapshot.isHuaweiP30Pro) {
            "Huawei P30 Pro (Kirin 980) uses a single-cell 4200 mAh Li-Po pack with a 10V/4A (40W) SuperCharge charge-pump IC. Internal split-rail balancing is managed solely by hardware."
        } else {
            "Rootless Android APIs expose only the aggregate pack voltage (EXTRA_VOLTAGE). Dual-cell 2S/charge-pump split rails cannot be inspected or toggled by software."
        }

        return DualCellAnalysis(
            configurationLabel = when {
                voltageMv == null -> "Not Exposed"
                isDualVoltage -> "2S Dual-Cell Signature Detected"
                else -> "1S Single-Pack Voltage Reported"
            },
            isDualCellVoltageDetected = isDualVoltage,
            detectionNote = when {
                voltageMv == null -> "Battery voltage sensor did not report a value."
                isDualVoltage -> "Pack voltage (${voltageMv} mV) exceeds 5.5 V, matching a series-wired dual-cell (2S) reporting path."
                else -> "Pack voltage (${voltageMv} mV) is within standard single-cell (3.0–4.5 V) range. Devices with internal charge-pump or hidden dual cells may still report single-cell equivalent voltage."
            },
            nominalVoltageLabel = if (isDualVoltage) "~7.7 V nominal (2S)" else "~3.85 V nominal (1S)",
            measuredVoltageMv = voltageMv,
            voltageStatus = voltageStatus,
            voltageDeltaFromNominalMv = delta,
            cellChemistryLabel = snapshot.technology ?: "Unavailable (N/A)",
            huaweiArchitectureNote = huaweiNote,
            classification = FeatureClassification.HARDWARE_DEPENDENT
        )
    }

    fun estimateHealth(
        snapshot: BatterySnapshot,
        completedSessions: List<ChargingSessionEntity>,
        samples: List<BatterySampleEntity>
    ): BatteryHealthEstimate {
        val designMah = snapshot.designCapacityMah
        val chargeCounterUah = snapshot.chargeCounterUah
        val pct = snapshot.percentage

        // Estimate full-charge capacity only when chargeCounter and % are both valid and >= 20%
        val inferredFullMah = if (chargeCounterUah != null && chargeCounterUah > 0 && pct != null && pct >= 20) {
            val est = ((chargeCounterUah / 1000.0) / (pct / 100.0)).roundToInt()
            est.takeIf { it in 500..25_000 }
        } else {
            null
        }

        val estimatedPct = if (inferredFullMah != null && designMah != null && designMah > 0) {
            ((inferredFullMah.toDouble() / designMah.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(10, 100)
        } else {
            null
        }

        // Estimate cumulative charge cycles observed locally by this app (100% charged = 1.0 cycle)
        val totalChargedPct = completedSessions.sumOf { session ->
            (session.endPercent - session.startPercent).coerceAtLeast(0)
        }
        val estimatedCycles = if (totalChargedPct > 0) totalChargedPct / 100.0 else null

        val accuracyLabel = when {
            estimatedPct != null -> "Low–Medium Estimate (Fuel-Gauge Inferred)"
            else -> "Unavailable (Hardware Counter Restricted)"
        }

        val explanation = when {
            estimatedPct != null ->
                "Derived from current fuel-gauge charge counter (${inferredFullMah} mAh inferred full) divided by reported design capacity (${designMah} mAh). True SOH requires controlled full discharge/charge cycles."
            designMah == null ->
                "Android did not expose rated design capacity on this build. Official status from BatteryManager is '${snapshot.healthLabel}'."
            else ->
                "CHARGE_COUNTER is unavailable or battery level is below 20% for estimation. Keep monitoring while charging for a valid snapshot."
        }

        val cycleSourceNote = if (estimatedCycles != null) {
            "App-tracked cycles from ${completedSessions.size} recorded session(s). OS hardware cycle count is Android-restricted."
        } else {
            "No charging sessions logged yet. Start Live Monitoring while charging to track app-observed cycles."
        }

        return BatteryHealthEstimate(
            systemHealthLabel = snapshot.healthLabel,
            estimatedPercent = estimatedPct,
            accuracyLabel = accuracyLabel,
            explanation = explanation,
            estimatedCycles = estimatedCycles,
            cycleSourceNote = cycleSourceNote,
            measuredCapacityMah = inferredFullMah,
            designCapacityMah = designMah,
            classification = FeatureClassification.HARDWARE_DEPENDENT
        )
    }

    fun computeDrainAnalytics(
        samples: List<BatterySampleEntity>,
        sessions: List<ChargingSessionEntity>
    ): DrainAnalytics {
        if (samples.isEmpty()) {
            return DrainAnalytics(
                dischargeRatePctPerHour = null,
                avgChargingPowerWatts = null,
                peakChargingPowerWatts = null,
                avgTemperatureC = null,
                maxTemperatureC = null,
                minTemperatureC = null,
                sampleCount = 0,
                completedSessionCount = sessions.count { it.isComplete }
            )
        }

        val temps = samples.mapNotNull { it.tempCelsius }
        val chargingPowers = samples.filter { it.isCharging }.mapNotNull { it.powerWatts?.takeIf { w -> w > 0.0 } }

        // Calculate discharge rate strictly from consecutive discharging samples spanning >= 2 minutes
        val discharging = samples.filter { !it.isCharging }.sortedBy { it.timestampMs }
        var totalDropPct = 0.0
        var totalHours = 0.0
        for (i in 1 until discharging.size) {
            val prev = discharging[i - 1]
            val curr = discharging[i]
            val dtHours = (curr.timestampMs - prev.timestampMs) / 3_600_000.0
            val drop = prev.percent - curr.percent
            if (dtHours in 0.03..6.0 && drop >= 0) {
                totalDropPct += drop
                totalHours += dtHours
            }
        }
        val drainRate = if (totalHours >= 0.05 && totalDropPct > 0) totalDropPct / totalHours else null

        return DrainAnalytics(
            dischargeRatePctPerHour = drainRate,
            avgChargingPowerWatts = chargingPowers.takeIf { it.isNotEmpty() }?.average(),
            peakChargingPowerWatts = chargingPowers.maxOrNull(),
            avgTemperatureC = temps.takeIf { it.isNotEmpty() }?.average(),
            maxTemperatureC = temps.maxOrNull(),
            minTemperatureC = temps.minOrNull(),
            sampleCount = samples.size,
            completedSessionCount = sessions.count { it.isComplete }
        )
    }

    fun computeSmartInsights(
        snapshot: BatterySnapshot,
        samples: List<BatterySampleEntity>,
        sessions: List<ChargingSessionEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): SmartChargingInsights {
        val sortedSamples = samples.sortedBy { it.timestampMs }
        val chargingSamples = sortedSamples.filter { it.isCharging }

        val currentTrend = computeTrend(
            label = "Current",
            points = chargingSamples.mapNotNull { it.currentMa?.let { ma -> it.timestampMs to abs(ma) } },
            unit = "mA",
            stableThreshold = 80.0
        )

        val voltageTrend = computeTrend(
            label = "Voltage",
            points = sortedSamples.mapNotNull { it.voltageMv?.let { mv -> it.timestampMs to mv.toDouble() } },
            unit = "mV",
            stableThreshold = 25.0
        )

        val tempTrend = computeTrend(
            label = "Temperature",
            points = sortedSamples.mapNotNull { it.tempCelsius?.let { t -> it.timestampMs to t } },
            unit = "°C",
            stableThreshold = 0.6
        )

        val thermal = computeThermalIntelligence(snapshot, sortedSamples, tempTrend)

        val speedLabel = when {
            snapshot.isFull -> "Complete (Top-Off)"
            !snapshot.isCharging -> "On Battery"
            snapshot.powerWatts == null -> "Speed Unmeasurable (N/A)"
            snapshot.powerWatts >= 25.0 -> "Ultra-Fast Band (≥25W battery-side)"
            snapshot.powerWatts >= 15.0 -> "Fast Charge Band (15–25W)"
            snapshot.powerWatts >= 7.5 -> "Standard AC Band (7.5–15W)"
            snapshot.powerWatts >= 2.5 -> "Low / USB Band (2.5–7.5W)"
            else -> "Trickle / Taper (<2.5W)"
        }

        val (effIndicator, effNote) = when {
            snapshot.temperatureCelsius != null && snapshot.temperatureCelsius >= 41.0 ->
                "Thermal Loss Elevated" to "High temperature increases internal resistance and triggers OEM current throttling."
            snapshot.isCharging && snapshot.percentage != null && snapshot.percentage >= 80 ->
                "CV Taper Stage (≥80%)" to "Lithium-ion cells intentionally lower current above 80% to protect cathode health."
            snapshot.isCharging && snapshot.powerWatts != null &&
                snapshot.temperatureCelsius != null && snapshot.temperatureCelsius <= 36.0 ->
                "Optimal Thermal Window" to "Low temperature with active battery-side power delivery supports minimal resistive loss."
            snapshot.isCharging ->
                "Active Monitoring" to "Efficiency cannot be computed directly without wall-side input power measurements."
            else ->
                "Standby / Discharging" to "Plug in with Live Monitor enabled to evaluate charging thermal stability."
        }

        val oneDayMs = 24L * 60L * 60L * 1000L
        val sevenDaysMs = 7L * oneDayMs

        return SmartChargingInsights(
            chargingSpeedLabel = speedLabel,
            efficiencyIndicator = effIndicator,
            efficiencyNote = effNote,
            currentTrend = currentTrend,
            voltageTrend = voltageTrend,
            temperatureTrend = tempTrend,
            thermalIntelligence = thermal,
            sessionComparison = compareLatestSessions(sessions),
            dailyReport = computePeriodReport("Daily (24h)", sessions, sortedSamples, nowMs - oneDayMs),
            weeklyReport = computePeriodReport("Weekly (7d)", sessions, sortedSamples, nowMs - sevenDaysMs)
        )
    }

    fun computeTrend(
        label: String,
        points: List<Pair<Long, Double>>,
        unit: String,
        stableThreshold: Double
    ): MetricTrend {
        if (points.size < 4) {
            return MetricTrend(
                label = label,
                direction = TrendDirection.INSUFFICIENT_DATA,
                deltaText = "N/A",
                note = "Needs ≥4 logged samples"
            )
        }
        val window = points.takeLast(minOf(points.size, 12))
        val split = window.size / 2
        val earlyAvg = window.take(split).map { it.second }.average()
        val lateAvg = window.drop(split).map { it.second }.average()
        val delta = lateAvg - earlyAvg

        val direction = when {
            delta > stableThreshold -> TrendDirection.RISING
            delta < -stableThreshold -> TrendDirection.FALLING
            else -> TrendDirection.STABLE
        }
        val sign = if (delta >= 0) "+" else ""
        val formattedDelta = if (unit == "°C") "$sign%.1f %s".format(delta, unit) else "$sign%.0f %s".format(delta, unit)
        return MetricTrend(
            label = label,
            direction = direction,
            deltaText = formattedDelta,
            note = "Compared last ${window.size} real samples"
        )
    }

    fun computeThermalIntelligence(
        snapshot: BatterySnapshot,
        sortedSamples: List<BatterySampleEntity>,
        tempTrend: MetricTrend
    ): ThermalIntelligence {
        val allTempPoints = sortedSamples.mapNotNull { s -> s.tempCelsius?.let { s.timestampMs to it } }
        val latestTime = allTempPoints.lastOrNull()?.first
        val tempPoints = if (latestTime != null) {
            allTempPoints.filter { (ts, _) -> (latestTime - ts) <= 60L * 60L * 1000L }.takeLast(12)
        } else {
            emptyList()
        }
        val ratePer10Min = if (tempPoints.size >= 2) {
            val first = tempPoints.first()
            val last = tempPoints.last()
            val dtMin = (last.first - first.first) / 60_000.0
            if (dtMin >= 2.0) ((last.second - first.second) / dtMin) * 10.0 else null
        } else {
            null
        }

        val currentTemp = snapshot.temperatureCelsius
        val recommendation = when {
            currentTemp == null -> "Temperature sensor unavailable. Ensure phone case allows airflow during charging."
            currentTemp >= 45.0 -> "CRITICAL: Pause charging and close heavy apps immediately until below 38°C."
            currentTemp >= 41.0 -> "Elevated heat: Lower brightness, remove thick case, and avoid gaming while plugged in."
            currentTemp >= 37.0 -> "Warm charging: Expect OEM firmware to taper charging current naturally."
            currentTemp < 10.0 -> "Cold cell: Warm phone gently to room temperature before fast charging to avoid lithium plating."
            else -> "Optimal thermal range. Standard charging without heavy screen load preserves cell longevity."
        }

        val safeFast = currentTemp == null || currentTemp in 12.0..39.9

        return ThermalIntelligence(
            currentTempC = currentTemp,
            state = snapshot.thermalState,
            trend = tempTrend,
            ratePer10MinC = ratePer10Min,
            recommendation = recommendation,
            isSafeForFastCharging = safeFast
        )
    }

    fun compareLatestSessions(sessions: List<ChargingSessionEntity>): SessionComparison? {
        if (sessions.size < 2) return null
        val ordered = sessions.sortedByDescending { it.startTimeMs }
        val latest = ordered[0]
        val previous = ordered[1]

        val latestGain = (latest.endPercent - latest.startPercent).coerceAtLeast(0)
        val prevGain = (previous.endPercent - previous.startPercent).coerceAtLeast(0)
        val latestDurMin = (((latest.endTimeMs ?: System.currentTimeMillis()) - latest.startTimeMs) / 60_000L).coerceAtLeast(1L)
        val prevDurMin = (((previous.endTimeMs ?: previous.startTimeMs) - previous.startTimeMs) / 60_000L).coerceAtLeast(1L)

        return SessionComparison(
            latestLabel = "${latest.startPercent}%→${latest.endPercent}% (${latestDurMin}m)",
            previousLabel = "${previous.startPercent}%→${previous.endPercent}% (${prevDurMin}m)",
            avgPowerDeltaW = deltaNullable(latest.avgPowerWatts, previous.avgPowerWatts),
            peakPowerDeltaW = deltaNullable(latest.maxPowerWatts, previous.maxPowerWatts),
            avgTempDeltaC = deltaNullable(latest.avgTempCelsius, previous.avgTempCelsius),
            avgCurrentDeltaMa = deltaNullable(latest.avgCurrentMa, previous.avgCurrentMa),
            gainedPctDelta = latestGain - prevGain,
            durationDeltaMin = latestDurMin - prevDurMin
        )
    }

    fun computePeriodReport(
        label: String,
        sessions: List<ChargingSessionEntity>,
        samples: List<BatterySampleEntity>,
        sinceMs: Long
    ): PeriodReport {
        val pSessions = sessions.filter { it.startTimeMs >= sinceMs }
        val pSamples = samples.filter { it.timestampMs >= sinceMs }

        val chargingPowers = pSamples.filter { it.isCharging }.mapNotNull { it.powerWatts?.takeIf { w -> w > 0.0 } }
        val currents = pSamples.filter { it.isCharging }.mapNotNull { it.currentMa?.let(::abs) }
        val temps = pSamples.mapNotNull { it.tempCelsius }
        val voltages = pSamples.mapNotNull { it.voltageMv }

        return PeriodReport(
            periodLabel = label,
            sessionCount = pSessions.size,
            sampleCount = pSamples.size,
            totalChargedPct = pSessions.sumOf { (it.endPercent - it.startPercent).coerceAtLeast(0) },
            avgPowerWatts = chargingPowers.takeIf { it.isNotEmpty() }?.average(),
            peakPowerWatts = chargingPowers.maxOrNull(),
            avgCurrentMa = currents.takeIf { it.isNotEmpty() }?.average(),
            avgTempCelsius = temps.takeIf { it.isNotEmpty() }?.average(),
            maxTempCelsius = temps.maxOrNull(),
            avgVoltageMv = voltages.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
        )
    }

    private fun deltaNullable(a: Double?, b: Double?): Double? =
        if (a != null && b != null) a - b else null

    fun featureClassificationCatalog(): List<FeatureCatalogEntry> = listOf(
        FeatureCatalogEntry(
            title = "Live Battery Percentage & Status",
            category = "Dashboard",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Reads ACTION_BATTERY_CHANGED EXTRA_LEVEL, EXTRA_SCALE, EXTRA_STATUS, and EXTRA_PLUGGED."
        ),
        FeatureCatalogEntry(
            title = "Voltage (mV) & Temperature (°C)",
            category = "Dashboard",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Directly exposed by Android BatteryManager intent extras on almost all devices including Huawei P30 Pro."
        ),
        FeatureCatalogEntry(
            title = "Real-Time Current (mA) & Power (W)",
            category = "Dashboard",
            classification = FeatureClassification.HARDWARE_DEPENDENT,
            details = "Uses BATTERY_PROPERTY_CURRENT_NOW. Unit scaling (µA vs mA) and update frequency vary by OEM kernel."
        ),
        FeatureCatalogEntry(
            title = "Charging ETA & Curve Analytics",
            category = "Analytics",
            classification = FeatureClassification.HARDWARE_DEPENDENT,
            details = "Calculated from measured current and available fuel-gauge/design capacity; shows N/A if unavailable."
        ),
        FeatureCatalogEntry(
            title = "Turbo Optimize Controls",
            category = "Optimization",
            classification = FeatureClassification.ANDROID_RESTRICTED,
            details = "Provides permitted brightness, timeout, Battery Saver, and connectivity shortcuts. Cannot raise hardware wattage."
        ),
        FeatureCatalogEntry(
            title = "Foreground Live Notification",
            category = "Monitoring",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Persistent low-priority live telemetry notification via Android ForegroundService (specialUse)."
        ),
        FeatureCatalogEntry(
            title = "Full Charge & Thermal Warning Alarms",
            category = "Safety",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Real local notifications with vibration/sound when custom target % or °C limit is reached."
        ),
        FeatureCatalogEntry(
            title = "Room Session & Temperature History",
            category = "Health Center",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Stores real device snapshots and completed charging sessions locally in SQLite via Room."
        ),
        FeatureCatalogEntry(
            title = "Dual-Cell Hardware Detection",
            category = "Dual-Cell Lab",
            classification = FeatureClassification.HARDWARE_DEPENDENT,
            details = "Checks if pack voltage exceeds 5.5 V (2S signature). Internal charge-pump rails are never exposed to apps."
        ),
        FeatureCatalogEntry(
            title = "Series / Parallel Circuit Diagram",
            category = "Dual-Cell Lab",
            classification = FeatureClassification.INFORMATIONAL_ONLY,
            details = "Interactive educational schematic illustrating 1S, 2S, and 2P topologies. Does not control circuitry."
        ),
        FeatureCatalogEntry(
            title = "OEM Fast-Charge Protocol Handshake",
            category = "Diagnostics",
            classification = FeatureClassification.ANDROID_RESTRICTED,
            details = "Proprietary SCP/SuperCharge/PD negotiation bytes are kernel-private on rootless Android 10+."
        ),
        FeatureCatalogEntry(
            title = "Hardware Charge Cutoff (e.g., 80%)",
            category = "Battery Care",
            classification = FeatureClassification.ANDROID_RESTRICTED,
            details = "Rootless apps cannot disconnect AC/USB current physically. App provides timely alarm reminders instead."
        ),
        FeatureCatalogEntry(
            title = "Battery Health Percentage Estimate",
            category = "Health Center",
            classification = FeatureClassification.HARDWARE_DEPENDENT,
            details = "Inferred from fuel-gauge charge counter when available; clearly labeled with accuracy limits."
        ),
        FeatureCatalogEntry(
            title = "Hardware Cycle Count",
            category = "Health Center",
            classification = FeatureClassification.ANDROID_RESTRICTED,
            details = "Android 10 does not expose raw cycle counters to third-party apps; app tracks observed sessions instead."
        ),
        FeatureCatalogEntry(
            title = "EMUI Background App Protection Tips",
            category = "Compatibility",
            classification = FeatureClassification.INFORMATIONAL_ONLY,
            details = "Guidance to prevent Huawei EMUI PowerGenie from stopping live thermal/charge alerts prematurely."
        ),
        FeatureCatalogEntry(
            title = "Turbo Optimization Audit & Engine",
            category = "Phase 3 • Optimization",
            classification = FeatureClassification.ANDROID_RESTRICTED,
            details = "Checks accessible power states (Battery Saver, brightness, timeout, radios) and applies permitted settings. Cannot raise hardware wattage."
        ),
        FeatureCatalogEntry(
            title = "Current / Voltage / Thermal Trends",
            category = "Phase 3 • Analytics",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Computes rolling rising/stable/falling trends strictly from logged Room telemetry samples."
        ),
        FeatureCatalogEntry(
            title = "Session Comparison & Daily/Weekly Reports",
            category = "Phase 3 • Analytics",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Aggregates real 24h and 7d Room charging sessions and compares the two latest sessions."
        ),
        FeatureCatalogEntry(
            title = "Thermal Intelligence & °C/10m Slope",
            category = "Phase 3 • Safety",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Evaluates live temperature rate of change and gives safe charging guidance without overriding thermal limits."
        ),
        FeatureCatalogEntry(
            title = "Individual Cell Voltages (Cell 1 / Cell 2)",
            category = "Phase 3 • Dual-Cell Lab",
            classification = FeatureClassification.ANDROID_RESTRICTED,
            details = "Shown as NOT EXPOSED because rootless Android BatteryManager exposes only aggregate pack voltage."
        ),
        FeatureCatalogEntry(
            title = "Battery Care Reminders",
            category = "Phase 3 • Battery Care",
            classification = FeatureClassification.FULLY_FUNCTIONAL,
            details = "Configurable reminders for target charge & heat stress. Never promises artificial battery rejuvenation."
        )
    )
}
