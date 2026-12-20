package com.youyun.zymusic

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream

object AudioTags {
    fun embed(
        context: Context,
        uri: Uri,
        title: String,
        artist: String,
        album: String,
        coverBytes: ByteArray?,
        lyricsLrc: String
    ): Long {
        val resolver = context.contentResolver
        val original = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return -1L
        if (original.isEmpty()) return -1L
        val tagged = tag(original, title, artist, album, coverBytes, lyricsLrc) ?: return -1L
        if (tagged.size < original.size / 2) return -1L
        resolver.openOutputStream(uri, "wt")?.use { it.write(tagged) } ?: return -1L
        return tagged.size.toLong()
    }

    fun tag(
        data: ByteArray,
        title: String,
        artist: String,
        album: String,
        coverBytes: ByteArray?,
        lyricsLrc: String
    ): ByteArray? = when {
        isFlac(data) -> tagFlac(data, title, artist, album, coverBytes, lyricsLrc)
        isMp3(data) -> tagMp3(data, title, artist, album, coverBytes, lyricsLrc)
        else -> null
    }

    private fun isFlac(data: ByteArray): Boolean =
        data.size > 4 && data[0] == 'f'.code.toByte() && data[1] == 'L'.code.toByte() &&
            data[2] == 'a'.code.toByte() && data[3] == 'C'.code.toByte()

    private fun isMp3(data: ByteArray): Boolean {
        if (data.size > 3 && data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '3'.code.toByte()) return true
        var i = 0
        while (i + 1 < data.size && i < 4096) {
            if (data[i] == 0xFF.toByte() && (data[i + 1].toInt() and 0xE0) == 0xE0) return true
            i++
        }
        return false
    }

    private fun imageMime(bytes: ByteArray): String = when {
        bytes.size > 8 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() -> "image/png"
        bytes.size > 6 && bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() -> "image/gif"
        bytes.size > 12 && bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() -> "image/webp"
        else -> "image/jpeg"
    }

    private fun tagMp3(
        data: ByteArray,
        title: String,
        artist: String,
        album: String,
        coverBytes: ByteArray?,
        lyricsLrc: String
    ): ByteArray {
        var audioStart = 0
        if (data.size > 10 && data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '3'.code.toByte()) {
            val size = ((data[6].toInt() and 0x7F) shl 21) or ((data[7].toInt() and 0x7F) shl 14) or
                ((data[8].toInt() and 0x7F) shl 7) or (data[9].toInt() and 0x7F)
            audioStart = 10 + size + if ((data[5].toInt() and 0x10) != 0) 10 else 0
            if (audioStart < 0 || audioStart > data.size) audioStart = 0
        }
        var audioEnd = data.size
        if (data.size > 128 && data[data.size - 128] == 'T'.code.toByte() &&
            data[data.size - 127] == 'A'.code.toByte() && data[data.size - 126] == 'G'.code.toByte()
        ) {
            audioEnd = data.size - 128
        }
        val frames = ByteArrayOutputStream()
        fun textFrame(id: String, value: String) {
            if (value.isBlank()) return
            val body = ByteArrayOutputStream()
            body.write(1)
            body.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
            body.write(value.toByteArray(Charsets.UTF_16LE))
            body.write(byteArrayOf(0, 0))
            writeFrame(frames, id, body.toByteArray())
        }
        textFrame("TIT2", title)
        textFrame("TPE1", artist)
        textFrame("TALB", album)
        if (lyricsLrc.isNotBlank()) {
            val body = ByteArrayOutputStream()
            body.write(1)
            body.write("chi".toByteArray(Charsets.US_ASCII))
            body.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0, 0))
            body.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
            body.write(lyricsLrc.toByteArray(Charsets.UTF_16LE))
            body.write(byteArrayOf(0, 0))
            writeFrame(frames, "USLT", body.toByteArray())
        }
        if (coverBytes != null && coverBytes.isNotEmpty()) {
            val body = ByteArrayOutputStream()
            body.write(0)
            body.write(imageMime(coverBytes).toByteArray(Charsets.US_ASCII))
            body.write(0)
            body.write(3)
            body.write(0)
            body.write(coverBytes)
            writeFrame(frames, "APIC", body.toByteArray())
        }
        val frameBytes = frames.toByteArray()
        val out = ByteArrayOutputStream()
        out.write("ID3".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(3, 0, 0))
        out.write(
            byteArrayOf(
                ((frameBytes.size shr 21) and 0x7F).toByte(),
                ((frameBytes.size shr 14) and 0x7F).toByte(),
                ((frameBytes.size shr 7) and 0x7F).toByte(),
                (frameBytes.size and 0x7F).toByte()
            )
        )
        out.write(frameBytes)
        if (audioEnd > audioStart) out.write(data, audioStart, audioEnd - audioStart)
        return out.toByteArray()
    }

    private fun writeFrame(out: ByteArrayOutputStream, id: String, body: ByteArray) {
        out.write(id.toByteArray(Charsets.US_ASCII))
        out.write(
            byteArrayOf(
                ((body.size shr 24) and 0xFF).toByte(),
                ((body.size shr 16) and 0xFF).toByte(),
                ((body.size shr 8) and 0xFF).toByte(),
                (body.size and 0xFF).toByte(),
                0, 0
            )
        )
        out.write(body)
    }

    private fun tagFlac(
        data: ByteArray,
        title: String,
        artist: String,
        album: String,
        coverBytes: ByteArray?,
        lyricsLrc: String
    ): ByteArray? {
        if (data.size < 8) return null
        val kept = mutableListOf<Pair<Int, ByteArray>>()
        var pos = 4
        var last = false
        while (!last) {
            if (pos + 4 > data.size) return null
            val header = data[pos].toInt() and 0xFF
            last = (header and 0x80) != 0
            val type = header and 0x7F
            val length = ((data[pos + 1].toInt() and 0xFF) shl 16) or
                ((data[pos + 2].toInt() and 0xFF) shl 8) or (data[pos + 3].toInt() and 0xFF)
            if (pos + 4 + length > data.size) return null
            if (type != 4 && type != 6 && type != 1) {
                kept.add(type to data.copyOfRange(pos + 4, pos + 4 + length))
            }
            pos += 4 + length
        }
        val audio = data.copyOfRange(pos, data.size)
        val comments = mutableListOf<String>()
        if (title.isNotBlank()) comments.add("TITLE=$title")
        if (artist.isNotBlank()) comments.add("ARTIST=$artist")
        if (album.isNotBlank()) comments.add("ALBUM=$album")
        if (lyricsLrc.isNotBlank()) comments.add("LYRICS=$lyricsLrc")
        val blocks = mutableListOf<Pair<Int, ByteArray>>()
        blocks.addAll(kept)
        if (comments.isNotEmpty()) blocks.add(4 to vorbisComment(comments))
        if (coverBytes != null && coverBytes.isNotEmpty()) blocks.add(6 to flacPicture(coverBytes))
        val out = ByteArrayOutputStream()
        out.write("fLaC".toByteArray(Charsets.US_ASCII))
        blocks.forEachIndexed { index, (type, body) ->
            val header = (if (index == blocks.lastIndex) 0x80 else 0) or type
            out.write(header)
            out.write(
                byteArrayOf(
                    ((body.size shr 16) and 0xFF).toByte(),
                    ((body.size shr 8) and 0xFF).toByte(),
                    (body.size and 0xFF).toByte()
                )
            )
            out.write(body)
        }
        out.write(audio)
        return out.toByteArray()
    }

    private fun vorbisComment(comments: List<String>): ByteArray {
        val out = ByteArrayOutputStream()
        fun le32(value: Int) {
            out.write(
                byteArrayOf(
                    (value and 0xFF).toByte(),
                    ((value shr 8) and 0xFF).toByte(),
                    ((value shr 16) and 0xFF).toByte(),
                    ((value shr 24) and 0xFF).toByte()
                )
            )
        }
        val vendor = "ZYMusic".toByteArray(Charsets.UTF_8)
        le32(vendor.size)
        out.write(vendor)
        le32(comments.size)
        comments.forEach { comment ->
            val bytes = comment.toByteArray(Charsets.UTF_8)
            le32(bytes.size)
            out.write(bytes)
        }
        return out.toByteArray()
    }

    private fun flacPicture(coverBytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        fun be32(value: Int) {
            out.write(
                byteArrayOf(
                    ((value shr 24) and 0xFF).toByte(),
                    ((value shr 16) and 0xFF).toByte(),
                    ((value shr 8) and 0xFF).toByte(),
                    (value and 0xFF).toByte()
                )
            )
        }
        val mime = imageMime(coverBytes).toByteArray(Charsets.US_ASCII)
        be32(3)
        be32(mime.size)
        out.write(mime)
        be32(0)
        be32(0)
        be32(0)
        be32(0)
        be32(0)
        be32(coverBytes.size)
        out.write(coverBytes)
        return out.toByteArray()
    }
}
