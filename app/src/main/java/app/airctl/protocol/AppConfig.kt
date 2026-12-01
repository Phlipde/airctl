package app.airctl.protocol

/**
 * Exported settings (PRD Phase 2): app switches, local device names/types and the earbud settings with a confirmed SET.
 * Text format, one `key=value` per line after the header `airctl-config <version>`; unknown keys are skipped.
 */
data class AppConfig(
    val background: Boolean? = null,
    val notification: Boolean? = null,
    val batterySaver: Boolean? = null,
    val devices: Map<String, DeviceMeta> = emptyMap(),
    val anc: Anc? = null,
    val eqPreset: Int? = null,
    val gestures: List<Gesture> = emptyList(),
    val wearDetect: Boolean? = null,
    val batteryProtect: Boolean? = null,
) {
    fun encode(): String = buildList {
        add("$HEADER $VERSION")
        background?.let { add("app.background=$it") }
        notification?.let { add("app.notification=$it") }
        batterySaver?.let { add("app.batterySaver=$it") }
        DeviceMeta.encode(devices).lines().filter { it.isNotBlank() }.forEach { add("device=$it") }
        anc?.let { add("earbuds.anc=${it.mode},${it.level}") }
        eqPreset?.let { add("earbuds.eq=$it") }
        gestures.forEach { add("earbuds.gesture=${it.side},${it.tap},${it.action}") }
        wearDetect?.let { add("earbuds.wearDetect=$it") }
        batteryProtect?.let { add("earbuds.batteryProtect=$it") }
    }.joinToString("\n", postfix = "\n")

    /** Lines for the import preview. */
    fun summary(): List<String> = buildList {
        if (background != null || notification != null || batterySaver != null) add("App-Schalter (Hintergrund, Benachrichtigung, akkuschonend)")
        if (devices.isNotEmpty()) add("Namen/Typen für ${devices.size} Gerät(e)")
        anc?.let { add("Geräuschsteuerung: ${it.label}" + if (it.mode == Codes.ANC_ON && !it.off) " ${it.level} %" else "") }
        eqPreset?.let { add("Klang: ${Codes.eqPresets[it] ?: "0x%02X".format(it)}") }
        if (gestures.isNotEmpty()) add("Touch-Steuerung (${gestures.size} Gesten)")
        wearDetect?.let { add("Trageerkennung: ${if (it) "an" else "aus"}") }
        batteryProtect?.let { add("Optimiertes Laden: ${if (it) "an" else "aus"}") }
    }

    companion object {
        const val HEADER = "airctl-config"
        const val VERSION = 1

        /** Null if the text is no config or from a newer app version. */
        fun decode(text: String): AppConfig? {
            val lines = text.lines().map { it.trimEnd('\r') }
            val version = lines.firstOrNull()?.removePrefix("$HEADER ")?.toIntOrNull()
            if (!lines.first().startsWith(HEADER) || version == null || version > VERSION) return null
            var c = AppConfig()
            val devices = mutableListOf<String>()
            for (line in lines.drop(1)) {
                val (key, value) = line.split("=", limit = 2).takeIf { it.size == 2 } ?: continue
                val n = value.split(",").map { it.trim().toIntOrNull() }
                c = when (key) {
                    "app.background" -> c.copy(background = value.toBooleanStrictOrNull())
                    "app.notification" -> c.copy(notification = value.toBooleanStrictOrNull())
                    "app.batterySaver" -> c.copy(batterySaver = value.toBooleanStrictOrNull())
                    "device" -> c.also { devices += value }
                    "earbuds.anc" -> if (n.size == 2 && n.all { it != null }) c.copy(anc = Anc(n[0]!!, n[1]!!.coerceIn(0, 100))) else c
                    "earbuds.eq" -> c.copy(eqPreset = value.toIntOrNull())
                    "earbuds.gesture" -> if (n.size == 3 && n.all { it != null }) c.copy(gestures = c.gestures + Gesture(n[0]!!, n[1]!!, n[2]!!)) else c
                    "earbuds.wearDetect" -> c.copy(wearDetect = value.toBooleanStrictOrNull())
                    "earbuds.batteryProtect" -> c.copy(batteryProtect = value.toBooleanStrictOrNull())
                    else -> c
                }
            }
            return c.copy(devices = DeviceMeta.decode(devices.joinToString("\n")))
        }
    }
}
