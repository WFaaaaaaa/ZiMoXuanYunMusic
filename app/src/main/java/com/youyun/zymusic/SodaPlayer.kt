package com.youyun.zymusic

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.DrmInitData
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.ParserException
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.ExoMediaDrm
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.MediaDrmCallback
import androidx.media3.exoplayer.drm.MediaDrmCallbackException
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.ForwardingExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.mp4.Mp4Extractor
import androidx.media3.extractor.mp4.PsshAtomUtil
import java.nio.ByteBuffer
import java.util.UUID

data class SodaStream(
    val url: String,
    val kidHex: String = "",
    val spadeA: String = "",
    val label: String = "汽水音乐",
    val preview: Boolean = false
) {
    val encrypted: Boolean get() = kidHex.isNotBlank() && spadeA.isNotBlank()
}

object SodaKey {
    fun decodeSpadeA(field: String): ByteArray? {
        if (field.length !in 16..4096) return null
        val packed = runCatching { Base64.decode(field, Base64.DEFAULT) }.getOrNull() ?: return null
        if (packed.size < 34) return null
        val padding = (packed[0].toInt() xor packed[1].toInt() xor packed[2].toInt()) - 48
        if (padding < 0 || packed.size - padding < 34) return null
        for (i in 32 downTo 0) {
            val mask = when (i) {
                0 -> 250
                1 -> 85
                else -> packed[i - 1].toInt() and 255
            }
            var value = ((packed[i + 1].toInt() and 255) xor mask) - Integer.bitCount(i) - 21
            if (value < 0) value += 255
            packed[i + 1] = value.toByte()
        }
        val extra = packed[1].toInt().toChar().digitToIntOrNull(36) ?: return null
        if (packed.size - padding - extra != 34) return null
        val hex = String(packed, 2, 32, Charsets.US_ASCII)
        if (!hex.all { it.digitToIntOrNull(16) != null }) return null
        return ByteArray(16) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    fun kidBase64Url(kidHex: String): String? {
        if (!kidHex.matches(Regex("[0-9a-fA-F]{32}"))) return null
        val id = ByteArray(16) { kidHex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        return Base64.encodeToString(id, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }
}

class SodaCencIndex private constructor(
    val keyId: ByteArray,
    private val offsets: LongArray,
    private val sizes: IntArray,
    private val ivs: ByteArray,
    val ivSize: Int
) {
    fun sampleAt(offset: Long): Int = offsets.binarySearch(offset)
    fun size(index: Int): Int = sizes[index]
    fun writeHeader(index: Int, target: ByteArray) {
        target[0] = ivSize.toByte()
        ivs.copyInto(target, 1, index * ivSize, (index + 1) * ivSize)
    }

    companion object {
        const val MAX_HEADER = 8 * 1024 * 1024

        private class Box(val buf: ByteBuffer, val start: Int, val end: Int) {
            val body = start + 8
            fun intAt(off: Int) = buf.getInt(body + off)
            fun longAt(off: Int) = buf.getLong(body + off)
            fun byteAt(off: Int) = buf.get(body + off).toInt() and 255
            fun child(name: String, skip: Int = 0): Box? {
                var pos = body + skip
                while (pos + 8 <= end) {
                    val size = buf.getInt(pos)
                    if (size < 8 || pos + size > end) return null
                    val type = String(buf.array(), pos + 4, 4, Charsets.US_ASCII)
                    if (type == name) return Box(buf, pos, pos + size)
                    pos += size
                }
                return null
            }
        }

        fun parse(moov: ByteArray, moovOffset: Long, fileSize: Long): SodaCencIndex? = runCatching {
            val buf = ByteBuffer.wrap(moov)
            val root = Box(buf, 0, moov.size)
            val stbl = root.child("trak")?.child("mdia")?.child("minf")?.child("stbl") ?: return null
            val stsd = stbl.child("stsd") ?: return null
            val enca = stsd.child("enca", 8) ?: return null
            val sinf = enca.child("sinf", 28) ?: return null
            val schm = sinf.child("schm") ?: return null
            if (String(moov, schm.body + 4, 4, Charsets.US_ASCII) != "cenc") return null
            val tenc = sinf.child("schi")?.child("tenc") ?: return null
            val ivSize = tenc.byteAt(7)
            if (tenc.byteAt(6) != 1 || (ivSize != 8 && ivSize != 16)) return null
            val kid = moov.copyOfRange(tenc.body + 8, tenc.body + 24)
            if (kid.all { it.toInt() == 0 }) return null
            val stsz = stbl.child("stsz") ?: return null
            val count = stsz.intAt(8)
            if (count !in 1..500_000) return null
            val sampleSize = stsz.intAt(4)
            val sizes = IntArray(count) { if (sampleSize > 0) sampleSize else stsz.intAt(12 + it * 4) }
            val senc = stbl.child("senc") ?: return null
            if (senc.intAt(4) != count) return null
            val ivs = moov.copyOfRange(senc.body + 8, senc.body + 8 + ivSize * count)
            val stco = stbl.child("stco")
            val co64 = if (stco == null) stbl.child("co64") else null
            val chunkCount = (stco ?: co64)?.intAt(4) ?: return null
            val chunkOffset = LongArray(chunkCount) { i ->
                if (stco != null) stco.intAt(8 + i * 4).toLong() and 0xFFFFFFFFL else co64!!.longAt(8 + i * 8)
            }
            val stsc = stbl.child("stsc") ?: return null
            val runs = stsc.intAt(4)
            val offsets = LongArray(count)
            var index = 0
            for (run in 0 until runs) {
                val first = stsc.intAt(8 + run * 12)
                val perChunk = stsc.intAt(12 + run * 12)
                val limit = if (run + 1 == runs) chunkCount + 1 else stsc.intAt(8 + (run + 1) * 12)
                for (chunk in first until limit) {
                    var offset = chunkOffset[chunk - 1]
                    repeat(perChunk) {
                        if (index >= count) return@repeat
                        offsets[index] = offset
                        offset += sizes[index]
                        index++
                    }
                }
            }
            if (index != count) return null
            if (fileSize > 0 && offsets[count - 1] + sizes[count - 1] > fileSize) return null
            SodaCencIndex(kid, offsets, sizes, ivs, ivSize)
        }.getOrNull()
    }
}

@UnstableApi
class SodaExtractor : Extractor {
    private val mp4 = Mp4Extractor()
    private var index: SodaCencIndex? = null
    private var remaining = 0
    private var packetSize = 0
    private val header = ParsableByteArray(ByteArray(17))

    override fun sniff(input: ExtractorInput): Boolean = mp4.sniff(input)

    override fun init(output: ExtractorOutput) {
        mp4.init(object : ForwardingExtractorOutput(output) {
            override fun track(id: Int, type: Int): TrackOutput {
                val table = index ?: throw ParserException.createForUnsupportedContainerFeature("汽水加密流索引未就绪")
                return EncryptedTrack(output.track(id, type), table)
            }
        })
    }

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int {
        if (index == null) {
            index = readIndex(input)
                ?: throw ParserException.createForUnsupportedContainerFeature("汽水加密流格式不支持")
            input.resetPeekPosition()
        }
        return mp4.read(input, seekPosition)
    }

    private fun readIndex(input: ExtractorInput): SodaCencIndex? {
        if (input.position != 0L) return null
        val fileSize = if (input.length == C.LENGTH_UNSET.toLong()) 0L else input.length
        val prefix = ByteArray(8)
        repeat(32) {
            val start = input.peekPosition
            runCatching { input.peekFully(prefix, 0, 8) }.getOrElse { return null }
            val boxSize = ByteBuffer.wrap(prefix).int.toLong() and 0xFFFFFFFFL
            val type = String(prefix, 4, 4, Charsets.US_ASCII)
            if (boxSize < 8) return null
            when (type) {
                "moov" -> {
                    if (boxSize > SodaCencIndex.MAX_HEADER) return null
                    val movie = ByteArray(boxSize.toInt())
                    prefix.copyInto(movie)
                    runCatching { input.peekFully(movie, 8, movie.size - 8) }.getOrElse { return null }
                    return SodaCencIndex.parse(movie, start, fileSize)
                }
                "ftyp", "free", "skip", "wide", "meta", "udta", "uuid" -> {
                    val advance = boxSize - 8
                    if (advance > Int.MAX_VALUE) return null
                    runCatching { input.advancePeekPosition(advance.toInt()) }.getOrElse { return null }
                }
                else -> return null
            }
        }
        return null
    }

    override fun seek(position: Long, timeUs: Long) {
        remaining = 0
        packetSize = 0
        mp4.seek(position, timeUs)
    }

    override fun release() {
        index = null
        mp4.release()
    }

    private inner class EncryptedTrack(
        private val target: TrackOutput,
        private val table: SodaCencIndex
    ) : TrackOutput {
        private val crypto = TrackOutput.CryptoData(C.CRYPTO_MODE_AES_CTR, table.keyId, 0, 0)
        private val headerSize = 1 + table.ivSize

        override fun format(format: Format) {
            val id = ByteBuffer.wrap(table.keyId).let { UUID(it.long, it.long) }
            val pssh = PsshAtomUtil.buildPsshAtom(C.COMMON_PSSH_UUID, arrayOf(id), ByteArray(0))
            val scheme = DrmInitData.SchemeData(C.CLEARKEY_UUID, MimeTypes.AUDIO_MP4, pssh)
            target.format(
                format.buildUpon()
                    .setDrmInitData(DrmInitData(C.CENC_TYPE_cenc, scheme))
                    .build()
            )
        }

        override fun sampleData(
            input: DataReader,
            length: Int,
            allowEndOfInput: Boolean,
            sampleDataPart: Int
        ): Int {
            if (sampleDataPart != TrackOutput.SAMPLE_DATA_PART_MAIN || input !is ExtractorInput) {
                throw ParserException.createForUnsupportedContainerFeature("汽水加密流样本格式不支持")
            }
            if (remaining == 0) {
                val i = table.sampleAt(input.position)
                if (i < 0) throw ParserException.createForUnsupportedContainerFeature("汽水加密流样本定位失败")
                packetSize = table.size(i)
                remaining = packetSize
                table.writeHeader(i, header.data)
                header.setPosition(0)
                target.sampleData(header, headerSize, TrackOutput.SAMPLE_DATA_PART_ENCRYPTION)
            }
            val count = target.sampleData(input, length, allowEndOfInput, sampleDataPart)
            if (count > 0) remaining -= count
            return count
        }

        override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) {
            throw ParserException.createForUnsupportedContainerFeature("汽水加密流样本格式不支持")
        }

        override fun sampleMetadata(
            timeUs: Long,
            flags: Int,
            size: Int,
            offset: Int,
            cryptoData: TrackOutput.CryptoData?
        ) {
            target.sampleMetadata(
                timeUs,
                flags or C.BUFFER_FLAG_ENCRYPTED,
                size + headerSize,
                offset,
                crypto
            )
            packetSize = 0
        }
    }
}

@UnstableApi
object SodaPlayer {
    fun mediaSource(context: Context, stream: SodaStream): MediaSource {
        val uri = Uri.parse(stream.url)
        val kid = SodaKey.kidBase64Url(stream.kidHex)
        val callback = object : MediaDrmCallback {
            override fun executeProvisionRequest(
                uuid: UUID,
                request: ExoMediaDrm.ProvisionRequest
            ): ByteArray {
                throw MediaDrmCallbackException(
                    DataSpec(uri), uri, emptyMap(), 0L,
                    IllegalStateException("汽水加密流不支持 ClearKey 置备")
                )
            }

            override fun executeKeyRequest(
                uuid: UUID,
                request: ExoMediaDrm.KeyRequest
            ): ByteArray {
                val key = SodaKey.decodeSpadeA(stream.spadeA)
                if (uuid != C.CLEARKEY_UUID || kid == null || key == null) {
                    throw MediaDrmCallbackException(
                        DataSpec(uri), uri, emptyMap(), 0L,
                        IllegalStateException("汽水加密流密钥无效，请重新登录汽水音乐后重试")
                    )
                }
                val encoded = Base64.encodeToString(
                    key, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
                )
                val json = """{"keys":[{"kty":"oct","kid":"$kid","k":"$encoded"}],"type":"temporary"}"""
                return json.toByteArray(Charsets.UTF_8)
            }
        }
        val manager = DefaultDrmSessionManager.Builder()
            .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
            .setSessionKeepaliveMs(30_000L)
            .build(callback)
        val upstream: DataSource.Factory = DefaultHttpDataSource.Factory()
            .setUserAgent(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/136.0.0.0 Safari/537.36"
            )
            .setAllowCrossProtocolRedirects(true)
        return ProgressiveMediaSource.Factory(upstream, ExtractorsFactory { arrayOf(SodaExtractor()) })
            .setDrmSessionManagerProvider { manager }
            .createMediaSource(MediaItem.fromUri(uri))
    }
}
