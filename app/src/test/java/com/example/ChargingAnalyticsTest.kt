package com.example

import com.example.analytics.ChargingAnalyticsEngine
import com.example.analytics.Phase4Engines
import com.example.data.db.BatterySampleEntity
import com.example.data.db.ChargingSessionEntity
import com.example.domain.model.BatterySnapshot
import com.example.domain.model.CompatibilityLevel
import com.example.domain.model.DiagnosticStatus
import com.example.domain.model.SafetySeverity
import com.example.domain.model.ThermalState
import com.example.domain.model.TrendDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargingAnalyticsTest {

    @Test
    fun normalizeCurrentToMa_handlesMicroAmpsAndMilliAmpsAndMissing() {
        val (microMa, microNote) = ChargingAnalyticsEngine.normalizeCurrentToMa(2_450_000L)
        assertEquals(2450.0, microMa!!, 0.01)
        assertTrue(microNote.contains("µA"))

        val (directMa, directNote) = ChargingAnalyticsEngine.normalizeCurrentToMa(1_800L)
        assertEquals(1800.0, directMa!!, 0.01)
        assertTrue(directNote.contains("mA"))

        val (zeroMa, _) = ChargingAnalyticsEngine.normalizeCurrentToMa(0L)
        assertNull(zeroMa)

        val (nullMa, _) = ChargingAnalyticsEngine.normalizeCurrentToMa(null)
        assertNull(nullMa)
    }

    @Test
    fun calculateBatterySidePowerWatts_usesVoltageTimesCurrent() {
        // 4.2 V * 2.0 A = 8.4 W
        val watts = ChargingAnalyticsEngine.calculateBatterySidePowerWatts(voltageMv = 4_200, currentMa = 2_000.0)
        assertNotNull(watts)
        assertEquals(8.4, watts!!, 0.001)

        // Missing or invalid readings return null (never fabricated)
        assertNull(ChargingAnalyticsEngine.calculateBatterySidePowerWatts(null, 1_500.0))
        assertNull(ChargingAnalyticsEngine.calculateBatterySidePowerWatts(4_000, null))
        assertNull(ChargingAnalyticsEngine.calculateBatterySidePowerWatts(0, 1_500.0))
        assertNull(ChargingAnalyticsEngine.calculateBatterySidePowerWatts(4_000, 0.2))
    }

    @Test
    fun buildDiagnosticsReport_classifiesAvailableEstimatedRestrictedUnsupported() {
        val snapshot = BatterySnapshot(
            percentage = 65,
            levelRaw = 65,
            scaleRaw = 100,
            isCharging = true,
            isPlugged = true,
            statusCode = 2,
            statusLabel = "Charging",
            plugType = "AC",
            voltageMv = 4_180,
            currentNowMa = 2_100.0,
            currentRawValue = 2_100_000L,
            powerWatts = 8.778,
            temperatureCelsius = 33.2,
            thermalState = ThermalState.OPTIMAL,
            healthCode = 2,
            healthLabel = "Good",
            technology = "Li-poly",
            capacityPropertyPct = 65,
            isCurrentNowSupported = true,
            isCapacityPropertySupported = true,
            isCurrentAvgSupported = false,
            isChargeCounterSupported = false,
            isEnergyCounterSupported = false,
            deviceManufacturer = "HUAWEI",
            deviceModel = "VOG-L29",
            androidVersion = "10",
            sdkInt = 29,
            kernelVersion = "4.14.116",
            isHuaweiP30Pro = true
        )
        val health = ChargingAnalyticsEngine.estimateHealth(snapshot, emptyList(), emptyList())
        val report = ChargingAnalyticsEngine.buildDiagnosticsReport(snapshot, health)

        assertTrue(report.availableCount > 0)
        assertTrue(report.estimatedCount > 0)
        assertTrue(report.restrictedCount > 0)
        assertTrue(report.unsupportedCount > 0)

        val currentAvgItem = report.items.first { it.name.contains("CURRENT_AVERAGE") }
        assertEquals(DiagnosticStatus.UNSUPPORTED, currentAvgItem.status)

        val powerItem = report.items.first { it.name.contains("Battery-Side Estimated Power") }
        assertEquals(DiagnosticStatus.ESTIMATED, powerItem.status)

        val chargerPowerItem = report.items.first { it.name.contains("Actual Charger Input Power") }
        assertEquals(DiagnosticStatus.RESTRICTED, chargerPowerItem.status)

        val text = report.toPlainTextReport()
        assertTrue(text.contains("VOG-L29"))
        assertTrue(text.contains("Excluded by design"))
    }

    @Test
    fun analyzeDualCell_detectsSingleVsSeriesVoltageSignature() {
        val single = ChargingAnalyticsEngine.analyzeDualCell(BatterySnapshot(voltageMv = 4_120))
        assertFalse(single.isDualCellVoltageDetected)

        val dual = ChargingAnalyticsEngine.analyzeDualCell(BatterySnapshot(voltageMv = 8_240))
        assertTrue(dual.isDualCellVoltageDetected)
    }

    @Test
    fun computeTrend_detectsRisingFallingStableAndInsufficient() {
        val few = listOf(1000L to 10.0, 2000L to 12.0)
        assertEquals(
            TrendDirection.INSUFFICIENT_DATA,
            ChargingAnalyticsEngine.computeTrend("Temp", few, "°C", 0.5).direction
        )

        val rising = listOf(1L to 30.0, 2L to 31.0, 3L to 34.0, 4L to 36.0)
        assertEquals(
            TrendDirection.RISING,
            ChargingAnalyticsEngine.computeTrend("Temp", rising, "°C", 0.5).direction
        )

        val falling = listOf(1L to 2400.0, 2L to 2300.0, 3L to 1700.0, 4L to 1500.0)
        assertEquals(
            TrendDirection.FALLING,
            ChargingAnalyticsEngine.computeTrend("Current", falling, "mA", 80.0).direction
        )

        val stable = listOf(1L to 4100.0, 2L to 4105.0, 3L to 4108.0, 4L to 4110.0)
        assertEquals(
            TrendDirection.STABLE,
            ChargingAnalyticsEngine.computeTrend("Voltage", stable, "mV", 25.0).direction
        )
    }

    @Test
    fun smartInsights_comparesSessionsAndBuildsDailyWeeklyReports() {
        val now = 10_000_000_000L
        val oneDay = 24L * 60L * 60L * 1000L
        val sessions = listOf(
            ChargingSessionEntity(
                id = 1,
                startTimeMs = now - 3 * 60_000L * 60L,
                endTimeMs = now - 2 * 60_000L * 60L,
                startPercent = 20,
                endPercent = 80,
                plugType = "AC",
                avgPowerWatts = 14.0,
                maxPowerWatts = 18.0,
                avgTempCelsius = 34.0,
                avgCurrentMa = 3200.0,
                isComplete = true
            ),
            ChargingSessionEntity(
                id = 2,
                startTimeMs = now - 3 * oneDay,
                endTimeMs = now - 3 * oneDay + 45 * 60_000L,
                startPercent = 30,
                endPercent = 70,
                plugType = "AC",
                avgPowerWatts = 10.0,
                maxPowerWatts = 12.0,
                avgTempCelsius = 36.0,
                avgCurrentMa = 2400.0,
                isComplete = true
            )
        )
        val samples = listOf(
            BatterySampleEntity(id = 1, timestampMs = now - 10 * 60_000L, percent = 50, voltageMv = 4000, currentMa = 2000.0, powerWatts = 8.0, tempCelsius = 32.0, isCharging = true),
            BatterySampleEntity(id = 2, timestampMs = now - 5 * 60_000L, percent = 55, voltageMv = 4050, currentMa = 2100.0, powerWatts = 8.5, tempCelsius = 34.0, isCharging = true),
            BatterySampleEntity(id = 3, timestampMs = now - 3 * oneDay, percent = 40, voltageMv = 3900, currentMa = 1800.0, powerWatts = 7.0, tempCelsius = 35.0, isCharging = true)
        )

        val insights = ChargingAnalyticsEngine.computeSmartInsights(
            snapshot = BatterySnapshot(percentage = 55, isCharging = true, powerWatts = 8.5, temperatureCelsius = 34.0, thermalState = ThermalState.OPTIMAL),
            samples = samples,
            sessions = sessions,
            nowMs = now
        )

        val cmp = insights.sessionComparison
        assertNotNull(cmp)
        assertEquals(4.0, cmp!!.avgPowerDeltaW!!, 0.01)
        assertEquals(-2.0, cmp.avgTempDeltaC!!, 0.01)
        assertEquals(1, insights.dailyReport.sessionCount)
        assertEquals(2, insights.weeklyReport.sessionCount)
        assertEquals(60, insights.dailyReport.totalChargedPct)
        assertEquals(100, insights.weeklyReport.totalChargedPct)
        assertTrue(insights.thermalIntelligence.isSafeForFastCharging)
        assertEquals(4.0, insights.thermalIntelligence.ratePer10MinC!!, 0.05)
    }

    @Test
    fun phase4Diagnostics_analyzesCurrentStabilitySanityAndSessionConsistency() {
        val now = 20_000_000_000L
        val stableSamples = listOf(
            BatterySampleEntity(id = 1, timestampMs = now - 4 * 60_000L, percent = 40, voltageMv = 4000, currentMa = 2000.0, powerWatts = 8.0, tempCelsius = 32.0, isCharging = true),
            BatterySampleEntity(id = 2, timestampMs = now - 3 * 60_000L, percent = 42, voltageMv = 4010, currentMa = 2040.0, powerWatts = 8.2, tempCelsius = 32.2, isCharging = true),
            BatterySampleEntity(id = 3, timestampMs = now - 2 * 60_000L, percent = 44, voltageMv = 4020, currentMa = 1980.0, powerWatts = 8.0, tempCelsius = 32.4, isCharging = true),
            BatterySampleEntity(id = 4, timestampMs = now - 1 * 60_000L, percent = 46, voltageMv = 4030, currentMa = 2020.0, powerWatts = 8.1, tempCelsius = 32.6, isCharging = true)
        )
        val sessions = listOf(
            ChargingSessionEntity(id = 1, startTimeMs = now - 200_000_000L, endTimeMs = now - 190_000_000L, startPercent = 20, endPercent = 70, plugType = "AC", avgPowerWatts = 12.0, isComplete = true),
            ChargingSessionEntity(id = 2, startTimeMs = now - 100_000_000L, endTimeMs = now - 90_000_000L, startPercent = 25, endPercent = 75, plugType = "AC", avgPowerWatts = 13.0, isComplete = true)
        )
        val abnormalSnap = BatterySnapshot(
            percentage = 46,
            isPlugged = true,
            isCharging = false,
            statusLabel = "Not Charging",
            plugType = "AC",
            voltageMv = 4030,
            currentNowMa = 0.0,
            temperatureCelsius = 32.6,
            thermalState = ThermalState.OPTIMAL
        )
        val insights = ChargingAnalyticsEngine.computeSmartInsights(abnormalSnap, stableSamples, sessions, now)
        val diag = Phase4Engines.analyzeChargingDiagnostics(abnormalSnap, stableSamples, sessions, insights)

        assertTrue(diag.currentStabilityLabel.contains("Stable"))
        assertNotNull(diag.currentCoeffOfVariationPct)
        assertTrue(diag.currentCoeffOfVariationPct!! < 5.0)
        assertTrue(diag.chargingSourceSanity.contains("Warning"))
        assertTrue(diag.sessionConsistencyLabel.contains("Consistent"))

        val fluctuatingSamples = listOf(
            BatterySampleEntity(id = 1, timestampMs = now - 4 * 60_000L, percent = 40, voltageMv = 4000, currentMa = 500.0, powerWatts = 2.0, tempCelsius = 32.0, isCharging = true),
            BatterySampleEntity(id = 2, timestampMs = now - 3 * 60_000L, percent = 42, voltageMv = 4020, currentMa = 2600.0, powerWatts = 10.4, tempCelsius = 33.0, isCharging = true),
            BatterySampleEntity(id = 3, timestampMs = now - 2 * 60_000L, percent = 44, voltageMv = 4040, currentMa = 800.0, powerWatts = 3.2, tempCelsius = 33.5, isCharging = true),
            BatterySampleEntity(id = 4, timestampMs = now - 1 * 60_000L, percent = 46, voltageMv = 4060, currentMa = 2900.0, powerWatts = 11.7, tempCelsius = 34.0, isCharging = true)
        )
        val diagFluct = Phase4Engines.analyzeChargingDiagnostics(abnormalSnap, fluctuatingSamples, sessions, insights)
        assertTrue(diagFluct.currentStabilityLabel.contains("Fluctuating"))
    }

    @Test
    fun phase4Safety_detectsOverheatHighVoltageAndInterruptions() {
        val now = 30_000_000_000L
        val hotHighVoltSnap = BatterySnapshot(
            percentage = 50,
            isPlugged = true,
            isCharging = false,
            statusLabel = "Not Charging",
            plugType = "USB",
            voltageMv = 4_700,
            temperatureCelsius = 46.5,
            thermalState = ThermalState.CRITICAL,
            healthLabel = "Good"
        )
        val interruptedSessions = listOf(
            ChargingSessionEntity(id = 1, startTimeMs = now - 600_000L, endTimeMs = now - 480_000L, startPercent = 48, endPercent = 49, plugType = "USB", isComplete = true),
            ChargingSessionEntity(id = 2, startTimeMs = now - 300_000L, endTimeMs = now - 180_000L, startPercent = 49, endPercent = 50, plugType = "USB", isComplete = true)
        )
        val insights = ChargingAnalyticsEngine.computeSmartInsights(hotHighVoltSnap, emptyList(), interruptedSessions, now)
        val report = Phase4Engines.evaluateBatterySafety(hotHighVoltSnap, interruptedSessions, emptyList(), 42f, insights)

        assertEquals(SafetySeverity.ALERT, report.overallSeverity)
        assertEquals(2, report.interruptedSessionCount)
        assertTrue(report.findings.any { it.title.contains("Critical Overheat") })
        assertTrue(report.findings.any { it.title.contains("High Pack Voltage") })
        assertTrue(report.findings.any { it.title.contains("Charging Interruptions") })
    }

    @Test
    fun phase4Compatibility_producesAllFiveClassificationTiers() {
        val snapshot = BatterySnapshot(
            percentage = 72,
            voltageMv = 4_120,
            temperatureCelsius = 31.5,
            isCurrentNowSupported = true,
            isCurrentAvgSupported = false,
            isChargeCounterSupported = false,
            isEnergyCounterSupported = false,
            powerWatts = 8.2,
            designCapacityMah = null,
            kernelVersion = "4.14.116",
            currentUnitNote = "scaled from µA"
        )
        val entries = Phase4Engines.evaluateFeatureCompatibility(
            snapshot = snapshot,
            canWriteSettings = false,
            hasNotificationPermission = true
        )
        val levels = entries.map { it.level }.toSet()

        assertTrue(levels.contains(CompatibilityLevel.FULLY_SUPPORTED))
        assertTrue(levels.contains(CompatibilityLevel.PARTIALLY_SUPPORTED))
        assertTrue(levels.contains(CompatibilityLevel.HARDWARE_DEPENDENT))
        assertTrue(levels.contains(CompatibilityLevel.ANDROID_RESTRICTED))
        assertTrue(levels.contains(CompatibilityLevel.NOT_AVAILABLE))
    }
}
