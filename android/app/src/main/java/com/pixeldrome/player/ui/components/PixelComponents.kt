package com.pixeldrome.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelAmberDark
import com.pixeldrome.player.ui.theme.PixelAmberInk
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelBodyFont
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelLime
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelRed
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlin.random.Random

/* ------------------------------------------------------------------ */
/* Buttons                                                             */
/* ------------------------------------------------------------------ */

/**
 * Arcade button: flat fill, 2px hard border, 4px offset shadow block.
 * Pressing translates the button onto its shadow (arcade press).
 */
@Composable
fun PixelButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = PixelAmber,
    shadowColor: Color = PixelAmberDark,
    textColor: Color = PixelAmberInk,
    onClick: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val offset = if (pressed) 4.dp else 0.dp

    Box(modifier = modifier.padding(end = 4.dp, bottom = 4.dp)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .background(if (enabled) shadowColor else PixelSurfaceAlt)
        )
        Box(
            Modifier
                .offset(x = offset, y = offset)
                .background(if (enabled) color else PixelSurfaceAlt)
                .border(2.dp, PixelOutline)
                .pointerInput(enabled) {
                    detectTapGestures(
                        onPress = {
                            if (enabled) {
                                pressed = true
                                tryAwaitRelease()
                                pressed = false
                            }
                        },
                        onTap = { if (enabled) onClick() },
                    )
                }
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) textColor else PixelTextDim,
            )
        }
    }
}

/** Small square toggle-ish chip (tabs, filters, mode switches). */
@Composable
fun PixelTab(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .background(if (selected) PixelAmber else PixelSurface)
            .border(2.dp, PixelOutline)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) PixelAmberInk else PixelTextDim,
        )
    }
}

/* ------------------------------------------------------------------ */
/* Inputs                                                              */
/* ------------------------------------------------------------------ */

@Composable
fun PixelTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    testTag: String? = null,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = PixelTextDim,
        )
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = PixelText,
                fontFamily = PixelBodyFont,
                fontSize = 16.sp,
            ),
            cursorBrush = SolidColor(PixelAmber),
            visualTransformation = if (isPassword) PasswordVisualTransformation()
            else VisualTransformation.None,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .background(PixelSurfaceAlt)
                .border(2.dp, PixelOutline)
                .padding(12.dp),
        )
    }
}

/* ------------------------------------------------------------------ */
/* Progress                                                            */
/* ------------------------------------------------------------------ */

/**
 * Segmented progress: amber blocks in a 2px outlined well.
 * The cyan playhead snaps to the block grid — no smooth slide.
 */
@Composable
fun PixelProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    onSeek: ((Float) -> Unit)? = null,
) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(16.dp)
            .background(PixelSurfaceAlt)
            .border(2.dp, PixelOutline)
            .then(
                if (onSeek != null) {
                    Modifier.pointerInput(onSeek) {
                        detectTapGestures { offset ->
                            onSeek((offset.x / size.width).coerceIn(0f, 1f))
                        }
                    }
                } else Modifier
            )
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(PixelAmber)
        )
        // cyan playhead column
        Spacer(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .drawWithContent {
                    val x = (size.width * fraction).coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
                    drawRect(
                        color = PixelCyan,
                        topLeft = Offset(x - 2.dp.toPx(), 0f),
                        size = Size(4.dp.toPx(), size.height),
                    )
                }
        )
    }
}

/* ------------------------------------------------------------------ */
/* Misc                                                                */
/* ------------------------------------------------------------------ */

@Composable
fun PixelSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.titleMedium,
        color = PixelAmber,
        modifier = modifier.padding(vertical = 8.dp),
    )
}

@Composable
fun PixelEmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            color = PixelTextDim,
            textAlign = TextAlign.Center,
        )
    }
}

/** CRT scanline overlay — pure decoration. */
@Composable
fun ScanlineOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val step = 6.dp.toPx()
        val line = step / 2f
        var y = 0f
        while (y < size.height) {
            drawRect(
                color = Color.Black.copy(alpha = 0.05f),
                topLeft = Offset(0f, y),
                size = Size(size.width, line),
            )
            y += step
        }
    }
}

/* ------------------------------------------------------------------ */
/* Likes (♥)                                                           */
/* ------------------------------------------------------------------ */

/**
 * Pixel heart sprite (8x6 grid, hand-plotted like every other icon).
 * Filled = PixelRed "liked", outline = dim "not liked".
 */
@Composable
fun PixelHeart(liked: Boolean, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val cells = if (liked) HEART_FILLED else HEART_OUTLINE
    val color = if (liked) PixelRed else PixelTextDim
    Canvas(modifier.size(size)) {
        val cw = this.size.width / 8f
        val ch = this.size.height / 6f
        cells.forEachIndexed { row, line ->
            line.forEachIndexed { col, c ->
                if (c == 'X') {
                    drawRect(
                        color = color,
                        topLeft = Offset(col * cw, row * ch),
                        size = Size(cw + 0.5f, ch + 0.5f),
                    )
                }
            }
        }
    }
}

private val HEART_FILLED = listOf(
    ".XX..XX.",
    "XXXXXXXX",
    "XXXXXXXX",
    ".XXXXXX.",
    "..XXXX..",
    "...XX...",
).map { it.toCharArray().toList() }

private val HEART_OUTLINE = listOf(
    ".XX..XX.",
    "XX....XX",
    "X......X",
    ".X....X.",
    "..X..X..",
    "...XX...",
).map { it.toCharArray().toList() }

/** Tappable like heart with selected semantics for e2e. */
@Composable
fun LikeButton(
    trackId: String,
    liked: Boolean,
    modifier: Modifier = Modifier,
    onToggle: (Boolean) -> Unit,
) {
    Box(
        modifier = modifier
            .testTag("like_$trackId")
            .selectable(selected = liked, role = Role.Checkbox, onClick = { onToggle(!liked) })
            .padding(8.dp),
    ) {
        PixelHeart(liked = liked, size = 22.dp)
    }
}

/* ------------------------------------------------------------------ */
/* Images                                                              */
/* ------------------------------------------------------------------ */

/**
 * Cover art with the signature pixel-dither treatment applied to every load.
 * (Coil 2 has no global transformation hook — always use this instead of a
 * raw AsyncImage so artwork stays on-palette.)
 */
@Composable
fun PixelImage(
    model: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val request = remember(model) {
        ImageRequest.Builder(context)
            .data(model)
            .transformations(PixelDitherTransformation())
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
    )
}

/* ------------------------------------------------------------------ */
/* Now-playing mini bar                                                */
/* ------------------------------------------------------------------ */

/** Persistent 64px bar above the bottom edge when a track is loaded. */
@Composable
fun NowPlayingBar(
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by PlayerRepository.state.collectAsState()
    if (state.trackId == null) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(PixelSurface)
            .border(2.dp, PixelOutline)
            .testTag("now_playing_bar")
            .clickable(onClick = onOpen)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(PixelSurfaceAlt)
                .border(2.dp, PixelOutline)
        ) {
            PixelImage(
                model = state.artUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = state.title.ifEmpty { "NO TRACK" },
                style = MaterialTheme.typography.bodyMedium,
                color = PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = state.artist.ifEmpty { "—" },
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (state.isPlaying) "▶" else "❚❚",
            style = MaterialTheme.typography.titleMedium,
            color = if (state.isPlaying) PixelLime else PixelTextDim,
            modifier = Modifier
                .clickable { PlayerRepository.togglePlayPause() }
                .padding(8.dp),
        )
    }
}

/* ------------------------------------------------------------------ */
/* Pixel visualizer                                                    */
/* ------------------------------------------------------------------ */

/**
 * Sprite-bar visualizer driven by the real audio spectrum
 * ([com.pixeldrome.player.playback.Spectrum]), updated at a coarse ~12fps
 * cadence (stutter on purpose). Levels are quantized to 16 steps.
 */
@Composable
fun PixelVisualizer(
    active: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = PixelCyan,
    peakColor: Color = PixelAmber,
) {
    val bands by com.pixeldrome.player.playback.Spectrum.bands.collectAsState()

    Canvas(modifier) {
        val columns = bands.size
        if (columns == 0) return@Canvas
        val cellWidth = size.width / columns
        val blockHeight = size.height / 16f
        bands.forEachIndexed { index, height ->
            if (height <= 0 || !active) {
                // idle: a single dim block at the floor
                drawRect(
                    color = barColor.copy(alpha = 0.35f),
                    topLeft = Offset(index * cellWidth, size.height - blockHeight),
                    size = Size(cellWidth * 0.8f, blockHeight * 0.8f),
                )
            } else {
                repeat(height) { level ->
                    drawRect(
                        color = if (level == height - 1) peakColor else barColor,
                        topLeft = Offset(index * cellWidth, size.height - (level + 1) * blockHeight),
                        size = Size(cellWidth * 0.8f, blockHeight * 0.8f),
                    )
                }
            }
        }
    }
}

/** Standard full-width screen scaffold padding. */
val ScreenPadding = 16.dp

@Composable
fun PixelScreenBox(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .padding(ScreenPadding)
    ) {
        content()
    }
}
