package app.airctl

import android.app.Application
import android.content.Context
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

class AirApp : Application() {
    private val lazyEarbuds = lazy {
        Earbuds(this).also { e ->
            // Widget follows the live state; it keeps the last values once the process is gone
            MainScope().launch {
                e.state.distinctUntilChangedBy { listOf(it.connected, it.busy, it.earbuds) }
                    .collect { BatteryWidget.update(this@AirApp, it) }
            }
            // Battery history for the statistics card: every change while connected
            MainScope().launch(Dispatchers.IO) {
                e.state.filter { it.connected }.distinctUntilChangedBy { Triple(it.earbuds.left, it.earbuds.right, it.earbuds.case) }
                    .collect { batteryHistory.append(BatterySample(System.currentTimeMillis(), it.earbuds.left, it.earbuds.right, it.earbuds.case)) }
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
}
