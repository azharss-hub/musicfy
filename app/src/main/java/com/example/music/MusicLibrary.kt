package com.example.music
 
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File
 
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val track: Int,
    val uri: Uri,
    val fileName: String,
    val folder: String,
    val added: Long = 0L
)
 
object MusicLibrary {
    fun load(context: Context): List<Song> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val songs = mutableListOf<Song>()
        context.contentResolver.query(
            collection,
            columns,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                songs += Song(
                    id = id,
                    title = cursor.getString(1) ?: "Tanpa judul",
                    artist = cursor.getString(2) ?: "Tidak diketahui",
                    album = cursor.getString(3) ?: "Tidak diketahui",
                    albumId = cursor.getLong(4),
                    track = cursor.getInt(5),
                    uri = ContentUris.withAppendedId(collection, id),
                    fileName = cursor.getString(6) ?: "",
                    folder = File(cursor.getString(7) ?: "").parent ?: "",
                    added = cursor.getLong(8)
                )
            }
        }
        return songs
    }
}
 
