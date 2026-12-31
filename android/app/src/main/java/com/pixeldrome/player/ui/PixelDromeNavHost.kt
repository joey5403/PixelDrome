package com.pixeldrome.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.compose.currentBackStackEntryAsState
import com.pixeldrome.player.ui.screens.MainBottomBar
import com.pixeldrome.player.ui.screens.MyMusicScreen
import com.pixeldrome.player.ui.components.NowPlayingBar
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.ui.screens.AlbumDetailScreen
import com.pixeldrome.player.ui.screens.AlbumGridScreen
import com.pixeldrome.player.ui.screens.ArtistDetailScreen
import com.pixeldrome.player.ui.screens.ArtistsScreen
import com.pixeldrome.player.ui.screens.FolderDetailScreen
import com.pixeldrome.player.ui.screens.FoldersScreen
import com.pixeldrome.player.ui.screens.GenresScreen
import com.pixeldrome.player.ui.screens.LibraryScreen
import com.pixeldrome.player.ui.screens.LocalScreen
import com.pixeldrome.player.ui.screens.LikedScreen
import com.pixeldrome.player.ui.screens.NowPlayingScreen
import com.pixeldrome.player.ui.screens.OfflineScreen
import com.pixeldrome.player.ui.screens.PlaylistDetailScreen
import com.pixeldrome.player.ui.screens.PlaylistsScreen
import com.pixeldrome.player.ui.screens.QueueScreen
import com.pixeldrome.player.ui.screens.SearchScreen
import com.pixeldrome.player.ui.screens.SettingsScreen
import com.pixeldrome.player.ui.screens.SetupScreen
import com.pixeldrome.player.ui.screens.YearsScreen
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.flow.first

object Routes {
    const val SETUP = "setup"
    const val HOME = "home"
    const val MY_MUSIC = "my_music"
    const val STARRED = "starred"
    const val RANDOM_SONGS = "random_songs"
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val ARTISTS = "artists"
    const val ARTIST = "artist/{artistId}"
    const val FOLDERS = "folders"
    const val FOLDER = "folder/{folderId}/{folderName}"
    const val GENRES = "genres"
    const val GENRE_ALBUMS = "genre/{genre}"
    const val YEARS = "years"
    const val DECADE_ALBUMS = "decade/{decade}"
    const val PLAYLISTS = "playlists"
    const val PLAYLIST = "playlist/{playlistId}"
    const val SETTINGS = "settings"
    const val OFFLINE = "offline"
    const val LOCAL = "local"
    const val LIKED = "liked"
    const val ALBUM = "album/{albumId}"
    const val PLAYER = "player"
    const val QUEUE = "queue"

    fun album(albumId: String) = "album/$albumId"
    fun artist(artistId: String) = "artist/$artistId"
    fun folder(folderId: String, folderName: String) = "folder/$folderId/${android.net.Uri.encode(folderName)}"
    fun genre(name: String) = "genre/${android.net.Uri.encode(name)}"
    fun decade(from: Int) = "decade/$from"
    fun playlist(playlistId: String) = "playlist/$playlistId"
}

@Composable
fun PixelDromeNavHost() {
    val context = LocalContext.current
    val app = context.applicationContext as PixelDromeApp

    // Pick start destination based on saved server settings.
    var startDestination: String? by remember { mutableStateOf(null) }
    LaunchedEffect(Unit) {
        startDestination = if (app.container.settingsRepository.settings.first() != null) {
            Routes.HOME
        } else {
            Routes.SETUP
        }
    }

    val destination = startDestination
    if (destination == null) {
        BootScreen()
        return
    }

    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val selected = entry?.destination?.route
    val mainRoutes = listOf(Routes.HOME, Routes.LIBRARY, Routes.SEARCH, Routes.MY_MUSIC)
    val showingKeyboard = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    fun openMain(route: String) {
        if (route == selected) return
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Column(Modifier.fillMaxSize().background(PixelBg).imePadding()) {
        NavHost(navController = navController, startDestination = destination, modifier = Modifier.weight(1f)) {
            composable(Routes.SETUP) {
                SetupScreen(
                    onConnected = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.SETUP) { inclusive = true }
                        }
                    },
                )
            }
            for (route in listOf(Routes.HOME, Routes.LIBRARY, Routes.STARRED, Routes.RANDOM_SONGS)) {
                composable(route) {
                    LibraryScreen(
                        route = route,
                        onAlbumClick = { navController.navigate(Routes.album(it)) },
                        onBack = { navController.popBackStack() },
                        onSearchClick = { openMain(Routes.SEARCH) },
                        onArtistsClick = { navController.navigate(Routes.ARTISTS) },
                        onFoldersClick = { navController.navigate(Routes.FOLDERS) },
                        onGenresClick = { navController.navigate(Routes.GENRES) },
                        onYearsClick = { navController.navigate(Routes.YEARS) },
                        onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                        onRandomSongsClick = { navController.navigate(Routes.RANDOM_SONGS) },
                        onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                    )
                }
            }
            composable(Routes.MY_MUSIC) {
                MyMusicScreen(onOpen = { navController.navigate(it) })
            }
            composable(Routes.SEARCH) {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onAlbumClick = { albumId -> navController.navigate(Routes.album(albumId)) },
                    onArtistClick = { artistId -> navController.navigate(Routes.artist(artistId)) },
                )
            }
            composable(Routes.ARTISTS) {
                ArtistsScreen(
                    onBack = { navController.popBackStack() },
                    onArtistClick = { artistId -> navController.navigate(Routes.artist(artistId)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(
                route = Routes.ARTIST,
                arguments = listOf(navArgument("artistId") { type = NavType.StringType }),
            ) { entry ->
                ArtistDetailScreen(
                    artistId = entry.arguments?.getString("artistId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onAlbumClick = { albumId -> navController.navigate(Routes.album(albumId)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.FOLDERS) {
                FoldersScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFolder = { id, name -> navController.navigate(Routes.folder(id, name)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(
                route = Routes.FOLDER,
                arguments = listOf(
                    navArgument("folderId") { type = NavType.StringType },
                    navArgument("folderName") { type = NavType.StringType },
                ),
            ) { entry ->
                FolderDetailScreen(
                    folderId = entry.arguments?.getString("folderId").orEmpty(),
                    folderName = android.net.Uri.decode(entry.arguments?.getString("folderName").orEmpty()),
                    onBack = { navController.popBackStack() },
                    onOpenFolder = { id, name -> navController.navigate(Routes.folder(id, name)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.GENRES) {
                GenresScreen(
                    onBack = { navController.popBackStack() },
                    onGenreClick = { genre -> navController.navigate(Routes.genre(genre)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(
                route = Routes.GENRE_ALBUMS,
                arguments = listOf(navArgument("genre") { type = NavType.StringType }),
            ) { entry ->
                AlbumGridScreen(
                    title = entry.arguments?.getString("genre").orEmpty(),
                    genre = entry.arguments?.getString("genre"),
                    onBack = { navController.popBackStack() },
                    onAlbumClick = { albumId -> navController.navigate(Routes.album(albumId)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.YEARS) {
                YearsScreen(
                    onBack = { navController.popBackStack() },
                    onDecadeClick = { decade -> navController.navigate(Routes.decade(decade)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(
                route = Routes.DECADE_ALBUMS,
                arguments = listOf(navArgument("decade") { type = NavType.IntType }),
            ) { entry ->
                val decade = entry.arguments?.getInt("decade") ?: 0
                AlbumGridScreen(
                    title = "${decade}s",
                    decade = decade,
                    onBack = { navController.popBackStack() },
                    onAlbumClick = { albumId -> navController.navigate(Routes.album(albumId)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(
                route = Routes.ALBUM,
                arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
            ) { entry ->
                AlbumDetailScreen(
                    albumId = entry.arguments?.getString("albumId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.PLAYLISTS) {
                PlaylistsScreen(
                    onBack = { navController.popBackStack() },
                    onPlaylistClick = { id -> navController.navigate(Routes.playlist(id)) },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(
                route = Routes.PLAYLIST,
                arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
            ) { entry ->
                PlaylistDetailScreen(
                    playlistId = entry.arguments?.getString("playlistId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.LIKED) {
                LikedScreen(
                    onBack = { navController.popBackStack() },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.OFFLINE) {
                OfflineScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLibrary = {
                        navController.popBackStack()
                        openMain(Routes.LIBRARY)
                    },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.LOCAL) {
                LocalScreen(
                    onBack = { navController.popBackStack() },
                    onNowPlayingClick = { navController.navigate(Routes.PLAYER) },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onLogout = {
                        mainRoutes.forEach { navController.clearBackStack(it) }
                        navController.navigate(Routes.SETUP) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onSwitch = {
                        mainRoutes.forEach { navController.clearBackStack(it) }
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.PLAYER) {
                NowPlayingScreen(
                    onBack = { navController.popBackStack() },
                    onQueueClick = { navController.navigate(Routes.QUEUE) },
                )
            }
            composable(Routes.QUEUE) {
                QueueScreen(onBack = { navController.popBackStack() })
            }
        }
        if (selected in mainRoutes && !showingKeyboard) {
            Column(Modifier.navigationBarsPadding()) {
                NowPlayingBar(
                    onOpen = { navController.navigate(Routes.PLAYER) },
                    modifier = Modifier.padding(horizontal = 8.dp),
                    onQueue = { navController.navigate(Routes.QUEUE) },
                )
                MainBottomBar(selected, ::openMain)
            }
        }
    }
}

/** CRT power-on placeholder while the app boots. */
@Composable
private fun BootScreen() {
    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("PIXELDROME", style = MaterialTheme.typography.headlineSmall, color = PixelAmber)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.loading_rom), style = MaterialTheme.typography.titleMedium, color = PixelTextDim)
        }
    }
}
