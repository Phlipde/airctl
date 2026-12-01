package app.airctl.protocol

/** Diagnostic report text for the preview and sharing; MAC addresses are shortened to their last two bytes. */
object Diagnostics {
    private val macStrict = Regex("""\b([0-9A-Fa-f]{2}[:-]){4}([0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2})\b""")

    fun maskMacs(text: String) = macStrict.replace(text) { "…:" + it.groupValues[2] }

    fun report(info: List<Pair<String, String?>>, e: EarbudState, log: String, logLines: Int = 60): String = buildString {
        appendLine("AIR+ Control – Diagnosebericht")
        for ((k, v) in info) appendLine("$k: ${v ?: "–"}")
        appendLine("Firmware: ${e.firmware ?: "–"}")
        appendLine("Akku: L ${e.left?.percent ?: "–"} · R ${e.right?.percent ?: "–"} · Case ${e.case?.percent ?: "–"}")
        appendLine("ANC: ${e.anc?.let { "${it.label} (${it.mode}/${it.level})" } ?: "–"} · Klang: ${e.eqPreset?.let { "0x%02X".format(it) } ?: "–"}")
        appendLine("Multipoint: ${e.multipoint ?: "–"} · Geräte: ${e.devices.size}")
        appendLine()
        appendLine("Letzte Log-Zeilen:")
        append(maskMacs(log.lines().takeLast(logLines).joinToString("\n")))
    }
}
