package app.airctl

import android.app.Notification
import app.airctl.protocol.heroImage
import android.graphics.drawable.Icon
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import app.airctl.ui.ancLabel
import app.airctl.ui.percent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Keeps the RFCOMM link open in the background and shows the battery state in a notification. */
class EarbudsService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.notif_channel_battery), NotificationManager.IMPORTANCE_LOW))
        // Android requires a notification for the service; MIN keeps it silent and out of the status bar
        nm.createNotificationChannel(NotificationChannel(CHANNEL_SILENT, getString(R.string.notif_channel_background), NotificationManager.IMPORTANCE_MIN))
        startForeground(ID, build(earbuds.state.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        scope.launch {
            earbuds.state.map { build(it) to it.notificationKey() }
                .distinctUntilChanged { a, b -> a.second == b.second }
                .collect { (n, _) -> nm.notify(ID, n) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CYCLE -> earbuds.cycleAncMode()
            else -> earbuds.ensureConnected()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun UiState.notificationKey() = listOf(showNotification, connected, busy, earbuds.left, earbuds.right, earbuds.case, earbuds.anc?.mode)

    private fun build(s: UiState): Notification {
        val e = s.earbuds
        fun b(label: String, v: app.airctl.protocol.Battery?) = v?.let { "$label ${resources.percent(it.percent)}" + if (it.charging) " ⚡" else "" }
        val text = when {
            s.connected -> listOfNotNull(b("L", e.left), b("R", e.right), b("C", e.case)).joinToString(" · ").ifEmpty { getString(R.string.link_connected) }
            s.busy -> getString(R.string.link_connecting)
            else -> getString(R.string.link_disconnected)
        }
        val title = "AIR+ 3" + (e.anc?.takeIf { s.connected }?.let { " · " + resources.ancLabel(it) } ?: "")
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val cycle = PendingIntent.getService(
            this, 1, Intent(this, EarbudsService::class.java).setAction(ACTION_CYCLE), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, if (s.showNotification) CHANNEL else CHANNEL_SILENT)
            .setSmallIcon(R.drawable.ic_headset)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .apply {
                // Picture of the set in its current state (local vendor images only)
                val img = vendorImage(this@EarbudsService, s.earbuds.heroImage(s.connected))
                if (img != 0) setLargeIcon(Icon.createWithResource(this@EarbudsService, img))
            }
            .apply { if (s.connected) addAction(Notification.Action.Builder(null, getString(R.string.notif_action_cycle), cycle).build()) }
            .apply {
                // Live Update (Android 16+): Samsung shows it as a pill in the lock screen's Now Bar and as a status-bar
                // chip with the short text. Only with the visible battery notification and while connected
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && s.showNotification && s.connected) {
                    setRequestPromotedOngoing(true)
                    // Battery levels are not private: show them on the lock screen instead of "content hidden"
                    setVisibility(Notification.VISIBILITY_PUBLIC)
                    listOfNotNull(e.left, e.right).minByOrNull { it.percent }?.let { setShortCriticalText(resources.percent(it.percent)) }
                }
            }
            .build()
    }

    companion object {
        private const val CHANNEL = "battery"
        const val CHANNEL_SILENT = "background"
        private const val ID = 1
        private const val ACTION_CYCLE = "app.airctl.CYCLE_ANC"

        fun start(ctx: Context) = ctx.startForegroundService(Intent(ctx, EarbudsService::class.java))
        fun stop(ctx: Context) = ctx.stopService(Intent(ctx, EarbudsService::class.java))
    }
}
