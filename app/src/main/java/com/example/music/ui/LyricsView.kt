package com.example.music.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.LyricLine
import com.example.music.Lyrics
import com.example.music.PlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LyricsView(viewModel: PlayerViewModel, modifier: Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("lyrics", Context.MODE_PRIVATE) }
    var folder by remember { mutableStateOf(prefs.getString("folder", null)) }
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            prefs.edit().putString("folder", uri.toString()).apply()
            folder = uri.toString()
        }
    }
    val id = viewModel.current?.mediaId?.toLongOrNull()
    val song = viewModel.songs.find { it.id == id }
    val lines by produceState<List<LyricLine>?>(null, song, folder) {
        value = null
        val tree = folder
        value = withContext(Dispatchers.IO) {
            if (song == null || tree == null) {
                emptyList()
            } else {
                runCatching { Lyrics.load(context, Uri.parse(tree), song) }
                    .getOrDefault(emptyList())
            }
        }
    }

    var now by remember { mutableLongStateOf(viewModel.position) }
    LaunchedEffect(viewModel.position, viewModel.isPlaying) {
        val base = viewModel.position
        now = base
        if (viewModel.isPlaying) {
            val start = withFrameMillis { it }
            while (true) {
                withFrameMillis { now = base + (it - start) }
            }
        }
    }

    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val list = lines
        if (list == null) {
            Text("Memuat lirik…", color = Color.White)
        } else if (list.isEmpty()) {
            Text(
                if (folder == null) "Pilih folder berisi file .lrc" else "Lirik tidak ditemukan",
                color = Color.White,
                textAlign = TextAlign.Center
            )
        } else {
            val state = rememberLazyListState()
            val active by remember(list) {
                derivedStateOf { list.indexOfLast { it.time <= now } }
            }
            LaunchedEffect(list, active) {
                state.animateScrollToItem(active.coerceAtLeast(0))
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                state = state,
                contentPadding = PaddingValues(top = 80.dp, bottom = 240.dp)
            ) {
                itemsIndexed(list) { index, line ->
                    val color by animateColorAsState(
                        Color.White.copy(alpha = if (index == active) 1f else 0.35f),
                        label = "lyric"
                    )
                    val text = buildAnnotatedString {
                        if (index == active && line.words.isNotEmpty()) {
                            line.words.forEach { word ->
                                val alpha = if (now >= word.time) 1f else 0.35f
                                withStyle(SpanStyle(color = Color.White.copy(alpha = alpha))) {
                                    append(word.text)
                                }
                            }
                        } else {
                            append(line.text.ifEmpty { "♪" })
                        }
                    }
                    Text(
                        text,
                        color = color,
                        fontSize = 26.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.seekTo(line.time.coerceAtLeast(0L)) }
                            .padding(vertical = 10.dp)
                    )
                }
            }
        }
        TextButton(onClick = { picker.launch(null) }) {
            Text(
                if (folder == null) "Pilih folder lirik" else "Ganti folder lirik",
                color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}
