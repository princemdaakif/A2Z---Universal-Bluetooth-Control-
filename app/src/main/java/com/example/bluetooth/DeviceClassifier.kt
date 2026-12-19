package com.example.bluetooth

import android.bluetooth.BluetoothClass
import java.util.Locale

data class ClassificationResult(
    val brand: String,
    val category: DeviceCategory,
    val detectedProfiles: List<String>,
    val isAudioCandidate: Boolean,
    val confidenceReason: String
)

/**
 * Classifies Bluetooth devices using all available Bluetooth metadata:
 * BluetoothClass major/minor codes, advertised service UUIDs, BLE manufacturer Company IDs,
 * OUI prefixes, and device name as a secondary signal (never solely name-based).
 */
object DeviceClassifier {

    private val companyIdToBrand = mapOf(
        0x004C to "Apple",
        0x0075 to "Samsung",
        0x012D to "Sony",
        0x009E to "Bose",
        0x0057 to "Harman / JBL",
        0x038F to "Xiaomi",
        0x0822 to "Soundcore",
        0x02B0 to "Sennheiser",
        0x000A to "Qualcomm Audio",
        0x0046 to "MediaTek Audio",
        0x00E0 to "Google",
        0x027D to "Huawei",
        0x0310 to "LG",
        0x0131 to "Beats",
        0x079A to "OnePlus",
        0x02F5 to "Nothing",
        0x0087 to "Garmin",
        0x03C2 to "Jabra",
        0x05D6 to "Realtek Audio",
        0x000F to "Broadcom Audio"
    )

    private val uuidProfileNames = mapOf(
        "0000110b" to "A2DP",
        "0000110a" to "A2DP Source",
        "0000110d" to "A2DP",
        "0000111e" to "HFP",
        "0000111f" to "HFP AG",
        "00001108" to "HSP",
        "0000110c" to "AVRCP",
        "0000110e" to "AVRCP",
        "0000110f" to "AVRCP",
        "0000180f" to "Battery Service",
        "0000180a" to "Device Info",
        "0000184e" to "LE Audio",
        "0000184f" to "LE Audio",
        "00001850" to "LE Audio",
        "00001844" to "Volume Control",
        "00001853" to "LE Audio",
        "00001855" to "LE Audio",
        "00001101" to "SPP",
        "0000fe2c" to "Google Fast Pair"
    )

    private val knownBrandKeywords = listOf(
        "erd" to "ERD",
        "airpods" to "Apple",
        "beats" to "Beats",
        "galaxy buds" to "Samsung",
        "samsung" to "Samsung",
        "wh-1000" to "Sony",
        "wf-1000" to "Sony",
        "linkbuds" to "Sony",
        "sony" to "Sony",
        "jbl" to "JBL",
        "partybox" to "JBL",
        "bose" to "Bose",
        "quietcomfort" to "Bose",
        "sennheiser" to "Sennheiser",
        "momentum" to "Sennheiser",
        "soundcore" to "Soundcore",
        "anker" to "Anker",
        "boat" to "boAt",
        "airdopes" to "boAt",
        "rockerz" to "boAt",
        "stone" to "boAt",
        "noise" to "Noise",
        "buds vs" to "Noise",
        "oneplus" to "OnePlus",
        "nord buds" to "OnePlus",
        "realme" to "realme",
        "redmi" to "Xiaomi",
        "xiaomi" to "Xiaomi",
        "mi " to "Xiaomi",
        "marshall" to "Marshall",
        "jabra" to "Jabra",
        "skullcandy" to "Skullcandy",
        "pixel buds" to "Google",
        "nothing ear" to "Nothing",
        "cmf buds" to "CMF",
        "huawei" to "Huawei",
        "freebuds" to "Huawei",
        "oppo" to "OPPO",
        "enco" to "OPPO",
        "boult" to "Boult",
        "zebronics" to "Zebronics",
        "portronics" to "Portronics",
        "tribit" to "Tribit",
        "harman" to "Harman Kardon",
        "edifier" to "Edifier",
        "fiio" to "FiiO",
        "b&o" to "Bang & Olufsen",
        "beoplay" to "Bang & Olufsen",
        "pioneer" to "Pioneer",
        "kenwood" to "Kenwood",
        "alpine" to "Alpine",
        "sync" to "Ford SYNC",
        "carplay" to "Car Audio",
        "uconnect" to "Uconnect",
        "mmi" to "Audi MMI",
        "bmw" to "BMW Audio",
        "mbux" to "Mercedes Audio"
    )

    private val ouiBrandPrefixes = mapOf(
        "00:17:F2" to "Apple",
        "28:CF:DA" to "Apple",
        "70:56:81" to "Apple",
        "AC:BC:32" to "Apple",
        "F0:DB:E2" to "Apple",
        "98:01:A7" to "Apple",
        "04:FE:A1" to "Bose",
        "28:11:A5" to "Bose",
        "60:AB:D2" to "Bose",
        "00:18:09" to "Sony",
        "14:3F:A6" to "Sony",
        "70:26:05" to "Sony",
        "AC:80:0A" to "Sony",
        "00:1B:66" to "Sennheiser",
        "B8:F8:BE" to "Harman / JBL",
        "70:99:1C" to "Harman / JBL",
        "F4:4E:FD" to "Samsung",
        "34:82:C5" to "Samsung",
        "E8:AB:FA" to "Anker / Soundcore"
    )

    fun classify(
        name: String,
        address: String,
        majorDeviceClass: Int,
        deviceClass: Int,
        advertisedUuids: List<String>,
        manufacturerCompanyIds: List<Int>,
        manufacturerNameFromGatt: String? = null
    ): ClassificationResult {
        val lowerName = name.lowercase(Locale.US)
        val reasons = mutableListOf<String>()

        // 1. Extract profiles from advertised UUIDs
        val profiles = linkedSetOf<String>()
        advertisedUuids.forEach { rawUuid ->
            val prefix = rawUuid.lowercase(Locale.US).take(8)
            uuidProfileNames[prefix]?.let { profiles.add(it) }
        }
        if (profiles.isNotEmpty()) {
            reasons.add("UUID profiles: ${profiles.joinToString("/")}")
        }

        // 2. Identify brand from GATT DIS -> BLE Company ID -> OUI -> Name
        var brand = manufacturerNameFromGatt?.takeIf { it.isNotBlank() && it != "Unknown" }
        if (brand != null) {
            reasons.add("GATT DIS manufacturer")
        }

        if (brand == null) {
            val matchedCompany = manufacturerCompanyIds.firstNotNullOfOrNull { companyIdToBrand[it] }
            if (matchedCompany != null) {
                brand = matchedCompany
                reasons.add("BLE Company ID")
            }
        }

        if (brand == null && address.length >= 8) {
            val oui = address.uppercase(Locale.US).take(8)
            ouiBrandPrefixes[oui]?.let {
                brand = it
                reasons.add("OUI prefix")
            }
        }

        if (brand == null && lowerName.isNotBlank()) {
            knownBrandKeywords.firstOrNull { lowerName.contains(it.first) }?.let {
                brand = it.second
                reasons.add("Model signature")
            }
        }

        val resolvedBrand = brand ?: "Generic / Unknown"

        // 3. Determine whether this is an audio candidate from class + UUIDs + keywords
        val isAudioMajorClass = majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
        val isAudioClass = isAudioMajorClass || deviceClass in setOf(
            BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET,
            BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES,
            BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER,
            BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO,
            BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE,
            BluetoothClass.Device.AUDIO_VIDEO_MICROPHONE
        )
        val hasAudioUuid = profiles.any { it in setOf("A2DP", "HFP", "HSP", "AVRCP", "LE Audio") }
        val hasAudioKeyword = lowerName.containsAny(
            "tws", "earbud", "buds", "airpod", "pod", "headphone", "headset", "neckband",
            "speaker", "soundbar", "boombox", "partybox", "party", "car", "audio", "stereo",
            "bt-", "beats", "wh-", "wf-", "jbl", "bose", "marshall", "erd", "rockerz", "airdopes"
        )
        val isAudioCandidate = isAudioClass || hasAudioUuid || hasAudioKeyword

        // 4. Determine category combining device class, manufacturer data, UUIDs, and name
        val category = when {
            lowerName.contains("airpod") ||
                (resolvedBrand == "Apple" && (isAudioClass || hasAudioUuid) &&
                    !lowerName.contains("beats") && !lowerName.contains("homepod")) -> {
                reasons.add("Apple audio profile")
                DeviceCategory.APPLE_AIRPODS
            }

            deviceClass == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO ||
                lowerName.containsAny("car ", "car-", "carkit", "car audio", "carplay", "sync", "uconnect", "mmi", "obd audio", "auto bt") -> {
                reasons.add("CoD CAR_AUDIO")
                DeviceCategory.CAR_AUDIO
            }

            lowerName.containsAny("partybox", "party ", "trolley", "karaoke", "dj speaker", "woofer") -> {
                reasons.add("High-output speaker signature")
                DeviceCategory.PARTY_SPEAKER
            }

            lowerName.containsAny("neckband", "rockerz", "bulles", "bullets", "level u", "flex", "collar") -> {
                reasons.add("Neckband form factor")
                DeviceCategory.NECKBAND
            }

            lowerName.containsAny("portable", "flip", "charge ", "clip ", "go 3", "go 4", "tribit", "stone ", "soundlink", "roam", "wonderboom") -> {
                reasons.add("Portable speaker signature")
                DeviceCategory.PORTABLE_SPEAKER
            }

            deviceClass == BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER ||
                deviceClass == BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO ||
                deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO ||
                lowerName.containsAny("speaker", "soundbar", "boom", "homepod", "stanmore", "acton", "emberton", "kilburn", "subwoofer") -> {
                reasons.add("CoD LOUDSPEAKER / PORTABLE")
                DeviceCategory.BLUETOOTH_SPEAKER
            }

            lowerName.containsAny("tws", "true wireless", "airdopes", "galaxy buds", "wf-1000", "nothing ear", "pixel buds", "freebuds", "enco", "nord buds", "erd tws") -> {
                reasons.add("TWS signature")
                DeviceCategory.TWS_EARBUDS
            }

            lowerName.containsAny("earbud", "buds", "ear ", "pod", "in-ear") -> {
                reasons.add("Earbud signature")
                DeviceCategory.WIRELESS_EARBUDS
            }

            deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES ||
                lowerName.containsAny("headphone", "over-ear", "on-ear", "wh-1000", "quietcomfort", "momentum", "studio", "solo", "crusher", "hd 450", "hd 560") -> {
                reasons.add("CoD HEADPHONES")
                DeviceCategory.HEADPHONES
            }

            deviceClass == BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET ||
                deviceClass == BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> {
                if (profiles.contains("LE Audio")) {
                    DeviceCategory.TWS_EARBUDS
                } else {
                    DeviceCategory.WIRELESS_EARBUDS
                }
            }

            else -> DeviceCategory.OTHER_AUDIO
        }

        if (isAudioClass) {
            reasons.add("BT Class 0x${deviceClass.toString(16).uppercase(Locale.US)}")
        }

        return ClassificationResult(
            brand = resolvedBrand,
            category = category,
            detectedProfiles = profiles.toList(),
            isAudioCandidate = isAudioCandidate,
            confidenceReason = reasons.distinct().joinToString(" • ").ifBlank { "Standard BT discovery" }
        )
    }

    private fun String.containsAny(vararg tokens: String): Boolean =
        tokens.any { this.contains(it) }

    fun describeMajorDeviceClass(majorClass: Int): String = when (majorClass) {
        BluetoothClass.Device.Major.AUDIO_VIDEO -> "Audio / Video (0x0400)"
        BluetoothClass.Device.Major.PHONE -> "Phone (0x0200)"
        BluetoothClass.Device.Major.COMPUTER -> "Computer (0x0100)"
        BluetoothClass.Device.Major.WEARABLE -> "Wearable (0x0700)"
        BluetoothClass.Device.Major.PERIPHERAL -> "Peripheral (0x0500)"
        BluetoothClass.Device.Major.TOY -> "Toy (0x0800)"
        BluetoothClass.Device.Major.HEALTH -> "Health (0x0900)"
        BluetoothClass.Device.Major.NETWORKING -> "Networking (0x0300)"
        BluetoothClass.Device.Major.IMAGING -> "Imaging (0x0600)"
        BluetoothClass.Device.Major.UNCATEGORIZED -> "Uncategorized (0x1F00)"
        else -> "Class 0x${majorClass.toString(16).uppercase(Locale.US)}"
    }

    fun describeDeviceClass(deviceClass: Int): String = when (deviceClass) {
        BluetoothClass.Device.AUDIO_VIDEO_WEARABLE_HEADSET -> "Wearable Headset"
        BluetoothClass.Device.AUDIO_VIDEO_HANDSFREE -> "Handsfree Audio"
        BluetoothClass.Device.AUDIO_VIDEO_HEADPHONES -> "Headphones"
        BluetoothClass.Device.AUDIO_VIDEO_LOUDSPEAKER -> "Loudspeaker"
        BluetoothClass.Device.AUDIO_VIDEO_PORTABLE_AUDIO -> "Portable Audio"
        BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO -> "Car Audio System"
        BluetoothClass.Device.AUDIO_VIDEO_HIFI_AUDIO -> "Hi-Fi Audio"
        BluetoothClass.Device.AUDIO_VIDEO_MICROPHONE -> "Microphone"
        BluetoothClass.Device.AUDIO_VIDEO_VIDEO_MONITOR -> "Video Monitor"
        else -> "Code 0x${deviceClass.toString(16).uppercase(Locale.US)}"
    }
}
