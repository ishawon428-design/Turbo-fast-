package com.example.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.BatterySnapshot
import com.example.service.BatteryMonitorService

object NotificationHelper {

    const val CHANNEL_LIVE_MONITOR = "ultra_charge_live_monitor"
    const val CHANNEL_CHARGE_ALARM = "ultra_charge_full_alarm"
    const val CHANNEL_THERMAL_ALERT = "ultra_charge_thermal_alert"

    const val ID_LIVE_MONITOR = 1001
    const val ID_FULL_ALARM = 1002
    const val ID_THERMAL_ALERT = 1003
    const val ID_CARE_REMINDER = 1004

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val liveChannel = NotificationChannel(
            CHANNEL_LIVE_MONITOR,
            "Live Charging Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent low-priority battery telemetry notification while monitoring is enabled."
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_CHARGE_ALARM,
            "Full Charge & Target Alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when battery reaches your selected charge target percentage."
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 350L, 180L, 350L)
        }

        val thermalChannel = NotificationChannel(
            CHANNEL_THERMAL_ALERT,
            "Battery Thermal Warning",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority warnings when battery temperature exceeds your threshold."
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 500L, 150L, 500L, 150L, 500L)
        }

        manager.createNotificationChannels(listOf(liveChannel, alarmChannel, thermalChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildLiveNotification(
        context: Context,
        snapshot: BatterySnapshot,
        modeName: String
    ): Notification {
        ensureChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, BatteryMonitorService::class.java).apply {
                action = BatteryMonitorService.ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pctText = snapshot.percentage?.let { "$it%" } ?: "N/A"
        val powerText = snapshot.powerWatts?.let { "%.1f W".format(it) } ?: "N/A"
        val tempText = snapshot.temperatureCelsius?.let { "%.1f°C".format(it) } ?: "N/A"
        val voltText = snapshot.voltageMv?.let { "${it} mV" } ?: "N/A"

        val title = "$pctText • ${snapshot.statusLabel} (${snapshot.plugType})"
        val body = "Power: $powerText  •  Temp: $tempText  •  $voltText"

        return NotificationCompat.Builder(context, CHANNEL_LIVE_MONITOR)
            .setSmallIcon(R.drawable.ic_notif_bolt)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText(modeName)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setShowWhen(false)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    fun postFullChargeAlarm(
        context: Context,
        percentage: Int,
        targetPercent: Int,
        soundEnabled: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val title = if (targetPercent >= 100) {
            "Battery Fully Charged ($percentage%)"
        } else {
            "Charge Target Reached ($percentage%)"
        }
        val text = "Target limit $targetPercent% reached. Unplug manually to reduce prolonged high-voltage stress."
        val notification = NotificationCompat.Builder(context, CHANNEL_CHARGE_ALARM)
            .setSmallIcon(R.drawable.ic_notif_bolt)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(if (soundEnabled) NotificationCompat.DEFAULT_ALL else NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(mainPendingIntent(context))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(ID_FULL_ALARM, notification)
        }
    }

    fun postThermalAlert(
        context: Context,
        tempC: Double,
        thresholdC: Float,
        soundEnabled: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val text = "Battery temperature is %.1f°C (limit %.0f°C). Pause heavy apps, lower brightness, or remove case while cooling.".format(tempC, thresholdC)
        val notification = NotificationCompat.Builder(context, CHANNEL_THERMAL_ALERT)
            .setSmallIcon(R.drawable.ic_notif_bolt)
            .setContentTitle("Cooling Alert: %.1f°C".format(tempC))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(if (soundEnabled) NotificationCompat.DEFAULT_ALL else NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(mainPendingIntent(context))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(ID_THERMAL_ALERT, notification)
        }
    }

    fun postCareReminder(
        context: Context,
        title: String,
        message: String,
        soundEnabled: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_CHARGE_ALARM)
            .setSmallIcon(R.drawable.ic_notif_bolt)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setDefaults(if (soundEnabled) NotificationCompat.DEFAULT_ALL else NotificationCompat.DEFAULT_VIBRATE)
            .setContentIntent(mainPendingIntent(context))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(ID_CARE_REMINDER, notification)
        }
    }

    private fun mainPendingIntent(context: Context): PendingIntent {
        return PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
