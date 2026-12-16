package com.feedmyfly.ui.fly

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.feedmyfly.game.FlyState
import com.feedmyfly.game.Posture
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws the layered fly. Every movement is derived from the fly's state, which
 * comes from the connectome: wings beat when a Giant Fiber fires, the proboscis
 * extends while MN9 fires, the front legs rub while the grooming DN fires.
 */
@Composable
fun FlyView(
    sprite: FlySprite,
    state: FlyState,
    phase: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val s = minOf(size.width, size.height) / sprite.space
            val ox = (size.width - sprite.space * s) / 2f
            val oy = (size.height - sprite.space * s) / 2f
            translate(ox, oy) {
                scale(s, s, pivot = Offset.Zero) {
                    drawFly(sprite, state, phase, reduceMotion)
                }
            }
        }
    }
}

private fun DrawScope.drawFly(sprite: FlySprite, st: FlyState, phase: Float, reduceMotion: Boolean) {
    val motion = if (reduceMotion) 0.35f else 1f
    val t = phase * 2f * PI.toFloat()

    // Whole-body motion: a gentle breath, a hop when escaping, a shake while buzzing.
    val breath = sin(t * 0.55f) * 3f * motion
    val lift = (-st.flightProgress.toFloat() * 260f) + breath
    val shake = if (st.posture == Posture.BUZZING) sin(t * 9f) * 6f * motion else 0f
    val tilt = st.flightProgress.toFloat() * -9f + sin(t * 0.4f) * 0.8f * motion

    translate(shake, lift) {
        rotate(tilt, pivot = Offset(sprite.space / 2f, sprite.space * 0.75f)) {
            for (part in sprite.ordered) {
                when {
                    part.name == "shadow" -> drawShadow(part, st)
                    part.name.startsWith("wing") -> drawWing(part, st, t, motion)
                    part.name.startsWith("leg_l1") || part.name.startsWith("leg_r1") ->
                        drawFrontLeg(sprite, part, st, t, motion)
                    part.name.startsWith("leg") -> drawLeg(part, st, t, motion)
                    part.name == "proboscis" -> drawProboscis(part, st)
                    part.name.startsWith("antenna") -> drawAntenna(part, st, t, motion)
                    else -> drawPart(part)
                }
            }
            drawEyes(sprite, st, t)
        }
    }
}

private fun DrawScope.drawPart(part: FlyPart, alpha: Float = 1f) {
    drawImage(
        image = part.image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(part.image.width, part.image.height),
        dstOffset = IntOffset(part.x.toInt(), part.y.toInt()),
        dstSize = IntSize(part.w.toInt(), part.h.toInt()),
        alpha = alpha,
    )
}

private fun DrawScope.drawShadow(part: FlyPart, st: FlyState) {
    val f = st.flightProgress.toFloat()
    val shrink = 1f - 0.4f * f
    // The shadow art is already soft and translucent; keep it close to full
    // strength so the fly is planted on the surface rather than floating.
    scale(shrink, shrink, pivot = part.pivot) {
        drawPart(part, alpha = (1f - 0.55f * f).coerceIn(0.2f, 1f))
    }
}

private fun DrawScope.drawWing(part: FlyPart, st: FlyState, t: Float, motion: Float) {
    val mirror = if (part.name.endsWith("_l")) 1f else -1f
    val beat = st.wingBeat.toFloat().coerceIn(0f, 1f)
    val fast = sin(t * (6f + 20f * beat)) * (4f + 46f * beat) * motion
    val rest = if (st.posture == Posture.SLEEPING) -6f else 0f
    rotate(mirror * (fast + rest), pivot = part.pivot) {
        // A fast wing reads as a blur: lower alpha, slight vertical squash.
        val a = 0.95f - 0.35f * beat
        scale(1f, 1f - 0.08f * beat, pivot = part.pivot) { drawPart(part, alpha = a) }
    }
}

private fun DrawScope.drawLeg(part: FlyPart, st: FlyState, t: Float, motion: Float) {
    val isLower = part.name.endsWith("lower")
    val mirror = if (part.name.contains("_l")) 1f else -1f
    val pair = if (part.name.contains("2")) 1f else 2f
    val walk = sin(t * 1.6f + pair * 1.9f) * (if (st.posture == Posture.FLYING) 6f else 2.2f) * motion
    val tuck = st.flightProgress.toFloat() * 16f
    rotate(mirror * (walk + tuck * if (isLower) 1.4f else 1f), pivot = part.pivot) { drawPart(part) }
}

/** Front legs: used for walking, and raised over the head while grooming. */
private fun DrawScope.drawFrontLeg(sprite: FlySprite, part: FlyPart, st: FlyState, t: Float, motion: Float) {
    val mirror = if (part.name.contains("_l")) 1f else -1f
    val g = st.groomAmount.toFloat().coerceIn(0f, 1f)
    val isLower = part.name.endsWith("lower")
    val rub = sin(t * 7.5f) * 12f * g * motion
    val raise = (if (isLower) -62f else -34f) * g
    val walk = sin(t * 1.6f) * 2.2f * (1f - g) * motion
    val tuck = st.flightProgress.toFloat() * 14f
    rotate(mirror * (raise + rub + walk + tuck), pivot = part.pivot) { drawPart(part) }
}

private fun DrawScope.drawProboscis(part: FlyPart, st: FlyState) {
    val e = st.proboscis.toFloat().coerceIn(0f, 1f)
    if (e <= 0.01f) return
    // Grows downward out of its base; a little sideways sway while feeding.
    scale(0.55f + 0.45f * e, 0.2f + 0.95f * e, pivot = part.pivot) { drawPart(part, alpha = (e * 1.6f).coerceAtMost(1f)) }
}

private fun DrawScope.drawAntenna(part: FlyPart, st: FlyState, t: Float, motion: Float) {
    val mirror = if (part.name.endsWith("_l")) 1f else -1f
    val twitch = sin(t * 2.3f + mirror) * 2.4f * motion
    val groom = st.groomAmount.toFloat() * -7f
    rotate(mirror * (twitch + groom), pivot = part.pivot) { drawPart(part) }
}

/**
 * Expression lives in the eyelids, not in a cartoon face: a sleepy lid, a
 * squint while eating, wide eyes with spiral pupils on a dopamine stare.
 */
private fun DrawScope.drawEyes(sprite: FlySprite, st: FlyState, t: Float) {
    val lid = Color(0xFF8A5A3B)
    listOfNotNull(sprite.eyeLeft, sprite.eyeRight).forEach { eye ->
        val clip = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    eye.cx - eye.rx, eye.cy - eye.ry, eye.cx + eye.rx, eye.cy + eye.ry
                )
            )
        }
        val closed = when (st.posture) {
            Posture.SLEEPING -> 0.92f
            Posture.EATING -> 0.34f
            Posture.GROOMING -> 0.22f
            Posture.STARING -> 0f
            else -> (0.12f * (1f - st.mood.toFloat().coerceIn(-1f, 1f)) + blink(t)).coerceIn(0f, 1f)
        }
        clipPath(clip) {
            if (closed > 0.01f) {
                val h = eye.ry * 2f * closed
                drawRect(lid, topLeft = Offset(eye.cx - eye.rx, eye.cy - eye.ry), size = Size(eye.rx * 2f, h))
                // lower lid for a squint
                if (st.posture == Posture.EATING || st.posture == Posture.GROOMING) {
                    drawRect(
                        lid, topLeft = Offset(eye.cx - eye.rx, eye.cy + eye.ry - h * 0.6f),
                        size = Size(eye.rx * 2f, h * 0.6f)
                    )
                }
            }
            if (st.posture == Posture.STARING) drawSpiral(eye, t)
        }
    }
}

private fun blink(t: Float): Float {
    val cycle = (t / (2f * PI.toFloat())) % 4.6f
    return if (cycle > 4.45f) 1f else 0f
}

private fun DrawScope.drawSpiral(eye: EyeShape, t: Float) {
    val path = Path()
    val turns = 3.4f
    val steps = 90
    for (i in 0..steps) {
        val f = i / steps.toFloat()
        val a = f * turns * 2f * PI.toFloat() + t * 1.6f
        val r = f * eye.rx * 0.78f
        val x = eye.cx + cos(a) * r
        val y = eye.cy + sin(a) * r * (eye.ry / eye.rx)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, Color(0xFF2B0E0E), style = androidx.compose.ui.graphics.drawscope.Stroke(width = eye.rx * 0.12f))
    drawCircle(Color(0xFFFFF3C4), radius = eye.rx * 0.1f, center = Offset(eye.cx, eye.cy))
}
