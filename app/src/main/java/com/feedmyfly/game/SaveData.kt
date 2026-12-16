package com.feedmyfly.game

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SaveData(
    val hunger: Double = 0.35,
    val energy: Double = 0.8,
    val dirt: Double = 0.1,
    val dopamine: Double = 0.0,
    val overstimulated: Double = 0.0,
    val mood: Double = 0.0,
    val room: String = Room.KITCHEN.name,
    val meals: Int = 0,
    val careScore: Double = 0.5,
    val streakDays: Int = 0,
    val discovered: List<String> = emptyList(),
    val foodCounts: Map<String, Int> = emptyMap(),
    val plasticity: DoubleArray = DoubleArray(0),
    val savedAtMs: Long = 0,
    val lastPlayedDay: Long = 0,
) {
    override fun equals(other: Any?) = other is SaveData && savedAtMs == other.savedAtMs
    override fun hashCode() = savedAtMs.hashCode()
}

/** Saved in plain SharedPreferences: small, synchronous and no extra dependency. */
class SaveStore(context: Context) {
    private val prefs = context.getSharedPreferences("feedmyfly", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): SaveData? = prefs.getString(KEY, null)?.let {
        runCatching { json.decodeFromString(SaveData.serializer(), it) }.getOrNull()
    }

    fun save(data: SaveData) {
        prefs.edit().putString(KEY, json.encodeToString(SaveData.serializer(), data)).apply()
    }

    fun clear() = prefs.edit().remove(KEY).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound", true)
        set(v) = prefs.edit().putBoolean("sound", v).apply()

    var reduceMotion: Boolean
        get() = prefs.getBoolean("reduceMotion", false)
        set(v) = prefs.edit().putBoolean("reduceMotion", v).apply()

    var showDebug: Boolean
        get() = prefs.getBoolean("debug", false)
        set(v) = prefs.edit().putBoolean("debug", v).apply()

    /** Sideload builds look for a new version on launch. Off means never ask the network. */
    var autoUpdate: Boolean
        get() = prefs.getBoolean("autoUpdate", true)
        set(v) = prefs.edit().putBoolean("autoUpdate", v).apply()

    /** A version the user said "not now" to, so the banner stops nagging about it. */
    var skippedVersionCode: Int
        get() = prefs.getInt("skippedVersion", 0)
        set(v) = prefs.edit().putInt("skippedVersion", v).apply()

    private companion object { const val KEY = "save_v2" }
}
