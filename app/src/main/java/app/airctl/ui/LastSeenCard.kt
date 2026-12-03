package app.airctl.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import app.airctl.LastSeen
import app.airctl.R
import kotlinx.coroutines.delay

/** For the disconnected home page: when the link dropped and, if saved, where. Nothing before the first disconnect. */
@Composable
internal fun LastSeenCard() {
    val ctx = LocalContext.current
    val current by remember { LastSeen.flow(ctx) }.collectAsStateWithLifecycle(remember { LastSeen.load(ctx) })
    val seen = current ?: return
    val owner = LocalLifecycleOwner.current
    // Restarts when the app comes back: reopened hours later, the old age would otherwise linger
    val now by produceState(System.currentTimeMillis(), seen) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = System.currentTimeMillis()
                delay(60_000)
            }
        }
    }
    val age = LocalResources.current.ageText(seen.at, now)
    SectionCard(stringResource(R.string.lastseen_title)) {
        val place = seen.place
        Text(if (place == null) age else stringResource(R.string.lastseen_with_place, age, place.accuracy), style = MaterialTheme.typography.bodyLarge)
        if (place != null) TextButton(onClick = {
            val geo = Uri.parse("geo:${place.coordinates}?q=${place.coordinates}") // q: sets a pin
            try {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, geo))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(ctx, R.string.lastseen_no_maps, Toast.LENGTH_SHORT).show()
            }
        }) { Text(stringResource(R.string.lastseen_open_maps)) }
    }
}

/** Opt-in for the place. Android wants two steps: location while using the app, then (own page) also while closed. */
@Composable
internal fun LastSeenSetting() = SectionCard(stringResource(R.string.lastseen_title)) {
    val ctx = LocalContext.current
    fun granted(permission: String) = ctx.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    var on by remember { mutableStateOf(LastSeen.placeOn(ctx)) }
    // Coarse is granted with both "precise" and "approximate"
    var allowed by remember { mutableStateOf(granted(Manifest.permission.ACCESS_COARSE_LOCATION)) }
    var always by remember { mutableStateOf(granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) }
    var denied by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        allowed = granted(Manifest.permission.ACCESS_COARSE_LOCATION)
        always = granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        onPauseOrDispose {}
    }
    fun switch(value: Boolean) {
        LastSeen.setPlaceOn(ctx, value)
        on = value
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        denied = result.values.none { it }
        if (!denied && Manifest.permission.ACCESS_COARSE_LOCATION in result) switch(true)
    }
    SettingRow(stringResource(R.string.lastseen_setting), stringResource(R.string.lastseen_setting_hint), on, {
        if (it) ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) else switch(false)
    })
    val missing = when {
        !allowed && (on || denied) -> stringResource(R.string.lastseen_denied)
        on && !always -> stringResource(R.string.lastseen_background, ctx.packageManager.backgroundPermissionOptionLabel)
        else -> return@SectionCard
    }
    HintText(missing)
    TextButton(onClick = {
        // After a denial Android may no longer react to a request, the app's settings page always works
        if (denied || !allowed) ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null)))
        else ask.launch(arrayOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
    }) { Text(stringResource(R.string.perm_open_settings)) }
}
