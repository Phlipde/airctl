package app.airctl.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.airctl.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Degrees between two notches; 7 notches span 100° on each side, as in the official app. */
private const val STEP = 100f / 6
private const val CIRCLE = 0.78f // circle radius as share of half the size
private const val ARC = 0.92f // slider arc radius as share of half the size
private const val LINES = 16 // thin lines above and below the main line

private fun rad(deg: Float) = deg * PI.toFloat() / 180f

/** Height of a level on the arcs (and so of the curve ends): the knob's y offset, positive = up. */
private fun lift(level: Float, arc: Float) = arc * sin(rad(level * STEP))

/**
 * Circle of lines bent by bass (left) and treble (right): the strong main line runs flat at the bass knob's height,
 * through the centre and flat at the treble knob's height; the other lines are squeezed between it and the circle's
 * top/bottom. When [editable], two arcs with 7 notches each sit beside the circle: left = bass, right = treble,
 * dragged or tapped like in the official app. [onChange] per notch while dragging, [onDone] on release.
 */
@Composable
internal fun SoundDial(
    bass: Int,
    treble: Int,
    editable: Boolean,
    onChange: (left: Boolean, level: Int) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier,
) {
    val b by animateFloatAsState(bass.toFloat(), tween(300), label = "bass")
    val t by animateFloatAsState(treble.toFloat(), tween(300), label = "treble")
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val strong = MaterialTheme.colorScheme.primary
    val thin = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    val track = MaterialTheme.colorScheme.outlineVariant
    val bassLabel = stringResource(R.string.audio_eq_bass)
    val trebleLabel = stringResource(R.string.audio_eq_treble)

    Box(
        modifier.aspectRatio(1f).pointerInput(editable) {
            if (!editable) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown()
                val c = Offset(size.width / 2f, size.height / 2f)
                // Only touches on the ring take the slider; the inside keeps scrolling the page
                if ((down.position - c).getDistance() < size.width / 2f * (CIRCLE - 0.08f)) return@awaitEachGesture
                val left = down.position.x < c.x
                fun pick(p: Offset) {
                    val a = atan2(p.y - c.y, p.x - c.x) * 180f / PI.toFloat() // −180..180, screen y down
                    val level = if (left) ((if (a < 0) a + 360f else a) - 180f) / STEP else -a / STEP
                    change(left, level.roundToInt().coerceIn(-3, 3))
                }
                down.consume()
                pick(down.position)
                drag(down.id) { it.consume(); pick(it.position) }
                done()
            }
        },
    ) {
        Canvas(Modifier.matchParentSize().clearAndSetSemantics {}) {
            drawLines(b, t, strong, thin)
            if (editable) {
                drawSlider(true, b, track, strong)
                drawSlider(false, t, track, strong)
            }
        }
        // TalkBack: each half is one slider −3…+3 (the arcs themselves are drawn above)
        if (editable) Row(Modifier.matchParentSize()) {
            listOf(true to bass, false to treble).forEach { (left, v) ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics {
                        contentDescription = if (left) bassLabel else trebleLabel
                        stateDescription = if (v > 0) "+$v" else "$v"
                        progressBarRangeInfo = ProgressBarRangeInfo(v.toFloat(), -3f..3f, 5)
                        setProgress { change(left, it.roundToInt().coerceIn(-3, 3)); done(); true }
                    },
                )
            }
        }
    }
}

private fun DrawScope.drawLines(b: Float, t: Float, strong: Color, thin: Color) {
    val half = size.minDimension / 2
    val r = half * CIRCLE
    val arc = half * ARC
    val c = center
    val top = c.y - r
    val bottom = c.y + r
    val yL = c.y - lift(b, arc)
    val yR = c.y - lift(t, arc)
    // Main line: flat at the bass height, through the centre, flat at the treble height
    // Two Hermite halves sharing one steep slope m at the centre (no kink); m kept ≤ 3·Δ/half so neither half
    // overshoots, and 0 when both ends lie on the same side (curve dips to the centre and back)
    val d1 = c.y - yL
    val d2 = yR - c.y
    val m = if (d1 * d2 <= 0f) 0f else kotlin.math.sign(d1) * 5.4f * minOf(kotlin.math.abs(d1), kotlin.math.abs(d2))
    fun hermite(s: Float, y0: Float, m0: Float, y1: Float, m1: Float): Float {
        val s2 = s * s
        val s3 = s2 * s
        return (2 * s3 - 3 * s2 + 1) * y0 + (s3 - 2 * s2 + s) * 0.5f * m0 + (-2 * s3 + 3 * s2) * y1 + (s3 - s2) * 0.5f * m1
    }
    fun main(u: Float) = if (u < 0.5f) hermite(u * 2, yL, 0f, c.y, m) else hermite(u * 2 - 1, c.y, m, yR, 0f)
    val steps = 64
    val xs = FloatArray(steps + 1) { c.x - r + 2 * r * it / steps }
    val ys = FloatArray(steps + 1) { main(it.toFloat() / steps) }
    fun line(y: (Float) -> Float) = Path().apply {
        for (s in 0..steps) if (s == 0) moveTo(xs[s], y(ys[s])) else lineTo(xs[s], y(ys[s]))
    }
    val circle = Path().apply { addOval(Rect(c, r)) }
    clipPath(circle) {
        val thinStroke = Stroke(1.5.dp.toPx())
        for (k in 1..LINES) {
            val f = k.toFloat() / (LINES + 1)
            drawPath(line { top + (it - top) * (1 - f) }, thin, style = thinStroke)
            drawPath(line { it + (bottom - it) * f }, thin, style = thinStroke)
        }
        drawPath(line { it }, strong, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Left arc 130°…230° (bass), right arc −50°…50° (treble); notches, the stretch from 0 to the value, and the knob. */
private fun DrawScope.drawSlider(left: Boolean, value: Float, track: Color, strong: Color) {
    val arc = size.minDimension / 2 * ARC
    val box = Rect(center, arc)
    val mid = if (left) 180f else 0f
    // Angle of a level: up is negative on screen, so treble goes the other way round
    fun angle(level: Float) = if (left) mid + level * STEP else mid - level * STEP
    drawArc(track, mid - 3 * STEP, 6 * STEP, false, box.topLeft, Size(box.width, box.height), style = Stroke(2.dp.toPx()))
    for (i in -3..3) {
        val a = rad(angle(i.toFloat()))
        val dir = Offset(cos(a), sin(a))
        drawLine(track, center + dir * (arc - 5.dp.toPx()), center + dir * (arc + 5.dp.toPx()), 2.dp.toPx())
    }
    val from = minOf(mid, angle(value))
    drawArc(strong, from, kotlin.math.abs(angle(value) - mid), false, box.topLeft, Size(box.width, box.height), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    val a = rad(angle(value))
    drawCircle(strong, 9.dp.toPx(), center + Offset(cos(a), sin(a)) * arc)
}
