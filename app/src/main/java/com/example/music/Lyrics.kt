package com.example.music

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document

data class LyricWord(val time: Long, val text: String)

data class LyricLine(val time: Long, val text: String, val words: List<LyricWord>)

object Lyrics {
    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?\]""")
    private val wordTag = Regex("""<(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?>""")
    private val offsetTag = Regex("""\[offset:\s*([+-]?\d+)\]""", RegexOption.IGNORE_CASE)

    fun load(context: Context, folder: Uri, song: Song): List<LyricLine> =
    load(context, folder, song.fileName, song.artist, song.title)

fun load(context: Context, folder: Uri, fileName: String,
         artist: String, title: String): List<LyricLine> {
    val files = index(context, folder)
    val names = listOf(
        fileName.substringBeforeLast('.'),
        "$artist - $title",
        title
    )
        val file = names.firstNotNullOfOrNull { files[it.trim().lowercase()] }
            ?: return emptyList()
        val text = context.contentResolver.openInputStream(file)
            ?.use { it.readBytes().decodeToString() }
            ?: return emptyList()
        return parse(text)
    }

    private fun index(context: Context, tree: Uri): Map<String, Uri> {
        val result = mutableMapOf<String, Uri>()
        fun scan(folderId: String, depth: Int) {
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folderId)
            val columns = arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE
            )
            context.contentResolver.query(children, columns, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0)
                    val name = cursor.getString(1) ?: continue
                    if (cursor.getString(2) == Document.MIME_TYPE_DIR) {
                        if (depth < 3) scan(id, depth + 1)
                    } else if (name.endsWith(".lrc", ignoreCase = true)) {
                        result[name.dropLast(4).trim().lowercase()] =
                            DocumentsContract.buildDocumentUriUsingTree(tree, id)
                    }
                }
            }
        }
        scan(DocumentsContract.getTreeDocumentId(tree), 0)
        return result
    }

    private fun parse(content: String): List<LyricLine> {
        val offset = offsetTag.find(content)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        return content.lines().flatMap { line ->
            val body = line.replace(timeTag, "").trim()
            timeTag.findAll(line).map { tag ->
                val start = toMillis(tag) - offset
                LyricLine(start, body.replace(wordTag, ""), parseWords(body, start, offset))
            }.toList()
        }.sortedBy { it.time }
    }

    private fun parseWords(body: String, lineStart: Long, offset: Long): List<LyricWord> {
        val tags = wordTag.findAll(body).toList()
        if (tags.isEmpty()) return emptyList()
        val words = mutableListOf<LyricWord>()
        var time = lineStart
        var from = 0
        for (tag in tags) {
            val text = body.substring(from, tag.range.first)
            if (text.isNotEmpty()) words += LyricWord(time, text)
            time = toMillis(tag) - offset
            from = tag.range.last + 1
        }
        val tail = body.substring(from)
        if (tail.isNotEmpty()) words += LyricWord(time, tail)
        return words
    }

    private fun toMillis(tag: MatchResult): Long {
        val (minutes, seconds, fraction) = tag.destructured
        return (minutes.toLong() * 60 + seconds.toLong()) * 1000 +
            fraction.padEnd(3, '0').toLong()
    }
}
