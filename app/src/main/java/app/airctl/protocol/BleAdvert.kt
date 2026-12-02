package app.airctl.protocol

/**
 * Libratone BLE advertisement (manufacturer data of company [COMPANY]): the earbuds and case announce batteries and
 * lid state without any connection, e.g. right after the lid opens. Layout as the official app reads it
 * (docs/PROTOCOL.md "BLE-Werbung", from code, not yet confirmed on a phone). Bytes as Android returns them,
 * i.e. without the 2-byte company id:
 * `type` (04/06), flags u16 little-endian, last 3 MAC bytes, left, right, case (`0x80` = charging + percent), serial.
 */
data class BleAdvert(
    val left: Battery?,
    val right: Battery?,
    val case: Battery?,
    val leftInCase: Boolean,
    val rightInCase: Boolean,
    /** Null when the case data is not valid (flag 0x10 missing). */
    val caseOpen: Boolean?,
    /** Last three bytes of the earbuds' Bluetooth address, "AA:BB:CC". */
    val macTail: String,
) {
    /** This advertisement comes from the paired earbuds with [address]. */
    fun matches(address: String) = address.uppercase().endsWith(macTail)

    /** As earbud state for the overview without a control connection (picture, values, in case or out). */
    fun toState() = EarbudState(
        left = left,
        right = right,
        case = case,
        leftStatus = left?.let { BudStatus(if (leftInCase) IN_CASE else 0) },
        rightStatus = right?.let { BudStatus(if (rightInCase) IN_CASE else 0) },
        caseOpen = caseOpen,
    )

    companion object {
        const val COMPANY = 0x034B
        private const val IN_CASE = 0x1000

        fun parse(d: ByteArray): BleAdvert? {
            if (d.size < 9) return null
            val type = d[0].toInt() and 0xFF
            // 04 / 06 = the earbud protocol the official app parses for AIR+ 3 (other values: speakers, older AIR+)
            if (type != 0x04 && type != 0x06) return null
            val flags = (d[1].toInt() and 0xFF) or ((d[2].toInt() and 0xFF) shl 8)
            fun bit(mask: Int) = flags and mask != 0
            fun battery(i: Int) = Battery.of(d[i].toInt() and 0xFF)
            val leftOn = bit(0x04)
            val rightOn = bit(0x08)
            val caseOk = bit(0x10)
            val casePercent = d[8].toInt() and 0x7F
            return BleAdvert(
                left = battery(6).takeIf { leftOn },
                right = battery(7).takeIf { rightOn },
                // The official app takes the case charging state from flag 0x1000 and ignores 0 %
                case = Battery(casePercent, bit(0x1000)).takeIf { caseOk && casePercent > 0 },
                leftInCase = leftOn && bit(0x20),
                rightInCase = rightOn && bit(0x40),
                caseOpen = if (caseOk) bit(0x80) else null,
                macTail = (3..5).joinToString(":") { "%02X".format(d[it]) },
            )
        }
    }
}
