package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.Build
import android.content.Context
import android.util.Log

data class BleDeviceScanData(
    val device: BluetoothDevice,
    val name: String,
    val address: String,
    val rssi: Int,
    val txPower: Int?,
    val serviceUuids: List<String>,
    val manufacturerCompanyIds: List<Int>,
    val manufacturerDataHex: Map<Int, String>,
    val majorDeviceClass: Int,
    val deviceClass: Int,
    val isBonded: Boolean
)

class BleBluetoothScanner(
    private val context: Context,
    private val adapter: BluetoothAdapter?,
    private val onDeviceFound: (BleDeviceScanData) -> Unit,
    private val onScanStateChanged: (Boolean, String?) -> Unit
) {
    private var scanning = false

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result ?: return
            if (!BluetoothPermissions.hasConnectPermission(context)) return
            try {
                val device = result.device ?: return
                val record = result.scanRecord
                val advertisedName = record?.deviceName?.takeIf { it.isNotBlank() }
                val deviceName = device.name?.takeIf { it.isNotBlank() }
                val resolvedName = deviceName ?: advertisedName ?: "BLE Device"
                val serviceUuids = record?.serviceUuids?.mapNotNull { it?.uuid?.toString() }.orEmpty()

                val companyIds = mutableListOf<Int>()
                val mfgHex = mutableMapOf<Int, String>()
                record?.manufacturerSpecificData?.let { sparse ->
                    for (i in 0 until sparse.size()) {
                        val companyId = sparse.keyAt(i)
                        val bytes = sparse.valueAt(i)
                        companyIds.add(companyId)
                        if (bytes != null && bytes.isNotEmpty()) {
                            mfgHex[companyId] = bytes.joinToString(" ") { "%02X".format(it) }
                        }
                    }
                }

                val btClass = device.bluetoothClass
                val txPower = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && result.txPower != ScanResult.TX_POWER_NOT_PRESENT) {
                    result.txPower
                } else {
                    record?.txPowerLevel?.takeIf { it != Int.MIN_VALUE }
                }

                onDeviceFound(
                    BleDeviceScanData(
                        device = device,
                        name = resolvedName,
                        address = device.address ?: return,
                        rssi = result.rssi,
                        txPower = txPower,
                        serviceUuids = serviceUuids,
                        manufacturerCompanyIds = companyIds,
                        manufacturerDataHex = mfgHex,
                        majorDeviceClass = btClass?.majorDeviceClass ?: 0,
                        deviceClass = btClass?.deviceClass ?: 0,
                        isBonded = device.bondState == BluetoothDevice.BOND_BONDED
                    )
                )
            } catch (e: SecurityException) {
                Log.w("BleBTScanner", "Permission error reading BLE result", e)
            } catch (e: Exception) {
                Log.w("BleBTScanner", "Failed parsing BLE result", e)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            val reason = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED -> "BLE scan already running"
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "BLE registration failed"
                SCAN_FAILED_FEATURE_UNSUPPORTED -> "BLE scanning unsupported on this hardware"
                SCAN_FAILED_INTERNAL_ERROR -> "Internal Bluetooth LE error"
                else -> "BLE scan failed (code $errorCode)"
            }
            onScanStateChanged(false, reason)
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(): Boolean {
        val btAdapter = adapter ?: run {
            onScanStateChanged(false, "Bluetooth hardware unavailable")
            return false
        }
        if (!btAdapter.isEnabled) {
            onScanStateChanged(false, "Bluetooth is turned off")
            return false
        }
        if (!BluetoothPermissions.hasScanPermission(context)) {
            onScanStateChanged(false, "Bluetooth scan permission required")
            return false
        }

        val scanner = btAdapter.bluetoothLeScanner ?: run {
            onScanStateChanged(false, "BLE scanner unavailable")
            return false
        }

        if (scanning) stopScan()

        return try {
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(null, settings, scanCallback)
            scanning = true
            onScanStateChanged(true, "BLE radar scanning active")
            true
        } catch (e: SecurityException) {
            scanning = false
            onScanStateChanged(false, "Missing Bluetooth permission for BLE scan")
            false
        } catch (e: Exception) {
            scanning = false
            onScanStateChanged(false, "BLE scan error: ${e.message}")
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!scanning) return
        try {
            if (BluetoothPermissions.hasScanPermission(context) && adapter?.isEnabled == true) {
                adapter.bluetoothLeScanner?.stopScan(scanCallback)
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        } finally {
            scanning = false
        }
    }

    fun release() {
        stopScan()
    }
}
