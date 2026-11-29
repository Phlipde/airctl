package app.airctl

import android.app.Application
import android.content.Context

class AirApp : Application() {
    private val lazyEarbuds = lazy { Earbuds(this) }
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
}
