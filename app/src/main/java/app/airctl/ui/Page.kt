package app.airctl.ui

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.airctl.R

/** Every screen of the app; back goes to [parent]. */
enum class Page(@StringRes val title: Int, val parent: Page?) {
    Home(R.string.app_name, null),
    Equalizer(R.string.home_equalizer, Home),
    Devices(R.string.device_ui_title, Home),
    Settings(R.string.home_settings, Home),
    Touch(R.string.audio_touch_title, Settings),
    Care(R.string.device_ui_care_title, Settings),
    Find(R.string.settings_find, Settings),
    Rules(R.string.rules_title, Settings),
    Battery(R.string.settings_battery, Settings),
    App(R.string.more_app_title, Settings),
    Backup(R.string.config_ui_title, Settings),
    About(R.string.settings_about, Settings),
    Debug(R.string.main_open_debug, About),
    ;

    val depth: Int get() = generateSequence(this) { it.parent }.count()
}

/** Title of the open page; a card with the same title leaves it out instead of repeating it. */
internal val LocalPageTitle = compositionLocalOf<String?> { null }

/** Subpage: back arrow and title, below it the page's cards. */
@Composable
internal fun SubPage(page: Page, contentPadding: PaddingValues, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    val title = stringResource(page.title)
    CompositionLocalProvider(LocalPageTitle provides title) {
        LazyColumn(
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.more_back))
                    }
                    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 4.dp).semantics { heading() })
                }
            }
            content()
        }
    }
}

/** With some wallpaper palettes Material would give cards the muted text colour, titles included. */
@Composable
internal fun cardColors() = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface)

@Composable
internal fun SectionCard(title: String?, content: @Composable () -> Unit) {
    val shown = title?.takeIf { it != LocalPageTitle.current }
    Card(Modifier.fillMaxWidth(), colors = cardColors()) {
        Column(Modifier.padding(16.dp)) {
            if (shown != null) Text(shown, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp).semantics { heading() })
            content()
        }
    }
}

/** One choice of a few: round icons with the name below, or slim bars when there are no icons. The mark glides to the new choice. */
@Composable
internal fun ChoiceRow(options: List<Int>, selected: Int?, enabled: Boolean, onSelect: (Int) -> Unit, icon: ((Int) -> Int)? = null, label: (Int) -> String) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val index = options.indexOf(selected)
    // Two speeds: the mark stretches to an oval on its way and rounds up again at the end
    val head by animateFloatAsState(index.coerceAtLeast(0).toFloat(), tween(180), label = "head")
    val tail by animateFloatAsState(index.coerceAtLeast(0).toFloat(), tween(300), label = "tail")
    val gap = 4.dp
    Row(
        Modifier.fillMaxWidth().selectableGroup().alpha(if (enabled) 1f else 0.5f).drawBehind {
            val cell = (size.width - gap.toPx() * (options.size - 1)) / options.size
            val mark = if (icon != null) Size(60.dp.toPx(), 60.dp.toPx()) else Size(cell - 12.dp.toPx(), 8.dp.toPx())
            fun left(i: Float) = i * (cell + gap.toPx()) + (cell - mark.width) / 2
            fun pill(color: Color, from: Float, to: Float) =
                drawRoundRect(color, Offset(left(from), 8.dp.toPx()), Size(left(to) - left(from) + mark.width, mark.height), CornerRadius(mark.height / 2))
            for (i in options.indices) pill(colors.onSurface.copy(alpha = 0.1f), i.toFloat(), i.toFloat())
            if (index >= 0) pill(colors.primary, minOf(head, tail), maxOf(head, tail))
        },
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (option in options) {
            val on = option == selected
            val press = remember { MutableInteractionSource() }
            val tint by animateColorAsState(if (on) colors.onPrimary else colors.onSurface, tween(180), label = "tint")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
                    .selectable(on, press, indication = null, enabled = enabled, role = Role.RadioButton) {
                        if (!on) {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(option)
                        }
                    }
                    .heightIn(min = 48.dp).padding(horizontal = 2.dp, vertical = 8.dp),
            ) {
                // Same size as the mark drawn behind; the whole column takes the tap, only the mark shows it
                val mark = if (icon != null) Modifier.size(60.dp) else Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(8.dp)
                Box(mark.clip(CircleShape).indication(press, LocalIndication.current), contentAlignment = Alignment.Center) {
                    if (icon != null) Icon(painterResource(icon(option)), contentDescription = null, Modifier.size(26.dp), tint = tint)
                }
                // Shrinks only with a large system font, instead of clipping "Transparenz"
                val style = MaterialTheme.typography.labelMedium
                BasicText(
                    label(option),
                    maxLines = 1,
                    style = style.copy(color = if (on) colors.onSurface else colors.onSurfaceVariant),
                    autoSize = TextAutoSize.StepBased(minFontSize = with(LocalDensity.current) { 9.dp.toSp() }, maxFontSize = style.fontSize),
                )
            }
        }
    }
}
