package com.feedmyfly.brain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Functional role of a neuron inside the game's subgraph. Read from connectome.json. */
enum class Role(val isSensory: Boolean = false, val isMotor: Boolean = false) {
    SENSORY_SUGAR(isSensory = true),
    SENSORY_BITTER(isSensory = true),
    SENSORY_LOOM(isSensory = true),
    SENSORY_JON(isSensory = true),
    SENSORY_REEL(isSensory = true),
    SENSORY_ODOR(isSensory = true),
    PN,
    KC,
    MBON,
    REWARD_PAM,
    PUNISH_PPL1,
    INTER,
    MOTOR_FEED(isMotor = true),
    MOTOR_ESCAPE(isMotor = true),
    MOTOR_GROOM(isMotor = true);

    val isDopamine: Boolean get() = this == REWARD_PAM || this == PUNISH_PPL1
}

enum class Circuit { FEED, ESCAPE, GROOM, REWARD, LEARN }

enum class Valence { APPROACH, AVOID }

/** One real FlyWire neuron. [index] is its position in neurons[]. */
data class Neuron(
    val index: Int,
    val id: String,
    val cellType: String,
    val side: String,
    val role: Role,
    val circuits: List<Circuit>,
    val transmitter: String,
    val glomerulus: String? = null,
    val valence: Valence? = null,
)

/** One real connection: [count] synapses from [pre] to [post], [sign] +1 or -1. */
data class Synapse(val pre: Int, val post: Int, val count: Int, val sign: Int)

data class PlasticityParams(val eta: Double, val recover: Double, val pMin: Double)

data class EngineParams(
    val leak: Double,
    val gain: Double,
    val tickMs: Long,
    val activeThreshold: Double,
    val plasticity: PlasticityParams,
)

/** The parsed connectome.json. Data is used exactly as stored. */
class Connectome(
    val neurons: List<Neuron>,
    val synapses: List<Synapse>,
    val params: EngineParams,
    val license: String,
    val selfTest: JsonObject,
) {
    val byId: HashMap<String, Neuron> = HashMap<String, Neuron>(neurons.size * 2).apply {
        neurons.forEach { put(it.id, it) }
    }

    private val roleIndex: Map<Role, IntArray> =
        Role.entries.associateWith { r -> neurons.filter { it.role == r }.map { it.index }.toIntArray() }

    fun indices(role: Role): IntArray = roleIndex.getValue(role)

    fun indices(role: Role, side: String): IntArray =
        indices(role).filter { neurons[it].side == side }.toIntArray()

    fun odor(glomerulus: String): IntArray =
        neurons.filter { it.glomerulus == glomerulus }.map { it.index }.toIntArray()

    val glomeruli: List<String> = neurons.mapNotNull { it.glomerulus }.distinct()

    val incomingCount: IntArray = IntArray(neurons.size).also { a -> synapses.forEach { a[it.post]++ } }
    val outgoingCount: IntArray = IntArray(neurons.size).also { a -> synapses.forEach { a[it.pre]++ } }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(text: String): Connectome {
            val root = json.parseToJsonElement(text).jsonObject
            val neurons = root.getValue("neurons").jsonArray.mapIndexed { i, el ->
                val o = el.jsonObject
                Neuron(
                    index = i,
                    id = o.str("id"),
                    cellType = o.str("cellType"),
                    side = o.str("side"),
                    role = Role.valueOf(o.str("role")),
                    circuits = o.getValue("circuits").jsonArray.map { Circuit.valueOf(it.jsonPrimitive.content) },
                    transmitter = o["nt"]?.jsonPrimitive?.content ?: "",
                    glomerulus = o["glomerulus"]?.jsonPrimitive?.content,
                    valence = o["valence"]?.jsonPrimitive?.content?.let { Valence.valueOf(it.uppercase()) },
                )
            }
            val synapses = root.getValue("synapses").jsonArray.map { el ->
                val a = el as JsonArray
                Synapse(a[0].jsonPrimitive.int, a[1].jsonPrimitive.int, a[2].jsonPrimitive.int, a[3].jsonPrimitive.int)
            }
            val e = root.getValue("engine").jsonObject
            val p = e.getValue("plasticity").jsonObject
            val params = EngineParams(
                leak = e.dbl("leak"),
                gain = e.dbl("gain"),
                tickMs = e.getValue("tickMs").jsonPrimitive.int.toLong(),
                activeThreshold = e.dbl("activeThreshold"),
                plasticity = PlasticityParams(p.dbl("eta"), p.dbl("recover"), p.dbl("pMin")),
            )
            val meta = root.getValue("meta").jsonObject
            return Connectome(neurons, synapses, params, meta.str("license"), root.getValue("selfTest").jsonObject)
        }

        private fun JsonObject.str(k: String) = getValue(k).jsonPrimitive.content
        private fun JsonObject.dbl(k: String) = getValue(k).jsonPrimitive.double
    }
}
