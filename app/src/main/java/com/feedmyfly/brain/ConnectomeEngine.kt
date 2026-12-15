package com.feedmyfly.brain

import java.util.concurrent.ConcurrentLinkedQueue

/**
 * A current injected into a set of neurons for a number of ticks.
 * Thread-safe to create anywhere; the engine drains them at the start of a tick.
 */
data class Stimulus(val neurons: IntArray, val intensity: Double, val ticks: Int) {
    override fun equals(other: Any?) = other is Stimulus && neurons.contentEquals(other.neurons) &&
        intensity == other.intensity && ticks == other.ticks
    override fun hashCode() = 31 * (31 * neurons.contentHashCode() + intensity.hashCode()) + ticks
}

/** Immutable picture of the brain after one tick. Safe to hand to the UI thread. */
class BrainSnapshot(
    val tick: Long,
    private val x: FloatArray,
    private val connectome: Connectome,
) {
    val size: Int get() = x.size
    operator fun get(i: Int): Float = x[i]

    fun max(role: Role): Float = connectome.indices(role).maxOfOrNull { x[it] } ?: 0f
    fun mean(role: Role): Float {
        val idx = connectome.indices(role)
        return if (idx.isEmpty()) 0f else idx.sumOf { x[it].toDouble() }.toFloat() / idx.size
    }
    fun max(role: Role, side: String): Float = connectome.indices(role, side).maxOfOrNull { x[it] } ?: 0f

    /** Any neuron of a MOTOR_* role at or above threshold triggers the behaviour. */
    fun active(role: Role): Boolean = max(role) >= connectome.params.activeThreshold

    /** MB output: mean(approach MBONs) - mean(avoid MBONs). */
    val valence: Float by lazy {
        var a = 0.0; var na = 0; var v = 0.0; var nv = 0
        for (i in connectome.indices(Role.MBON)) {
            when (connectome.neurons[i].valence) {
                Valence.APPROACH -> { a += x[i]; na++ }
                Valence.AVOID -> { v += x[i]; nv++ }
                null -> Unit
            }
        }
        ((if (na > 0) a / na else 0.0) - (if (nv > 0) v / nv else 0.0)).toFloat()
    }

    fun copyActivations(): FloatArray = x.copyOf()
}

/**
 * Deterministic leaky rate model of the subgraph in connectome.json.
 *
 *   x_j(t+1) = clamp(LEAK*x_j + (1-LEAK)*clamp(GAIN*sum_i(w_ij*p_ij*x_i) + I_j, 0, 1), 0, 1)
 *   w_ij     = sign*count / (sum of excitatory counts entering j inside this subgraph)
 *
 * The update is double buffered and synchronous, so the result never depends on
 * iteration order. p_ij is 1 everywhere except on Kenyon cell -> MBON edges, where
 * dopamine slowly depresses it (associative learning). Nothing here is random.
 */
class ConnectomeEngine(val connectome: Connectome) {
    private val params = connectome.params
    private val n = connectome.neurons.size

    // Incoming edges in CSR form, grouped by post-synaptic neuron.
    private val inStart = IntArray(n + 1)
    private val inPre: IntArray
    private val inW: DoubleArray
    private val inEdge: IntArray   // index into plasticity array, or -1

    // Plastic KC->MBON edges.
    private val plasticPre: IntArray
    private val plasticPost: IntArray
    private val p: DoubleArray

    // Dopamine pairing: for each MBON, its DANs and normalized synapse weights.
    private val daStart = IntArray(n + 1)
    private val daPre: IntArray
    private val daW: DoubleArray

    private var x = DoubleArray(n)
    private var next = DoubleArray(n)
    private val input = DoubleArray(n)
    private val queue = ConcurrentLinkedQueue<Stimulus>()
    private val activeStimuli = ArrayList<Stimulus>()
    private val remaining = ArrayList<Int>()

    var learningEnabled: Boolean = true
    var tick: Long = 0
        private set

    init {
        val roles = connectome.neurons.map { it.role }
        val excIn = DoubleArray(n)
        connectome.synapses.forEach { if (it.sign > 0) excIn[it.post] += it.count.toDouble() }
        val sorted = connectome.synapses.withIndex().sortedWith(compareBy({ it.value.post }, { it.index }))
        inPre = IntArray(sorted.size)
        inW = DoubleArray(sorted.size)
        inEdge = IntArray(sorted.size) { -1 }
        val plasticList = ArrayList<Pair<Int, Int>>()
        sorted.forEachIndexed { k, (_, s) ->
            inStart[s.post + 1]++
            inPre[k] = s.pre
            val d = if (excIn[s.post] > 0) excIn[s.post] else 1.0
            inW[k] = s.sign * s.count / d
            if (roles[s.pre] == Role.KC && roles[s.post] == Role.MBON) {
                inEdge[k] = plasticList.size
                plasticList.add(s.pre to s.post)
            }
        }
        for (j in 0 until n) inStart[j + 1] += inStart[j]
        plasticPre = IntArray(plasticList.size) { plasticList[it].first }
        plasticPost = IntArray(plasticList.size) { plasticList[it].second }
        p = DoubleArray(plasticList.size) { 1.0 }

        val daEdges = connectome.synapses.filter { roles[it.pre].isDopamine && roles[it.post] == Role.MBON }
            .groupBy { it.post }
        val pre = ArrayList<Int>(); val w = ArrayList<Double>()
        for (j in 0 until n) {
            val list = daEdges[j].orEmpty().groupBy { it.pre }.toSortedMap()
            val total = list.values.sumOf { e -> e.sumOf { it.count } }.toDouble()
            for ((d, e) in list) { pre.add(d); w.add(e.sumOf { it.count } / total) }
            daStart[j + 1] = pre.size
        }
        daPre = pre.toIntArray(); daW = w.toDoubleArray()
    }

    /** Queue a stimulus. Safe from any thread; applied at the start of the next tick. */
    fun stimulate(s: Stimulus) { queue.add(s) }

    fun stimulate(neurons: IntArray, intensity: Double, ticks: Int) = stimulate(Stimulus(neurons, intensity, ticks))

    /** Advance one tick and return the new snapshot. Call from a single thread. */
    fun step(): BrainSnapshot {
        while (true) {
            val s = queue.poll() ?: break
            activeStimuli.add(s); remaining.add(s.ticks)
        }
        input.fill(0.0)
        var k = 0
        while (k < activeStimuli.size) {
            val s = activeStimuli[k]
            for (i in s.neurons) input[i] += s.intensity
            val left = remaining[k] - 1
            if (left <= 0) { activeStimuli.removeAt(k); remaining.removeAt(k) } else { remaining[k] = left; k++ }
        }

        val leak = params.leak; val gain = params.gain
        for (j in 0 until n) {
            var sum = 0.0
            for (e in inStart[j] until inStart[j + 1]) {
                val pe = inEdge[e]
                sum += inW[e] * (if (pe >= 0) p[pe] else 1.0) * x[inPre[e]]
            }
            val drive = (gain * sum + input[j]).coerceIn(0.0, 1.0)
            next[j] = (leak * x[j] + (1 - leak) * drive).coerceIn(0.0, 1.0)
        }
        if (learningEnabled) learn()
        val t = x; x = next; next = t
        tick++
        return snapshot()
    }

    /** Dopamine-gated depression of KC->MBON edges, computed from x(t). */
    private fun learn() {
        val pl = params.plasticity
        for (e in p.indices) {
            val m = plasticPost[e]
            var da = 0.0
            for (q in daStart[m] until daStart[m + 1]) da += daW[q] * x[daPre[q]]
            val pe = p[e]
            p[e] = (pe - pl.eta * da * x[plasticPre[e]] * pe + pl.recover * (1 - pe)).coerceIn(pl.pMin, 1.0)
        }
    }

    fun snapshot(): BrainSnapshot = BrainSnapshot(tick, FloatArray(n) { x[it].toFloat() }, connectome)

    /** Clear activity and pending stimuli (memories are kept). */
    fun resetActivity() {
        x.fill(0.0); next.fill(0.0); queue.clear(); activeStimuli.clear(); remaining.clear()
    }

    /** Learned synaptic strengths of KC->MBON edges, for saving. */
    fun plasticity(): DoubleArray = p.copyOf()

    fun restorePlasticity(values: DoubleArray) {
        if (values.size == p.size) values.copyInto(p)
    }

    fun forgetAll() { p.fill(1.0) }

    /** Advance memory decay for time spent away: closed form of RECOVER-only ticks. */
    fun decayMemories(ticks: Long) {
        val keep = Math.pow(1 - params.plasticity.recover, ticks.toDouble())
        for (e in p.indices) p[e] = (1 - (1 - p[e]) * keep).coerceIn(params.plasticity.pMin, 1.0)
    }

    val plasticEdgeCount: Int get() = p.size
}
