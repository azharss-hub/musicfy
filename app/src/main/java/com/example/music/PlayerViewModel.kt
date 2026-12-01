package com.example.music
 
import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.music.ui.moved
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
 
data class QueueEntry(val index: Int, val item: MediaItem)
 
class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val store = PlaylistStore(app)
 
    private val playback = PlaybackStore(app)
 
    private var allSongs by mutableStateOf<List<Song>>(emptyList())
    var selectedFolders by mutableStateOf(store.loadFolders())
        private set
    val songs by derivedStateOf {
        if (selectedFolders.isEmpty()) allSongs
        else allSongs.filter { it.folder in selectedFolders }
    }
    // Every folder that has music, with its number of songs.
    val folders by derivedStateOf {
        val counts = allSongs.groupingBy { it.folder }.eachCount()
        (counts.keys + selectedFolders).sorted().map { it to (counts[it] ?: 0) }
    }
    var lockLyrics by mutableStateOf(store.loadFlag("lockLyrics", true))
        private set
    var keepScreenOn by mutableStateOf(store.loadFlag("keepScreenOn", false))
        private set
    var sleep by mutableLongStateOf(0L)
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
                sleep = playback.sleep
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
            allSongs = withContext(Dispatchers.IO) {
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
        playlists.find { it.id == playlistId }?.image?.let { File(it).delete() }
        savePlaylists(playlists.filter { it.id != playlistId })
    }
 
    fun setPlaylistImage(playlistId: Long, uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                savePlaylistImage(getApplication<Application>(), playlistId, uri)
            } ?: return@launch
            playlists.find { it.id == playlistId }?.image?.let { File(it).delete() }
            savePlaylists(playlists.map {
                if (it.id == playlistId) it.copy(image = path) else it
            })
        }
    }
 
    fun reorderPlaylist(playlistId: Long, from: Int, to: Int) {
        val playlist = playlists.find { it.id == playlistId } ?: return
        val visible = songsIn(playlist).map { it.id }
        val hidden = playlist.songIds.filter { it !in visible }
        val updated = visible.moved(from, to) + hidden
        savePlaylists(playlists.map {
            if (it.id == playlistId) it.copy(songIds = updated) else it
        })
    }
 
    fun toggleFolder(folder: String) {
        selectedFolders =
            if (folder in selectedFolders) selectedFolders - folder else selectedFolders + folder
        store.saveFolders(selectedFolders)
    }
 
    fun updateLockLyrics(value: Boolean) {
        lockLyrics = value
        store.saveFlag("lockLyrics", value)
    }
 
    fun updateKeepScreenOn(value: Boolean) {
        keepScreenOn = value
        store.saveFlag("keepScreenOn", value)
    }
 
    fun startSleep(minutes: Int) {
        controller?.sendCustomCommand(
            SessionCommand(SLEEP_COMMAND, Bundle.EMPTY),
            Bundle().apply { putInt("minutes", minutes) }
        )
    }
 
    fun moveInQueue(from: Int, to: Int) {
        controller?.moveMediaItem(from, to)
    }
 
    private fun savePlaylists(updated: List<Playlist>) {
        playlists = updated
        store.savePlaylists(updated)
    }
 
    private fun toMediaItem(song: Song) = buildMediaItem(
        song.id.toString(), song.uri, song.title, song.artist, song.album
    )
 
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
 
