package app.airctl

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Android reports the earbuds' Bluetooth link coming up/down (taken out of / put back in the case). */
class LinkReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) ?: return
        val prefs = Prefs.of(ctx)
        if (device.address != prefs.getString(Prefs.ADDRESS, null)) return
        val background = prefs.getBoolean(Prefs.BACKGROUND, false)
        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> when {
                // Starting the service from a Bluetooth broadcast is an allowed background FGS start
                background -> EarbudsService.start(ctx)
                // Without the background option only reconnect if the app is already in use
                ctx.airApp.earbudsCreated -> ctx.earbuds.onLinkUp(device.address)
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                recordLastSeen(ctx)
                if (ctx.airApp.earbudsCreated) ctx.earbuds.onLinkDown(device.address)
                if (background) EarbudsService.stop(ctx)
            }
        }
    }
}
