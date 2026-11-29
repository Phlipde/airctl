package app.airctl

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.airctl.protocol.Battery
import app.airctl.protocol.Codes

/** Home-screen widget with sound mode and battery; keeps the last known values while disconnected. */
class BatteryWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = Prefs.of(ctx)
        push(ctx, prefs.getString(KEY_TITLE, "AIR+ 3")!!, prefs.getString(KEY_TEXT, "Noch keine Daten")!!)
    }

    companion object {
        private const val KEY_TITLE = "widget_title"
        private const val KEY_TEXT = "widget_text"

        fun update(ctx: Context, s: UiState) {
            val e = s.earbuds
            fun b(label: String, v: Battery?) = v?.let { "$label ${it.percent} %" + if (it.charging) " ⚡" else "" }
            val battery = listOfNotNull(b("L", e.left), b("R", e.right), b("Case", e.case)).joinToString(" · ")
            val prefs = Prefs.of(ctx)
            val title: String
            val text: String
            if (s.connected && battery.isNotEmpty()) {
                title = "AIR+ 3" + (e.anc?.let { " · " + (Codes.ancModes[it.mode] ?: "Modus ${it.mode}") } ?: "")
                text = battery
                prefs.edit().putString(KEY_TITLE, "AIR+ 3 · getrennt").putString(KEY_TEXT, "zuletzt: $battery").apply()
            } else {
                title = prefs.getString(KEY_TITLE, "AIR+ 3")!!
                text = prefs.getString(KEY_TEXT, "Noch keine Daten")!!
            }
            push(ctx, title, text)
        }

        private fun push(ctx: Context, title: String, text: String) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, BatteryWidget::class.java))
            if (ids.isEmpty()) return
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val views = RemoteViews(ctx.packageName, R.layout.widget_battery).apply {
                setTextViewText(R.id.widget_title, title)
                setTextViewText(R.id.widget_text, text)
                setOnClickPendingIntent(R.id.widget_root, open)
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
