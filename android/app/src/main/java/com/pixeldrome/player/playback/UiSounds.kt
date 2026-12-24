package com.pixeldrome.player.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.pixeldrome.player.R

/**
 * 8-bit UI sounds (docs/DESIGN.md — Motion & sound).
 *
 * Routes through the MEDIA stream on purpose: muting the media volume silences
 * UI sounds too, which keeps test runs absolutely quiet.
 */
object UiSounds {

    @Volatile
    var enabled: Boolean = true

    private var pool: SoundPool? = null
    private val ids = mutableMapOf<String, Int>()

    fun init(context: Context) {
        if (pool != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build()
        val app = context.applicationContext
        ids["blip"] = pool!!.load(app, R.raw.sfx_blip, 1)   // playback started
        ids["coin"] = pool!!.load(app, R.raw.sfx_coin, 1)   // favorited something
        ids["error"] = pool!!.load(app, R.raw.sfx_error, 1) // something broke
        ids["click"] = pool!!.load(app, R.raw.sfx_click, 1) // tab / navigation
    }

    fun play(name: String) {
        if (!enabled) return
        val sound = ids[name] ?: return
        pool?.play(sound, 0.7f, 0.7f, 1, 0, 1f)
    }
}
