package com.example.music.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
            TextButton(
                onClick = { viewModel.playShuffled(songs) },
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text("⇄  Putar acak", color = Color.White, fontSize = 16.sp)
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
                TextButton(onClick = { onMore(song) }) {
                    Text("⋯", color = Color.White, fontSize = 22.sp)
                }
            }
        }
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextButton(onClick = {
                    viewModel.toggleFavorite(song.id)
                    onDismiss()
                }) {
                    Text(if (song.id in viewModel.favorites) "♥ Hapus dari favorit" else "♡ Tambah ke favorit")
                }
                if (playlist != null) {
                    TextButton(onClick = {
                        viewModel.removeFromPlaylist(playlist.id, song.id)
                        onDismiss()
                    }) { Text("Hapus dari ${playlist.name}") }
                }
                HorizontalDivider()
                Text("Tambah ke playlist", modifier = Modifier.padding(vertical = 8.dp))
                viewModel.playlists.forEach { target ->
                    TextButton(onClick = {
                        viewModel.addToPlaylist(target.id, song.id)
                        onDismiss()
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
                    onClick = {
                        viewModel.createPlaylist(name, song.id)
                        onDismiss()
                    }
                ) { Text("Buat dan tambahkan") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}
