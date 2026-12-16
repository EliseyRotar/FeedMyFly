package com.feedmyfly.game

import com.feedmyfly.brain.Role

/** Everything the UI needs for one frame. Immutable; published once per tick. */
data class FlyState(
    val tick: Long = 0,
    val room: Room = Room.KITCHEN,
    val posture: Posture = Posture.IDLE,
    val hunger: Double = 0.35,
    val energy: Double = 0.8,
    val dirt: Double = 0.1,
    val dopamine: Double = 0.0,
    val overstimulated: Double = 0.0,
    val mood: Double = 0.0,
    val proboscis: Double = 0.0,      // 0..1 extension, smoothed
    val wingBeat: Double = 0.0,       // 0..1 wing flutter amount, smoothed
    val groomAmount: Double = 0.0,    // 0..1 front legs raised, smoothed
    val flightProgress: Double = 0.0, // 0..1 take-off arc
    val motorFeed: Float = 0f,
    val motorEscapeLeft: Float = 0f,
    val motorEscapeRight: Float = 0f,
    val motorGroom: Float = 0f,
    val pamMean: Float = 0f,
    val ppl1Mean: Float = 0f,
    val valence: Float = 0f,
    val eating: Boolean = false,
    val escaping: Boolean = false,
    val grooming: Boolean = false,
    val asleep: Boolean = false,
    val activations: FloatArray = FloatArray(0),
    val litPath: Set<Int> = emptySet(),
    val discovered: Set<String> = emptySet(),
    val favouriteFood: Food? = null,
    val learnedOdors: Map<String, Float> = emptyMap(),
    val meals: Int = 0,
    val streakDays: Int = 0,
    val careScore: Double = 0.5,
) {
    val isDopamineStare: Boolean get() = posture == Posture.STARING
    val wellbeing: Double
        get() = ((1 - hunger) * 0.35 + energy * 0.25 + (1 - dirt) * 0.2 + (1 - overstimulated) * 0.2)

    override fun equals(other: Any?): Boolean =
        other is FlyState && tick == other.tick && posture == other.posture && room == other.room
    override fun hashCode(): Int = (tick.hashCode() * 31 + posture.ordinal) * 31 + room.ordinal
}

/** The seven roles that can trigger a fact popup, matched to string resources. */
enum class FactRole(val role: Role) {
    MOTOR_FEED(Role.MOTOR_FEED),
    MOTOR_ESCAPE(Role.MOTOR_ESCAPE),
    SENSORY_LOOM(Role.SENSORY_LOOM),
    REWARD_PAM(Role.REWARD_PAM),
    SENSORY_REEL(Role.SENSORY_REEL),
    SENSORY_JON(Role.SENSORY_JON),
    SENSORY_SUGAR(Role.SENSORY_SUGAR),
    SENSORY_BITTER(Role.SENSORY_BITTER),
    MOTOR_GROOM(Role.MOTOR_GROOM),
    KC(Role.KC),
    MBON(Role.MBON),
    PUNISH_PPL1(Role.PUNISH_PPL1),
}
