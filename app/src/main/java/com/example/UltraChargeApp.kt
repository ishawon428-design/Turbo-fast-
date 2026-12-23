package com.example

import android.app.Application
import com.example.data.db.BatteryHistoryRepository
import com.example.data.db.UltraChargeDatabase
import com.example.data.prefs.ChargePreferencesRepository
import com.example.monitor.BatteryMonitorRepository
import com.example.notification.NotificationHelper

class UltraChargeApp : Application() {

    lateinit var database: UltraChargeDatabase
        private set

    lateinit var historyRepository: BatteryHistoryRepository
        private set

    lateinit var preferencesRepository: ChargePreferencesRepository
        private set

    lateinit var batteryMonitorRepository: BatteryMonitorRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        database = UltraChargeDatabase.getInstance(this)
        historyRepository = BatteryHistoryRepository(database.batteryDao())
        preferencesRepository = ChargePreferencesRepository(this)
        batteryMonitorRepository = BatteryMonitorRepository(this)
    }
}
