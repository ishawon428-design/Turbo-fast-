package com.example.monitor

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.example.domain.model.BatterySnapshot
import com.example.domain.model.HardwareProfile
import java.io.File

/**
 * Automatically detects non-sensitive device, CPU, GPU (GLES), RAM, kernel, EMUI,
 * and battery API capability info. Never reads serial numbers, IMEI, Android ID, or MACs.
 */
object HardwareDetector {

    fun detect(context: Context, snapshot: BatterySnapshot): HardwareProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

        val (totalRamMb, availRamMb, lowMem) = readRamInfo(am)
        val glesVersion = runCatching {
            am?.deviceConfigurationInfo?.glEsVersion?.takeIf { it.isNotBlank() }
        }.getOrNull()

        val cpuHardware = readCpuHardwareSafely()
        val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
        val cores = runCatching { Runtime.getRuntime().availableProcessors() }.getOrDefault(0)

        val availableApis = buildList {
            if (snapshot.percentage != null) add("EXTRA_LEVEL/SCALE")
            if (snapshot.isCapacityPropertySupported) add("BATTERY_PROPERTY_CAPACITY")
            if (snapshot.voltageMv != null) add("EXTRA_VOLTAGE")
            if (snapshot.temperatureCelsius != null) add("EXTRA_TEMPERATURE")
            if (snapshot.statusCode != -1) add("EXTRA_STATUS/PLUGGED")
            if (snapshot.technology != null) add("EXTRA_TECHNOLOGY")
            if (snapshot.isCurrentNowSupported) add("CURRENT_NOW")
            if (snapshot.isCurrentAvgSupported) add("CURRENT_AVERAGE")
            if (snapshot.isChargeCounterSupported) add("CHARGE_COUNTER")
            if (snapshot.isEnergyCounterSupported) add("ENERGY_COUNTER")
        }

        val chargingInterfaceSummary = buildString {
            append("Source: ${snapshot.plugType}")
            if (snapshot.isHuaweiP30Pro) {
                append(" • Hardware supports USB-C & wireless (40W SuperCharge requires OEM charger; protocol handshake not exposed)")
            } else {
                append(" • Supported charging speeds & cables are firmware-managed")
            }
        }

        return HardwareProfile(
            deviceManufacturer = snapshot.deviceManufacturer.ifBlank { Build.MANUFACTURER.orEmpty() },
            deviceModel = snapshot.deviceModel.ifBlank { Build.MODEL.orEmpty() },
            deviceCodeName = snapshot.deviceCodeName.ifBlank { Build.DEVICE.orEmpty() },
            product = snapshot.deviceProduct.ifBlank { Build.PRODUCT.orEmpty() },
            board = snapshot.deviceBoard.ifBlank { Build.BOARD.orEmpty() },
            androidVersion = snapshot.androidVersion.ifBlank { Build.VERSION.RELEASE.orEmpty() },
            sdkInt = if (snapshot.sdkInt > 0) snapshot.sdkInt else Build.VERSION.SDK_INT,
            securityPatch = snapshot.securityPatch,
            emuiVersion = snapshot.emuiVersion,
            kernelVersion = snapshot.kernelVersion,
            cpuHardware = cpuHardware,
            cpuAbis = abis,
            cpuCoreCount = cores,
            gpuOpenGlVersion = glesVersion,
            gpuRendererNote = if (glesVersion != null) {
                "OpenGL ES $glesVersion (vendor renderer string requires active GL surface)"
            } else {
                "Not accessible"
            },
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            isLowMemory = lowMem,
            batteryTechnology = snapshot.technology,
            batteryHealthLabel = snapshot.healthLabel,
            chargingInterfaceSummary = chargingInterfaceSummary,
            availableBatteryApis = availableApis,
            isHuaweiP30Pro = snapshot.isHuaweiP30Pro
        )
    }

    private fun readRamInfo(am: ActivityManager?): Triple<Long?, Long?, Boolean?> {
        if (am == null) return Triple(null, null, null)
        return runCatching {
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val total = (info.totalMem / (1024L * 1024L)).takeIf { it > 0L }
            val avail = (info.availMem / (1024L * 1024L)).takeIf { it >= 0L }
            Triple(total, avail, info.lowMemory)
        }.getOrElse { Triple(null, null, null) }
    }

    /**
     * Extracts ONLY non-sensitive SoC / Hardware name lines from /proc/cpuinfo.
     * Strictly skips any Serial, Revision, or unique identifier lines.
     */
    private fun readCpuHardwareSafely(): String? {
        val fromProc = runCatching {
            val file = File("/proc/cpuinfo")
            if (!file.canRead()) return@runCatching null
            file.bufferedReader().useLines { lines ->
                lines.firstOrNull { line ->
                    val lower = line.lowercase()
                    lower.startsWith("hardware") || lower.startsWith("model name")
                }?.substringAfter(":")?.trim()?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()

        return fromProc ?: Build.HARDWARE?.takeIf { it.isNotBlank() && it != "unknown" }
    }
}
