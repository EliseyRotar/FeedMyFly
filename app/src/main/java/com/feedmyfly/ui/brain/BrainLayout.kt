package com.feedmyfly.ui.brain

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.feedmyfly.brain.Circuit
import com.feedmyfly.brain.Connectome
import com.feedmyfly.brain.Role
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Deterministic layout of every neuron: band from its first circuit, column from
 * its role, position inside the column from its index. No randomness, so the map
 * looks the same on every device and every run.
 */
class BrainLayout(private val connectome: Connectome) {

    private val bands = listOf(Circuit.FEED, Circuit.ESCAPE, Circuit.REWARD, Circuit.GROOM, Circuit.LEARN)

    /** Normalized positions in 0..1 for both axes. */
    val pos: Array<Offset>
    private val bandOf = IntArray(connectome.neurons.size)

    init {
        val n = connectome.neurons.size
        pos = Array(n) { Offset.Zero }
        // bucket[band][column] = neurons, in index order
        val buckets = Array(bands.size) { Array(3) { mutableListOf<Int>() } }
        connectome.neurons.forEach { neuron ->
            val band = bands.indexOfFirst { it in neuron.circuits }.let { if (it < 0) bands.lastIndex else it }
            val column = when {
                neuron.role.isSensory -> 0
                neuron.role.isMotor || neuron.role.isDopamine -> 2
                neuron.role == Role.MBON -> 2
                else -> 1
            }
            bandOf[neuron.index] = band
            buckets[band][column].add(neuron.index)
        }
        val bandH = 1f / bands.size
        for (b in bands.indices) {
            for (c in 0 until 3) {
                val list = buckets[b][c]
                if (list.isEmpty()) continue
                // Lay the column out as a tidy grid so even 120 Kenyon cells stay readable.
                val cols = max(1, min(7, Math.ceil(sqrt(list.size.toDouble() / 2.2)).toInt()))
                val rows = Math.ceil(list.size / cols.toDouble()).toInt()
                val x0 = 0.10f + c * 0.36f
                val y0 = b * bandH + bandH * 0.22f
                val w = 0.26f
                val h = bandH * 0.62f
                list.forEachIndexed { i, idx ->
                    val cx = i % cols
                    val cy = i / cols
                    val x = if (cols == 1) x0 + w / 2 else x0 + w * cx / (cols - 1f)
                    val y = if (rows == 1) y0 + h / 2 else y0 + h * cy / (rows - 1f)
                    pos[idx] = Offset(x, y)
                }
            }
        }
    }

    private val edges = connectome.synapses
        .sortedBy { it.count }
        .let { list ->
            val maxCount = list.maxOfOrNull { it.count } ?: 1
            list.map { Triple(it.pre, it.post, it.sign * (it.count.toFloat() / maxCount)) }
        }

    fun draw(scope: DrawScope, activations: FloatArray, lit: Set<Int>, selected: Int?) = with(scope) {
        val w = size.width
        val h = size.height
        fun p(i: Int) = Offset(pos[i].x * w, pos[i].y * h)

        // band separators
        for (b in 1 until bands.size) {
            val y = h * b / bands.size
            drawLine(Color(0x22000000), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }

        for ((pre, post, signed) in edges) {
            val strength = kotlin.math.abs(signed)
            val activeEdge = pre in lit && post in lit
            val alpha = (0.06f + 0.5f * strength) * (if (activeEdge) 2.4f else 1f)
            val color = if (signed >= 0) Color(0xFF3FA34D) else Color(0xFFC0392B)
            drawLine(
                color.copy(alpha = alpha.coerceIn(0f, 0.85f)),
                p(pre), p(post),
                strokeWidth = (0.6f + 2.4f * strength) * (if (activeEdge) 1.8f else 1f),
            )
        }

        connectome.neurons.forEach { n ->
            val a = activations.getOrElse(n.index) { 0f }.coerceIn(0f, 1f)
            val base = roleColor(n.role)
            val center = p(n.index)
            val r = (if (n.role.isMotor) 9f else if (n.role == Role.KC) 3.6f else 5.5f) * (1f + 0.5f * a)
            if (a > 0.25f) drawCircle(base.copy(alpha = 0.25f * a), r * 2.6f, center)
            drawCircle(blend(base.copy(alpha = 0.45f), base, a), r, center)
            if (n.index == selected) drawCircle(Color.White, r + 4f, center, style = Stroke(2.5f))
        }
    }

    fun hitTest(point: Offset, w: Float, h: Float): Int? {
        var best: Int? = null
        var bestD = 28f
        connectome.neurons.forEach { n ->
            val d = hypot(point.x - pos[n.index].x * w, point.y - pos[n.index].y * h)
            if (d < bestD) { bestD = d; best = n.index }
        }
        return best
    }

    private fun blend(a: Color, b: Color, t: Float) = Color(
        a.red + (b.red - a.red) * t,
        a.green + (b.green - a.green) * t,
        a.blue + (b.blue - a.blue) * t,
        a.alpha + (b.alpha - a.alpha) * t,
    )

    private fun roleColor(role: Role): Color = when (role) {
        Role.SENSORY_SUGAR -> Color(0xFFE8A33D)
        Role.SENSORY_BITTER -> Color(0xFF7A5230)
        Role.SENSORY_LOOM -> Color(0xFF4FA3D1)
        Role.SENSORY_JON -> Color(0xFF8E7CC3)
        Role.SENSORY_REEL -> Color(0xFFE05297)
        Role.SENSORY_ODOR -> Color(0xFF61B37A)
        Role.PN -> Color(0xFF3F9E8C)
        Role.KC -> Color(0xFFB7A6E0)
        Role.MBON -> Color(0xFF5B6BBF)
        Role.REWARD_PAM -> Color(0xFFD94FA0)
        Role.PUNISH_PPL1 -> Color(0xFF2F4858)
        Role.INTER -> Color(0xFF9C8A6E)
        Role.MOTOR_FEED -> Color(0xFFE2703A)
        Role.MOTOR_ESCAPE -> Color(0xFFB5362C)
        Role.MOTOR_GROOM -> Color(0xFF53A2A0)
    }
}
