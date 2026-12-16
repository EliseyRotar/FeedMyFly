package com.feedmyfly

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.feedmyfly.audio.BuzzSynth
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

    private val _state = MutableStateFlow(world.state)
    val state: StateFlow<FlyState> = _state.asStateFlow()

    private val _fact = MutableStateFlow<FactRole?>(null)
    val fact: StateFlow<FactRole?> = _fact.asStateFlow()

    private val _selectedNeuron = MutableStateFlow<Int?>(null)
    val selectedNeuron: StateFlow<Int?> = _selectedNeuron.asStateFlow()

    var soundEnabled: Boolean = store.soundEnabled
        set(v) { field = v; store.soundEnabled = v; if (!v) buzz.stop() }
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
            world.pendingFact?.let { if (_fact.value == null) { _fact.value = it; world.consumeFact() } }
            if (soundEnabled) buzz.update(s) else buzz.stop()
            if (s.tick % 100L == 0L) persist()
            next += Config.TICK_MS * 1_000_000
            val wait = (next - System.nanoTime()) / 1_000_000
            if (wait > 0) delay(wait) else next = System.nanoTime()
        }
    }

    private fun persist() {
        val today = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        store.save(world.save().copy(savedAtMs = System.currentTimeMillis(), lastPlayedDay = today))
    }

    // ---- player actions ----
    fun feed(food: Food) = world.feed(food)
    fun loom(side: String) = world.loom(side)
    fun rub() = world.rub()
    fun swipeReel() = world.swipeReel()
    fun reward() = world.reward()
    fun punish() = world.punish()
    fun smell(glomerulus: String) = world.smell(glomerulus)
    fun enter(room: Room) = world.enter(room)
    fun selectNeuron(i: Int?) { _selectedNeuron.value = i }
    fun dismissFact() { _fact.value = null }

    fun resetMemories() {
        world.forget()
        persist()
    }

    fun onPause() { buzz.stop(); persist() }

    override fun onCleared() {
        buzz.release(); persist(); super.onCleared()
    }
}
