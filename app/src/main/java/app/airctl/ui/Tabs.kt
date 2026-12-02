package app.airctl.ui

import app.airctl.setDeviceMeta
import app.airctl.removeDevice
import app.airctl.setDeviceColor
import app.airctl.setMultipoint
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.semantics.Role
import app.airctl.protocol.Codes
import app.airctl.setAnc
import app.airctl.setBatteryProtect
import app.airctl.setBatterySaver
import app.airctl.setEq
import app.airctl.setEqCustom
import app.airctl.setGesture
import app.airctl.switchDevice
import android.content.Intent
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.airctl.Earbuds
import app.airctl.EarbudsService
import app.airctl.R
import app.airctl.Prefs
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import app.airctl.UiState
import app.airctl.protocol.shownName

/** The four bottom tabs (PRD 3.1). */
enum class Tab(@StringRes val label: Int, val icon: Int) {
    Overview(R.string.tab_overview, R.drawable.ic_tab_overview),
    Audio(R.string.tab_audio, R.drawable.ic_tab_audio),
    Battery(R.string.tab_battery, R.drawable.ic_tab_battery),
    More(R.string.tab_more, R.drawable.ic_tab_more),
}

/** Title of the open subpage; a card with the same title leaves it out instead of repeating it. */
internal val LocalPageTitle = compositionLocalOf<String?> { null }

@Composable
internal fun SectionCard(title: String?, content: @Composable () -> Unit) {
    val shown = title?.takeIf { it != LocalPageTitle.current }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            if (shown != null) Text(shown, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
            content()
        }
    }
}

@Composable
internal fun TabColumn(contentPadding: PaddingValues, content: LazyListScope.() -> Unit) = LazyColumn(
    contentPadding = contentPadding,
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.padding(horizontal = 16.dp),
    content = content,
)

/**
 * Order fixed by the PRD: connection (header) → battery/status → sound mode → multipoint. One screen without scrolling:
 * the picture takes the space the rest leaves, picture + battery values at most the upper half. Only when even a small
 * picture does not leave enough room (very large font, many devices) does the page scroll instead of clipping.
 */
@Composable
fun OverviewTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues, onOpenAudio: () -> Unit) {
    val e = state.earbuds
    val on = state.connected
    BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
        val density = LocalDensity.current
        var restPx by remember { mutableIntStateOf(0) }
        var rowPx by remember { mutableIntStateOf(0) }
        val rest = with(density) { restPx.toDp() }
        val row = with(density) { rowPx.toDp() }
        val image = (maxHeight - rest - 16.dp).coerceIn(MIN_HERO, (maxHeight / 2 - row).coerceAtLeast(MIN_HERO))
        // The rest is measured one frame late: hide the picture until then and fade it in at its size (no jump),
        // later size changes (connect, devices appear) glide instead of snapping
        val measured = restPx > 0
        val height = remember { Animatable(0f) }
        LaunchedEffect(image, measured) {
            if (!measured) return@LaunchedEffect
            if (height.value == 0f) height.snapTo(image.value) else height.animateTo(image.value, tween(300))
        }
        val alpha by animateFloatAsState(if (measured) 1f else 0f, tween(250), label = "hero")
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            HeroImage(state.shown, state.live, Modifier.height(if (measured) height.value.dp else image).graphicsLayer { this.alpha = alpha }.padding(bottom = 8.dp))
            Column(Modifier.onSizeChanged { restPx = it.height }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.onSizeChanged { rowPx = it.height }) { BatteryRow(state.shown, state.caseReading, state.live) }
                // Only with a connection: disabled controls are dead space; appended below, nothing above moves on connect
                FadeIn(on) { AncCard(e, on, vm::setAnc) }
                FadeIn(on && e.eqPreset != null) { PresetRow(e, on, onOpenAudio) }
                FadeIn(on && e.devices.isNotEmpty()) { MultipointPanel(state, vm::switchDevice, onManage = onOpenAudio) }
            }
        }
    }
}

/** Overview parts that arrive with the connection fade in (the picture glides to make room) instead of popping up. */
@Composable
private fun FadeIn(visible: Boolean, content: @Composable () -> Unit) =
    AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) { content() }

/** Smallest picture before the page starts to scroll. */
private val MIN_HERO = 72.dp

@Composable
fun AudioTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues) {
    val e = state.earbuds
    val on = state.connected
    TabColumn(contentPadding) {
        // Sound on top, multipoint below (noise control: overview; touch controls: Mehr)
        if (e.eqPreset != null) item { EqCard(e, on, vm::setEq, vm::setEqCustom) }
        if (e.devices.isNotEmpty() || e.multipoint != null) item {
            DevicesCard(e, state.deviceMeta, on, state.switching, vm::switchDevice, vm::setMultipoint, vm::setDeviceColor, vm::removeDevice, vm::setDeviceMeta)
        }
        if (e.eqPreset == null && e.devices.isEmpty() && e.multipoint == null) item {
            Text(stringResource(R.string.audio_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
fun BatteryTab(state: UiState, vm: Earbuds, contentPadding: PaddingValues) {
    val e = state.earbuds
    TabColumn(contentPadding) {
        item { BatteryCard(state.shown, state.caseReading, state.live) }
        item { BatteryStatsCard(state, vm::setBatterySaver) }
        e.batteryProtect?.let { item { ProtectCard(it, state.connected, vm::setBatteryProtect) } }
        item { AgingCard(e.left?.charging == true || e.right?.charging == true) }
    }
}

@Composable
private fun ProtectCard(protect: Boolean, enabled: Boolean, onSet: (Boolean) -> Unit) = SectionCard(stringResource(R.string.main_protect_title)) {
    SettingRow(
        stringResource(R.string.main_protect_row),
        stringResource(R.string.main_protect_hint),
        protect, onSet, enabled,
        status = stringResource(if (protect) R.string.main_protect_on else R.string.main_protect_off),
    )
}
