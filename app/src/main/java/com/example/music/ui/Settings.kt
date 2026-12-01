package com.example.music.ui

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel

@Composable
fun SettingsScreen(
    viewModel: PlayerViewModel,
    background: Brush,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        GlassBackground(null, background)
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.ArrowBackIosNew, "Kembali", tint = Color.White)
                }
                Text(
                    "Setelan",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::loadSongs) {
                    Icon(Icons.Rounded.Refresh, "Scan ulang", tint = Color.White)
                }
            }
            LazyColumn(Modifier.fillMaxSize()) {
                item { Header("Lirik") }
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
                item { Header("Folder musik") }
                item {
                    Text(
                        "Centang folder yang mau ditampilkan. Kalau kosong, semua folder dipakai.",
                        color = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
                items(viewModel.folders, key = { it.first }) { (folder, count) ->
                    val checked = folder in viewModel.selectedFolders
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleFolder(folder) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { viewModel.toggleFolder(folder) }
                        )
                        Column(Modifier.weight(1f)) {
                            SongText(
                                folder.substringAfterLast('/'),
                                "$count lagu • $folder"
                            )
                        }
                    }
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
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
    )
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
