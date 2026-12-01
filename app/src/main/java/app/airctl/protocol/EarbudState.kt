package app.airctl.protocol

/** Everything the UI shows, built only from packets confirmed in docs/PROTOCOL.md. */
data class EarbudState(
    val left: Battery? = null,
    val right: Battery? = null,
    val case: Battery? = null,
    val anc: Anc? = null,
    val eqPreset: Int? = null,
    val eqPresets: List<Int> = emptyList(),
    /** Stored levels of the custom EQ (0x0D): bass to treble, each -3..+3. */
    val eqCustom: Pair<Int, Int>? = null,
    val gestures: List<Gesture> = emptyList(),
    /** Allowed actions per (side, tap): bit n set = action n allowed. */
    val gestureCaps: Map<Pair<Int, Int>, Long> = emptyMap(),
    val batteryProtect: Boolean? = null,
    val devices: List<PairedDevice> = emptyList(),
    val firmware: String? = null,
    val leftStatus: BudStatus? = null,
    val rightStatus: BudStatus? = null,
    /** Serial number (0x0302, ASCII); character 10 is the colour code. */
    val serial: String? = null,
    /** Case lid open (0x030A response / 0x03D4 notification: `case-battery lid`). */
    val caseOpen: Boolean? = null,
    /** Wear detection: pause when an earbud is taken out (0x0188). */
    val wearDetect: Boolean? = null,
    /** Usage since the microphone mesh was last cleaned, in 10-minute units (0x035F). */
    val meshUnits: Int? = null,
    /** Multipoint: several source devices connected at once (0x0362). */
    val multipoint: Boolean? = null,
) {
    /** A bud sits in the case, so the case value the earbuds report is current. */
    val caseLive get() = leftStatus?.inCase == true || rightStatus?.inCase == true

    fun apply(p: Packet): EarbudState {
        if (p.vendor != Gaia.VENDOR_LIBRATONE) return this
        if (p.type != Gaia.Type.RESPONSE && p.type != Gaia.Type.NOTIFICATION) return this
        val b = p.payload.map { it.u() }
        return when (p.v2) {
            // A running bud cannot report 0 % (it would be off). S25 2026-12-01: "00 64 00" between 100 % frames, case
            // 0 % in the same frame: the whole frame is a glitch for the bud and the case, keep the previous values
            0x0303 -> if (b.size == 3) {
                val glitch = b[0] and 0x7F == 0 || b[1] and 0x7F == 0
                copy(
                    left = if (b[0] and 0x7F == 0) left else Battery.of(b[0]),
                    right = if (b[1] and 0x7F == 0) right else Battery.of(b[1]),
                    case = if (glitch) case else Battery.of(b[2]),
                )
            } else this
            0x01A0, 0x03F7 -> if (b.size >= 4) copy(anc = Anc(b[0], b[3])) else this
            // AIR+ 3: `preset bass treble ?? ??`, bass/treble signed
            0x0184 -> if (b.size >= 3) copy(eqPreset = b[0], eqCustom = b[1].toByte().toInt() to b[2].toByte().toInt())
                else if (b.isNotEmpty()) copy(eqPreset = b[0]) else this
            0x0305 -> copy(eqPresets = b)
            0x01A1 -> if (b.size % 3 == 0) copy(gestures = b.chunked(3).map { (s, t, a) -> Gesture(s, t, a) }) else this
            0x033B -> if (b.size % 6 == 0) copy(gestureCaps = b.chunked(6).associate { c ->
                (c[0] to c[1]) to ((c[2].toLong() shl 24) or (c[3].toLong() shl 16) or (c[4].toLong() shl 8) or c[5].toLong())
            }) else this
            0x01A6 -> if (b.size == 1) copy(batteryProtect = b[0] == 1) else this
            0x0302 -> if (b.isNotEmpty()) copy(serial = String(ByteArray(b.size) { b[it].toByte() }, Charsets.US_ASCII).trim()) else this
            // `case-battery lid`: the case value is live here (lid event)
            0x030A, 0x03D4 -> if (b.size >= 2) copy(case = Battery.of(b[0]), caseOpen = b[1] == 1) else this
            0x0188 -> if (b.size == 1) copy(wearDetect = b[0] == 1) else this
            0x035F -> if (b.size >= 2) copy(meshUnits = (b[0] shl 8) or b[1]) else this
            0x0362 -> if (b.size == 1) copy(multipoint = b[0] == 1) else this
            0x0344 -> parseDevices(b)?.let { copy(devices = it) } ?: this
            // Wear state: groups of `side hi lo`, side 01 = right, anything else = left
            0x0304, 0x03D3 -> if (b.size % 3 == 0 && b.isNotEmpty()) b.chunked(3).fold(this) { st, (side, hi, lo) ->
                val bud = BudStatus((hi shl 8) or lo)
                if (side == 0x01) st.copy(rightStatus = bud) else st.copy(leftStatus = bud)
            } else this
            0x0301 -> if (b.size >= 12) copy(firmware = "L ${b.u16(2)} · R ${b.u16(6)} · Case ${b.u16(10)}") else this
            else -> this
        }
    }

    private fun List<Int>.u16(i: Int) = (this[i] shl 8) or this[i + 1]

    /** `00 { len name mac[6] state color }*`, len counts name + 8. */
    private fun parseDevices(b: List<Int>): List<PairedDevice>? {
        val out = mutableListOf<PairedDevice>()
        var i = 1
        while (i < b.size) {
            val len = b[i]
            if (len < 8 || i + 1 + len > b.size) return null
            val e = b.subList(i + 1, i + 1 + len)
            val nameLen = len - 8
            val name = String(ByteArray(nameLen) { e[it].toByte() }, Charsets.UTF_8)
            val mac = e.subList(nameLen, nameLen + 6).joinToString(":") { "%02X".format(it) }
            out += PairedDevice(name, mac, e[len - 2], e[len - 1])
            i += 1 + len
        }
        return out
    }
}

/** Colour from the serial number, as the official app does (digit at index 10; shortcut: only the 4 AIR+ 3 colours). */
/** Bud firmware for the status line: one number when both buds match, else both ("277", "L 277 / R 276"). */
val EarbudState.firmwareShort: String?
    get() {
        val m = Regex("""L (\d+) · R (\d+)""").find(firmware ?: return null) ?: return null
        val (l, r) = m.destructured
        return if (l == r) l else "L $l / R $r"
    }

val EarbudState.color: String?
    get() = when (serial?.getOrNull(10)) { '4' -> "green"; '5' -> "white"; '6' -> "black"; '7' -> "pink"; else -> null }

/**
 * Name of the product picture for the current state, following the official app's rules
 * (missing bud greyed out, bud in open or closed case, closed case when not connected).
 */
fun EarbudState.heroImage(connected: Boolean): String {
    val closed = caseOpen == false
    val l = leftStatus?.inCase == true
    val r = rightStatus?.inCase == true
    return when {
        !connected -> "caseclose"
        left == null && right != null -> "lostl"
        right == null && left != null -> "lostr"
        l && r -> if (closed) "caseclose" else "caseopen"
        l -> if (closed) "lincaseclose" else "lincase"
        r -> if (closed) "rincaseclose" else "rincase"
        else -> "master"
    }
}

/** Hours since the mesh was last cleaned; the official app reminds at 240 h. */
val EarbudState.meshHours: Int? get() = meshUnits?.let { it * 10 / 60 }
const val MESH_REMIND_HOURS = 240

data class Battery(val percent: Int, val charging: Boolean) {
    companion object {
        fun of(v: Int) = Battery(v and 0x7F, v and 0x80 != 0)
    }
}

/** Earbud status bits as decoded by the official app (LSSDPNode.setAirStatus). */
data class BudStatus(val bits: Int) {
    val inEar get() = bits and 0x2000 != 0
    val inCase get() = bits and 0x1000 != 0
    val playing get() = bits and 0x0200 != 0
    /** This earbud holds the link to the phone. */
    val primary get() = bits and 0x0008 != 0
    val label get() = when { inEar -> "im Ohr"; inCase -> "im Case"; else -> "draußen" }
}

data class Anc(val mode: Int, val level: Int) {
    /** The earbuds have no off mode (mode 00 is acknowledged but ignored), so "0 %" is ANC at strength 0. */
    val off get() = mode == Codes.ANC_ON && level == 0
    val label get() = if (off) "0 %" else Codes.ancModes[mode] ?: "Modus $mode"
}

data class Gesture(val side: Int, val tap: Int, val action: Int)

/** state: 1 = not connected, 2 = connected, 3 = connected and active. color: LED colour index 1..4. */
data class PairedDevice(val name: String, val mac: String, val state: Int, val color: Int)

/** Codes confirmed in the capture. */
object Codes {
    const val ANC_TRANSPARENT = 0x01
    const val ANC_ON = 0x03
    const val ANC_SPORT = 0x06
    const val ANC_AUTO = 0x07 // adaptive; confirmed accepted and reported on the S25
    val ancModes = linkedMapOf(ANC_TRANSPARENT to "Transparenz", ANC_ON to "Geräuschreduzierung", ANC_AUTO to "Auto", ANC_SPORT to "Sport")
    const val EQ_CUSTOM = 0x0D
    val eqPresets = linkedMapOf(0x00 to "Natürlich", 0x09 to "Kräftiger Bass", 0x0A to "Klarer Gesang", EQ_CUSTOM to "Eigener EQ")
    // IDs from the official app's gesture enum; 02/04/05/06/14 also seen in the capture
    val gestureActions = linkedMapOf(
        0x02 to "Play/Pause", 0x05 to "Vorheriger Titel", 0x06 to "Nächster Titel",
        0x03 to "Lautstärke +", 0x04 to "Lautstärke −", 0x07 to "Sprachassistent", 0x0D to "Gerät wechseln",
        0x11 to "Modus Transparenz ↔︎ ANC", 0x14 to "Modus ANC ↔︎ Sport", 0x10 to "Modus Sport ↔︎ Transparenz",
        0x13 to "Modus Transparenz ↔︎ ANC ↔︎ Sport", 0x01 to "Aus",
    )

    /** Actions allowed for this key; all known ones if the earbuds did not report capabilities. */
    fun actionsFor(caps: Long?): Map<Int, String> =
        if (caps == null) gestureActions else gestureActions.filterKeys { caps shr it and 1L == 1L }
}

/** Write commands with confirmed payloads: v2 number to payload. */
object Setters {
    fun anc(mode: Int, level: Int) = 0x0120 to byteArrayOf(mode.toByte(), 0, 0, level.coerceIn(0, 100).toByte(), 0x64)
    fun eq(preset: Int) = 0x0104 to byteArrayOf(preset.toByte())
    /** Custom EQ: `0D bass treble`, levels -3..+3 (official app: SoundEffectSettingActivity). */
    fun eqCustom(bass: Int, treble: Int) =
        0x0104 to byteArrayOf(Codes.EQ_CUSTOM.toByte(), bass.coerceIn(-3, 3).toByte(), treble.coerceIn(-3, 3).toByte())
    fun gesture(g: Gesture) = 0x0121 to byteArrayOf(g.side.toByte(), g.tap.toByte(), g.action.toByte())
    fun batteryProtect(on: Boolean) = 0x0126 to byteArrayOf(if (on) 1 else 0)
    fun wearDetect(on: Boolean) = 0x0108 to byteArrayOf(if (on) 1 else 0)
    fun meshReset() = 0x035E to ByteArray(0)
    fun multipoint(on: Boolean) = 0x0361 to byteArrayOf(if (on) 1 else 0)

    /** GET that reads a SET's result back (bit 7 pairs only in the 0x01xx block), or null if none is known. */
    fun readBack(set: Int): Int? = when {
        set in 0x0100..0x017F -> set or 0x80
        set == 0x0361 -> 0x0362
        set == 0x035E -> 0x035F
        else -> null
    }
    fun switchDevice(mac: String) = 0x0345 to parseHex(mac.replace(":", ""))
    /** Case LED colour per device: always the full list `{MAC color}*` (as in the capture). */
    fun deviceColors(devices: List<PairedDevice>) =
        0x0351 to devices.flatMap { parseHex(it.mac.replace(":", "")).toList() + it.color.toByte() }.toByteArray()
    /** Earbuds forget the device (it must be paired again). Unblocked on the user's request, 2026-11-30. */
    fun removeDevice(mac: String) = 0x0343 to parseHex(mac.replace(":", ""))
}
