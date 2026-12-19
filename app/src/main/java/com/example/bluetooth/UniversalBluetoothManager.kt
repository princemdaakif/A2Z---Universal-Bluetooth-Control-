package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.AppSettings
import com.example.data.DeviceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Core universal Bluetooth orchestrator coordinating Classic discovery, BLE scanning,
 * bonded/paired devices, A2DP/HFP profiles, GATT inspection, battery monitoring,
 * DeviceClassifier, and modular DeviceProtocolRegistry.
 */
class UniversalBluetoothManager(
    private val context: Context,
    private val repository: DeviceRepository,
    private val scope: CoroutineScope
) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    val protocolRegistry = DeviceProtocolRegistry()
    val capabilityDetector = DeviceCapabilityDetector(protocolRegistry)
    private val profileManager = BluetoothProfileManager(context, adapter)
    private val gattInspector = GattServiceInspector(context)
    private val batteryMonitor = BatteryMonitor(context)

    private val discoveredDevicesMap = linkedMapOf<String, BluetoothDeviceUiModel>()
    private val nativeDeviceMap = mutableMapOf<String, BluetoothDevice>()

    private val _isBluetoothAvailable = MutableStateFlow(adapter != null)
    val isBluetoothAvailable: StateFlow<Boolean> = _isBluetoothAvailable.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(adapter?.isEnabled == true)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _hasPermissions = MutableStateFlow(
        BluetoothPermissions.hasConnectPermission(context) && BluetoothPermissions.hasScanPermission(context)
    )
    val hasPermissions: StateFlow<Boolean> = _hasPermissions.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isInspectingGatt = MutableStateFlow(false)
    val isInspectingGatt: StateFlow<Boolean> = _isInspectingGatt.asStateFlow()

    private val _scanMode = MutableStateFlow(ScanMode.DUAL)
    val scanMode: StateFlow<ScanMode> = _scanMode.asStateFlow()

    private val _devices = MutableStateFlow<List<BluetoothDeviceUiModel>>(emptyList())
    val devices: StateFlow<List<BluetoothDeviceUiModel>> = _devices.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>("Ready")
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var scanTimeoutJob: Job? = null
    private var receiverRegistered = false
    private var currentSettings = AppSettings()

    private val classicScanner = ClassicBluetoothScanner(
        context = context,
        adapter = adapter,
        onDeviceFound = { result -> handleClassicFound(result) },
        onScanStateChanged = { active, message ->
            if (!active && _scanMode.value == ScanMode.CLASSIC) {
                _isScanning.value = false
            }
            if (message != null) _statusMessage.value = message
        }
    )

    private val bleScanner = BleBluetoothScanner(
        context = context,
        adapter = adapter,
        onDeviceFound = { result -> handleBleFound(result) },
        onScanStateChanged = { active, message ->
            if (!active && _scanMode.value == ScanMode.BLE) {
                _isScanning.value = false
            }
            if (message != null) _statusMessage.value = message
        }
    )

    private val stateReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    _isBluetoothEnabled.value = enabled
                    if (enabled) {
                        _statusMessage.value = "Bluetooth enabled"
                        profileManager.initialize()
                        refreshPairedDevices()
                    } else {
                        stopScan()
                        _statusMessage.value = "Bluetooth disabled"
                        updateAllConnectionStatesOffline()
                    }
                }

                BluetoothDevice.ACTION_ACL_CONNECTED,
                BluetoothDevice.ACTION_ACL_DISCONNECTED,
                BluetoothDevice.ACTION_BOND_STATE_CHANGED,
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED,
                BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED -> {
                    val btDevice = getDeviceExtra(intent)
                    if (intent.action == BluetoothDevice.ACTION_ACL_CONNECTED && btDevice != null) {
                        scope.launch {
                            btDevice.address?.let { repository.markDeviceConnected(it) }
                        }
                    }
                    profileManager.refreshConnectedProfiles()
                    refreshPairedDevices()
                    if (intent.action == BluetoothDevice.ACTION_ACL_CONNECTED &&
                        btDevice != null &&
                        currentSettings.autoGattInspectOnConnect
                    ) {
                        btDevice.address?.let { addr ->
                            inspectGattForDevice(addr)
                        }
                    }
                }

                BatteryMonitor.ACTION_BATTERY_LEVEL_CHANGED -> {
                    val btDevice = getDeviceExtra(intent) ?: return
                    val level = intent.getIntExtra(BatteryMonitor.EXTRA_BATTERY_LEVEL, -1)
                    if (level in 0..100) {
                        val addr = btDevice.address ?: return
                        applyBatteryUpdate(addr, level, "HFP_SYSTEM")
                    }
                }
            }
        }
    }

    fun getAncCapabilityProbe(address: String?): GattServiceInspector.GattCapabilityProbe {
        val model = address?.let { discoveredDevicesMap[it] }
        return gattInspector.analyzeAncAndBatteryCapabilities(model?.gattReport)
    }

    suspend fun quickProbeGattForAncCheck(address: String): GattInspectionReport? {
        val native = nativeDeviceMap[address] ?: return null
        val current = discoveredDevicesMap[address] ?: return null
        if (_isInspectingGatt.value) return current.gattReport
        _isInspectingGatt.value = true
        return try {
            val report = gattInspector.quickProbe(native, current.displayName)
            val latest = discoveredDevicesMap[address] ?: current
            discoveredDevicesMap[address] = latest.copy(gattReport = report)
            emitSortedDevices()
            report
        } finally {
            _isInspectingGatt.value = false
        }
    }

    suspend fun trySendHardwareAncCommand(address: String, mode: NoiseControlMode): Result<String>? {
        val probe = getAncCapabilityProbe(address)
        if (!probe.hasWritableAncCharacteristic) return null
        val native = nativeDeviceMap[address] ?: return null
        val svcUuid = probe.ancServiceUuid ?: return null
        val chUuid = probe.ancCharUuid ?: return null
        val cmdByte: Byte = when (mode) {
            NoiseControlMode.OFF -> 0x00
            NoiseControlMode.NOISE_REDUCTION -> 0x01
            NoiseControlMode.AMBIENT -> 0x02
        }
        return gattInspector.writeKnownAncCommand(native, svcUuid, chUuid, byteArrayOf(cmdByte))
    }

    fun initialize() {
        registerStateReceiver()
        refreshPermissionsAndState()
        scope.launch {
            profileManager.connectedAddressesByProfile.collect {
                applyConnectedProfilesToMap()
            }
        }
    }

    fun updateSettings(settings: AppSettings) {
        currentSettings = settings
    }

    fun refreshPermissionsAndState() {
        val granted = BluetoothPermissions.hasConnectPermission(context) &&
            BluetoothPermissions.hasScanPermission(context)
        _hasPermissions.value = granted
        _isBluetoothAvailable.value = adapter != null
        _isBluetoothEnabled.value = adapter?.isEnabled == true

        if (granted && adapter?.isEnabled == true) {
            profileManager.initialize()
            refreshPairedDevices()
        } else if (!granted) {
            _statusMessage.value = "Grant Bluetooth permissions to scan and inspect devices"
        } else if (adapter == null) {
            _statusMessage.value = "Bluetooth adapter unavailable on this device"
        } else {
            _statusMessage.value = "Bluetooth is turned off"
        }
    }

    fun setScanMode(mode: ScanMode) {
        _scanMode.value = mode
    }

    fun startScan(mode: ScanMode = _scanMode.value) {
        _scanMode.value = mode
        refreshPermissionsAndState()
        if (adapter == null) {
            _statusMessage.value = "No Bluetooth hardware detected"
            return
        }
        if (!adapter.isEnabled) {
            _statusMessage.value = "Enable Bluetooth to start scanning"
            return
        }
        if (!BluetoothPermissions.hasScanPermission(context) || !BluetoothPermissions.hasConnectPermission(context)) {
            _statusMessage.value = "Bluetooth permissions required"
            return
        }

        stopScan()
        var anyStarted = false
        when (mode) {
            ScanMode.DUAL -> {
                val bleOk = bleScanner.startScan()
                val classicOk = classicScanner.startScan()
                anyStarted = bleOk || classicOk
                _statusMessage.value = when {
                    bleOk && classicOk -> "Dual radar active (Classic + BLE)"
                    bleOk -> "BLE radar active"
                    classicOk -> "Classic discovery active"
                    else -> "Unable to start scan on this hardware"
                }
            }

            ScanMode.CLASSIC -> {
                anyStarted = classicScanner.startScan()
            }

            ScanMode.BLE -> {
                anyStarted = bleScanner.startScan()
            }
        }

        _isScanning.value = anyStarted
        if (anyStarted) {
            val timeoutMs = (currentSettings.classicScanDurationSec.coerceIn(6, 30)) * 1000L
            scanTimeoutJob = scope.launch {
                delay(timeoutMs)
                stopScan()
                _statusMessage.value = "Scan cycle complete (${discoveredDevicesMap.size} devices tracked)"
            }
        }
    }

    fun stopScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        classicScanner.stopScan()
        bleScanner.stopScan()
        _isScanning.value = false
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val btAdapter = adapter ?: return
        if (!btAdapter.isEnabled || !BluetoothPermissions.hasConnectPermission(context)) return

        val connectedMap = profileManager.refreshConnectedProfiles()
        try {
            val bonded = btAdapter.bondedDevices.orEmpty()
            bonded.forEach { device ->
                val addr = device.address ?: return@forEach
                nativeDeviceMap[addr] = device
                val btClass = device.bluetoothClass
                val uuids = device.uuids?.mapNotNull { it?.uuid?.toString() }.orEmpty()
                val rawName = device.name?.takeIf { it.isNotBlank() } ?: "Paired BT Device"
                val batteryPct = batteryMonitor.readPlatformBatteryLevel(device)
                val profileSet = connectedMap[addr].orEmpty()
                val isProfileConnected = profileSet.isNotEmpty() || isDeviceConnectedReflection(device)

                val existing = discoveredDevicesMap[addr]
                val classification = DeviceClassifier.classify(
                    name = rawName,
                    address = addr,
                    majorDeviceClass = btClass?.majorDeviceClass ?: existing?.majorDeviceClass ?: 0,
                    deviceClass = btClass?.deviceClass ?: existing?.deviceClass ?: 0,
                    advertisedUuids = (existing?.advertisedUuids.orEmpty() + uuids).distinct(),
                    manufacturerCompanyIds = existing?.manufacturerCompanyIds.orEmpty(),
                    manufacturerNameFromGatt = existing?.gattReport?.manufacturerName
                )

                val mergedProfiles = (classification.detectedProfiles + profileSet + existing?.audioProfiles.orEmpty()).distinct()
                val battery = when {
                    batteryPct != null -> BatterySnapshot(batteryPct, source = "HFP_SYSTEM", updatedAt = System.currentTimeMillis())
                    existing?.battery?.levelPct != null -> existing.battery
                    else -> BatterySnapshot(levelPct = null)
                }

                val model = BluetoothDeviceUiModel(
                    address = addr,
                    name = rawName,
                    alias = existing?.alias,
                    brand = classification.brand,
                    category = classification.category,
                    connectionStatus = if (isProfileConnected) ConnectionStatus.CONNECTED else ConnectionStatus.PAIRED,
                    transportType = resolveTransport(device.type, existing?.transportType),
                    isPaired = true,
                    rssi = existing?.rssi,
                    txPower = existing?.txPower,
                    majorDeviceClass = btClass?.majorDeviceClass ?: 0,
                    deviceClass = btClass?.deviceClass ?: 0,
                    audioProfiles = mergedProfiles,
                    advertisedUuids = (existing?.advertisedUuids.orEmpty() + uuids).distinct(),
                    manufacturerCompanyIds = existing?.manufacturerCompanyIds.orEmpty(),
                    manufacturerDataHex = existing?.manufacturerDataHex.orEmpty(),
                    battery = battery,
                    lastConnectedAt = if (isProfileConnected) System.currentTimeMillis() else existing?.lastConnectedAt,
                    lastSeenAt = System.currentTimeMillis(),
                    isFavorite = existing?.isFavorite ?: false,
                    notes = existing?.notes.orEmpty(),
                    gattReport = existing?.gattReport,
                    capabilityProfile = capabilityDetector.detect(
                        deviceName = rawName,
                        brand = classification.brand,
                        category = classification.category,
                        manufacturerCompanyIds = existing?.manufacturerCompanyIds.orEmpty(),
                        advertisedUuids = (existing?.advertisedUuids.orEmpty() + uuids).distinct(),
                        gattReport = existing?.gattReport,
                        dbRecord = null,
                        isConnected = isProfileConnected
                    )
                )
                discoveredDevicesMap[addr] = model

                scope.launch {
                    repository.upsertDevice(model)
                    if (batteryPct != null) {
                        repository.recordBatterySample(addr, model.displayName, batteryPct, "HFP_SYSTEM")
                        batteryMonitor.checkAndNotifyLowBattery(
                            addr,
                            model.displayName,
                            batteryPct,
                            currentSettings.lowBatteryThresholdPct,
                            currentSettings.lowBatteryNotificationsEnabled
                        )
                    }
                }
            }
            emitSortedDevices()
        } catch (e: SecurityException) {
            _statusMessage.value = "BLUETOOTH_CONNECT permission required"
        } catch (e: Exception) {
            Log.w("UniversalBT", "Error refreshing paired devices", e)
        }
    }

    fun inspectGattForDevice(address: String) {
        val native = nativeDeviceMap[address] ?: run {
            _statusMessage.value = "Device not currently reachable for GATT inspection"
            return
        }
        val current = discoveredDevicesMap[address] ?: return
        if (_isInspectingGatt.value) return

        scope.launch {
            _isInspectingGatt.value = true
            _statusMessage.value = "Inspecting GATT services for ${current.displayName}..."
            val report = gattInspector.inspect(native, current.displayName)
            val dbCap = repository.getCapabilityRecord(address)
            if (report.firmwareRevision != null || report.manufacturerName != null) {
                repository.updateCapabilityFromGatt(
                    address = address,
                    modelSignature = report.modelNumber ?: current.name,
                    firmwareVersion = report.firmwareRevision,
                    source = "GATT DIS 0x180A"
                )
            }
            val updatedDbCap = repository.getCapabilityRecord(address) ?: dbCap
            val latestModel = discoveredDevicesMap[address] ?: current
            val updatedBattery = if (report.batteryLevelPct != null) {
                repository.recordBatterySample(address, latestModel.displayName, report.batteryLevelPct, "GATT_BAS")
                batteryMonitor.checkAndNotifyLowBattery(
                    address,
                    latestModel.displayName,
                    report.batteryLevelPct,
                    currentSettings.lowBatteryThresholdPct,
                    currentSettings.lowBatteryNotificationsEnabled
                )
                BatterySnapshot(
                    levelPct = report.batteryLevelPct,
                    leftPct = latestModel.battery.leftPct,
                    rightPct = latestModel.battery.rightPct,
                    casePct = latestModel.battery.casePct,
                    source = "GATT_BAS",
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                latestModel.battery
            }

            val updatedBrand = report.manufacturerName?.takeIf { it.isNotBlank() } ?: latestModel.brand
            val capProfile = capabilityDetector.detect(
                deviceName = latestModel.name,
                brand = updatedBrand,
                category = latestModel.category,
                manufacturerCompanyIds = latestModel.manufacturerCompanyIds,
                advertisedUuids = latestModel.advertisedUuids,
                gattReport = report,
                dbRecord = updatedDbCap,
                isConnected = latestModel.isConnected
            )

            discoveredDevicesMap[address] = latestModel.copy(
                brand = updatedBrand,
                battery = updatedBattery,
                gattReport = report,
                capabilityProfile = capProfile
            )
            emitSortedDevices()
            _isInspectingGatt.value = false
            _statusMessage.value = if (report.status == "SUCCESS") {
                "GATT inspection complete: ${report.services.size} service(s) found"
            } else {
                report.errorMessage ?: "GATT inspection ended: ${report.status}"
            }
        }
    }

    fun connectOrManage(address: String) {
        val device = nativeDeviceMap[address]
        if (device == null) {
            profileManager.openSystemBluetoothSettings()
            _statusMessage.value = "Opened system Bluetooth settings"
            return
        }
        val res = profileManager.tryConnect(device)
        res.onSuccess { _statusMessage.value = it }
            .onFailure { _statusMessage.value = it.message ?: "Unable to connect" }
    }

    fun disconnectOrManage(address: String) {
        val device = nativeDeviceMap[address]
        if (device == null) {
            profileManager.openSystemBluetoothSettings()
            _statusMessage.value = "Opened system Bluetooth settings"
            return
        }
        val res = profileManager.tryDisconnect(device)
        res.onSuccess { _statusMessage.value = it }
            .onFailure { _statusMessage.value = it.message ?: "Unable to disconnect" }
    }

    fun openSystemBluetoothSettings() {
        profileManager.openSystemBluetoothSettings()
    }

    fun mergeSavedEntities(saved: List<com.example.data.DeviceEntity>) {
        var changed = false
        saved.forEach { entity ->
            val existing = discoveredDevicesMap[entity.address]
            if (existing != null) {
                val updated = existing.copy(
                    alias = entity.alias,
                    isFavorite = entity.isFavorite,
                    notes = entity.notes,
                    lastConnectedAt = existing.lastConnectedAt ?: entity.lastConnectedAt
                )
                if (updated != existing) {
                    discoveredDevicesMap[entity.address] = updated
                    changed = true
                }
            } else {
                val cat = runCatching { DeviceCategory.valueOf(entity.categoryName) }.getOrDefault(DeviceCategory.OTHER_AUDIO)
                val transport = runCatching { BluetoothTransportType.valueOf(entity.transportTypeName) }.getOrDefault(BluetoothTransportType.UNKNOWN)
                val profiles = entity.audioProfilesCsv.split(",").filter { it.isNotBlank() }
                val uuids = entity.advertisedUuidsCsv.split(",").filter { it.isNotBlank() }
                val mfgIds = entity.manufacturerIdsCsv.split(",").mapNotNull { it.toIntOrNull() }
                val capProfile = capabilityDetector.detect(
                    deviceName = entity.name,
                    brand = entity.brand,
                    category = cat,
                    manufacturerCompanyIds = mfgIds,
                    advertisedUuids = uuids,
                    gattReport = null,
                    dbRecord = null,
                    isConnected = false
                )
                discoveredDevicesMap[entity.address] = BluetoothDeviceUiModel(
                    address = entity.address,
                    name = entity.name,
                    alias = entity.alias,
                    brand = entity.brand,
                    category = cat,
                    connectionStatus = if (entity.isPaired) ConnectionStatus.PAIRED else ConnectionStatus.DISCONNECTED,
                    transportType = transport,
                    isPaired = entity.isPaired,
                    rssi = entity.lastKnownRssi,
                    majorDeviceClass = entity.majorDeviceClass,
                    deviceClass = entity.deviceClass,
                    audioProfiles = profiles,
                    advertisedUuids = uuids,
                    manufacturerCompanyIds = mfgIds,
                    battery = BatterySnapshot(
                        levelPct = entity.lastKnownBatteryPct,
                        source = entity.lastKnownBatterySource
                    ),
                    lastConnectedAt = entity.lastConnectedAt,
                    lastSeenAt = entity.lastSeenAt,
                    isFavorite = entity.isFavorite,
                    notes = entity.notes,
                    capabilityProfile = capProfile
                )
                changed = true
            }
        }
        if (changed) emitSortedDevices()
    }

    fun removeFromMemory(address: String) {
        discoveredDevicesMap.remove(address)
        emitSortedDevices()
    }

    fun clearHistoryFromMemory() {
        discoveredDevicesMap.entries.removeAll { !it.value.isConnected && !it.value.isPaired }
        emitSortedDevices()
    }

    private fun handleClassicFound(result: ClassicScanResult) {
        nativeDeviceMap[result.address] = result.device
        val existing = discoveredDevicesMap[result.address]
        val mergedUuids = (existing?.advertisedUuids.orEmpty() + result.uuids).distinct()
        val classification = DeviceClassifier.classify(
            name = result.name,
            address = result.address,
            majorDeviceClass = result.majorDeviceClass,
            deviceClass = result.deviceClass,
            advertisedUuids = mergedUuids,
            manufacturerCompanyIds = existing?.manufacturerCompanyIds.orEmpty(),
            manufacturerNameFromGatt = existing?.gattReport?.manufacturerName
        )

        val transport = when {
            existing?.transportType == BluetoothTransportType.BLE || existing?.transportType == BluetoothTransportType.DUAL -> BluetoothTransportType.DUAL
            else -> BluetoothTransportType.CLASSIC
        }
        val status = when {
            existing?.isConnected == true -> ConnectionStatus.CONNECTED
            result.isBonded -> ConnectionStatus.PAIRED
            else -> ConnectionStatus.DISCOVERED
        }
        val batteryPct = batteryMonitor.readPlatformBatteryLevel(result.device)
        val model = (existing ?: BluetoothDeviceUiModel(
            address = result.address,
            name = result.name,
            brand = classification.brand,
            category = classification.category,
            connectionStatus = status,
            transportType = transport,
            isPaired = result.isBonded
        )).copy(
            name = if (result.name != "BT Device") result.name else existing?.name ?: result.name,
            brand = classification.brand,
            category = classification.category,
            connectionStatus = status,
            transportType = transport,
            isPaired = result.isBonded || existing?.isPaired == true,
            rssi = result.rssi ?: existing?.rssi,
            majorDeviceClass = if (result.majorDeviceClass != 0) result.majorDeviceClass else existing?.majorDeviceClass ?: 0,
            deviceClass = if (result.deviceClass != 0) result.deviceClass else existing?.deviceClass ?: 0,
            audioProfiles = (existing?.audioProfiles.orEmpty() + classification.detectedProfiles).distinct(),
            advertisedUuids = mergedUuids,
            battery = if (batteryPct != null) BatterySnapshot(batteryPct, source = "HFP_SYSTEM") else existing?.battery ?: BatterySnapshot(null),
            lastSeenAt = System.currentTimeMillis(),
            capabilityProfile = capabilityDetector.detect(
                deviceName = result.name,
                brand = classification.brand,
                category = classification.category,
                manufacturerCompanyIds = existing?.manufacturerCompanyIds.orEmpty(),
                advertisedUuids = mergedUuids,
                gattReport = existing?.gattReport,
                dbRecord = null,
                isConnected = status == ConnectionStatus.CONNECTED
            )
        )
        discoveredDevicesMap[result.address] = model
        emitSortedDevices()
        if (classification.isAudioCandidate || result.isBonded) {
            scope.launch { repository.upsertDevice(model) }
        }
    }

    private fun handleBleFound(result: BleDeviceScanData) {
        nativeDeviceMap[result.address] = result.device
        val existing = discoveredDevicesMap[result.address]
        val mergedUuids = (existing?.advertisedUuids.orEmpty() + result.serviceUuids).distinct()
        val mergedCompanyIds = (existing?.manufacturerCompanyIds.orEmpty() + result.manufacturerCompanyIds).distinct()
        val mergedMfgHex = existing?.manufacturerDataHex.orEmpty() + result.manufacturerDataHex
        val resolvedName = if (result.name != "BLE Device") result.name else existing?.name ?: result.name

        val classification = DeviceClassifier.classify(
            name = resolvedName,
            address = result.address,
            majorDeviceClass = if (result.majorDeviceClass != 0) result.majorDeviceClass else existing?.majorDeviceClass ?: 0,
            deviceClass = if (result.deviceClass != 0) result.deviceClass else existing?.deviceClass ?: 0,
            advertisedUuids = mergedUuids,
            manufacturerCompanyIds = mergedCompanyIds,
            manufacturerNameFromGatt = existing?.gattReport?.manufacturerName
        )

        val transport = when {
            existing?.transportType == BluetoothTransportType.CLASSIC || existing?.transportType == BluetoothTransportType.DUAL -> BluetoothTransportType.DUAL
            else -> BluetoothTransportType.BLE
        }
        val status = when {
            existing?.isConnected == true -> ConnectionStatus.CONNECTED
            result.isBonded -> ConnectionStatus.PAIRED
            else -> ConnectionStatus.DISCOVERED
        }

        val model = (existing ?: BluetoothDeviceUiModel(
            address = result.address,
            name = resolvedName,
            brand = classification.brand,
            category = classification.category,
            connectionStatus = status,
            transportType = transport,
            isPaired = result.isBonded
        )).copy(
            name = resolvedName,
            brand = classification.brand,
            category = classification.category,
            connectionStatus = status,
            transportType = transport,
            isPaired = result.isBonded || existing?.isPaired == true,
            rssi = result.rssi,
            txPower = result.txPower ?: existing?.txPower,
            audioProfiles = (existing?.audioProfiles.orEmpty() + classification.detectedProfiles).distinct(),
            advertisedUuids = mergedUuids,
            manufacturerCompanyIds = mergedCompanyIds,
            manufacturerDataHex = mergedMfgHex,
            lastSeenAt = System.currentTimeMillis(),
            capabilityProfile = capabilityDetector.detect(
                deviceName = resolvedName,
                brand = classification.brand,
                category = classification.category,
                manufacturerCompanyIds = mergedCompanyIds,
                advertisedUuids = mergedUuids,
                gattReport = existing?.gattReport,
                dbRecord = null,
                isConnected = status == ConnectionStatus.CONNECTED
            )
        )
        discoveredDevicesMap[result.address] = model
        emitSortedDevices()
        if (classification.isAudioCandidate || result.isBonded) {
            scope.launch { repository.upsertDevice(model) }
        }
    }

    private fun applyConnectedProfilesToMap() {
        val connectedMap = profileManager.connectedAddressesByProfile.value
        var changed = false
        discoveredDevicesMap.keys.toList().forEach { addr ->
            val current = discoveredDevicesMap[addr] ?: return@forEach
            val activeProfiles = connectedMap[addr].orEmpty()
            val shouldBeConnected = activeProfiles.isNotEmpty()
            val newStatus = when {
                shouldBeConnected -> ConnectionStatus.CONNECTED
                current.isPaired -> ConnectionStatus.PAIRED
                current.connectionStatus == ConnectionStatus.CONNECTED -> ConnectionStatus.DISCONNECTED
                else -> current.connectionStatus
            }
            val newProfiles = (current.audioProfiles + activeProfiles).distinct()
            if (newStatus != current.connectionStatus || newProfiles != current.audioProfiles) {
                discoveredDevicesMap[addr] = current.copy(
                    connectionStatus = newStatus,
                    audioProfiles = newProfiles,
                    lastConnectedAt = if (shouldBeConnected) System.currentTimeMillis() else current.lastConnectedAt
                )
                changed = true
            }
        }
        if (changed) emitSortedDevices()
    }

    private fun applyBatteryUpdate(address: String, levelPct: Int, source: String) {
        val current = discoveredDevicesMap[address] ?: return
        discoveredDevicesMap[address] = current.copy(
            battery = current.battery.copy(
                levelPct = levelPct,
                source = source,
                updatedAt = System.currentTimeMillis()
            )
        )
        emitSortedDevices()
        scope.launch {
            repository.recordBatterySample(address, current.displayName, levelPct, source)
            batteryMonitor.checkAndNotifyLowBattery(
                address,
                current.displayName,
                levelPct,
                currentSettings.lowBatteryThresholdPct,
                currentSettings.lowBatteryNotificationsEnabled
            )
        }
    }

    private fun updateAllConnectionStatesOffline() {
        discoveredDevicesMap.keys.toList().forEach { addr ->
            val d = discoveredDevicesMap[addr] ?: return@forEach
            if (d.isConnected) {
                discoveredDevicesMap[addr] = d.copy(
                    connectionStatus = if (d.isPaired) ConnectionStatus.PAIRED else ConnectionStatus.DISCONNECTED
                )
            }
        }
        emitSortedDevices()
    }

    private fun emitSortedDevices() {
        val sorted = discoveredDevicesMap.values.sortedWith(
            compareByDescending<BluetoothDeviceUiModel> { it.isConnected }
                .thenByDescending { it.isFavorite }
                .thenByDescending { it.isPaired }
                .thenByDescending { it.rssi ?: -200 }
                .thenByDescending { it.lastSeenAt }
        )
        _devices.value = sorted
    }

    private fun resolveTransport(type: Int, fallback: BluetoothTransportType?): BluetoothTransportType = when (type) {
        BluetoothDevice.DEVICE_TYPE_CLASSIC -> BluetoothTransportType.CLASSIC
        BluetoothDevice.DEVICE_TYPE_LE -> BluetoothTransportType.BLE
        BluetoothDevice.DEVICE_TYPE_DUAL -> BluetoothTransportType.DUAL
        else -> fallback ?: BluetoothTransportType.UNKNOWN
    }

    private fun isDeviceConnectedReflection(device: BluetoothDevice): Boolean {
        return try {
            val method = device.javaClass.getMethod("isConnected")
            method.invoke(device) as? Boolean ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun registerStateReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BatteryMonitor.ACTION_BATTERY_LEVEL_CHANGED)
        }
        ContextCompat.registerReceiver(context, stateReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        receiverRegistered = true
    }

    private fun getDeviceExtra(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    fun release() {
        stopScan()
        classicScanner.release()
        bleScanner.release()
        profileManager.release()
        gattInspector.closeCurrent()
        if (receiverRegistered) {
            try {
                context.unregisterReceiver(stateReceiver)
            } catch (_: IllegalArgumentException) {
            }
            receiverRegistered = false
        }
    }
}
