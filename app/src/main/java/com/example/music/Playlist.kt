package com.example.music

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Playlist(val id: Long, val name: String, val songIds: List<Long>)

class PlaylistStore(context: Context) {
    private val prefs = context.getSharedPreferences("library", Context.MODE_PRIVATE)

    fun loadFavorites(): Set<Long> =
        prefs.getStringSet("favorites", emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()

    fun saveFavorites(ids: Set<Long>) {
        prefs.edit().putStringSet("favorites", ids.map { it.toString() }.toSet()).apply()
    }

    fun loadPlaylists(): List<Playlist> {
        val array = JSONArray(prefs.getString("playlists", "[]"))
        return List(array.length()) { i ->
            val item = array.getJSONObject(i)
            val ids = item.getJSONArray("songs")
            Playlist(
                id = item.getLong("id"),
                name = item.getString("name"),
                songIds = List(ids.length()) { ids.getLong(it) }
            )
        }
    }

    fun savePlaylists(playlists: List<Playlist>) {
        val array = JSONArray()
        playlists.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("songs", JSONArray(it.songIds))
            )
        }
        prefs.edit().putString("playlists", array.toString()).apply()
    }
}
