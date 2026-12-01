package com.example.music.ui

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel

@Composable
fun LibraryScreen(viewModel: PlayerViewModel, granted: Boolean, onAskPermission: () -> Unit) {
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    val cover = rememberArtwork(viewModel.current?.let { songUri(it.mediaId) }, 800)
    val background = rememberCoverBrush(cover)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(background).systemBarsPadding()) {
            Text(
                "Library",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(20.dp)
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    !granted -> Button(onClick = onAskPermission) { Text("Izinkan akses musik") }
                    viewModel.songs.isEmpty() -> Text("Belum ada lagu", color = Color.White)
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(viewModel.songs, key = { _, song -> song.id }) { index, song ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.play(index) }
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Artwork(rememberArtwork(song.uri, 160), Modifier.size(52.dp))
                                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                    SongText(song.title, song.artist)
                                }
                            }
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
            PlayerScreen(viewModel, cover, background, onClose = { showPlayer = false })
        }
    }
}

@Composable
private fun SongText(title: String, artist: String) {
    Text(title, color = Color.White, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(
        artist,
        color = Color.White.copy(alpha = 0.6f),
        fontSize = 13.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
