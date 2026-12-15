package com.feedmyfly.brain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ConnectomeEngineTest {
    private val connectome = Connectome.parse(File("src/main/assets/connectome.json").readText())
    private val tol = 0.02

    private fun run(indices: IntArray, ticks: Int = 150): BrainSnapshot {
        val e = ConnectomeEngine(connectome).apply { learningEnabled = false }
        e.stimulate(indices, 1.0, ticks)
        var s = e.snapshot()
        repeat(ticks) { s = e.step() }
        return s
    }

    private fun expect(case: String): JsonObject = connectome.selfTest.getValue(case).jsonObject

    private fun assertMotors(case: String, s: BrainSnapshot) {
        val exp = expect(case)
        for (role in listOf(Role.MOTOR_FEED, Role.MOTOR_ESCAPE, Role.MOTOR_GROOM)) {
            val want = exp.getValue(role.name).jsonArray.map { it.jsonPrimitive.double }
            val got = connectome.indices(role).map { s[it].toDouble() }
            assertEquals("$case ${role.name} size", want.size, got.size)
            want.zip(got).forEach { (w, g) -> assertEquals("$case ${role.name}", w, g, tol) }
        }
        assertEquals("$case PAM mean", exp.getValue("REWARD_PAM_mean").jsonPrimitive.double,
            s.mean(Role.REWARD_PAM).toDouble(), tol)
    }

    @Test fun parsesRealData() {
        assertEquals(connectome.neurons.size, connectome.byId.size)
        assertEquals(2, connectome.indices(Role.MOTOR_FEED).size)
        assertEquals(2, connectome.indices(Role.MOTOR_ESCAPE).size)
        assertTrue(connectome.neurons.filter { it.role == Role.MOTOR_ESCAPE }.all { it.cellType == "DNp01" })
        assertTrue(connectome.synapses.all { it.count >= 1 && (it.sign == 1 || it.sign == -1) })
    }

    @Test fun goldenSugar() = assertMotors("SENSORY_SUGAR", run(connectome.indices(Role.SENSORY_SUGAR)))
    @Test fun goldenBitter() = assertMotors("SENSORY_BITTER", run(connectome.indices(Role.SENSORY_BITTER)))
    @Test fun goldenLoom() = assertMotors("SENSORY_LOOM", run(connectome.indices(Role.SENSORY_LOOM)))
    @Test fun goldenJon() = assertMotors("SENSORY_JON", run(connectome.indices(Role.SENSORY_JON)))
    @Test fun goldenReel() = assertMotors("SENSORY_REEL", run(connectome.indices(Role.SENSORY_REEL)))

    @Test fun bitterSuppressesFeeding() {
        val both = connectome.indices(Role.SENSORY_SUGAR) + connectome.indices(Role.SENSORY_BITTER)
        val s = run(both)
        assertMotors("SUGAR_PLUS_BITTER", s)
        assertTrue("sugar alone feeds", run(connectome.indices(Role.SENSORY_SUGAR)).active(Role.MOTOR_FEED))
        assertTrue("bitter blocks feeding", !s.active(Role.MOTOR_FEED))
    }

    @Test fun loomIsLateralized() {
        for (side in listOf("left", "right")) {
            val s = run(connectome.indices(Role.SENSORY_LOOM, side))
            val exp = expect("LOOM_$side").getValue("MOTOR_ESCAPE_by_side").jsonObject
            for (i in connectome.indices(Role.MOTOR_ESCAPE)) {
                val n = connectome.neurons[i]
                assertEquals("loom $side -> ${n.side}", exp.getValue(n.side).jsonPrimitive.double, s[i].toDouble(), tol)
            }
        }
    }

    @Test fun goldenOdors() {
        for (g in connectome.glomeruli) {
            val s = run(connectome.odor(g))
            val exp = expect("ODOR_$g")
            assertEquals("odor $g valence", exp.getValue("valence").jsonPrimitive.double, s.valence.toDouble(), 0.005)
        }
    }

    @Test fun goldenLearning() {
        val exp = expect("LEARNING")
        val plus = exp.getValue("csPlus").jsonPrimitive.content
        val minus = exp.getValue("csMinus").jsonPrimitive.content
        val e = ConnectomeEngine(connectome)
        fun phase(neurons: IntArray, ticks: Int) {
            if (neurons.isNotEmpty()) e.stimulate(neurons, 1.0, ticks)
            repeat(ticks) { e.step() }
        }
        fun test(g: String): Double {
            val learning = e.learningEnabled
            e.learningEnabled = false; e.resetActivity()
            phase(connectome.odor(g), 50)
            val v = e.snapshot().valence.toDouble()
            e.resetActivity(); e.learningEnabled = learning
            return v
        }
        val before = exp.getValue("before").jsonObject
        assertEquals(before.getValue(plus).jsonPrimitive.double, test(plus), 0.005)
        repeat(5) {
            phase(connectome.odor(plus) + connectome.indices(Role.REWARD_PAM), 30)
            phase(IntArray(0), 30)
            phase(connectome.odor(minus), 30)
            phase(IntArray(0), 30)
        }
        val after = exp.getValue("after").jsonObject
        val vPlus = test(plus); val vMinus = test(minus)
        assertEquals(after.getValue(plus).jsonPrimitive.double, vPlus, 0.005)
        assertEquals(after.getValue(minus).jsonPrimitive.double, vMinus, 0.005)
        assertTrue("reward pairing raises CS+ valence", vPlus > before.getValue(plus).jsonPrimitive.double)
    }

    @Test fun sameStimuliGiveIdenticalStates() {
        fun trace(): List<FloatArray> {
            val e = ConnectomeEngine(connectome)
            val out = ArrayList<FloatArray>()
            for (t in 0 until 300) {
                if (t % 37 == 0) e.stimulate(connectome.indices(Role.SENSORY_SUGAR), 1.0, 20)
                if (t % 53 == 0) e.stimulate(connectome.indices(Role.SENSORY_LOOM, "left"), 1.0, 3)
                if (t % 71 == 0) e.stimulate(connectome.odor(connectome.glomeruli.first()), 0.8, 30)
                if (t % 29 == 0) e.stimulate(connectome.indices(Role.SENSORY_REEL), 1.0, 10)
                out.add(e.step().copyActivations())
            }
            out.add(e.plasticity().map { it.toFloat() }.toFloatArray())
            return out
        }
        val a = trace(); val b = trace()
        assertEquals(a.size, b.size)
        a.zip(b).forEach { (x, y) -> assertArrayEquals(x, y, 0f) }
    }
}
