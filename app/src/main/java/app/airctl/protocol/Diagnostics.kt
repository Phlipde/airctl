package app.airctl.protocol

/** Diagnostic report text for the preview and sharing; MAC addresses are shortened to their last two bytes. */
object Diagnostics {
    private val macStrict = Regex("""\b([0-9A-Fa-f]{2}[:-]){4}([0-9A-Fa-f]{2}[:-][0-9A-Fa-f]{2})\b""")

    // Frames whose payload holds serial numbers, device names or MACs: 0302, 0309, 033A, 0342, 0344 (answers),
    // 0343, 0345, 0351 (commands); S25 test 2026-12-01 found them in clear in the raw hex
    private val privateFrame = Regex("""(FF 03 00 [0-9A-F]{2} 03 4B (?:61 (?:02|09|3A|42|44)|60 (?:43|45|51)))(?: [0-9A-F]{2})+[^\n]*""")

    fun maskMacs(text: String) = privateFrame.replace(macStrict.replace(text) { "…:" + it.groupValues[2] }) { "${it.groupValues[1]} … (ausgeblendet)" }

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
