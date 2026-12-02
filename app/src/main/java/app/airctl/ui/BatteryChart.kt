package app.airctl.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalResources
import app.airctl.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.airctl.BatterySample
import app.airctl.ChartData
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.decoration.Decoration
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.Insets
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private const val HOUR_MS = 3_600_000L
private val zoneId = ZoneId.systemDefault()
private val fmtHm = DateTimeFormatter.ofPattern("HH:mm")
private val fmtDay = DateTimeFormatter.ofPattern("EE")
private val fmtDayHm = DateTimeFormatter.ofPattern("EE HH:mm")
private val fmtDate = DateTimeFormatter.ofPattern("d.M.")

/** Values are stored only on change, so the level holds until the next value: a step line, never a slope. */
private val Step = object : LineCartesianLayer.Interpolator {
    override fun interpolate(context: CartesianDrawingContext, path: Path, points: List<Offset>, visibleIndexRange: IntRange) {
        for (i in visibleIndexRange) {
            val p = points[i]
            if (i == visibleIndexRange.first) path.moveTo(p.x, p.y) else { path.lineTo(p.x, points[i - 1].y); path.lineTo(p.x, p.y) }
        }
    }
}

/**
 * Battery history drawn with Vico (zoom with two fingers, scroll, press to read). x is hours since an origin aligned to
 * the label step, so labels fall on clock hours, days or Mondays. Lines break at gaps (one Vico series per piece);
 * charging is a strip on the time axis, drawn as a Vico decoration.
 */
@Composable
internal fun BatteryChart(samples: List<BatterySample>, span: Long, colors: List<Color>, description: String) {
    val end = System.currentTimeMillis()
    val stepH = when { span <= 6 * HOUR_MS -> 1; span <= 24 * HOUR_MS -> 6; span <= 7 * 24 * HOUR_MS -> 24; else -> 24 * 7 }
    val origin = remember(span, end / HOUR_MS) { alignedOrigin(end - span, stepH) }
    val lines = remember(samples, origin) { ChartData.lines(samples, origin, end) }
    if (lines.isEmpty()) return
    // Case first, so the dashed case line lies under the two buds
    val model = remember(lines) {
        CartesianChartModel(LineCartesianLayerModel.build { for (l in lines.sortedBy { !it.key.startsWith("C") }) series(l.x, l.y, key = l.key) })
    }
    val bands = remember(samples) { ChartData.chargeBands(samples, end) }
    val maxX = (end - origin).toDouble() / HOUR_MS

    val bud = { c: Color -> LineCartesianLayer.LineStroke.Continuous(2.dp, StrokeCap.Round) to c }
    val left = LineCartesianLayer.rememberLine(LineCartesianLayer.LineFill.single(Fill(colors[0])), bud(colors[0]).first, interpolator = Step)
    val right = LineCartesianLayer.rememberLine(LineCartesianLayer.LineFill.single(Fill(colors[1])), bud(colors[1]).first, interpolator = Step)
    val case = LineCartesianLayer.rememberLine(
        LineCartesianLayer.LineFill.single(Fill(colors[2].copy(alpha = 0.7f))),
        LineCartesianLayer.LineStroke.Dashed(1.5.dp, dashLength = 4.dp, gapLength = 3.dp),
        interpolator = Step,
    )
    val provider = remember(left, right, case) {
        LineCartesianLayer.LineProvider { key, _, _ -> when (key.toString().first()) { 'L' -> left; 'R' -> right; else -> case } }
    }
    val layer = rememberLineCartesianLayer(
        lineProvider = provider,
        rangeProvider = remember(maxX) { CartesianLayerRangeProvider.fixed(minX = 0.0, maxX = maxX, minY = 0.0, maxY = 100.0) },
    )
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val axisText = rememberTextComponent(TextStyle(color = muted, fontSize = 11.sp))
    val grid = rememberLineComponent(Fill(MaterialTheme.colorScheme.outlineVariant), 1.dp)
    val timeFormat = remember(origin, span) {
        CartesianValueFormatter { _, x, _ ->
            val t = Instant.ofEpochMilli(origin + (x * HOUR_MS).toLong()).atZone(zoneId)
            t.format(if (span > 7 * 24 * HOUR_MS) fmtDate else if (span > 24 * HOUR_MS) fmtDay else fmtHm)
        }
    }
    val markerLabel = rememberTextComponent(
        TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp),
        padding = Insets(8.dp, 4.dp),
        background = rememberShapeComponent(Fill(MaterialTheme.colorScheme.surfaceContainerHighest), RoundedCornerShape(8.dp)),
    )
    val res = LocalResources.current
    val caseName = res.getString(R.string.case_label)
    val markerText = remember(origin, span, res) {
        DefaultCartesianMarker.ValueFormatter { _, targets ->
            val x = targets.firstOrNull()?.x ?: 0.0
            val time = Instant.ofEpochMilli(origin + (x * HOUR_MS).toLong()).atZone(zoneId).format(if (span > 24 * HOUR_MS) fmtDayHm else fmtHm)
            val values = targets.filterIsInstance<LineCartesianLayerMarkerTarget>().flatMap { it.points }
                .sortedBy { "LRC".indexOf(it.entry.seriesKey.toString().first()) }
                .joinToString(" · ") { "${it.entry.seriesKey.toString().first().let { c -> if (c == 'C') caseName else c.toString() }} ${res.percent(it.entry.y.toInt())}" }
            "$time  $values"
        }
    }
    val stripColor = colors[0].copy(alpha = 0.55f)
    val charging = remember(bands, origin, stripColor) { ChargeStrip(bands.map { (it.first - origin).toDouble() / HOUR_MS to (it.last - origin).toDouble() / HOUR_MS }, stripColor) }

    val chart = rememberCartesianChart(
        layer,
        startAxis = VerticalAxis.rememberStart(
            line = null, label = axisText, tick = null, guideline = grid,
            valueFormatter = remember(res) { CartesianValueFormatter { _, y, _ -> res.percent(y.toInt()) } },
            itemPlacer = remember { VerticalAxis.ItemPlacer.step({ 50.0 }) },
        ),
        bottomAxis = HorizontalAxis.rememberBottom(
            line = grid, label = axisText, guideline = null, valueFormatter = timeFormat,
            itemPlacer = remember(stepH) { HorizontalAxis.ItemPlacer.aligned(spacing = { stepH }, addExtremeLabelPadding = false) },
        ),
        marker = rememberDefaultCartesianMarker(markerLabel, markerText, guideline = rememberLineComponent(Fill(muted), 1.dp)),
        decorations = listOf(charging),
        getXStep = { _, _, _ -> 1.0 },
    )
    // A new range starts fully zoomed out at "now"
    key(span) {
        CartesianChartHost(
            chart,
            model,
            modifier = Modifier.fillMaxWidth().height(190.dp).padding(top = 8.dp).semantics { contentDescription = description },
            scrollState = rememberVicoScrollState(initialScroll = Scroll.Absolute.End),
            zoomState = rememberVicoZoomState(initialZoom = remember { Zoom.Content }, minZoom = Zoom.Content),
        )
    }
}

/** Charging phases as a rounded strip along the bottom of the plot (x in hours), min 4 dp wide. */
private class ChargeStrip(private val bands: List<Pair<Double, Double>>, color: Color) : Decoration {
    private val paint = Paint().apply { this.color = color }

    override fun drawUnderLayers(context: CartesianDrawingContext) = with(context) {
        val strip = 6.dp.pixels
        fun px(x: Double) = layerBounds.left + layerDimensions.startPadding - scroll +
            ((x - ranges.minX) / ranges.xStep * layerDimensions.xSpacing).toFloat()
        for ((from, until) in bands) {
            val x1 = px(from)
            val x2 = maxOf(px(until), x1 + 4.dp.pixels)
            if (x2 < layerBounds.left || x1 > layerBounds.right) continue
            canvas.drawRoundRect(x1, layerBounds.bottom - strip, x2, layerBounds.bottom, strip / 2, strip / 2, paint)
        }
    }
}

/** Start of the label step that contains [time]: whole hour, 6-hour block, day, or Monday. */
private fun alignedOrigin(time: Long, stepH: Int): Long {
    var t = Instant.ofEpochMilli(time).atZone(zoneId).truncatedTo(ChronoUnit.HOURS)
    t = when (stepH) {
        1 -> t
        6 -> t.withHour(t.hour - t.hour % 6)
        24 -> t.truncatedTo(ChronoUnit.DAYS)
        else -> t.truncatedTo(ChronoUnit.DAYS).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    return t.toInstant().toEpochMilli()
}
