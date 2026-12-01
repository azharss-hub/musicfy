package com.example.music
 
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
 
data class Playlist(
    val id: Long,
    val name: String,
    val songIds: List<Long>,
    val image: String? = null
)
 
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
                songIds = List(ids.length()) { ids.getLong(it) },
                image = item.optString("image").ifEmpty { null }
            )
        }
    }
 
    fun savePlaylists(playlists: List<Playlist>) {
        val array = JSONArray()
        playlists.forEach {
            val item = JSONObject()
                .put("id", it.id)
                .put("name", it.name)
                .put("songs", JSONArray(it.songIds))
            if (it.image != null) item.put("image", it.image)
            array.put(item)
        }
        prefs.edit().putString("playlists", array.toString()).apply()
    }
 
    fun loadFolders(): Set<String> =
        prefs.getStringSet("folders", emptySet()).orEmpty().toSet()
 
    fun saveFolders(folders: Set<String>) {
        prefs.edit().putStringSet("folders", folders).apply()
    }
 
    fun loadFlag(name: String, default: Boolean) = prefs.getBoolean(name, default)
 
    fun saveFlag(name: String, value: Boolean) {
        prefs.edit().putBoolean(name, value).apply()
    }
}
 
