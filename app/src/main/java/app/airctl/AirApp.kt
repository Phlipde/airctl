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
import app.airctl.protocol.LowBattery
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import app.airctl.ui.percent
import app.airctl.ui.side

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
            // Low battery: one notification per bud and discharge (own channel, can be turned off in Android settings)
            MainScope().launch {
                var warned = emptySet<String>()
                e.state.filter { it.connected }.distinctUntilChangedBy { it.earbuds.left to it.earbuds.right }.collect { s ->
                    val (now, next) = LowBattery.check(s.earbuds.left, s.earbuds.right, warned)
                    warned = next
                    if (now.isNotEmpty()) notifyLowBattery(now, s)
                }
            }
            // Ageing: a discharge is finished when charging starts; also catch up once at start (merge skips known ones)
            MainScope().launch(Dispatchers.IO) {
                e.state.distinctUntilChangedBy { it.earbuds.left?.charging to it.earbuds.right?.charging }.collect { logDischarges() }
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
    val dischargeLog by lazy { DischargeLog(File(filesDir, "discharges.csv")) }

    private fun logDischarges() {
        val samples = batteryHistory.load(System.currentTimeMillis() - BatteryHistory.KEEP_MS)
        dischargeLog.merge("L", BatteryHistory.discharges(samples) { it.left })
        dischargeLog.merge("R", BatteryHistory.discharges(samples) { it.right })
    }
    /** Silently skipped when notifications are not allowed (Android 13+ permission). */
    private fun notifyLowBattery(sides: List<String>, s: UiState) {
        val nm = getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return
        nm.createNotificationChannel(NotificationChannel(CHANNEL_LOW, getString(R.string.notif_channel_low), NotificationManager.IMPORTANCE_DEFAULT))
        val text = sides.joinToString(" · ") { side -> "${resources.side(side)} ${(if (side == "L") s.earbuds.left else s.earbuds.right)?.percent?.let(resources::percent)}" }
        val open = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(
            ID_LOW,
            Notification.Builder(this, CHANNEL_LOW).setSmallIcon(R.drawable.ic_headset)
                .setContentTitle(getString(R.string.notif_low_title)).setContentText(text).setContentIntent(open).setAutoCancel(true).build(),
        )
    }

    private companion object {
        const val CHANNEL_LOW = "low_battery"
        const val ID_LOW = 2
    }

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
    /** Automatic profiles, see AutoRule. */
    const val RULES = "auto_rules"
    /** Debug console unlocked (7 taps on the firmware line). */
    const val DEV_MODE = "dev_mode"
    /** BLUETOOTH_SCAN was asked for once (installs from before BLE advertisements); never nag again. */
    const val SCAN_ASKED = "scan_asked"
    /** Theme colours from the earbuds' own colour instead of the wallpaper. */
    const val EARBUD_COLORS = "earbud_colors"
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
