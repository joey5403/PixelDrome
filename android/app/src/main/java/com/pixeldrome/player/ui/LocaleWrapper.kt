package com.pixeldrome.player.ui

import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Applies the user's language choice to the whole UI tree.
 * "" follows the system locale; "en"/"zh" force one.
 *
 * The composition structure is identical for every language value so that
 * switching languages never rebuilds the tree (nav state survives).
 */
@Composable
fun LocaleWrapper(language: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val localized = remember(language) {
        if (language.isEmpty()) {
            context
        } else {
            val config = Configuration(context.resources.configuration)
            config.setLocale(Locale.forLanguageTag(if (language == "zh") "zh-CN" else "en"))
            val localizedContext = context.createConfigurationContext(config)
            // Wrap the ORIGINAL context: LocalContext consumers must still be able
            // to walk up to the Activity (ActivityResultRegistryOwner & friends do
            // exactly that) — a bare configuration context breaks that chain and
            // crashes rememberLauncherForActivityResult. Resources are served from
            // the localized context instead.
            object : ContextWrapper(context) {
                override fun getResources(): Resources = localizedContext.resources
                override fun getTheme(): Resources.Theme = localizedContext.theme
                override fun getAssets(): AssetManager = localizedContext.assets
            }
        }
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
    ) {
        content()
    }
}
