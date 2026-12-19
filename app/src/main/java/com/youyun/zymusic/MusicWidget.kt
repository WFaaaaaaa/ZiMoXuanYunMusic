package com.youyun.zymusic

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.RemoteViews

object MusicWidget {
    private val updateGeneration = java.util.concurrent.atomic.AtomicInteger(0)
    const val ACTION_TOGGLE = "com.youyun.zymusic.widget.TOGGLE"
    const val ACTION_NEXT = "com.youyun.zymusic.widget.NEXT"
    const val ACTION_PREV = "com.youyun.zymusic.widget.PREV"

    fun update(context: Context, title: String, artist: String, cover: String, playing: Boolean) {
        val generation = updateGeneration.incrementAndGet()
        runCatching {
            context.getSharedPreferences("zymusic", Context.MODE_PRIVATE).edit()
                .putString("widget_title", title)
                .putString("widget_artist", artist)
                .putString("widget_cover", cover)
                .putBoolean("widget_playing", playing)
                .apply()
            val manager = AppWidgetManager.getInstance(context)
            val targets = widgetTargets(context, manager)
            if (targets.isEmpty()) return
            val bitmap = if (cover.isNotBlank()) ImageCache.cached(cover) else null
            targets.forEach { (id, layout) ->
                manager.updateAppWidget(id, buildViews(context, title, artist, playing, bitmap, layout))
            }
            if (cover.isNotBlank() && bitmap == null) {
                Thread {
                    val loaded = runCatching { ImageCache.load(context.applicationContext, cover) }.getOrNull()
                    if (loaded != null && generation == updateGeneration.get()) {
                        val scaled = scaleBitmap(loaded)
                        targets.forEach { (id, layout) ->
                            manager.updateAppWidget(id, buildViews(context, title, artist, playing, scaled, layout))
                        }
                    }
                }.start()
            }
        }
    }

    fun refreshFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        update(
            context,
            prefs.getString("widget_title", "") ?: "",
            prefs.getString("widget_artist", "") ?: "",
            prefs.getString("widget_cover", "") ?: "",
            prefs.getBoolean("widget_playing", false)
        )
    }

    private fun scaleBitmap(bitmap: Bitmap): Bitmap {
        val max = 256
        if (bitmap.width <= max && bitmap.height <= max) return bitmap
        val scale = max.toFloat() / maxOf(bitmap.width, bitmap.height)
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MusicWidgetProvider::class.java).setAction(action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    fun widgetTargets(context: Context, manager: AppWidgetManager): List<Pair<Int, Int>> {
        val providers = listOf(
            MusicWidgetProvider::class.java to R.layout.widget_music,
            MusicWidget2x2Provider::class.java to R.layout.widget_music_2x2,
            MusicWidget4x1Provider::class.java to R.layout.widget_music_4x1,
            MusicWidget4x2Provider::class.java to R.layout.widget_music_4x2,
            MusicWidget4x4Provider::class.java to R.layout.widget_music_4x4
        )
        return providers.flatMap { (cls, layout) ->
            manager.getAppWidgetIds(ComponentName(context, cls)).map { it to layout }
        }
    }

    fun buildViews(
        context: Context,
        title: String,
        artist: String,
        playing: Boolean,
        cover: Bitmap?,
        layout: Int = R.layout.widget_music
    ): RemoteViews {
        val views = RemoteViews(context.packageName, layout)
        val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        val monet = prefs.getBoolean("monet_enabled", false) && Build.VERSION.SDK_INT >= 31
        if (false && monet) {
            runCatching {
                val ink = context.getColor(android.R.color.system_neutral1_900)
                val muted = context.getColor(android.R.color.system_neutral2_600)
                val accent = context.getColor(android.R.color.system_accent1_600)
                val bg = context.getColor(android.R.color.system_accent1_50)
                val btnBg = context.getColor(android.R.color.system_accent1_100)
                views.setTextColor(R.id.widget_title, ink)
                views.setTextColor(R.id.widget_artist, muted)
                views.setInt(R.id.widget_root, "setBackgroundColor", bg)
                listOf(R.id.widget_prev, R.id.widget_toggle, R.id.widget_next).forEach { id ->
                    views.setInt(id, "setBackgroundColor", btnBg)
                }
                views.setInt(R.id.widget_prev, "setColorFilter", ink)
                views.setInt(R.id.widget_toggle, "setColorFilter", accent)
                views.setInt(R.id.widget_next, "setColorFilter", ink)
            }
        }
        views.setTextViewText(R.id.widget_title, title.ifBlank { "ZYMusic" })
        views.setTextViewText(R.id.widget_artist, artist.ifBlank { "点开开始听歌" })
        views.setImageViewResource(
            R.id.widget_toggle,
            if (playing) R.drawable.ic_player_pause else R.drawable.ic_player_play
        )
        if (cover != null) {
            views.setImageViewBitmap(R.id.widget_cover, scaleBitmap(cover))
            runCatching { views.setImageViewBitmap(R.id.widget_bg_image, scaleBitmap(cover)) }
        } else {
            views.setImageViewResource(R.id.widget_cover, R.drawable.app_icon)
            runCatching { views.setImageViewResource(R.id.widget_bg_image, R.drawable.app_icon) }
        }
        val openIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val openFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(context, 100, openIntent, openFlags)
        )
        views.setOnClickPendingIntent(R.id.widget_toggle, actionIntent(context, ACTION_TOGGLE, 101))
        views.setOnClickPendingIntent(R.id.widget_next, actionIntent(context, ACTION_NEXT, 102))
        views.setOnClickPendingIntent(R.id.widget_prev, actionIntent(context, ACTION_PREV, 103))
        return views
    }
}

open class MusicWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        MusicWidget.refreshFromPrefs(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val command = when (intent.action) {
            MusicWidget.ACTION_TOGGLE -> PlaybackService.ACTION_WIDGET_TOGGLE
            MusicWidget.ACTION_NEXT -> PlaybackService.ACTION_NEXT
            MusicWidget.ACTION_PREV -> PlaybackService.ACTION_PREV
            else -> null
        } ?: return
        val handler = PlaybackService.commandHandler
        if (handler != null) {
            handler.invoke(command, 0L)
        } else {
            val open = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            runCatching { context.startActivity(open) }
        }
    }
}

class MusicWidget2x2Provider : MusicWidgetProvider()
class MusicWidget4x1Provider : MusicWidgetProvider()
class MusicWidget4x2Provider : MusicWidgetProvider()
class MusicWidget4x4Provider : MusicWidgetProvider()
