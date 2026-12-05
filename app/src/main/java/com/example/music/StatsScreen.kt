package com.example.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel
import java.time.LocalDate

private fun duration(ms: Long): String {
    val minutes = ms / 60_000
    return when {
        minutes >= 60 -> "${minutes / 60} j ${minutes % 60} m"
        minutes >= 1 -> "$minutes m"
        else -> "${ms / 1000} d"
    }
}

@Composable
fun StatsScreen(viewModel: PlayerViewModel, background: Brush, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val stats = viewModel.stats
    var confirm by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val weekMs = week.map { stats.dayMs[it.toString()] ?: 0L }
    val peak = (weekMs.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val topSongs = stats.songMs.entries
        .sortedByDescending { it.value }
        .mapNotNull { e -> viewModel.songById(e.key.toLongOrNull())?.let { it to e.value } }
        .take(5)
    val topArtists = stats.songMs.entries
        .mapNotNull { e -> viewModel.songById(e.key.toLongOrNull())?.let { it.artist to e.value } }
        .groupBy({ it.first }, { it.second })
        .map { it.key to it.value.sum() }
        .sortedByDescending { it.second }
        .take(5)

    Box(Modifier.fillMaxSize().background(background)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.ArrowBackIosNew, "Kembali", tint = Color.White)
                }
                Text("Statistik", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                item {
                    Column(
                        Modifier.fillMaxWidth().liquidGlass(RoundedCornerShape(24.dp)).padding(20.dp)
                    ) {
                        Text("Total mendengarkan", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                        Text(
                            duration(stats.totalMs),
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${stats.totalPlays} kali putar  •  hari ini ${duration(stats.dayMs[today.toString()] ?: 0L)}",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )
                    }
                }
                item {
                    Column(
                        Modifier.padding(top = 16.dp).fillMaxWidth()
                            .liquidGlass(RoundedCornerShape(24.dp)).padding(20.dp)
                    ) {
                        Text("7 hari terakhir", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            Modifier.fillMaxWidth().padding(top = 16.dp).height(110.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            week.forEachIndexed { i, day ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height((80f * weekMs[i] / peak).coerceAtLeast(4f).dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = if (weekMs[i] > 0) 0.85f else 0.2f))
                                    )
                                    Text(
                                        day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                item { Section("Lagu teratas") }
                if (topSongs.isEmpty()) item { Empty() }
                topSongs.forEachIndexed { i, (song, ms) ->
                    item {
                        Entry(i + 1, song.title, song.artist, duration(ms))
                    }
                }
                item { Section("Artis teratas") }
                if (topArtists.isEmpty()) item { Empty() }
                topArtists.forEachIndexed { i, (artist, ms) ->
                    item { Entry(i + 1, artist, "", duration(ms)) }
                }
                item {
                    TextButton(onClick = { confirm = true }, modifier = Modifier.padding(top = 24.dp)) {
                        Text("Reset statistik", color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
        if (confirm) {
            AlertDialog(
                onDismissRequest = { confirm = false },
                title = { Text("Reset statistik?") },
                text = { Text("Semua waktu dengar dan jumlah putar dihapus.") },
                confirmButton = {
                    TextButton(onClick = {
                        stats.reset()
                        confirm = false
                    }) { Text("Reset") }
                },
                dismissButton = { TextButton(onClick = { confirm = false }) { Text("Batal") } }
            )
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun Empty() {
    Text("Belum ada data. Putar lagu dulu.", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
}

@Composable
private fun Entry(rank: Int, title: String, subtitle: String, time: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$rank",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.size(32.dp)
        )
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(time, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
    }
}
