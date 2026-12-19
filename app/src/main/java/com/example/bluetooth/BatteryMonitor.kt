package com.example.bluetooth

import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R

/**
 * Reads genuine battery percentages exposed by Android platform APIs (HFP/OS battery level)
 * or GATT Battery Service (0x180F / 0x2A19). Never fabricates percentages — returns null
 * when unavailable so the UI displays N/A.
 */
class BatteryMonitor(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "erd_low_battery_alerts"
        const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"
    }

    private val notifiedDevices = mutableSetOf<String>()

    init {
        ensureNotificationChannel()
    }

    /**
     * Reads platform-exposed BluetoothDevice.getBatteryLevel() if available (returns 0..100 or null).
     */
    fun readPlatformBatteryLevel(device: BluetoothDevice): Int? {
        if (!BluetoothPermissions.hasConnectPermission(context)) return null
        return try {
            val method = device.javaClass.getMethod("getBatteryLevel")
            val value = method.invoke(device) as? Int ?: -1
            if (value in 0..100) value else null
        } catch (_: NoSuchMethodException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (e: Exception) {
            Log.d("BatteryMonitor", "Battery level unavailable: ${e.message}")
            null
        }
    }

    fun checkAndNotifyLowBattery(
        deviceAddress: String,
        deviceName: String,
        batteryPct: Int,
        thresholdPct: Int,
        notificationsEnabled: Boolean
    ) {
        if (!notificationsEnabled) return
        if (batteryPct > thresholdPct + 5) {
            notifiedDevices.remove(deviceAddress)
            return
        }
        if (batteryPct > thresholdPct || notifiedDevices.contains(deviceAddress)) return
        if (!BluetoothPermissions.hasNotificationPermission(context)) return

        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_a2z)
                .setSubText(context.getString(R.string.app_launcher_label))
                .setContentTitle("Low Battery: $deviceName")
                .setContentText("Reported battery level is $batteryPct% (threshold $thresholdPct%).")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(context).notify(deviceAddress.hashCode(), notification)
            notifiedDevices.add(deviceAddress)
        } catch (e: SecurityException) {
            Log.w("BatteryMonitor", "POST_NOTIFICATIONS denied", e)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_battery_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_battery_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
