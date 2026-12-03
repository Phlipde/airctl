package app.airctl.protocol

import kotlin.math.PI
import kotlin.math.sin

/** Search tone for one earbud: 16 bit stereo, the other channel stays silent. */
object ToneBuffer {
    const val RATE = 48_000
    const val PERIOD_MS = 300
    private const val HZ = 2_800
    private const val BEEP = RATE * 150 / 1000
    private const val FADE = RATE * 5 / 1000
    /** Headroom, so an EQ boost in the earbuds does not clip. */
    private const val PEAK = Short.MAX_VALUE * 0.8

    /** One beep and one pause, to be played in a loop. */
    fun period(left: Boolean): ShortArray {
        val pcm = ShortArray(RATE * PERIOD_MS / 1000 * 2)
        for (i in 0 until BEEP) {
            val fade = minOf(i, BEEP - 1 - i, FADE) / FADE.toDouble()
            pcm[2 * i + if (left) 0 else 1] = (sin(2 * PI * HZ * i / RATE) * fade * PEAK).toInt().toShort()
        }
        return pcm
    }
}
