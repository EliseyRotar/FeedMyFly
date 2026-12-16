package com.feedmyfly.ui.rooms

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.feedmyfly.R
import com.feedmyfly.game.Room
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Each room is a painted backdrop seen at fly scale, with a thin layer of
 * animation drawn on top so it feels alive: drifting bubbles in the bath,
 * dust in the kitchen light, fireflies in the garden, a slow breath at night.
 */
@Composable
fun RoomScene(room: Room, phase: Float, night: Boolean, modifier: Modifier = Modifier) {
    Box(modifier) {
        Image(
            painter = painterResource(roomArt(room)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(Modifier.fillMaxSize()) {
            when (room) {
                Room.KITCHEN -> motes(phase, Color(0xFFFFF0C8), 16)
                Room.BATH -> bubbles(phase)
                Room.BEDROOM -> motes(phase, Color(0xFFBFD4FF), 10)
                Room.GARDEN -> motes(phase, Color(0xFFFFF4A8), 12)
            }
            if (night) drawRect(Color(0x33101A33))
        }
    }
}

private fun roomArt(room: Room) = when (room) {
    Room.KITCHEN -> R.drawable.room_kitchen
    Room.BATH -> R.drawable.room_bath
    Room.BEDROOM -> R.drawable.room_bedroom
    Room.GARDEN -> R.drawable.room_garden
}

/** Slow floating specks. Positions come from the index, so there is no randomness. */
private fun DrawScope.motes(phase: Float, color: Color, count: Int) {
    val t = phase * 2f * PI.toFloat()
    for (i in 0 until count) {
        val fx = ((i * 37) % 100) / 100f
        val fy = ((i * 61) % 100) / 100f
        val speed = 0.4f + (i % 5) * 0.12f
        val x = size.width * fx + cos(t * speed + i) * size.width * 0.04f
        val y = (size.height * (fy - phase * speed * 0.25f).mod(1f))
        val r = size.width * (0.0035f + 0.004f * ((i % 3) / 2f))
        drawCircle(color.copy(alpha = 0.16f + 0.2f * ((i % 4) / 3f)), r, Offset(x, y))
    }
}

private fun DrawScope.bubbles(phase: Float) {
    val t = phase * 2f * PI.toFloat()
    for (i in 0 until 12) {
        val fx = ((i * 43) % 100) / 100f
        val speed = 0.25f + (i % 4) * 0.1f
        val y = size.height * (0.95f - ((phase * speed + i * 0.17f).mod(1f)) * 0.55f)
        val x = size.width * fx + sin(t * 0.8f + i) * size.width * 0.03f
        val r = size.width * (0.012f + 0.016f * ((i % 3) / 2f))
        drawCircle(Color.White.copy(alpha = 0.3f), r, Offset(x, y))
        drawCircle(Color.White.copy(alpha = 0.6f), r * 0.3f, Offset(x - r * 0.3f, y - r * 0.3f))
    }
}

/** Soft vignette so UI text stays readable over any room. */
fun DrawScope.vignette() {
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, Color(0x3A000000)),
            center = Offset(size.width / 2f, size.height * 0.45f),
            radius = size.width * 1.1f,
        )
    )
}
