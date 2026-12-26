package com.pixeldrome.player

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.pixeldrome.player.playback.PlayerRepository
import kotlinx.coroutines.flow.first
import com.pixeldrome.player.ui.PixelDromeNavHost
import com.pixeldrome.player.ui.components.CrtBootAnimation
import com.pixeldrome.player.ui.components.ScanlineOverlay
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelDromeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelDromeTheme {
                val appearance by (application as PixelDromeApp).container
                    .settingsRepository.appearance
                    .collectAsState(initial = com.pixeldrome.player.data.Appearance())
                com.pixeldrome.player.ui.LocaleWrapper(appearance.language) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(PixelBg)
                ) {
                    PixelDromeNavHost()
                    NotificationPermissionPrompt()
                    var crtBoot by remember { mutableStateOf(true) }
                    if (crtBoot) CrtBootAnimation(onDone = { crtBoot = false })
                    val appearance by (application as PixelDromeApp).container
                        .settingsRepository.appearance
                        .collectAsState(initial = com.pixeldrome.player.data.Appearance())
                    LaunchedEffect(appearance.sounds) {
                        com.pixeldrome.player.playback.UiSounds.enabled = appearance.sounds
                    }
                    LaunchedEffect(appearance.dynamicColor) {
                        com.pixeldrome.player.ui.theme.PixelPalette.colors =
                            if (appearance.dynamicColor) {
                                com.pixeldrome.player.ui.theme.monetPixelColors(this@MainActivity)
                                    ?: com.pixeldrome.player.ui.theme.PixelColors()
                            } else {
                                com.pixeldrome.player.ui.theme.PixelColors()
                            }
                    }
                    if (appearance.scanlines) ScanlineOverlay()
                }
                }
            }
        }
    }
}

/**
 * Android 13+: ask for POST_NOTIFICATIONS exactly once, lazily — when the first
 * track enters the player. Denial is a first-class outcome: playback, the
 * home-screen widget and the in-app controls all keep working (privacy default).
 * Below 13 the permission does not exist and this is a no-op.
 */
@Composable
private fun NotificationPermissionPrompt() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val app = LocalContext.current.applicationContext as PixelDromeApp
    val settings = app.container.settingsRepository
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* denial is fine — nothing to undo */ }
    val state by PlayerRepository.state.collectAsState()
    LaunchedEffect(state.trackId) {
        if (state.trackId == null) return@LaunchedEffect
        if (settings.notifPromptShown.first()) return@LaunchedEffect
        settings.markNotifPromptShown()
        val granted = ContextCompat.checkSelfPermission(
            app, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
