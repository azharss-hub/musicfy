package com.example.music.ui

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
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
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
 
    // Moves smoothly between the player's position updates.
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
            val dragged by state.interactionSource.collectIsDraggedAsState()
            var browsing by remember { mutableStateOf(false) }
            val active by remember(list) {
                derivedStateOf { list.indexOfLast { it.time <= now } }
            }
            LaunchedEffect(dragged) {
                if (dragged) {
                    browsing = true
                } else {
                    delay(3000)
                    browsing = false
                }
            }
            LaunchedEffect(list, active, browsing) {
                if (!browsing) state.animateScrollToItem(active.coerceAtLeast(0))
            }
                       LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black),
                                startY = 0f,
                                endY = 56.dp.toPx()
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    },
                state = state,
                contentPadding = PaddingValues(top = 100.dp, bottom = 240.dp)
            ) {
                itemsIndexed(list) { index, line ->
                    val isActive = index == active
                    val radius by animateDpAsState(
                        if (isActive || browsing) 0.dp else minOf(abs(index - active), 4).dp,
                        label = "blur"
                    )
                    val zoom by animateFloatAsState(if (isActive) 1f else 0.92f, label = "zoom")
                    val alpha by animateFloatAsState(if (isActive) 1f else 0.4f, label = "alpha")
                    val text = if (isActive && line.words.isNotEmpty()) {
                        filledText(line, list.getOrNull(index + 1)?.time ?: Long.MAX_VALUE, now)
                    } else {
                        AnnotatedString(line.text.ifEmpty { "♪" })
                    }
                    Text(
                        text,
                        color = Color.White.copy(alpha = alpha),
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .blur(radius, BlurredEdgeTreatment.Unbounded)
                            .clickable { viewModel.seekTo(line.time.coerceAtLeast(0L)) }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        }
         if (folder == null) {
            TextButton(onClick = { picker.launch(null) }) {
                Text("Pilih folder lirik", color = Color.White.copy(alpha = 0.7f))
            }
        }
    }
}
 
// Lights up each word from left to right while it is being sung.
private fun filledText(line: LyricLine, nextLine: Long, now: Long) = buildAnnotatedString {
    line.words.forEachIndexed { i, word ->
        val end = line.words.getOrNull(i + 1)?.time ?: minOf(nextLine, word.time + 900)
        val length = (end - word.time).coerceAtLeast(1L)
        val progress = ((now - word.time).toFloat() / length).coerceIn(0f, 1f)
        val filled = progress * word.text.length
        word.text.forEachIndexed { c, char ->
            val alpha = 0.35f + 0.65f * (filled - c).coerceIn(0f, 1f)
            withStyle(SpanStyle(color = Color.White.copy(alpha = alpha))) { append(char) }
        }
    }
}
 
