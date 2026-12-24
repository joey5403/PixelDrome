package com.pixeldrome.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
