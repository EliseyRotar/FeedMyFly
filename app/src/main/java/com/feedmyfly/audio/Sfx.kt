package com.feedmyfly.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.feedmyfly.R

/** Short sound effects, loaded once into a SoundPool. All are synthesized WAVs. */
class Sfx(context: Context) {

    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    enum class Cue(val res: Int) {
        MUNCH(R.raw.sfx_munch),
        SLURP(R.raw.sfx_slurp),
        YUCK(R.raw.sfx_yuck),
        SPLASH(R.raw.sfx_splash),
        BUBBLE(R.raw.sfx_bubble_pop),
        SWIPE(R.raw.sfx_swipe),
        WHOOSH(R.raw.sfx_whoosh),
        CHIME(R.raw.sfx_chime),
        TAP(R.raw.sfx_tap),
        SNORE(R.raw.sfx_snore),
    }

    private val ids = Cue.entries.associateWith { pool.load(context, it.res, 1) }

    var enabled: Boolean = true

    fun play(cue: Cue, volume: Float = 1f, rate: Float = 1f) {
        if (!enabled) return
        ids[cue]?.let { pool.play(it, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f)) }
    }

    fun release() = pool.release()
}
