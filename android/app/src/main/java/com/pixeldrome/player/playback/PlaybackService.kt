package com.pixeldrome.player.playback

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import android.os.Bundle
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.pixeldrome.player.R
import androidx.media3.session.MediaSessionService

/**
 * Background playback: Media3 session service.
 * Yields a notification + lockscreen controls automatically.
 */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setHandleAudioBecomingNoisy(true)
            // streams read/write the playback cache (download while playing);
            // offline file:// items bypass it — see PlaybackCache
            .setMediaSourceFactory(
                androidx.media3.exoplayer.source.DefaultMediaSourceFactory(
                    PlaybackCache.mediaDataSourceFactory()
                )
            )
            .build()
        mediaSession = MediaSession.Builder(this, player)
            .setShowPlayButtonIfPlaybackIsSuppressed(true)
            .setCallback(likeCallback)
            .build()
        updateLikeButton()
    }

    /* ---------------- like ♥ in the media notification ---------------- */

    private val favourites: com.pixeldrome.player.data.Favourites
        get() = (application as com.pixeldrome.player.PixelDromeApp).container.favourites

    private val likeCallback = object : MediaSession.Callback {
        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_LIKE) {
                val id = session.player.currentMediaItem?.mediaId
                if (id != null) {
                    favourites.toggle(id, favourites.isLiked(id, PlayerRepository.state.value.starred))
                    com.pixeldrome.player.playback.UiSounds.play("coin")
                }
                updateLikeButton()
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    private fun updateLikeButton() {
        val session = mediaSession ?: return
        val id = session.player.currentMediaItem?.mediaId
        val liked = id != null && favourites.isLiked(id, null)
        val button = CommandButton.Builder(
            if (liked) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
        )
            .setDisplayName(if (liked) "Unlike" else "Like")
            .setSessionCommand(SessionCommand(ACTION_LIKE, Bundle()))
            .build()
        session.setCustomLayout(listOf(button))
    }

    companion object {
        private const val ACTION_LIKE = "com.pixeldrome.player.ACTION_LIKE"
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
