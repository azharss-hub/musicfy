package com.example.music.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.PlayerViewModel
import com.example.music.Playlist
import com.example.music.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val tabs = listOf("Lagu", "Album", "Artis", "Favorit", "Playlist")

@Composable
fun LibraryScreen(viewModel: PlayerViewModel, granted: Boolean, onAskPermission: () -> Unit) {
    val settings = viewModel.settings
    CompositionLocalProvider(LocalLook provides Look(settings.theme, settings.glass)) {
        LibraryContent(viewModel, granted, onAskPermission)
    }
}

@Composable
private fun LibraryContent(viewModel: PlayerViewModel, granted: Boolean, onAskPermission: () -> Unit) {
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(0) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    var arranging by remember { mutableStateOf(false) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val openPlaylist =
        if (page == 2 && tab == 4) viewModel.playlists.find { it.id.toString() == openKey } else null
    val cover = rememberArtwork(viewModel.current?.let { songUri(it.mediaId) }, 800)
    val background = rememberCoverBrush(cover)
    val onMore: (Song) -> Unit = { menuSong = it }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = openKey?.toLongOrNull()
        if (uri != null && target != null) viewModel.setPlaylistImage(target, uri)
    }

    BackHandler(enabled = page != 0) { page = 0 }
    BackHandler(enabled = page == 2 && openKey != null) {
        openKey = null
        arranging = false
    }
    BackHandler(enabled = page == 1 && query.isNotEmpty()) { query = "" }

    Box(Modifier.fillMaxSize()) {
        GlassBackground(cover, background)
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "page"
                ) { current ->
                    when (current) {
                        0 -> HomePage(
                            viewModel, granted, onAskPermission, onMore,
                            onSettings = { showSettings = true },
                            onStats = { showStats = true }
                        )
                        1 -> SearchPage(viewModel, query, { query = it }, onMore)
                        else -> Column(Modifier.fillMaxSize()) {
                            PageTitle("Pustaka")
                            Row(
                                Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                tabs.forEachIndexed { index, label ->
                                    val shape = RoundedCornerShape(20.dp)
                                    TextButton(
                                        onClick = {
                                            tab = index
                                            openKey = null
                                            arranging = false
                                        },
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .then(
                                                if (tab == index) Modifier.liquidGlass(shape)
                                                else Modifier
                                            )
                                    ) { Text(label, color = Color.White) }
                                }
                            }
                            Box(
                                Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                val key = openKey
                                when {
                                    !granted -> Button(onClick = onAskPermission) {
                                        Text("Izinkan akses musik")
                                    }
                                    tab == 0 -> SongList(
                                        viewModel, viewModel.songs, "Belum ada lagu", onMore
                                    )
                                    tab == 1 && key == null -> AlbumGrid(viewModel) { openKey = it }
                                    tab == 1 -> {
                                        val list = viewModel.songs
                                            .filter { it.albumId.toString() == key }
                                            .sortedBy { it.track }
                                        Detail(list.firstOrNull()?.album ?: "Album", { openKey = null }) {
                                            SongList(viewModel, list, "Album kosong", onMore)
                                        }
                                    }
                                    tab == 2 && key == null -> ArtistList(viewModel) { openKey = it }
                                    tab == 2 -> Detail(key ?: "", { openKey = null }) {
                                        SongList(
                                            viewModel,
                                            viewModel.songs.filter { it.artist == key },
                                            "Belum ada lagu",
                                            onMore
                                        )
                                    }
                                    tab == 3 -> SongList(
                                        viewModel, viewModel.favoriteSongs(), "Belum ada favorit", onMore
                                    )
                                    openPlaylist == null -> PlaylistList(viewModel) { openKey = it }
                                    else -> {
                                        var confirmDelete by remember { mutableStateOf(false) }
                                        Detail(
                                            openPlaylist.name,
                                            {
                                                openKey = null
                                                arranging = false
                                            },
                                            action = {
                                                IconButton(onClick = {
                                                    imagePicker.launch(
                                                        PickVisualMediaRequest(
                                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                                        )
                                                    )
                                                }) {
                                                    Icon(Icons.Rounded.Image, "Ganti gambar", tint = Color.White)
                                                }
                                                IconButton(onClick = { arranging = !arranging }) {
                                                    Icon(
                                                        if (arranging) Icons.Rounded.Check
                                                        else Icons.Rounded.SwapVert,
                                                        "Atur urutan",
                                                        tint = Color.White
                                                    )
                                                }
                                                IconButton(onClick = { confirmDelete = true }) {
                                                    Icon(Icons.Rounded.Delete, "Hapus playlist", tint = Color.White)
                                                }
                                            }
                                        ) {
                                            val list = viewModel.songsIn(openPlaylist)
                                            if (arranging) {
                                                ArrangeList(viewModel, openPlaylist.id, list)
                                            } else {
                                                PlaylistCover(
                                                    viewModel,
                                                    openPlaylist,
                                                    Modifier.padding(start = 20.dp, bottom = 4.dp).size(140.dp)
                                                )
                                                SongList(viewModel, list, "Playlist masih kosong", onMore)
                                            }
                                        }
                                        if (confirmDelete) {
                                            AlertDialog(
                                                onDismissRequest = { confirmDelete = false },
                                                title = { Text("Hapus ${openPlaylist.name}?") },
                                                confirmButton = {
                                                    TextButton(onClick = {
                                                        viewModel.deletePlaylist(openPlaylist.id)
                                                        openKey = null
                                                    }) { Text("Hapus") }
                                                },
                                                dismissButton = {
                                                    TextButton(onClick = { confirmDelete = false }) {
                                                        Text("Batal")
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            viewModel.current?.let { item ->
                MiniPlayer(viewModel, item.mediaMetadata.title?.toString() ?: "",
                    item.mediaMetadata.artist?.toString() ?: "", cover) { showPlayer = true }
            }
            TabBar(page) {
                page = it
                openKey = null
                arranging = false
            }
        }
        if (showSettings) {
            SettingsScreen(viewModel, background, onClose = { showSettings = false })
        }
        if (showStats) {
            StatsScreen(viewModel, background, onClose = { showStats = false })
        }
        AnimatedVisibility(
            visible = showPlayer && viewModel.current != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            PlayerScreen(viewModel, cover, background, onMore, onClose = { showPlayer = false })
        }
        menuSong?.let { song ->
            SongMenu(
                viewModel,
                song,
                playlist = if (!showPlayer && page == 2) openPlaylist else null,
                onDismiss = { menuSong = null }
            )
        }
    }
}

@Composable
private fun PageTitle(text: String, action: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        action()
    }
}

@Composable
private fun HomePage(
    viewModel: PlayerViewModel,
    granted: Boolean,
    onAskPermission: () -> Unit,
    onMore: (Song) -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit
) {
    var open by rememberSaveable { mutableStateOf(-1) }
    BackHandler(enabled = open >= 0) { open = -1 }
    val songs = viewModel.songs

    if (open >= 0) {
        val title = listOf("Riwayat", "Baru ditambahkan", "Terbanyak diputar")[open]
        val list = when (open) {
            0 -> viewModel.recentSongs()
            1 -> songs.sortedByDescending { it.added }
            else -> songs
                .filter { (viewModel.stats.songPlays[it.id.toString()] ?: 0L) > 0L }
                .sortedByDescending { viewModel.stats.songPlays[it.id.toString()] ?: 0L }
        }
        Column(Modifier.fillMaxSize()) {
            Detail(title, { open = -1 }) {
                SongList(viewModel, list, "Belum ada data", onMore)
            }
        }
        return
    }

    var seed by rememberSaveable { mutableStateOf(0) }
    val picks = remember(songs.size, seed) {
        songs.shuffled(java.util.Random(seed.toLong() + 7)).take(7)
    }
    val artists = remember(songs.size) {
        songs.groupBy { it.artist }.entries.sortedByDescending { it.value.size }.take(10)
    }
    val favorites = viewModel.favoriteSongs().take(12)
    val hour = java.time.LocalTime.now().hour
    val greeting = when {
        hour < 11 -> "Selamat pagi,"
        hour < 15 -> "Selamat siang,"
        hour < 18 -> "Selamat sore,"
        else -> "Selamat malam,"
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.AccountCircle,
                    null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(52.dp)
                )
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(greeting, color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
                    Text("Lumina", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onStats) {
                    Icon(Icons.Rounded.BarChart, "Statistik", tint = Color.White)
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Rounded.Settings, "Setelan", tint = Color.White)
                }
            }
        }
        if (!granted) {
            item {
                Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Button(onClick = onAskPermission) { Text("Izinkan akses musik") }
                }
            }
        } else if (songs.isEmpty()) {
            item { Text("Belum ada lagu", color = Color.White, modifier = Modifier.padding(20.dp)) }
        } else {
            item {
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        QuickCard(Icons.Rounded.History, "Riwayat", Modifier.weight(1f)) { open = 0 }
                        QuickCard(Icons.Rounded.LibraryAdd, "Baru ditambahkan", Modifier.weight(1f)) { open = 1 }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        QuickCard(Icons.Rounded.TrendingUp, "Terbanyak diputar", Modifier.weight(1f)) { open = 2 }
                        QuickCard(Icons.Rounded.Shuffle, "Acak", Modifier.weight(1f)) {
                            viewModel.playShuffled(songs)
                        }
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 28.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Saran",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { seed++ }) {
                        Icon(Icons.Rounded.Refresh, "Segarkan", tint = Color.White)
                    }
                }
            }
            if (picks.size >= 3) {
                item {
                    Column(
                        Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().height(190.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier
                                    .weight(1.2f)
                                    .fillMaxHeight()
                                    .liquidGlass(RoundedCornerShape(24.dp))
                                    .clickable { viewModel.playShuffled(picks) }
                                    .padding(20.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    "Mix\nBaru",
                                    color = Color.White,
                                    fontSize = 34.sp,
                                    lineHeight = 40.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(
                                Modifier.weight(0.9f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                picks.take(2).forEachIndexed { i, song ->
                                    Artwork(
                                        rememberArtwork(song.uri, 300),
                                        Modifier.weight(1f).fillMaxWidth().clickable {
                                            viewModel.play(picks, i)
                                        },
                                        corner = 20.dp
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            picks.drop(2).forEachIndexed { i, song ->
                                Artwork(
                                    rememberArtwork(song.uri, 300),
                                    Modifier.weight(1f).aspectRatio(1f).clickable {
                                        viewModel.play(picks, i + 2)
                                    },
                                    corner = 18.dp
                                )
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "Artis",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 12.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(artists, key = { it.key }) { entry ->
                        Column(
                            Modifier.width(120.dp).clickable { viewModel.playInOrder(entry.value) },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Artwork(
                                rememberArtwork(entry.value.first().uri, 300),
                                Modifier.size(120.dp),
                                corner = 60.dp
                            )
                            Text(
                                entry.key,
                                color = Color.White,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
            item { CoverRow("Favorit", favorites, viewModel) }
        }
    }
}

@Composable
private fun QuickCard(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(68.dp)
            .liquidGlass(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(24.dp))
        Text(
            label,
            color = Color.White,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
private fun CoverRow(title: String, list: List<Song>, viewModel: PlayerViewModel) {
    if (list.isEmpty()) return
    Column(Modifier.padding(top = 16.dp)) {
        Text(
            title,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(list, key = { _, song -> song.id }) { index, song ->
                Column(
                    Modifier
                        .width(144.dp)
                        .clickable { viewModel.play(list, index) }
                ) {
                    Artwork(
                        rememberArtwork(song.uri, 400),
                        Modifier.size(144.dp),
                        corner = 16.dp
                    )
                    Column(Modifier.padding(top = 8.dp)) {
                        SongText(song.title, song.artist)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchPage(
    viewModel: PlayerViewModel,
    query: String,
    onQuery: (String) -> Unit,
    onMore: (Song) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        PageTitle("Cari")
        TextField(
            value = query,
            onValueChange = onQuery,
            placeholder = { Text("Lagu, artis, album") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) {
                        Icon(Icons.Rounded.Close, "Hapus pencarian")
                    }
                }
            },
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .liquidGlass(RoundedCornerShape(24.dp))
        )
        val term = query.trim()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (term.isEmpty()) {
                Text(
                    "Cari dari semua lagumu",
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                val found = viewModel.songs.filter {
                    it.title.contains(term, ignoreCase = true) ||
                        it.artist.contains(term, ignoreCase = true) ||
                        it.album.contains(term, ignoreCase = true)
                }
                SongList(viewModel, found, "Tidak ketemu", onMore)
            }
        }
    }
}

@Composable
private fun MiniPlayer(
    viewModel: PlayerViewModel,
    title: String,
    artist: String,
    cover: Bitmap?,
    onOpen: () -> Unit
) {
    Row(
        Modifier
            .padding(start = 12.dp, end = 12.dp, top = 8.dp)
            .fillMaxWidth()
            .liquidGlass(RoundedCornerShape(24.dp))
            .clickable { onOpen() }
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Artwork(cover, Modifier.size(44.dp), corner = 12.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) { SongText(title, artist) }
        IconButton(onClick = viewModel::togglePlay) {
            Icon(
                if (viewModel.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                "Putar atau jeda",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
        IconButton(onClick = viewModel::next) {
            Icon(
                Icons.Rounded.SkipNext,
                "Berikutnya",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

private class TabItem(val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    TabItem("Beranda", Icons.Rounded.Home),
    TabItem("Cari", Icons.Rounded.Search),
    TabItem("Pustaka", Icons.Rounded.LibraryMusic)
)

@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .liquidGlass(CircleShape)
                .padding(4.dp)
        ) {
            bottomTabs.forEachIndexed { index, item ->
                val on = index == selected
                val glow by animateFloatAsState(if (on) 0.24f else 0f, tween(250), label = "glow")
                val pop by animateFloatAsState(
                    if (on) 1.15f else 1f,
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "pop"
                )
                val tint by animateColorAsState(
                    if (on) Color.White else Color.White.copy(alpha = 0.6f),
                    tween(250),
                    label = "tint"
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = glow))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        item.icon,
                        item.label,
                        tint = tint,
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            scaleX = pop
                            scaleY = pop
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Detail(
    title: String,
    onBack: () -> Unit,
    action: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBackIosNew, "Kembali", tint = Color.White)
            }
            Text(
                title,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            action()
        }
        content()
    }
}

@Composable
private fun AlbumGrid(viewModel: PlayerViewModel, onOpen: (String) -> Unit) {
    val albums = remember(viewModel.songs) {
        viewModel.songs.groupBy { it.albumId }.values
            .sortedBy { it.first().album.lowercase() }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(albums, key = { it.first().albumId }) { list ->
            val first = list.first()
            Column(Modifier.clickable { onOpen(first.albumId.toString()) }) {
                Artwork(
                    rememberArtwork(first.uri, 400),
                    Modifier.fillMaxWidth().aspectRatio(1f),
                    corner = 16.dp
                )
                SongText(first.album, first.artist)
            }
        }
    }
}

@Composable
private fun ArtistList(viewModel: PlayerViewModel, onOpen: (String) -> Unit) {
    val artists = remember(viewModel.songs) {
        viewModel.songs.groupBy { it.artist }.toList().sortedBy { it.first.lowercase() }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(artists, key = { it.first }) { (artist, list) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(artist) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Artwork(rememberArtwork(list.first().uri, 160), Modifier.size(56.dp), corner = 28.dp)
                Column(Modifier.padding(start = 14.dp)) {
                    SongText(artist, "${list.size} lagu")
                }
            }
        }
    }
}

@Composable
private fun PlaylistList(viewModel: PlayerViewModel, onOpen: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            GlassButton(
                Icons.Rounded.Add,
                "Playlist baru",
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            ) { creating = true }
        }
        items(viewModel.playlists, key = { it.id }) { playlist ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(playlist.id.toString()) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlaylistCover(viewModel, playlist, Modifier.size(60.dp))
                Column(Modifier.padding(start = 14.dp)) {
                    SongText(playlist.name, "${playlist.songIds.size} lagu")
                }
            }
        }
    }
    if (creating) {
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Playlist baru") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.createPlaylist(name)
                        name = ""
                        creating = false
                    }
                ) { Text("Buat") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Batal") } }
        )
    }
}

// The custom picture if there is one, otherwise the first song's cover.
@Composable
private fun PlaylistCover(viewModel: PlayerViewModel, playlist: Playlist, modifier: Modifier) {
    val custom = rememberImageFile(playlist.image)
    val first = rememberArtwork(viewModel.songsIn(playlist).firstOrNull()?.uri, 400)
    Artwork(if (playlist.image != null) custom else first, modifier, corner = 14.dp)
}

@Composable
private fun ArrangeList(viewModel: PlayerViewModel, playlistId: Long, songs: List<Song>) {
    ReorderList(
        items = songs,
        keyOf = { it.id },
        onMove = { from, to -> viewModel.reorderPlaylist(playlistId, from, to) }
    ) { song, _, handle ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Artwork(rememberArtwork(song.uri, 160), Modifier.size(48.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                SongText(song.title, song.artist)
            }
            Icon(
                Icons.Rounded.DragHandle,
                "Geser",
                tint = Color.White,
                modifier = handle.size(44.dp).padding(10.dp)
            )
        }
    }
}

@Composable
private fun rememberImageFile(path: String?): Bitmap? {
    val bitmap by produceState<Bitmap?>(null, path) {
        value = withContext(Dispatchers.IO) { path?.let { BitmapFactory.decodeFile(it) } }
    }
    return bitmap
}
