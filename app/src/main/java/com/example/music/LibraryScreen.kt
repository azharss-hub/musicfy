package com.example.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel

@Composable
fun LibraryScreen(viewModel: PlayerViewModel, granted: Boolean, onAskPermission: () -> Unit) {
    val background = Brush.verticalGradient(listOf(Color(0xFF3B1C5A), Color(0xFF0B0B12)))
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
                    itemsIndexed(viewModel.songs) { index, song ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.play(index) }
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            SongText(song.title, song.artist)
                        }
                    }
                }
            }
        }
        viewModel.current?.let { item ->
            Row(
                Modifier
                    .padding(12.dp)
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    SongText(
                        item.mediaMetadata.title?.toString() ?: "",
                        item.mediaMetadata.artist?.toString() ?: ""
                    )
                }
                TextButton(onClick = viewModel::previous) { Text("⏮", fontSize = 20.sp) }
                TextButton(onClick = viewModel::togglePlay) {
                    Text(if (viewModel.isPlaying) "⏸" else "▶", fontSize = 22.sp)
                }
                TextButton(onClick = viewModel::next) { Text("⏭", fontSize = 20.sp) }
            }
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
