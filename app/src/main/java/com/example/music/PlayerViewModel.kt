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
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
 
data class QueueEntry(val index: Int, val item: MediaItem)
 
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
    var queue by mutableStateOf<List<QueueEntry>>(emptyList())
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var shuffle by mutableStateOf(false)
        private set
    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF)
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
                    override fun onEvents(player: Player, events: Player.Events) {
                        update(player)
                        if (events.containsAny(
                                Player.EVENT_TIMELINE_CHANGED,
                                Player.EVENT_MEDIA_ITEM_TRANSITION,
                                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED
                            )
                        ) {
                            queue = playOrder(player)
                        }
                    }
                })
                update(player)
                queue = playOrder(player)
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
        repeatMode = player.repeatMode
        updateTime(player)
    }
 
    private fun updateTime(player: Player) {
        position = player.currentPosition.coerceAtLeast(0L)
        duration = player.duration.coerceAtLeast(0L)
    }
 
    // The current song first, then what plays after it (follows shuffle order).
    private fun playOrder(player: Player): List<QueueEntry> {
        val timeline = player.currentTimeline
        if (timeline.isEmpty) return emptyList()
        val result = mutableListOf<QueueEntry>()
        var index = player.currentMediaItemIndex
        while (index != C.INDEX_UNSET && result.size < player.mediaItemCount) {
            result += QueueEntry(index, player.getMediaItemAt(index))
            index = timeline.getNextWindowIndex(
                index, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled
            )
        }
        return result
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
 
    private fun toMediaItem(song: Song) = MediaItem.Builder()
        .setMediaId(song.id.toString())
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(song.uri).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(song.title)
                .setArtist(song.artist)
                .setAlbumTitle(song.album)
                .build()
        )
        .build()
 
    fun play(list: List<Song>, index: Int) {
        val player = controller ?: return
        player.setMediaItems(list.map { toMediaItem(it) }, index, 0L)
        player.prepare()
        player.play()
    }
 
    fun playInOrder(list: List<Song>) {
        val player = controller ?: return
        if (list.isEmpty()) return
        player.shuffleModeEnabled = false
        play(list, 0)
    }
 
    fun playShuffled(list: List<Song>) {
        val player = controller ?: return
        if (list.isEmpty()) return
        player.shuffleModeEnabled = true
        play(list, list.indices.random())
    }
 
    fun playNext(song: Song) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) {
            play(listOf(song), 0)
        } else {
            player.addMediaItem(player.currentMediaItemIndex + 1, toMediaItem(song))
        }
    }
 
    fun addToQueue(song: Song) {
        val player = controller ?: return
        if (player.mediaItemCount == 0) {
            play(listOf(song), 0)
        } else {
            player.addMediaItem(toMediaItem(song))
        }
    }
 
    fun jumpTo(index: Int) {
        val player = controller ?: return
        player.seekTo(index, 0L)
        player.play()
    }
 
    fun removeFromQueue(index: Int) {
        controller?.removeMediaItem(index)
    }
 
    fun togglePlay() {
        val player = controller ?: return
        if (player.isPlaying) player.pause() else player.play()
    }
 
    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }
 
    fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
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
 
