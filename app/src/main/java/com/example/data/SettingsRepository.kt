package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.erdSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "erd_settings")

enum class LiveNotificationStyle(val label: String, val subtitle: String) {
    COMPACT("Compact", "Device name, connection mode & main battery %"),
    DETAILED("Detailed (L/R/Case)", "Includes Left, Right & Charging Case battery % when reported")
}

data class AppSettings(
    val lowBatteryThresholdPct: Int = 20,
    val lowBatteryNotificationsEnabled: Boolean = true,
    val liveStatusNotificationEnabled: Boolean = true,
    val liveNotificationStyle: LiveNotificationStyle = LiveNotificationStyle.DETAILED,
    val autoHideNotificationOnDisconnect: Boolean = true,
    val autoGattInspectOnConnect: Boolean = false,
    val classicScanDurationSec: Int = 12,
    val showUnsupportedFeatures: Boolean = true,
    val compactHudMode: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val selectedEqPreset: String = "Flat",
    val noiseControlMode: String = "OFF",
    val volumeBoostEnabled: Boolean = false,
    val volumeBoostGainMb: Int = 0,
    val lowLatencyEnabled: Boolean = false,
    val micNoiseSuppressionEnabled: Boolean = false,
    val lrBalancePercent: Int = 0
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
        val LOW_BATTERY_NOTIFS = booleanPreferencesKey("low_battery_notifs")
        val LIVE_STATUS_NOTIF = booleanPreferencesKey("live_status_notif")
        val LIVE_NOTIF_STYLE = stringPreferencesKey("live_notif_style")
        val AUTO_HIDE_ON_DISCONNECT = booleanPreferencesKey("auto_hide_on_disconnect")
        val AUTO_GATT_INSPECT = booleanPreferencesKey("auto_gatt_inspect")
        val CLASSIC_SCAN_DURATION = intPreferencesKey("classic_scan_duration")
        val SHOW_UNSUPPORTED = booleanPreferencesKey("show_unsupported")
        val COMPACT_HUD = booleanPreferencesKey("compact_hud")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val NOISE_MODE = stringPreferencesKey("noise_control_mode")
        val VOLUME_BOOST_ENABLED = booleanPreferencesKey("volume_boost_enabled")
        val VOLUME_BOOST_GAIN_MB = intPreferencesKey("volume_boost_gain_mb")
        val LOW_LATENCY_ENABLED = booleanPreferencesKey("low_latency_enabled")
        val MIC_NS_ENABLED = booleanPreferencesKey("mic_ns_enabled")
        val LR_BALANCE_PCT = intPreferencesKey("lr_balance_pct")
    }

    val settings: Flow<AppSettings> = context.erdSettingsDataStore.data.map { prefs ->
        AppSettings(
            lowBatteryThresholdPct = prefs[Keys.LOW_BATTERY_THRESHOLD] ?: 20,
            lowBatteryNotificationsEnabled = prefs[Keys.LOW_BATTERY_NOTIFS] ?: true,
            liveStatusNotificationEnabled = prefs[Keys.LIVE_STATUS_NOTIF] ?: true,
            liveNotificationStyle = runCatching {
                LiveNotificationStyle.valueOf(prefs[Keys.LIVE_NOTIF_STYLE] ?: "DETAILED")
            }.getOrDefault(LiveNotificationStyle.DETAILED),
            autoHideNotificationOnDisconnect = prefs[Keys.AUTO_HIDE_ON_DISCONNECT] ?: true,
            autoGattInspectOnConnect = prefs[Keys.AUTO_GATT_INSPECT] ?: false,
            classicScanDurationSec = prefs[Keys.CLASSIC_SCAN_DURATION] ?: 12,
            showUnsupportedFeatures = prefs[Keys.SHOW_UNSUPPORTED] ?: true,
            compactHudMode = prefs[Keys.COMPACT_HUD] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            selectedEqPreset = prefs[Keys.EQ_PRESET] ?: "Flat",
            noiseControlMode = prefs[Keys.NOISE_MODE] ?: "OFF",
            volumeBoostEnabled = prefs[Keys.VOLUME_BOOST_ENABLED] ?: false,
            volumeBoostGainMb = prefs[Keys.VOLUME_BOOST_GAIN_MB] ?: 0,
            lowLatencyEnabled = prefs[Keys.LOW_LATENCY_ENABLED] ?: false,
            micNoiseSuppressionEnabled = prefs[Keys.MIC_NS_ENABLED] ?: false,
            lrBalancePercent = prefs[Keys.LR_BALANCE_PCT] ?: 0
        )
    }

    suspend fun setLowBatteryThreshold(value: Int) {
        context.erdSettingsDataStore.edit { it[Keys.LOW_BATTERY_THRESHOLD] = value.coerceIn(5, 50) }
    }

    suspend fun setLowBatteryNotifications(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.LOW_BATTERY_NOTIFS] = enabled }
    }

    suspend fun setLiveStatusNotificationEnabled(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.LIVE_STATUS_NOTIF] = enabled }
    }

    suspend fun setLiveNotificationStyle(style: LiveNotificationStyle) {
        context.erdSettingsDataStore.edit { it[Keys.LIVE_NOTIF_STYLE] = style.name }
    }

    suspend fun setAutoHideNotificationOnDisconnect(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.AUTO_HIDE_ON_DISCONNECT] = enabled }
    }

    suspend fun setAutoGattInspect(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.AUTO_GATT_INSPECT] = enabled }
    }

    suspend fun setClassicScanDuration(seconds: Int) {
        context.erdSettingsDataStore.edit { it[Keys.CLASSIC_SCAN_DURATION] = seconds.coerceIn(6, 30) }
    }

    suspend fun setShowUnsupported(show: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.SHOW_UNSUPPORTED] = show }
    }

    suspend fun setCompactHud(compact: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.COMPACT_HUD] = compact }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setEqEnabled(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    }

    suspend fun setSelectedEqPreset(presetName: String) {
        context.erdSettingsDataStore.edit { it[Keys.EQ_PRESET] = presetName }
    }

    suspend fun setNoiseControlMode(mode: String) {
        context.erdSettingsDataStore.edit { it[Keys.NOISE_MODE] = mode }
    }

    suspend fun setVolumeBoostEnabled(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.VOLUME_BOOST_ENABLED] = enabled }
    }

    suspend fun setVolumeBoostGainMb(gainMb: Int) {
        context.erdSettingsDataStore.edit { it[Keys.VOLUME_BOOST_GAIN_MB] = gainMb.coerceIn(0, 600) }
    }

    suspend fun setLowLatencyEnabled(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.LOW_LATENCY_ENABLED] = enabled }
    }

    suspend fun setMicNoiseSuppressionEnabled(enabled: Boolean) {
        context.erdSettingsDataStore.edit { it[Keys.MIC_NS_ENABLED] = enabled }
    }

    suspend fun setLrBalancePercent(balancePct: Int) {
        context.erdSettingsDataStore.edit { it[Keys.LR_BALANCE_PCT] = balancePct.coerceIn(-100, 100) }
    }
}
