package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Safely manages A2DP and HFP (Headset) profile proxies to detect truly connected
 * Bluetooth audio devices and active profiles.
 * Note: Android restricts third-party apps from forcibly calling hidden connect/disconnect
 * on system audio profiles on newer versions; when blocked, gracefully opens Bluetooth settings.
 */
class BluetoothProfileManager(
    private val context: Context,
    private val adapter: BluetoothAdapter?
) {
    private var a2dpProxy: BluetoothA2dp? = null
    private var headsetProxy: BluetoothHeadset? = null

    private val _connectedAddressesByProfile = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val connectedAddressesByProfile: StateFlow<Map<String, Set<String>>> = _connectedAddressesByProfile.asStateFlow()

    private val serviceListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = proxy as? BluetoothA2dp
                BluetoothProfile.HEADSET -> headsetProxy = proxy as? BluetoothHeadset
            }
            refreshConnectedProfiles()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = null
                BluetoothProfile.HEADSET -> headsetProxy = null
            }
            refreshConnectedProfiles()
        }
    }

    fun initialize() {
        val btAdapter = adapter ?: return
        if (!btAdapter.isEnabled || !BluetoothPermissions.hasConnectPermission(context)) return
        try {
            if (a2dpProxy == null) {
                btAdapter.getProfileProxy(context, serviceListener, BluetoothProfile.A2DP)
            }
            if (headsetProxy == null) {
                btAdapter.getProfileProxy(context, serviceListener, BluetoothProfile.HEADSET)
            }
        } catch (e: SecurityException) {
            Log.w("BTProfileMgr", "Missing BLUETOOTH_CONNECT for profile proxy", e)
        } catch (e: Exception) {
            Log.w("BTProfileMgr", "Failed binding Bluetooth profile proxies", e)
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshConnectedProfiles(): Map<String, Set<String>> {
        if (!BluetoothPermissions.hasConnectPermission(context)) {
            _connectedAddressesByProfile.value = emptyMap()
            return emptyMap()
        }
        val result = mutableMapOf<String, MutableSet<String>>()
        try {
            a2dpProxy?.connectedDevices?.forEach { device ->
                val addr = device.address ?: return@forEach
                result.getOrPut(addr) { linkedSetOf() }.add("A2DP")
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }

        try {
            headsetProxy?.connectedDevices?.forEach { device ->
                val addr = device.address ?: return@forEach
                result.getOrPut(addr) { linkedSetOf() }.add("HFP")
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }

        _connectedAddressesByProfile.value = result
        return result
    }

    @SuppressLint("MissingPermission")
    fun tryConnect(device: BluetoothDevice): Result<String> {
        if (!BluetoothPermissions.hasConnectPermission(context)) {
            return Result.failure(SecurityException("BLUETOOTH_CONNECT permission required"))
        }
        var invoked = false
        try {
            val a2dp = a2dpProxy
            if (a2dp != null) {
                val method = a2dp.javaClass.getMethod("connect", BluetoothDevice::class.java)
                val ok = method.invoke(a2dp, device) as? Boolean ?: false
                if (ok) invoked = true
            }
        } catch (_: Exception) {
            // Android blocks hidden API reflection on modern builds — expected
        }
        return if (invoked) {
            Result.success("Connection request sent via A2DP profile")
        } else {
            openSystemBluetoothSettings()
            Result.success("Android requires system Bluetooth settings to manage audio connection")
        }
    }

    @SuppressLint("MissingPermission")
    fun tryDisconnect(device: BluetoothDevice): Result<String> {
        if (!BluetoothPermissions.hasConnectPermission(context)) {
            return Result.failure(SecurityException("BLUETOOTH_CONNECT permission required"))
        }
        var invoked = false
        try {
            val a2dp = a2dpProxy
            if (a2dp != null) {
                val method = a2dp.javaClass.getMethod("disconnect", BluetoothDevice::class.java)
                val ok = method.invoke(a2dp, device) as? Boolean ?: false
                if (ok) invoked = true
            }
        } catch (_: Exception) {
            // Expected on restricted Android API levels
        }
        return if (invoked) {
            Result.success("Disconnect request sent via A2DP profile")
        } else {
            openSystemBluetoothSettings()
            Result.success("Opened system Bluetooth settings to disconnect safely")
        }
    }

    fun openSystemBluetoothSettings() {
        try {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w("BTProfileMgr", "Unable to open Bluetooth settings", e)
        }
    }

    fun release() {
        val btAdapter = adapter ?: return
        try {
            a2dpProxy?.let { btAdapter.closeProfileProxy(BluetoothProfile.A2DP, it) }
            headsetProxy?.let { btAdapter.closeProfileProxy(BluetoothProfile.HEADSET, it) }
        } catch (_: Exception) {
        }
        a2dpProxy = null
        headsetProxy = null
    }
}
