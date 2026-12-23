package com.example.data.db

import com.example.domain.model.BatterySnapshot
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs

class BatteryHistoryRepository(private val dao: BatteryDao) {

    val sessions: Flow<List<ChargingSessionEntity>> = dao.observeSessions()
    val recentSamples: Flow<List<BatterySampleEntity>> = dao.observeRecentSamples()

    fun observeSamplesSince(sinceMs: Long): Flow<List<BatterySampleEntity>> =
        dao.observeSamplesSince(sinceMs)

    @Volatile
    private var lastPruneMs: Long = 0L

    suspend fun recordSample(snapshot: BatterySnapshot, sessionId: Long? = null) {
        val pct = snapshot.percentage ?: return
        dao.insertSample(
            BatterySampleEntity(
                sessionId = sessionId,
                timestampMs = snapshot.timestampMs,
                percent = pct,
                voltageMv = snapshot.voltageMv,
                currentMa = snapshot.currentNowMa,
                powerWatts = snapshot.powerWatts,
                tempCelsius = snapshot.temperatureCelsius,
                isCharging = snapshot.isCharging,
                plugType = snapshot.plugType,
                chargeStatus = snapshot.statusLabel
            )
        )
        // Throttle retention pruning to every 6 hours to reduce SQLite flash writes
        val now = System.currentTimeMillis()
        if (now - lastPruneMs >= 6L * 60L * 60L * 1000L) {
            lastPruneMs = now
            val thirtyDaysAgo = now - (30L * 24L * 60L * 60L * 1000L)
            dao.pruneSamplesOlderThan(thirtyDaysAgo)
        }
    }

    suspend fun startOrUpdateSession(
        snapshot: BatterySnapshot,
        modeName: String
    ): Long? {
        val pct = snapshot.percentage ?: return null
        val existing = dao.getActiveSession()
        val absCurrent = snapshot.currentNowMa?.let(::abs)
        val voltageMv = snapshot.voltageMv

        return if (existing == null) {
            val newSession = ChargingSessionEntity(
                startTimeMs = snapshot.timestampMs,
                startPercent = pct,
                endPercent = pct,
                plugType = snapshot.plugType,
                maxPowerWatts = snapshot.powerWatts,
                avgPowerWatts = snapshot.powerWatts,
                powerSampleSum = snapshot.powerWatts ?: 0.0,
                powerSampleCount = if (snapshot.powerWatts != null) 1 else 0,
                avgTempCelsius = snapshot.temperatureCelsius,
                maxTempCelsius = snapshot.temperatureCelsius,
                tempSampleSum = snapshot.temperatureCelsius ?: 0.0,
                tempSampleCount = if (snapshot.temperatureCelsius != null) 1 else 0,
                peakCurrentMa = absCurrent,
                avgCurrentMa = absCurrent,
                currentSampleSum = absCurrent ?: 0.0,
                currentSampleCount = if (absCurrent != null) 1 else 0,
                avgVoltageMv = voltageMv,
                minVoltageMv = voltageMv,
                maxVoltageMv = voltageMv,
                voltageSampleSum = voltageMv?.toLong() ?: 0L,
                voltageSampleCount = if (voltageMv != null) 1 else 0,
                modeName = modeName,
                isComplete = false
            )
            dao.insertSession(newSession)
        } else {
            val nextPowerSum = existing.powerSampleSum + (snapshot.powerWatts ?: 0.0)
            val nextPowerCount = existing.powerSampleCount + if (snapshot.powerWatts != null) 1 else 0
            val nextTempSum = existing.tempSampleSum + (snapshot.temperatureCelsius ?: 0.0)
            val nextTempCount = existing.tempSampleCount + if (snapshot.temperatureCelsius != null) 1 else 0
            val nextCurrSum = existing.currentSampleSum + (absCurrent ?: 0.0)
            val nextCurrCount = existing.currentSampleCount + if (absCurrent != null) 1 else 0
            val nextVoltSum = existing.voltageSampleSum + (voltageMv?.toLong() ?: 0L)
            val nextVoltCount = existing.voltageSampleCount + if (voltageMv != null) 1 else 0

            val updated = existing.copy(
                endPercent = pct,
                plugType = if (snapshot.plugType != "Battery") snapshot.plugType else existing.plugType,
                maxPowerWatts = maxNullable(existing.maxPowerWatts, snapshot.powerWatts),
                avgPowerWatts = if (nextPowerCount > 0) nextPowerSum / nextPowerCount else null,
                powerSampleSum = nextPowerSum,
                powerSampleCount = nextPowerCount,
                maxTempCelsius = maxNullable(existing.maxTempCelsius, snapshot.temperatureCelsius),
                avgTempCelsius = if (nextTempCount > 0) nextTempSum / nextTempCount else null,
                tempSampleSum = nextTempSum,
                tempSampleCount = nextTempCount,
                peakCurrentMa = maxNullable(existing.peakCurrentMa, absCurrent),
                avgCurrentMa = if (nextCurrCount > 0) nextCurrSum / nextCurrCount else null,
                currentSampleSum = nextCurrSum,
                currentSampleCount = nextCurrCount,
                avgVoltageMv = if (nextVoltCount > 0) (nextVoltSum / nextVoltCount).toInt() else null,
                minVoltageMv = minNullableInt(existing.minVoltageMv, voltageMv),
                maxVoltageMv = maxNullableInt(existing.maxVoltageMv, voltageMv),
                voltageSampleSum = nextVoltSum,
                voltageSampleCount = nextVoltCount,
                modeName = modeName
            )
            dao.updateSession(updated)
            existing.id
        }
    }

    suspend fun closeActiveSessionIfAny(snapshot: BatterySnapshot) {
        val existing = dao.getActiveSession() ?: return
        val endPct = snapshot.percentage ?: existing.endPercent
        dao.updateSession(
            existing.copy(
                endTimeMs = snapshot.timestampMs,
                endPercent = endPct,
                isComplete = true
            )
        )
    }

    suspend fun deleteSession(id: Long) = dao.deleteSessionById(id)

    suspend fun clearHistory() {
        dao.clearAllSessions()
        dao.clearAllSamples()
    }

    private fun maxNullable(a: Double?, b: Double?): Double? = when {
        a == null -> b
        b == null -> a
        else -> maxOf(a, b)
    }

    private fun minNullableInt(a: Int?, b: Int?): Int? = when {
        a == null -> b
        b == null -> a
        else -> minOf(a, b)
    }

    private fun maxNullableInt(a: Int?, b: Int?): Int? = when {
        a == null -> b
        b == null -> a
        else -> maxOf(a, b)
    }
}
