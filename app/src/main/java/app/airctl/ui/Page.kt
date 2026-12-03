package app.airctl.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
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

@Composable
internal fun SectionCard(title: String?, content: @Composable () -> Unit) {
    val shown = title?.takeIf { it != LocalPageTitle.current }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            if (shown != null) Text(shown, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp).semantics { heading() })
            content()
        }
    }
}

/** One choice of a few as an expressive connected button group; the chosen button rounds out to a pill. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ChoiceRow(options: List<Int>, selected: Int?, enabled: Boolean, minHeight: Dp, onSelect: (Int) -> Unit, firstWeight: Float = 1f, label: @Composable (Int) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween), modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, option ->
            ToggleButton(
                checked = selected == option,
                onCheckedChange = {
                    if (selected != option) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(option)
                    }
                },
                enabled = enabled,
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.weight(if (i == 0) firstWeight else 1f).heightIn(min = minHeight).semantics { role = Role.RadioButton },
            ) { label(option) }
        }
    }
}
