package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.bluetooth.NoiseControlMode
import com.example.service.A2zActionReceiver
import com.example.service.LiveAudioSnapshot
import com.example.service.LiveAudioStateBridge

/**
 * Renders and updates all 5 customizable A2Z Audio home-screen widget styles.
 */
object WidgetUpdater {

    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val snap = LiveAudioStateBridge.latestSnapshot

        updateProvider(context, manager, CompactPillWidgetProvider::class.java) { id ->
            buildCompactPill(context, id, snap)
        }
        updateProvider(context, manager, DualBatteryCardWidgetProvider::class.java) { id ->
            buildDualBatteryCard(context, id, snap)
        }
        updateProvider(context, manager, AudioControlBarWidgetProvider::class.java) { id ->
            buildAudioControlBar(context, id, snap)
        }
        updateProvider(context, manager, MinimalRingWidgetProvider::class.java) { id ->
            buildMinimalRing(context, id, snap)
        }
        updateProvider(context, manager, ProDashboardWidgetProvider::class.java) { id ->
            buildProDashboard(context, id, snap)
        }
    }

    fun updateSingleWidget(context: Context, appWidgetId: Int) {
        val manager = AppWidgetManager.getInstance(context)
        val info = manager.getAppWidgetInfo(appWidgetId) ?: return
        val snap = LiveAudioStateBridge.latestSnapshot
        val views = when (info.provider.className) {
            CompactPillWidgetProvider::class.java.name -> buildCompactPill(context, appWidgetId, snap)
            DualBatteryCardWidgetProvider::class.java.name -> buildDualBatteryCard(context, appWidgetId, snap)
            AudioControlBarWidgetProvider::class.java.name -> buildAudioControlBar(context, appWidgetId, snap)
            MinimalRingWidgetProvider::class.java.name -> buildMinimalRing(context, appWidgetId, snap)
            ProDashboardWidgetProvider::class.java.name -> buildProDashboard(context, appWidgetId, snap)
            else -> return
        }
        manager.updateAppWidget(appWidgetId, views)
    }

    private fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        cls: Class<*>,
        builder: (Int) -> RemoteViews
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, cls))
        ids.forEach { id ->
            manager.updateAppWidget(id, builder(id))
        }
    }

    private fun buildCompactPill(context: Context, id: Int, snap: LiveAudioSnapshot): RemoteViews {
        val cfg = WidgetPrefs.load(context, id, WidgetTheme.DARK)
        val rv = RemoteViews(context.packageName, R.layout.widget_compact_pill)
        rv.setImageViewBitmap(R.id.widget_bg, createRoundedBgBitmap(360, 120, 36f, cfg))
        rv.setTextViewText(R.id.compact_device_name, if (snap.isConnected) snap.deviceName else "A2Z Audio")
        rv.setTextColor(R.id.compact_device_name, cfg.primaryTextInt)
        rv.setTextViewText(R.id.compact_battery_pct, snap.mainBatteryPct?.let { "$it%" } ?: "--%")
        rv.setTextColor(R.id.compact_battery_pct, cfg.accentColorInt)
        rv.setInt(R.id.compact_icon, "setColorFilter", cfg.accentColorInt)
        rv.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 200 + id))
        return rv
    }

    private fun buildDualBatteryCard(context: Context, id: Int, snap: LiveAudioSnapshot): RemoteViews {
        val cfg = WidgetPrefs.load(context, id, WidgetTheme.DARK)
        val rv = RemoteViews(context.packageName, R.layout.widget_dual_battery)
        rv.setImageViewBitmap(R.id.widget_bg, createRoundedBgBitmap(520, 260, 36f, cfg))
        rv.setTextViewText(
            R.id.dual_device_name,
            if (snap.isConnected) snap.deviceName else "No Device Connected"
        )
        rv.setTextColor(R.id.dual_device_name, cfg.primaryTextInt)

        rv.setTextViewText(R.id.dual_main_label, "Main: ${snap.mainBatteryPct?.let { "$it%" } ?: "N/A"}")
        rv.setTextColor(R.id.dual_main_label, cfg.secondaryTextInt)
        rv.setProgressBar(R.id.dual_main_bar, 100, snap.mainBatteryPct ?: 0, false)

        rv.setTextViewText(R.id.dual_left_label, "Left: ${snap.leftBatteryPct?.let { "$it%" } ?: "N/A"}")
        rv.setTextColor(R.id.dual_left_label, cfg.secondaryTextInt)
        rv.setProgressBar(R.id.dual_left_bar, 100, snap.leftBatteryPct ?: 0, false)

        rv.setTextViewText(R.id.dual_right_label, "Right: ${snap.rightBatteryPct?.let { "$it%" } ?: "N/A"}")
        rv.setTextColor(R.id.dual_right_label, cfg.secondaryTextInt)
        rv.setProgressBar(R.id.dual_right_bar, 100, snap.rightBatteryPct ?: 0, false)

        rv.setTextViewText(
            R.id.dual_case_label,
            snap.caseBatteryPct?.let { "Case: $it%" } ?: context.getString(R.string.case_not_reported)
        )
        rv.setTextColor(R.id.dual_case_label, cfg.secondaryTextInt)
        rv.setProgressBar(R.id.dual_case_bar, 100, snap.caseBatteryPct ?: 0, false)

        rv.setOnClickPendingIntent(
            R.id.dual_disconnect_btn,
            actionPendingIntent(context, 300 + id, LiveAudioStateBridge.ACTION_DISCONNECT)
        )
        rv.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 400 + id))
        return rv
    }

    private fun buildAudioControlBar(context: Context, id: Int, snap: LiveAudioSnapshot): RemoteViews {
        val cfg = WidgetPrefs.load(context, id, WidgetTheme.DARK)
        val rv = RemoteViews(context.packageName, R.layout.widget_audio_bar)
        rv.setImageViewBitmap(R.id.widget_bg, createRoundedBgBitmap(520, 120, 32f, cfg))

        val offActive = snap.noiseMode == NoiseControlMode.OFF
        val ancActive = snap.noiseMode == NoiseControlMode.NOISE_REDUCTION
        val ambActive = snap.noiseMode == NoiseControlMode.AMBIENT

        rv.setTextColor(R.id.bar_off_btn, if (offActive) cfg.accentColorInt else cfg.primaryTextInt)
        rv.setTextColor(R.id.bar_anc_btn, if (ancActive) cfg.accentColorInt else cfg.primaryTextInt)
        rv.setTextColor(R.id.bar_ambient_btn, if (ambActive) cfg.accentColorInt else cfg.primaryTextInt)
        rv.setTextColor(R.id.bar_eq_btn, cfg.accentColorInt)

        rv.setOnClickPendingIntent(
            R.id.bar_off_btn,
            noiseModePendingIntent(context, 500 + id, NoiseControlMode.OFF)
        )
        rv.setOnClickPendingIntent(
            R.id.bar_anc_btn,
            noiseModePendingIntent(context, 600 + id, NoiseControlMode.NOISE_REDUCTION)
        )
        rv.setOnClickPendingIntent(
            R.id.bar_ambient_btn,
            noiseModePendingIntent(context, 700 + id, NoiseControlMode.AMBIENT)
        )
        rv.setOnClickPendingIntent(R.id.bar_eq_btn, openAudioTabPendingIntent(context, 800 + id))
        return rv
    }

    private fun buildMinimalRing(context: Context, id: Int, snap: LiveAudioSnapshot): RemoteViews {
        val cfg = WidgetPrefs.load(context, id, WidgetTheme.TRANSLUCENT)
        val rv = RemoteViews(context.packageName, R.layout.widget_minimal_ring)
        rv.setImageViewBitmap(R.id.widget_bg, createRoundedBgBitmap(260, 260, 44f, cfg))
        rv.setImageViewBitmap(
            R.id.ring_image,
            createRingBitmap(220, snap.mainBatteryPct, cfg.accentColorInt, cfg.borderColorInt)
        )
        rv.setTextViewText(R.id.ring_battery_pct, snap.mainBatteryPct?.let { "$it%" } ?: "--%")
        rv.setTextColor(R.id.ring_battery_pct, cfg.primaryTextInt)
        rv.setTextViewText(R.id.ring_label, if (snap.isConnected) "A2Z" else "OFF")
        rv.setTextColor(R.id.ring_label, cfg.secondaryTextInt)
        rv.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 900 + id))
        return rv
    }

    private fun buildProDashboard(context: Context, id: Int, snap: LiveAudioSnapshot): RemoteViews {
        val cfg = WidgetPrefs.load(context, id, WidgetTheme.DARK)
        val rv = RemoteViews(context.packageName, R.layout.widget_pro_dashboard)
        rv.setImageViewBitmap(R.id.widget_bg, createRoundedBgBitmap(520, 270, 36f, cfg))

        rv.setInt(R.id.pro_icon, "setColorFilter", cfg.accentColorInt)
        rv.setTextViewText(R.id.pro_device_name, if (snap.isConnected) snap.deviceName else "A2Z Audio")
        rv.setTextColor(R.id.pro_device_name, cfg.primaryTextInt)

        rv.setTextViewText(R.id.pro_codec_badge, if (snap.isConnected) snap.connectionMode else "Idle")
        rv.setTextColor(R.id.pro_codec_badge, cfg.accentColorInt)

        rv.setTextViewText(R.id.pro_battery_pct, snap.mainBatteryPct?.let { "$it%" } ?: "--%")
        rv.setTextColor(R.id.pro_battery_pct, cfg.primaryTextInt)

        val engineLabel = if (snap.isHardwareAnc) "Hardware ANC" else "Software Filter"
        val caseLabel = snap.caseBatteryPct?.let { "Case $it%" } ?: "Case N/A"
        rv.setTextViewText(
            R.id.pro_status_sub,
            if (snap.isConnected) "$engineLabel\n$caseLabel" else "Tap to connect headset"
        )
        rv.setTextColor(R.id.pro_status_sub, cfg.secondaryTextInt)

        rv.setTextViewText(R.id.pro_anc_btn, "ANC: ${snap.noiseMode.shortLabel}")
        rv.setTextColor(
            R.id.pro_anc_btn,
            if (snap.noiseMode != NoiseControlMode.OFF) cfg.accentColorInt else cfg.primaryTextInt
        )
        rv.setTextViewText(R.id.pro_enc_btn, "ENC: ${if (snap.encEnabled) "On" else "Off"}")
        rv.setTextColor(
            R.id.pro_enc_btn,
            if (snap.encEnabled) cfg.accentColorInt else cfg.primaryTextInt
        )
        rv.setTextColor(R.id.pro_refresh_btn, cfg.accentColorInt)

        rv.setOnClickPendingIntent(
            R.id.pro_anc_btn,
            actionPendingIntent(context, 1000 + id, LiveAudioStateBridge.ACTION_TOGGLE_ANC)
        )
        rv.setOnClickPendingIntent(
            R.id.pro_enc_btn,
            actionPendingIntent(context, 1100 + id, LiveAudioStateBridge.ACTION_TOGGLE_ENC)
        )
        rv.setOnClickPendingIntent(
            R.id.pro_refresh_btn,
            actionPendingIntent(context, 1200 + id, LiveAudioStateBridge.ACTION_REFRESH)
        )
        rv.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 1300 + id))
        return rv
    }

    private fun createRoundedBgBitmap(w: Int, h: Int, radius: Float, cfg: WidgetStyleConfig): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cfg.bgColorInt
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cfg.borderColorInt
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
        return bmp
    }

    private fun createRingBitmap(size: Int, pct: Int?, accent: Int, track: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val strokeW = size * 0.08f
        val pad = strokeW
        val oval = RectF(pad, pad, size - pad, size - pad)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, Color.red(track), Color.green(track), Color.blue(track))
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
        }
        val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)
        if (pct != null && pct > 0) {
            val sweep = (pct.coerceIn(0, 100) / 100f) * 360f
            canvas.drawArc(oval, -90f, sweep, false, progPaint)
        }
        return bmp
    }

    private fun openAppPendingIntent(context: Context, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openAudioTabPendingIntent(context: Context, reqCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(LiveAudioStateBridge.EXTRA_OPEN_TAB, "audio")
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(context: Context, reqCode: Int, action: String): PendingIntent {
        val intent = Intent(context, A2zActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun noiseModePendingIntent(
        context: Context,
        reqCode: Int,
        mode: NoiseControlMode
    ): PendingIntent {
        val intent = Intent(context, A2zActionReceiver::class.java)
            .setAction(LiveAudioStateBridge.ACTION_SET_NOISE_MODE)
            .putExtra(LiveAudioStateBridge.EXTRA_NOISE_MODE, mode.name)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
