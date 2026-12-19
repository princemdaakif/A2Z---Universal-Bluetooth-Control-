package com.example.data

import com.example.bluetooth.BluetoothDeviceUiModel
import kotlinx.coroutines.flow.Flow

/**
 * Single repository coordinating Room persistence for discovered/paired devices,
 * real battery telemetry history, independently updatable capability records, and EQ presets.
 */
class DeviceRepository(private val db: ErdControlDatabase) {
    private val deviceDao = db.deviceDao()
    private val batteryDao = db.batteryHistoryDao()
    private val capabilityDao = db.capabilityDao()
    private val eqPresetDao = db.eqPresetDao()

    val savedDevices: Flow<List<DeviceEntity>> = deviceDao.observeAllDevices()
    val batteryHistory: Flow<List<BatteryHistoryEntity>> = batteryDao.observeRecentAll()
    val capabilityRecords: Flow<List<CapabilityRecordEntity>> = capabilityDao.observeAll()
    val eqPresets: Flow<List<EqPresetEntity>> = eqPresetDao.observeAll()

    fun observeBatteryForDevice(address: String): Flow<List<BatteryHistoryEntity>> =
        batteryDao.observeForDevice(address)

    suspend fun seedBuiltInEqPresets() {
        val builtIns = listOf(
            EqPresetEntity("Balanced", "0.0,0.0,0.0,0.0,0.0", 0, 0, true),
            EqPresetEntity("Bass Boost", "0.75,0.50,0.0,-0.10,0.05", 650, 150, true),
            EqPresetEntity("Treble", "-0.10,0.0,0.15,0.50,0.75", 0, 200, true),
            EqPresetEntity("Vocal Boost", "-0.25,0.0,0.65,0.55,0.15", 0, 100, true),
            EqPresetEntity("Rock", "0.55,0.25,-0.15,0.35,0.60", 350, 250, true),
            EqPresetEntity("Pop", "-0.15,0.35,0.55,0.30,-0.10", 200, 150, true),
            EqPresetEntity("Classical", "0.40,0.20,0.0,0.25,0.45", 100, 400, true)
        )
        eqPresetDao.insertBuiltIns(builtIns)
    }

    suspend fun upsertDevice(device: BluetoothDeviceUiModel) {
        val existing = deviceDao.getDeviceByAddress(device.address)
        val entity = DeviceEntity(
            address = device.address,
            name = device.name,
            alias = device.alias ?: existing?.alias,
            brand = device.brand,
            categoryName = device.category.name,
            transportTypeName = device.transportType.name,
            audioProfilesCsv = device.audioProfiles.joinToString(","),
            advertisedUuidsCsv = device.advertisedUuids.joinToString(","),
            manufacturerIdsCsv = device.manufacturerCompanyIds.joinToString(","),
            majorDeviceClass = device.majorDeviceClass,
            deviceClass = device.deviceClass,
            isPaired = device.isPaired,
            lastConnectedAt = device.lastConnectedAt ?: existing?.lastConnectedAt,
            lastSeenAt = device.lastSeenAt,
            lastKnownBatteryPct = device.battery.levelPct ?: existing?.lastKnownBatteryPct,
            lastKnownBatterySource = if (device.battery.levelPct != null) device.battery.source else existing?.lastKnownBatterySource ?: "UNAVAILABLE",
            lastKnownRssi = device.rssi ?: existing?.lastKnownRssi,
            isFavorite = existing?.isFavorite ?: device.isFavorite,
            notes = existing?.notes ?: device.notes
        )
        deviceDao.upsertDevice(entity)
    }

    suspend fun recordBatterySample(
        deviceAddress: String,
        deviceName: String,
        levelPct: Int,
        source: String,
        leftPct: Int? = null,
        rightPct: Int? = null,
        casePct: Int? = null
    ) {
        if (levelPct !in 0..100) return
        val latest = batteryDao.getLatestForDevice(deviceAddress)
        val now = System.currentTimeMillis()
        // Deduplicate identical readings within 60 seconds
        if (latest != null && latest.levelPercent == levelPct && (now - latest.timestamp) < 60_000L) {
            return
        }
        batteryDao.insert(
            BatteryHistoryEntity(
                deviceAddress = deviceAddress,
                deviceName = deviceName,
                timestamp = now,
                levelPercent = levelPct,
                leftPercent = leftPct,
                rightPercent = rightPct,
                casePercent = casePct,
                source = source
            )
        )
        deviceDao.updateBattery(deviceAddress, levelPct, source)
    }

    suspend fun updateCapabilityFromGatt(
        address: String,
        modelSignature: String,
        firmwareVersion: String?,
        source: String
    ) {
        val existing = capabilityDao.getByAddress(address)
        capabilityDao.upsert(
            (existing ?: CapabilityRecordEntity(deviceAddress = address, modelSignature = modelSignature)).copy(
                supportsFirmwareInfo = !firmwareVersion.isNullOrBlank(),
                firmwareVersion = firmwareVersion ?: existing?.firmwareVersion,
                verificationSource = source,
                verifiedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun getCapabilityRecord(address: String): CapabilityRecordEntity? =
        capabilityDao.getByAddress(address)

    suspend fun markDeviceConnected(address: String, timestamp: Long = System.currentTimeMillis()) {
        deviceDao.markConnected(address, timestamp)
    }

    suspend fun updateDeviceMetadata(address: String, alias: String?, notes: String) {
        deviceDao.updateMetadata(address, alias, notes)
    }

    suspend fun setFavorite(address: String, favorite: Boolean) {
        deviceDao.setFavorite(address, favorite)
    }

    suspend fun deleteDevice(address: String) {
        deviceDao.deleteByAddress(address)
        batteryDao.deleteForDevice(address)
        capabilityDao.deleteByAddress(address)
    }

    suspend fun clearBatteryHistory() = batteryDao.clearAll()

    suspend fun clearDeviceHistory() = deviceDao.clearAll()

    suspend fun saveCustomEqPreset(
        name: String,
        normalizedLevels: List<Float>,
        bassBoostStrength: Int,
        virtualizerStrength: Int
    ) {
        eqPresetDao.upsert(
            EqPresetEntity(
                name = name.trim(),
                normalizedLevelsCsv = normalizedLevels.joinToString(",") { String.format("%.2f", it) },
                bassBoostStrength = bassBoostStrength,
                virtualizerStrength = virtualizerStrength,
                isBuiltIn = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomEqPreset(name: String) {
        eqPresetDao.deleteCustomByName(name)
    }
}
