package com.example.data.prefs

import android.content.Context
import com.example.domain.model.ChargingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserChargeSettings(
    val activeMode: ChargingMode = ChargingMode.NORMAL,
    val fullChargeAlarmEnabled: Boolean = true,
    val targetChargePercent: Int = 100,
    val thermalAlertEnabled: Boolean = true,
    val thermalAlertThresholdC: Float = 42f,
    val liveNotificationEnabled: Boolean = true,
    val serviceEnabled: Boolean = false,
    val batteryCareReminderEnabled: Boolean = true,
    val customNotificationSound: Boolean = true,
    val chargingAnimationEnabled: Boolean = true
)

class ChargePreferencesRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("ultra_charge_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<UserChargeSettings> = _settings.asStateFlow()

    private fun load(): UserChargeSettings {
        return UserChargeSettings(
            activeMode = ChargingMode.fromId(prefs.getString(KEY_MODE, ChargingMode.NORMAL.id)),
            fullChargeAlarmEnabled = prefs.getBoolean(KEY_FULL_ALARM, true),
            targetChargePercent = prefs.getInt(KEY_TARGET_PCT, 100).coerceIn(50, 100),
            thermalAlertEnabled = prefs.getBoolean(KEY_THERMAL_ALERT, true),
            thermalAlertThresholdC = prefs.getFloat(KEY_THERMAL_C, 42f).coerceIn(35f, 50f),
            liveNotificationEnabled = prefs.getBoolean(KEY_LIVE_NOTIF, true),
            serviceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, false),
            batteryCareReminderEnabled = prefs.getBoolean(KEY_CARE_REMINDER, true),
            customNotificationSound = prefs.getBoolean(KEY_SOUND, true),
            chargingAnimationEnabled = prefs.getBoolean(KEY_ANIMATION, true)
        )
    }

    fun selectMode(mode: ChargingMode) {
        val current = _settings.value
        val updated = current.copy(
            activeMode = mode,
            thermalAlertThresholdC = mode.defaultTempAlertC,
            targetChargePercent = mode.defaultTargetPercent
        )
        persist(updated)
    }

    fun update(transform: (UserChargeSettings) -> UserChargeSettings) {
        persist(transform(_settings.value))
    }

    private fun persist(s: UserChargeSettings) {
        prefs.edit()
            .putString(KEY_MODE, s.activeMode.id)
            .putBoolean(KEY_FULL_ALARM, s.fullChargeAlarmEnabled)
            .putInt(KEY_TARGET_PCT, s.targetChargePercent)
            .putBoolean(KEY_THERMAL_ALERT, s.thermalAlertEnabled)
            .putFloat(KEY_THERMAL_C, s.thermalAlertThresholdC)
            .putBoolean(KEY_LIVE_NOTIF, s.liveNotificationEnabled)
            .putBoolean(KEY_SERVICE_ENABLED, s.serviceEnabled)
            .putBoolean(KEY_CARE_REMINDER, s.batteryCareReminderEnabled)
            .putBoolean(KEY_SOUND, s.customNotificationSound)
            .putBoolean(KEY_ANIMATION, s.chargingAnimationEnabled)
            .apply()
        _settings.value = s
    }

    private companion object {
        const val KEY_MODE = "active_mode"
        const val KEY_FULL_ALARM = "full_alarm_enabled"
        const val KEY_TARGET_PCT = "target_charge_pct"
        const val KEY_THERMAL_ALERT = "thermal_alert_enabled"
        const val KEY_THERMAL_C = "thermal_alert_threshold_c"
        const val KEY_LIVE_NOTIF = "live_notif_enabled"
        const val KEY_SERVICE_ENABLED = "service_enabled"
        const val KEY_CARE_REMINDER = "care_reminder_enabled"
        const val KEY_SOUND = "custom_notif_sound"
        const val KEY_ANIMATION = "charging_animation_enabled"
    }
}
