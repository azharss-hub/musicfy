package com.example.music

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import org.json.JSONObject

// Listening time and play counts, saved on the phone.
class ListenStats(context: Context) {
    private val prefs = context.getSharedPreferences("stats", Context.MODE_PRIVATE)
    private var dirty = 0

    // Song id -> milliseconds listened
    var songMs by mutableStateOf(read("songMs"))
        private set

    // Song id -> number of plays
    var songPlays by mutableStateOf(read("songPlays"))
        private set

    // Date (yyyy-MM-dd) -> milliseconds listened
    var dayMs by mutableStateOf(read("dayMs"))
        private set

    val totalMs: Long get() = songMs.values.sum()
    val totalPlays: Long get() = songPlays.values.sum()

    private fun read(name: String): Map<String, Long> {
        val json = JSONObject(prefs.getString(name, "{}") ?: "{}")
        return json.keys().asSequence().associateWith { json.getLong(it) }
    }

    fun tick(id: Long, delta: Long) {
        val key = id.toString()
        val today = LocalDate.now().toString()
        songMs = songMs + (key to (songMs[key] ?: 0L) + delta)
        dayMs = dayMs + (today to (dayMs[today] ?: 0L) + delta)
        dirty++
        if (dirty >= 10) flush()
    }

    fun countPlay(id: Long) {
        val key = id.toString()
        songPlays = songPlays + (key to (songPlays[key] ?: 0L) + 1L)
        dirty++
        flush()
    }

    fun flush() {
        if (dirty == 0) return
        dirty = 0
        prefs.edit()
            .putString("songMs", JSONObject(songMs).toString())
            .putString("songPlays", JSONObject(songPlays).toString())
            .putString("dayMs", JSONObject(dayMs).toString())
            .apply()
    }

    fun reset() {
        songMs = emptyMap()
        songPlays = emptyMap()
        dayMs = emptyMap()
        dirty = 1
        flush()
    }
}
