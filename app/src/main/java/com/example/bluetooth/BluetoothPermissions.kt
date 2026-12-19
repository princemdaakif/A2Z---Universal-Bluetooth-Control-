package com.example.bluetooth

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object BluetoothPermissions {
    fun requiredRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }
    }

    fun hasScanPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            isGranted(context, Manifest.permission.BLUETOOTH_SCAN)
        } else {
            isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
                isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    fun hasConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            isGranted(context, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            true
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
    }

    fun hasRecordAudioPermission(context: Context): Boolean =
        isGranted(context, Manifest.permission.RECORD_AUDIO)

    fun permissionSummary(context: Context): Map<String, Boolean> {
        return buildMap {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                put("BLUETOOTH_SCAN", isGranted(context, Manifest.permission.BLUETOOTH_SCAN))
                put("BLUETOOTH_CONNECT", isGranted(context, Manifest.permission.BLUETOOTH_CONNECT))
            } else {
                put("ACCESS_FINE_LOCATION", isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION))
                put("BLUETOOTH_LEGACY", isGranted(context, Manifest.permission.BLUETOOTH))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                put("POST_NOTIFICATIONS", isGranted(context, Manifest.permission.POST_NOTIFICATIONS))
            }
            put("RECORD_AUDIO (ENC)", isGranted(context, Manifest.permission.RECORD_AUDIO))
        }
    }

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
