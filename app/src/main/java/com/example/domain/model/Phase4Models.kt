package com.example.domain.model

/**
 * Phase 4 automatic hardware, diagnostics, safety, and 5-tier compatibility models.
 * Strictly non-sensitive — excludes IMEI, serial numbers, Android ID, and MAC addresses.
 */
data class HardwareProfile(
    val deviceManufacturer: String,
    val deviceModel: String,
    val deviceCodeName: String,
    val product: String,
    val board: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String?,
    val emuiVersion: String?,
    val kernelVersion: String?,
    val cpuHardware: String?,
    val cpuAbis: List<String>,
    val cpuCoreCount: Int,
    val gpuOpenGlVersion: String?,
    val gpuRendererNote: String,
    val totalRamMb: Long?,
    val availableRamMb: Long?,
    val isLowMemory: Boolean?,
    val batteryTechnology: String?,
    val batteryHealthLabel: String,
    val chargingInterfaceSummary: String,
    val availableBatteryApis: List<String>,
    val isHuaweiP30Pro: Boolean
)

data class ChargingDiagnosticsSummary(
    val currentStabilityLabel: String,
    val currentCoeffOfVariationPct: Double?,
    val voltageTrendLabel: String,
    val temperatureSummary: String,
    val chargingSourceSanity: String,
    val sessionConsistencyLabel: String,
    val chargerWattageNote: String = "Charger/cable rated wattage cannot be identified via rootless Android APIs; only battery-side V × I is estimated."
)

enum class SafetySeverity(val label: String) {
    SAFE("Safe"),
    CAUTION("Caution"),
    ALERT("Alert")
}

data class SafetyFinding(
    val title: String,
    val severity: SafetySeverity,
    val detail: String
)

data class BatterySafetyReport(
    val overallSeverity: SafetySeverity,
    val findings: List<SafetyFinding>,
    val interruptedSessionCount: Int,
    val healthTrendLabel: String,
    val thermalProtectionNote: String = "Android and hardware thermal throttling remain untouched and fully active."
)

enum class CompatibilityLevel(val label: String, val shortLabel: String) {
    FULLY_SUPPORTED("FULLY SUPPORTED", "Full"),
    PARTIALLY_SUPPORTED("PARTIALLY SUPPORTED", "Partial"),
    HARDWARE_DEPENDENT("HARDWARE DEPENDENT", "HW"),
    ANDROID_RESTRICTED("ANDROID RESTRICTED", "OS"),
    NOT_AVAILABLE("NOT AVAILABLE", "N/A")
}

data class CompatibilityEntry(
    val feature: String,
    val category: String,
    val level: CompatibilityLevel,
    val explanation: String
)
