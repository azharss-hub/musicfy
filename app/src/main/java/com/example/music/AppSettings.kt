package com.example.music

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

// All the options from the Setelan page, saved on the phone.
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val lyricPrefs = context.getSharedPreferences("lyrics", Context.MODE_PRIVATE)

    // 0 = cover, 1 = AMOLED black, 2 = dark gray, 3 = light gradient, 4 = black gradient, 5 = minimal flat
    var theme by mutableIntStateOf(prefs.getInt("theme", 5))
        private set

    // 0 = no blur and glass, 1 = normal, 1.5 = strongest
    var glass by mutableFloatStateOf(prefs.getFloat("glass", 1f))
        private set

    // 0 = small, 1 = medium, 2 = large
    var lyricSize by mutableIntStateOf(prefs.getInt("lyricSize", 1))
        private set

    var wordSync by mutableStateOf(prefs.getBoolean("wordSync", true))
        private set

    // 0 = title, 1 = artist, 2 = newest first
    var sort by mutableIntStateOf(prefs.getInt("sort", 0))
        private set

    var hidden by mutableStateOf(loadHidden())
        private set

    // Lyrics shift in milliseconds, per song.
    var offsets by mutableStateOf(loadOffsets())
        private set

    var lyricsFolder by mutableStateOf(lyricPrefs.getString("folder", null))
        private set

    // Recently played song ids, newest first.
    var recent by mutableStateOf(loadRecent())
        private set

    private fun loadRecent(): List<Long> =
        (prefs.getString("recent", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }

    fun pushRecent(id: Long) {
        recent = (listOf(id) + recent.filter { it != id }).take(12)
        prefs.edit().putString("recent", recent.joinToString(",")).apply()
    }

    private fun loadHidden(): Set<Long> =
        prefs.getStringSet("hidden", emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

    private fun loadOffsets(): Map<Long, Long> {
        val json = JSONObject(prefs.getString("offsets", "{}") ?: "{}")
        return json.keys().asSequence()
            .mapNotNull { key -> key.toLongOrNull()?.let { it to json.getLong(key) } }
            .toMap()
    }

    fun updateTheme(value: Int) {
        theme = value.coerceIn(0, 5)
        prefs.edit().putInt("theme", theme).apply()
    }

    fun updateGlass(value: Float) {
        glass = value.coerceIn(0f, 1.5f)
        prefs.edit().putFloat("glass", glass).apply()
    }

    fun updateLyricSize(value: Int) {
        lyricSize = value.coerceIn(0, 2)
        prefs.edit().putInt("lyricSize", lyricSize).apply()
    }

    fun updateWordSync(value: Boolean) {
        wordSync = value
        prefs.edit().putBoolean("wordSync", value).apply()
    }

    fun updateSort(value: Int) {
        sort = value.coerceIn(0, 2)
        prefs.edit().putInt("sort", sort).apply()
    }

    fun updateLyricsFolder(value: String) {
        lyricsFolder = value
        lyricPrefs.edit().putString("folder", value).apply()
    }

    private fun saveHidden(value: Set<Long>) {
        hidden = value
        prefs.edit().putStringSet("hidden", value.map { it.toString() }.toSet()).apply()
    }

    fun hide(id: Long) = saveHidden(hidden + id)

    fun show(id: Long) = saveHidden(hidden - id)

    private fun saveOffsets(value: Map<Long, Long>) {
        offsets = value
        val json = JSONObject()
        value.forEach { (id, ms) -> json.put(id.toString(), ms) }
        prefs.edit().putString("offsets", json.toString()).apply()
    }

    fun updateOffset(id: Long, ms: Long) {
        val clamped = ms.coerceIn(-30_000L, 30_000L)
        saveOffsets(if (clamped == 0L) offsets - id else offsets + (id to clamped))
    }

    // Appearance and lyrics display only. Songs, playlists and folders stay.
    fun reset() {
        updateTheme(5)
        updateGlass(1f)
        updateLyricSize(1)
        updateWordSync(true)
        updateSort(0)
    }

    fun toJson(): JSONObject {
        val shifts = JSONObject()
        offsets.forEach { (id, ms) -> shifts.put(id.toString(), ms) }
        return JSONObject()
            .put("theme", theme)
            .put("glass", glass.toDouble())
            .put("lyricSize", lyricSize)
            .put("wordSync", wordSync)
            .put("sort", sort)
            .put("hidden", JSONArray(hidden.toList()))
            .put("offsets", shifts)
    }

    fun load(json: JSONObject) {
        updateTheme(json.optInt("theme", 5))
        updateGlass(json.optDouble("glass", 1.0).toFloat())
        updateLyricSize(json.optInt("lyricSize", 1))
        updateWordSync(json.optBoolean("wordSync", true))
        updateSort(json.optInt("sort", 0))
        val ids = json.optJSONArray("hidden")
        saveHidden(
            if (ids == null) emptySet() else List(ids.length()) { ids.getLong(it) }.toSet()
        )
        val shifts = json.optJSONObject("offsets")
        saveOffsets(
            if (shifts == null) emptyMap() else shifts.keys().asSequence()
                .mapNotNull { key -> key.toLongOrNull()?.let { it to shifts.getLong(key) } }
                .toMap()
        )
    }
}
