package app.airctl

import android.app.Application

class AirApp : Application() {
    val earbuds by lazy { Earbuds(this) }
}

val android.content.Context.earbuds: Earbuds get() = (applicationContext as AirApp).earbuds
