package com.feedmyfly

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.feedmyfly.audio.BuzzSynth
import com.feedmyfly.audio.Sfx
import com.feedmyfly.brain.Connectome
import com.feedmyfly.game.Config
import com.feedmyfly.game.FactRole
import com.feedmyfly.game.FlyState
import com.feedmyfly.game.Food
import com.feedmyfly.game.GameWorld
import com.feedmyfly.game.Room
import com.feedmyfly.game.SaveStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class FlyViewModel(app: Application) : AndroidViewModel(app) {

    val connectome: Connectome = app.assets.open("connectome.json").bufferedReader().use {
        Connectome.parse(it.readText())
    }
    private val store = SaveStore(app)
    private val world = GameWorld(connectome, store.load())
    private val buzz = BuzzSynth()
    private val sfx = Sfx(app).apply { enabled = store.soundEnabled }

    private val _state = MutableStateFlow(world.state)
    val state: StateFlow<FlyState> = _state.asStateFlow()

    private val _fact = MutableStateFlow<FactRole?>(null)
    val fact: StateFlow<FactRole?> = _fact.asStateFlow()

    private val _selectedNeuron = MutableStateFlow<Int?>(null)
    val selectedNeuron: StateFlow<Int?> = _selectedNeuron.asStateFlow()

    var soundEnabled: Boolean = store.soundEnabled
        set(v) { field = v; store.soundEnabled = v; sfx.enabled = v; if (!v) buzz.stop() }
    var reduceMotion: Boolean = store.reduceMotion
        set(v) { field = v; store.reduceMotion = v }
    var showDebug: Boolean = store.showDebug
        set(v) { field = v; store.showDebug = v }

    init {
        val saved = store.load()
        if (saved != null && saved.savedAtMs > 0) {
            val awayMs = System.currentTimeMillis() - saved.savedAtMs
            world.advanceAway(awayMs / Config.TICK_MS)
            val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
            val days = today - saved.lastPlayedDay
            world.setStreak(if (days == 1L) saved.streakDays + 1 else if (days == 0L) saved.streakDays else 1)
        } else {
            world.setStreak(1)
        }
        viewModelScope.launch { loop() }
    }

    private suspend fun loop() = withContext(Dispatchers.Default) {
        var next = System.nanoTime()
        while (isActive) {
            val s = world.tick()
            _state.value = s
            world.pendingFact?.let {
                if (_fact.value == null) { _fact.value = it; world.consumeFact(); sfx.play(Sfx.Cue.CHIME, 0.8f) }
            }
            if (soundEnabled) buzz.update(s) else buzz.stop()
            cueSounds(s)
            if (s.tick % 100L == 0L) persist()
            next += Config.TICK_MS * 1_000_000
            val wait = (next - System.nanoTime()) / 1_000_000
            if (wait > 0) delay(wait) else next = System.nanoTime()
        }
    }

    /** Sounds follow the fly's state, so they mark what the brain actually did. */
    private var wasEating = false
    private var wasGrooming = false
    private var wasEscaping = false
    private var wasAsleep = false

    private fun cueSounds(s: com.feedmyfly.game.FlyState) {
        if (s.eating && !wasEating) sfx.play(Sfx.Cue.SLURP, 0.8f)
        if (s.eating && s.tick % 7L == 0L) sfx.play(Sfx.Cue.MUNCH, 0.5f)
        if (s.escaping && !wasEscaping) sfx.play(Sfx.Cue.WHOOSH, 0.9f)
        if (s.grooming && !wasGrooming) sfx.play(Sfx.Cue.BUBBLE, 0.5f)
        if (s.asleep && !wasAsleep) sfx.play(Sfx.Cue.SNORE, 0.6f)
        else if (s.asleep && s.tick % 55L == 0L) sfx.play(Sfx.Cue.SNORE, 0.45f)
        wasEating = s.eating; wasGrooming = s.grooming; wasEscaping = s.escaping; wasAsleep = s.asleep
    }

    private fun persist() {
        val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        store.save(world.save().copy(savedAtMs = System.currentTimeMillis(), lastPlayedDay = today))
    }

    // ---- player actions ----
    fun feed(food: Food) {
        world.feed(food)
        sfx.play(if (food.bitter > 0.5) Sfx.Cue.YUCK else Sfx.Cue.TAP, 0.8f)
    }
    fun loom(side: String) = world.loom(side)
    fun rub() {
        world.rub()
        if (world.state.tick % 6L == 0L) sfx.play(Sfx.Cue.SPLASH, 0.35f)
    }
    fun swipeReel() {
        world.swipeReel()
        sfx.play(Sfx.Cue.SWIPE, 0.6f)
    }
    fun reward() = world.reward()
    fun punish() = world.punish()
    fun smell(glomerulus: String) = world.smell(glomerulus)
    fun enter(room: Room) = world.enter(room)
    fun selectNeuron(i: Int?) { _selectedNeuron.value = i }
    fun dismissFact() { _fact.value = null }

    fun playDiscovery() = sfx.play(Sfx.Cue.CHIME, 0.8f)

    fun resetMemories() {
        world.forget()
        persist()
    }

    fun onPause() { buzz.stop(); persist() }

    override fun onCleared() {
        buzz.release(); sfx.release(); persist(); super.onCleared()
    }
}
