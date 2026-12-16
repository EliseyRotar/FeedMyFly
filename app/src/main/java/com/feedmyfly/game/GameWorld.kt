package com.feedmyfly.game

import com.feedmyfly.brain.BrainSnapshot
import com.feedmyfly.brain.Connectome
import com.feedmyfly.brain.ConnectomeEngine
import com.feedmyfly.brain.Role
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The game around the brain. Pure Kotlin and deterministic: the same gestures in
 * the same order always give the same fly, which is what makes the brain honest.
 *
 * The rule throughout: the player's gestures only inject current into real
 * sensory neurons. Whether the fly eats, jumps or grooms is read back out of the
 * motor neurons, never decided here.
 */
class GameWorld(val connectome: Connectome, saved: SaveData? = null) {

    val engine = ConnectomeEngine(connectome)

    private val sugar = connectome.indices(Role.SENSORY_SUGAR)
    private val bitter = connectome.indices(Role.SENSORY_BITTER)
    private val jon = connectome.indices(Role.SENSORY_JON)
    private val reel = connectome.indices(Role.SENSORY_REEL)
    private val pam = connectome.indices(Role.REWARD_PAM)
    private val ppl1 = connectome.indices(Role.PUNISH_PPL1)
    private val loomLeft = connectome.indices(Role.SENSORY_LOOM, "left")
    private val loomRight = connectome.indices(Role.SENSORY_LOOM, "right")

    var state: FlyState = FlyState(); private set

    private var flightTicks = 0
    private var lastFactTick = -Config.FACT_COOLDOWN_TICKS.toLong()
    private val discovered = LinkedHashSet<String>()
    private val foodCount = HashMap<Food, Int>()
    private var meals = 0
    private var careAccum = 0.5
    private var streak = 0

    /** A fact that just became available, consumed by the UI. */
    var pendingFact: FactRole? = null; private set
    fun consumeFact() { pendingFact = null }

    init {
        saved?.let { restore(it) }
        state = state.copy(activations = engine.snapshot().copyActivations())
    }

    // ---- player gestures -------------------------------------------------

    /** Offer food. Taste drives the real sugar and bitter receptor neurons. */
    fun feed(food: Food) {
        if (state.hunger <= Config.MIN_HUNGER_TO_FEED && food.sugar > 0.5) return
        if (food.sugar > 0) engine.stimulate(sugar, food.sugar, Config.TASTE_TICKS)
        if (food.bitter > 0) engine.stimulate(bitter, food.bitter, Config.TASTE_TICKS)
        food.odor?.let { smell(it) }
        foodCount[food] = (foodCount[food] ?: 0) + 1
    }

    /** An odour: drives the receptor neurons of one real glomerulus. */
    fun smell(glomerulus: String, intensity: Double = 1.0) {
        val idx = connectome.odor(glomerulus)
        if (idx.isNotEmpty()) engine.stimulate(idx, intensity, Config.ODOR_TICKS)
    }

    /** Something large looming on one side: LPLC2 and LC4 cells of that side. */
    fun loom(side: String, intensity: Double = 1.0) {
        engine.stimulate(if (side == "left") loomLeft else loomRight, intensity, Config.LOOM_TICKS)
    }

    /** Rubbing the antennae: Johnston's organ mechanosensory neurons. */
    fun rub(intensity: Double = 1.0) = engine.stimulate(jon, intensity, Config.RUB_TICKS)

    /** A reel swipe: the visual relay cells that feed the reward dopamine neurons. */
    fun swipeReel() = engine.stimulate(reel, 1.0, Config.REEL_TICKS)

    /** Praise: drives the reward dopamine neurons directly (used for training). */
    fun reward(ticks: Int = 20) = engine.stimulate(pam, 1.0, ticks)

    /** Scold: drives the punishment dopamine neurons. */
    fun punish(ticks: Int = 20) = engine.stimulate(ppl1, 1.0, ticks)

    fun enter(room: Room) { state = state.copy(room = room) }

    fun setStreak(days: Int) { streak = days; state = state.copy(streakDays = days) }

    // ---- the tick --------------------------------------------------------

    fun tick(): FlyState {
        val snap = engine.step()
        var s = state

        val feedDrive = snap.max(Role.MOTOR_FEED)
        val escL = snap.max(Role.MOTOR_ESCAPE, "left")
        val escR = snap.max(Role.MOTOR_ESCAPE, "right")
        val groomDrive = snap.max(Role.MOTOR_GROOM)
        val th = connectome.params.activeThreshold.toFloat()

        val eating = feedDrive >= th && !s.asleep
        val escaping = max(escL, escR) >= th && !s.asleep
        val grooming = groomDrive >= th && !eating && !escaping && !s.asleep

        // needs
        var hunger = s.hunger + Config.HUNGER_RISE
        var dirt = s.dirt + Config.DIRT_RISE
        var energy = s.energy
        var meal = meals
        if (eating) {
            val before = hunger
            hunger = max(0.0, hunger - Config.HUNGER_DROP_EATING)
            dirt = min(1.0, dirt + Config.DIRT_PER_MEAL * (before - hunger))
            energy = min(1.0, energy + (before - hunger) * 0.5)
            if (before > 0.05 && hunger <= 0.05) meal++
        }
        if (grooming) dirt = max(0.0, dirt - 0.004)

        // sleep: driven by the energy budget, not by a neuron (the subgraph has no clock)
        var asleep = s.asleep
        if (asleep) {
            energy = min(1.0, energy + Config.ENERGY_GAIN_ASLEEP)
            if (energy >= Config.SLEEP_ENERGY_OUT || escaping) asleep = false
        } else {
            energy = max(0.0, energy - Config.ENERGY_DROP_AWAKE)
            if (energy <= Config.SLEEP_ENERGY_IN && s.room == Room.BEDROOM) asleep = true
        }

        // dopamine meter from the real PAM neurons
        val pamMean = snap.mean(Role.REWARD_PAM)
        var dop = (s.dopamine + Config.DOPAMINE_GAIN * pamMean - Config.DOPAMINE_DECAY).coerceIn(0.0, 1.0)
        var over = s.overstimulated + if (dop > Config.OVERSTIM_THRESHOLD) Config.OVERSTIM_RISE else -Config.OVERSTIM_FALL
        over = over.coerceIn(0.0, 1.0)

        // body animation targets, smoothed so nothing snaps
        val probTarget = if (eating) 1.0 else 0.0
        val wingTarget = when {
            escaping -> 1.0
            asleep -> 0.0
            else -> (0.1 + 0.5 * max(0f, 1f - feedDrive).toDouble()) * (1 - over) * 0.25
        }
        val groomTarget = if (grooming) min(1.0, groomDrive.toDouble() * 1.2) else 0.0
        val proboscis = approach(s.proboscis, probTarget, 0.14)
        val wing = approach(s.wingBeat, wingTarget, 0.1)
        val groomAmt = approach(s.groomAmount, groomTarget, 0.12)

        if (escaping) flightTicks = Config.ESCAPE_FLIGHT_TICKS
        else if (flightTicks > 0) flightTicks--
        val flight = if (flightTicks > 0)
            1.0 - abs(flightTicks - Config.ESCAPE_FLIGHT_TICKS / 2.0) / (Config.ESCAPE_FLIGHT_TICKS / 2.0)
        else 0.0

        val posture = when {
            asleep -> Posture.SLEEPING
            escaping || flightTicks > 0 -> if (flight > 0.25) Posture.FLYING else Posture.BUZZING
            eating -> Posture.EATING
            grooming -> Posture.GROOMING
            pamMean >= th && dop > 0.5 -> Posture.STARING
            else -> Posture.IDLE
        }

        val wellbeing = (1 - hunger) * 0.35 + energy * 0.25 + (1 - dirt) * 0.2 + (1 - over) * 0.2
        careAccum += (wellbeing - careAccum) * Config.MOOD_SMOOTHING
        val mood = s.mood + ((wellbeing - 0.5) * 2 - s.mood) * Config.MOOD_SMOOTHING

        checkDiscoveries(snap, th)

        s = s.copy(
            tick = snap.tick, posture = posture,
            hunger = hunger.coerceIn(0.0, 1.0), energy = energy, dirt = dirt.coerceIn(0.0, 1.0),
            dopamine = dop, overstimulated = over, mood = mood.coerceIn(-1.0, 1.0),
            proboscis = proboscis, wingBeat = wing, groomAmount = groomAmt, flightProgress = flight,
            motorFeed = feedDrive, motorEscapeLeft = escL, motorEscapeRight = escR,
            motorGroom = groomDrive, pamMean = pamMean, ppl1Mean = snap.mean(Role.PUNISH_PPL1),
            valence = snap.valence,
            eating = eating, escaping = escaping, grooming = grooming, asleep = asleep,
            activations = snap.copyActivations(),
            litPath = if (eating || escaping || grooming) litPath(snap) else emptySet(),
            discovered = LinkedHashSet(discovered),
            favouriteFood = foodCount.maxByOrNull { it.value }?.takeIf { it.value >= 3 }?.key,
            learnedOdors = learnedOdors(),
            meals = meal, careScore = careAccum, streakDays = streak,
        )
        meals = meal
        state = s
        return s
    }

    /** Catch-up for time the app was closed: needs move on, memories fade a little. */
    fun advanceAway(ticks: Long) {
        val t = min(ticks, Config.AWAY_MAX_TICKS)
        if (t <= 0) return
        engine.decayMemories(t)
        state = state.copy(
            hunger = min(1.0, state.hunger + Config.HUNGER_RISE * t),
            dirt = min(1.0, state.dirt + Config.DIRT_RISE * t),
            energy = min(1.0, state.energy + Config.ENERGY_GAIN_ASLEEP * t * 0.25),
            dopamine = max(0.0, state.dopamine - Config.DOPAMINE_DECAY * t),
            overstimulated = max(0.0, state.overstimulated - Config.OVERSTIM_FALL * t),
        )
    }

    /** Odour preferences the fly actually learned, as a change in MB output valence. */
    fun learnedOdors(): Map<String, Float> {
        val p = engine.plasticity()
        if (p.isEmpty()) return emptyMap()
        return connectome.glomeruli.associateWith { g ->
            val probe = ConnectomeEngine(connectome).apply { learningEnabled = false }
            probe.restorePlasticity(p)
            probe.stimulate(connectome.odor(g), 1.0, 40)
            var snap = probe.snapshot()
            repeat(40) { snap = probe.step() }
            snap.valence
        }
    }

    private fun approach(now: Double, target: Double, rate: Double) = now + (target - now) * rate

    private fun litPath(snap: BrainSnapshot): Set<Int> {
        val th = connectome.params.activeThreshold.toFloat() * 0.5f
        return connectome.neurons.indices.filter { snap[it] >= th }.toSet()
    }

    private fun checkDiscoveries(snap: BrainSnapshot, th: Float) {
        if (pendingFact != null) return
        if (snap.tick - lastFactTick < Config.FACT_COOLDOWN_TICKS) return
        for (f in FactRole.entries) {
            if (f.name in discovered) continue
            if (snap.max(f.role) >= th) {
                discovered.add(f.name)
                pendingFact = f
                lastFactTick = snap.tick
                return
            }
        }
    }

    // ---- persistence -----------------------------------------------------

    fun save(): SaveData = SaveData(
        hunger = state.hunger, energy = state.energy, dirt = state.dirt,
        dopamine = state.dopamine, overstimulated = state.overstimulated, mood = state.mood,
        room = state.room.name, meals = meals, careScore = careAccum, streakDays = streak,
        discovered = discovered.toList(),
        foodCounts = foodCount.mapKeys { it.key.name },
        plasticity = engine.plasticity(),
    )

    private fun restore(d: SaveData) {
        discovered.addAll(d.discovered)
        d.foodCounts.forEach { (k, v) -> runCatching { foodCount[Food.valueOf(k)] = v } }
        meals = d.meals; careAccum = d.careScore; streak = d.streakDays
        engine.restorePlasticity(d.plasticity)
        state = state.copy(
            hunger = d.hunger, energy = d.energy, dirt = d.dirt, dopamine = d.dopamine,
            overstimulated = d.overstimulated, mood = d.mood, meals = d.meals,
            careScore = d.careScore, streakDays = d.streakDays,
            room = runCatching { Room.valueOf(d.room) }.getOrDefault(Room.KITCHEN),
            discovered = LinkedHashSet(discovered),
        )
    }

    fun forget() {
        engine.forgetAll()
        foodCount.clear()
    }
}
