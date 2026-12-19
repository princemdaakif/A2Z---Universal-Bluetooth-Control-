package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.MediaControlManager
import com.example.bluetooth.BluetoothPermissions
import com.example.data.DeviceRepository
import com.example.data.ErdControlDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app_name matches A2Z Audio by Aakif and launcher label matches A2Z Audio`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("A2Z Audio by Aakif", context.getString(R.string.app_name))
        assertEquals("A2Z Audio", context.getString(R.string.app_launcher_label))
    }

    @Test
    fun `media control manager initializes and reports valid route state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = MediaControlManager(context)
        manager.initialize()
        val state = manager.state.value
        assertTrue(state.maxVolume >= 1)
        assertNotNull(state.activeOutputName)
        manager.release()
    }

    @Test
    fun `bluetooth permission summary returns expected Android 12 plus keys`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val summary = BluetoothPermissions.permissionSummary(context)
        assertTrue(summary.isNotEmpty())
        assertTrue(summary.containsKey("BLUETOOTH_SCAN") && summary.containsKey("BLUETOOTH_CONNECT"))
    }

    @Test
    fun `room database seeds built-in eq presets without fake bluetooth devices`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = ErdControlDatabase.getInstance(context)
        val repo = DeviceRepository(db)
        repo.seedBuiltInEqPresets()
        val presets = repo.eqPresets.first()
        val devices = repo.savedDevices.first()
        assertTrue("Expected built-in EQ presets", presets.size >= 7)
        assertTrue("Expected Balanced preset", presets.any { it.name == "Balanced" })
        assertTrue("No fake Bluetooth devices should be pre-seeded", devices.isEmpty())
        assertFalse(presets.any { !it.isBuiltIn })
    }

    @Test
    fun `diagnostic exporter produces valid JSON with honest null battery`() {
        val device = com.example.bluetooth.BluetoothDeviceUiModel(
            address = "AA:BB:CC:DD:EE:FF",
            name = "Test Speaker",
            brand = "Generic",
            category = com.example.bluetooth.DeviceCategory.BLUETOOTH_SPEAKER,
            connectionStatus = com.example.bluetooth.ConnectionStatus.PAIRED,
            transportType = com.example.bluetooth.BluetoothTransportType.CLASSIC,
            isPaired = true,
            battery = com.example.bluetooth.BatterySnapshot(levelPct = null)
        )
        val report = com.example.bluetooth.DiagnosticReport(
            generatedAt = 1700000000000L,
            appVersion = "1.0",
            androidVersion = "15",
            sdkInt = 35,
            device = device,
            permissionsSummary = mapOf("BLUETOOTH_CONNECT" to true),
            activeAudioRoute = "Phone Speaker",
            bluetoothEnabled = true
        )
        val json = com.example.bluetooth.DiagnosticReportExporter.buildJsonReport(report)
        val parsed = org.json.JSONObject(json)
        assertEquals("Test Speaker", parsed.getJSONObject("device").getString("displayName"))
        assertTrue(parsed.getJSONObject("device").isNull("batteryPct"))
    }
}
