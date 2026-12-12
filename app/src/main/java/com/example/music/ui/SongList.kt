package com.example.music.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.DpOffset
import android.widget.Toast
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.music.PlayerViewModel
import com.example.music.Playlist
import com.example.music.Song

val DangerRed = Color(0xFFFF453A)

// Shares the audio files themselves through the Android share sheet.
fun shareAudio(context: Context, songs: List<Song>) {
    if (songs.isEmpty()) return
    val send = if (songs.size == 1) {
        Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, songs[0].uri)
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE)
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(songs.map { it.uri }))
    }
    send.type = "audio/*"
    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, "Bagikan lagu"))
}

// Returns a function that deletes songs. Android 11+ shows its own confirmation first.
@Composable
fun rememberDeleter(viewModel: PlayerViewModel, onDone: () -> Unit = {}): (List<Song>) -> Unit {
    var pending by remember { mutableStateOf<List<Song>>(emptyList()) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.afterDelete(pending.size)
            onDone()
        }
    }
    return { list ->
        pending = list
        val sender = viewModel.deleteRequest(list)
        if (sender != null) {
            launcher.launch(IntentSenderRequest.Builder(sender).build())
        } else {
            viewModel.deleteDirect(list)
            onDone()
        }
    }
}

@Composable
fun ConfirmDelete(songs: List<Song>, onCancel: () -> Unit, onConfirm: () -> Unit) {
    GlassDialog(onCancel) {
        Text("Hapus ${if (songs.size == 1) "lagu ini" else "${songs.size} lagu"}?", color = ink(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "File lagu akan dihapus permanen dari HP. Kalau cuma mau menyembunyikan, pilih Sembunyikan.",
            color = ink().copy(alpha = 0.7f),
            modifier = Modifier.padding(vertical = 12.dp)
        )
        Row(Modifier.align(Alignment.End)) {
            TextButton(onClick = onCancel) { Text("Batal", color = ink().copy(alpha = 0.7f)) }
            TextButton(onClick = onConfirm) { Text("Hapus", color = DangerRed) }
        }
    }
}

// A sheet that slides up from the bottom, same look as the player menu.
@Composable
fun BottomSheetDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val none = remember { MutableInteractionSource() }
    val nav = rememberNavBarHeight()
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        DarkScope {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(interactionSource = none, indication = null, onClick = onDismiss),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxHeight)
                        .background(Color(0xFF222226), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .clickable(interactionSource = none, indication = null) {}
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = nav + 16.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun SheetClose(title: String? = null, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title ?: "", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Close, "Tutup", tint = Color.White) }
    }
}

@Composable
private fun SheetTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .height(78.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
        Text(label, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
    }
}

@Composable
private fun SheetItem(icon: ImageVector, title: String, subtitle: String?, checked: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        Icon(
            if (checked) Icons.Rounded.Check else Icons.Rounded.ChevronRight, null,
            tint = Color.White.copy(alpha = if (checked) 1f else 0.5f)
        )
    }
}

private val sortNames = listOf("Judul", "Artis", "Album", "Terbaru ditambahkan")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongList(
    viewModel: PlayerViewModel,
    songs: List<Song>,
    emptyText: String,
    onMore: (Song) -> Unit
) {
    if (songs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyText, color = ink())
        }
        return
    }
    val context = LocalContext.current
    var sortMode by remember { mutableIntStateOf(-1) }
    var filter by remember { mutableStateOf<String?>(null) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var menu by remember { mutableStateOf(false) }
    var sortSheet by remember { mutableStateOf(false) }
    var pickFor by remember { mutableStateOf<List<Song>?>(null) }
    var confirm by remember { mutableStateOf<List<Song>?>(null) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    val haptic = LocalHapticFeedback.current
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    val delete = rememberDeleter(viewModel) { selecting = false; selected = emptySet() }
    BackHandler(enabled = selecting) { selecting = false; selected = emptySet() }

    val shown = remember(songs, sortMode, filter) {
        val q = filter?.trim().orEmpty()
        val base = if (q.isEmpty()) songs else songs.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
        when (sortMode) {
            0 -> base.sortedBy { it.title.lowercase() }
            1 -> base.sortedBy { it.artist.lowercase() }
            2 -> base.sortedBy { it.album.lowercase() }
            3 -> base.sortedByDescending { it.added }
            else -> base
        }
    }
    val chosen = shown.filter { it.id in selected }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            if (selecting) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${chosen.size} dipilih", color = ink(), fontSize = 18.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            selected = if (chosen.size == shown.size) emptySet() else shown.map { it.id }.toSet()
                        }) { Text(if (chosen.size == shown.size) "Batal pilih" else "Pilih semua", color = ink()) }
                        TextButton(onClick = { selecting = false; selected = emptySet() }) {
                            Text("Batal", color = ink())
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 4.dp)) {
                        val off = chosen.isEmpty()
                        Chip2(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", off) { pickFor = chosen }
                        Chip2(Icons.Rounded.SkipNext, "Berikutnya", off) {
                            viewModel.playNextAll(chosen); toast("${chosen.size} lagu diputar berikutnya"); selecting = false; selected = emptySet()
                        }
                        Chip2(Icons.AutoMirrored.Rounded.QueueMusic, "Antrean", off) {
                            viewModel.addAllToQueue(chosen); toast("${chosen.size} lagu masuk antrean"); selecting = false; selected = emptySet()
                        }
                        Chip2(Icons.Rounded.Share, "Bagikan", off) { shareAudio(context, chosen) }
                        Chip2(Icons.Rounded.VisibilityOff, "Sembunyikan", off) {
                            viewModel.hideAll(chosen); toast("${chosen.size} lagu disembunyikan"); selecting = false; selected = emptySet()
                        }
                        Chip2(Icons.Rounded.Delete, "Hapus", off, danger = true) { confirm = chosen }
                    }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassButton(Icons.Rounded.PlayArrow, "Putar", Modifier.weight(1f)) {
                        viewModel.playInOrder(shown)
                    }
                    GlassButton(Icons.Rounded.Shuffle, "Acak", Modifier.weight(1f)) {
                        viewModel.playShuffled(shown)
                    }
                    Box(
                        Modifier
                            .size(46.dp)
                            .liquidGlass(RoundedCornerShape(14.dp))
                            .clickable { menu = true },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.MoreHoriz, "Menu daftar", tint = ink()) }
                }
            }
            filter?.let { value ->
                TextField(
                    value = value,
                    onValueChange = { filter = it },
                    placeholder = { Text("Cari di daftar ini") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { filter = null }) {
                            Icon(Icons.Rounded.Close, "Tutup", tint = ink())
                        }
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = ink(),
                        unfocusedTextColor = ink()
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .liquidGlass(RoundedCornerShape(16.dp))
                )
            }
        }
        itemsIndexed(shown, key = { _, song -> song.id }) { index, song ->
            val isSelected = song.id in selected
            Box {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                if (selecting) {
                                    selected = if (isSelected) selected - song.id else selected + song.id
                                } else viewModel.play(shown, index)
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (selecting) selected = selected + song.id else menuFor = song.id
                            }
                        )
                ) {
                    Row(
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp).heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Artwork(rememberArtwork(song.uri, 160), Modifier.size(48.dp), corner = 8.dp)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            SongText(song.title, song.artist)
                        }
                        if (selecting) {
                            Icon(
                                if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                null,
                                tint = if (isSelected) Color(0xFF0A84FF) else ink().copy(alpha = 0.4f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 82.dp, end = 20.dp),
                        color = ink().copy(alpha = 0.08f)
                    )
                }
                DropdownMenu(
                    expanded = menuFor == song.id,
                    onDismissRequest = { menuFor = null },
                    offset = DpOffset(150.dp, (-30).dp),
                    shape = RoundedCornerShape(18.dp),
                    containerColor = Color(0xFF2A2A2D)
                ) {
                    @Composable
                    fun item(icon: ImageVector, label: String, danger: Boolean = false, action: () -> Unit) {
                        val tint = if (danger) DangerRed else Color.White
                        DropdownMenuItem(
                            text = { Text(label, color = tint, fontSize = 16.sp) },
                            leadingIcon = { Icon(icon, null, tint = tint) },
                            onClick = { menuFor = null; action() }
                        )
                    }
                    item(Icons.Rounded.Checklist, "Pilih lagu") { selecting = true; selected = selected + song.id }
                    item(Icons.Rounded.SwapVert, "Urutkan lagu berdasarkan") { sortSheet = true }
                    item(Icons.AutoMirrored.Rounded.PlaylistAdd, "Masukkan ke playlist") { pickFor = listOf(song) }
                    item(Icons.Rounded.SkipNext, "Putar berikutnya") {
                        viewModel.playNext(song); toast("Diputar berikutnya")
                    }
                    item(Icons.Rounded.Delete, "Hapus dari daftar", danger = true) { confirm = listOf(song) }
                    item(Icons.Rounded.Share, "Bagikan") { shareAudio(context, listOf(song)) }
                    item(Icons.Rounded.MoreHoriz, "Opsi lainnya") { onMore(song) }
                }
            }
        }
    }

    if (menu) {
        BottomSheetDialog({ menu = false }) {
            SheetClose { menu = false }
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SheetTile(Icons.Rounded.Checklist, "Pilih lagu", Modifier.weight(1f)) {
                    menu = false; selecting = true
                }
                SheetTile(Icons.Rounded.SwapVert, "Urutkan", Modifier.weight(1f)) {
                    menu = false; sortSheet = true
                }
                SheetTile(Icons.Rounded.Search, "Cari", Modifier.weight(1f)) {
                    menu = false; filter = ""
                }
                SheetTile(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist baru", Modifier.weight(1f)) {
                    menu = false; pickFor = shown
                }
            }
            Column(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                SheetItem(Icons.Rounded.SkipNext, "Putar berikutnya", "Tambahkan ke antrean putar") {
                    menu = false; viewModel.playNextAll(shown)
                }
                SheetItem(Icons.AutoMirrored.Rounded.QueueMusic, "Tambah ke antrean", "Taruh di akhir antrean") {
                    menu = false; viewModel.addAllToQueue(shown)
                }
                SheetItem(Icons.AutoMirrored.Rounded.PlaylistAdd, "Tambahkan ke playlist", "Simpan daftar ini ke playlist") {
                    menu = false; pickFor = shown
                }
            }
        }
    }
    if (sortSheet) {
        BottomSheetDialog({ sortSheet = false }) {
            SheetClose("Urutkan lagu berdasarkan") { sortSheet = false }
            Column(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                SheetItem(Icons.Rounded.Undo, "Urutan asli", null, sortMode == -1) {
                    sortMode = -1; sortSheet = false
                }
                sortNames.forEachIndexed { i, name ->
                    SheetItem(Icons.Rounded.SwapVert, name, null, sortMode == i) {
                        sortMode = i; sortSheet = false
                    }
                }
            }
        }
    }
    pickFor?.let { target ->
        var name by remember { mutableStateOf("") }
        fun finish() { pickFor = null; selecting = false; selected = emptySet() }
        BottomSheetDialog({ pickFor = null }) {
            SheetClose("Tambah ${target.size} lagu ke playlist") { pickFor = null }
            Column(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                viewModel.playlists.forEach { p ->
                    SheetItem(Icons.AutoMirrored.Rounded.QueueMusic, p.name, "${p.songIds.size} lagu") {
                        viewModel.addAllToPlaylist(p.id, target); toast("${target.size} lagu masuk ${p.name}"); finish()
                    }
                }
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nama playlist baru") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (name.isNotBlank()) {
                    SheetItem(Icons.Rounded.Add, "Buat \"${name.trim()}\"", null) {
                        viewModel.createPlaylistWith(name, target); toast("Playlist dibuat"); finish()
                    }
                }
            }
        }
    }
    confirm?.let { list ->
        ConfirmDelete(list, { confirm = null }) {
            confirm = null
            delete(list)
        }
    }
}

@Composable
private fun Chip2(icon: ImageVector, label: String, off: Boolean, danger: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) DangerRed else ink()
    Row(
        Modifier
            .padding(end = 8.dp)
            .liquidGlass(RoundedCornerShape(50))
            .clickable(enabled = !off, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint.copy(alpha = if (off) 0.35f else 1f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = tint.copy(alpha = if (off) 0.35f else 1f), fontSize = 14.sp)
    }
}

@Composable
fun GlassButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = modifier.height(46.dp).liquidGlass(RoundedCornerShape(14.dp))
    ) {
        Icon(icon, contentDescription = null, tint = ink())
        Spacer(Modifier.width(8.dp))
        Text(label, color = ink(), fontSize = 15.sp)
    }
}
 
@Composable
fun SongText(title: String, artist: String) {
    Text(
        title,
        color = ink(),
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    Text(
        artist,
        color = ink().copy(alpha = 0.55f),
        fontSize = 14.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
 
@Composable
fun SongMenu(
    viewModel: PlayerViewModel,
    song: Song,
    playlist: Playlist?,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val delete = rememberDeleter(viewModel)
    val shape = RoundedCornerShape(32.dp)
    val none = remember { MutableInteractionSource() }
    fun done(action: () -> Unit) {
        action()
        onDismiss()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = none, indication = null, onClick = onDismiss)
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                Modifier
                    .padding(12.dp)
                    .fillMaxWidth()
                    .heightIn(max = 600.dp)
                    .background(Color(0xF01A1A22), shape)
                    .liquidGlass(shape)
                    .clickable(interactionSource = none, indication = null) {}
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp)
            ) {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    SongText(song.title, song.artist)
                }
                HorizontalDivider(color = ink().copy(alpha = 0.15f))
                MenuRow(Icons.Rounded.SkipNext, "Putar berikutnya") {
                    done { viewModel.playNext(song) }
                }
                MenuRow(Icons.AutoMirrored.Rounded.QueueMusic, "Tambah ke antrean") {
                    done { viewModel.addToQueue(song) }
                }
                val favorite = song.id in viewModel.favorites
                MenuRow(
                    if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (favorite) "Hapus dari favorit" else "Tambah ke favorit"
                ) { done { viewModel.toggleFavorite(song.id) } }
                MenuRow(Icons.Rounded.Share, "Bagikan lagu") {
                    done { shareAudio(context, listOf(song)) }
                }
                MenuRow(Icons.Rounded.VisibilityOff, "Sembunyikan lagu") {
                    done { viewModel.hideSong(song.id) }
                }
                MenuRow(Icons.Rounded.Delete, "Hapus lagu dari HP", danger = true) {
                    confirmDelete = true
                }
                if (playlist != null) {
                    MenuRow(Icons.Rounded.Delete, "Hapus dari ${playlist.name}") {
                        done { viewModel.removeFromPlaylist(playlist.id, song.id) }
                    }
                }
                HorizontalDivider(color = ink().copy(alpha = 0.15f))
                Text(
                    "Tambah ke playlist",
                    color = ink().copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
                viewModel.playlists.forEach { target ->
                    MenuRow(Icons.AutoMirrored.Rounded.QueueMusic, target.name) {
                        done { viewModel.addToPlaylist(target.id, song.id) }
                    }
                }
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nama playlist baru") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = ink(),
                        unfocusedTextColor = ink()
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .liquidGlass(RoundedCornerShape(20.dp))
                )
                if (name.isNotBlank()) {
                    GlassButton(
                        Icons.Rounded.Add,
                        "Buat dan tambahkan",
                        Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    ) { done { viewModel.createPlaylist(name, song.id) } }
                }
            }
        }
    }
    if (confirmDelete) {
        ConfirmDelete(listOf(song), { confirmDelete = false }) {
            confirmDelete = false
            onDismiss()
            delete(listOf(song))
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, text: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tint = if (danger) DangerRed else ink()
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Text(text, color = tint, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
 
