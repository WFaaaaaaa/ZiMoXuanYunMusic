package com.youyun.zymusic

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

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
        val declaredSize = runCatching {
            resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
        }.getOrDefault(-1L)
        if (declaredSize > 120L * 1024 * 1024) return 0L
        val original = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return -1L
        if (original.isEmpty()) return -1L
        val tagged = tag(original, title, artist, album, coverBytes, lyricsLrc) ?: return 0L
        if (tagged.size < original.size / 2) return 0L
        fun writeAll(bytes: ByteArray): Boolean = runCatching {
            val out = resolver.openOutputStream(uri, "wt") ?: return false
            out.use { stream ->
                var offset = 0
                while (offset < bytes.size) {
                    val chunk = minOf(64 * 1024, bytes.size - offset)
                    stream.write(bytes, offset, chunk)
                    offset += chunk
                }
                stream.flush()
            }
            val written = resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
            written == bytes.size.toLong()
        }.getOrDefault(false)
        if (writeAll(tagged)) return tagged.size.toLong()
        return if (writeAll(original)) -2L else -1L
    }

    fun sniffExtension(head: ByteArray): String? {
        if (head.size < 4) return null
        fun ascii(offset: Int, text: String): Boolean =
            head.size >= offset + text.length && text.indices.all { head[offset + it] == text[it].code.toByte() }
        return when {
            ascii(0, "fLaC") -> "flac"
            ascii(0, "OggS") -> "ogg"
            ascii(0, "RIFF") && ascii(8, "WAVE") -> "wav"
            ascii(4, "ftyp") -> "m4a"
            isMp3(head) -> "mp3"
            head[0] == 0xFF.toByte() && (head[1].toInt() and 0xF6) == 0xF0 -> "aac"
            else -> null
        }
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
        var offset = 0
        if (data.size > 10 && data[0] == 'I'.code.toByte() && data[1] == 'D'.code.toByte() && data[2] == '3'.code.toByte()) {
            val size = ((data[6].toInt() and 0x7F) shl 21) or ((data[7].toInt() and 0x7F) shl 14) or
                ((data[8].toInt() and 0x7F) shl 7) or (data[9].toInt() and 0x7F)
            offset = 10 + size + if ((data[5].toInt() and 0x10) != 0) 10 else 0
            if (offset < 0 || offset + 4 > data.size) return false
        }
        return isMpegFrameHeader(data, offset)
    }

    private fun isMpegFrameHeader(data: ByteArray, offset: Int): Boolean {
        if (offset + 4 > data.size) return false
        val b0 = data[offset].toInt() and 0xFF
        val b1 = data[offset + 1].toInt() and 0xFF
        val b2 = data[offset + 2].toInt() and 0xFF
        if (b0 != 0xFF || (b1 and 0xE0) != 0xE0) return false
        val version = (b1 shr 3) and 0x03
        val layer = (b1 shr 1) and 0x03
        if (version == 1 || layer == 0) return false
        val bitrateIndex = (b2 shr 4) and 0x0F
        val sampleIndex = (b2 shr 2) and 0x03
        if (bitrateIndex == 0 || bitrateIndex == 15 || sampleIndex == 3) return false
        return true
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
    ): ByteArray? {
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
        if (audioEnd - audioStart < 1024) return null
        val frames = ByteArrayOutputStream()
        val replaced = setOf("TIT2", "TPE1", "TALB", "USLT", "APIC")
        mp3Frames(data).filter { it.first !in replaced }.forEach { (id, body) ->
            writeFrame(frames, id, body)
        }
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
        out.write(data, audioStart, audioEnd - audioStart)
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
        if (data.size - pos < 1024) return null
        val audio = data.copyOfRange(pos, data.size)
        val replacedKeys = setOf("TITLE", "ARTIST", "ALBUM", "LYRICS", "UNSYNCEDLYRICS")
        val comments = flacComments(data)
            .filter { it.substringBefore("=").uppercase() !in replacedKeys }
            .toMutableList()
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
    fun embeddedCover(context: Context, uri: Uri): ByteArray? {
        val retriever = android.media.MediaMetadataRetriever()
        try {
            runCatching { retriever.setDataSource(context, uri) }
            val picture = runCatching { retriever.embeddedPicture }.getOrNull()
            if (picture != null && picture.isNotEmpty()) return picture
        } finally {
            runCatching { retriever.release() }
        }
        val data = readBounded(context, uri) ?: return null
        return when {
            isMp3(data) -> mp3Frames(data).firstOrNull { it.first == "APIC" }
                ?.let { apicBytes(it.second) }
            isFlac(data) -> flacPictureBytes(data)
            else -> null
        }
    }

    fun embeddedLyrics(context: Context, uri: Uri): String {
        val data = readBounded(context, uri) ?: return ""
        return when {
            isMp3(data) -> mp3Frames(data).firstOrNull { it.first == "USLT" }
                ?.let { usltText(it.second) }.orEmpty()
            isFlac(data) -> flacComments(data).firstOrNull {
                it.substringBefore("=").uppercase() in setOf("LYRICS", "UNSYNCEDLYRICS")
            }?.substringAfter("=", "").orEmpty()
            else -> ""
        }
    }

    private fun readBounded(context: Context, uri: Uri): ByteArray? = runCatching {
        val size = context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
        if (size > 120L * 1024 * 1024) return@runCatching null
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }.getOrNull()

    private fun mp3Frames(data: ByteArray): List<Pair<String, ByteArray>> {
        if (data.size <= 10 || data[0] != 'I'.code.toByte() ||
            data[1] != 'D'.code.toByte() || data[2] != '3'.code.toByte()
        ) return emptyList()
        val version = data[3].toInt() and 0xFF
        if (version !in 3..4) return emptyList()
        val tagSize = ((data[6].toInt() and 0x7F) shl 21) or
            ((data[7].toInt() and 0x7F) shl 14) or
            ((data[8].toInt() and 0x7F) shl 7) or (data[9].toInt() and 0x7F)
        val tagEnd = minOf(data.size, 10 + tagSize)
        val frames = mutableListOf<Pair<String, ByteArray>>()
        var pos = 10
        while (pos + 10 <= tagEnd) {
            val id = String(data, pos, 4, Charsets.US_ASCII)
            if (id.any { !(it.isLetterOrDigit()) }) break
            val size = if (version == 4) {
                ((data[pos + 4].toInt() and 0x7F) shl 21) or
                    ((data[pos + 5].toInt() and 0x7F) shl 14) or
                    ((data[pos + 6].toInt() and 0x7F) shl 7) or
                    (data[pos + 7].toInt() and 0x7F)
            } else {
                ((data[pos + 4].toInt() and 0xFF) shl 24) or
                    ((data[pos + 5].toInt() and 0xFF) shl 16) or
                    ((data[pos + 6].toInt() and 0xFF) shl 8) or
                    (data[pos + 7].toInt() and 0xFF)
            }
            if (size < 0 || pos + 10 + size > tagEnd) break
            frames.add(id to data.copyOfRange(pos + 10, pos + 10 + size))
            pos += 10 + size
        }
        return frames
    }

    private fun decodeId3Text(bytes: ByteArray, offset: Int, encoding: Int): String {
        if (offset >= bytes.size) return ""
        val charset: Charset = when (encoding) {
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }
        return String(bytes, offset, bytes.size - offset, charset)
            .trimEnd('\u0000').trim()
    }

    private fun descriptorEnd(body: ByteArray, start: Int, encoding: Int): Int {
        var pos = start
        if (encoding == 1 || encoding == 2) {
            while (pos + 1 < body.size) {
                if (body[pos].toInt() == 0 && body[pos + 1].toInt() == 0) return pos + 2
                pos += 2
            }
            return body.size
        }
        while (pos < body.size && body[pos].toInt() != 0) pos++
        return minOf(body.size, pos + 1)
    }

    private fun usltText(body: ByteArray): String {
        if (body.size < 5) return ""
        val encoding = body[0].toInt() and 0xFF
        val start = descriptorEnd(body, 4, encoding)
        return decodeId3Text(body, start, encoding)
    }

    private fun apicBytes(body: ByteArray): ByteArray? {
        if (body.size < 5) return null
        val encoding = body[0].toInt() and 0xFF
        var pos = 1
        while (pos < body.size && body[pos].toInt() != 0) pos++
        pos += 2
        if (pos > body.size) return null
        pos = descriptorEnd(body, pos, encoding)
        if (pos >= body.size) return null
        return body.copyOfRange(pos, body.size)
    }

    private fun flacBlocks(data: ByteArray): List<Pair<Int, ByteArray>> {
        if (!isFlac(data) || data.size < 8) return emptyList()
        val blocks = mutableListOf<Pair<Int, ByteArray>>()
        var pos = 4
        var last = false
        while (!last) {
            if (pos + 4 > data.size) return blocks
            val header = data[pos].toInt() and 0xFF
            last = (header and 0x80) != 0
            val type = header and 0x7F
            val length = ((data[pos + 1].toInt() and 0xFF) shl 16) or
                ((data[pos + 2].toInt() and 0xFF) shl 8) or (data[pos + 3].toInt() and 0xFF)
            if (pos + 4 + length > data.size) return blocks
            blocks.add(type to data.copyOfRange(pos + 4, pos + 4 + length))
            pos += 4 + length
        }
        return blocks
    }

    private fun flacComments(data: ByteArray): List<String> {
        val body = flacBlocks(data).firstOrNull { it.first == 4 }?.second ?: return emptyList()
        fun le32(offset: Int): Int {
            if (offset + 4 > body.size) return -1
            return (body[offset].toInt() and 0xFF) or
                ((body[offset + 1].toInt() and 0xFF) shl 8) or
                ((body[offset + 2].toInt() and 0xFF) shl 16) or
                ((body[offset + 3].toInt() and 0xFF) shl 24)
        }
        var pos = 0
        val vendorLength = le32(pos)
        if (vendorLength < 0) return emptyList()
        pos += 4 + vendorLength
        val count = le32(pos)
        if (count < 0 || count > 10000) return emptyList()
        pos += 4
        val comments = mutableListOf<String>()
        repeat(count) {
            val length = le32(pos)
            if (length < 0 || pos + 4 + length > body.size) return comments
            comments.add(String(body, pos + 4, length, Charsets.UTF_8))
            pos += 4 + length
        }
        return comments
    }

    private fun flacPictureBytes(data: ByteArray): ByteArray? {
        val body = flacBlocks(data).firstOrNull { it.first == 6 }?.second ?: return null
        fun be32(offset: Int): Int {
            if (offset + 4 > body.size) return -1
            return ((body[offset].toInt() and 0xFF) shl 24) or
                ((body[offset + 1].toInt() and 0xFF) shl 16) or
                ((body[offset + 2].toInt() and 0xFF) shl 8) or
                (body[offset + 3].toInt() and 0xFF)
        }
        var pos = 4
        val mimeLength = be32(pos)
        if (mimeLength < 0) return null
        pos += 4 + mimeLength
        val descLength = be32(pos)
        if (descLength < 0) return null
        pos += 4 + descLength + 16
        val pictureLength = be32(pos)
        if (pictureLength <= 0 || pos + 4 + pictureLength > body.size) return null
        return body.copyOfRange(pos + 4, pos + 4 + pictureLength)
    }

}
