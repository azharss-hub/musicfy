package com.example.music

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

class WidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val store = PlaybackStore(context)
        render(context, store.lastTitle, store.lastArtist, false, null)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action != PLAY && action != NEXT && action != PREVIOUS) return
        val pending = goAsync()
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            runCatching {
                val player = future.get()
                when (action) {
                    NEXT -> player.seekToNext()
                    PREVIOUS -> player.seekToPrevious()
                    else -> if (player.isPlaying) {
                        player.pause()
                    } else {
                        if (player.playbackState == Player.STATE_IDLE) player.prepare()
                        player.play()
                    }
                }
            }
            // Give the service time to start before disconnecting.
            Handler(Looper.getMainLooper()).postDelayed({
                MediaController.releaseFuture(future)
                pending.finish()
            }, 3000)
        }, ContextCompat.getMainExecutor(app))
    }

    companion object {
        private const val PLAY = "com.example.music.widget.PLAY"
        private const val NEXT = "com.example.music.widget.NEXT"
        private const val PREVIOUS = "com.example.music.widget.PREVIOUS"

        fun render(
            context: Context,
            title: String,
            artist: String,
            playing: Boolean,
            art: Bitmap?
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WidgetProvider::class.java))
            if (ids.isEmpty()) return

            fun action(name: String) = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, WidgetProvider::class.java).setAction(name),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val views = RemoteViews(context.packageName, R.layout.widget_lumina)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_artist, artist)
            if (art != null) {
                views.setImageViewBitmap(R.id.widget_cover, art)
            } else {
                views.setImageViewResource(R.id.widget_cover, android.R.drawable.ic_media_play)
            }
            views.setImageViewResource(
                R.id.widget_play,
                if (playing) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play
            )
            views.setOnClickPendingIntent(R.id.widget_previous, action(PREVIOUS))
            views.setOnClickPendingIntent(R.id.widget_play, action(PLAY))
            views.setOnClickPendingIntent(R.id.widget_next, action(NEXT))
            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            manager.updateAppWidget(ids, views)
        }
    }
}
