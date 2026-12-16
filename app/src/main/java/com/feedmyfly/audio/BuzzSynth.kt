package com.feedmyfly.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.feedmyfly.game.FlyState
import kotlin.math.PI
import kotlin.math.sin

/**
 * Wing-beat buzz, synthesized rather than played from a file. A fruit fly beats
 * its wings around 200 Hz, so the tone sits there with a few harmonics and a
 * slow wobble. Amplitude follows the fly's wing state, which comes from the
 * connectome, so a Giant Fiber spike is audible.
 */
class BuzzSynth(
    private val sampleRate: Int = 22_050,
    private val baseHz: Double = 205.0,
) {
    private var track: AudioTrack? = null
    private var phase = 0.0
    private var wobble = 0.0
    private var level = 0.0
    private var playing = false

    private val buffer = ShortArray(sampleRate / 10) // 100 ms, one game tick

    private fun ensureTrack(): AudioTrack {
        track?.let { return it }
        val min = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(buffer.size * 4)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(min)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = t
        return t
    }

    /** Called once per game tick with the current fly state. */
    fun update(state: FlyState) {
        val target = when {
            state.asleep -> 0.0
            state.escaping || state.flightProgress > 0.05 -> 0.9
            else -> 0.42 * state.wingBeat.coerceIn(0.0, 1.0)
        }
        level += (target - level) * 0.25
        if (level < 0.004) { stop(); return }

        val t = ensureTrack()
        if (!playing) { t.play(); playing = true }

        // Faster, brighter wingbeat during escape.
        val hz = baseHz * (1.0 + 0.22 * state.flightProgress) * (0.97 + 0.06 * state.mood.coerceIn(-1.0, 1.0))
        val step = 2 * PI * hz / sampleRate
        val wobbleStep = 2 * PI * 5.3 / sampleRate
        for (i in buffer.indices) {
            phase += step; if (phase > 2 * PI) phase -= 2 * PI
            wobble += wobbleStep; if (wobble > 2 * PI) wobble -= 2 * PI
            val am = 0.82 + 0.18 * sin(wobble)
            val s = sin(phase) * 0.62 + sin(2 * phase) * 0.26 + sin(3 * phase) * 0.1 + sin(5 * phase) * 0.04
            buffer[i] = (s * am * level * 9000).toInt().coerceIn(-32000, 32000).toShort()
        }
        t.write(buffer, 0, buffer.size, AudioTrack.WRITE_NON_BLOCKING)
    }

    fun stop() {
        level = 0.0
        if (playing) { runCatching { track?.pause(); track?.flush() }; playing = false }
    }

    fun release() {
        stop()
        runCatching { track?.release() }
        track = null
    }
}
