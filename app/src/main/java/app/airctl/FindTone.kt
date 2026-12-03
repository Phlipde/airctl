package app.airctl

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioManager.STREAM_MUSIC
import android.media.AudioTrack
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.airctl.protocol.ToneBuffer
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Why the tone must not play on this side (text), null = allowed. Protects the hearing, so unknown means no. */
@StringRes
internal fun toneBlocked(s: UiState, left: Boolean): Int? {
    val e = s.earbuds
    val bud = if (left) e.leftStatus else e.rightStatus
    val other = if (left) e.rightStatus else e.leftStatus
    return when {
        !s.connected -> R.string.find_not_connected
        // "Out" may be an old value while the sensor is off
        e.wearDetect == false -> R.string.find_wear_off
        bud == null || other == null -> R.string.find_unknown
        bud.inEar -> R.string.find_in_ear
        // Mono audio (accessibility; apps cannot read it) plays both channels in both earbuds
        other.inEar -> R.string.find_other_in_ear
        // Also ends the tone once the found earbud is put away, before the closed case cuts the connection
        bud.inCase -> R.string.find_in_case
        else -> null
    }
}

/** Plays a search tone on one earbud over normal Bluetooth audio (the earbuds have no command for it). */
object FindTone {
    private const val LIMIT_MS = 20_000
    private const val ROUTE_MS = 3_000
    private const val RAMP_MS = 4_000f
    private const val TICK_MS = 50
    private const val VOLUME_CAP = 0.6f

    /** Side that plays now: true = left, null = silent. */
    var playing by mutableStateOf<Boolean?>(null)
        private set

    /** Text of the last failure. */
    var error by mutableStateOf<Int?>(null)
        private set

    private var job: Job? = null

    /** Media volume before the tone and the one set for it, until restored. */
    private var volume: Pair<Int, Int>? = null

    private val media = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()

    fun start(vm: Earbuds, left: Boolean) {
        val old = job
        job = vm.scope.launch {
            old?.cancelAndJoin()
            playing = left
            error = null
            try {
                error = play(vm, left)
            } finally {
                playing = null
            }
        }
    }

    fun stop() {
        job?.cancel()
        error = null
    }

    /** Returns the text of a failure; null when it ended normally or [toneBlocked] (the card shows that reason itself). */
    private suspend fun play(vm: Earbuds, left: Boolean): Int? {
        val device = vm.state.value.selected
        if (device == null || toneBlocked(vm.state.value, left) != null) return null
        val audio = vm.app.getSystemService(AudioManager::class.java)
        val bud = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.belongsTo(device) } ?: return R.string.find_no_route
        val pcm = ToneBuffer.period(left)
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(media)
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(ToneBuffer.RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
        } catch (_: UnsupportedOperationException) {
            return R.string.find_no_route
        }
        var focusLost = false
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(media)
            .setOnAudioFocusChangeListener { if (it < 0) focusLost = true }
            .build()
        try {
            if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return R.string.find_no_focus
            if (track.write(pcm, 0, pcm.size) != pcm.size) return R.string.find_no_route
            // A fixed number of loops ends the tone even if this thread hangs
            track.setLoopPoints(0, pcm.size / 2, (ROUTE_MS + LIMIT_MS) / ToneBuffer.PERIOD_MS)
            track.setVolume(0f)
            track.setPreferredDevice(bud)
            track.play()
            // The real output is only known once the track runs, so it runs silently until then
            withTimeoutOrNull(ROUTE_MS.toLong()) { while (track.routedDevice?.id != bud.id) delay(50) } ?: return R.string.find_no_route
            setVolume(audio, device)
            for (t in 0 until LIMIT_MS step TICK_MS) {
                if (toneBlocked(vm.state.value, left) != null) return null
                if (focusLost) return R.string.find_no_focus
                if (track.routedDevice?.id != bud.id) return R.string.find_no_route
                val gain = (t / RAMP_MS).coerceAtMost(1f)
                track.setVolume(gain * gain)
                delay(TICK_MS.toLong())
            }
            return null
        } finally {
            track.release()
            if (!restoreVolume(audio, device)) vm.scope.launch {
                // shortcut: gives up after 10 min or when the app is killed; store it in Prefs if that happens in practice
                repeat(600) {
                    delay(1_000)
                    if (playing == null && restoreVolume(audio, device)) return@launch
                }
            }
            audio.abandonAudioFocusRequest(focus)
        }
    }

    private fun setVolume(audio: AudioManager, device: Device) {
        // Left over from a tone that ended out of range
        restoreVolume(audio, device)
        if (!audio.playsMusicOn(device)) return
        val before = audio.getStreamVolume(STREAM_MUSIC)
        // Also lowers a higher volume: the tone is never louder than the cap
        audio.setStreamVolume(STREAM_MUSIC, (audio.getStreamMaxVolume(STREAM_MUSIC) * VOLUME_CAP).toInt(), 0)
        // Read back: Android may limit it (hearing protection)
        volume = before to audio.getStreamVolume(STREAM_MUSIC)
    }

    /** False while the earbuds are away: Android keeps one volume per output, so it would change the speaker's. */
    private fun restoreVolume(audio: AudioManager, device: Device): Boolean {
        val (before, set) = volume ?: return true
        if (!audio.playsMusicOn(device)) return false
        // Anything else was set by the user meanwhile
        if (audio.getStreamVolume(STREAM_MUSIC) == set) audio.setStreamVolume(STREAM_MUSIC, before, 0)
        volume = null
        return true
    }

    /** Android 12 cannot tell where music goes; connected earbuds are its default there. */
    private fun AudioManager.playsMusicOn(device: Device) =
        (if (Build.VERSION.SDK_INT >= 33) getAudioDevicesForAttributes(media) else getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList())
            .any { it.belongsTo(device) }

    /** Android may mask the start of the address (XX:XX:XX:XX:AB:CD) or leave it out. */
    private fun AudioDeviceInfo.belongsTo(device: Device) =
        (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_BLE_HEADSET) &&
            if (address.isEmpty()) productName.toString() == device.name
            else address.takeLast(5).equals(device.address.takeLast(5), ignoreCase = true)
}
