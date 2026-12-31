package com.pixeldrome.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixeldrome.player.data.subsonic.Album
import com.pixeldrome.player.ui.theme.PixelOutline
import com.pixeldrome.player.ui.theme.PixelSurfaceAlt
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim

/** Shared 2-column pixel album grid (library, artist pages, genre/year results). */
@Composable
fun AlbumGrid(
    albums: List<Album>,
    coverArtUrl: (Album) -> String,
    onAlbumClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(
            com.pixeldrome.player.ui.albumGridColumns(
                androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp,
            )
        ),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(albums, key = { it.id }) { album ->
            AlbumCard(
                album = album,
                coverUrl = coverArtUrl(album),
                onClick = { onAlbumClick(album.id) },
            )
        }
    }
}

/** Album card with a fixed cover and title area. */
@Composable
fun AlbumCard(album: Album, coverUrl: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.aspectRatio(1f).background(PixelSurfaceAlt).border(2.dp, PixelOutline),
        ) {
            AlbumCoverPlaceholder(Modifier.fillMaxSize())
            PixelImage(
                model = coverUrl,
                contentDescription = album.name,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.name ?: "UNTITLED",
            style = MaterialTheme.typography.bodyLarge,
            color = PixelText,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = album.artist ?: "UNKNOWN ARTIST",
            style = MaterialTheme.typography.bodyMedium,
            color = PixelTextDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


@Composable
internal fun AlbumCoverPlaceholder(modifier: Modifier = Modifier) {
    val ink = PixelOutline
    val well = PixelSurfaceAlt
    Canvas(modifier) {
        val unit = size.minDimension / 16
        val origin = androidx.compose.ui.geometry.Offset((size.width - unit * 16) / 2, (size.height - unit * 16) / 2)
        fun block(x: Int, y: Int, w: Int, h: Int, color: androidx.compose.ui.graphics.Color) {
            drawRect(color, origin + androidx.compose.ui.geometry.Offset(x * unit, y * unit),
                androidx.compose.ui.geometry.Size(w * unit, h * unit))
        }
        block(2, 6, 12, 4, ink)
        block(3, 4, 10, 8, ink)
        block(5, 3, 6, 10, ink)
        block(7, 7, 2, 2, well)
    }
}
