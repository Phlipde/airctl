package app.airctl

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import app.airctl.protocol.Battery
import app.airctl.protocol.BudStatus
import app.airctl.protocol.LowBattery
import app.airctl.ui.ancLabel
import app.airctl.ui.budStatus
import app.airctl.ui.eqName
import app.airctl.ui.onOff
import app.airctl.ui.percent
import app.airctl.ui.side
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Home-screen widget in the app's look: left · case · right with level bars, as on the overview. Shows more the
 * bigger it is (the launcher picks the layout per size) and keeps the last values, greyed, while disconnected.
 */
class BatteryWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, manager: AppWidgetManager, ids: IntArray) = render(ctx, Snapshot.load(ctx), live = false)

    /**
     * What the widget shows, in the order left, case, right; persisted so it survives disconnects and process death.
     * [levels]: percent | 0x80 when charging, -1 unknown (empty for a snapshot saved by an older version: no bars).
     */
    private data class Snapshot(val mode: String, val values: List<String>, val subs: List<String>, val levels: List<Int>, val time: String, val details: String) {
        fun save(ctx: Context) = Prefs.of(ctx).edit()
            .putString(K_MODE, mode).putString(K_VALUES, values.joinToString("|"))
            .putString(K_SUBS, subs.joinToString("|")).putString(K_LEVELS, levels.joinToString("|"))
            .putString(K_TIME, time).putString(K_DETAILS, details).apply()

        companion object {
            private const val K_MODE = "w_mode"
            // New keys: the old ones held left, right, case; mixing them up would show the case as the right bud
            private const val K_VALUES = "w_values2"
            private const val K_SUBS = "w_subs2"
            private const val K_LEVELS = "w_levels2"
            private const val K_TIME = "w_time"
            private const val K_DETAILS = "w_details"

            fun load(ctx: Context): Snapshot? {
                val p = Prefs.of(ctx)
                val values = p.getString(K_VALUES, null)?.split("|") ?: return null
                val subs = p.getString(K_SUBS, null)?.split("|") ?: return null
                val levels = p.getString(K_LEVELS, null)?.split("|")?.map { it.toIntOrNull() ?: -1 }.orEmpty()
                if (values.size != 3 || subs.size != 3) return null
                return Snapshot(p.getString(K_MODE, "")!!, values, subs, levels.takeIf { it.size == 3 }.orEmpty(), p.getString(K_TIME, "")!!, p.getString(K_DETAILS, "")!!)
            }
        }
    }

    companion object {
        private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        private fun names(ctx: Context) = ctx.resources.let { listOf(it.side("L"), it.getString(R.string.case_label), it.side("R")) }

        fun update(ctx: Context, s: UiState) {
            val e = s.earbuds
            val res = ctx.resources
            if (s.connected && (e.left != null || e.right != null)) {
                val mode = listOfNotNull(e.anc?.let { res.ancLabel(it) }, e.eqPreset?.let { res.eqName(it) }).joinToString(" · ")
                fun v(b: Battery?) = b?.let { res.percent(it.percent) } ?: "–"
                fun sub(b: Battery?, st: BudStatus?) = listOfNotNull(st?.let { res.budStatus(it) }, ctx.getString(R.string.battery_charging).takeIf { b?.charging == true }).joinToString(" · ")
                fun level(b: Battery?) = b?.let { it.percent or if (it.charging) 0x80 else 0 } ?: -1
                val time = LocalTime.now().format(timeFmt)
                val primary = when {
                    e.leftStatus?.primary == true -> R.string.widget_via_left
                    e.rightStatus?.primary == true -> R.string.widget_via_right
                    else -> null
                }
                val details = listOfNotNull(
                    listOfNotNull(
                        primary?.let { ctx.getString(it) },
                        ctx.getString(R.string.widget_playing).takeIf { e.leftStatus?.playing == true || e.rightStatus?.playing == true },
                    ).joinToString(" · ").ifEmpty { null },
                    e.batteryProtect?.let { ctx.getString(R.string.widget_protect, res.onOff(it)) },
                    e.firmware?.let { ctx.getString(R.string.widget_firmware, it) },
                    ctx.getString(R.string.widget_updated, time),
                ).joinToString("\n")
                val snap = Snapshot(
                    mode,
                    listOf(v(e.left), v(e.case), v(e.right)),
                    listOf(sub(e.left, e.leftStatus), sub(e.case, null), sub(e.right, e.rightStatus)),
                    listOf(level(e.left), level(e.case), level(e.right)),
                    time,
                    details,
                )
                snap.save(ctx)
                render(ctx, snap, live = true)
            } else {
                render(ctx, Snapshot.load(ctx), live = false, connecting = s.busy)
            }
        }

        private fun render(ctx: Context, snap: Snapshot?, live: Boolean, connecting: Boolean = false) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, BatteryWidget::class.java))
            if (ids.isEmpty()) return
            val names = names(ctx)
            val status = when {
                live -> ctx.getString(R.string.widget_connected)
                connecting -> ctx.getString(R.string.widget_connecting)
                snap != null -> ctx.getString(R.string.widget_disconnected_at, snap.time)
                else -> ctx.getString(R.string.widget_disconnected)
            }
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val parts = names.indices.map { i -> Part(names[i], snap?.values?.get(i) ?: "–", snap?.subs?.get(i).orEmpty(), snap?.levels?.getOrNull(i) ?: -1) }

            // tall = narrow but at least 2 rows high: one row with level bar per part
            fun compact(tall: Boolean) = RemoteViews(ctx.packageName, R.layout.widget_compact).apply {
                setOnClickPendingIntent(android.R.id.background, open)
                setTextViewText(R.id.widget_status, if (live) snap?.mode?.ifEmpty { null } ?: status else status)
                setViewVisibility(R.id.widget_values, if (tall) View.GONE else View.VISIBLE)
                setViewVisibility(R.id.widget_rows, if (tall) View.VISIBLE else View.GONE)
                if (tall) {
                    removeAllViews(R.id.widget_rows)
                    parts.forEach { addView(R.id.widget_rows, it.views(ctx, R.layout.widget_row, live, images = false)) }
                } else {
                    setTextViewText(R.id.widget_values, if (snap == null) "–" else parts.joinToString(" · ") { "${it.label.first()} ${it.value.removeSuffix(" %").removeSuffix("%")}" })
                    setColorStateList(R.id.widget_values, "setTextColor", if (live) R.color.widget_title else R.color.widget_stale)
                }
            }
            // flat = one row high (no pictures, no status lines); large adds the details
            fun full(flat: Boolean, large: Boolean) = RemoteViews(ctx.packageName, R.layout.widget_battery).apply {
                setOnClickPendingIntent(android.R.id.background, open)
                setTextViewText(R.id.widget_status, status)
                setTextViewText(R.id.widget_mode, snap?.mode?.ifEmpty { null } ?: if (snap == null) ctx.getString(R.string.widget_no_data) else "")
                setViewVisibility(R.id.widget_mode, if (flat) View.GONE else View.VISIBLE)
                setTextViewText(R.id.widget_details, snap?.details.orEmpty())
                setViewVisibility(R.id.widget_details, if (large && !snap?.details.isNullOrEmpty()) View.VISIBLE else View.GONE)
                listOf(R.id.col_l, R.id.col_c, R.id.col_r).forEachIndexed { i, col ->
                    removeAllViews(col)
                    val p = if (flat) parts[i].copy(sub = "") else parts[i]
                    addView(col, p.views(ctx, R.layout.widget_column, live, images = !flat, img = listOf("l", "case", "r")[i]))
                }
            }
            // The launcher picks the biggest entry that fits; sizes in dp (4×2 on the S25 is 300×203)
            val views = RemoteViews(
                mapOf(
                    SizeF(60f, 40f) to compact(tall = false),
                    SizeF(60f, 150f) to compact(tall = true),
                    SizeF(220f, 80f) to full(flat = true, large = false),
                    SizeF(220f, 180f) to full(flat = false, large = false),
                    SizeF(220f, 280f) to full(flat = false, large = true),
                ),
            )
            manager.updateAppWidget(ids, views)
        }
    }

    /** One of left, case, right; [level] as in [Snapshot.levels]. */
    private data class Part(val label: String, val value: String, val sub: String, val level: Int) {
        /** [layout]: widget_column or widget_row (same ids; the row has no picture and no status line). */
        fun views(ctx: Context, layout: Int, live: Boolean, images: Boolean, img: String = "") = RemoteViews(ctx.packageName, layout).apply {
            setTextViewText(R.id.label, label)
            setTextViewText(R.id.value, value)
            // Disconnected: last values stay, greyed like the app's stale values
            setColorStateList(R.id.value, "setTextColor", if (live) R.color.widget_title else R.color.widget_stale)
            if (layout == R.layout.widget_column) {
                // Invisible, not gone: every column keeps the same height, so the labels line up (case has no status)
                setTextViewText(R.id.sub, sub.ifEmpty { " " })
                setViewVisibility(R.id.sub, if (sub.isNotEmpty()) View.VISIBLE else if (images) View.INVISIBLE else View.GONE)
                setColorStateList(R.id.sub, "setTextColor", if (live) R.color.widget_icon else R.color.widget_stale)
                val id = if (images) vendorImage(ctx, img) else 0
                if (id != 0) {
                    setImageViewResource(R.id.img, id)
                    setViewVisibility(R.id.img, View.VISIBLE)
                }
            }
            if (level >= 0) {
                val b = Battery.of(level)
                setProgressBar(R.id.bar, 100, b.percent, false)
                // Same rule as the app: red when low and not charging, outline colour when not live
                val tint = when {
                    !live -> R.color.widget_stale
                    b.percent <= LowBattery.LOW && !b.charging -> R.color.widget_low
                    else -> R.color.widget_bar
                }
                setColorStateList(R.id.bar, "setProgressTintList", tint)
                setViewVisibility(R.id.bar, View.VISIBLE)
            }
        }
    }
}
