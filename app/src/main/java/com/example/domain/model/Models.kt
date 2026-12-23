package com.example.domain.model

enum class FeatureClassification(
    val shortLabel: String,
    val description: String
) {
    FULLY_FUNCTIONAL(
        shortLabel = "Fully Functional",
        description = "Works reliably via standard rootless Android APIs."
    ),
    HARDWARE_DEPENDENT(
        shortLabel = "Hardware Dependent",
        description = "Availability and accuracy depend on device fuel-gauge IC and OEM firmware."
    ),
    ANDROID_RESTRICTED(
        shortLabel = "Android Restricted",
        description = "Limited by Android OS security or vendor policies without root."
    ),
    INFORMATIONAL_ONLY(
        shortLabel = "Informational Only",
        description = "Educational reference, diagnostics context, or manual user guidance."
    )
}

enum class ChargingMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val behaviorSummary: String,
    val limitations: String,
    val classification: FeatureClassification,
    val defaultTempAlertC: Float,
    val defaultTargetPercent: Int,
    val pollingIntervalChargingMs: Long
) {
    NORMAL(
        id = "normal",
        displayName = "Normal Mode",
        subtitle = "Standard balanced telemetry",
        behaviorSummary = "Monitors voltage, current, temperature, and wattage with standard 3-second charging polling and low battery overhead.",
        limitations = "Passive monitoring only. Does not alter OS charging policy or hardware current limits.",
        classification = FeatureClassification.FULLY_FUNCTIONAL,
        defaultTempAlertC = 43f,
        defaultTargetPercent = 100,
        pollingIntervalChargingMs = 3_000L
    ),
    SMART(
        id = "smart",
        displayName = "Smart Mode",
        subtitle = "Adaptive alerts & session analytics",
        behaviorSummary = "Adjusts polling interval based on charging state, alerts at 90% target charge to reduce voltage stress, and monitors thermal drift.",
        limitations = "Cannot physically stop power flow at 90% without root or OEM firmware support; uses alarm notifications instead.",
        classification = FeatureClassification.FULLY_FUNCTIONAL,
        defaultTempAlertC = 40f,
        defaultTargetPercent = 90,
        pollingIntervalChargingMs = 2_500L
    ),
    TURBO_OPTIMIZATION(
        id = "turbo",
        displayName = "Turbo Optimization",
        subtitle = "Safe screen & background load reduction",
        behaviorSummary = "Encourages lower display brightness, shorter screen timeout, and Battery Saver shortcuts to minimize parasitic discharge during charging.",
        limitations = "Never increases hardware-negotiated wattage (e.g., Huawei 40W SuperCharge). Lower load only frees a small margin of net input power.",
        classification = FeatureClassification.ANDROID_RESTRICTED,
        defaultTempAlertC = 42f,
        defaultTargetPercent = 100,
        pollingIntervalChargingMs = 2_000L
    ),
    COOLING_ALERT(
        id = "cooling",
        displayName = "Cooling Alert Mode",
        subtitle = "Proactive thermal threshold watch",
        behaviorSummary = "Uses tighter 38°C thermal alerts and faster temperature tracking to warn you early during warm ambient or heavy-load charging.",
        limitations = "Does not bypass or override OEM thermal throttling. Physical cooling requires reducing load, removing thick cases, or pausing use.",
        classification = FeatureClassification.FULLY_FUNCTIONAL,
        defaultTempAlertC = 38f,
        defaultTargetPercent = 100,
        pollingIntervalChargingMs = 2_000L
    ),
    BATTERY_CARE(
        id = "care",
        displayName = "Battery Care Mode",
        subtitle = "Longevity-focused 80% alert profile",
        behaviorSummary = "Sets an 80% full-charge reminder and 39°C heat warning to help lower lithium-ion high-voltage aging and thermal wear over time.",
        limitations = "Android does not allow rootless apps to cut USB/AC current at 80%. You must unplug manually (or use built-in EMUI Smart Charge).",
        classification = FeatureClassification.FULLY_FUNCTIONAL,
        defaultTempAlertC = 39f,
        defaultTargetPercent = 80,
        pollingIntervalChargingMs = 3_500L
    );

    companion object {
        fun fromId(id: String?): ChargingMode =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class ThermalState(val label: String) {
    COLD("Cold (< 10°C)"),
    OPTIMAL("Optimal (10–35°C)"),
    WARM("Warm (35–40°C)"),
    ELEVATED("Elevated (40–45°C)"),
    CRITICAL("Overheat (> 45°C)"),
    UNKNOWN("Unavailable")
}

data class BatterySnapshot(
    val percentage: Int? = null,
    val levelRaw: Int = -1,
    val scaleRaw: Int = -1,
    val isCharging: Boolean = false,
    val isPlugged: Boolean = false,
    val isFull: Boolean = false,
    val statusCode: Int = -1,
    val statusLabel: String = "Unknown",
    val plugType: String = "Battery",
    val voltageMv: Int? = null,
    val currentNowMa: Double? = null,
    val currentAvgMa: Double? = null,
    val currentRawValue: Long? = null,
    val currentAvgRawValue: Long? = null,
    val currentUnitNote: String = "Unavailable",
    val powerWatts: Double? = null,
    val temperatureCelsius: Double? = null,
    val thermalState: ThermalState = ThermalState.UNKNOWN,
    val healthCode: Int = -1,
    val healthLabel: String = "Unknown",
    val technology: String? = null,
    val chargeCounterUah: Int? = null,
    val energyCounterNwh: Long? = null,
    val capacityPropertyPct: Int? = null,
    val designCapacityMah: Int? = null,
    val isCurrentNowSupported: Boolean = false,
    val isCurrentAvgSupported: Boolean = false,
    val isChargeCounterSupported: Boolean = false,
    val isCapacityPropertySupported: Boolean = false,
    val isEnergyCounterSupported: Boolean = false,
    val batterySidePowerLabel: String = "Unavailable",
    val chargerInputPowerNote: String = "Actual wall/charger input wattage is not exposed to rootless Android (DC-DC conversion losses are ~10–18%).",
    val detectedChargeTier: String = "Unknown",
    val estimatedTimeToFullMinutes: Int? = null,
    val etaSourceNote: String = "Unavailable",
    val deviceManufacturer: String = "",
    val deviceModel: String = "",
    val deviceProduct: String = "",
    val deviceCodeName: String = "",
    val deviceBoard: String = "",
    val deviceHardware: String = "",
    val buildDisplay: String = "",
    val buildType: String = "",
    val securityPatch: String? = null,
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val kernelVersion: String? = null,
    val emuiVersion: String? = null,
    val isHuaweiP30Pro: Boolean = false,
    val lastErrorNote: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val isPowerMeasurable: Boolean get() = powerWatts != null && powerWatts > 0.0
    val hasValidCurrent: Boolean get() = currentNowMa != null
}

enum class DiagnosticStatus(val label: String) {
    AVAILABLE("Available"),
    UNSUPPORTED("Unsupported"),
    RESTRICTED("Restricted"),
    ESTIMATED("Estimated")
}

data class DiagnosticItem(
    val name: String,
    val apiSource: String,
    val status: DiagnosticStatus,
    val valueText: String,
    val notes: String
)

data class DeviceDiagnosticsReport(
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String?,
    val manufacturer: String,
    val model: String,
    val deviceCodeName: String,
    val board: String,
    val hardware: String,
    val buildDisplay: String,
    val buildType: String,
    val kernelVersion: String?,
    val emuiVersion: String?,
    val isHuaweiP30Pro: Boolean,
    val items: List<DiagnosticItem>,
    val generatedAtMs: Long = System.currentTimeMillis()
) {
    val availableCount: Int get() = items.count { it.status == DiagnosticStatus.AVAILABLE }
    val estimatedCount: Int get() = items.count { it.status == DiagnosticStatus.ESTIMATED }
    val restrictedCount: Int get() = items.count { it.status == DiagnosticStatus.RESTRICTED }
    val unsupportedCount: Int get() = items.count { it.status == DiagnosticStatus.UNSUPPORTED }

    fun toPlainTextReport(): String = buildString {
        appendLine("ULTRA CHARGE PRO — DEVICE DIAGNOSTICS REPORT")
        appendLine("================================================")
        appendLine("Manufacturer / Model : $manufacturer $model")
        if (isHuaweiP30Pro) appendLine("Target Match         : Huawei P30 Pro detected")
        appendLine("Android / API Level  : $androidVersion (API $sdkInt)")
        appendLine("EMUI Version         : ${emuiVersion ?: "Not exposed / N/A"}")
        appendLine("Security Patch       : ${securityPatch ?: "N/A"}")
        appendLine("Device / Board / HW  : $deviceCodeName / $board / $hardware")
        appendLine("Build Display / Type : $buildDisplay ($buildType)")
        appendLine("Kernel Version       : ${kernelVersion ?: "Not accessible"}")
        appendLine("Sensitive IDs        : Excluded by design (no IMEI, Serial, or Android ID)")
        appendLine()
        appendLine("SUMMARY: $availableCount Available • $estimatedCount Estimated • $restrictedCount Restricted • $unsupportedCount Unsupported")
        appendLine()
        items.forEach { item ->
            appendLine("[${item.status.label.uppercase()}] ${item.name}")
            appendLine("  Value  : ${item.valueText}")
            appendLine("  Source : ${item.apiSource}")
            appendLine("  Note   : ${item.notes}")
        }
    }
}

data class DualCellAnalysis(
    val configurationLabel: String,
    val isDualCellVoltageDetected: Boolean,
    val detectionNote: String,
    val nominalVoltageLabel: String,
    val measuredVoltageMv: Int?,
    val voltageStatus: String,
    val voltageDeltaFromNominalMv: Int?,
    val cellChemistryLabel: String,
    val huaweiArchitectureNote: String?,
    val classification: FeatureClassification
)

data class BatteryHealthEstimate(
    val systemHealthLabel: String,
    val estimatedPercent: Int?,
    val accuracyLabel: String,
    val explanation: String,
    val estimatedCycles: Double?,
    val cycleSourceNote: String,
    val measuredCapacityMah: Int?,
    val designCapacityMah: Int?,
    val classification: FeatureClassification
)

data class DrainAnalytics(
    val dischargeRatePctPerHour: Double?,
    val avgChargingPowerWatts: Double?,
    val peakChargingPowerWatts: Double?,
    val avgTemperatureC: Double?,
    val maxTemperatureC: Double?,
    val minTemperatureC: Double?,
    val sampleCount: Int,
    val completedSessionCount: Int
)

data class FeatureCatalogEntry(
    val title: String,
    val category: String,
    val classification: FeatureClassification,
    val details: String
)

enum class TrendDirection(val label: String) {
    RISING("Rising"),
    STABLE("Stable"),
    FALLING("Falling"),
    INSUFFICIENT_DATA("Insufficient Data")
}

data class MetricTrend(
    val label: String,
    val direction: TrendDirection,
    val deltaText: String,
    val note: String
)

data class SessionComparison(
    val latestLabel: String,
    val previousLabel: String,
    val avgPowerDeltaW: Double?,
    val peakPowerDeltaW: Double?,
    val avgTempDeltaC: Double?,
    val avgCurrentDeltaMa: Double?,
    val gainedPctDelta: Int,
    val durationDeltaMin: Long
)

data class PeriodReport(
    val periodLabel: String,
    val sessionCount: Int,
    val sampleCount: Int,
    val totalChargedPct: Int,
    val avgPowerWatts: Double?,
    val peakPowerWatts: Double?,
    val avgCurrentMa: Double?,
    val avgTempCelsius: Double?,
    val maxTempCelsius: Double?,
    val avgVoltageMv: Int?
)

data class ThermalIntelligence(
    val currentTempC: Double?,
    val state: ThermalState,
    val trend: MetricTrend,
    val ratePer10MinC: Double?,
    val recommendation: String,
    val isSafeForFastCharging: Boolean
)

data class SmartChargingInsights(
    val chargingSpeedLabel: String,
    val efficiencyIndicator: String,
    val efficiencyNote: String,
    val currentTrend: MetricTrend,
    val voltageTrend: MetricTrend,
    val temperatureTrend: MetricTrend,
    val thermalIntelligence: ThermalIntelligence,
    val sessionComparison: SessionComparison?,
    val dailyReport: PeriodReport,
    val weeklyReport: PeriodReport
)

data class TurboCheckItem(
    val title: String,
    val statusLabel: String,
    val detail: String,
    val isOptimal: Boolean,
    val canAutoApply: Boolean = false
)

data class TurboAuditResult(
    val timestampMs: Long,
    val appliedActionsCount: Int,
    val items: List<TurboCheckItem>,
    val summary: String,
    val note: String = "Power-draw optimizations only — never increases hardware-negotiated charging wattage."
)
