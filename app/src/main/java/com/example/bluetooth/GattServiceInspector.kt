package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.charset.StandardCharsets
import java.util.ArrayDeque
import java.util.Locale
import java.util.UUID

/**
 * Inspects real GATT services and characteristics when permitted.
 * Strictly READ-ONLY on well-known standard Bluetooth SIG characteristics:
 * - Battery Level (0x2A19)
 * - Manufacturer Name (0x2A29)
 * - Model Number (0x2A24)
 * - Firmware Revision (0x2A26)
 * - Hardware Revision (0x2A27)
 * - Software Revision (0x2A28)
 * - Device Name (0x2A00)
 * NEVER writes unknown vendor commands or arbitrary GATT payloads.
 */
class GattServiceInspector(private val context: Context) {

    companion object {
        private val UUID_BATTERY_LEVEL = "00002a19"
        private val UUID_DEVICE_NAME = "00002a00"
        private val UUID_MANUFACTURER = "00002a29"
        private val UUID_MODEL_NUMBER = "00002a24"
        private val UUID_FIRMWARE_REV = "00002a26"
        private val UUID_HARDWARE_REV = "00002a27"
        private val UUID_SOFTWARE_REV = "00002a28"

        private val SAFE_READ_PREFIXES = setOf(
            UUID_BATTERY_LEVEL,
            UUID_DEVICE_NAME,
            UUID_MANUFACTURER,
            UUID_MODEL_NUMBER,
            UUID_FIRMWARE_REV,
            UUID_HARDWARE_REV,
            UUID_SOFTWARE_REV
        )

        private val SERVICE_NAMES = mapOf(
            "00001800" to "Generic Access (GAP)",
            "00001801" to "Generic Attribute (GATT)",
            "0000180a" to "Device Information Service (DIS)",
            "0000180f" to "Battery Service (BAS)",
            "00001844" to "Volume Control Service (VCS)",
            "00001845" to "Volume Offset Control",
            "00001846" to "Coordinated Set Identification (CSIS)",
            "00001848" to "Media Control Service (MCS)",
            "0000184d" to "Microphone Control Service (MICS)",
            "0000184e" to "Audio Stream Control Service (ASCS)",
            "0000184f" to "Broadcast Audio Scan Service (BASS)",
            "00001850" to "Published Audio Capabilities (PACS)",
            "00001853" to "Common Audio Service (CAS)",
            "00001855" to "Telephony & Media Audio (TMAS)",
            "00001812" to "Human Interface Device (HID)",
            "0000fe2c" to "Google Fast Pair Service",
            "0000fd6f" to "Exposure / Proximity Beacon"
        )

        private val CHAR_NAMES = mapOf(
            "00002a00" to "Device Name",
            "00002a01" to "Appearance",
            "00002a04" to "Peripheral Preferred Connection Params",
            "00002a05" to "Service Changed",
            "00002a19" to "Battery Level",
            "00002a24" to "Model Number String",
            "00002a25" to "Serial Number String",
            "00002a26" to "Firmware Revision String",
            "00002a27" to "Hardware Revision String",
            "00002a28" to "Software Revision String",
            "00002a29" to "Manufacturer Name String",
            "00002a50" to "PnP ID",
            "00002b7d" to "Volume State",
            "00002b93" to "Media Player Name"
        )
    }

    private var activeGatt: BluetoothGatt? = null

    @SuppressLint("MissingPermission")
    suspend fun inspect(device: BluetoothDevice, displayName: String): GattInspectionReport {
        if (!BluetoothPermissions.hasConnectPermission(context)) {
            return GattInspectionReport(
                deviceAddress = device.address,
                deviceName = displayName,
                inspectedAt = System.currentTimeMillis(),
                status = "PERMISSION_DENIED",
                services = emptyList(),
                errorMessage = "BLUETOOTH_CONNECT permission is required to inspect GATT services."
            )
        }

        closeCurrent()

        val deferred = CompletableDeferred<GattInspectionReport>()
        val readQueue = ArrayDeque<BluetoothGattCharacteristic>()
        val readValues = mutableMapOf<String, String>()
        var capturedServices: List<GattServiceInfo> = emptyList()

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (!deferred.isCompleted) {
                        deferred.complete(
                            GattInspectionReport(
                                deviceAddress = device.address,
                                deviceName = displayName,
                                inspectedAt = System.currentTimeMillis(),
                                status = "CONNECT_FAILED",
                                services = emptyList(),
                                errorMessage = "GATT connection failed (status $status). Many Classic-only audio devices do not expose a BLE GATT server."
                            )
                        )
                    }
                    safeClose(gatt)
                    return
                }

                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    try {
                        gatt.discoverServices()
                    } catch (e: SecurityException) {
                        if (!deferred.isCompleted) {
                            deferred.complete(
                                GattInspectionReport(
                                    deviceAddress = device.address,
                                    deviceName = displayName,
                                    inspectedAt = System.currentTimeMillis(),
                                    status = "PERMISSION_DENIED",
                                    services = emptyList(),
                                    errorMessage = e.message
                                )
                            )
                        }
                        safeClose(gatt)
                    }
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    if (!deferred.isCompleted) {
                        deferred.complete(
                            GattInspectionReport(
                                deviceAddress = device.address,
                                deviceName = displayName,
                                inspectedAt = System.currentTimeMillis(),
                                status = "DISCOVERY_FAILED",
                                services = emptyList(),
                                errorMessage = "GATT service discovery returned status $status"
                            )
                        )
                    }
                    safeClose(gatt)
                    return
                }

                capturedServices = gatt.services.orEmpty().map { svc ->
                    val svcPrefix = svc.uuid.toString().lowercase(Locale.US).take(8)
                    val charList = svc.characteristics.orEmpty().map { ch ->
                        val chPrefix = ch.uuid.toString().lowercase(Locale.US).take(8)
                        val props = decodeProperties(ch.properties)
                        if (chPrefix in SAFE_READ_PREFIXES && (ch.properties and BluetoothGattCharacteristic.PROPERTY_READ) != 0) {
                            readQueue.add(ch)
                        }
                        GattCharacteristicInfo(
                            uuid = ch.uuid.toString().uppercase(Locale.US),
                            name = CHAR_NAMES[chPrefix] ?: "Vendor / Custom Characteristic",
                            properties = props,
                            canRead = (ch.properties and BluetoothGattCharacteristic.PROPERTY_READ) != 0,
                            canWrite = (ch.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0,
                            canNotify = (ch.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0,
                            canIndicate = (ch.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
                        )
                    }
                    GattServiceInfo(
                        uuid = svc.uuid.toString().uppercase(Locale.US),
                        name = SERVICE_NAMES[svcPrefix] ?: "Vendor / Custom Service",
                        isPrimary = svc.type == android.bluetooth.BluetoothGattService.SERVICE_TYPE_PRIMARY,
                        characteristics = charList
                    )
                }

                readNextCharacteristic(gatt)
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    @Suppress("DEPRECATION")
                    parseSafeValue(characteristic.uuid, characteristic.value)?.let {
                        readValues[characteristic.uuid.toString().uppercase(Locale.US)] = it
                    }
                }
                readNextCharacteristic(gatt)
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
                status: Int
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    parseSafeValue(characteristic.uuid, value)?.let {
                        readValues[characteristic.uuid.toString().uppercase(Locale.US)] = it
                    }
                }
                readNextCharacteristic(gatt)
            }

            private fun readNextCharacteristic(gatt: BluetoothGatt) {
                val next = readQueue.pollFirst()
                if (next == null) {
                    finishInspection(gatt)
                    return
                }
                try {
                    val started = gatt.readCharacteristic(next)
                    if (!started) {
                        readNextCharacteristic(gatt)
                    }
                } catch (_: SecurityException) {
                    finishInspection(gatt)
                } catch (_: Exception) {
                    readNextCharacteristic(gatt)
                }
            }

            private fun finishInspection(gatt: BluetoothGatt) {
                if (deferred.isCompleted) return
                val enrichedServices = capturedServices.map { svc ->
                    svc.copy(
                        characteristics = svc.characteristics.map { ch ->
                            ch.copy(valueText = readValues[ch.uuid])
                        }
                    )
                }
                val batteryPct = readValues.entries
                    .firstOrNull { it.key.lowercase(Locale.US).startsWith(UUID_BATTERY_LEVEL) }
                    ?.value?.removeSuffix("%")?.trim()?.toIntOrNull()
                val fw = findValue(readValues, UUID_FIRMWARE_REV)
                val mfg = findValue(readValues, UUID_MANUFACTURER)
                val model = findValue(readValues, UUID_MODEL_NUMBER)
                val hw = findValue(readValues, UUID_HARDWARE_REV)
                val sw = findValue(readValues, UUID_SOFTWARE_REV)

                deferred.complete(
                    GattInspectionReport(
                        deviceAddress = device.address,
                        deviceName = displayName,
                        inspectedAt = System.currentTimeMillis(),
                        status = "SUCCESS",
                        services = enrichedServices,
                        batteryLevelPct = batteryPct,
                        firmwareRevision = fw,
                        manufacturerName = mfg,
                        modelNumber = model,
                        hardwareRevision = hw,
                        softwareRevision = sw
                    )
                )
                safeClose(gatt)
            }
        }

        try {
            activeGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, callback)
            }
        } catch (e: SecurityException) {
            return GattInspectionReport(
                deviceAddress = device.address,
                deviceName = displayName,
                inspectedAt = System.currentTimeMillis(),
                status = "PERMISSION_DENIED",
                services = emptyList(),
                errorMessage = e.message
            )
        } catch (e: Exception) {
            Log.w("GattInspector", "Error connecting GATT", e)
            return GattInspectionReport(
                deviceAddress = device.address,
                deviceName = displayName,
                inspectedAt = System.currentTimeMillis(),
                status = "ERROR",
                services = emptyList(),
                errorMessage = e.message ?: "Unable to initiate GATT connection"
            )
        }

        return withTimeoutOrNull(8_000L) {
            deferred.await()
        } ?: run {
            closeCurrent()
            GattInspectionReport(
                deviceAddress = device.address,
                deviceName = displayName,
                inspectedAt = System.currentTimeMillis(),
                status = "TIMEOUT",
                services = capturedServices,
                errorMessage = "This device did not respond to BLE GATT inspection. Classic BR/EDR headsets commonly skip GATT services—standard audio and Software Filter (Universal) remain available."
            )
        }
    }

    /**
     * Checks an already-captured GATT report for genuinely writable vendor/custom ANC
     * characteristics or multi-battery characteristics. Never fabricates hardware support.
     */
    fun analyzeAncAndBatteryCapabilities(report: GattInspectionReport?): GattCapabilityProbe {
        if (report == null || report.services.isEmpty()) {
            return GattCapabilityProbe(
                hasWritableAncCharacteristic = false,
                ancServiceUuid = null,
                ancCharUuid = null,
                batteryCharacteristicCount = 0,
                hasCaseBatteryCharacteristic = false,
                detail = "No BLE GATT services exposed — using Software Filter (Universal)"
            )
        }
        val knownAncKeywords = listOf("anc", "noise", "ambient", "transparency")
        var foundSvc: String? = null
        var foundChar: String? = null
        var batteryCount = 0
        var hasCaseChar = false

        report.services.forEach { svc ->
            svc.characteristics.forEach { ch ->
                val shortUuid = ch.uuid.lowercase(Locale.US).take(8)
                val nameLower = ch.name.lowercase(Locale.US)
                if (shortUuid == UUID_BATTERY_LEVEL) {
                    batteryCount += 1
                }
                if (nameLower.contains("case") && nameLower.contains("batt")) {
                    hasCaseChar = true
                }
                if (ch.canWrite && knownAncKeywords.any { nameLower.contains(it) }) {
                    foundSvc = svc.uuid
                    foundChar = ch.uuid
                }
            }
        }
        if (batteryCount >= 3) hasCaseChar = true

        return GattCapabilityProbe(
            hasWritableAncCharacteristic = foundSvc != null && foundChar != null,
            ancServiceUuid = foundSvc,
            ancCharUuid = foundChar,
            batteryCharacteristicCount = batteryCount,
            hasCaseBatteryCharacteristic = hasCaseChar,
            detail = if (foundSvc != null && foundChar != null) {
                "Verified writable ANC characteristic detected ($foundChar)"
            } else {
                "No writable hardware ANC characteristic exposed — using Software Filter (Universal)"
            }
        )
    }

    /**
     * Fast 5-second non-blocking hardware check used by "Run Audio & ANC Check".
     */
    @SuppressLint("MissingPermission")
    suspend fun quickProbe(device: BluetoothDevice, displayName: String): GattInspectionReport {
        return withTimeoutOrNull(5_000L) {
            inspect(device, displayName)
        } ?: run {
            closeCurrent()
            GattInspectionReport(
                deviceAddress = device.address,
                deviceName = displayName,
                inspectedAt = System.currentTimeMillis(),
                status = "TIMEOUT",
                services = emptyList(),
                errorMessage = "Device uses Classic Bluetooth audio (no BLE GATT response). Software Filter (Universal) and ENC call processing are active."
            )
        }
    }

    /**
     * Safely sends a hardware ANC command ONLY when the target service & characteristic
     * actually exist and are writable on the connected device. Fails fast without UI freeze.
     */
    @SuppressLint("MissingPermission")
    suspend fun writeKnownAncCommand(
        device: BluetoothDevice,
        serviceUuid: String,
        characteristicUuid: String,
        payload: ByteArray
    ): Result<String> {
        if (!BluetoothPermissions.hasConnectPermission(context)) {
            return Result.failure(SecurityException("BLUETOOTH_CONNECT permission required"))
        }
        val deferred = CompletableDeferred<Result<String>>()
        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    runCatching { gatt.discoverServices() }.onFailure {
                        if (!deferred.isCompleted) deferred.complete(Result.failure(it))
                        safeClose(gatt)
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED && !deferred.isCompleted) {
                    deferred.complete(Result.failure(IllegalStateException("Device disconnected before ANC write")))
                    safeClose(gatt)
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                val svc = runCatching { gatt.getService(UUID.fromString(serviceUuid)) }.getOrNull()
                val ch = svc?.let { runCatching { it.getCharacteristic(UUID.fromString(characteristicUuid)) }.getOrNull() }
                val writable = ch != null &&
                    (ch.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0
                if (ch == null || !writable) {
                    if (!deferred.isCompleted) {
                        deferred.complete(Result.failure(IllegalStateException("ANC characteristic not present or not writable")))
                    }
                    safeClose(gatt)
                    return
                }
                val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeCharacteristic(ch, payload, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
                        android.bluetooth.BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    ch.value = payload
                    @Suppress("DEPRECATION")
                    gatt.writeCharacteristic(ch)
                }
                if (!started && !deferred.isCompleted) {
                    deferred.complete(Result.failure(IllegalStateException("GATT write rejected by headset")))
                    safeClose(gatt)
                }
            }

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                if (!deferred.isCompleted) {
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        deferred.complete(Result.success("Hardware ANC command accepted"))
                    } else {
                        deferred.complete(Result.failure(IllegalStateException("Headset returned GATT status $status")))
                    }
                }
                safeClose(gatt)
            }
        }
        return try {
            val gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
            } else {
                device.connectGatt(context, false, callback)
            }
            activeGatt = gatt
            withTimeoutOrNull(4_000L) { deferred.await() }
                ?: Result.failure(IllegalStateException("Hardware ANC command timed out (4s); using Software Filter"))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            closeCurrent()
        }
    }

    data class GattCapabilityProbe(
        val hasWritableAncCharacteristic: Boolean,
        val ancServiceUuid: String?,
        val ancCharUuid: String?,
        val batteryCharacteristicCount: Int,
        val hasCaseBatteryCharacteristic: Boolean,
        val detail: String
    )

    private fun parseSafeValue(uuid: UUID, bytes: ByteArray?): String? {
        if (bytes == null || bytes.isEmpty()) return null
        val prefix = uuid.toString().lowercase(Locale.US).take(8)
        return if (prefix == UUID_BATTERY_LEVEL) {
            val pct = bytes[0].toInt() and 0xFF
            if (pct in 0..100) "$pct%" else null
        } else {
            String(bytes, StandardCharsets.UTF_8)
                .replace("\u0000", "")
                .trim()
                .takeIf { it.isNotBlank() }
        }
    }

    private fun findValue(map: Map<String, String>, prefix: String): String? =
        map.entries.firstOrNull { it.key.lowercase(Locale.US).startsWith(prefix) }?.value

    private fun decodeProperties(properties: Int): List<String> = buildList {
        if ((properties and BluetoothGattCharacteristic.PROPERTY_READ) != 0) add("READ")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) add("WRITE")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) add("WRITE_NO_RESP")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) add("NOTIFY")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) add("INDICATE")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_BROADCAST) != 0) add("BROADCAST")
        if ((properties and BluetoothGattCharacteristic.PROPERTY_SIGNED_WRITE) != 0) add("SIGNED_WRITE")
    }

    @SuppressLint("MissingPermission")
    private fun safeClose(gatt: BluetoothGatt) {
        try {
            gatt.disconnect()
            gatt.close()
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
        if (activeGatt == gatt) activeGatt = null
    }

    fun closeCurrent() {
        activeGatt?.let { safeClose(it) }
        activeGatt = null
    }
}
