package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.UltraChargeApp
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Battery-efficient Foreground Service that provides:
 * - Ongoing live telemetry notification
 * - Automatic charging session tracking & throttled Room sample logging
 * - Full / target charge alarm & thermal warning alerts (with cooldown)
 */
class BatteryMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    private var lastSampleTimeMs: Long = 0L
    private var lastSamplePct: Int? = null
    private var lastSampleTempC: Double? = null
    private var activeSessionId: Long? = null
    private var fullAlarmFiredForCycle = false
    private var lastThermalAlertMs: Long = 0L
    private var lastCareReminderMs: Long = 0L
    private var lastTargetPercent: Int = 100
    private var lastNotificationSignature: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as? UltraChargeApp ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_STOP) {
            app.preferencesRepository.update { it.copy(serviceEnabled = false) }
            stopMonitoringAndSelf()
            return START_NOT_STICKY
        }

        NotificationHelper.ensureChannels(this)
        val initialSnapshot = app.batteryMonitorRepository.snapshot.value
        val initialSettings = app.preferencesRepository.settings.value
        val initialNotification = NotificationHelper.buildLiveNotification(
            this,
            initialSnapshot,
            initialSettings.activeMode.displayName
        )

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        val startedFg = runCatching {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.ID_LIVE_MONITOR,
                initialNotification,
                fgsType
            )
            true
        }.getOrDefault(false)

        if (!startedFg) {
            app.preferencesRepository.update { it.copy(serviceEnabled = false) }
            stopSelf()
            return START_NOT_STICKY
        }

        app.batteryMonitorRepository.start(initialSettings.activeMode.pollingIntervalChargingMs)
        app.preferencesRepository.update { it.copy(serviceEnabled = true) }

        if (monitorJob?.isActive != true) {
            monitorJob = serviceScope.launch {
                combine(
                    app.batteryMonitorRepository.snapshot,
                    app.preferencesRepository.settings
                ) { snapshot, settings -> snapshot to settings }
                    .collect { (snapshot, settings) ->
                        runCatching {
                            app.batteryMonitorRepository.updatePollingInterval(
                                settings.activeMode.pollingIntervalChargingMs
                            )

                            // Reset full-charge alarm if target threshold changes or unplugged
                            if (lastTargetPercent != settings.targetChargePercent) {
                                lastTargetPercent = settings.targetChargePercent
                                fullAlarmFiredForCycle = false
                            }

                            if (!snapshot.isPlugged) {
                                fullAlarmFiredForCycle = false
                                if (activeSessionId != null) {
                                    app.historyRepository.closeActiveSessionIfAny(snapshot)
                                    activeSessionId = null
                                }
                            } else if (snapshot.isCharging || snapshot.isFull) {
                                activeSessionId = app.historyRepository.startOrUpdateSession(
                                    snapshot,
                                    settings.activeMode.displayName
                                )
                            }

                            // Throttled Room logging to stay battery-friendly
                            val now = System.currentTimeMillis()
                            val minInterval = if (snapshot.isCharging) 30_000L else 120_000L
                            val pctChanged = snapshot.percentage != null && snapshot.percentage != lastSamplePct
                            val prevTemp = lastSampleTempC
                            val tempChanged = snapshot.temperatureCelsius != null &&
                                prevTemp != null &&
                                abs(snapshot.temperatureCelsius - prevTemp) >= 1.0

                            if (now - lastSampleTimeMs >= minInterval || pctChanged || tempChanged) {
                                app.historyRepository.recordSample(snapshot, activeSessionId)
                                lastSampleTimeMs = now
                                lastSamplePct = snapshot.percentage
                                lastSampleTempC = snapshot.temperatureCelsius
                            }

                            // Deduplicated ongoing notification update (reduces EMUI/IPC wakeups)
                            if (settings.liveNotificationEnabled &&
                                NotificationHelper.hasNotificationPermission(this@BatteryMonitorService)
                            ) {
                                val powerBucket = snapshot.powerWatts?.let { "%.1f".format(it) } ?: "N/A"
                                val tempBucket = snapshot.temperatureCelsius?.let { "%.1f".format(it) } ?: "N/A"
                                val signature = "${snapshot.percentage}|${snapshot.statusLabel}|${snapshot.plugType}|$powerBucket|$tempBucket|${snapshot.voltageMv}|${settings.activeMode.id}"
                                if (signature != lastNotificationSignature) {
                                    lastNotificationSignature = signature
                                    val notification = NotificationHelper.buildLiveNotification(
                                        this@BatteryMonitorService,
                                        snapshot,
                                        settings.activeMode.displayName
                                    )
                                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                                    runCatching {
                                        nm?.notify(NotificationHelper.ID_LIVE_MONITOR, notification)
                                    }
                                }
                            }

                            // Full / target charge alarm
                            val pct = snapshot.percentage
                            if (settings.fullChargeAlarmEnabled &&
                                snapshot.isPlugged &&
                                pct != null &&
                                pct >= settings.targetChargePercent &&
                                !fullAlarmFiredForCycle
                            ) {
                                fullAlarmFiredForCycle = true
                                NotificationHelper.postFullChargeAlarm(
                                    context = this@BatteryMonitorService,
                                    percentage = pct,
                                    targetPercent = settings.targetChargePercent,
                                    soundEnabled = settings.customNotificationSound
                                )
                            }

                            // Thermal warning alert (5-minute cooldown prevents spam)
                            val tempC = snapshot.temperatureCelsius
                            val thermalCooldownMs = 5L * 60L * 1000L
                            if (settings.thermalAlertEnabled &&
                                tempC != null &&
                                tempC >= settings.thermalAlertThresholdC &&
                                (now - lastThermalAlertMs) >= thermalCooldownMs
                            ) {
                                lastThermalAlertMs = now
                                NotificationHelper.postThermalAlert(
                                    context = this@BatteryMonitorService,
                                    tempC = tempC,
                                    thresholdC = settings.thermalAlertThresholdC,
                                    soundEnabled = settings.customNotificationSound
                                )
                            }

                            // Battery Care reminder when discharging below 20% (6-hour cooldown)
                            val careCooldownMs = 6L * 60L * 60L * 1000L
                            if (settings.batteryCareReminderEnabled &&
                                !snapshot.isPlugged &&
                                pct != null &&
                                pct in 5..19 &&
                                (now - lastCareReminderMs) >= careCooldownMs
                            ) {
                                lastCareReminderMs = now
                                NotificationHelper.postCareReminder(
                                    context = this@BatteryMonitorService,
                                    title = "Battery Care Reminder ($pct%)",
                                    message = "Battery is below 20%. Charging before deep discharge helps reduce long-term lithium-ion wear.",
                                    soundEnabled = settings.customNotificationSound
                                )
                            }
                        }
                    }
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopMonitoringAndSelf() {
        monitorJob?.cancel()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    companion object {
        const val ACTION_START = "com.example.action.START_MONITOR"
        const val ACTION_STOP = "com.example.action.STOP_MONITOR"

        fun start(context: Context): Boolean {
            return runCatching {
                val intent = Intent(context, BatteryMonitorService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            runCatching {
                val intent = Intent(context, BatteryMonitorService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }.onFailure {
                // Service may already be stopped or blocked by background execution limits
                runCatching {
                    context.stopService(Intent(context, BatteryMonitorService::class.java))
                }
            }
        }
    }
}
