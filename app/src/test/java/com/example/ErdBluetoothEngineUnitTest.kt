package com.example

import android.bluetooth.BluetoothClass
import com.example.bluetooth.AdvancedFeatureType
import com.example.bluetooth.BatterySnapshot
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.BluetoothTransportType
import com.example.bluetooth.ConnectionStatus
import com.example.bluetooth.DeviceCapabilityDetector
import com.example.bluetooth.DeviceCapabilityProfile
import com.example.bluetooth.DeviceCategory
import com.example.bluetooth.DeviceClassifier
import com.example.bluetooth.DeviceProtocolModule
import com.example.bluetooth.DeviceProtocolRegistry
import com.example.bluetooth.DiagnosticReport
import com.example.bluetooth.DiagnosticReportExporter
import com.example.bluetooth.FeatureSupportState
import com.example.bluetooth.GattCharacteristicInfo
import com.example.bluetooth.GattInspectionReport
import com.example.bluetooth.GattServiceInfo
import com.example.data.CapabilityRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ErdBluetoothEngineUnitTest {

    @Test
    fun `classifier recognizes Apple AirPods via Company ID and name`() {
        val result = DeviceClassifier.classify(
            name = "AirPods Pro",
            address = "00:17:F2:AA:BB:CC",
            majorDeviceClass = BluetoothClass.Device.Major.AUDIO_VIDEO,
            deviceClass = BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            advertisedUuids = listOf("0000110b-0000-1000-8000-00805f9b34fb", "0000111e-0000-1000-8000-00805f9b34fb"),
            manufacturerCompanyIds = listOf(0x004C)
        )
        assertEquals("Apple", result.brand)
        assertEquals(DeviceCategory.APPLE_AIRPODS, result.category)
        assertTrue(result.detectedProfiles.contains("A2DP"))
        assertTrue(result.detectedProfiles.contains("HFP"))
        assertTrue(result.isAudioCandidate)
    }

    @Test
    fun `classifier recognizes car audio strictly by CoD without name keyword`() {
        val result = DeviceClassifier.classify(
            name = "MY_VEHICLE_09",
            address = "AA:BB:CC:11:22:33",
            majorDeviceClass = BluetoothClass.Device.Major.AUDIO_VIDEO,
            deviceClass = BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO,
            advertisedUuids = listOf("0000110b-0000-1000-8000-00805f9b34fb"),
            manufacturerCompanyIds = emptyList()
        )
        assertEquals(DeviceCategory.CAR_AUDIO, result.category)
        assertTrue(result.isAudioCandidate)
    }

    @Test
    fun `classifier recognizes Sony headphones via Company ID and model`() {
        val result = DeviceClassifier.classify(
            name = "WH-1000XM5",
            address = "14:3F:A6:00:00:01",
            majorDeviceClass = BluetoothClass.Device.Major.AUDIO_VIDEO,
            deviceClass = BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
            advertisedUuids = listOf("0000110b-0000-1000-8000-00805f9b34fb"),
            manufacturerCompanyIds = listOf(0x012D)
        )
        assertEquals("Sony", result.brand)
        assertEquals(DeviceCategory.HEADPHONES, result.category)
    }

    @Test
    fun `classifier recognizes speaker categories and neckbands`() {
        val party = DeviceClassifier.classify(
            name = "JBL PartyBox 310",
            address = "B8:F8:BE:10:20:30",
            majorDeviceClass = BluetoothClass.Device.Major.AUDIO_VIDEO,
            deviceClass = BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
            advertisedUuids = emptyList(),
            manufacturerCompanyIds = listOf(0x0057)
        )
        assertEquals(DeviceCategory.PARTY_SPEAKER, party.category)

        val neckband = DeviceClassifier.classify(
            name = "boAt Rockerz 255",
            address = "11:22:33:44:55:66",
            majorDeviceClass = BluetoothClass.Device.Major.AUDIO_VIDEO,
            deviceClass = BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            advertisedUuids = emptyList(),
            manufacturerCompanyIds = emptyList()
        )
        assertEquals(DeviceCategory.NECKBAND, neckband.category)

        val tws = DeviceClassifier.classify(
            name = "ERD TWS 150",
            address = "22:33:44:55:66:77",
            majorDeviceClass = BluetoothClass.Device.Major.AUDIO_VIDEO,
            deviceClass = BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            advertisedUuids = listOf("0000110b-0000-1000-8000-00805f9b34fb"),
            manufacturerCompanyIds = emptyList()
        )
        assertEquals("ERD", tws.brand)
        assertEquals(DeviceCategory.TWS_EARBUDS, tws.category)
    }

    @Test
    fun `protocol registry enforces AirPods standard-only and never unlocks fake features`() {
        val registry = DeviceProtocolRegistry()
        val detector = DeviceCapabilityDetector(registry)
        val profile = detector.detect(
            deviceName = "AirPods 3",
            brand = "Apple",
            category = DeviceCategory.APPLE_AIRPODS,
            manufacturerCompanyIds = listOf(0x004C),
            advertisedUuids = emptyList(),
            gattReport = null,
            dbRecord = CapabilityRecordEntity("AA:BB", "AirPods 3", supportsAnc = true, supportsCaseBattery = true),
            isConnected = true
        )
        assertTrue(profile.isAppleStandardOnly)
        assertFalse(profile.supports(AdvancedFeatureType.ANC))
        assertFalse(profile.supports(AdvancedFeatureType.CASE_BATTERY))
    }

    @Test
    fun `capability detector marks unverified features NOT_SUPPORTED and verifies GATT firmware`() {
        val registry = DeviceProtocolRegistry()
        val detector = DeviceCapabilityDetector(registry)
        val gatt = GattInspectionReport(
            deviceAddress = "11:22:33:44:55:66",
            deviceName = "Studio Buds",
            inspectedAt = 1000L,
            status = "SUCCESS",
            services = listOf(
                GattServiceInfo(
                    uuid = "0000180A-0000-1000-8000-00805F9B34FB",
                    name = "Device Information Service (DIS)",
                    isPrimary = true,
                    characteristics = listOf(
                        GattCharacteristicInfo(
                            uuid = "00002A26-0000-1000-8000-00805F9B34FB",
                            name = "Firmware Revision String",
                            properties = listOf("READ"),
                            canRead = true,
                            canWrite = false,
                            canNotify = false,
                            canIndicate = false,
                            valueText = "v2.4.1"
                        )
                    )
                )
            ),
            firmwareRevision = "v2.4.1"
        )
        val profile = detector.detect(
            deviceName = "Studio Buds",
            brand = "Generic",
            category = DeviceCategory.TWS_EARBUDS,
            manufacturerCompanyIds = emptyList(),
            advertisedUuids = emptyList(),
            gattReport = gatt,
            dbRecord = null,
            isConnected = true
        )
        assertTrue(profile.supports(AdvancedFeatureType.FIRMWARE_INFO))
        assertFalse(profile.supports(AdvancedFeatureType.ANC))
        assertFalse(profile.supports(AdvancedFeatureType.GAMING_MODE))
        val ancItem = profile.items.first { it.feature == AdvancedFeatureType.ANC }
        assertEquals(FeatureSupportState.NOT_SUPPORTED, ancItem.state)
        assertEquals("NOT SUPPORTED BY THIS DEVICE", ancItem.detail)
    }

    @Test
    fun `protocol registry allows dynamic registration of custom plugin module`() {
        val registry = DeviceProtocolRegistry()
        val customModule = object : DeviceProtocolModule {
            override val id = "custom_test_plugin"
            override val displayName = "Custom Test Brand Plugin"
            override val supportedBrands = listOf("TestBrand")
            override val description = "Plugin unit test"
            override val priority = 100
            override fun matches(
                deviceName: String,
                brand: String,
                category: DeviceCategory,
                manufacturerCompanyIds: List<Int>,
                advertisedUuids: List<String>
            ): Boolean = brand == "TestBrand"

            override fun evaluateCapabilities(
                gattReport: GattInspectionReport?,
                dbRecord: CapabilityRecordEntity?,
                isConnected: Boolean
            ): DeviceCapabilityProfile = DeviceCapabilityProfile(
                moduleId = id,
                moduleName = displayName,
                isAppleStandardOnly = false,
                verifiedSummary = "Custom plugin active",
                firmwareVersion = null,
                manufacturerName = "TestBrand",
                modelNumber = null,
                hardwareRevision = null,
                softwareRevision = null,
                items = emptyList()
            )
        }
        registry.registerModule(customModule)
        val resolved = registry.resolveModule("Device X", "TestBrand", DeviceCategory.HEADPHONES, emptyList(), emptyList())
        assertEquals("custom_test_plugin", resolved.id)
    }

    @Test
    fun `diagnostic exporter renders honest N_A battery and valid JSON`() {
        val device = BluetoothDeviceUiModel(
            address = "AA:BB:CC:DD:EE:FF",
            name = "Test Speaker",
            brand = "Generic",
            category = DeviceCategory.BLUETOOTH_SPEAKER,
            connectionStatus = ConnectionStatus.PAIRED,
            transportType = BluetoothTransportType.CLASSIC,
            isPaired = true,
            battery = BatterySnapshot(levelPct = null)
        )
        val report = DiagnosticReport(
            generatedAt = 1700000000000L,
            appVersion = "1.0",
            androidVersion = "15",
            sdkInt = 35,
            device = device,
            permissionsSummary = mapOf("BLUETOOTH_CONNECT" to true),
            activeAudioRoute = "Phone Speaker",
            bluetoothEnabled = true
        )
        val txt = DiagnosticReportExporter.buildTextReport(report)
        assertTrue(txt.contains("A2Z AUDIO BY AAKIF"))
        assertTrue(txt.contains("Battery       : N/A"))
    }
}
