package com.example.ui

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.AudioEffectManager
import com.example.audio.MediaControlManager
import com.example.bluetooth.AudioAncCheckReport
import com.example.bluetooth.BluetoothDeviceUiModel
import com.example.bluetooth.BluetoothPermissions
import com.example.bluetooth.DeviceCategory
import com.example.bluetooth.DeviceProtocolModule
import com.example.bluetooth.DiagnosticReport
import com.example.bluetooth.DiagnosticReportExporter
import com.example.bluetooth.EqState
import com.example.bluetooth.MediaControlState
import com.example.bluetooth.NoiseControlMode
import com.example.bluetooth.ScanMode
import com.example.bluetooth.UniversalBluetoothManager
import com.example.data.AppSettings
import com.example.data.BatteryHistoryEntity
import com.example.data.CapabilityRecordEntity
import com.example.data.DeviceRepository
import com.example.data.EqPresetEntity
import com.example.data.ErdControlDatabase
import com.example.data.LiveNotificationStyle
import com.example.data.SettingsRepository
import com.example.service.AudioStatusService
import com.example.service.ExternalControlEvent
import com.example.service.LiveAudioSnapshot
import com.example.service.LiveAudioStateBridge
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ErdControlViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ErdControlDatabase.getInstance(application)
    private val repository = DeviceRepository(database)
    private val settingsRepository = SettingsRepository(application)

    val bluetoothManager = UniversalBluetoothManager(application, repository, viewModelScope)
    val mediaControlManager = MediaControlManager(application)
    val audioEffectManager = AudioEffectManager(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val isBluetoothAvailable: StateFlow<Boolean> = bluetoothManager.isBluetoothAvailable
    val isBluetoothEnabled: StateFlow<Boolean> = bluetoothManager.isBluetoothEnabled
    val hasBtPermissions: StateFlow<Boolean> = bluetoothManager.hasPermissions
    val isScanning: StateFlow<Boolean> = bluetoothManager.isScanning
    val isInspectingGatt: StateFlow<Boolean> = bluetoothManager.isInspectingGatt
    val scanMode: StateFlow<ScanMode> = bluetoothManager.scanMode
    val statusMessage: StateFlow<String?> = bluetoothManager.statusMessage
    val devices: StateFlow<List<BluetoothDeviceUiModel>> = bluetoothManager.devices

    val mediaState: StateFlow<MediaControlState> = mediaControlManager.state
    val eqState: StateFlow<EqState> = audioEffectManager.state

    val batteryHistory: StateFlow<List<BatteryHistoryEntity>> = repository.batteryHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val capabilityRecords: StateFlow<List<CapabilityRecordEntity>> = repository.capabilityRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eqPresets: StateFlow<List<EqPresetEntity>> = repository.eqPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedDeviceAddress = MutableStateFlow<String?>(null)
    val selectedDeviceAddress: StateFlow<String?> = _selectedDeviceAddress.asStateFlow()

    val selectedDevice: StateFlow<BluetoothDeviceUiModel?> = combine(
        devices,
        _selectedDeviceAddress
    ) { list, addr ->
        if (addr != null) {
            list.firstOrNull { it.address == addr }
        } else {
            null
        } ?: list.firstOrNull { it.isConnected } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _scannerCategoryFilter = MutableStateFlow<DeviceCategory?>(null)
    val scannerCategoryFilter: StateFlow<DeviceCategory?> = _scannerCategoryFilter.asStateFlow()

    private val _librarySearchQuery = MutableStateFlow("")
    val librarySearchQuery: StateFlow<String> = _librarySearchQuery.asStateFlow()

    private val _libraryFavoritesOnly = MutableStateFlow(false)
    val libraryFavoritesOnly: StateFlow<Boolean> = _libraryFavoritesOnly.asStateFlow()

    private val _userToastMessage = MutableStateFlow<String?>(null)
    val userToastMessage: StateFlow<String?> = _userToastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedBuiltInEqPresets()
        }
        viewModelScope.launch {
            settings.collect { appSettings ->
                bluetoothManager.updateSettings(appSettings)
                syncLiveSurface(selectedDevice.value, eqState.value, appSettings)
            }
        }
        viewModelScope.launch {
            repository.savedDevices.collect { saved ->
                bluetoothManager.mergeSavedEntities(saved)
            }
        }
        viewModelScope.launch {
            combine(selectedDevice, eqState) { dev, eq -> dev to eq }
                .collect { (dev, eq) ->
                    val probe = bluetoothManager.getAncCapabilityProbe(dev?.address)
                    audioEffectManager.updateActiveDeviceCapability(dev, probe)
                    syncLiveSurface(dev, eq, settings.value)
                }
        }
        viewModelScope.launch {
            LiveAudioStateBridge.events.collect { event ->
                when (event) {
                    ExternalControlEvent.ToggleAnc -> {
                        val nextMode = when (eqState.value.noiseMode) {
                            NoiseControlMode.OFF -> NoiseControlMode.NOISE_REDUCTION
                            NoiseControlMode.NOISE_REDUCTION -> NoiseControlMode.AMBIENT
                            NoiseControlMode.AMBIENT -> NoiseControlMode.OFF
                        }
                        setNoiseControlMode(nextMode)
                    }

                    is ExternalControlEvent.SetNoiseMode -> {
                        setNoiseControlMode(event.mode)
                    }

                    ExternalControlEvent.ToggleEnc -> {
                        setMicNoiseSuppressionEnabled(!eqState.value.micNoiseSuppressionEnabled)
                    }

                    ExternalControlEvent.Disconnect -> {
                        val addr = selectedDevice.value?.address
                            ?: devices.value.firstOrNull { it.isConnected }?.address
                        if (addr != null) disconnectOrManage(addr)
                    }

                    ExternalControlEvent.Refresh -> {
                        refreshState()
                    }
                }
            }
        }
        bluetoothManager.initialize()
        mediaControlManager.initialize()
        val s = settings.value
        audioEffectManager.initialize(
            initialEnabled = s.eqEnabled,
            initialPreset = s.selectedEqPreset,
            initialNoiseMode = runCatching { NoiseControlMode.valueOf(s.noiseControlMode) }
                .getOrDefault(NoiseControlMode.OFF),
            initialBoostEnabled = s.volumeBoostEnabled,
            initialBoostGainMb = s.volumeBoostGainMb,
            initialLowLatency = s.lowLatencyEnabled,
            initialMicNs = s.micNoiseSuppressionEnabled,
            initialLrBalance = (s.lrBalancePercent / 100f).coerceIn(-1f, 1f)
        )
    }

    private fun syncLiveSurface(
        dev: BluetoothDeviceUiModel?,
        eq: EqState,
        appSettings: AppSettings
    ) {
        val snap = LiveAudioSnapshot(
            isConnected = dev?.isConnected == true,
            deviceAddress = dev?.address,
            deviceName = dev?.displayName ?: "No Device",
            connectionMode = dev?.primaryAudioProfile ?: "Disconnected",
            mainBatteryPct = dev?.battery?.levelPct,
            leftBatteryPct = dev?.battery?.leftPct,
            rightBatteryPct = dev?.battery?.rightPct,
            caseBatteryPct = dev?.battery?.casePct,
            batterySource = dev?.battery?.source ?: "UNAVAILABLE",
            noiseMode = eq.noiseMode,
            encEnabled = eq.micNoiseSuppressionEnabled,
            isHardwareAnc = eq.hardwareAncAvailable,
            updatedAt = System.currentTimeMillis()
        )
        val app = getApplication<Application>()
        AudioStatusService.sync(
            context = app,
            snapshot = snap,
            enabled = appSettings.liveStatusNotificationEnabled,
            style = appSettings.liveNotificationStyle,
            autoHideOnDisconnect = appSettings.autoHideNotificationOnDisconnect
        )
        WidgetUpdater.updateAll(app)
    }

    fun onPermissionsResult() {
        bluetoothManager.refreshPermissionsAndState()
        audioEffectManager.refreshPermissions()
    }

    fun refreshState() {
        bluetoothManager.refreshPermissionsAndState()
        mediaControlManager.refreshState()
        audioEffectManager.refreshPermissions()
        syncLiveSurface(selectedDevice.value, eqState.value, settings.value)
    }

    fun selectDevice(address: String) {
        _selectedDeviceAddress.value = address
    }

    fun setScannerCategoryFilter(category: DeviceCategory?) {
        _scannerCategoryFilter.value = category
    }

    fun setLibrarySearchQuery(query: String) {
        _librarySearchQuery.value = query
    }

    fun toggleLibraryFavoritesOnly() {
        _libraryFavoritesOnly.value = !_libraryFavoritesOnly.value
    }

    fun setScanMode(mode: ScanMode) {
        bluetoothManager.setScanMode(mode)
    }

    fun toggleScan() {
        if (isScanning.value) {
            bluetoothManager.stopScan()
        } else {
            bluetoothManager.startScan()
        }
    }

    fun inspectGatt(address: String) {
        _selectedDeviceAddress.value = address
        bluetoothManager.inspectGattForDevice(address)
    }

    fun connectOrManage(address: String) {
        bluetoothManager.connectOrManage(address)
    }

    fun disconnectOrManage(address: String) {
        bluetoothManager.disconnectOrManage(address)
    }

    fun openBluetoothSettings() {
        bluetoothManager.openSystemBluetoothSettings()
    }

    fun toggleFavorite(device: BluetoothDeviceUiModel) {
        viewModelScope.launch {
            repository.setFavorite(device.address, !device.isFavorite)
            showToast(if (!device.isFavorite) "Pinned ${device.displayName}" else "Unpinned ${device.displayName}")
        }
    }

    fun updateDeviceMetadata(address: String, alias: String, notes: String) {
        viewModelScope.launch {
            repository.updateDeviceMetadata(address, alias.trim().ifBlank { null }, notes.trim())
            showToast("Saved device profile notes")
        }
    }

    fun deleteDevice(address: String) {
        viewModelScope.launch {
            repository.deleteDevice(address)
            bluetoothManager.removeFromMemory(address)
            if (_selectedDeviceAddress.value == address) _selectedDeviceAddress.value = null
            showToast("Device removed from local library")
        }
    }

    // Audio / Media controls
    fun playPause() = mediaControlManager.playPause()
    fun nextTrack() = mediaControlManager.nextTrack()
    fun previousTrack() = mediaControlManager.previousTrack()
    fun volumeUp() = mediaControlManager.volumeUp()
    fun volumeDown() = mediaControlManager.volumeDown()
    fun setVolume(level: Int) = mediaControlManager.setVolume(level)
    fun toggleMute() = mediaControlManager.toggleMute()
    fun openAudioOutputSwitcher() = mediaControlManager.openAudioOutputSwitcher()

    // Dual-Engine ANC, ENC & Audio DSP controls
    fun setNoiseControlMode(mode: NoiseControlMode) {
        // Apply immediately for zero UI lag (software fallback engages right away)
        audioEffectManager.setNoiseControlMode(mode)
        viewModelScope.launch {
            settingsRepository.setNoiseControlMode(mode.name)
            val active = selectedDevice.value
            if (active != null && active.isConnected && eqState.value.hardwareAncAvailable) {
                val hwResult = bluetoothManager.trySendHardwareAncCommand(active.address, mode)
                if (hwResult != null) {
                    val note = hwResult.fold(
                        onSuccess = { "Hardware ANC updated: ${mode.shortLabel}" },
                        onFailure = { "Hardware write skipped (${it.message}) — Software Filter active" }
                    )
                    audioEffectManager.setNoiseControlMode(mode, note)
                    showToast(note)
                }
            }
        }
    }

    fun runAudioAndAncCheck() {
        val active = selectedDevice.value
        val app = getApplication<Application>()
        audioEffectManager.setCheckingAnc(true)
        viewModelScope.launch {
            val gattReport = if (active != null && active.isConnected) {
                bluetoothManager.quickProbeGattForAncCheck(active.address) ?: active.gattReport
            } else {
                active?.gattReport
            }
            val probe = bluetoothManager.getAncCapabilityProbe(active?.address)
            val hasRecordPerm = BluetoothPermissions.hasRecordAudioPermission(app)
            val nsReady = runCatching { android.media.audiofx.NoiseSuppressor.isAvailable() }.getOrDefault(false)
            val aecReady = runCatching { android.media.audiofx.AcousticEchoCanceler.isAvailable() }.getOrDefault(false)
            val agcReady = runCatching { android.media.audiofx.AutomaticGainControl.isAvailable() }.getOrDefault(false)
            val caseReported = active?.battery?.casePct != null || probe.hasCaseBatteryCharacteristic
            val lrReported = active?.battery?.leftPct != null && active.battery.rightPct != null

            val summary = buildString {
                if (active == null) {
                    append("No headset connected. Phone-side Software Filter (Universal) is ready for any Bluetooth audio device.")
                } else if (probe.hasWritableAncCharacteristic) {
                    append("${active.displayName} exposes a writable hardware ANC characteristic. Hardware ANC mode is available.")
                } else {
                    append("${active.displayName} does not expose BLE hardware ANC controls to Android. Software Filter (Universal) handles rumble cut, noise-floor reduction, and voice focus.")
                }
                append(" ")
                if (nsReady && hasRecordPerm) {
                    append("Call ENC (NoiseSuppressor / AEC / AGC) is ready.")
                } else if (nsReady) {
                    append("Grant Microphone permission to enable full call ENC (NS/AEC/AGC).")
                } else {
                    append("Call ENC uses system voice-processing hint and vocal filter.")
                }
                if (active != null) {
                    append(" ")
                    append(if (caseReported) "Charging case battery is supported." else "Charging case battery is not reported by this headset.")
                }
                if (gattReport?.status == "TIMEOUT") {
                    append(" (BLE GATT skipped — normal for Classic earbuds.)")
                }
            }

            val report = AudioAncCheckReport(
                deviceName = active?.displayName ?: "Phone Audio Output",
                hardwareAncFound = probe.hasWritableAncCharacteristic,
                hardwareAncDetail = probe.detail,
                hardwareEncFound = false,
                micNoiseSuppressorReady = nsReady,
                micAecReady = aecReady,
                micAgcReady = agcReady,
                recordAudioPermissionGranted = hasRecordPerm,
                caseBatteryReported = caseReported,
                individualBatteryReported = lrReported,
                summary = summary
            )
            audioEffectManager.recordAudioAncCheck(report)
            showToast("Audio & ANC check complete")
        }
    }

    fun toggleEq(enabled: Boolean) {
        audioEffectManager.setEnabled(enabled)
        viewModelScope.launch { settingsRepository.setEqEnabled(enabled) }
    }

    fun setEqBand(index: Short, levelMb: Short) {
        audioEffectManager.setBandLevel(index, levelMb)
    }

    fun setBassBoost(strength: Int) {
        audioEffectManager.setBassBoost(strength)
    }

    fun setVirtualizer(strength: Int) {
        audioEffectManager.setVirtualizer(strength)
    }

    fun setVolumeBoostEnabled(enabled: Boolean) {
        audioEffectManager.setVolumeBoostEnabled(enabled)
        viewModelScope.launch { settingsRepository.setVolumeBoostEnabled(enabled) }
    }

    fun setVolumeBoostGain(gainMb: Int) {
        audioEffectManager.setVolumeBoostGain(gainMb)
        viewModelScope.launch { settingsRepository.setVolumeBoostGainMb(gainMb) }
    }

    fun setLowLatencyEnabled(enabled: Boolean) {
        audioEffectManager.setLowLatencyEnabled(enabled)
        viewModelScope.launch { settingsRepository.setLowLatencyEnabled(enabled) }
    }

    fun setMicNoiseSuppressionEnabled(enabled: Boolean) {
        audioEffectManager.setMicNoiseSuppressionEnabled(enabled)
        viewModelScope.launch { settingsRepository.setMicNoiseSuppressionEnabled(enabled) }
    }

    fun setLrBalance(balance: Float) {
        audioEffectManager.setLrBalance(balance)
        viewModelScope.launch {
            settingsRepository.setLrBalancePercent((balance * 100f).toInt().coerceIn(-100, 100))
        }
    }

    fun applyEqPreset(preset: EqPresetEntity) {
        audioEffectManager.applyPreset(preset)
        viewModelScope.launch { settingsRepository.setSelectedEqPreset(preset.name) }
    }

    fun saveCustomPreset(name: String) {
        if (name.isBlank()) return
        val levels = audioEffectManager.getNormalizedBandLevels()
        val bb = eqState.value.bassBoostStrength
        val vz = eqState.value.virtualizerStrength
        viewModelScope.launch {
            repository.saveCustomEqPreset(name, levels, bb, vz)
            settingsRepository.setSelectedEqPreset(name.trim())
            showToast("Saved custom preset: ${name.trim()}")
        }
    }

    fun deleteCustomPreset(name: String) {
        viewModelScope.launch {
            repository.deleteCustomEqPreset(name)
            showToast("Deleted preset: $name")
        }
    }

    // Diagnostic export
    fun exportDiagnosticReport(device: BluetoothDeviceUiModel, asJson: Boolean) {
        val report = DiagnosticReport(
            generatedAt = System.currentTimeMillis(),
            appVersion = BuildConfig.VERSION_NAME,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            device = device,
            permissionsSummary = BluetoothPermissions.permissionSummary(getApplication()),
            activeAudioRoute = "${mediaState.value.activeOutputName} (${mediaState.value.activeOutputType})",
            bluetoothEnabled = isBluetoothEnabled.value
        )
        DiagnosticReportExporter.shareReport(getApplication(), report, asJson)
            .onFailure { showToast("Export failed: ${it.message}") }
    }

    fun getLoadedPlugins(): List<DeviceProtocolModule> =
        bluetoothManager.capabilityDetector.getLoadedPlugins()

    fun getPermissionSummary(): Map<String, Boolean> =
        BluetoothPermissions.permissionSummary(getApplication())

    // Settings mutations
    fun setLowBatteryThreshold(pct: Int) {
        viewModelScope.launch { settingsRepository.setLowBatteryThreshold(pct) }
    }

    fun setLowBatteryNotifications(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLowBatteryNotifications(enabled) }
    }

    fun setLiveStatusNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLiveStatusNotificationEnabled(enabled) }
    }

    fun setLiveNotificationStyle(style: LiveNotificationStyle) {
        viewModelScope.launch { settingsRepository.setLiveNotificationStyle(style) }
    }

    fun setAutoHideNotificationOnDisconnect(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoHideNotificationOnDisconnect(enabled) }
    }

    fun setAutoGattInspect(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoGattInspect(enabled) }
    }

    fun setClassicScanDuration(sec: Int) {
        viewModelScope.launch { settingsRepository.setClassicScanDuration(sec) }
    }

    fun setShowUnsupportedFeatures(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowUnsupported(show) }
    }

    fun setCompactHudMode(compact: Boolean) {
        viewModelScope.launch { settingsRepository.setCompactHud(compact) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticFeedback(enabled) }
    }

    fun clearBatteryHistory() {
        viewModelScope.launch {
            repository.clearBatteryHistory()
            showToast("Battery history cleared")
        }
    }

    fun clearDeviceHistory() {
        viewModelScope.launch {
            repository.clearDeviceHistory()
            bluetoothManager.clearHistoryFromMemory()
            showToast("Unpaired device history cleared")
        }
    }

    fun consumeToast() {
        _userToastMessage.value = null
    }

    private fun showToast(message: String) {
        _userToastMessage.value = message
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothManager.release()
        mediaControlManager.release()
        audioEffectManager.release()
    }
}
