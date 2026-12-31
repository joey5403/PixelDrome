package com.pixeldrome.player.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.pixeldrome.player.ui.theme.PixelPalette
import com.pixeldrome.player.R
import java.util.concurrent.atomic.AtomicInteger

/**
 * Home-screen widget: pixel-styled now-playing card with transport buttons.
 *
 * Buttons broadcast to [onReceive] (same process) which drives
 * [PlayerRepository] directly; the player pushes renders on state changes
 * via [requestUpdate].
 */
class PlayerWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PLAY_PAUSE -> PlayerRepository.togglePlayPause()
            ACTION_NEXT -> PlayerRepository.next()
            ACTION_PREV -> PlayerRepository.previous()
            ACTION_LIKE -> {
                val app = context.applicationContext as? com.pixeldrome.player.PixelDromeApp ?: return
                val id = PlayerRepository.state.value.trackId ?: return
                val liked = app.container.favourites.isLiked(id, PlayerRepository.state.value.starred)
                app.container.favourites.toggle(id, liked)
                render(context, PlayerRepository.state.value)
            }
            ACTION_REFRESH -> render(context, PlayerRepository.state.value)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val state = PlayerRepository.state.value
        appWidgetIds.forEach { render(context, it, state) }
    }

    private fun render(context: Context, state: PlayerUiState) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PlayerWidget::class.java))
        ids.forEach { render(context, it, state) }
    }

    private fun render(context: Context, appWidgetId: Int, state: PlayerUiState) {
        val views = RemoteViews(context.packageName, R.layout.widget_player)
        val palette = PixelPalette.colors
        views.setInt(R.id.widget_root, "setBackgroundColor", palette.bg.toArgb())
        views.setTextColor(R.id.widget_title, palette.amber.toArgb())
        views.setTextColor(R.id.widget_artist, palette.textDim.toArgb())
        for (id in listOf(R.id.widget_prev, R.id.widget_play, R.id.widget_next)) {
            views.setInt(id, "setBackgroundColor", palette.amber.toArgb())
            views.setTextColor(id, palette.amberInk.toArgb())
        }
        views.setInt(R.id.widget_like, "setBackgroundColor", palette.surface.toArgb())
        views.setTextViewText(
            R.id.widget_title,
            if (state.title.isEmpty()) "PIXELDROME" else state.title,
        )
        views.setTextViewText(
            R.id.widget_artist,
            if (state.trackId == null) "MUSIC, ONE PIXEL AT A TIME."
            else "${state.artist} · ${state.album}".ifBlank { state.artist },
        )
        views.setTextViewText(R.id.widget_play, if (state.isPlaying) "❚❚" else "▶")
        val app = context.applicationContext as? com.pixeldrome.player.PixelDromeApp
        val liked = state.trackId != null && app?.container?.favourites?.isLiked(state.trackId!!, state.starred) == true
        views.setTextViewText(R.id.widget_like, if (liked) "♥" else "♡")
        views.setTextColor(R.id.widget_like, (if (liked) palette.red else palette.textDim).toArgb())
        views.setOnClickPendingIntent(R.id.widget_like, broadcast(context, ACTION_LIKE))
        views.setOnClickPendingIntent(R.id.widget_prev, broadcast(context, ACTION_PREV))
        views.setOnClickPendingIntent(R.id.widget_play, broadcast(context, ACTION_PLAY_PAUSE))
        views.setOnClickPendingIntent(R.id.widget_next, broadcast(context, ACTION_NEXT))
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
    }

    private fun broadcast(context: Context, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            Intent(context, PlayerWidget::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    companion object {
        const val ACTION_PLAY_PAUSE = "com.pixeldrome.player.WIDGET_PLAY_PAUSE"
        const val ACTION_NEXT = "com.pixeldrome.player.WIDGET_NEXT"
        const val ACTION_PREV = "com.pixeldrome.player.WIDGET_PREV"
        const val ACTION_REFRESH = "com.pixeldrome.player.WIDGET_REFRESH"
        const val ACTION_LIKE = "com.pixeldrome.player.WIDGET_LIKE"

        /** Counts renders — asserted by e2e to prove player→widget wiring. */
        val updateRequests = AtomicInteger(0)

        /** Called by [PlayerRepository] whenever the visible state changes. */
        fun requestUpdate(context: Context) {
            updateRequests.incrementAndGet()
            context.sendBroadcast(
                Intent(context, PlayerWidget::class.java).setAction(ACTION_REFRESH)
            )
        }
    }
}
