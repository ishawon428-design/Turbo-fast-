package com.example.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.example.analytics.ChargingAnalyticsEngine
import com.example.domain.model.BatterySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Hardware-honest BatteryManager monitor designed for rootless Android 7.0–16+
 * with explicit handling for Huawei P30 Pro (VOG-L29 / L09 / L04, Kirin 980, EMUI / Android 10)
 * and OEM fuel-gauge unit quirks.
 *
 * Zero fake sensor readings are ever emitted. Missing or unsupported properties emit null.
 */
class BatteryMonitorRepository(context: Context) {

    private val appContext = context.applicationContext
    private val batteryManager =
        appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollingJob: Job? = null
    private var receiverRegistered = false
    private var pollingIntervalMs = 3_000L
    private var latestIntent: Intent? = null

    private val designCapacityMah: Int? by lazy { readDesignCapacityMah(appContext) }
    private val kernelVersion: String? by lazy { readKernelVersionSafely() }
    private val emuiVersion: String? by lazy { readEmuiVersionSafely() }

    private val _snapshot = MutableStateFlow(readSnapshot())
    val snapshot: StateFlow<BatterySnapshot> = _snapshot.asStateFlow()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                latestIntent = intent
                _snapshot.value = readSnapshot(intent)
            }
        }
    }

    @Synchronized
    fun start(intervalChargingMs: Long = 3_000L) {
        pollingIntervalMs = intervalChargingMs.coerceIn(1_500L, 15_000L)
        if (!receiverRegistered) {
            runCatching {
                val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                latestIntent = appContext.registerReceiver(batteryReceiver, filter)
                receiverRegistered = true
            }
        }
        _snapshot.value = readSnapshot(latestIntent)

        if (pollingJob?.isActive != true) {
            pollingJob = scope.launch {
                while (isActive) {
                    val current = readSnapshot(latestIntent)
                    _snapshot.value = current
                    // Poll faster when actively charging, slower when on battery to conserve energy
                    val nextDelay = if (current.isCharging || current.isPlugged) {
                        pollingIntervalMs
                    } else {
                        (pollingIntervalMs * 3L).coerceAtLeast(10_000L)
                    }
                    delay(nextDelay)
                }
            }
        }
    }

    fun updatePollingInterval(intervalChargingMs: Long) {
        pollingIntervalMs = intervalChargingMs.coerceIn(1_500L, 15_000L)
    }

    fun refreshNow(): BatterySnapshot {
        val intent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull() ?: latestIntent
        latestIntent = intent
        val updated = readSnapshot(intent)
        _snapshot.value = updated
        return updated
    }

    @Synchronized
    fun stop() {
        pollingJob?.cancel()
        pollingJob = null
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(batteryReceiver) }
            receiverRegistered = false
        }
    }

    private fun readSnapshot(stickyIntent: Intent? = null): BatterySnapshot {
        var lastError: String? = null
        val intent = stickyIntent ?: runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.onFailure { lastError = it.message ?: it::class.simpleName }.getOrNull()

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val pctFromIntent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null
        val capacityPropertyPct = readIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
        val percentage = pctFromIntent ?: capacityPropertyPct

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL
        val isPlugged = plugged != 0 || isCharging || isFull

        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
            else -> "Unknown"
        }

        val plugType = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
            0 -> "Battery"
            else -> "Unknown"
        }

        val voltageRaw = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageMv = when {
            voltageRaw in 1..20 -> voltageRaw * 1000 // Rare ROM quirk reporting volts instead of mV
            voltageRaw in 100..25_000 -> voltageRaw
            else -> null
        }

        val tempRaw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val temperatureCelsius = if (tempRaw != Int.MIN_VALUE && tempRaw in -400..1200) {
            tempRaw / 10.0
        } else {
            null
        }

        val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val healthLabel = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() }

        val rawCurrentNow = readLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val rawCurrentAvg = readLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)

        val (currentNowMa, unitNote) = ChargingAnalyticsEngine.normalizeCurrentToMa(rawCurrentNow)
        val (currentAvgMa, _) = ChargingAnalyticsEngine.normalizeCurrentToMa(rawCurrentAvg)

        // Estimated battery-side electrical power: Power (W) = Voltage (V) × Current (A)
        val powerWatts = ChargingAnalyticsEngine.calculateBatterySidePowerWatts(voltageMv, currentNowMa)
        val batterySidePowerLabel = when {
            powerWatts != null && isCharging -> "Battery-side est. (V × I)"
            powerWatts != null -> "Battery-side discharge est."
            else -> "Requires valid I & V"
        }

        val chargeCounterUah = readIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?.takeIf { it > 0 }
        val energyCounterNwh = readLongProperty(BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER)
            ?.takeIf { it > 0L && it != Long.MIN_VALUE }

        val manufacturer = Build.MANUFACTURER.orEmpty()
        val model = Build.MODEL.orEmpty()
        val product = Build.PRODUCT.orEmpty()
        val deviceCodeName = Build.DEVICE.orEmpty()
        val board = Build.BOARD.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        val buildDisplay = Build.DISPLAY.orEmpty()
        val buildType = Build.TYPE.orEmpty()
        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val isHuaweiP30Pro = manufacturer.equals("HUAWEI", ignoreCase = true) && (
            model.contains("VOG", ignoreCase = true) ||
                product.contains("VOG", ignoreCase = true) ||
                model.contains("P30 Pro", ignoreCase = true)
            )

        val (etaMinutes, etaSource) = ChargingAnalyticsEngine.estimateTimeToFullMinutes(
            percentage = percentage,
            isCharging = isCharging,
            currentNowMa = currentNowMa,
            currentAvgMa = currentAvgMa,
            chargeCounterUah = chargeCounterUah,
            designCapacityMah = designCapacityMah
        )

        val detectedTier = ChargingAnalyticsEngine.inferChargeTier(
            isPlugged = isPlugged,
            isCharging = isCharging,
            isFull = isFull,
            plugType = plugType,
            powerWatts = powerWatts
        )

        return BatterySnapshot(
            percentage = percentage,
            levelRaw = level,
            scaleRaw = scale,
            isCharging = isCharging,
            isPlugged = isPlugged,
            isFull = isFull,
            statusCode = status,
            statusLabel = statusLabel,
            plugType = plugType,
            voltageMv = voltageMv,
            currentNowMa = currentNowMa,
            currentAvgMa = currentAvgMa,
            currentRawValue = rawCurrentNow,
            currentAvgRawValue = rawCurrentAvg,
            currentUnitNote = unitNote,
            powerWatts = powerWatts,
            temperatureCelsius = temperatureCelsius,
            thermalState = ChargingAnalyticsEngine.classifyTemperature(temperatureCelsius),
            healthCode = healthCode,
            healthLabel = healthLabel,
            technology = technology,
            chargeCounterUah = chargeCounterUah,
            energyCounterNwh = energyCounterNwh,
            capacityPropertyPct = capacityPropertyPct,
            designCapacityMah = designCapacityMah,
            isCurrentNowSupported = currentNowMa != null,
            isCurrentAvgSupported = currentAvgMa != null,
            isChargeCounterSupported = chargeCounterUah != null,
            isCapacityPropertySupported = capacityPropertyPct != null,
            isEnergyCounterSupported = energyCounterNwh != null,
            batterySidePowerLabel = batterySidePowerLabel,
            detectedChargeTier = detectedTier,
            estimatedTimeToFullMinutes = etaMinutes,
            etaSourceNote = etaSource,
            deviceManufacturer = manufacturer,
            deviceModel = model,
            deviceProduct = product,
            deviceCodeName = deviceCodeName,
            deviceBoard = board,
            deviceHardware = hardware,
            buildDisplay = buildDisplay,
            buildType = buildType,
            securityPatch = securityPatch,
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            kernelVersion = kernelVersion,
            emuiVersion = emuiVersion,
            isHuaweiP30Pro = isHuaweiP30Pro,
            lastErrorNote = lastError,
            timestampMs = System.currentTimeMillis()
        )
    }

    private fun readIntProperty(id: Int): Int? {
        val manager = batteryManager ?: return null
        val value = runCatching { manager.getIntProperty(id) }.getOrNull() ?: return null
        return if (value == Int.MIN_VALUE || value == Int.MAX_VALUE) null else value
    }

    private fun readLongProperty(id: Int): Long? {
        val manager = batteryManager ?: return null
        val value = runCatching { manager.getLongProperty(id) }.getOrNull() ?: return null
        return if (value == Long.MIN_VALUE || value == Long.MAX_VALUE) null else value
    }

    /**
     * Reads non-sensitive Linux kernel version via JVM os.version, falling back to /proc/version
     * only if readable without raising SecurityException or IOException.
     */
    private fun readKernelVersionSafely(): String? {
        val osVersion = runCatching { System.getProperty("os.version") }.getOrNull()?.trim()
        if (!osVersion.isNullOrBlank()) return osVersion
        return runCatching {
            java.io.File("/proc/version").bufferedReader().use { it.readLine()?.trim() }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    /**
     * Safely queries non-sensitive ro.build.version.emui property on Huawei EMUI devices.
     * Gracefully returns null on non-Huawei devices or restricted Android builds.
     */
    private fun readEmuiVersionSafely(): String? {
        return runCatching {
            val sp = Class.forName("android.os.SystemProperties")
            val get = sp.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, "ro.build.version.emui", "") as? String)?.trim()
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    /**
     * Attempts to read rated battery capacity (mAh) from Android's internal PowerProfile.
     * Gracefully returns null if restricted by hidden API policy on newer Android releases.
     */
    private fun readDesignCapacityMah(context: Context): Int? {
        return runCatching {
            val powerProfileClass = Class.forName("com.android.internal.os.PowerProfile")
            val instance = powerProfileClass.getConstructor(Context::class.java).newInstance(context)
            val method = powerProfileClass.getMethod("getBatteryCapacity")
            val capacity = method.invoke(instance) as? Double
            capacity?.toInt()?.takeIf { it in 500..25_000 }
        }.getOrNull()
    }
}
