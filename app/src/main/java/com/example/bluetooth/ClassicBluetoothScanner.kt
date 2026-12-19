package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

data class ClassicScanResult(
    val device: BluetoothDevice,
    val rssi: Int?,
    val name: String,
    val address: String,
    val majorDeviceClass: Int,
    val deviceClass: Int,
    val uuids: List<String>,
    val isBonded: Boolean
)

class ClassicBluetoothScanner(
    private val context: Context,
    private val adapter: BluetoothAdapter?,
    private val onDeviceFound: (ClassicScanResult) -> Unit,
    private val onScanStateChanged: (Boolean, String?) -> Unit
) {
    private var receiverRegistered = false

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    onScanStateChanged(true, "Classic Bluetooth discovery active")
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    onScanStateChanged(false, "Classic discovery complete")
                }

                BluetoothDevice.ACTION_FOUND -> {
                    if (!BluetoothPermissions.hasConnectPermission(context)) return
                    try {
                        val device = getBluetoothDeviceExtra(intent) ?: return
                        val rssiShort = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)
                        val rssi = if (rssiShort != Short.MIN_VALUE) rssiShort.toInt() else null
                        val btClass = device.bluetoothClass
                        val uuidList = device.uuids?.mapNotNull { it?.uuid?.toString() }.orEmpty()
                        val safeName = device.name?.takeIf { it.isNotBlank() } ?: "BT Device"
                        onDeviceFound(
                            ClassicScanResult(
                                device = device,
                                rssi = rssi,
                                name = safeName,
                                address = device.address ?: return,
                                majorDeviceClass = btClass?.majorDeviceClass ?: 0,
                                deviceClass = btClass?.deviceClass ?: 0,
                                uuids = uuidList,
                                isBonded = device.bondState == BluetoothDevice.BOND_BONDED
                            )
                        )
                    } catch (e: SecurityException) {
                        Log.w("ClassicBTScanner", "Permission denied reading discovered device", e)
                    } catch (e: Exception) {
                        Log.w("ClassicBTScanner", "Failed parsing discovered device", e)
                    }
                }
            }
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

        registerReceiverIfNeeded()
        return try {
            if (btAdapter.isDiscovering) {
                btAdapter.cancelDiscovery()
            }
            val started = btAdapter.startDiscovery()
            if (!started) {
                onScanStateChanged(false, "Classic discovery could not start on this device")
            }
            started
        } catch (e: SecurityException) {
            onScanStateChanged(false, "Missing Bluetooth permission for Classic scan")
            false
        } catch (e: Exception) {
            onScanStateChanged(false, "Classic scan error: ${e.message}")
            false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        try {
            if (BluetoothPermissions.hasScanPermission(context) && adapter?.isDiscovering == true) {
                adapter.cancelDiscovery()
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopScan()
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
            receiverRegistered = false
        }
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        receiverRegistered = true
    }

    private fun getBluetoothDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }
}
