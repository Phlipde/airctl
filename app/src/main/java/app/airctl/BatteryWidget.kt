package app.airctl

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import app.airctl.protocol.Battery
import app.airctl.protocol.BudStatus
import app.airctl.protocol.Codes
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Home-screen widget: mode, EQ, battery and wear state per earbud; keeps the last values while disconnected. */
class BatteryWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) = render(ctx, Snapshot.load(ctx), live = false)

    /** What the widget shows; persisted so it survives disconnects and process death. */
    private data class Snapshot(val mode: String, val values: List<String>, val subs: List<String>, val time: String) {
        fun save(ctx: Context) = Prefs.of(ctx).edit()
            .putString(K_MODE, mode).putString(K_VALUES, values.joinToString("|"))
            .putString(K_SUBS, subs.joinToString("|")).putString(K_TIME, time).apply()

        companion object {
            private const val K_MODE = "w_mode"
            private const val K_VALUES = "w_values"
            private const val K_SUBS = "w_subs"
            private const val K_TIME = "w_time"

            fun load(ctx: Context): Snapshot? {
                val p = Prefs.of(ctx)
                val values = p.getString(K_VALUES, null)?.split("|") ?: return null
                val subs = p.getString(K_SUBS, null)?.split("|") ?: return null
                if (values.size != 3 || subs.size != 3) return null
                return Snapshot(p.getString(K_MODE, "")!!, values, subs, p.getString(K_TIME, "")!!)
            }
        }
    }

    companion object {
        private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

        fun update(ctx: Context, s: UiState) {
            val e = s.earbuds
            if (s.connected && (e.left != null || e.right != null)) {
                val mode = listOfNotNull(
                    e.anc?.let { Codes.ancModes[it.mode] ?: "Modus ${it.mode}" },
                    e.eqPreset?.let { Codes.eqPresets[it] },
                ).joinToString(" · ")
                fun v(b: Battery?) = b?.let { "${it.percent} %" } ?: "–"
                fun sub(b: Battery?, st: BudStatus?) = listOfNotNull(st?.label, "lädt".takeIf { b?.charging == true }).joinToString(" · ")
                val snap = Snapshot(
                    mode,
                    listOf(v(e.left), v(e.right), v(e.case)),
                    listOf(sub(e.left, e.leftStatus), sub(e.right, e.rightStatus), sub(e.case, null)),
                    LocalTime.now().format(timeFmt),
                )
                snap.save(ctx)
                render(ctx, snap, live = true)
            } else {
                render(ctx, Snapshot.load(ctx), live = false, connecting = s.busy)
            }
        }

        @SuppressLint("DiscouragedApi") // optional manufacturer images from src/vendor, see app/build.gradle.kts
        private fun render(ctx: Context, snap: Snapshot?, live: Boolean, connecting: Boolean = false) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, BatteryWidget::class.java))
            if (ids.isEmpty()) return
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val views = RemoteViews(ctx.packageName, R.layout.widget_battery)
            views.setOnClickPendingIntent(R.id.widget_root, open)
            views.setTextViewText(
                R.id.widget_status,
                when {
                    live -> "Verbunden"
                    connecting -> "Verbinde …"
                    snap != null -> "Getrennt · ${snap.time}"
                    else -> "Getrennt"
                },
            )
            views.setTextViewText(R.id.widget_mode, snap?.mode?.ifEmpty { null } ?: if (snap == null) "Noch keine Daten" else "")
            val cols = listOf(R.id.col_l to ("Links" to "l"), R.id.col_r to ("Rechts" to "r"), R.id.col_c to ("Case" to "case"))
            cols.forEachIndexed { i, (col, names) ->
                val column = RemoteViews(ctx.packageName, R.layout.widget_column)
                column.setTextViewText(R.id.label, names.first)
                column.setTextViewText(R.id.value, snap?.values?.get(i) ?: "–")
                column.setTextViewText(R.id.sub, snap?.subs?.get(i) ?: "")
                val img = ctx.resources.getIdentifier("vendor_air3_${names.second}", "drawable", ctx.packageName)
                if (img != 0) {
                    column.setImageViewResource(R.id.img, img)
                    column.setViewVisibility(R.id.img, View.VISIBLE)
                }
                views.removeAllViews(col)
                views.addView(col, column)
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
