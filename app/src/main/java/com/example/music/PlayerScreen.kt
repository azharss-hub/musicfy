package com.example.music.ui

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.border
import android.app.Activity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Share
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import android.content.Intent
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VolumeMute
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.shadow
import android.media.AudioManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.Player
import com.example.music.FloatingLyricsService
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
    startInLyrics: Boolean = false,
    onAlbum: (Song) -> Unit = {},
    onArtist: (Song) -> Unit = {},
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
    var mode by rememberSaveable { mutableStateOf(if (startInLyrics) LYRICS else COVER) }
    var full by rememberSaveable { mutableStateOf(false) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    var sleepDialog by remember { mutableStateOf(false) }
    var shareMode by remember { mutableStateOf<Int?>(null) }
    var menu by remember { mutableStateOf(false) }
    var offsetDialog by remember { mutableStateOf(false) }
    if (mode == LYRICS) LockScreenEffect(viewModel.lockLyrics, viewModel.keepScreenOn)
    if (full) {
        FullLyrics(viewModel, cover, background) { full = false }
        return
    }
    val max = viewModel.duration.toFloat().coerceAtLeast(1f)
    val shown = dragging ?: viewModel.position.toFloat().coerceIn(0f, max)
    val faded = Color.White.copy(alpha = 0.6f)
    val off = Color.White.copy(alpha = 0.35f)

    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).toFloat().coerceAtLeast(1f)
    var volume by remember {
        mutableStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat())
    }
    fun setVolume(value: Float) {
        volume = value
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, value.toInt(), 0)
    }
    val album = item.mediaMetadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }
        ?: item.mediaMetadata.artist?.toString() ?: ""

    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        GlassBackground(cover, background)
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundIcon(Icons.Rounded.KeyboardArrowDown, "Tutup", onClick = onClose)
                Column(
                    Modifier.weight(1f).padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "SEDANG DIPUTAR",
                        color = faded,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        album,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RoundIcon(Icons.Rounded.MoreHoriz, "Menu") { menu = true }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (mode) {
                    LYRICS -> LyricsView(viewModel, Modifier.fillMaxSize())
                    QUEUE -> QueueView(viewModel)
                    else -> Artwork(
                        cover,
                        Modifier
                            .aspectRatio(1f)
                            .scale(coverScale)
                            .shadow(24.dp, RoundedCornerShape(24.dp)),
                        corner = 24.dp
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        item.mediaMetadata.title?.toString() ?: "",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.mediaMetadata.artist?.toString() ?: "",
                        color = faded,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (id != null) {
                    Spacer(Modifier.width(12.dp))
                    RoundIcon(
                        if (id in viewModel.favorites) Icons.Rounded.Star
                        else Icons.Rounded.StarBorder,
                        "Favorit"
                    ) { viewModel.toggleFavorite(id) }
                }
            }
            ThinSeekBar(
                value = shown,
                max = max,
                onDrag = { dragging = it },
                onSeek = {
                    viewModel.seekTo(it.toLong())
                    dragging = null
                }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(shown.toLong()), color = faded, fontSize = 12.sp)
                Text(formatTime(viewModel.duration), color = faded, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerButton(
                    Icons.Rounded.Shuffle, "Acak", 24.dp,
                    tint = if (viewModel.shuffle) Color.White else off,
                    onClick = viewModel::toggleShuffle
                )
                PlayerButton(
                    Icons.Rounded.SkipPrevious, "Sebelumnya", 40.dp,
                    onClick = viewModel::previous
                )
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = viewModel::togglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (viewModel.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        "Putar atau jeda",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp)
                    )
                }
                PlayerButton(Icons.Rounded.SkipNext, "Berikutnya", 40.dp, onClick = viewModel::next)
                PlayerButton(
                    if (viewModel.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne
                    else Icons.Rounded.Repeat,
                    "Ulangi", 24.dp,
                    tint = if (viewModel.repeatMode == Player.REPEAT_MODE_OFF) off else Color.White,
                    onClick = viewModel::cycleRepeat
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeButton(Icons.Rounded.Lyrics, "Lirik", mode == LYRICS) {
                    mode = if (mode == LYRICS) COVER else LYRICS
                }
                ModeButton(Icons.Rounded.Bedtime, "Sleep timer", viewModel.sleep != 0L) {
                    sleepDialog = true
                }
                ModeButton(Icons.AutoMirrored.Rounded.QueueMusic, "Antrean", mode == QUEUE) {
                    mode = if (mode == QUEUE) COVER else QUEUE
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.VolumeMute, null, tint = faded, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    ThinSeekBar(
                        value = volume,
                        max = maxVolume,
                        onDrag = { setVolume(it) },
                        onSeek = { setVolume(it) }
                    )
                }
                Icon(Icons.Rounded.VolumeUp, null, tint = faded, modifier = Modifier.size(20.dp))
            }
        }
        val current = viewModel.songs.find { it.id == id }
        AnimatedVisibility(
            visible = menu,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 }
        ) {
            SongSheet(
                viewModel = viewModel,
                song = current,
                cover = cover,
                title = item.mediaMetadata.title?.toString() ?: "",
                artist = item.mediaMetadata.artist?.toString() ?: "",
                onDismiss = { menu = false },
                onFullLyrics = {
                    mode = LYRICS
                    full = true
                },
                onQueue = { mode = QUEUE },
                onSleep = { sleepDialog = true },
                onOffset = { offsetDialog = true },
                onAlbum = { current?.let(onAlbum) },
                onArtist = { current?.let(onArtist) },
                onPlaylist = { current?.let(onMore) },
                onShareCard = { shareMode = it }
            )
        }
    }
    shareMode?.let { m ->
        ShareCardScreen(
            viewModel = viewModel,
            song = viewModel.songById(id),
            title = item.mediaMetadata.title?.toString() ?: "",
            artist = item.mediaMetadata.artist?.toString() ?: "",
            cover = cover,
            lyricsMode = m == 1,
            onClose = { shareMode = null }
        )
    }
    if (sleepDialog) SleepDialog(viewModel) { sleepDialog = false }
    if (offsetDialog && id != null) OffsetDialog(viewModel, id) { offsetDialog = false }
}

@Composable
private fun RoundIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, label, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ModeButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = if (active) 0.22f else 0f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            label,
            tint = if (active) Color.White else Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun SongSheet(
    viewModel: PlayerViewModel,
    song: Song?,
    cover: Bitmap?,
    title: String,
    artist: String,
    onDismiss: () -> Unit,
    onFullLyrics: () -> Unit,
    onQueue: () -> Unit,
    onSleep: () -> Unit,
    onOffset: () -> Unit,
    onAlbum: () -> Unit,
    onArtist: () -> Unit,
    onPlaylist: () -> Unit,
    onShareCard: (Int) -> Unit
) {
    val context = LocalContext.current
    val none = remember { MutableInteractionSource() }
    val favorite = song != null && song.id in viewModel.favorites
    fun run(action: () -> Unit) {
        onDismiss()
        action()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable(interactionSource = none, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .background(
                    Color(0xF2222226),
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .clickable(interactionSource = none, indication = null) {}
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 10.dp, bottom = 10.dp)
                    .size(width = 40.dp, height = 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.3f))
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(cover, Modifier.size(58.dp), corner = 8.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(
                        title,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        artist,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                RoundIcon(Icons.Rounded.Close, "Tutup", onClick = onDismiss)
            }
            HorizontalDivider(
                Modifier.padding(top = 8.dp),
                color = Color.White.copy(alpha = 0.1f)
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SheetTile(
                    if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (favorite) "Hapus favorit" else "Sukai",
                    Modifier.weight(1f)
                ) { song?.let { viewModel.toggleFavorite(it.id) } }
                SheetTile(Icons.Rounded.Share, "Bagikan", Modifier.weight(1f)) {
                    song?.let {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "audio/*"
                            putExtra(Intent.EXTRA_STREAM, it.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, "Bagikan lagu"))
                    }
                }
                SheetTile(Icons.Rounded.SkipNext, "Putar berikutnya", Modifier.weight(1f)) {
                    run { song?.let { viewModel.playNext(it) } }
                }
                SheetTile(Icons.AutoMirrored.Rounded.QueueMusic, "Tambah antrean", Modifier.weight(1f)) {
                    run { song?.let { viewModel.addToQueue(it) } }
                }
            }
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                SheetRow(Icons.Rounded.Lyrics, "Lirik Layar Penuh") { run(onFullLyrics) }
                SheetRow(Icons.AutoMirrored.Rounded.QueueMusic, "Antrean Putar") { run(onQueue) }
                SheetRow(
                    Icons.Rounded.Bedtime,
                    "Pengatur Waktu Tidur (Sleep Timer)",
                    subtitle = if (viewModel.sleep != 0L) "Aktif" else "Mati / Atur waktu"
                ) { run(onSleep) }
                SheetRow(Icons.Rounded.Album, "Lihat Album") { run(onAlbum) }
                SheetRow(Icons.Rounded.Person, "Lihat Artis") { run(onArtist) }
                SheetRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Tambah ke Playlist") { run(onPlaylist) }
                SheetRow(Icons.Rounded.PictureInPictureAlt, "Pop-up Lirik") {
                    run { openPopupLyrics(context) }
                }
                SheetRow(Icons.Rounded.Schedule, "Geser Waktu Lirik") { run(onOffset) }
                SheetRow(Icons.Rounded.Share, "Bagikan Kartu Lagu", subtitle = "Gambar dengan latar pilihan") { run { onShareCard(0) } }
                SheetRow(Icons.Rounded.FormatQuote, "Bagikan Lirik", subtitle = "Pilih baris, latar kustom") { run { onShareCard(1) } }
                SheetRow(Icons.Rounded.VisibilityOff, "Sembunyikan Lagu", last = true) {
                    run { song?.let { viewModel.hideSong(it.id) } }
                }
            }
        }
    }
}

// Buka pop-up lirik, atau minta izin tampil di atas aplikasi lain dulu.
private fun openPopupLyrics(context: Context) {
    if (Settings.canDrawOverlays(context)) {
        context.startService(Intent(context, FloatingLyricsService::class.java))
    } else {
        context.startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        )
    }
}

@Composable
private fun SheetTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(78.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
        Text(
            label,
            color = Color.White,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 14.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun SheetRow(
    icon: ImageVector,
    text: String,
    subtitle: String? = null,
    badge: String? = null,
    last: Boolean = false,
    onClick: () -> Unit
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text, color = Color.White, fontSize = 16.sp)
                    if (badge != null) {
                        Text(
                            badge,
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 11.sp,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (subtitle != null) {
                    Text(subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp)
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                null,
                tint = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp)
            )
        }
        if (!last) {
            HorizontalDivider(
                Modifier.padding(start = 56.dp),
                color = Color.White.copy(alpha = 0.1f)
            )
        }
    }
}

// Thin bar that gets slightly thicker while dragging, like Apple Music.
@Composable
private fun ThinSeekBar(
    value: Float,
    max: Float,
    onDrag: (Float) -> Unit,
    onSeek: (Float) -> Unit
) {
    var width by remember { mutableStateOf(1f) }
    var active by remember { mutableStateOf(false) }
    val thickness by animateDpAsState(if (active) 10.dp else 4.dp, label = "bar")
    val round = RoundedCornerShape(50)
    Box(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(max) {
                detectTapGestures { onSeek((it.x / width * max).coerceIn(0f, max)) }
            }
            .pointerInput(max) {
                var last = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        active = true
                        last = (it.x / width * max).coerceIn(0f, max)
                        onDrag(last)
                    },
                    onDragEnd = {
                        active = false
                        onSeek(last)
                    },
                    onDragCancel = {
                        active = false
                        onSeek(last)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        last = (change.position.x / width * max).coerceIn(0f, max)
                        onDrag(last)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(thickness)
                .clip(round)
                .background(Color.White.copy(alpha = 0.25f))
        )
        Box(
            Modifier
                .fillMaxWidth((value / max).coerceIn(0f, 1f))
                .height(thickness)
                .clip(round)
                .background(Color.White)
        )
    }
}

@Composable
private fun SleepDialog(viewModel: PlayerViewModel, onDismiss: () -> Unit) {
    val left = (viewModel.sleep - System.currentTimeMillis()) / 60_000 + 1
    val status = when {
        viewModel.sleep == -1L -> "Berhenti di akhir lagu ini"
        viewModel.sleep > 0L -> "Berhenti sekitar $left menit lagi"
        else -> "Timer mati"
    }
    val options = listOf(
        "15 menit" to 15,
        "30 menit" to 30,
        "45 menit" to 45,
        "60 menit" to 60,
        "Akhir lagu ini" to -1,
        "Matikan timer" to 0
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep timer") },
        text = {
            Column {
                Text(status)
                options.forEach { (label, minutes) ->
                    TextButton(onClick = {
                        viewModel.startSleep(minutes)
                        onDismiss()
                    }) { Text(label) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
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
    // Dragging only makes sense when the queue plays in order.
    val canMove = !viewModel.shuffle
    Column(Modifier.fillMaxSize()) {
        Text(
            if (canMove) "Antrean" else "Antrean (matikan acak untuk mengatur urutan)",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        ReorderList(
            items = viewModel.queue,
            keyOf = { it.index },
            fixed = 1,
            onMove = { from, to ->
                viewModel.moveInQueue(viewModel.queue[from].index, viewModel.queue[to].index)
            }
        ) { entry, position, handle ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Color.White.copy(alpha = if (position == 0) 0.14f else 0f),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { viewModel.jumpTo(entry.index) }
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(rememberArtwork(songUri(entry.item.mediaId), 160), Modifier.size(46.dp))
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
                    if (canMove) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            "Geser",
                            tint = Color.White,
                            modifier = handle.size(40.dp).padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullLyrics(
    viewModel: PlayerViewModel,
    cover: Bitmap?,
    background: Brush,
    onClose: () -> Unit
) {
    // 0 = black, 1 = white, 2 = gradient ball, 3 = blurred album cover
    var bg by rememberSaveable { mutableIntStateOf(0) }
    var menu by rememberSaveable { mutableStateOf(false) }
    val activity = LocalContext.current as? Activity
    val view = LocalView.current
    BackHandler { if (menu) menu = false else onClose() }
    DisposableEffect(Unit) {
        val bars = activity?.let { WindowCompat.getInsetsController(it.window, view) }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        bars?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            // Jangan reset saat layar sedang berputar.
            if (activity?.isChangingConfigurations == false) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                bars?.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    val tiny = remember(cover) {
        cover?.let { softBlur(it).asImageBitmap() }
    }
    val white = bg == 1
    val fg = if (white) Color(0xFF111111) else Color.White
    Box(
        Modifier
            .fillMaxSize()
            .background(if (white) Color.White else Color.Black)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        when (bg) {
            2 -> Blobs(
                base = listOf(Color.Black, Color.Black),
                blobs = listOf(Color(0xFF3A4BFF), Color(0xFFD13CFF), Color(0xFF1FB6A6), Color(0xFFFF5C8A)),
                strength = 1f
            )
            3 -> if (tiny != null) {
                androidx.compose.foundation.Image(
                    tiny, null,
                    Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alpha = 0.85f,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
            } else GlassBackground(cover, background)
        }
        // On the white background the white lyrics are flipped to dark.
        Box(
            Modifier
                .fillMaxSize()
                .then(if (white) Modifier.invertColors() else Modifier)
        ) {
            LyricsView(
                viewModel,
                Modifier.fillMaxSize().displayCutoutPadding().padding(horizontal = 64.dp)
            )
        }
        Row(
            Modifier.align(Alignment.TopEnd).displayCutoutPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(fg.copy(alpha = 0.14f))
                    .clickable { menu = !menu },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(24.dp, 18.dp)
                        .border(2.dp, fg, androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                )
            }
            Spacer(Modifier.width(6.dp))
            PlayerButton(Icons.Rounded.Close, "Tutup", tint = fg, onClick = onClose)
        }
        if (menu) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { menu = false }
            )
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .displayCutoutPadding()
                    .padding(top = 64.dp, end = 12.dp)
                    .width(330.dp)
                    .heightIn(max = 300.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xF2242428))
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "Lagu sekarang", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp,
                    modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 8.dp)
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.1f))) {
                        cover?.let {
                            androidx.compose.foundation.Image(
                                it.asImageBitmap(), null, Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        }
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(
                            viewModel.current?.mediaMetadata?.title?.toString() ?: "",
                            color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
                        )
                        Text(
                            viewModel.current?.mediaMetadata?.artist?.toString() ?: "",
                            color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, maxLines = 1
                        )
                    }
                    PlayerButton(Icons.Rounded.SkipPrevious, "Sebelumnya", 24.dp) { viewModel.previous() }
                    PlayerButton(
                        if (viewModel.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        "Putar/Jeda", 28.dp
                    ) { viewModel.togglePlay() }
                    PlayerButton(Icons.Rounded.SkipNext, "Berikutnya", 24.dp) { viewModel.next() }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Text(
                    "PILIHAN WARNA", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp,
                    modifier = Modifier.padding(start = 18.dp, top = 12.dp)
                )
                Text(
                    "Warna Latar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 18.dp, bottom = 6.dp)
                )
                BgOption("Hitam", null, bg == 0, { Box(Modifier.fillMaxSize().background(Color.Black)) }) { bg = 0 }
                BgOption("Putih", null, bg == 1, { Box(Modifier.fillMaxSize().background(Color.White)) }) { bg = 1 }
                BgOption("Gradient Ball", "Bola Gradien", bg == 2, {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.linearGradient(listOf(Color(0xFFFF5C8A), Color(0xFFD13CFF), Color(0xFF3A8BFF), Color(0xFF1FD6C6)))
                        )
                    )
                }) { bg = 2 }
                BgOption("Album Cover", "Blur cover album", bg == 3, {
                    cover?.let {
                        androidx.compose.foundation.Image(
                            it.asImageBitmap(), null, Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    }
                }, last = true) { bg = 3 }
            }
        }
    }
}

@Composable
private fun BgOption(
    label: String,
    subtitle: String?,
    selected: Boolean,
    swatch: @Composable () -> Unit,
    last: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 14.dp, end = 18.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(if (last) RoundedCornerShape(8.dp) else CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.2f), if (last) RoundedCornerShape(8.dp) else CircleShape)
        ) { swatch() }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(label, color = Color.White, fontSize = 16.sp)
            if (subtitle != null) Text(subtitle, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White)
    }
}

// Flips white to black and keeps transparency, so white lyrics become dark.
private fun Modifier.invertColors(): Modifier = this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        val paint = androidx.compose.ui.graphics.Paint().apply {
            colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(
                androidx.compose.ui.graphics.ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            canvas.restore()
        }
    }

private fun formatTime(millis: Long): String {
    val seconds = millis / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
