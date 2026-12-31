package com.pixeldrome.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pixeldrome.player.playback.PlayerRepository
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelAmberDark
import com.pixeldrome.player.ui.theme.PixelAmberInk
import com.pixeldrome.player.ui.theme.PixelControlOutline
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
    btnTag: String? = null,
    minHeight: androidx.compose.ui.unit.Dp = 48.dp,
    onClick: () -> Unit,
) {
    val touch = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val offset = if (pressed) 4.dp else 0.dp

    Box(Modifier.padding(end = 4.dp, bottom = 4.dp)) {
        if (enabled) Box(
            Modifier
                .matchParentSize()
                .offset(x = 4.dp, y = 4.dp)
                .background(shadowColor)
        )
        Box(
            modifier
                .offset(x = offset, y = offset)
                .background(if (enabled) color else PixelSurfaceAlt)
                .border(2.dp, PixelOutline)
                .then(if (btnTag != null) Modifier.testTag(btnTag) else Modifier)
                .clickable(interactionSource = touch, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                .sizeIn(minWidth = 48.dp, minHeight = minHeight)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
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
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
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
                .border(2.dp, PixelControlOutline)
                .sizeIn(minHeight = 48.dp)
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
/**
 * Static scanline sheet, rasterised ONCE per size (M14): replaying ~135
 * drawRect ops every frame was pure RenderThread tax on every screen — now
 * one cached bitmap and one blit per frame. Pixels are unchanged.
 */
@Composable
fun ScanlineOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxSize()
            .systemBarsPadding()
            .drawWithCache {
                val step = 6.dp.toPx()
                val line = step / 2f
                val sheet = androidx.compose.ui.graphics.ImageBitmap(
                    size.width.toInt().coerceAtLeast(1),
                    size.height.toInt().coerceAtLeast(1),
                )
                val canvas = androidx.compose.ui.graphics.Canvas(sheet)
                val paint = androidx.compose.ui.graphics.Paint().apply {
                    color = Color.Black.copy(alpha = 0.03f)
                }
                var y = 0f
                while (y < size.height) {
                    canvas.drawRect(0f, y, size.width, y + line, paint)
                    y += step
                }
                onDrawBehind { drawImage(sheet) }
            }
    )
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
/* Row queue menu (DESIGN.md TrackRow: "duration + a 3-dot menu")      */
/* ------------------------------------------------------------------ */

/**
 * The row's 3-dot menu — hand-plotted sprite, hard-edged pixel popup.
 * Carries the queue moves (M15): PLAY NEXT / ADD TO QUEUE. The sprite is
 * three 2×1 blocks on the 8×6 grid (PixelHeart's plotting style).
 */
@Composable
fun RowQueueMenu(
    trackId: String,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    // Resolve labels in the PARENT composition: inside a Popup window the
    // string resolution falls back to the device locale and ignores the
    // user's forced language (caught by the bilingual journey — the zh run
    // saw an English menu).
    val moreLabel = stringResource(R.string.more)
    val playNextLabel = stringResource(R.string.play_next)
    val addLabel = stringResource(R.string.add_to_queue)
    Box(modifier) {
        Box(
            Modifier
                .size(32.dp)
                .testTag("queue_menu_$trackId")
                .semantics { contentDescription = moreLabel }
                .clickable { open = true }
                .padding(6.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cw = size.width / 8f
                val ch = size.height / 6f
                for (row in 0..2) {
                    drawRect(
                        color = PixelTextDim,
                        topLeft = Offset(3f * cw, (2 * row + 1f) * ch),
                        size = Size(2f * cw, ch),
                    )
                }
            }
        }
        if (open) {
            Popup(
                onDismissRequest = { open = false },
                alignment = Alignment.TopEnd,
            ) {
                Column(
                    Modifier
                        .background(PixelSurface)
                        .border(2.dp, PixelOutline)
                        .padding(4.dp)
                ) {
                    RowQueueMenuAction(playNextLabel) {
                        open = false; onPlayNext()
                    }
                    RowQueueMenuAction(addLabel) {
                        open = false; onAddToQueue()
                    }
                }
            }
        }
    }
}

@Composable
private fun RowQueueMenuAction(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = PixelText,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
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
    onQueue: (() -> Unit)? = null,
) {
    val view by PlayerRepository.viewState.collectAsState()
    if (view.trackId == null) return

    val progress = PlayerRepository.progress.collectAsState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(PixelSurface)
            .border(2.dp, PixelOutline)
            .drawWithContent {
                drawContent()
                val (position, duration) = progress.value
                if (duration > 0L) {
                    val fraction = (position.toFloat() / duration).coerceIn(0f, 1f)
                    drawRect(PixelAmber, size = androidx.compose.ui.geometry.Size(size.width * fraction, 2.dp.toPx()))
                }
            }
            .testTag("now_playing_bar")
            // Transport gesture (M15): swipe the bar left/right = next/prev.
            // Invisible by design — the pixel spec stays buttons-first.
            .pointerInput(Unit) {
                var total = 0f
                val threshold = 96.dp.toPx()
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, delta -> total += delta },
                    onDragEnd = {
                        when {
                            total > threshold -> PlayerRepository.previous()
                            total < -threshold -> PlayerRepository.next()
                        }
                        total = 0f
                    },
                )
            }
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
                model = view.artUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = view.title.ifEmpty { stringResource(R.string.no_track) },
                style = MaterialTheme.typography.bodyMedium,
                color = PixelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = view.artist.ifEmpty { "—" },
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = if (view.isPlaying) "❚❚" else "▶",
            style = MaterialTheme.typography.titleMedium,
            color = if (view.isPlaying) PixelLime else PixelTextDim,
            modifier = Modifier
                .clickable { PlayerRepository.togglePlayPause() }
                .padding(8.dp),
        )
        if (onQueue != null) {
            Box(
                Modifier.size(48.dp).testTag("mini_queue")
                    .clickable(onClick = onQueue, role = Role.Button, onClickLabel = stringResource(R.string.queue)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(20.dp)) {
                    val cell = size.width / 8
                    repeat(3) { row ->
                        drawRect(
                            PixelText,
                            topLeft = androidx.compose.ui.geometry.Offset(0f, cell * (1 + row * 2)),
                            size = androidx.compose.ui.geometry.Size(cell * if (row == 0) 8 else 5, cell),
                        )
                    }
                }
            }
        }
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

    // One Path per colour instead of up to 240 separate drawRect calls (M14):
    // the RenderThread was spending 2.6× the grid's replay time on the op
    // count alone. Same rectangles, same pixels.
    Canvas(modifier) {
        val columns = bands.size
        if (columns == 0) return@Canvas
        val cellWidth = size.width / columns
        val blockHeight = size.height / 16f
        val idleColor = barColor.copy(alpha = 0.35f)
        val idlePath = Path()
        val barPath = Path()
        val peakPath = Path()
        bands.forEachIndexed { index, height ->
            if (height <= 0 || !active) {
                // idle: a single dim block at the floor
                idlePath.addRect(
                    androidx.compose.ui.geometry.Rect(
                        Offset(index * cellWidth, size.height - blockHeight),
                        Size(cellWidth * 0.8f, blockHeight * 0.8f),
                    )
                )
            } else {
                repeat(height) { level ->
                    val target = if (level == height - 1) peakPath else barPath
                    target.addRect(
                        androidx.compose.ui.geometry.Rect(
                            Offset(index * cellWidth, size.height - (level + 1) * blockHeight),
                            Size(cellWidth * 0.8f, blockHeight * 0.8f),
                        )
                    )
                }
            }
        }
        drawPath(idlePath, color = idleColor)
        drawPath(barPath, color = barColor)
        drawPath(peakPath, color = peakColor)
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
