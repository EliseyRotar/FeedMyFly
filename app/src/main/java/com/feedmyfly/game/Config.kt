package com.feedmyfly.game

/**
 * Game-layer constants. None of these are neurons: hunger, energy, cleanliness
 * and the reel meter are bookkeeping for the player, while everything the fly
 * actually *does* is decided by the connectome engine.
 *
 * One tick is 100 ms (connectome.json engine.tickMs), so 600 ticks = 1 minute.
 */
object Config {
    const val TICK_MS = 100L

    // --- needs (per tick, 10 ticks per second) ---
    const val HUNGER_RISE = 0.000037          // hungry again after about 45 minutes
    const val ENERGY_DROP_AWAKE = 0.0000079   // tired after about 3 hours awake
    const val ENERGY_GAIN_ASLEEP = 0.00014    // a full night in about 10 minutes
    const val DIRT_RISE = 0.0000139           // grubby after about 2 hours
    const val DIRT_PER_MEAL = 0.04
    const val HUNGER_DROP_EATING = 0.012       // while MN9 is firing
    const val MOOD_SMOOTHING = 0.02

    // --- dopamine meter ---
    const val DOPAMINE_GAIN = 0.05
    const val DOPAMINE_DECAY = 0.0015          // the high fades over about ten minutes
    const val OVERSTIM_THRESHOLD = 0.85        // held above this -> jaded
    const val OVERSTIM_RISE = 0.0004           // about four minutes of non-stop reels
    const val OVERSTIM_FALL = 0.00012

    // --- stimulation (how long a gesture drives its sensory neurons) ---
    const val TASTE_TICKS = 25
    const val REEL_TICKS = 10
    const val LOOM_TICKS = 8                   // 3 ticks never reaches DNp01 threshold
    const val RUB_TICKS = 6
    const val ODOR_TICKS = 30

    // --- behaviour timings ---
    const val ESCAPE_FLIGHT_TICKS = 20
    const val SLEEP_ENERGY_IN = 0.15
    const val SLEEP_ENERGY_OUT = 0.9
    const val FACT_COOLDOWN_TICKS = 300        // 30 s
    const val AWAY_MAX_TICKS = 36_000L         // at most 1 h of catch-up on resume

    // --- feeding ---
    const val MIN_HUNGER_TO_FEED = 0.1
}

/** A food item. Its taste decides which real gustatory neurons fire. */
enum class Food(val sugar: Double, val bitter: Double, val odor: String?) {
    SUGAR(1.0, 0.0, null),
    BANANA(0.85, 0.0, "DM2"),
    APPLE(0.7, 0.05, "DM1"),
    COFFEE(0.15, 1.0, "VA2"),
    VINEGAR(0.45, 0.25, "DM4"),
}

enum class Room { KITCHEN, BATH, BEDROOM, GARDEN }

enum class Posture { IDLE, EATING, GROOMING, BUZZING, FLYING, SLEEPING, STARING }
