package com.example.music.ui

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

fun clearArtworkCache() {
    cache.evictAll()
}

fun songUri(mediaId: String): Uri? = mediaId.toLongOrNull()?.let {
    ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it)
}

private fun loadBitmap(context: Context, uri: Uri, size: Int): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= 29) {
        context.contentResolver.loadThumbnail(uri, Size(size, size), null)
    } else {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.embeddedPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
        } finally {
            retriever.release()
        }
    }
}.getOrNull()

@Composable
fun rememberArtwork(uri: Uri?, size: Int): Bitmap? {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(null, uri, size) {
        value = withContext(Dispatchers.IO) {
            uri?.let {
                val key = "$it@$size"
                cache.get(key) ?: loadBitmap(context, it, size)?.also { b -> cache.put(key, b) }
            }
        }
    }
    return bitmap
}

@Composable
fun Artwork(bitmap: Bitmap?, modifier: Modifier, corner: Dp = 8.dp) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Color.White.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text("♪", color = Color.White.copy(alpha = 0.6f), fontSize = 24.sp)
        }
    }
}

private val defaultColors = Color(0xFF1B3A6B) to Color(0xFF0B1426)

private fun extractColors(bitmap: Bitmap): Pair<Color, Color> {
    val palette = Palette.from(bitmap.copy(Bitmap.Config.ARGB_8888, false)).generate()
    val dominant = palette.getDominantColor(defaultColors.first.toArgb())
    val top = Color(palette.getVibrantColor(dominant))
    val bottom = Color(palette.getDarkMutedColor(dominant))
    return lerp(top, Color.Black, 0.35f) to lerp(bottom, Color.Black, 0.6f)
}

@Composable
fun rememberCoverBrush(bitmap: Bitmap?): Brush {
    val colors by produceState(defaultColors, bitmap) {
        value = bitmap?.let { withContext(Dispatchers.Default) { extractColors(it) } }
            ?: defaultColors
    }
    val top by animateColorAsState(colors.first, tween(900), label = "top")
    val bottom by animateColorAsState(colors.second, tween(900), label = "bottom")
    return Brush.verticalGradient(listOf(top, bottom))
}
