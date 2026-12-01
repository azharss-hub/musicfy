package com.example.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel
import com.example.music.Song

@Composable
fun LibraryScreen(viewModel: PlayerViewModel, granted: Boolean, onAskPermission: () -> Unit) {
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val open = viewModel.playlists.find { it.id == openId }
    val cover = rememberArtwork(viewModel.current?.let { songUri(it.mediaId) }, 800)
    val background = rememberCoverBrush(cover)

    BackHandler(enabled = tab == 2 && open != null) { openId = null }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(background).systemBarsPadding()) {
            Text(
                "Library",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(20.dp)
            )
            Row(Modifier.padding(horizontal = 12.dp)) {
                listOf("Lagu", "Favorit", "Playlist").forEachIndexed { index, label ->
                    TextButton(
                        onClick = { tab = index },
                        modifier = Modifier.padding(end = 6.dp).background(
                            Color.White.copy(alpha = if (tab == index) 0.18f else 0f),
                            RoundedCornerShape(20.dp)
                        )
                    ) { Text(label, color = Color.White) }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    !granted -> Button(onClick = onAskPermission) { Text("Izinkan akses musik") }
                    tab == 0 -> SongList(viewModel, viewModel.songs, "Belum ada lagu") { menuSong = it }
                    tab == 1 -> SongList(viewModel, viewModel.favoriteSongs(), "Belum ada favorit") {
                        menuSong = it
                    }
                    open == null -> PlaylistList(viewModel) { openId = it }
                    else -> Column(Modifier.fillMaxSize()) {
                        var confirmDelete by remember { mutableStateOf(false) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { openId = null }) {
                                Text("‹", color = Color.White, fontSize = 28.sp)
                            }
                            Text(open.name, color = Color.White, fontSize = 22.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { confirmDelete = true }) {
                                Text("Hapus", color = Color.White)
                            }
                        }
                        SongList(viewModel, viewModel.songsIn(open), "Playlist masih kosong") {
                            menuSong = it
                        }
                        if (confirmDelete) {
                            AlertDialog(
                                onDismissRequest = { confirmDelete = false },
                                title = { Text("Hapus ${open.name}?") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        viewModel.deletePlaylist(open.id)
                                        openId = null
                                    }) { Text("Hapus") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
                                }
                            )
                        }
                    }
                }
            }
            viewModel.current?.let { item ->
                val glass = RoundedCornerShape(24.dp)
                Row(
                    Modifier
                        .padding(12.dp)
                        .fillMaxWidth()
                        .background(Color.White.copy(alpha = 0.12f), glass)
                        .border(1.dp, Color.White.copy(alpha = 0.25f), glass)
                        .clickable { showPlayer = true }
                        .padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Artwork(cover, Modifier.size(44.dp), corner = 12.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        SongText(
                            item.mediaMetadata.title?.toString() ?: "",
                            item.mediaMetadata.artist?.toString() ?: ""
                        )
                    }
                    TextButton(onClick = viewModel::togglePlay) {
                        Text(if (viewModel.isPlaying) "⏸" else "▶", color = Color.White, fontSize = 22.sp)
                    }
                    TextButton(onClick = viewModel::next) {
                        Text("⏭", color = Color.White, fontSize = 20.sp)
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showPlayer && viewModel.current != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            Box(Modifier.fillMaxSize()) {
                PlayerScreen(viewModel, cover, background, onClose = { showPlayer = false })
                viewModel.current?.mediaId?.toLongOrNull()?.let { id ->
                    Row(Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(end = 12.dp)) {
                        TextButton(onClick = { viewModel.toggleFavorite(id) }) {
                            Text(
                                if (id in viewModel.favorites) "♥" else "♡",
                                color = Color.White,
                                fontSize = 26.sp
                            )
                        }
                        TextButton(onClick = { menuSong = viewModel.songs.find { it.id == id } }) {
                            Text("＋", color = Color.White, fontSize = 26.sp)
                        }
                    }
                }
            }
        }
        menuSong?.let { song ->
            SongMenu(
                viewModel,
                song,
                playlist = if (tab == 2 && !showPlayer) open else null,
                onDismiss = { menuSong = null }
            )
        }
    }
}

@Composable
private fun PlaylistList(viewModel: PlayerViewModel, onOpen: (Long) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            TextButton(
                onClick = { creating = true },
                modifier = Modifier.padding(horizontal = 12.dp)
            ) { Text("＋  Playlist baru", color = Color.White, fontSize = 16.sp) }
        }
        items(viewModel.playlists, key = { it.id }) { playlist ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(playlist.id) }
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                SongText(playlist.name, "${playlist.songIds.size} lagu")
            }
        }
    }
    if (creating) {
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Playlist baru") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.createPlaylist(name)
                        name = ""
                        creating = false
                    }
                ) { Text("Buat") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Batal") } }
        )
    }
}
