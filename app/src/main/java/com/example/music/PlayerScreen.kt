
package com.example.music.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawBehind

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.graphics.drawscope.Stroke

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

import androidx.media3.common.Player

import com.example.music.PlayerViewModel
import com.example.music.Song

private const val COVER = 0
private const val LYRICS = 1
private const val QUEUE = 2

// =====================================================
// PLAYER SCREEN
// =====================================================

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
        spring(
            dampingRatio = 0.7f,
            stiffness = 300f
        ),
        label = "cover"
    )

    var mode by rememberSaveable { mutableStateOf(COVER) }
    var full by rememberSaveable { mutableStateOf(false) }
    var sleepDialog by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    if (mode == LYRICS) {
        LockScreenEffect(
            viewModel.lockLyrics,
            viewModel.keepScreenOn
        )
    }

    if (full) {
        FullLyrics(
            viewModel,
            cover,
            background
        ) {
            full = false
        }
        return
    }

    val faded = Color.White.copy(alpha = 0.6f)
    val off = Color.White.copy(alpha = 0.35f)

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { }
            }
    ) {
        GlassBackground(cover, background)

        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // HEADER
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerButton(
                    Icons.Rounded.KeyboardArrowDown,
                    "Tutup",
                    32.dp,
                    onClick = onClose
                )

                Spacer(Modifier.weight(1f))
            }

            // COVER / LYRICS / QUEUE
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                when (mode) {
                    LYRICS -> LyricsView(
                        viewModel,
                        Modifier.fillMaxSize()
                    )

                    QUEUE -> QueueView(viewModel)

                    else -> Artwork(
                        cover,
                        Modifier
                            .aspectRatio(1f)
                            .scale(coverScale),
                        corner = 24.dp
                    )
                }
            }

            // SONG INFORMATION
            Column(
                Modifier.fillMaxWidth()
            ) {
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

            // MINIMALIST APPLE MUSIC STYLE SEEK BAR
            MinimalSeekBar(
                position = viewModel.position,
                duration = viewModel.duration,
                onSeek = viewModel::seekTo
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    formatTime(viewModel.position),
                    color = faded,
                    fontSize = 12.sp
                )

                Text(
                    formatTime(viewModel.duration),
                    color = faded,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(8.dp))

            // COMPACT ACTION ROW
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                // LYRICS BUTTON - ICON ONLY
                PlayerButton(
                    Icons.Rounded.Lyrics,
                    "Lirik",
                    28.dp
                ) {
                    mode = if (mode == LYRICS) COVER else LYRICS
                }

                Spacer(Modifier.width(8.dp))

                // FAVORITE - STAR ICON
                if (id != null) {
                    PlayerButton(
                        if (id in viewModel.favorites)
                            Icons.Rounded.Star
                        else
                            Icons.Rounded.StarBorder,
                        "Favorit",
                        28.dp,
                        tint = if (id in viewModel.favorites)
                            Color.White
                        else
                            off
                    ) {
                        viewModel.toggleFavorite(id)
                    }
                }

                Spacer(Modifier.weight(1f))

                // THREE DOTS MENU
                Box {
                    PlayerButton(
                        Icons.Rounded.MoreHoriz,
                        "Menu",
                        32.dp
                    ) {
                        menuExpanded = true
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = {
                            menuExpanded = false
                        }
                    ) {

                        // FULLSCREEN
                        DropdownMenuItem(
                            text = {
                                Text("Layar penuh")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Fullscreen,
                                    null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                full = true
                            }
                        )

                        // SLEEP TIMER
                        DropdownMenuItem(
                            text = {
                                Text("Sleep timer")
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Bedtime,
                                    null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                sleepDialog = true
                            }
                        )

                        // QUEUE
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (mode == QUEUE)
                                        "Tutup antrean"
                                    else
                                        "Antrean"
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Rounded.QueueMusic,
                                    null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                mode = if (mode == QUEUE)
                                    COVER
                                else
                                    QUEUE
                            }
                        )

                        // MORE SONG OPTIONS
                        if (id != null) {
                            DropdownMenuItem(
                                text = {
                                    Text("Menu lagu")
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.MoreHoriz,
                                        null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.songs
                                        .find { it.id == id }
                                        ?.let(onMore)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // MAIN PLAYER CONTROLS
            Row(
                Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        RoundedCornerShape(36.dp)
                    )
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {

                PlayerButton(
                    Icons.Rounded.Shuffle,
                    "Acak",
                    tint = if (viewModel.shuffle)
                        Color.White
                    else
                        off,
                    onClick = viewModel::toggleShuffle
                )

                PlayerButton(
                    Icons.Rounded.SkipPrevious,
                    "Sebelumnya",
                    40.dp,
                    onClick = viewModel::previous
                )

                PlayerButton(
                    if (viewModel.isPlaying)
                        Icons.Rounded.Pause
                    else
                        Icons.Rounded.PlayArrow,
                    "Putar atau jeda",
                    52.dp,
                    onClick = viewModel::togglePlay
                )

                PlayerButton(
                    Icons.Rounded.SkipNext,
                    "Berikutnya",
                    40.dp,
                    onClick = viewModel::next
                )

                PlayerButton(
                    if (
                        viewModel.repeatMode ==
                        Player.REPEAT_MODE_ONE
                    )
                        Icons.Rounded.RepeatOne
                    else
                        Icons.Rounded.Repeat,
                    "Ulangi",
                    tint = if (
                        viewModel.repeatMode ==
                        Player.REPEAT_MODE_OFF
                    ) off else Color.White,
                    onClick = viewModel::cycleRepeat
                )
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    if (sleepDialog) {
        SleepDialog(viewModel) {
            sleepDialog = false
        }
    }
}

// =====================================================
// MINIMAL SEEK BAR
// =====================================================

@Composable
private fun MinimalSeekBar(
    position: Long,
    duration: Long,
    onSeek: (Long) -> Unit
) {
    val max = duration.toFloat().coerceAtLeast(1f)

    var dragging by remember {
        mutableStateOf(false)
    }

    var dragPosition by remember {
        mutableFloatStateOf(position.toFloat())
    }

    val current = (
        if (dragging) dragPosition
        else position.toFloat()
    ).coerceIn(0f, max)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(max) {
                detectTapGestures { offset ->
                    val value = (
                        offset.x / size.width * max
                    ).coerceIn(0f, max)

                    dragPosition = value
                    onSeek(value.toLong())
                }
            }
            .pointerInput(max) {
                detectDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragPosition = (
                            offset.x / size.width * max
                        ).coerceIn(0f, max)
                    },
                    onDragEnd = {
                        onSeek(dragPosition.toLong())
                        dragging = false
                    },
                    onDragCancel = {
                        dragging = false
                    }
                ) { change, _ ->
                    dragPosition = (
                        change.position.x / size.width * max
                    ).coerceIn(0f, max)
                }
            }
    ) {
        val centerY = size.height / 2
        val endX = size.width * (current / max)

        // INACTIVE TRACK
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // ACTIVE TRACK
        drawLine(
            color = Color.White,
            start = Offset(0f, centerY),
            end = Offset(endX, centerY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // THUMB
        drawCircle(
            color = Color.White,
            radius = 4.dp.toPx(),
            center = Offset(endX, centerY)
        )
    }
}

// =====================================================
// SLEEP TIMER
// =====================================================

@Composable
private fun SleepDialog(
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    val left = (
        viewModel.sleep - System.currentTimeMillis()
    ) / 60_000 + 1

    val status = when {
        viewModel.sleep == -1L ->
            "Berhenti di akhir lagu ini"

        viewModel.sleep > 0L ->
            "Berhenti sekitar $left menit lagi"

        else ->
            "Timer mati"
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
        title = {
            Text("Sleep timer")
        },
        text = {
            Column {
                Text(status)

                options.forEach { (label, minutes) ->
                    TextButton(
                        onClick = {
                            viewModel.startSleep(minutes)
                            onDismiss()
                        }
                    ) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

// =====================================================
// PLAYER BUTTON
// =====================================================

@Composable
private fun PlayerButton(
    icon: ImageVector,
    label: String,
    size: Dp = 28.dp,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(size + 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}

// =====================================================
// QUEUE VIEW
// =====================================================

@Composable
private fun QueueView(
    viewModel: PlayerViewModel
) {
    val canMove = !viewModel.shuffle

    Column(Modifier.fillMaxSize()) {
        Text(
            if (canMove)
                "Antrean"
            else
                "Antrean (matikan acak untuk mengatur urutan)",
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
                viewModel.moveInQueue(
                    viewModel.queue[from].index,
                    viewModel.queue[to].index
                )
            }
        ) { entry, position, handle ->

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Color.White.copy(
                            alpha = if (position == 0)
                                0.14f
                            else
                                0f
                        ),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        viewModel.jumpTo(entry.index)
                    }
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Artwork(
                    rememberArtwork(
                        songUri(entry.item.mediaId),
                        160
                    ),
                    Modifier.size(46.dp)
                )

                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    SongText(
                        entry.item.mediaMetadata.title?.toString() ?: "",
                        entry.item.mediaMetadata.artist?.toString() ?: ""
                    )
                }

                if (position > 0) {

                    PlayerButton(
                        Icons.Rounded.Close,
                        "Hapus dari antrean",
                        20.dp
                    ) {
                        viewModel.removeFromQueue(entry.index)
                    }

                    if (canMove) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = "Geser",
                            tint = Color.White,
                            modifier = handle
                                .size(40.dp)
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

// =====================================================
// TIME FORMAT
// =====================================================

private fun formatTime(millis: Long): String {
    val seconds = millis / 1000
    return "%d:%02d".format(
        seconds / 60,
        seconds % 60
    )
}

// =====================================================
// FULLSCREEN LYRICS
// =====================================================

@Composable
private fun FullLyrics(
    viewModel: PlayerViewModel,
    cover: Bitmap?,
    background: Brush,
    onClose: () -> Unit
) {
    var black by rememberSaveable {
        mutableStateOf(true)
    }

    val activity = LocalContext.current as? Activity
    val view = LocalView.current

    BackHandler(onBack = onClose)

    DisposableEffect(Unit) {
        val bars = activity?.let {
            WindowCompat.getInsetsController(
                it.window,
                view
            )
        }

        activity?.requestedOrientation =
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        bars?.systemBarsBehavior =
            WindowInsetsControllerCompat
                .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        bars?.hide(
            WindowInsetsCompat.Type.systemBars()
        )

        onDispose {
            if (activity?.isChangingConfigurations == false) {
                activity?.requestedOrientation =
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

                bars?.show(
                    WindowInsetsCompat.Type.systemBars()
                )
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures { }
            }
    ) {

        if (!black) {
            GlassBackground(cover, background)
        }

        LyricsView(
            viewModel,
            Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .padding(
                    horizontal = 100.dp,
                    vertical = 36.dp
                )
        )

        Row(
            Modifier
                .align(Alignment.TopEnd)
                .displayCutoutPadding()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            TextButton(
                onClick = {
                    black = !black
                }
            ) {
                Text(
                    if (black) "Warna" else "Hitam",
                    color = Color.White.copy(alpha = 0.6f)
                )
            }

            PlayerButton(
                Icons.Rounded.Close,
                "Tutup",
                onClick = onClose
            )
        }
    }
}
