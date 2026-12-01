package com.example.music.ui
 
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.example.music.PlayerViewModel
import com.example.music.Song
 
private const val COVER = 0
private const val LYRICS = 1
private const val QUEUE = 2
 
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    cover: Bitmap?,
    background: Brush,
    onMore: (Song) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val item = viewModel.current ?: return
    val id = item.mediaId.toLongOrNull()
    val coverScale by animateFloatAsState(
        if (viewModel.isPlaying) 1f else 0.82f,
        spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "cover"
    )
    var mode by rememberSaveable { mutableStateOf(COVER) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val max = viewModel.duration.toFloat().coerceAtLeast(1f)
    val shown = dragging ?: viewModel.position.toFloat().coerceIn(0f, max)
    val faded = Color.White.copy(alpha = 0.6f)
    val off = Color.White.copy(alpha = 0.35f)
 
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        GlassBackground(cover, background)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PlayerButton(Icons.Rounded.KeyboardArrowDown, "Tutup", 32.dp, onClick = onClose)
                Spacer(Modifier.weight(1f))
                if (id != null) {
                    PlayerButton(
                        if (id in viewModel.favorites) Icons.Rounded.Favorite
                        else Icons.Rounded.FavoriteBorder,
                        "Favorit"
                    ) { viewModel.toggleFavorite(id) }
                    PlayerButton(Icons.Rounded.MoreHoriz, "Menu") {
                        viewModel.songs.find { it.id == id }?.let(onMore)
                    }
                }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                when (mode) {
                    LYRICS -> LyricsView(viewModel, Modifier.fillMaxSize())
                    QUEUE -> QueueView(viewModel)
                    else -> Artwork(
                        cover, Modifier.aspectRatio(1f).scale(coverScale), corner = 24.dp
                    )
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
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerButton(
                    Icons.Rounded.Shuffle, "Acak",
                    tint = if (viewModel.shuffle) Color.White else off,
                    onClick = viewModel::toggleShuffle
                )
                PlayerButton(
                    Icons.Rounded.SkipPrevious, "Sebelumnya", 40.dp,
                    onClick = viewModel::previous
                )
                PlayerButton(
                    if (viewModel.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    "Putar atau jeda", 52.dp,
                    onClick = viewModel::togglePlay
                )
                PlayerButton(Icons.Rounded.SkipNext, "Berikutnya", 40.dp, onClick = viewModel::next)
                PlayerButton(
                    if (viewModel.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne
                    else Icons.Rounded.Repeat,
                    "Ulangi",
                    tint = if (viewModel.repeatMode == Player.REPEAT_MODE_OFF) off else Color.White,
                    onClick = viewModel::cycleRepeat
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GlassButton(
                    Icons.Rounded.Lyrics,
                    if (mode == LYRICS) "Tutup lirik" else "Lirik",
                    Modifier
                ) { mode = if (mode == LYRICS) COVER else LYRICS }
                GlassButton(
                    Icons.AutoMirrored.Rounded.QueueMusic,
                    if (mode == QUEUE) "Tutup antrean" else "Antrean",
                    Modifier
                ) { mode = if (mode == QUEUE) COVER else QUEUE }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
 
@Composable
private fun PlayerButton(
    icon: ImageVector,
    label: String,
    size: Dp = 28.dp,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, modifier = Modifier.size(size + 16.dp)) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(size))
    }
}
 
@Composable
private fun QueueView(viewModel: PlayerViewModel) {
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(viewModel.queue) { position, entry ->
            Column {
                if (position == 0) QueueHeader("Sedang diputar")
                if (position == 1) QueueHeader("Berikutnya")
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.jumpTo(entry.index) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Artwork(
                        rememberArtwork(songUri(entry.item.mediaId), 160),
                        Modifier.size(46.dp)
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        SongText(
                            entry.item.mediaMetadata.title?.toString() ?: "",
                            entry.item.mediaMetadata.artist?.toString() ?: ""
                        )
                    }
                    if (position > 0) {
                        PlayerButton(Icons.Rounded.Close, "Hapus dari antrean", 20.dp) {
                            viewModel.removeFromQueue(entry.index)
                        }
                    }
                }
            }
        }
    }
}
 
@Composable
private fun QueueHeader(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}
 
private fun formatTime(millis: Long): String {
    val seconds = millis / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
 
