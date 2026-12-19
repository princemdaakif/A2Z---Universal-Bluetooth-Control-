package com.example.bluetooth

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticReportExporter {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US)

    fun buildTextReport(report: DiagnosticReport): String = buildString {
        val d = report.device
        appendLine("==============================================")
        appendLine(" A2Z AUDIO BY AAKIF — BLUETOOTH DIAGNOSTIC REPORT")
        appendLine("==============================================")
        appendLine("Generated     : ${dateFmt.format(Date(report.generatedAt))}")
        appendLine("App Version   : ${report.appVersion}")
        appendLine("Android OS    : ${report.androidVersion} (API ${report.sdkInt})")
        appendLine("BT Enabled    : ${report.bluetoothEnabled}")
        appendLine("Audio Route   : ${report.activeAudioRoute}")
        appendLine()
        appendLine("--- DEVICE IDENTITY ---")
        appendLine("Display Name  : ${d.displayName}")
        appendLine("Raw Name      : ${d.name}")
        appendLine("Brand         : ${d.brand}")
        appendLine("Category      : ${d.category.label}")
        appendLine("BT Address    : ${if (d.isAddressMasked) "Restricted by OS" else d.address}")
        appendLine("Status        : ${d.connectionStatus.label}")
        appendLine("Paired        : ${d.isPaired}")
        appendLine("Transport     : ${d.transportType.label}")
        appendLine("RSSI          : ${d.rssi?.let { "$it dBm" } ?: "N/A"}")
        appendLine("Major Class   : ${DeviceClassifier.describeMajorDeviceClass(d.majorDeviceClass)}")
        appendLine("Device Class  : ${DeviceClassifier.describeDeviceClass(d.deviceClass)}")
        appendLine("Profiles      : ${d.audioProfiles.ifEmpty { listOf("None exposed") }.joinToString(", ")}")
        appendLine("Battery       : ${d.battery.levelPct?.let { "$it% (${d.battery.source})" } ?: "N/A"}")
        appendLine("Left / Right  : ${d.battery.leftPct?.let { "$it%" } ?: "N/A"} / ${d.battery.rightPct?.let { "$it%" } ?: "N/A"}")
        appendLine("Charging Case : ${d.battery.casePct?.let { "$it%" } ?: "N/A"}")
        appendLine()
        appendLine("--- CAPABILITY MODULE ---")
        d.capabilityProfile?.let { cap ->
            appendLine("Plugin Module : ${cap.moduleName} (${cap.moduleId})")
            appendLine("Apple Std Only: ${cap.isAppleStandardOnly}")
            appendLine("Firmware      : ${cap.firmwareVersion ?: "N/A"}")
            appendLine("Manufacturer  : ${cap.manufacturerName ?: "N/A"}")
            appendLine("Model Number  : ${cap.modelNumber ?: "N/A"}")
            cap.items.forEach { item ->
                val stateLabel = if (item.state == FeatureSupportState.SUPPORTED_VERIFIED) "SUPPORTED" else "NOT SUPPORTED"
                appendLine("  - ${item.feature.title}: $stateLabel (${item.source})")
            }
        } ?: appendLine("No capability profile evaluated yet.")
        appendLine()
        appendLine("--- GATT INSPECTION ---")
        val gatt = d.gattReport
        if (gatt == null) {
            appendLine("No GATT inspection executed yet.")
        } else {
            appendLine("Status        : ${gatt.status}")
            appendLine("Inspected At  : ${dateFmt.format(Date(gatt.inspectedAt))}")
            gatt.errorMessage?.let { appendLine("Note          : $it") }
            gatt.services.forEach { svc ->
                appendLine()
                appendLine("[SERVICE] ${svc.name} (${svc.uuid})")
                svc.characteristics.forEach { ch ->
                    appendLine("  • ${ch.name} (${ch.uuid})")
                    appendLine("    Props: ${ch.properties.joinToString(", ").ifBlank { "NONE" }}")
                    ch.valueText?.let { appendLine("    Value: $it") }
                }
            }
        }
        appendLine()
        appendLine("--- PERMISSIONS ---")
        report.permissionsSummary.forEach { (perm, granted) ->
            appendLine("  - $perm: ${if (granted) "GRANTED" else "DENIED"}")
        }
    }

    fun buildJsonReport(report: DiagnosticReport): String {
        val d = report.device
        val root = JSONObject().apply {
            put("generatedAt", dateFmt.format(Date(report.generatedAt)))
            put("appVersion", report.appVersion)
            put("androidVersion", report.androidVersion)
            put("sdkInt", report.sdkInt)
            put("bluetoothEnabled", report.bluetoothEnabled)
            put("activeAudioRoute", report.activeAudioRoute)
            put("device", JSONObject().apply {
                put("displayName", d.displayName)
                put("rawName", d.name)
                put("brand", d.brand)
                put("category", d.category.label)
                put("address", if (d.isAddressMasked) "RESTRICTED" else d.address)
                put("status", d.connectionStatus.label)
                put("paired", d.isPaired)
                put("transport", d.transportType.label)
                put("rssi", d.rssi ?: JSONObject.NULL)
                put("majorClass", DeviceClassifier.describeMajorDeviceClass(d.majorDeviceClass))
                put("deviceClass", DeviceClassifier.describeDeviceClass(d.deviceClass))
                put("profiles", JSONArray(d.audioProfiles))
                put("batteryPct", d.battery.levelPct ?: JSONObject.NULL)
                put("batterySource", d.battery.source)
                put("leftBatteryPct", d.battery.leftPct ?: JSONObject.NULL)
                put("rightBatteryPct", d.battery.rightPct ?: JSONObject.NULL)
                put("caseBatteryPct", d.battery.casePct ?: JSONObject.NULL)
            })
            d.gattReport?.let { gatt ->
                put("gattInspection", JSONObject().apply {
                    put("status", gatt.status)
                    put("errorMessage", gatt.errorMessage ?: JSONObject.NULL)
                    put("firmwareRevision", gatt.firmwareRevision ?: JSONObject.NULL)
                    put("manufacturerName", gatt.manufacturerName ?: JSONObject.NULL)
                    put("modelNumber", gatt.modelNumber ?: JSONObject.NULL)
                    val svcArr = JSONArray()
                    gatt.services.forEach { svc ->
                        svcArr.put(JSONObject().apply {
                            put("uuid", svc.uuid)
                            put("name", svc.name)
                            put("primary", svc.isPrimary)
                            val chArr = JSONArray()
                            svc.characteristics.forEach { ch ->
                                chArr.put(JSONObject().apply {
                                    put("uuid", ch.uuid)
                                    put("name", ch.name)
                                    put("properties", JSONArray(ch.properties))
                                    put("canRead", ch.canRead)
                                    put("canWrite", ch.canWrite)
                                    put("canNotify", ch.canNotify)
                                    put("canIndicate", ch.canIndicate)
                                    put("value", ch.valueText ?: JSONObject.NULL)
                                })
                            }
                            put("characteristics", chArr)
                        })
                    }
                    put("services", svcArr)
                })
            }
            put("permissions", JSONObject().apply {
                report.permissionsSummary.forEach { (k, v) -> put(k, v) }
            })
        }
        return root.toString(2)
    }

    fun shareReport(context: Context, report: DiagnosticReport, asJson: Boolean): Result<Unit> {
        return try {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeName = report.device.displayName
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                .take(28)
                .ifBlank { "bt_device" }
            val ext = if (asJson) "json" else "txt"
            val file = File(reportsDir, "a2z_audio_diagnostic_${safeName}.$ext")
            val content = if (asJson) buildJsonReport(report) else buildTextReport(report)
            file.writeText(content)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val mimeType = if (asJson) "application/json" else "text/plain"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "A2Z Audio by Aakif Diagnostic Report - ${report.device.displayName}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Export Diagnostic Report").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
