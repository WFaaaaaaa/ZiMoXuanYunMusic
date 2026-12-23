package com.youyun.zymusic

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer

object VideoImport {
    fun extractFromUri(context: Context, uri: Uri): LocalSong? {
        val name = queryName(context, uri).substringBeforeLast('.').ifBlank { "视频导入" }
        val dir = File(context.filesDir, "video_import").apply { mkdirs() }
        val out = File(dir, name.replace(Regex("[\\\\/:*?\"<>|]"), "_") + "_" + System.currentTimeMillis() + ".m4a")
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            return mux(extractor, out, name)
        } catch (e: Exception) {
            out.delete(); return null
        } finally { extractor.release() }
    }

    fun extractFromLink(context: Context, link: String): LocalSong? {
        val url = when {
            Douyin.isDouyinLink(link) -> Douyin.fetchTracks(link).firstOrNull()?.let {
                runCatching { Douyin.playUrl(it.extraId).first }.getOrNull()
            }
            link.contains("bilibili.com") || link.contains("b23.tv") -> {
                val track = runCatching { Bilibili.fetchTracks(link).firstOrNull() }.getOrNull()
                track?.let { runCatching { Bilibili.playUrl(it.extraId).first }.getOrNull() }
            }
            else -> link.trim()
        } ?: return null
        val dir = File(context.filesDir, "video_import").apply { mkdirs() }
        val tmp = File(dir, "dl_" + System.currentTimeMillis() + ".mp4")
        try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            conn.setRequestProperty("Referer", "https://www.bilibili.com/")
            conn.connectTimeout = 15000; conn.readTimeout = 60000
            conn.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            if (tmp.length() == 0L) return null
            val title = url.substringAfterLast('/').substringBefore('?').substringBeforeLast('.').ifBlank { "视频导入" }
            val out = File(dir, title.replace(Regex("[\\\\/:*?\"<>|]"), "_") + "_" + System.currentTimeMillis() + ".m4a")
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(tmp.absolutePath)
                return mux(extractor, out, title) ?: run {
                    // 已是纯音频流，直接改名保留
                    val audio = File(dir, out.name)
                    tmp.copyTo(audio, overwrite = true)
                    LocalSong(System.currentTimeMillis(), title, "视频导入", "", 0L, Uri.fromFile(audio), "video_import", System.currentTimeMillis() / 1000)
                }
            } finally { extractor.release() }
        } catch (e: Exception) {
            return null
        } finally { tmp.delete() }
    }

    private fun mux(extractor: MediaExtractor, out: File, title: String): LocalSong? {
        var audioTrack = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) { audioTrack = i; format = f; break }
        }
        if (audioTrack < 0 || format == null) return null
        extractor.selectTrack(audioTrack)
        val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            val trackIndex = muxer.addTrack(format)
            muxer.start()
            val buffer = ByteBuffer.allocate(1024 * 1024)
            val info = android.media.MediaCodec.BufferInfo()
            while (true) {
                val size = extractor.readSampleData(buffer, 0)
                if (size < 0) break
                info.offset = 0; info.size = size
                info.presentationTimeUs = extractor.sampleTime
                info.flags = extractor.sampleFlags
                muxer.writeSampleData(trackIndex, buffer, info)
                extractor.advance()
            }
            muxer.stop()
        } catch (e: Exception) {
            runCatching { muxer.stop() }; out.delete(); return null
        } finally { muxer.release() }
        val duration = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) / 1000 else 0L
        return LocalSong(System.currentTimeMillis(), title, "视频导入", "", duration, Uri.fromFile(out), "video_import", System.currentTimeMillis() / 1000)
    }

    private fun queryName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: ""
        }
        return uri.lastPathSegment ?: ""
    }
}
