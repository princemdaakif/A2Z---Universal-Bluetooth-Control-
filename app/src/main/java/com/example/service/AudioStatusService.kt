package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.bluetooth.BluetoothPermissions
import com.example.data.LiveNotificationStyle

/**
 * Ongoing foreground service displaying live Bluetooth device status, battery %
 * (Main + honest Left / Right / Charging Case readings), connection mode (A2DP / HFP),
 * and quick action buttons (ANC Toggle, EQ, Disconnect).
 */
class AudioStatusService : Service() {

    companion object {
        const val CHANNEL_ID = "a2z_live_bt_status"
        const val NOTIFICATION_ID = 4201
        private const val ACTION_SYNC = "com.erdcontrol.bluetooth.SERVICE_SYNC"
        private const val ACTION_STOP = "com.erdcontrol.bluetooth.SERVICE_STOP"
        private const val EXTRA_STYLE = "extra_style"
        private const val EXTRA_AUTO_HIDE = "extra_auto_hide"

        @Volatile
        private var lastStyle: LiveNotificationStyle = LiveNotificationStyle.DETAILED

        @Volatile
        private var lastAutoHide: Boolean = true

        fun sync(
            context: Context,
            snapshot: LiveAudioSnapshot,
            enabled: Boolean,
            style: LiveNotificationStyle,
            autoHideOnDisconnect: Boolean
        ) {
            LiveAudioStateBridge.updateSnapshot(snapshot)
            lastStyle = style
            lastAutoHide = autoHideOnDisconnect

            val shouldShow = enabled && (snapshot.isConnected || !autoHideOnDisconnect)
            if (!shouldShow) {
                stop(context)
                return
            }
            if (!BluetoothPermissions.hasNotificationPermission(context)) {
                return
            }
            val intent = Intent(context, AudioStatusService::class.java).apply {
                action = ACTION_SYNC
                putExtra(EXTRA_STYLE, style.name)
                putExtra(EXTRA_AUTO_HIDE, autoHideOnDisconnect)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.w("AudioStatusService", "Unable to start foreground service cleanly", e)
            }
        }

        fun refreshNotification(context: Context) {
            if (!BluetoothPermissions.hasNotificationPermission(context)) return
            val snap = LiveAudioStateBridge.latestSnapshot
            if (!snap.isConnected && lastAutoHide) {
                stop(context)
                return
            }
            try {
                ensureChannelStatic(context)
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                manager.notify(NOTIFICATION_ID, buildNotificationStatic(context, snap, lastStyle))
            } catch (e: Exception) {
                Log.w("AudioStatusService", "Unable to refresh live notification", e)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, AudioStatusService::class.java))
            } catch (_: Exception) {
            }
            try {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.cancel(NOTIFICATION_ID)
            } catch (_: Exception) {
            }
        }

        private fun ensureChannelStatic(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notification_channel_live_name),
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = context.getString(R.string.notification_channel_live_desc)
                        setShowBadge(false)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        private fun buildNotificationStatic(
            context: Context,
            snap: LiveAudioSnapshot,
            style: LiveNotificationStyle
        ): Notification {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openEqIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(LiveAudioStateBridge.EXTRA_OPEN_TAB, "audio")
            }
            val openEqPi = PendingIntent.getActivity(
                context,
                101,
                openEqIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val ancTogglePi = PendingIntent.getBroadcast(
                context,
                102,
                Intent(context, A2zActionReceiver::class.java).setAction(LiveAudioStateBridge.ACTION_TOGGLE_ANC),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val disconnectPi = PendingIntent.getBroadcast(
                context,
                103,
                Intent(context, A2zActionReceiver::class.java).setAction(LiveAudioStateBridge.ACTION_DISCONNECT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val mainBatStr = snap.mainBatteryPct?.let { "$it%" } ?: "Battery N/A"
            val title = if (snap.isConnected) {
                "${snap.deviceName} · $mainBatStr"
            } else {
                "A2Z Audio · Disconnected"
            }

            val compactText = if (snap.isConnected) {
                val ancTag = if (snap.isHardwareAnc) "HW ANC" else "SW Filter"
                "${snap.connectionMode} · ${snap.noiseMode.shortLabel} ($ancTag)"
            } else {
                "Connect Bluetooth earbuds or speaker"
            }

            val detailedText = if (snap.isConnected) {
                val leftStr = snap.leftBatteryPct?.let { "L: $it%" } ?: "L: N/A"
                val rightStr = snap.rightBatteryPct?.let { "R: $it%" } ?: "R: N/A"
                val caseStr = snap.caseBatteryPct?.let { "Case: $it%" } ?: context.getString(R.string.case_not_reported)
                val encStr = if (snap.encEnabled) "ENC On" else "ENC Off"
                "${snap.connectionMode} · $mainBatStr\n$leftStr · $rightStr · $caseStr\nNoise: ${snap.noiseMode.shortLabel} · $encStr"
            } else {
                compactText
            }

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_a2z)
                .setSubText(context.getString(R.string.app_launcher_label))
                .setContentTitle(title)
                .setContentText(
                    if (style == LiveNotificationStyle.COMPACT) compactText
                    else {
                        val casePart = snap.caseBatteryPct?.let { "Case: $it%" } ?: "Case: Not reported"
                        "${snap.connectionMode} · $casePart"
                    }
                )
                .setOngoing(snap.isConnected)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openAppPi)
                .addAction(0, "ANC: ${snap.noiseMode.shortLabel}", ancTogglePi)
                .addAction(0, "EQ", openEqPi)

            if (snap.isConnected) {
                builder.addAction(0, "Disconnect", disconnectPi)
            }

            if (style == LiveNotificationStyle.DETAILED && snap.isConnected) {
                builder.setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(detailedText)
                        .setBigContentTitle(title)
                )
            }

            return builder.build()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannelStatic(this)
        if (intent?.action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }
        val style = intent?.getStringExtra(EXTRA_STYLE)?.let {
            runCatching { LiveNotificationStyle.valueOf(it) }.getOrNull()
        } ?: lastStyle
        lastStyle = style
        lastAutoHide = intent?.getBooleanExtra(EXTRA_AUTO_HIDE, lastAutoHide) ?: lastAutoHide

        val notification = buildNotificationStatic(this, LiveAudioStateBridge.latestSnapshot, style)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w("AudioStatusService", "startForeground failed; posting regular notification", e)
            try {
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.notify(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Exception) {
        }
    }
}
