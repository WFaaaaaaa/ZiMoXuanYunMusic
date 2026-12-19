package com.youyun.zymusic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object AppContextHolder {
    lateinit var context: Context
}

object ImageCache {
    private val memory = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun cached(url: String): Bitmap? = memory.get(url)

    fun load(context: Context, url: String): Bitmap? {
        if (url.isBlank()) return null
        memory.get(url)?.let { return it }
        return runCatching {
            val dir = File(context.cacheDir, "image_cache").apply { mkdirs() }
            val name = MessageDigest.getInstance("MD5").digest(url.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
            val file = File(dir, name)
            val bytes = if (file.exists() && file.length() > 0) {
                file.readBytes()
            } else {
                val target = if (url.contains("music.126.net") && !url.contains("param=")) {
                    url + if (url.contains("?")) "&param=600y600" else "?param=600y600"
                } else url
                val conn = URL(target).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("Referer", "https://music.163.com/")
                conn.inputStream.use { it.readBytes() }.also { runCatching { file.writeBytes(it) } }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 800 || bounds.outHeight / sample > 800) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        }.getOrNull()?.also { memory.put(url, it) }
    }
}
