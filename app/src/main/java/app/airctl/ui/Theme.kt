package app.airctl.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** Material 3 Expressive with the phone's own colours (DESIGN.md: warmth through Material means, springy motion). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AirTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx),
        motionScheme = MotionScheme.expressive(),
        // Softer cards than the 12 dp default; sheets and dialogs keep their 28 dp
        shapes = Shapes(medium = RoundedCornerShape(20.dp)),
        content = content,
    )
}
