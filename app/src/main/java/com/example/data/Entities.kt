package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey val address: String,
    val name: String,
    val alias: String? = null,
    val brand: String,
    val categoryName: String,
    val transportTypeName: String,
    val audioProfilesCsv: String,
    val advertisedUuidsCsv: String,
    val manufacturerIdsCsv: String,
    val majorDeviceClass: Int,
    val deviceClass: Int,
    val isPaired: Boolean,
    val lastConnectedAt: Long? = null,
    val lastSeenAt: Long = System.currentTimeMillis(),
    val lastKnownBatteryPct: Int? = null,
    val lastKnownBatterySource: String = "UNAVAILABLE",
    val lastKnownRssi: Int? = null,
    val isFavorite: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "battery_history")
data class BatteryHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceAddress: String,
    val deviceName: String,
    val timestamp: Long = System.currentTimeMillis(),
    val levelPercent: Int,
    val leftPercent: Int? = null,
    val rightPercent: Int? = null,
    val casePercent: Int? = null,
    val source: String
)

/**
 * Independently updatable device capability database table.
 * Records are populated only from verified GATT inspection or explicit user/plugin updates.
 */
@Entity(tableName = "capability_records")
data class CapabilityRecordEntity(
    @PrimaryKey val deviceAddress: String,
    val modelSignature: String,
    val supportsAnc: Boolean = false,
    val supportsTransparency: Boolean = false,
    val supportsGamingMode: Boolean = false,
    val supportsTouchCustom: Boolean = false,
    val supportsSpatialAudio: Boolean = false,
    val supportsDeviceEq: Boolean = false,
    val supportsMultipoint: Boolean = false,
    val supportsInEarDetection: Boolean = false,
    val supportsDualBattery: Boolean = false,
    val supportsCaseBattery: Boolean = false,
    val supportsFirmwareInfo: Boolean = false,
    val firmwareVersion: String? = null,
    val verificationSource: String = "STANDARD_BT",
    val verifiedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "eq_presets")
data class EqPresetEntity(
    @PrimaryKey val name: String,
    val normalizedLevelsCsv: String,
    val bassBoostStrength: Int,
    val virtualizerStrength: Int,
    val isBuiltIn: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)
