package app.airctl

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.SharedPreferences
import android.location.Location
import android.location.LocationManager
import android.location.LocationRequest
import android.os.CancellationSignal
import android.os.SystemClock
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** [accuracy] in metres. */
data class Place(val lat: Double, val lng: Double, val accuracy: Int) {
    /** Fixed decimals: toString() gives "5.0E-4" near the zero meridian, which a geo: link does not allow. */
    val coordinates: String get() = "%.6f,%.6f".format(Locale.ROOT, lat, lng)
}

/**
 * When the earbuds' Bluetooth link last dropped and, if switched on, where the phone was. Time and place are one
 * stored value, so a new time always drops the old place. Only kept on the phone: not in logs or exports.
 */
data class LastSeen(val at: Long, val place: Place? = null) {
    fun encode() = listOfNotNull(at, place?.coordinates, place?.accuracy).joinToString(",")

    companion object {
        private const val KEY = "last_seen"
        private const val KEY_PLACE_ON = "last_seen_place"

        fun decode(s: String?): LastSeen? {
            val parts = s?.split(",") ?: return null
            val place = parts.drop(1).mapNotNull(String::toDoubleOrNull).takeIf { it.size == 3 }
            return LastSeen(parts[0].toLongOrNull() ?: return null, place?.let { (lat, lng, accuracy) -> Place(lat, lng, accuracy.toInt()) })
        }

        fun load(ctx: Context) = decode(Prefs.of(ctx).getString(KEY, null))

        fun save(ctx: Context, seen: LastSeen) = Prefs.of(ctx).edit().putString(KEY, seen.encode()).apply()

        /** The place arrives seconds after the time, so the card has to follow. */
        fun flow(ctx: Context): Flow<LastSeen?> = callbackFlow {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == KEY) trySend(load(ctx)) }
            Prefs.of(ctx).registerOnSharedPreferenceChangeListener(listener)
            trySend(load(ctx))
            awaitClose { Prefs.of(ctx).unregisterOnSharedPreferenceChangeListener(listener) }
        }

        fun placeOn(ctx: Context) = Prefs.of(ctx).getBoolean(KEY_PLACE_ON, false)

        fun setPlaceOn(ctx: Context, on: Boolean) {
            Prefs.of(ctx).edit().putBoolean(KEY_PLACE_ON, on).apply()
            if (!on) load(ctx)?.let { save(ctx, it.copy(place = null)) }
        }
    }
}

/** Call from onReceive when the link dropped. */
fun BroadcastReceiver.recordLastSeen(ctx: Context) {
    val seen = LastSeen(System.currentTimeMillis())
    LastSeen.save(ctx, seen)
    if (!LastSeen.placeOn(ctx)) return
    val pending = goAsync()
    MainScope().launch {
        try {
            val place = locate(ctx)
            // Meanwhile a newer disconnect may have been saved or the switch turned off
            if (place != null && LastSeen.load(ctx) == seen && LastSeen.placeOn(ctx)) LastSeen.save(ctx, seen.copy(place = place))
        } finally {
            pending.finish()
        }
    }
}

/** Android allows a broadcast 10 s; the next one (e.g. reconnect) waits until this one is finished. */
private const val LOCATE_MS = 7_000L
/** An older known position may already be far from where the earbuds were lost. */
private const val MAX_AGE_NS = 2 * 60_000_000_000L

@SuppressLint("MissingPermission") // can be revoked at any time, so the exception is the check
private suspend fun locate(ctx: Context): Place? = try {
    val lm = ctx.getSystemService(LocationManager::class.java)
    listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull(lm::isProviderEnabled)?.let { provider ->
        val fix = withTimeoutOrNull(LOCATE_MS) {
            suspendCancellableCoroutine<Location?> { c ->
                val cancel = CancellationSignal()
                c.invokeOnCancellation { cancel.cancel() }
                val request = LocationRequest.Builder(0).setQuality(LocationRequest.QUALITY_HIGH_ACCURACY).build()
                lm.getCurrentLocation(provider, request, cancel, ctx.mainExecutor) { c.resume(it) }
            }
        } ?: lm.getLastKnownLocation(provider)?.takeIf { SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos < MAX_AGE_NS }
        fix?.let { Place(it.latitude, it.longitude, ceil(it.accuracy / 10).toInt() * 10) }
    }
} catch (_: SecurityException) {
    null
}
