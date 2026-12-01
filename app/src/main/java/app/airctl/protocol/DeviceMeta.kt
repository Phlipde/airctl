package app.airctl.protocol

/** Device type, shown as an icon; local only, nothing is sent to the earbuds (PRD SCR-MORE-05). */
enum class DeviceType(val label: String) { Phone("Telefon"), Tablet("Tablet"), Laptop("Laptop"), Desktop("Desktop"), Other("Sonstiges") }

/** Local alias and type of a paired device; the Bluetooth name stays as it is (PRD SCR-MORE-04). */
data class DeviceMeta(val alias: String? = null, val type: DeviceType? = null) {
    companion object {
        /** One line per device: `MAC<TAB>type<TAB>alias`; tabs/newlines in the alias become spaces. */
        fun encode(all: Map<String, DeviceMeta>): String = all.entries
            .filter { it.value != DeviceMeta() }
            .joinToString("\n") { (mac, m) -> listOf(mac, m.type?.name.orEmpty(), m.alias?.replace(Regex("[\t\n\r]"), " ").orEmpty()).joinToString("\t") }

        fun decode(text: String?): Map<String, DeviceMeta> = text.orEmpty().lines().mapNotNull { line ->
            val p = line.split("\t", limit = 3)
            if (p.size < 3 || p[0].isBlank()) return@mapNotNull null
            p[0] to DeviceMeta(p[2].ifBlank { null }, DeviceType.entries.firstOrNull { it.name == p[1] })
        }.toMap()
    }
}

/** Alias if set, else the Bluetooth name. */
fun PairedDevice.shownName(meta: Map<String, DeviceMeta>) = meta[mac]?.alias ?: name
