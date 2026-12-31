package com.pixeldrome.player.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.Routes
import com.pixeldrome.player.ui.components.PixelSectionHeader
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelSurface
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim

private val mainItems = listOf(
    Triple(Routes.HOME, R.string.tab_for_you, listOf("00100", "01110", "11111", "01110", "01010")),
    Triple(Routes.LIBRARY, R.string.main_library, listOf("11011", "11011", "00000", "11011", "11011")),
    Triple(Routes.SEARCH, R.string.search, listOf("01100", "10010", "10010", "01110", "00001")),
    Triple(Routes.MY_MUSIC, R.string.main_my_music, listOf("01110", "01110", "00000", "01110", "11111")),
)

@Composable
fun MainBottomBar(selected: String?, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().background(PixelSurface).selectableGroup()) {
        for ((route, label, pixels) in mainItems) {
            val active = route == selected
            val color = if (active) PixelAmber else PixelTextDim
            Column(
                Modifier.weight(1f).heightIn(min = 64.dp).testTag("main_$route")
                    .selectable(active, role = Role.Tab) { onSelect(route) }.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Canvas(Modifier.size(20.dp)) {
                    val cell = size.width / 5
                    pixels.forEachIndexed { y, line ->
                        line.forEachIndexed { x, pixel ->
                            if (pixel == '1') drawRect(color, Offset(x * cell, y * cell), Size(cell, cell))
                        }
                    }
                }
                Text(stringResource(label), color = color, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun MyMusicScreen(onOpen: (String) -> Unit) {
    Column(
        Modifier.fillMaxSize().background(PixelBg).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.main_my_music), color = PixelAmber, style = MaterialTheme.typography.headlineSmall)
        PixelSectionHeader(stringResource(R.string.my_collection))
        MusicDestination(R.string.liked_hdr, "nav_liked") { onOpen(Routes.LIKED) }
        MusicDestination(R.string.tab_starred, "nav_starred") { onOpen(Routes.STARRED) }
        MusicDestination(R.string.nav_lists, "nav_playlists") { onOpen(Routes.PLAYLISTS) }
        PixelSectionHeader(stringResource(R.string.my_device))
        MusicDestination(R.string.nav_local, "nav_local") { onOpen(Routes.LOCAL) }
        MusicDestination(R.string.nav_offline, "nav_offline") { onOpen(Routes.OFFLINE) }
        PixelSectionHeader(stringResource(R.string.appearance_hdr))
        MusicDestination(R.string.nav_settings, "nav_settings") { onOpen(Routes.SETTINGS) }
    }
}

@Composable
internal fun MusicDestination(label: Int, tag: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).background(PixelSurface)
            .testTag(tag).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), color = PixelText, style = MaterialTheme.typography.bodyMedium)
        Text("›", color = PixelTextDim)
    }
}
