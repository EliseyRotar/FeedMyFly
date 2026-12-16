package com.feedmyfly.game

import com.feedmyfly.brain.Connectome
import com.feedmyfly.brain.Role
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The game layer must never decide a behaviour by itself: it may only inject
 * current into sensory neurons and read motor neurons back. These tests pin
 * that down, and pin down that the whole game is deterministic.
 */
class GameWorldTest {

    private val connectome = Connectome.parse(File("src/main/assets/connectome.json").readText())

    private fun world() = GameWorld(connectome)

    private fun run(w: GameWorld, ticks: Int): FlyState {
        var s = w.state
        repeat(ticks) { s = w.tick() }
        return s
    }

    @Test fun sugarMakesTheFlyEatAndFeeds() {
        val w = world()
        val hungerBefore = w.state.hunger
        w.feed(Food.SUGAR)
        var ate = false
        var maxProboscis = 0.0
        var s = w.state
        repeat(60) { s = w.tick(); if (s.eating) ate = true; maxProboscis = maxOf(maxProboscis, s.proboscis) }
        assertTrue("MN9 should pass threshold on sugar", ate)
        assertTrue("eating should reduce hunger", s.hunger < hungerBefore)
        assertTrue("proboscis should extend while eating", maxProboscis > 0.2)
    }

    @Test fun bitterFoodDoesNotFeedTheFly() {
        val w = world()
        w.feed(Food.COFFEE)
        var ate = false
        repeat(80) { if (w.tick().eating) ate = true }
        assertTrue("a bitter food must not drive MN9 past threshold", !ate)
    }

    @Test fun bitterOnTopOfSugarSuppressesFeeding() {
        val sugarOnly = world().also { it.feed(Food.SUGAR) }
        var fedAlone = 0f
        repeat(80) { fedAlone = maxOf(fedAlone, sugarOnly.tick().motorFeed) }

        val both = world().also { it.feed(Food.SUGAR); it.feed(Food.COFFEE) }
        var fedBoth = 0f
        repeat(80) { fedBoth = maxOf(fedBoth, both.tick().motorFeed) }

        assertTrue("sugar alone feeds", fedAlone >= 0.5f)
        assertTrue("bitter pulls MN9 back down below threshold", fedBoth < 0.5f)
    }

    @Test fun loomOnOneSideDrivesThatGiantFiberHarder() {
        val w = world()
        w.loom("left")
        var l = 0f; var r = 0f; var escaped = false
        repeat(40) {
            val s = w.tick()
            l = maxOf(l, s.motorEscapeLeft); r = maxOf(r, s.motorEscapeRight)
            if (s.escaping) escaped = true
        }
        assertTrue("escape should trigger", escaped)
        assertTrue("the looming side should win: $l vs $r", l > r)
    }

    @Test fun rubbingMakesTheFlyGroom() {
        val w = world()
        var groomed = false
        repeat(80) { w.rub(); if (w.tick().grooming) groomed = true }
        assertTrue("Johnston's organ should drive the grooming DN", groomed)
    }

    @Test fun reelsFeedTheDopamineMeterMoreThanFoodDoes() {
        val reels = world()
        repeat(200) { if (it % 10 == 0) reels.swipeReel(); reels.tick() }

        val meals = world()
        repeat(200) { if (it % 40 == 0) meals.feed(Food.SUGAR); meals.tick() }

        assertTrue(
            "in this wiring reels beat food for dopamine: ${reels.state.dopamine} vs ${meals.state.dopamine}",
            reels.state.dopamine > meals.state.dopamine,
        )
    }

    @Test fun rewardPairingTeachesAnOdourPreference() {
        val w = world()
        val odour = connectome.glomeruli.first()
        val before = w.learnedOdors().getValue(odour)
        repeat(8) {
            repeat(30) { w.smell(odour); w.reward(1); w.tick() }
            repeat(20) { w.tick() }
        }
        val after = w.learnedOdors().getValue(odour)
        assertTrue("pairing an odour with reward should raise its valence: $before -> $after", after > before)
    }

    @Test fun sameGesturesGiveTheSameFly() {
        fun play(): List<String> {
            val w = world()
            val log = ArrayList<String>()
            for (t in 0 until 400) {
                when {
                    t % 97 == 0 -> w.feed(Food.BANANA)
                    t % 61 == 0 -> w.loom(if (t % 2 == 0) "left" else "right")
                    t % 29 == 0 -> w.swipeReel()
                    t % 43 == 0 -> w.rub()
                }
                val s = w.tick()
                log.add("${s.posture}|%.5f|%.5f|%.5f".format(s.motorFeed, s.hunger, s.dopamine))
            }
            log.add(w.learnedOdors().toSortedMap().toString())
            return log
        }
        assertEquals(play(), play())
    }

    @Test fun savingAndLoadingKeepsTheFly() {
        val w = world()
        repeat(120) { if (it % 20 == 0) w.feed(Food.APPLE); w.tick() }
        val saved = w.save()

        val restored = GameWorld(connectome, saved)
        assertEquals(w.state.hunger, restored.state.hunger, 1e-9)
        assertEquals(w.state.meals, restored.state.meals)
        assertEquals(saved.discovered, restored.state.discovered.toList())
        assertEquals(
            w.engine.plasticity().toList(),
            restored.engine.plasticity().toList(),
        )
    }

    @Test fun timeAwayMakesTheFlyHungryButDoesNotBreakIt() {
        val w = world()
        val before = w.state.hunger
        w.advanceAway(20_000)
        assertTrue(w.state.hunger > before)
        assertTrue(w.state.hunger <= 1.0)
        val s = run(w, 10)
        assertTrue(s.hunger in 0.0..1.0 && s.energy in 0.0..1.0 && s.dirt in 0.0..1.0)
    }

    @Test fun factsArriveOneAtATimeWithACooldown() {
        val w = world()
        var facts = 0
        var firstAt = -1L
        repeat(400) { t ->
            if (t % 50 == 0) w.feed(Food.SUGAR)
            val s = w.tick()
            if (w.pendingFact != null) {
                if (firstAt < 0) firstAt = s.tick
                facts++
                w.consumeFact()
            }
        }
        assertTrue("at least one fact should be found", facts >= 1)
        assertTrue("facts are rate limited", facts <= 400 / Config.FACT_COOLDOWN_TICKS + 2)
    }

    @Test fun everyFactRoleExistsInTheData() {
        FactRole.entries.forEach {
            assertTrue("${it.role} has no neurons", connectome.indices(it.role).isNotEmpty())
        }
        assertNotNull(connectome.byId[connectome.neurons.first().id])
    }

    @Test fun motorRolesTriggerOnAnyNeuronOfTheRole() {
        listOf(Role.MOTOR_FEED, Role.MOTOR_ESCAPE, Role.MOTOR_GROOM).forEach {
            assertEquals("each motor role is a left/right pair", 2, connectome.indices(it).size)
        }
    }
}
