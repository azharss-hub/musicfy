package com.example.music.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.music.PlayerViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: PlayerViewModel,
    background: Brush,
    onClose: () -> Unit
) {
    val s = viewModel.settings
    val context = LocalContext.current
    var page by remember { mutableIntStateOf(0) }
    var confirmReset by remember { mutableStateOf(false) }
    BackHandler { if (page != 0) page = 0 else onClose() }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "-"
    }
    val lyricsLabel = s.lyricsFolder
        ?.let { Uri.parse(it).lastPathSegment?.replace("primary:", "") }
        ?: "Belum dipilih"

    val lyricsPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            s.updateLyricsFolder(uri.toString())
        }
    }
    val backupPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.backup(uri) }
    val restorePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.restore(uri) }

    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        GlassBackground(null, background)
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (page != 0) page = 0 else onClose() }) {
                    Icon(Icons.Rounded.ArrowBackIosNew, "Kembali", tint = Color.White)
                }
                Text(
                    if (page == 0) "Setelan" else "Lagu disembunyikan",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (page == 1) {
                HiddenList(viewModel)
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    item { Header("Tampilan") }
                    item {
                        ChoiceRow(
                            "Tema latar",
                            listOf("Warna cover", "AMOLED hitam", "Abu gelap", "Gradien terang", "Gradien hitam", "Minimalis (bawaan)"),
                            s.theme,
                            s::updateTheme
                        )
                    }
                    item { SliderRow("Intensitas blur dan glass", s.glass, 0f..1.5f, s::updateGlass) }
                    item {
                        ChoiceRow(
                            "Ukuran teks lirik",
                            listOf("Kecil", "Sedang", "Besar"),
                            s.lyricSize,
                            s::updateLyricSize
                        )
                    }
                    item {
                        ChoiceRow(
                            "Mode lirik",
                            listOf("Per kata", "Per baris"),
                            if (s.wordSync) 0 else 1
                        ) { s.updateWordSync(it == 0) }
                    }

                    item { Header("Musik dan perpustakaan") }
                    item {
                        ChoiceRow(
                            "Urutan daftar lagu",
                            listOf("Judul", "Artis", "Terbaru"),
                            s.sort,
                            s::updateSort
                        )
                    }
                    item {
                        ActionRow("Lagu disembunyikan", "${s.hidden.size} lagu") { page = 1 }
                    }
                    item {
                        Hint("Centang folder yang mau ditampilkan. Kalau kosong, semua folder dipakai.")
                    }
                    items(viewModel.folders, key = { it.first }) { (folder, count) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleFolder(folder) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = folder in viewModel.selectedFolders,
                                onCheckedChange = { viewModel.toggleFolder(folder) }
                            )
                            Column(Modifier.weight(1f)) {
                                SongText(folder.substringAfterLast('/'), "$count lagu • $folder")
                            }
                        }
                    }

                    item { Header("Lirik") }
                    item { ActionRow("Folder lirik", lyricsLabel) { lyricsPicker.launch(null) } }
                    item {
                        SwitchRow(
                            "Tampil di layar kunci",
                            "Aktif saat halaman lirik terbuka",
                            viewModel.lockLyrics,
                            viewModel::updateLockLyrics
                        )
                    }
                    item {
                        SwitchRow(
                            "Layar tetap menyala",
                            "Saat halaman lirik terbuka, lebih boros baterai",
                            viewModel.keepScreenOn,
                            viewModel::updateKeepScreenOn
                        )
                    }
                    item {
                        Hint("Geser waktu lirik per lagu: buka player, ketuk ⋯, pilih Geser waktu lirik.")
                    }

                    item { Header("Data") }
                    item {
                        ActionRow("Backup", "Simpan playlist, favorit, dan setelan ke file") {
                            backupPicker.launch("lumina-backup.json")
                        }
                    }
                    item {
                        ActionRow("Restore", "Pulihkan dari file backup") {
                            restorePicker.launch(arrayOf("*/*"))
                        }
                    }
                    item {
                        ActionRow("Hapus cache cover", "Gambar dimuat ulang dari file lagu") {
                            viewModel.clearCache()
                        }
                    }
                    item {
                        ActionRow("Reset semua setelan", "Tampilan dan lirik kembali ke awal") {
                            confirmReset = true
                        }
                    }

                    item { Header("Tentang") }
                    item { InfoRow("Versi", version) }
                    item {
                        InfoRow(
                            "Jumlah lagu",
                            "${viewModel.songs.size} tampil dari ${viewModel.totalSongs}"
                        )
                    }
                    item {
                        ActionRow("Scan ulang musik", "Cari lagu baru di HP") {
                            viewModel.loadSongs(announce = true)
                        }
                    }
                }
            }
        }

        viewModel.notice?.let { message ->
            GlassDialog(viewModel::dismissNotice) {
                Text(message, color = Color.White, fontSize = 16.sp)
                TextButton(
                    onClick = viewModel::dismissNotice,
                    modifier = Modifier.align(Alignment.End)
                ) { Text("OK", color = Color.White) }
            }
        }
        if (confirmReset) {
            GlassDialog({ confirmReset = false }) {
                Text("Reset setelan?", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Tema, glass, lirik, dan urutan kembali ke awal. Playlist, favorit, dan folder tidak berubah.",
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Row(Modifier.align(Alignment.End)) {
                    TextButton(onClick = { confirmReset = false }) {
                        Text("Batal", color = Color.White.copy(alpha = 0.7f))
                    }
                    TextButton(onClick = {
                        confirmReset = false
                        viewModel.resetSettings()
                    }) { Text("Reset", color = Color.White) }
                }
            }
        }
    }
}

@Composable
private fun HiddenList(viewModel: PlayerViewModel) {
    val list = viewModel.hiddenSongs
    if (list.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Tidak ada lagu yang disembunyikan", color = Color.White)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(list, key = { it.id }) { song ->
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) { SongText(song.title, song.artist) }
                TextButton(onClick = { viewModel.showSong(song.id) }) {
                    Text("Tampilkan", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text,
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        color = Color.White.copy(alpha = 0.6f),
        fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(title, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
    }
}

@Composable
private fun ActionRow(title: String, detail: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(title, color = Color.White, fontSize = 16.sp)
        Text(detail, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
    }
}

@Composable
private fun ChoiceRow(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(title, color = Color.White, fontSize = 16.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp)) {
            options.forEachIndexed { index, label ->
                val shape = RoundedCornerShape(20.dp)
                TextButton(
                    onClick = { onSelect(index) },
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .then(if (index == selected) Modifier.liquidGlass(shape) else Modifier)
                ) {
                    Text(
                        label,
                        color = if (index == selected) Color.White else Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onDone: (Float) -> Unit
) {
    var temp by remember(value) { mutableFloatStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row {
            Text(title, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text("${(temp * 100).roundToInt()}%", color = Color.White.copy(alpha = 0.6f))
        }
        Slider(
            value = temp,
            onValueChange = { temp = it },
            onValueChangeFinished = { onDone(temp) },
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            )
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    detail: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = Color.White, fontSize = 16.sp)
            Text(detail, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun GlassDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(0xF01A1A22), shape)
                .liquidGlass(shape)
                .padding(24.dp),
            content = content
        )
    }
}

// Moves the lyrics of one song earlier or later.
@Composable
fun OffsetDialog(viewModel: PlayerViewModel, songId: Long, onDismiss: () -> Unit) {
    val s = viewModel.settings
    val current = s.offsets[songId] ?: 0L
    GlassDialog(onDismiss) {
        Text("Geser waktu lirik", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Plus = lirik muncul lebih cepat. Minus = lebih lambat.",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            "%+.1f detik".format(current / 1000f),
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 16.dp)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(-500L, -100L, 100L, 500L).forEach { step ->
                TextButton(
                    onClick = { s.updateOffset(songId, current + step) },
                    modifier = Modifier.liquidGlass(RoundedCornerShape(16.dp))
                ) { Text("%+.1f".format(step / 1000f), color = Color.White) }
            }
        }
        Row(Modifier.align(Alignment.End).padding(top = 8.dp)) {
            TextButton(onClick = { s.updateOffset(songId, 0L) }) {
                Text("Reset", color = Color.White.copy(alpha = 0.7f))
            }
            TextButton(onClick = onDismiss) { Text("Selesai", color = Color.White) }
        }
    }
}

// While this is on screen, Lumina may stay visible over the lock screen.
@Composable
fun LockScreenEffect(showWhenLocked: Boolean, keepScreenOn: Boolean) {
    val activity = LocalContext.current as? Activity
    DisposableEffect(activity, showWhenLocked, keepScreenOn) {
        if (Build.VERSION.SDK_INT >= 27) activity?.setShowWhenLocked(showWhenLocked)
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= 27) activity?.setShowWhenLocked(false)
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
