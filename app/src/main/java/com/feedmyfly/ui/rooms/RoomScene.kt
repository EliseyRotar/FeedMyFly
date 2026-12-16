package com.feedmyfly.ui.rooms

import androidx.compose.foundation.Canvas
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.feedmyfly.game.Room
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The four rooms, drawn as soft illustrated scenes: everything is seen from the
 * fly's scale, so a teacup is a bathtub and a matchbox is a bed. Shapes are big
 * and blurred at the back, calmer in the middle where the fly stands.
 */
@Composable
fun RoomScene(room: Room, phase: Float, night: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        when (room) {
            Room.KITCHEN -> kitchen(phase)
            Room.BATH -> bath(phase)
            Room.BEDROOM -> bedroom(phase)
            Room.GARDEN -> garden(phase, night)
        }
    }
}

private fun DrawScope.backdrop(top: Color, bottom: Color) {
    drawRect(Brush.verticalGradient(listOf(top, bottom)))
}

/** A soft out-of-focus blob: several translucent circles instead of a real blur. */
private fun DrawScope.blob(center: Offset, radius: Float, color: Color, layers: Int = 5) {
    for (i in layers downTo 1) {
        val f = i / layers.toFloat()
        drawCircle(color.copy(alpha = color.alpha * (0.3f / layers) * (1.2f - f)), radius * (0.6f + 0.55f * f), center)
    }
    drawCircle(color.copy(alpha = color.alpha * 0.55f), radius * 0.62f, center)
}

private fun DrawScope.surface(y: Float, top: Color, bottom: Color, edge: Color) {
    drawRect(Brush.verticalGradient(listOf(top, bottom)), topLeft = Offset(0f, y), size = Size(size.width, size.height - y))
    drawRect(edge.copy(alpha = 0.5f), topLeft = Offset(0f, y), size = Size(size.width, size.height * 0.004f))
}

private fun DrawScope.lightShaft(from: Offset, width: Float, alpha: Float) {
    val p = Path().apply {
        moveTo(from.x - width * 0.18f, from.y)
        lineTo(from.x + width * 0.18f, from.y)
        lineTo(from.x + width, size.height)
        lineTo(from.x - width * 0.75f, size.height)
        close()
    }
    drawPath(p, Brush.verticalGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent)))
}

private fun DrawScope.kitchen(phase: Float) {
    backdrop(Color(0xFFFFE9C7), Color(0xFFF1C892))
    // window light
    drawRect(
        Brush.radialGradient(
            listOf(Color(0x66FFF6DF), Color.Transparent),
            center = Offset(size.width * 0.22f, size.height * 0.12f),
            radius = size.width * 0.9f
        )
    )
    // blurred fruit bowl behind
    blob(Offset(size.width * 0.74f, size.height * 0.33f), size.width * 0.26f, Color(0xB3D98A5A))
    blob(Offset(size.width * 0.62f, size.height * 0.27f), size.width * 0.14f, Color(0xB3E8B14C))
    blob(Offset(size.width * 0.85f, size.height * 0.26f), size.width * 0.12f, Color(0xB3C2543F))
    blob(Offset(size.width * 0.2f, size.height * 0.3f), size.width * 0.17f, Color(0x99B9D08A))
    lightShaft(Offset(size.width * 0.25f, 0f), size.width * 0.3f, 0.18f)
    surface(size.height * 0.56f, Color(0xFFD9A869), Color(0xFFB07C47), Color(0xFF8E5F33))
    // wood grain
    for (i in 0..7) {
        val y = size.height * (0.6f + i * 0.055f)
        val p = Path().apply {
            moveTo(0f, y)
            cubicTo(size.width * 0.3f, y - size.height * 0.012f, size.width * 0.7f, y + size.height * 0.012f, size.width, y)
        }
        drawPath(p, Color(0xFF8E5F33).copy(alpha = 0.16f), style = androidx.compose.ui.graphics.drawscope.Stroke(size.width * 0.004f))
    }
}

private fun DrawScope.bath(phase: Float) {
    backdrop(Color(0xFFD9F0F7), Color(0xFFA8D8E8))
    // tiles
    val tile = size.width / 5f
    var y = 0f
    var row = 0
    while (y < size.height * 0.62f) {
        var x = if (row % 2 == 0) 0f else -tile / 2f
        while (x < size.width) {
            drawRoundRect(
                Color.White.copy(alpha = 0.22f),
                topLeft = Offset(x + tile * 0.04f, y + tile * 0.04f),
                size = Size(tile * 0.92f, tile * 0.92f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(tile * 0.1f)
            )
            x += tile
        }
        y += tile; row++
    }
    // teacup tub
    val cx = size.width / 2f
    val top = size.height * 0.58f
    drawOval(
        Brush.verticalGradient(listOf(Color(0xFFFDFDFF), Color(0xFFD7E7EF))),
        topLeft = Offset(cx - size.width * 0.46f, top),
        size = Size(size.width * 0.92f, size.height * 0.42f)
    )
    // water
    drawOval(
        Brush.verticalGradient(listOf(Color(0xCC7FC6E3), Color(0xCC4FA5CC))),
        topLeft = Offset(cx - size.width * 0.4f, top + size.height * 0.03f),
        size = Size(size.width * 0.8f, size.height * 0.2f)
    )
    for (i in 0 until 9) {
        val a = phase * 2f * PI.toFloat() + i
        val r = size.width * (0.02f + 0.015f * ((i % 3) + 1))
        val x = cx + cos(a + i) * size.width * 0.3f
        val yy = top + size.height * (0.05f + 0.1f * ((i * 7 % 10) / 10f)) + sin(a * 1.3f) * size.height * 0.01f
        drawCircle(Color.White.copy(alpha = 0.5f), r, Offset(x, yy))
        drawCircle(Color.White.copy(alpha = 0.8f), r * 0.28f, Offset(x - r * 0.3f, yy - r * 0.3f))
    }
}

private fun DrawScope.bedroom(phase: Float) {
    backdrop(Color(0xFF2B3360), Color(0xFF151A33))
    // moon
    drawCircle(Color(0x33FFF6D5), size.width * 0.5f, Offset(size.width * 0.8f, size.height * 0.14f))
    drawCircle(Color(0xFFFDF3D0), size.width * 0.11f, Offset(size.width * 0.8f, size.height * 0.14f))
    for (i in 0 until 22) {
        val x = size.width * ((i * 37 % 100) / 100f)
        val y = size.height * ((i * 53 % 55) / 100f)
        val tw = 0.45f + 0.45f * sin(phase * 2f * PI.toFloat() + i).let { it * it }
        drawCircle(Color.White.copy(alpha = 0.25f + 0.5f * tw), size.width * 0.004f, Offset(x, y))
    }
    surface(size.height * 0.62f, Color(0xFF3A3A5E), Color(0xFF23233F), Color(0xFF4C4C73))
    // matchbox bed
    val bx = size.width * 0.14f
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFFCBA06A), Color(0xFF9C7446))),
        topLeft = Offset(bx, size.height * 0.68f),
        size = Size(size.width * 0.72f, size.height * 0.2f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.03f)
    )
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFF7FA86B), Color(0xFF52784A))),
        topLeft = Offset(bx + size.width * 0.03f, size.height * 0.705f),
        size = Size(size.width * 0.66f, size.height * 0.12f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.025f)
    )
}

private fun DrawScope.garden(phase: Float, night: Boolean) {
    if (night) backdrop(Color(0xFF26355B), Color(0xFF1B2E3A))
    else backdrop(Color(0xFFBFE6F5), Color(0xFFE6F3C8))
    val sun = if (night) Color(0x33DCE8FF) else Color(0x66FFF3C0)
    drawCircle(sun, size.width * 0.45f, Offset(size.width * 0.3f, size.height * 0.1f))
    // blurred flowers
    val petals = listOf(
        Triple(0.18f, 0.3f, Color(0xB3F2A0C0)),
        Triple(0.82f, 0.24f, Color(0xB3F6D06A)),
        Triple(0.6f, 0.36f, Color(0xB3C9A8F0)),
    )
    petals.forEach { (x, y, c) ->
        val cx = size.width * x; val cy = size.height * y
        val r = size.width * 0.13f
        for (i in 0 until 6) {
            val a = i * PI.toFloat() / 3f + phase * 0.3f
            blob(Offset(cx + cos(a) * r, cy + sin(a) * r), r * 0.75f, c, layers = 3)
        }
        blob(Offset(cx, cy), r * 0.6f, Color(0xB3FFE9A8), layers = 3)
    }
    // leaf floor
    surface(size.height * 0.6f, Color(0xFF8FC464), Color(0xFF4E8A3E), Color(0xFF3C6E30))
    for (i in 0 until 6) {
        val cx = size.width * (0.08f + i * 0.18f)
        val cy = size.height * (0.72f + (i % 3) * 0.07f)
        drawOval(
            Color(0xFF6FA84E).copy(alpha = 0.6f),
            topLeft = Offset(cx - size.width * 0.12f, cy),
            size = Size(size.width * 0.24f, size.height * 0.05f)
        )
    }
}

/** Soft vignette so UI text stays readable over any room. */
fun DrawScope.vignette() {
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, Color(0x33000000)),
            center = Offset(size.width / 2f, size.height * 0.45f),
            radius = size.width * 0.95f
        )
    )
}

/** Rect helper kept for readability in the scenes above. */
private fun rect(l: Float, t: Float, r: Float, b: Float) = Rect(l, t, r, b)
