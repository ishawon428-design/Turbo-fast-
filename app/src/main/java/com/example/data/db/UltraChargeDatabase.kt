package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ChargingSessionEntity::class, BatterySampleEntity::class],
    version = 2,
    exportSchema = false
)
abstract class UltraChargeDatabase : RoomDatabase() {
    abstract fun batteryDao(): BatteryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN avgCurrentMa REAL")
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN currentSampleSum REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN currentSampleCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN avgVoltageMv INTEGER")
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN minVoltageMv INTEGER")
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN maxVoltageMv INTEGER")
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN voltageSampleSum INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE charging_sessions ADD COLUMN voltageSampleCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: UltraChargeDatabase? = null

        fun getInstance(context: Context): UltraChargeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UltraChargeDatabase::class.java,
                    "ultra_charge_pro.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
