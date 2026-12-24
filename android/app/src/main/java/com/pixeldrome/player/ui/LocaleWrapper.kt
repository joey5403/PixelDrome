package com.pixeldrome.player.ui

import android.content.res.Configuration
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
            context.createConfigurationContext(config)
        }
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides localized.resources.configuration,
    ) {
        content()
    }
}
