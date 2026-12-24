package com.pixeldrome.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/**
 * CRT power-on: a white line snaps open vertically (~400ms), then fades.
 * Pure decoration — see docs/DESIGN.md (Motion).
 */
@Composable
fun CrtBootAnimation(onDone: () -> Unit) {
    val progress = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(400, easing = LinearEasing))
        visible = false
        onDone()
    }

    if (visible) {
        Canvas(Modifier.fillMaxSize()) {
            val p = progress.value
            val expand = (p / 0.7f).coerceAtMost(1f)
            val alpha = if (p < 0.7f) 0.9f else (0.9f * (1f - (p - 0.7f) / 0.3f))
            val halfHeight = size.height / 2f * expand
            drawRect(
                color = Color.White.copy(alpha = alpha),
                topLeft = Offset(0f, size.height / 2f - halfHeight),
                size = Size(size.width, halfHeight * 2f),
            )
        }
    }
}
