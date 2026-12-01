package com.example.music.ui
 
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel
import com.example.music.Playlist
import com.example.music.Song
 
@Composable
fun SongList(
    viewModel: PlayerViewModel,
    songs: List<Song>,
    emptyText: String,
    onMore: (Song) -> Unit
) {
    if (songs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyText, color = Color.White)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(Icons.Rounded.PlayArrow, "Putar", Modifier.weight(1f)) {
                    viewModel.playInOrder(songs)
                }
                GlassButton(Icons.Rounded.Shuffle, "Acak", Modifier.weight(1f)) {
                    viewModel.playShuffled(songs)
                }
            }
        }
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.play(songs, index) }
                    .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(rememberArtwork(song.uri, 160), Modifier.size(52.dp))
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    SongText(song.title, song.artist)
                }
                IconButton(onClick = { onMore(song) }) {
                    Icon(Icons.Rounded.MoreHoriz, "Menu", tint = Color.White)
                }
            }
        }
    }
}
 
@Composable
fun GlassButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier.liquidGlass(RoundedCornerShape(24.dp))) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontSize = 15.sp)
    }
}
 
@Composable
fun SongText(title: String, artist: String) {
    Text(title, color = Color.White, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(
        artist,
        color = Color.White.copy(alpha = 0.6f),
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
 
@Composable
fun SongMenu(
    viewModel: PlayerViewModel,
    song: Song,
    playlist: Playlist?,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    fun done(action: () -> Unit) {
        action()
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextButton(onClick = { done { viewModel.playNext(song) } }) {
                    Text("Putar berikutnya")
                }
                TextButton(onClick = { done { viewModel.addToQueue(song) } }) {
                    Text("Tambah ke antrean")
                }
                TextButton(onClick = { done { viewModel.toggleFavorite(song.id) } }) {
                    Text(if (song.id in viewModel.favorites) "Hapus dari favorit" else "Tambah ke favorit")
                }
                if (playlist != null) {
                    TextButton(onClick = {
                        done { viewModel.removeFromPlaylist(playlist.id, song.id) }
                    }) { Text("Hapus dari ${playlist.name}") }
                }
                HorizontalDivider()
                Text("Tambah ke playlist", modifier = Modifier.padding(vertical = 8.dp))
                viewModel.playlists.forEach { target ->
                    TextButton(onClick = {
                        done { viewModel.addToPlaylist(target.id, song.id) }
                    }) { Text(target.name) }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama playlist baru") },
                    singleLine = true
                )
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { done { viewModel.createPlaylist(name, song.id) } }
                ) { Text("Buat dan tambahkan") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
 
