package com.example.bluetooth

import com.example.data.CapabilityRecordEntity

/**
 * Evaluates verified device capabilities using the DeviceProtocolRegistry,
 * live GATT inspection results, and the independently updatable Room capability database.
 * Never fabricates or assumes unsupported features.
 */
class DeviceCapabilityDetector(
    private val protocolRegistry: DeviceProtocolRegistry
) {
    fun detect(
        deviceName: String,
        brand: String,
        category: DeviceCategory,
        manufacturerCompanyIds: List<Int>,
        advertisedUuids: List<String>,
        gattReport: GattInspectionReport?,
        dbRecord: CapabilityRecordEntity?,
        isConnected: Boolean
    ): DeviceCapabilityProfile {
        val module = protocolRegistry.resolveModule(
            deviceName = deviceName,
            brand = brand,
            category = category,
            manufacturerCompanyIds = manufacturerCompanyIds,
            advertisedUuids = advertisedUuids
        )
        return module.evaluateCapabilities(
            gattReport = gattReport,
            dbRecord = dbRecord,
            isConnected = isConnected
        )
    }

    fun getLoadedPlugins(): List<DeviceProtocolModule> = protocolRegistry.getRegisteredModules()
}
