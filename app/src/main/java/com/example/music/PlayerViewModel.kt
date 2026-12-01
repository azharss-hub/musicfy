package com.example.music

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val store = PlaylistStore(app)

    var songs by mutableStateOf<List<Song>>(emptyList())
        private set
    var favorites by mutableStateOf(store.loadFavorites())
        private set
    var playlists by mutableStateOf(store.loadPlaylists())
        private set
    var current by mutableStateOf<MediaItem?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var position by mutableLongStateOf(0L)
        private set
    var duration by mutableLongStateOf(0L)
        private set

    private var controller: MediaController? = null
    private val future = MediaController.Builder(
        app, SessionToken(app, ComponentName(app, PlaybackService::class.java))
    ).buildAsync()

    init {
        future.addListener({
            if (!future.isCancelled) {
                val player = future.get()
                controller = player
                player.addListener(object : Player.Listener {
                    override fun onEvents(player: Player, events: Player.Events) = update(player)
                })
                update(player)
            }
        }, ContextCompat.getMainExecutor(app))

        viewModelScope.launch {
            while (true) {
                controller?.let { updateTime(it) }
                delay(200)
            }
        }
    }

    private fun update(player: Player) {
        current = player.currentMediaItem
        isPlaying = player.isPlaying
        shuffle = player.shuffleModeEnabled
        updateTime(player)
    }

    private fun updateTime(player: Player) {
        position = player.currentPosition.coerceAtLeast(0L)
        duration = player.duration.coerceAtLeast(0L)
    }

    fun loadSongs() {
        viewModelScope.launch {
            songs = withContext(Dispatchers.IO) {
                MusicLibrary.load(getApplication<Application>())
            }
        }
    }

    fun favoriteSongs() = songs.filter { it.id in favorites }

    fun songsIn(playlist: Playlist): List<Song> {
        val byId = songs.associateBy { it.id }
        return playlist.songIds.mapNotNull { byId[it] }
    }

    fun toggleFavorite(id: Long) {
        favorites = if (id in favorites) favorites - id else favorites + id
        store.saveFavorites(favorites)
    }

    fun createPlaylist(name: String, firstSong: Long? = null) {
        val playlist = Playlist(System.currentTimeMillis(), name.trim(), listOfNotNull(firstSong))
        savePlaylists(playlists + playlist)
    }

    fun addToPlaylist(playlistId: Long, songId: Long) {
        savePlaylists(playlists.map {
            if (it.id == playlistId && songId !in it.songIds) {
                it.copy(songIds = it.songIds + songId)
            } else it
        })
    }

    fun removeFromPlaylist(playlistId: Long, songId: Long) {
        savePlaylists(playlists.map {
            if (it.id == playlistId) it.copy(songIds = it.songIds - songId) else it
        })
    }

    fun deletePlaylist(playlistId: Long) {
        savePlaylists(playlists.filter { it.id != playlistId })
    }

    private fun savePlaylists(updated: List<Playlist>) {
        playlists = updated
        store.savePlaylists(updated)
    }

    fun play(queue: List<Song>, index: Int) {
        val player = controller ?: return
        val items = queue.map { song ->
            MediaItem.Builder()
                .setMediaId(song.id.toString())
                .setRequestMetadata(
                    MediaItem.RequestMetadata.Builder().setMediaUri(song.uri).build()
                )
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist).build()
                )
                .build()
        }
        player.setMediaItems(items, index, 0L)
        player.prepare()
        player.play()
    }

    fun playShuffled(queue: List<Song>) {
        val player = controller ?: return
        if (queue.isEmpty()) return
        player.shuffleModeEnabled = true
        play(queue, queue.indices.random())
    }

    fun togglePlay() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun seekTo(target: Long) {
        controller?.seekTo(target)
        position = target
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    override fun onCleared() {
        MediaController.releaseFuture(future)
    }
}
