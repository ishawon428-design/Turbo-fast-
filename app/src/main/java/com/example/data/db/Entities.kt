package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "charging_sessions")
data class ChargingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTimeMs: Long,
    val endTimeMs: Long? = null,
    val startPercent: Int,
    val endPercent: Int,
    val plugType: String,
    val maxPowerWatts: Double? = null,
    val avgPowerWatts: Double? = null,
    val powerSampleSum: Double = 0.0,
    val powerSampleCount: Int = 0,
    val avgTempCelsius: Double? = null,
    val maxTempCelsius: Double? = null,
    val tempSampleSum: Double = 0.0,
    val tempSampleCount: Int = 0,
    val peakCurrentMa: Double? = null,
    val avgCurrentMa: Double? = null,
    val currentSampleSum: Double = 0.0,
    val currentSampleCount: Int = 0,
    val avgVoltageMv: Int? = null,
    val minVoltageMv: Int? = null,
    val maxVoltageMv: Int? = null,
    val voltageSampleSum: Long = 0L,
    val voltageSampleCount: Int = 0,
    val modeName: String = "Normal Mode",
    val isComplete: Boolean = false
)

@Entity(tableName = "battery_samples")
data class BatterySampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long? = null,
    val timestampMs: Long,
    val percent: Int,
    val voltageMv: Int? = null,
    val currentMa: Double? = null,
    val powerWatts: Double? = null,
    val tempCelsius: Double? = null,
    val isCharging: Boolean = false,
    val plugType: String = "Battery",
    val chargeStatus: String = "Unknown"
)
