package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices ORDER BY lastSeenAt DESC")
    fun observeAllDevices(): Flow<List<DeviceEntity>>

    @Query("SELECT * FROM devices WHERE address = :address LIMIT 1")
    suspend fun getDeviceByAddress(address: String): DeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: DeviceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevices(devices: List<DeviceEntity>)

    @Query("UPDATE devices SET alias = :alias, notes = :notes WHERE address = :address")
    suspend fun updateMetadata(address: String, alias: String?, notes: String)

    @Query("UPDATE devices SET isFavorite = :favorite WHERE address = :address")
    suspend fun setFavorite(address: String, favorite: Boolean)

    @Query("UPDATE devices SET lastKnownBatteryPct = :pct, lastKnownBatterySource = :source WHERE address = :address")
    suspend fun updateBattery(address: String, pct: Int?, source: String)

    @Query("UPDATE devices SET lastConnectedAt = :timestamp, lastSeenAt = :timestamp WHERE address = :address")
    suspend fun markConnected(address: String, timestamp: Long)

    @Query("DELETE FROM devices WHERE address = :address")
    suspend fun deleteByAddress(address: String)

    @Query("DELETE FROM devices")
    suspend fun clearAll()
}

@Dao
interface BatteryHistoryDao {
    @Query("SELECT * FROM battery_history ORDER BY timestamp DESC LIMIT 300")
    fun observeRecentAll(): Flow<List<BatteryHistoryEntity>>

    @Query("SELECT * FROM battery_history WHERE deviceAddress = :address ORDER BY timestamp ASC LIMIT 120")
    fun observeForDevice(address: String): Flow<List<BatteryHistoryEntity>>

    @Query("SELECT * FROM battery_history WHERE deviceAddress = :address ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestForDevice(address: String): BatteryHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BatteryHistoryEntity)

    @Query("DELETE FROM battery_history WHERE deviceAddress = :address")
    suspend fun deleteForDevice(address: String)

    @Query("DELETE FROM battery_history")
    suspend fun clearAll()
}

@Dao
interface CapabilityDao {
    @Query("SELECT * FROM capability_records ORDER BY verifiedAt DESC")
    fun observeAll(): Flow<List<CapabilityRecordEntity>>

    @Query("SELECT * FROM capability_records WHERE deviceAddress = :address LIMIT 1")
    suspend fun getByAddress(address: String): CapabilityRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: CapabilityRecordEntity)

    @Query("DELETE FROM capability_records WHERE deviceAddress = :address")
    suspend fun deleteByAddress(address: String)
}

@Dao
interface EqPresetDao {
    @Query("SELECT * FROM eq_presets ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<EqPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: EqPresetEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBuiltIns(presets: List<EqPresetEntity>)

    @Query("DELETE FROM eq_presets WHERE name = :name AND isBuiltIn = 0")
    suspend fun deleteCustomByName(name: String)
}
