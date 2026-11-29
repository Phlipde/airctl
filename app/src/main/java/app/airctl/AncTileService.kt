package app.airctl

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.airctl.protocol.Codes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Quick Settings tile: tap cycles Transparenz → ANC → Sport; opens the app when not connected. */
class AncTileService : TileService() {
    private var job: Job? = null

    override fun onStartListening() {
        job = CoroutineScope(Dispatchers.Main.immediate).launch { earbuds.state.collect(::render) }
    }

    override fun onStopListening() {
        job?.cancel()
        job = null
    }

    override fun onClick() {
        if (earbuds.state.value.connected) {
            earbuds.cycleAncMode()
        } else {
            val open = PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(open)
        }
    }

    private fun render(s: UiState) {
        val tile = qsTile ?: return
        tile.icon = Icon.createWithResource(this, R.drawable.ic_headset)
        tile.label = "Klangmodus"
        val mode = s.earbuds.anc?.mode
        tile.subtitle = when {
            !s.connected -> "Getrennt"
            mode == null -> "Verbunden"
            else -> Codes.ancModes[mode] ?: "Modus $mode"
        }
        tile.state = if (s.connected) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
