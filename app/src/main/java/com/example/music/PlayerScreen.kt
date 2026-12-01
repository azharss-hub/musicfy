package com.example.music.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel

@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    cover: Bitmap?,
    background: Brush,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val item = viewModel.current ?: return
    val coverScale by animateFloatAsState(
        if (viewModel.isPlaying) 1f else 0.82f,
        spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "cover"
    )
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val max = viewModel.duration.toFloat().coerceAtLeast(1f)
    val shown = dragging ?: viewModel.position.toFloat().coerceIn(0f, max)
    val faded = Color.White.copy(alpha = 0.6f)

    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        GlassBackground(cover, background)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextButton(onClick = onClose) { Text("⌄", color = Color.White, fontSize = 28.sp) }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (showLyrics) {
                    LyricsView(viewModel, Modifier.fillMaxSize())
                } else {
                    Artwork(cover, Modifier.aspectRatio(1f).scale(coverScale), corner = 24.dp)
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Text(
                    item.mediaMetadata.title?.toString() ?: "",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    item.mediaMetadata.artist?.toString() ?: "",
                    color = faded,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Slider(
                value = shown,
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { viewModel.seekTo(it.toLong()) }
                    dragging = null
                },
                valueRange = 0f..max,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(shown.toLong()), color = faded, fontSize = 12.sp)
                Text(formatTime(viewModel.duration), color = faded, fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .liquidGlass(RoundedCornerShape(36.dp))
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = viewModel::toggleShuffle) {
                    Text(
                        "⇄",
                        color = if (viewModel.shuffle) Color.White else Color.White.copy(alpha = 0.35f),
                        fontSize = 26.sp
                    )
                }
                TextButton(onClick = viewModel::previous) {
                    Text("⏮", color = Color.White, fontSize = 28.sp)
                }
                TextButton(onClick = viewModel::togglePlay) {
                    Text(if (viewModel.isPlaying) "⏸" else "▶", color = Color.White, fontSize = 36.sp)
                }
                TextButton(onClick = viewModel::next) {
                    Text("⏭", color = Color.White, fontSize = 28.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(
                onClick = { showLyrics = !showLyrics },
                modifier = Modifier.liquidGlass(RoundedCornerShape(24.dp))
            ) {
                Text(if (showLyrics) "Tampilkan cover" else "Lirik", color = Color.White)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun formatTime(millis: Long): String {
    val seconds = millis / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
