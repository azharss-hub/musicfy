package com.example.music.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

// The look chosen in Setelan: background theme and glass strength.
data class Look(val theme: Int = 0, val glass: Float = 1f)

val LocalLook = compositionLocalOf { Look() }

fun Modifier.liquidGlass(shape: Shape): Modifier = composed {
    val strength = LocalLook.current.glass
    fun a(value: Float) = (value * strength).coerceIn(0f, 1f)
    this
        .clip(shape)
        .background(
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = a(0.24f)),
                    Color.White.copy(alpha = a(0.06f)),
                    Color.White.copy(alpha = a(0.14f))
                )
            )
        )
        .border(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = a(0.65f)),
                    Color.White.copy(alpha = a(0.05f)),
                    Color.White.copy(alpha = a(0.35f))
                )
            ),
            shape
        )
}

@Composable
fun GlassBackground(cover: Bitmap?, brush: Brush) {
    val look = LocalLook.current
    when (look.theme) {
        1 -> Box(Modifier.fillMaxSize().background(Color.Black))
        2 -> Box(Modifier.fillMaxSize().background(Color(0xFF1C1C1E)))
        3 -> Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF7FB8FF), Color(0xFF9B8CFF), Color(0xFFF2A7D8)))
            )
        )
        4 -> Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF2B2B30), Color(0xFF000000)))
            )
        )
        else -> {
            val soft = remember(cover) {
                cover?.let {
                    Bitmap.createScaledBitmap(
                        it.copy(Bitmap.Config.ARGB_8888, false), 24, 24, true
                    ).asImageBitmap()
                }
            }
            Box(Modifier.fillMaxSize().background(brush)) {
                if (soft != null && look.glass > 0f) {
                    Image(
                        soft,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().blur((60f * look.glass).dp),
                        contentScale = ContentScale.Crop,
                        alpha = 0.55f
                    )
                }
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
            }
        }
    }
}
