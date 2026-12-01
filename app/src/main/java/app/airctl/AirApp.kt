package app.airctl

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import app.airctl.protocol.color

class AirApp : Application() {
    private val lazyEarbuds = lazy {
        Earbuds(this).also { e ->
            // Widget follows the live state; it keeps the last values once the process is gone
            MainScope().launch {
                e.state.distinctUntilChangedBy { listOf(it.connected, it.busy, it.earbuds) }
                    .collect { BatteryWidget.update(this@AirApp, it) }
            }
            // Remember the colour so the widget shows the right images while disconnected
            MainScope().launch {
                e.state.distinctUntilChangedBy { it.earbuds.color }.collect { s ->
                    s.earbuds.color?.let { Prefs.of(this@AirApp).edit().putString(Prefs.COLOR, it).apply() }
                }
            }
            // Battery history for the statistics card: every change while connected
            MainScope().launch(Dispatchers.IO) {
                e.state.filter { it.connected }.distinctUntilChangedBy { Triple(it.earbuds.left, it.earbuds.right, it.earbuds.case.takeIf { _ -> it.earbuds.caseLive }) }
                    .collect { batteryHistory.append(BatterySample(System.currentTimeMillis(), it.earbuds.left, it.earbuds.right, it.earbuds.case.takeIf { _ -> it.earbuds.caseLive })) }
            }
        }
    }
    val earbuds by lazyEarbuds
    val batteryHistory by lazy { BatteryHistory(File(filesDir, "battery.csv")) }

    /** False until something in this process (activity, service, tile) used the connection. */
    val earbudsCreated get() = lazyEarbuds.isInitialized()
}

val Context.airApp get() = applicationContext as AirApp
val Context.earbuds: Earbuds get() = airApp.earbuds

/** Settings shared by the UI, the service and the Bluetooth receiver. */
object Prefs {
    fun of(ctx: Context) = ctx.getSharedPreferences("airctl", Context.MODE_PRIVATE)
    const val ADDRESS = "address"
    const val BACKGROUND = "background"
    const val SHOW_NOTIFICATION = "show_notification"
    const val BATTERY_SAVER = "battery_saver"
    const val COLOR = "earbud_color"
    /** Last live case battery reading, see CaseReading. */
    const val CASE = "case_reading"
    /** Local device aliases/types, see DeviceMeta. */
    const val DEVICE_META = "device_meta"
}

/** Optional manufacturer image (src/vendor, local build only) in the earbuds' colour, black as fallback; 0 if none. */
@SuppressLint("DiscouragedApi")
fun vendorImage(ctx: Context, part: String, color: String? = Prefs.of(ctx).getString(Prefs.COLOR, null)): Int {
    val res = ctx.resources
    if (color != null && color != "black") {
        res.getIdentifier("vendor_air3_${color}_$part", "drawable", ctx.packageName).takeIf { it != 0 }?.let { return it }
    }
    return res.getIdentifier("vendor_air3_$part", "drawable", ctx.packageName)
}
