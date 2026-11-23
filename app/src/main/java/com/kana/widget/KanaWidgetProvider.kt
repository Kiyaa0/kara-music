package com.kana.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.RemoteViews
import com.kana.KanaApp
import com.kana.MainActivity
import com.kana.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KanaWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val playerController = (context.applicationContext as? KanaApp)?.container?.playerController

        when (intent.action) {
            ACTION_PLAY_PAUSE -> playerController?.playPause()
            ACTION_NEXT -> playerController?.seekToNext()
            ACTION_PREV -> playerController?.seekToPrevious(forcePreviousTrack = true)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val playerController = (context.applicationContext as? KanaApp)?.container?.playerController
        val state = playerController?.uiState?.value
        updateAllWidgets(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetIds = appWidgetIds,
            title = state?.currentItemTitle,
            artist = state?.currentItemArtist,
            isPlaying = state?.isPlaying == true,
            artworkUri = state?.mediaUri
        )
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.kana.widget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.kana.widget.ACTION_NEXT"
        const val ACTION_PREV = "com.kana.widget.ACTION_PREV"

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateWidget(
            context: Context,
            title: String?,
            artist: String?,
            isPlaying: Boolean,
            artworkUri: Uri?
        ) {
            val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
            val componentName = ComponentName(context, KanaWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (appWidgetIds.isEmpty()) return

            updateAllWidgets(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetIds = appWidgetIds,
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                artworkUri = artworkUri
            )
        }

        private fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            title: String?,
            artist: String?,
            isPlaying: Boolean,
            artworkUri: Uri?
        ) {
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            // Click on widget -> Open MainActivity
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(context, 0, openAppIntent, flags)

            // Play/Pause intent
            val playPauseIntent = Intent(context, KanaWidgetProvider::class.java).apply {
                action = ACTION_PLAY_PAUSE
                `package` = context.packageName
            }
            val playPausePending = PendingIntent.getBroadcast(context, 1, playPauseIntent, flags)

            // Next intent
            val nextIntent = Intent(context, KanaWidgetProvider::class.java).apply {
                action = ACTION_NEXT
                `package` = context.packageName
            }
            val nextPending = PendingIntent.getBroadcast(context, 2, nextIntent, flags)

            // Prev intent
            val prevIntent = Intent(context, KanaWidgetProvider::class.java).apply {
                action = ACTION_PREV
                `package` = context.packageName
            }
            val prevPending = PendingIntent.getBroadcast(context, 3, prevIntent, flags)

            val displayTitle = title ?: context.getString(R.string.no_track_selected)
            val displayArtist = artist ?: context.getString(R.string.unknown_artist)
            val playIcon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play

            fun buildRemoteViews(bitmap: Bitmap?): RemoteViews {
                return RemoteViews(context.packageName, R.layout.widget_kana_player).apply {
                    setTextViewText(R.id.widget_title, displayTitle)
                    setTextViewText(R.id.widget_artist, displayArtist)
                    setImageViewResource(R.id.widget_btn_play_pause, playIcon)

                    setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_text_container, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_cover_art, openAppPendingIntent)
                    setOnClickPendingIntent(R.id.widget_btn_play_pause, playPausePending)
                    setOnClickPendingIntent(R.id.widget_btn_next, nextPending)
                    setOnClickPendingIntent(R.id.widget_btn_prev, prevPending)

                    if (bitmap != null) {
                        setImageViewBitmap(R.id.widget_cover_art, bitmap)
                    } else {
                        setImageViewResource(R.id.widget_cover_art, R.drawable.ic_music_note)
                    }
                }
            }

            val thumbnailLoader = (context.applicationContext as? KanaApp)?.container?.thumbnailLoader
            val cachedBitmap = artworkUri?.let { thumbnailLoader?.getCachedThumbnail(it, 150) }

            // Tampilkan state widget segera menggunakan bitmap cache atau default icon
            for (widgetId in appWidgetIds) {
                appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(cachedBitmap))
            }

            // Jika belum di-cache namun ada URI artwork, load thumbnail secara asinkron sekali saja
            if (cachedBitmap == null && artworkUri != null && thumbnailLoader != null) {
                widgetScope.launch {
                    val loadedBitmap = thumbnailLoader.loadThumbnail(artworkUri, 150)
                    if (loadedBitmap != null) {
                        for (widgetId in appWidgetIds) {
                            appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(loadedBitmap))
                        }
                    }
                }
            }
        }
    }
}
