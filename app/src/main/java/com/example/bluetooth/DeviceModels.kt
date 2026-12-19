package com.example.bluetooth

enum class DeviceCategory(val label: String, val shortLabel: String) {
    TWS_EARBUDS("TWS Earbuds", "TWS"),
    WIRELESS_EARBUDS("Wireless Earbuds", "Earbuds"),
    NECKBAND("Neckbands", "Neckband"),
    APPLE_AIRPODS("Apple AirPods", "AirPods"),
    HEADPHONES("Bluetooth Headphones", "Headphones"),
    BLUETOOTH_SPEAKER("Bluetooth Speakers", "Speaker"),
    PARTY_SPEAKER("Party Speakers", "Party"),
    PORTABLE_SPEAKER("Portable Speakers", "Portable"),
    CAR_AUDIO("Car Bluetooth Audio", "Car Audio"),
    OTHER_AUDIO("Other Audio Device", "Audio")
}

enum class BluetoothTransportType(val label: String) {
    CLASSIC("Classic BR/EDR"),
    BLE("BLE"),
    DUAL("Dual Mode"),
    UNKNOWN("Unknown")
}

enum class ConnectionStatus(val label: String) {
    CONNECTED("CONNECTED"),
    CONNECTING("CONNECTING"),
    PAIRED("PAIRED"),
    DISCOVERED("DISCOVERED"),
    DISCONNECTED("DISCONNECTED")
}

enum class ScanMode(val label: String) {
    DUAL("Classic + BLE"),
    CLASSIC("Classic"),
    BLE("BLE Only")
}

enum class FeatureSupportState {
    SUPPORTED_VERIFIED,
    NOT_SUPPORTED
}

enum class AdvancedFeatureType(val title: String, val description: String) {
    ANC("Active Noise Cancellation", "Device-side noise cancellation control"),
    TRANSPARENCY("Transparency Mode", "Ambient pass-through listening mode"),
    GAMING_MODE("Gaming / Low Latency", "Device-side low-latency wireless mode"),
    TOUCH_CUSTOM("Touch Customization", "Remap tap, press, or swipe gestures"),
    SPATIAL_AUDIO("Spatial Audio", "Device-side directional head-tracked audio"),
    DEVICE_EQ("Internal Firmware EQ", "On-device hardware equalizer storage"),
    MULTIPOINT("Multipoint Connection", "Simultaneous dual-host Bluetooth pairing"),
    IN_EAR_DETECTION("In-Ear Detection", "Auto pause/resume optical or capacitive sensor"),
    INDIVIDUAL_BATTERY("Individual L/R Battery", "Independent left and right earbud telemetry"),
    CASE_BATTERY("Charging Case Battery", "Independent charging case battery percentage"),
    FIRMWARE_INFO("Firmware Information", "Standard DIS 0x2A26 or verified revision read")
}

data class CapabilityItem(
    val feature: AdvancedFeatureType,
    val state: FeatureSupportState,
    val detail: String,
    val source: String
)

data class DeviceCapabilityProfile(
    val moduleId: String,
    val moduleName: String,
    val isAppleStandardOnly: Boolean,
    val verifiedSummary: String,
    val firmwareVersion: String?,
    val manufacturerName: String?,
    val modelNumber: String?,
    val hardwareRevision: String?,
    val softwareRevision: String?,
    val items: List<CapabilityItem>
) {
    fun supports(type: AdvancedFeatureType): Boolean =
        items.any { it.feature == type && it.state == FeatureSupportState.SUPPORTED_VERIFIED }
}

data class GattCharacteristicInfo(
    val uuid: String,
    val name: String,
    val properties: List<String>,
    val canRead: Boolean,
    val canWrite: Boolean,
    val canNotify: Boolean,
    val canIndicate: Boolean,
    val valueText: String? = null
)

data class GattServiceInfo(
    val uuid: String,
    val name: String,
    val isPrimary: Boolean,
    val characteristics: List<GattCharacteristicInfo>
)

data class GattInspectionReport(
    val deviceAddress: String,
    val deviceName: String,
    val inspectedAt: Long,
    val status: String,
    val services: List<GattServiceInfo>,
    val batteryLevelPct: Int? = null,
    val firmwareRevision: String? = null,
    val manufacturerName: String? = null,
    val modelNumber: String? = null,
    val hardwareRevision: String? = null,
    val softwareRevision: String? = null,
    val errorMessage: String? = null
)

data class BatterySnapshot(
    val levelPct: Int?,
    val leftPct: Int? = null,
    val rightPct: Int? = null,
    val casePct: Int? = null,
    val source: String = "UNAVAILABLE",
    val updatedAt: Long = System.currentTimeMillis()
)

data class BluetoothDeviceUiModel(
    val address: String,
    val name: String,
    val alias: String? = null,
    val brand: String,
    val category: DeviceCategory,
    val connectionStatus: ConnectionStatus,
    val transportType: BluetoothTransportType,
    val isPaired: Boolean,
    val rssi: Int? = null,
    val txPower: Int? = null,
    val majorDeviceClass: Int = 0,
    val deviceClass: Int = 0,
    val audioProfiles: List<String> = emptyList(),
    val advertisedUuids: List<String> = emptyList(),
    val manufacturerCompanyIds: List<Int> = emptyList(),
    val manufacturerDataHex: Map<Int, String> = emptyMap(),
    val battery: BatterySnapshot = BatterySnapshot(levelPct = null),
    val lastConnectedAt: Long? = null,
    val lastSeenAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val notes: String = "",
    val capabilityProfile: DeviceCapabilityProfile? = null,
    val gattReport: GattInspectionReport? = null,
    val isAddressMasked: Boolean = false
) {
    val displayName: String
        get() = alias?.takeIf { it.isNotBlank() } ?: name.ifBlank { "Unknown BT Device" }

    val primaryAudioProfile: String
        get() = when {
            audioProfiles.contains("LE Audio") -> "LE Audio"
            audioProfiles.contains("A2DP") && audioProfiles.contains("HFP") -> "A2DP + HFP"
            audioProfiles.contains("A2DP") -> "A2DP"
            audioProfiles.contains("HFP") -> "HFP"
            audioProfiles.contains("HSP") -> "HSP"
            audioProfiles.contains("AVRCP") -> "AVRCP"
            else -> "Standard BT"
        }

    val isConnected: Boolean
        get() = connectionStatus == ConnectionStatus.CONNECTED

    val isAppleAirPods: Boolean
        get() = category == DeviceCategory.APPLE_AIRPODS
}

data class AudioOutputRoute(
    val id: String,
    val name: String,
    val typeLabel: String,
    val isBluetooth: Boolean,
    val isActive: Boolean
)

data class MediaControlState(
    val isMusicActive: Boolean = false,
    val trackTitle: String = "Active System Media",
    val artistName: String = "Controlled via MediaSession / AudioManager",
    val albumName: String? = null,
    val hasNotificationListenerAccess: Boolean = false,
    val volume: Int = 0,
    val maxVolume: Int = 15,
    val isMuted: Boolean = false,
    val activeOutputName: String = "Phone Speaker",
    val activeOutputType: String = "Built-in Speaker",
    val isBluetoothOutputActive: Boolean = false,
    val availableOutputs: List<AudioOutputRoute> = emptyList(),
    val lastActionStatus: String? = null
)

data class EqBandInfo(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
    val minLevelMb: Short,
    val maxLevelMb: Short
) {
    val label: String
        get() = if (centerFreqHz >= 1000) {
            val khz = centerFreqHz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()}kHz" else String.format("%.1fkHz", khz)
        } else {
            "${centerFreqHz}Hz"
        }
}

enum class NoiseControlMode(val label: String, val shortLabel: String, val description: String) {
    OFF("Off", "Off", "Standard unaltered audio"),
    NOISE_REDUCTION("Noise Reduction", "Noise Cut", "Low-end rumble cut and noise-floor attenuation"),
    AMBIENT("Ambient / Voice Focus", "Voice Focus", "Clearer speech and vocal presence")
}

enum class NoiseControlEngineType(val label: String) {
    HARDWARE_ANC("Hardware ANC"),
    SOFTWARE_DSP("Software Filter (Universal)")
}

data class AudioAncCheckReport(
    val checkedAt: Long = System.currentTimeMillis(),
    val deviceName: String,
    val hardwareAncFound: Boolean,
    val hardwareAncDetail: String,
    val hardwareEncFound: Boolean,
    val micNoiseSuppressorReady: Boolean,
    val micAecReady: Boolean,
    val micAgcReady: Boolean,
    val recordAudioPermissionGranted: Boolean,
    val caseBatteryReported: Boolean,
    val individualBatteryReported: Boolean,
    val summary: String
)

data class EqState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val selectedPreset: String = "Flat",
    val bands: List<EqBandInfo> = emptyList(),
    val bassBoostSupported: Boolean = false,
    val bassBoostStrength: Int = 0,
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Int = 0,
    val noiseMode: NoiseControlMode = NoiseControlMode.OFF,
    val noiseEngine: NoiseControlEngineType = NoiseControlEngineType.SOFTWARE_DSP,
    val hardwareAncAvailable: Boolean = false,
    val hardwareAncDetail: String? = null,
    val hardwareAncLastResult: String? = null,
    val volumeBoostSupported: Boolean = false,
    val volumeBoostEnabled: Boolean = false,
    val volumeBoostGainMb: Int = 0,
    val lowLatencySupported: Boolean = false,
    val lowLatencyEnabled: Boolean = false,
    val micNoiseSuppressionAvailable: Boolean = false,
    val micEchoCancelAvailable: Boolean = false,
    val micAgcAvailable: Boolean = false,
    val micNoiseSuppressionEnabled: Boolean = false,
    val encSessionActive: Boolean = false,
    val hasRecordAudioPermission: Boolean = false,
    val dynamicsProcessingAvailable: Boolean = false,
    val lrBalance: Float = 0f,
    val isCheckingAnc: Boolean = false,
    val lastAudioCheck: AudioAncCheckReport? = null,
    val statusMessage: String? = null
)

data class DiagnosticReport(
    val generatedAt: Long,
    val appVersion: String,
    val androidVersion: String,
    val sdkInt: Int,
    val device: BluetoothDeviceUiModel,
    val permissionsSummary: Map<String, Boolean>,
    val activeAudioRoute: String,
    val bluetoothEnabled: Boolean
)
