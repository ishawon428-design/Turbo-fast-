package com.example.optimization

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager

data class SystemOptimizationState(
    val isPowerSaveMode: Boolean = false,
    val canWriteSystemSettings: Boolean = false,
    val systemBrightnessPercent: Int? = null,
    val screenTimeoutSeconds: Int? = null
)

/**
 * Provides strictly safe, rootless, Android-permitted optimization controls and system shortcuts.
 * Never claims to boost hardware wattage, modify voltage, or bypass thermal throttling.
 */
object OptimizationController {

    fun readState(context: Context): SystemOptimizationState {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        val canWrite = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

        val brightnessPct = runCatching {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            ((raw / 255f) * 100f).toInt().coerceIn(0, 100)
        }.getOrNull()

        val timeoutSec = runCatching {
            val rawMs = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
            (rawMs / 1000).coerceAtLeast(1)
        }.getOrNull()

        return SystemOptimizationState(
            isPowerSaveMode = isPowerSave,
            canWriteSystemSettings = canWrite,
            systemBrightnessPercent = brightnessPct,
            screenTimeoutSeconds = timeoutSec
        )
    }

    /**
     * Immediately applies a safe in-app window brightness override without requiring WRITE_SETTINGS.
     */
    fun applyWindowBrightness(activity: Activity?, percent: Int?) {
        val window = activity?.window ?: return
        val params = window.attributes
        params.screenBrightness = if (percent == null) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        } else {
            (percent.coerceIn(5, 100) / 100f)
        }
        window.attributes = params
    }

    /**
     * Writes global system brightness only if the user explicitly granted WRITE_SETTINGS.
     * Returns true if applied.
     */
    fun setSystemBrightness(context: Context, percent: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            val value = ((percent.coerceIn(5, 100) / 100f) * 255f).toInt().coerceIn(10, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            true
        }.getOrDefault(false)
    }

    /**
     * Writes global screen timeout (ms) only if the user explicitly granted WRITE_SETTINGS.
     * Returns true if applied.
     */
    fun setScreenTimeoutSeconds(context: Context, seconds: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_OFF_TIMEOUT,
                seconds.coerceIn(15, 1800) * 1000
            )
            true
        }.getOrDefault(false)
    }

    fun openWriteSettingsPermission(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeLaunch(context, intent, Intent(Settings.ACTION_SETTINGS))
    }

    fun openBatterySaverSettings(context: Context) {
        safeLaunch(
            context,
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
            Intent(Intent.ACTION_POWER_USAGE_SUMMARY)
        )
    }

    fun openBatteryUsageSettings(context: Context) {
        safeLaunch(
            context,
            Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    fun openDisplaySettings(context: Context) {
        safeLaunch(context, Intent(Settings.ACTION_DISPLAY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openWifiPanel(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        safeLaunch(context, intent, Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    fun openBluetoothSettings(context: Context) {
        safeLaunch(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openAirplaneModeSettings(context: Context) {
        safeLaunch(context, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openLocationSettings(context: Context) {
        safeLaunch(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        safeLaunch(context, intent, Intent(Settings.ACTION_SETTINGS))
    }

    /**
     * Functional Phase 3 Turbo Optimization Engine audit.
     * Reads strictly accessible system/power states without intrusive permissions
     * and optionally applies permitted global settings when WRITE_SETTINGS is granted.
     */
    fun runTurboAudit(
        context: Context,
        snapshot: com.example.domain.model.BatterySnapshot,
        applyPermitted: Boolean = false
    ): com.example.domain.model.TurboAuditResult {
        var appliedCount = 0
        val canWrite = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        val items = mutableListOf<com.example.domain.model.TurboCheckItem>()

        // 1. Battery Saver status
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = runCatching { pm?.isPowerSaveMode == true }.getOrDefault(false)
        items += com.example.domain.model.TurboCheckItem(
            title = "Battery Saver Mode",
            statusLabel = if (isPowerSave) "Active" else "Off",
            detail = if (isPowerSave) "Background sync & animations throttled by Android." else "Tap Battery Saver shortcut below to cut background drain.",
            isOptimal = isPowerSave
        )

        // 2. Display brightness
        var brightnessPct = runCatching {
            val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
            ((raw / 255f) * 100f).toInt().coerceIn(0, 100)
        }.getOrNull()

        if (applyPermitted && canWrite && brightnessPct != null && brightnessPct > 35) {
            if (setSystemBrightness(context, 30)) {
                brightnessPct = 30
                appliedCount++
            }
        }
        val brightOptimal = brightnessPct != null && brightnessPct <= 35
        items += com.example.domain.model.TurboCheckItem(
            title = "Screen Brightness",
            statusLabel = brightnessPct?.let { "$it%" } ?: "Restricted",
            detail = when {
                brightOptimal -> "Low brightness reduces display heat & parasitic draw."
                brightnessPct != null && canWrite -> "High brightness draws extra power; tap Apply to set 30%."
                else -> "Use slider above (in-app preview works without permission)."
            },
            isOptimal = brightOptimal,
            canAutoApply = !brightOptimal && canWrite
        )

        // 3. Screen timeout
        var timeoutSec = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT) / 1000
        }.getOrNull()

        if (applyPermitted && canWrite && timeoutSec != null && timeoutSec > 30) {
            if (setScreenTimeoutSeconds(context, 30)) {
                timeoutSec = 30
                appliedCount++
            }
        }
        val timeoutOptimal = timeoutSec != null && timeoutSec <= 30
        items += com.example.domain.model.TurboCheckItem(
            title = "Screen Timeout",
            statusLabel = timeoutSec?.let { if (it >= 60) "${it / 60}m" else "${it}s" } ?: "Restricted",
            detail = if (timeoutOptimal) "Short timeout minimizes idle screen-on load." else "Set to 30s or shorter to reduce heat while charging.",
            isOptimal = timeoutOptimal,
            canAutoApply = !timeoutOptimal && canWrite
        )

        // 4. Wi-Fi & Bluetooth state (zero-permission Settings.Global check, safe fallback)
        val wifiOn = readGlobalFlag(context, "wifi_on")
        items += com.example.domain.model.TurboCheckItem(
            title = "Wi-Fi Radio",
            statusLabel = when (wifiOn) {
                1 -> "Enabled"
                0 -> "Off"
                else -> "Unavailable"
            },
            detail = when (wifiOn) {
                1 -> "Optional: disable via Wi-Fi Panel if unused during charging."
                0 -> "Radio off — minimal standby draw."
                else -> "State not readable; manage via Wi-Fi Panel shortcut."
            },
            isOptimal = wifiOn == 0
        )

        val btOn = readGlobalFlag(context, "bluetooth_on")
        items += com.example.domain.model.TurboCheckItem(
            title = "Bluetooth Radio",
            statusLabel = when (btOn) {
                1 -> "Enabled"
                0 -> "Off"
                else -> "Unavailable"
            },
            detail = when (btOn) {
                1 -> "Optional: disable via Bluetooth settings if idle."
                0 -> "Radio off — minimal standby draw."
                else -> "State not readable; manage via Bluetooth shortcut."
            },
            isOptimal = btOn == 0
        )

        // 5. Available RAM / background memory pressure indicator (zero permission)
        val memInfo = android.app.ActivityManager.MemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val lowMem = runCatching {
            am?.getMemoryInfo(memInfo)
            memInfo.lowMemory
        }.getOrNull()
        val freeMb = (memInfo.availMem / (1024L * 1024L)).takeIf { it > 0L }
        items += com.example.domain.model.TurboCheckItem(
            title = "Memory / Background Load",
            statusLabel = freeMb?.let { "${it} MB free" } ?: "Unavailable",
            detail = if (lowMem == true) {
                "Low memory pressure detected — close heavy background apps in System Power Usage."
            } else {
                "Per-app power breakdown requires system Settings → Battery (Power Usage shortcut)."
            },
            isOptimal = lowMem == false
        )

        // 6. Thermal safety gate
        val tempC = snapshot.temperatureCelsius
        val tempOk = tempC == null || tempC < 38.0
        items += com.example.domain.model.TurboCheckItem(
            title = "Charging Temperature",
            statusLabel = tempC?.let { "%.1f °C".format(it) } ?: "N/A",
            detail = if (tempOk) "Within cool charging range." else "Warm/hot — remove thick case & pause heavy tasks so firmware avoids throttling.",
            isOptimal = tempOk
        )

        val optimalCount = items.count { it.isOptimal }
        val summary = if (appliedCount > 0) {
            "Applied $appliedCount permitted optimization(s). $optimalCount/${items.size} checks optimal."
        } else {
            "$optimalCount/${items.size} checks optimal. Use permitted shortcuts below for manual toggles."
        }

        return com.example.domain.model.TurboAuditResult(
            timestampMs = System.currentTimeMillis(),
            appliedActionsCount = appliedCount,
            items = items,
            summary = summary
        )
    }

    private fun readGlobalFlag(context: Context, key: String): Int {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, key, -1)
        }.getOrDefault(-1)
    }

    private fun safeLaunch(context: Context, primary: Intent, fallback: Intent? = null) {
        val started = runCatching {
            primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(primary)
            true
        }.getOrDefault(false)

        if (!started && fallback != null) {
            runCatching {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
            }
        }
    }
}
