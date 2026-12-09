package com.example.music.ui

import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
            Column(Modifier.fillMaxWidth().clickable { viewModel.play(songs, index) }) {
                Row(
                    Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Artwork(rememberArtwork(song.uri, 160), Modifier.size(48.dp), corner = 8.dp)
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        SongText(song.title, song.artist)
                    }
                    IconButton(onClick = { onMore(song) }) {
                        Icon(Icons.Rounded.MoreHoriz, "Menu", tint = Color.White)
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(start = 82.dp, end = 20.dp),
                    color = Color.White.copy(alpha = 0.08f)
                )
            }
        }
    }
}
 
@Composable
fun GlassButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier.height(46.dp).liquidGlass(RoundedCornerShape(14.dp))
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontSize = 15.sp)
    }
}
 
@Composable
fun SongText(title: String, artist: String) {
    Text(
        title,
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    Text(
        artist,
        color = Color.White.copy(alpha = 0.55f),
        fontSize = 14.sp,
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
    val shape = RoundedCornerShape(32.dp)
    val none = remember { MutableInteractionSource() }
    fun done(action: () -> Unit) {
        action()
        onDismiss()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = none, indication = null, onClick = onDismiss)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                Modifier
                    .padding(12.dp)
                    .fillMaxWidth()
                    .heightIn(max = 600.dp)
                    .background(Color(0xF01A1A22), shape)
                    .liquidGlass(shape)
                    .clickable(interactionSource = none, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp)
            ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    SongText(song.title, song.artist)
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                MenuRow(Icons.Rounded.SkipNext, "Putar berikutnya") {
                    done { viewModel.playNext(song) }
                }
                MenuRow(Icons.AutoMirrored.Rounded.QueueMusic, "Tambah ke antrean") {
                    done { viewModel.addToQueue(song) }
                }
                val favorite = song.id in viewModel.favorites
                MenuRow(
                    if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (favorite) "Hapus dari favorit" else "Tambah ke favorit"
                ) { done { viewModel.toggleFavorite(song.id) } }
                MenuRow(Icons.Rounded.VisibilityOff, "Sembunyikan lagu") {
                    done { viewModel.hideSong(song.id) }
                }
                if (playlist != null) {
                    MenuRow(Icons.Rounded.Delete, "Hapus dari ${playlist.name}") {
                        done { viewModel.removeFromPlaylist(playlist.id, song.id) }
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                Text(
                    "Tambah ke playlist",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
                viewModel.playlists.forEach { target ->
                    MenuRow(Icons.AutoMirrored.Rounded.QueueMusic, target.name) {
                        done { viewModel.addToPlaylist(target.id, song.id) }
                    }
                }
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nama playlist baru") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .liquidGlass(RoundedCornerShape(20.dp))
                )
                if (name.isNotBlank()) {
                    GlassButton(
                        Icons.Rounded.Add,
                        "Buat dan tambahkan",
                        Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    ) { done { viewModel.createPlaylist(name, song.id) } }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(text, color = Color.White, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
 
