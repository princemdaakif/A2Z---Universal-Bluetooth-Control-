package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DeviceEntity::class,
        BatteryHistoryEntity::class,
        CapabilityRecordEntity::class,
        EqPresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ErdControlDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun batteryHistoryDao(): BatteryHistoryDao
    abstract fun capabilityDao(): CapabilityDao
    abstract fun eqPresetDao(): EqPresetDao

    companion object {
        @Volatile
        private var INSTANCE: ErdControlDatabase? = null

        fun getInstance(context: Context): ErdControlDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ErdControlDatabase::class.java,
                    "erd_control_offline.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
