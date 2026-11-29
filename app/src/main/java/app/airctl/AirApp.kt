package app.airctl

import android.app.Application
import android.content.Context
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

class AirApp : Application() {
    private val lazyEarbuds = lazy {
        Earbuds(this).also { e ->
            // Widget follows the live state; it keeps the last values once the process is gone
            MainScope().launch {
                e.state.distinctUntilChangedBy { listOf(it.connected, it.busy, it.earbuds.left, it.earbuds.right, it.earbuds.case, it.earbuds.anc?.mode, it.earbuds.eqPreset, it.earbuds.leftStatus, it.earbuds.rightStatus) }
                    .collect { BatteryWidget.update(this@AirApp, it) }
            }
        }
    }
    val earbuds by lazyEarbuds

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
}
