package com.example.bluetooth

import com.example.data.CapabilityRecordEntity

/**
 * Modular plugin interface for future brand-specific Bluetooth protocol modules.
 * New modules can be registered in DeviceProtocolRegistry without modifying
 * the core UniversalBluetoothManager engine.
 */
interface DeviceProtocolModule {
    val id: String
    val displayName: String
    val supportedBrands: List<String>
    val description: String
    val priority: Int

    fun matches(
        deviceName: String,
        brand: String,
        category: DeviceCategory,
        manufacturerCompanyIds: List<Int>,
        advertisedUuids: List<String>
    ): Boolean

    fun evaluateCapabilities(
        gattReport: GattInspectionReport?,
        dbRecord: CapabilityRecordEntity?,
        isConnected: Boolean
    ): DeviceCapabilityProfile
}

/**
 * Base helper ensuring unverified proprietary features ALWAYS resolve to NOT_SUPPORTED.
 */
private fun buildStandardCapabilityItems(
    gattReport: GattInspectionReport?,
    dbRecord: CapabilityRecordEntity?,
    sourceLabel: String
): List<CapabilityItem> {
    val hasFirmwareRead = !gattReport?.firmwareRevision.isNullOrBlank() || !dbRecord?.firmwareVersion.isNullOrBlank()
    val hasDisService = gattReport?.services?.any { it.uuid.startsWith("0000180a", ignoreCase = true) } == true

    fun resolve(
        feature: AdvancedFeatureType,
        dbSupported: Boolean?,
        verifiedDetail: String,
        unsupportedDetail: String
    ): CapabilityItem {
        return if (dbSupported == true) {
            CapabilityItem(
                feature = feature,
                state = FeatureSupportState.SUPPORTED_VERIFIED,
                detail = verifiedDetail,
                source = dbRecord?.verificationSource ?: sourceLabel
            )
        } else {
            CapabilityItem(
                feature = feature,
                state = FeatureSupportState.NOT_SUPPORTED,
                detail = unsupportedDetail,
                source = sourceLabel
            )
        }
    }

    return listOf(
        resolve(
            AdvancedFeatureType.ANC,
            dbRecord?.supportsAnc,
            "Verified via device capability database",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.TRANSPARENCY,
            dbRecord?.supportsTransparency,
            "Verified via device capability database",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.GAMING_MODE,
            dbRecord?.supportsGamingMode,
            "Verified via device capability database",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.TOUCH_CUSTOM,
            dbRecord?.supportsTouchCustom,
            "Verified via device capability database",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.SPATIAL_AUDIO,
            dbRecord?.supportsSpatialAudio,
            "Verified via device capability database",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.DEVICE_EQ,
            dbRecord?.supportsDeviceEq,
            "Verified internal hardware EQ",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.MULTIPOINT,
            dbRecord?.supportsMultipoint,
            "Verified multipoint capability",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.IN_EAR_DETECTION,
            dbRecord?.supportsInEarDetection,
            "Verified optical/wear sensor",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.INDIVIDUAL_BATTERY,
            dbRecord?.supportsDualBattery,
            "Verified per-earbud telemetry",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        resolve(
            AdvancedFeatureType.CASE_BATTERY,
            dbRecord?.supportsCaseBattery,
            "Verified charging case telemetry",
            "NOT SUPPORTED BY THIS DEVICE"
        ),
        if (hasFirmwareRead || dbRecord?.supportsFirmwareInfo == true) {
            CapabilityItem(
                feature = AdvancedFeatureType.FIRMWARE_INFO,
                state = FeatureSupportState.SUPPORTED_VERIFIED,
                detail = gattReport?.firmwareRevision
                    ?: dbRecord?.firmwareVersion
                    ?: "Standard Device Information Service exposed",
                source = if (hasFirmwareRead && hasDisService) "GATT DIS 0x2A26" else sourceLabel
            )
        } else {
            CapabilityItem(
                feature = AdvancedFeatureType.FIRMWARE_INFO,
                state = FeatureSupportState.NOT_SUPPORTED,
                detail = "NOT SUPPORTED BY THIS DEVICE",
                source = sourceLabel
            )
        }
    )
}

/**
 * Handles Apple AirPods strictly as standard Bluetooth audio devices on Android.
 * Explicitly discloses Apple ecosystem limitations without fabricating controls or battery values.
 */
class AppleAirPodsStandardModule : DeviceProtocolModule {
    override val id = "apple_airpods_standard"
    override val displayName = "Apple AirPods Standard BT Profile"
    override val supportedBrands = listOf("Apple")
    override val description = "Treats AirPods as standard A2DP/HFP/AVRCP audio devices without claiming Apple-exclusive firmware access."
    override val priority = 90

    override fun matches(
        deviceName: String,
        brand: String,
        category: DeviceCategory,
        manufacturerCompanyIds: List<Int>,
        advertisedUuids: List<String>
    ): Boolean = category == DeviceCategory.APPLE_AIRPODS ||
        (brand.equals("Apple", ignoreCase = true) && deviceName.contains("airpod", ignoreCase = true))

    override fun evaluateCapabilities(
        gattReport: GattInspectionReport?,
        dbRecord: CapabilityRecordEntity?,
        isConnected: Boolean
    ): DeviceCapabilityProfile {
        val items = buildStandardCapabilityItems(
            gattReport = gattReport,
            dbRecord = null, // Do not unlock fake Apple proprietary features
            sourceLabel = "Standard BT Audio (Apple Restricted)"
        )
        return DeviceCapabilityProfile(
            moduleId = id,
            moduleName = displayName,
            isAppleStandardOnly = true,
            verifiedSummary = "Standard A2DP/HFP/AVRCP only. Apple restricts proprietary ANC, Spatial Audio, dual/case battery, Find My, and firmware APIs on Android.",
            firmwareVersion = gattReport?.firmwareRevision,
            manufacturerName = gattReport?.manufacturerName ?: "Apple",
            modelNumber = gattReport?.modelNumber,
            hardwareRevision = gattReport?.hardwareRevision,
            softwareRevision = gattReport?.softwareRevision,
            items = items
        )
    }
}

/**
 * Extensible plugin slot for ERD Audio devices (e.g., ERD TWS 150 and future models).
 * Never sends unknown vendor GATT commands — strictly exposes verified standard services.
 */
class ErdAudioProtocolModule : DeviceProtocolModule {
    override val id = "erd_audio_plugin"
    override val displayName = "ERD Audio Protocol Plugin (Standard-Safe)"
    override val supportedBrands = listOf("ERD")
    override val description = "Modular hook for ERD Bluetooth audio hardware. Uses verified standard GATT/DIS/BAS profiles only; no unverified vendor commands."
    override val priority = 80

    override fun matches(
        deviceName: String,
        brand: String,
        category: DeviceCategory,
        manufacturerCompanyIds: List<Int>,
        advertisedUuids: List<String>
    ): Boolean = brand.equals("ERD", ignoreCase = true) ||
        deviceName.contains("erd ", ignoreCase = true) ||
        deviceName.equals("erd", ignoreCase = true)

    override fun evaluateCapabilities(
        gattReport: GattInspectionReport?,
        dbRecord: CapabilityRecordEntity?,
        isConnected: Boolean
    ): DeviceCapabilityProfile {
        val items = buildStandardCapabilityItems(gattReport, dbRecord, "ERD Standard-Safe Plugin")
        return DeviceCapabilityProfile(
            moduleId = id,
            moduleName = displayName,
            isAppleStandardOnly = false,
            verifiedSummary = if (gattReport != null) {
                "Inspected ${gattReport.services.size} GATT service(s). Proprietary vendor controls remain locked until verified specification is loaded."
            } else {
                "Standard Bluetooth audio profile active. Run GATT inspection to verify Device Information and Battery services."
            },
            firmwareVersion = gattReport?.firmwareRevision ?: dbRecord?.firmwareVersion,
            manufacturerName = gattReport?.manufacturerName ?: "ERD",
            modelNumber = gattReport?.modelNumber,
            hardwareRevision = gattReport?.hardwareRevision,
            softwareRevision = gattReport?.softwareRevision,
            items = items
        )
    }
}

/**
 * Universal fallback plugin covering all standard Bluetooth audio devices across all brands.
 */
class StandardBluetoothAudioModule : DeviceProtocolModule {
    override val id = "universal_bt_standard"
    override val displayName = "Universal Standard Bluetooth Audio"
    override val supportedBrands = listOf("All Brands (A2DP / HFP / AVRCP / LE Audio)")
    override val description = "Default engine supporting TWS, earbuds, neckbands, headphones, speakers, party systems, and car audio via standard Android APIs."
    override val priority = 10

    override fun matches(
        deviceName: String,
        brand: String,
        category: DeviceCategory,
        manufacturerCompanyIds: List<Int>,
        advertisedUuids: List<String>
    ): Boolean = true

    override fun evaluateCapabilities(
        gattReport: GattInspectionReport?,
        dbRecord: CapabilityRecordEntity?,
        isConnected: Boolean
    ): DeviceCapabilityProfile {
        val items = buildStandardCapabilityItems(gattReport, dbRecord, "Standard Bluetooth Profile")
        val disFound = gattReport?.services?.any { it.uuid.startsWith("0000180a", ignoreCase = true) } == true
        val basFound = gattReport?.services?.any { it.uuid.startsWith("0000180f", ignoreCase = true) } == true
        val summary = buildString {
            append("Standard Bluetooth audio controls active.")
            if (basFound) append(" GATT Battery Service (0x180F) verified.")
            if (disFound) append(" Device Information Service (0x180A) verified.")
            if (!basFound && !disFound && gattReport == null) {
                append(" Run GATT inspection to discover exposed hardware services.")
            }
        }
        return DeviceCapabilityProfile(
            moduleId = id,
            moduleName = displayName,
            isAppleStandardOnly = false,
            verifiedSummary = summary,
            firmwareVersion = gattReport?.firmwareRevision ?: dbRecord?.firmwareVersion,
            manufacturerName = gattReport?.manufacturerName,
            modelNumber = gattReport?.modelNumber,
            hardwareRevision = gattReport?.hardwareRevision,
            softwareRevision = gattReport?.softwareRevision,
            items = items
        )
    }
}

/**
 * Registry supporting dynamic registration of future brand-specific protocol modules.
 */
class DeviceProtocolRegistry {
    private val modules = mutableListOf<DeviceProtocolModule>(
        AppleAirPodsStandardModule(),
        ErdAudioProtocolModule(),
        StandardBluetoothAudioModule()
    )

    fun registerModule(module: DeviceProtocolModule) {
        modules.removeAll { it.id == module.id }
        modules.add(module)
        modules.sortByDescending { it.priority }
    }

    fun getRegisteredModules(): List<DeviceProtocolModule> =
        modules.sortedByDescending { it.priority }

    fun resolveModule(
        deviceName: String,
        brand: String,
        category: DeviceCategory,
        manufacturerCompanyIds: List<Int>,
        advertisedUuids: List<String>
    ): DeviceProtocolModule {
        return modules
            .sortedByDescending { it.priority }
            .firstOrNull {
                it.matches(deviceName, brand, category, manufacturerCompanyIds, advertisedUuids)
            } ?: StandardBluetoothAudioModule()
    }
}
