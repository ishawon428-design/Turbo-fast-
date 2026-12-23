package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.UltraChargeApp
import com.example.analytics.ChargingAnalyticsEngine
import com.example.analytics.Phase4Engines
import com.example.data.db.BatterySampleEntity
import com.example.data.db.ChargingSessionEntity
import com.example.data.prefs.UserChargeSettings
import com.example.domain.model.BatteryHealthEstimate
import com.example.domain.model.BatterySafetyReport
import com.example.domain.model.BatterySnapshot
import com.example.domain.model.ChargingDiagnosticsSummary
import com.example.domain.model.ChargingMode
import com.example.domain.model.CompatibilityEntry
import com.example.domain.model.DeviceDiagnosticsReport
import com.example.domain.model.DrainAnalytics
import com.example.domain.model.DualCellAnalysis
import com.example.domain.model.FeatureCatalogEntry
import com.example.domain.model.HardwareProfile
import com.example.domain.model.SafetySeverity
import com.example.domain.model.SmartChargingInsights
import com.example.domain.model.TurboAuditResult
import com.example.monitor.HardwareDetector
import com.example.notification.NotificationHelper
import com.example.optimization.OptimizationController
import com.example.optimization.SystemOptimizationState
import com.example.service.BatteryMonitorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UltraChargeUiState(
    val snapshot: BatterySnapshot = BatterySnapshot(),
    val settings: UserChargeSettings = UserChargeSettings(),
    val sessions: List<ChargingSessionEntity> = emptyList(),
    val samples: List<BatterySampleEntity> = emptyList(),
    val dualCellAnalysis: DualCellAnalysis = ChargingAnalyticsEngine.analyzeDualCell(BatterySnapshot()),
    val healthEstimate: BatteryHealthEstimate = ChargingAnalyticsEngine.estimateHealth(
        BatterySnapshot(),
        emptyList(),
        emptyList()
    ),
    val drainAnalytics: DrainAnalytics = ChargingAnalyticsEngine.computeDrainAnalytics(emptyList(), emptyList()),
    val diagnosticsReport: DeviceDiagnosticsReport = ChargingAnalyticsEngine.buildDiagnosticsReport(
        BatterySnapshot(),
        ChargingAnalyticsEngine.estimateHealth(BatterySnapshot(), emptyList(), emptyList())
    ),
    val smartInsights: SmartChargingInsights = ChargingAnalyticsEngine.computeSmartInsights(
        BatterySnapshot(),
        emptyList(),
        emptyList()
    ),
    val hardwareProfile: HardwareProfile? = null,
    val chargingDiagnostics: ChargingDiagnosticsSummary? = null,
    val batterySafetyReport: BatterySafetyReport = BatterySafetyReport(
        overallSeverity = SafetySeverity.SAFE,
        findings = emptyList(),
        interruptedSessionCount = 0,
        healthTrendLabel = "Collecting data"
    ),
    val compatibilityEntries: List<CompatibilityEntry> = emptyList(),
    val turboAuditResult: TurboAuditResult? = null,
    val activeSessionStartMs: Long? = null,
    val optimizationState: SystemOptimizationState = SystemOptimizationState(),
    val featureCatalog: List<FeatureCatalogEntry> = ChargingAnalyticsEngine.featureClassificationCatalog(),
    val previewWindowBrightnessPct: Int? = null,
    val statusBannerMessage: String? = null
)

private data class UiExtras(
    val optState: SystemOptimizationState,
    val turboAudit: TurboAuditResult?,
    val previewBrightness: Int?
)

class UltraChargeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as UltraChargeApp
    private val monitorRepo = app.batteryMonitorRepository
    private val historyRepo = app.historyRepository
    private val prefsRepo = app.preferencesRepository

    private val _optimizationState = MutableStateFlow(OptimizationController.readState(application))
    private val _turboAuditResult = MutableStateFlow<TurboAuditResult?>(null)
    private val _previewBrightness = MutableStateFlow<Int?>(null)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    @Volatile
    private var inMemorySessionStartMs: Long? = null

    private val uiExtrasFlow = combine(
        _optimizationState,
        _turboAuditResult,
        _previewBrightness
    ) { opt, turbo, preview ->
        UiExtras(opt, turbo, preview)
    }

    val uiState: StateFlow<UltraChargeUiState> = combine(
        monitorRepo.snapshot,
        prefsRepo.settings,
        historyRepo.sessions,
        historyRepo.recentSamples,
        uiExtrasFlow
    ) { snapshot, settings, sessions, samples, extras ->
        val health = ChargingAnalyticsEngine.estimateHealth(snapshot, sessions, samples)
        val insights = ChargingAnalyticsEngine.computeSmartInsights(snapshot, samples, sessions)
        val hwProfile = HardwareDetector.detect(app, snapshot)
        val chargingDiag = Phase4Engines.analyzeChargingDiagnostics(snapshot, samples, sessions, insights)
        val safety = Phase4Engines.evaluateBatterySafety(
            snapshot = snapshot,
            sessions = sessions,
            samples = samples,
            thermalThresholdC = settings.thermalAlertThresholdC,
            insights = insights
        )
        val compatibility = Phase4Engines.evaluateFeatureCompatibility(
            snapshot = snapshot,
            canWriteSettings = extras.optState.canWriteSystemSettings,
            hasNotificationPermission = NotificationHelper.hasNotificationPermission(app)
        )

        val activeDbSession = sessions.firstOrNull { !it.isComplete }
        val resolvedSessionStart = when {
            !snapshot.isPlugged -> {
                inMemorySessionStartMs = null
                null
            }
            activeDbSession != null -> {
                inMemorySessionStartMs = activeDbSession.startTimeMs
                activeDbSession.startTimeMs
            }
            else -> {
                if (inMemorySessionStartMs == null) {
                    inMemorySessionStartMs = snapshot.timestampMs
                }
                inMemorySessionStartMs
            }
        }
        UltraChargeUiState(
            snapshot = snapshot,
            settings = settings,
            sessions = sessions,
            samples = samples,
            dualCellAnalysis = ChargingAnalyticsEngine.analyzeDualCell(snapshot),
            healthEstimate = health,
            drainAnalytics = ChargingAnalyticsEngine.computeDrainAnalytics(samples, sessions),
            diagnosticsReport = ChargingAnalyticsEngine.buildDiagnosticsReport(snapshot, health),
            smartInsights = insights,
            hardwareProfile = hwProfile,
            chargingDiagnostics = chargingDiag,
            batterySafetyReport = safety,
            compatibilityEntries = compatibility,
            turboAuditResult = extras.turboAudit,
            activeSessionStartMs = resolvedSessionStart,
            optimizationState = extras.optState,
            previewWindowBrightnessPct = extras.previewBrightness,
            statusBannerMessage = _bannerMessage.value
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UltraChargeUiState(
                snapshot = monitorRepo.snapshot.value,
                settings = prefsRepo.settings.value,
                dualCellAnalysis = ChargingAnalyticsEngine.analyzeDualCell(monitorRepo.snapshot.value),
                optimizationState = _optimizationState.value
            )
        )

    fun startForegroundMonitorPolling() {
        val interval = prefsRepo.settings.value.activeMode.pollingIntervalChargingMs
        monitorRepo.start(interval)
        refreshOptimizationState()
    }

    fun stopForegroundMonitorPollingIfServiceDisabled() {
        if (!prefsRepo.settings.value.serviceEnabled) {
            monitorRepo.stop()
        }
    }

    fun refreshNow() {
        val snap = monitorRepo.refreshNow()
        refreshOptimizationState()
        viewModelScope.launch {
            runCatching { historyRepo.recordSample(snap) }
                .onFailure { emitBanner("Unable to log sample: ${it.localizedMessage ?: "Storage error"}") }
        }
        emitBanner("Telemetry refreshed & snapshot logged")
    }

    fun refreshOptimizationState() {
        _optimizationState.value = OptimizationController.readState(app)
    }

    fun toggleBackgroundService(enable: Boolean) {
        if (enable) {
            val started = BatteryMonitorService.start(app)
            if (started) {
                prefsRepo.update { it.copy(serviceEnabled = true) }
                emitBanner("Live Foreground Monitoring active")
            } else {
                prefsRepo.update { it.copy(serviceEnabled = false) }
                emitBanner("System blocked background monitor start; try again while app is open")
            }
        } else {
            BatteryMonitorService.stop(app)
            prefsRepo.update { it.copy(serviceEnabled = false) }
            emitBanner("Live Foreground Monitoring stopped")
        }
    }

    fun selectChargingMode(mode: ChargingMode) {
        prefsRepo.selectMode(mode)
        monitorRepo.updatePollingInterval(mode.pollingIntervalChargingMs)
        emitBanner("${mode.displayName} enabled")
    }

    fun setFullChargeAlarm(enabled: Boolean) {
        prefsRepo.update { it.copy(fullChargeAlarmEnabled = enabled) }
    }

    fun setTargetChargePercent(pct: Int) {
        prefsRepo.update { it.copy(targetChargePercent = pct.coerceIn(70, 100)) }
    }

    fun setThermalAlert(enabled: Boolean) {
        prefsRepo.update { it.copy(thermalAlertEnabled = enabled) }
    }

    fun setThermalThresholdC(tempC: Float) {
        prefsRepo.update { it.copy(thermalAlertThresholdC = tempC.coerceIn(35f, 48f)) }
    }

    fun setLiveNotificationEnabled(enabled: Boolean) {
        prefsRepo.update { it.copy(liveNotificationEnabled = enabled) }
    }

    fun setBatteryCareReminderEnabled(enabled: Boolean) {
        prefsRepo.update { it.copy(batteryCareReminderEnabled = enabled) }
    }

    fun setCustomSoundEnabled(enabled: Boolean) {
        prefsRepo.update { it.copy(customNotificationSound = enabled) }
    }

    fun setChargingAnimationEnabled(enabled: Boolean) {
        prefsRepo.update { it.copy(chargingAnimationEnabled = enabled) }
    }

    fun recordManualSnapshot() {
        val snap = monitorRepo.refreshNow()
        viewModelScope.launch {
            runCatching {
                historyRepo.recordSample(snap)
                if (snap.isCharging) {
                    historyRepo.startOrUpdateSession(snap, prefsRepo.settings.value.activeMode.displayName)
                }
            }.onSuccess {
                emitBanner("Snapshot saved to local database")
            }.onFailure {
                emitBanner("Failed to save snapshot")
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            runCatching { historyRepo.deleteSession(sessionId) }
                .onSuccess { emitBanner("Session deleted") }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            runCatching { historyRepo.clearHistory() }
                .onSuccess { emitBanner("Local history cleared") }
        }
    }

    fun updatePreviewBrightness(percent: Int?) {
        _previewBrightness.value = percent
    }

    fun applySystemBrightness(percent: Int): Boolean {
        val ok = OptimizationController.setSystemBrightness(app, percent)
        refreshOptimizationState()
        if (ok) {
            emitBanner("System brightness set to $percent%")
        } else {
            emitBanner("Grant Modify System Settings to change global brightness")
        }
        return ok
    }

    fun applyScreenTimeout(seconds: Int): Boolean {
        val ok = OptimizationController.setScreenTimeoutSeconds(app, seconds)
        refreshOptimizationState()
        if (ok) {
            emitBanner("Screen timeout set to ${if (seconds >= 60) "${seconds / 60}m" else "${seconds}s"}")
        } else {
            emitBanner("Grant Modify System Settings to update timeout")
        }
        return ok
    }

    fun runTurboOptimization(applyPermitted: Boolean): TurboAuditResult {
        val result = OptimizationController.runTurboAudit(
            context = app,
            snapshot = monitorRepo.snapshot.value,
            applyPermitted = applyPermitted
        )
        _turboAuditResult.value = result
        refreshOptimizationState()
        emitBanner(result.summary)
        return result
    }

    fun emitBanner(message: String) {
        _bannerMessage.value = message
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }
}
