package app.airctl.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.unit.sp
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.airctl.Prefs
import app.airctl.earbuds
import app.airctl.protocol.color
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme

/**
 * Seed per earbud colour for the optional earbud theme: own, slightly warm values (not the vendor's colour codes),
 * so black and white earbuds still give a scheme with some warmth instead of plain grey.
 */
private val earbudSeeds = mapOf(
    "black" to Color(0xFF4A5468), // graphite with a hint of blue
    "white" to Color(0xFFC8B49A), // warm sand
    "green" to Color(0xFF6E8F6F), // sage
    "pink" to Color(0xFFD48FA3), // rosé
)

/**
 * Material 3 Expressive with springy motion. Colours from the wallpaper (Material You) by default; with the setting
 * "Farben der Earbuds" from the earbuds' own colour via MaterialKolor. The colour is the stored one, so the theme does
 * not jump when a connection comes or goes.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AirTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()
    val state by ctx.earbuds.state.collectAsStateWithLifecycle()
    val seed = if (state.earbudColors) earbudSeeds[state.earbuds.color ?: Prefs.of(ctx).getString(Prefs.COLOR, null)] else null
    val scheme = remember(seed, dark) {
        if (seed != null) dynamicColorScheme(seedColor = seed, isDark = dark, style = PaletteStyle.TonalSpot)
        else if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        // Softer cards than the 12 dp default; sheets and dialogs keep their 28 dp
        shapes = Shapes(medium = RoundedCornerShape(20.dp)),
        // Nothing below 12 sp
        typography = Typography().let { it.copy(labelSmall = it.labelSmall.copy(fontSize = 12.sp)) },
        content = content,
    )
}

/** Short notes with an action ("Undo"), shown at the bottom of every page. */
val LocalSnackbar = androidx.compose.runtime.staticCompositionLocalOf { androidx.compose.material3.SnackbarHostState() }
