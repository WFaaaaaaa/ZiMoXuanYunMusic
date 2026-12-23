package com.youyun.zymusic

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.math.sqrt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin
import java.util.zip.CRC32

data class RecognizedSong(val track: NeteaseTrack, val startMs: Long)

sealed class RecognizeOutcome {
    data class Matched(val songs: List<RecognizedSong>) : RecognizeOutcome()
    object NoMatch : RecognizeOutcome()
    data class Failed(val message: String) : RecognizeOutcome()
}

object NeteaseRecognize {
    private const val ENDPOINT = "https://interface3.music.163.com/eapi/music/hum/audio/unifymatch"
    private const val API_PATH = "/api/music/hum/audio/unifymatch"
    private const val EAPI_KEY = "e82ckenh8dichen8"
    private const val AUDIO_SCENE =
        "eyIxMCI6eyJtdXIiOiIwLjQ1IiwibXVzIjoiMTMuNjMiLCJzaXIiOiIwLjM2Iiwic2lzIjoiMTYuODUiLCJzcHIiOiIwLjAzIiwic3BzIjoiMTMuOTkifX0="
    private const val MCONFIG =
        "{\"IuRPVVmc3WWul9fT\":{\"version\":\"122593408\",\"appver\":\"9.6.15\"}," +
            "\"tPJJnts2H31BZXmp\":{\"version\":\"5472256\",\"appver\":\"4.80.0\"}}"

    private val deviceId: String by lazy {
        fun hex16(): String = UUID.randomUUID().toString().replace("-", "").take(16)
        val raw = "null\t02:00:00:00:00:00\t${hex16()}\t${hex16()}"
        URLEncoder.encode(Base64.encodeToString(raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP), "UTF-8")
    }

    private fun md5Hex(text: String): String =
        MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun eapiParams(payload: JSONObject): String {
        val text = payload.toString()
        val digest = md5Hex("nobody${API_PATH}use${text}md5forencrypt")
        val plain = "$API_PATH-36cd479b6b5-$text-36cd479b6b5-$digest"
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(EAPI_KEY.toByteArray(), "AES"))
        return cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it.toInt() and 0xff) }
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(bytes.size / 2 + 64)
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    private fun gunzip(bytes: ByteArray): ByteArray =
        GZIPInputStream(bytes.inputStream()).use { it.readBytes() }

    private fun decodeResponse(raw: ByteArray): String {
        if (raw.isEmpty()) return ""
        var bytes = raw
        if (bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()) {
            bytes = runCatching { gunzip(bytes) }.getOrDefault(bytes)
        }
        if (bytes.isNotEmpty() && bytes[0] == '{'.code.toByte()) return String(bytes, Charsets.UTF_8)
        val decrypted = runCatching {
            val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(EAPI_KEY.toByteArray(), "AES"))
            cipher.doFinal(bytes)
        }.getOrNull() ?: return String(bytes, Charsets.UTF_8)
        val plain = if (decrypted.size >= 2 && decrypted[0] == 0x1f.toByte() && decrypted[1] == 0x8b.toByte()) {
            runCatching { gunzip(decrypted) }.getOrDefault(decrypted)
        } else decrypted
        return String(plain, Charsets.UTF_8)
    }

    fun recognize(cookie: String, m4a: ByteArray, durationSec: Int): RecognizeOutcome {
        if (cookie.isBlank()) return RecognizeOutcome.Failed("未登录网易云")
        if (m4a.isEmpty()) return RecognizeOutcome.Failed("录音为空")
        val payload = JSONObject()
            .put("Url", "https://interface3.music.163.com/api/music/hum/audio/unifymatch")
            .put("algorithmCode", "ASR")
            .put("algorithmVer", "1.0.0")
            .put("audioSceneInformation", AUDIO_SCENE)
            .put("decrypt", "1")
            .put("duration", durationSec.coerceAtLeast(1).toString())
            .put("e_r", true)
            .put("from", "app")
            .put("header", "{}")
            .put("identifyTab", "0")
            .put("queryId", UUID.randomUUID().toString())
            .put("recordAudio", Base64.encodeToString(m4a, Base64.NO_WRAP))
            .put("recordAudioFormat", "AAC")
            .put("recordType", 10)
            .put("sceneParams", "{\"code\":2}")
            .put("sessionId", UUID.randomUUID().toString())
            .put("times", 1)
        val body = gzip("params=${eapiParams(payload)}".toByteArray(Charsets.UTF_8))
        return try {
            val conn = URL(ENDPOINT).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.doOutput = true
            conn.setRequestProperty("Cookie", cookie)
            conn.setRequestProperty(
                "User-Agent",
                "NeteaseMusic/9.6.15.261027102340(9006015);Dalvik/2.1.0 (Linux; U; Android ${Build.VERSION.RELEASE})"
            )
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            conn.setRequestProperty("Content-Encoding", "gzip")
            conn.setRequestProperty("x-mg-zip", "gzip")
            conn.setRequestProperty("x-os", "android")
            conn.setRequestProperty("x-osver", Build.VERSION.RELEASE.orEmpty().ifBlank { "14" })
            conn.setRequestProperty("x-appver", "9.6.15")
            conn.setRequestProperty("x-buildver", "261027102340")
            conn.setRequestProperty("x-deviceId", deviceId)
            conn.setRequestProperty("x-sDeviceId", deviceId)
            conn.setRequestProperty("CMPageId", "page_listen_identify_songs_sub")
            conn.setRequestProperty("MConfig-Info", MCONFIG)
            conn.setRequestProperty("x-aeapi", "true")
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.use { it.readBytes() } ?: ByteArray(0)
            conn.disconnect()
            if (code !in 200..299) return RecognizeOutcome.Failed("识别服务返回 HTTP $code")
            if (raw.isEmpty()) return RecognizeOutcome.Failed("识别服务返回空响应")
            parse(decodeResponse(raw), cookie)
        } catch (e: Exception) {
            AppLog.event(AppLog.SYSTEM, "recognize_error", "msg" to (e.message ?: e.javaClass.simpleName))
            RecognizeOutcome.Failed("识别请求失败：" + (e.message ?: "网络异常"))
        }
    }

    private fun parse(json: String, cookie: String): RecognizeOutcome {
        if (json.isBlank()) return RecognizeOutcome.Failed("识别服务返回空响应")
        val root = runCatching { JSONObject(json) }.getOrNull()
            ?: return RecognizeOutcome.Failed("识别响应解析失败")
        val code = root.optInt("code", 200)
        if (code != 200) {
            val msg = root.optString("msg").ifBlank { root.optString("message") }
            return RecognizeOutcome.Failed(if (msg.isNotBlank()) "识别失败：$msg" else "识别失败（code=$code）")
        }
        val result = root.optJSONObject("data")?.optJSONArray("result")
        if (result == null || result.length() == 0) return RecognizeOutcome.NoMatch
        val songs = mutableListOf<RecognizedSong>()
        for (i in 0 until result.length()) {
            val item = result.optJSONObject(i) ?: continue
            val song = item.optJSONObject("song") ?: continue
            val id = song.optLong("id", 0L)
            val name = song.optString("name")
            if (name.isBlank()) continue
            val artistArr = song.optJSONArray("artists") ?: song.optJSONArray("ar")
            val artists = mutableListOf<String>()
            if (artistArr != null) {
                for (j in 0 until artistArr.length()) {
                    artistArr.optJSONObject(j)?.optString("name")
                        ?.takeIf { it.isNotBlank() }?.let { artists.add(it) }
                }
            }
            val album = song.optJSONObject("album") ?: song.optJSONObject("al")
            var track = NeteaseTrack(
                id = id,
                name = name,
                artists = artists.joinToString(" / "),
                album = album?.optString("name").orEmpty(),
                coverUrl = album?.optString("picUrl").orEmpty(),
                durationMs = song.optLong("duration", song.optLong("dt", 0L))
            )
            if (track.coverUrl.isBlank() && id > 0) {
                Netease.fetchSongDetail(id, cookie)?.let { detail ->
                    track = track.copy(
                        coverUrl = detail.coverUrl,
                        album = track.album.ifBlank { detail.album },
                        artists = track.artists.ifBlank { detail.artists },
                        durationMs = if (track.durationMs > 0) track.durationMs else detail.durationMs
                    )
                }
            }
            songs.add(RecognizedSong(track, item.optLong("startTime", 0L)))
        }
        return if (songs.isEmpty()) RecognizeOutcome.NoMatch else RecognizeOutcome.Matched(songs)
    }
}


object MultiRecognize {
    private fun downsample(samples: ShortArray, toRate: Int): ShortArray {
        if (toRate >= RECOGNIZE_SAMPLE_RATE) return samples
        val outLen = samples.size * toRate / RECOGNIZE_SAMPLE_RATE
        val out = ShortArray(outLen)
        for (i in 0 until outLen) {
            val start = i * RECOGNIZE_SAMPLE_RATE / toRate
            val end = ((i + 1) * RECOGNIZE_SAMPLE_RATE / toRate).coerceAtMost(samples.size)
            var sum = 0L
            for (j in start until maxOf(end, start + 1)) sum += samples[j]
            out[i] = (sum / maxOf(1, end - start)).toInt().coerceIn(-32768, 32767).toShort()
        }
        return out
    }

    private fun pcmBytes(samples: ShortArray): ByteArray {
        val buf = java.nio.ByteBuffer.allocate(samples.size * 2)
            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
        samples.forEach { buf.putShort(it) }
        return buf.array()
    }

    private fun post(url: String, body: ByteArray, headers: Map<String, String> = emptyMap()): String? =
        runCatching {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.doOutput = true
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            conn.disconnect()
            if (code in 200..299) text else null
        }.getOrNull()

    private fun b64Decode(value: String): String = runCatching {
        String(Base64.decode(value, Base64.DEFAULT), Charsets.UTF_8)
    }.getOrDefault(value)

    private fun mapPlayable(title: String, artist: String, album: String, cover: String): NeteaseTrack? {
        val query = (title + " " + artist).trim()
        val qq = runCatching { QqMusic.searchSongs(query, null) }.getOrDefault(emptyList())
            .firstOrNull { it.name.contains(title, true) || title.contains(it.name, true) }
        if (qq != null) return qq
        val netease = runCatching { Netease.searchSongs(query, null) }.getOrDefault(emptyList())
            .firstOrNull { it.name.contains(title, true) || title.contains(it.name, true) }
        if (netease != null) return netease
        return if (title.isNotBlank()) NeteaseTrack(0, title, artist, album, cover, 0, source = "netease") else null
    }

    private fun tencent(samples: ShortArray): RecognizeOutcome {
        val pcm = pcmBytes(downsample(samples, 8000))
        val sessionId = System.currentTimeMillis()
        for (fpType in listOf(5, 4)) {
            val text = post(
                "https://c6.y.qq.com/youtu/humming/search?sessionid=" + sessionId +
                    "&recognizetype=1&fpType=" + fpType,
                Base64.encode(pcm, Base64.NO_WRAP)
            ) ?: continue
            val root = runCatching { JSONObject(text) }.getOrNull() ?: continue
            if (root.optString("message") == "not_match") continue
            val list = root.optJSONArray("songlist") ?: continue
            val songs = mutableListOf<RecognizedSong>()
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val title = b64Decode(item.optString("songname"))
                if (title.isBlank()) continue
                val artist = b64Decode(item.optString("singername"))
                val album = b64Decode(item.optString("albumname"))
                val albumMid = item.optString("albummid")
                val cover = if (albumMid.isNotBlank())
                    "https://y.gtimg.cn/music/photo_new/T002R300x300M000" + albumMid + ".jpg" else ""
                val mid = item.optString("songmid").ifBlank { item.optString("mid") }
                val track = if (mid.isNotBlank()) {
                    NeteaseTrack(0, title, artist, album, cover, 0, source = "qq", qqMid = mid)
                } else mapPlayable(title, artist, album, cover)
                if (track != null) songs.add(RecognizedSong(track, 0))
            }
            if (songs.isNotEmpty()) return RecognizeOutcome.Matched(songs)
        }
        return RecognizeOutcome.NoMatch
    }

    private fun kugou(samples: ShortArray): RecognizeOutcome {
        val pcm = pcmBytes(downsample(samples, 8000))
        val key = "OIlwieks28dk2k092lksi2UIkp"
        val dfid = "-"
        fun md5Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val mid = java.math.BigInteger(md5Hex(dfid.toByteArray()), 16).toString()
        val clienttime = System.currentTimeMillis() / 1000
        val params = linkedMapOf<String, String>(
            "dfid" to dfid, "mid" to mid, "uuid" to md5Hex((dfid + mid).toByteArray()),
            "appid" to "1005", "clientver" to "20489", "clienttime" to clienttime.toString(),
            "fpid" to System.currentTimeMillis().toString(), "area_code" to "1",
            "include_unpublish" to "1", "useid" to "0", "multi_result" to "1"
        )
        val paramsString = params.keys.sorted().joinToString("") { it + "=" + params[it] }
        val signature = md5Hex(key.toByteArray() + paramsString.toByteArray() + pcm + key.toByteArray())
        val query = (params.entries.map { it.key + "=" + URLEncoder.encode(it.value, "UTF-8") } +
            listOf("signature=" + signature)).joinToString("&")
        val text = post(
            "https://gateway.kugou.com/fingerprint.service/v1/music_trackid_mulit?" + query,
            pcm,
            mapOf(
                "Content-Type" to "application/octet-stream", "dfid" to dfid, "mid" to mid,
                "clienttime" to clienttime.toString(), "kg-rc" to "1", "kg-thash" to "5d816a0",
                "kg-rec" to "1", "kg-rf" to "B9EDA08A64250DEFFBCADDEE00F8F25F"
            )
        ) ?: return RecognizeOutcome.NoMatch
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return RecognizeOutcome.NoMatch
        if (root.optInt("status", 0) != 1) return RecognizeOutcome.NoMatch
        val data = root.opt("data")
        val items = when (data) {
            is org.json.JSONArray -> data
            is JSONObject -> data.optJSONArray("list") ?: data.optJSONArray("songs")
            else -> null
        } ?: return RecognizeOutcome.NoMatch
        val songs = mutableListOf<RecognizedSong>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val base = item.optString("songname").ifBlank { item.optString("song_name") }
            if (base.isBlank()) continue
            val suffix = item.optString("songNameSuffix").ifBlank { item.optString("song_name_suffix") }
            val title = if (suffix.isNotBlank()) base + " (" + suffix + ")" else base
            val authors = item.optJSONArray("authors")
            val artist = item.optString("singername").ifBlank { item.optString("singer_name") }
                .ifBlank {
                    if (authors == null) "" else (0 until authors.length()).mapNotNull { j ->
                        authors.optJSONObject(j)?.optString("name")
                            ?.ifBlank { authors.optJSONObject(j)?.optString("author_name") }
                    }.joinToString("、")
                }
            val albumObj = item.optJSONArray("album")?.optJSONObject(0) ?: item.optJSONObject("album")
            val album = albumObj?.optString("albumname")?.ifBlank { albumObj.optString("name") }
                ?: item.optString("album_name")
            val cover = item.optString("union_cover").replace("{size}", "400")
            val hash = item.optString("hash").ifBlank { item.optString("FileHash") }
                .ifBlank { item.optString("file_hash") }
            val track = if (hash.isNotBlank()) {
                NeteaseTrack(0, title, artist, album, cover, 0, source = "kugou", extraId = hash)
            } else {
                runCatching { Platforms.kugouSearch(title + " " + artist) }.getOrDefault(emptyList())
                    .firstOrNull() ?: mapPlayable(title, artist, album, cover)
            }
            if (track != null) songs.add(RecognizedSong(track, 0))
        }
        return if (songs.isEmpty()) RecognizeOutcome.NoMatch else RecognizeOutcome.Matched(songs)
    }

    private fun shazam(samples: ShortArray): RecognizeOutcome {
        val pcm16 = downsample(samples, 16000)
        val take = minOf(pcm16.size, 16000 * 12)
        val signature = ZyShazamSignature().apply {
            feed(pcm16.copyOfRange(pcm16.size - take, pcm16.size))
        }
        if (signature.peakCount() == 0) return RecognizeOutcome.NoMatch
        val now = System.currentTimeMillis()
        val body = JSONObject()
            .put("geolocation", JSONObject().put("altitude", 300).put("latitude", 45).put("longitude", 2))
            .put("signature", JSONObject().put("samplems", signature.durationMs).put("timestamp", now).put("uri", signature.uri()))
            .put("timestamp", now)
            .put("timezone", java.util.TimeZone.getDefault().id)
            .toString()
        val url = "https://amp.shazam.com/discovery/v5/en/US/android/-/tag/" +
            UUID.randomUUID().toString().uppercase() + "/" + UUID.randomUUID() +
            "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true&video=v3"
        val text = post(url, body.toByteArray(Charsets.UTF_8), mapOf(
            "User-Agent" to "Dalvik/2.1.0 (Linux; U; Android 14; Pixel 8 Build/AP2A.240805.005)",
            "Content-Language" to "en_US", "Content-Type" to "application/json"
        )) ?: return RecognizeOutcome.NoMatch
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return RecognizeOutcome.NoMatch
        val trackObj = root.optJSONObject("track") ?: return RecognizeOutcome.NoMatch
        val title = trackObj.optString("title")
        if (title.isBlank()) return RecognizeOutcome.NoMatch
        val artist = trackObj.optString("subtitle")
        val images = trackObj.optJSONObject("images")
        val cover = images?.optString("coverarthq")?.ifBlank { images.optString("coverart") }.orEmpty()
        val sections = trackObj.optJSONArray("sections")
        var album = ""
        val meta = sections?.optJSONObject(0)?.optJSONArray("metadata")
        if (meta != null) for (i in 0 until meta.length()) {
            val row = meta.optJSONObject(i) ?: continue
            if (row.optString("title") == "Album") album = row.optString("text")
        }
        val offset = root.optJSONArray("matches")?.optJSONObject(0)
            ?.optDouble("offset", 0.0)?.let { (it * 1000).toLong() } ?: 0L
        val track = mapPlayable(title, artist, album, cover) ?: return RecognizeOutcome.NoMatch
        return RecognizeOutcome.Matched(listOf(RecognizedSong(track, offset)))
    }

    fun recognize(context: Context, cookie: String, samples: ShortArray): RecognizeOutcome {
        val errors = mutableListOf<String>()
        val preferred = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
            .getString("recognize_platform", "netease") ?: "netease"
        val backends = listOf<Pair<String, String>>(
            "netease" to "网易云", "qq" to "QQ音乐", "kugou" to "酷狗", "shazam" to "Shazam"
        ).sortedBy { if (it.first == preferred) 0 else 1 }
        for ((key, name) in backends) {
            val outcome = runCatching {
                when (key) {
                    "qq" -> tencent(samples)
                    "kugou" -> kugou(samples)
                    "shazam" -> shazam(samples)
                    else -> {
                        if (cookie.isBlank()) RecognizeOutcome.NoMatch
                        else {
                            val m4a = encodeAacM4a(context, samples)
                            if (m4a == null) RecognizeOutcome.NoMatch
                            else NeteaseRecognize.recognize(cookie, m4a, RECOGNIZE_DURATION_MS / 1000)
                        }
                    }
                }
            }.getOrElse {
                errors.add(name + "：" + (it.message ?: it.javaClass.simpleName))
                RecognizeOutcome.NoMatch
            }
            if (outcome is RecognizeOutcome.Matched) {
                AppLog.event(AppLog.SYSTEM, "recognize_matched", "backend" to name)
                return outcome
            }
            if (outcome is RecognizeOutcome.Failed) errors.add(name + "：" + outcome.message)
        }
        return if (errors.isEmpty()) RecognizeOutcome.NoMatch
        else RecognizeOutcome.Failed("没听出来这首歌（" + errors.joinToString("；") + "），换个片段再试")
    }
}

private class ZyShazamSignature {
    private val samples = ShortArray(WINDOW)
    private var samplePos = 0
    private val fftOutputs = Array(RING) { FloatArray(BINS) }
    private var fftPos = 0
    private val spreadOutputs = Array(RING) { FloatArray(BINS) }
    private var spreadPos = 0
    private var spreadDone = 0
    private var totalSamples = 0
    private val peaks = Array(4) { mutableListOf<Peak>() }

    private val re = DoubleArray(WINDOW)
    private val im = DoubleArray(WINDOW)

    private class Peak(val pass: Int, val magnitude: Int, val bin: Int)

    private val pending = ShortArray(CHUNK)
    private var pendingSize = 0

    fun feed(pcm: ShortArray, length: Int = pcm.size) {
        var i = 0
        while (i < length) {
            pending[pendingSize++] = pcm[i++]
            if (pendingSize == CHUNK) {
                processChunk(pending)
                pendingSize = 0
            }
        }
    }

    val durationMs: Long get() = totalSamples * 1000L / SAMPLE_RATE

    private fun processChunk(chunk: ShortArray) {
        totalSamples += CHUNK
        for (s in chunk) {
            samples[samplePos] = s
            samplePos = (samplePos + 1) % WINDOW
        }
        doFft()
        doSpreading()
        spreadDone++
        if (spreadDone >= 46) recognizePeaks()
    }

    private fun doFft() {
        for (i in 0 until WINDOW) {
            re[i] = samples[(samplePos + i) % WINDOW] * HANNING[i]
            im[i] = 0.0
        }
        fft(re, im)
        val out = fftOutputs[fftPos]
        for (i in 0 until BINS) {
            out[i] = max(((re[i] * re[i] + im[i] * im[i]) / (1 shl 17)).toFloat(), 1e-10f)
        }
        fftPos = (fftPos + 1) % RING
    }

    private fun doSpreading() {
        val latest = fftOutputs[(fftPos - 1 + RING) % RING]
        val spread = spreadOutputs[spreadPos]
        latest.copyInto(spread)
        for (p in 0..BINS - 3) spread[p] = max(spread[p], max(spread[p + 1], spread[p + 2]))
        for (p in 0 until BINS) {
            var m = spread[p]
            for (former in intArrayOf(1, 3, 6)) {
                val f = spreadOutputs[(spreadPos - former + RING) % RING]
                m = max(m, f[p])
                f[p] = m
            }
        }
        spreadPos = (spreadPos + 1) % RING
    }

    private fun recognizePeaks() {
        val fft46 = fftOutputs[(fftPos - 46 + RING) % RING]
        val spread49 = spreadOutputs[(spreadPos - 49 + RING) % RING]
        for (bin in 10..1014) {
            val v = fft46[bin]
            if (v < 1f / 64f || v < spread49[bin - 1]) continue
            var neighbor = 0f
            for (o in NEIGHBORS) neighbor = max(neighbor, spread49[bin + o])
            if (v <= neighbor) continue
            var other = neighbor
            for (o in OTHERS) other = max(other, spreadOutputs[((spreadPos + o) % RING + RING) % RING][bin - 1])
            if (v <= other) continue
            val mag = magnitude(v)
            val before = magnitude(fft46[bin - 1])
            val after = magnitude(fft46[bin + 1])
            val variation1 = mag * 2 - before - after
            if (variation1 <= 0) continue
            val variation2 = (after - before) * 32 / variation1
            val corrected = bin * 64 + variation2.toInt()
            val hz = corrected * (SAMPLE_RATE / 2.0 / 1024.0 / 64.0)
            val band = when {
                hz < 250 -> continue
                hz < 520 -> 0
                hz < 1450 -> 1
                hz < 3500 -> 2
                hz <= 5500 -> 3
                else -> continue
            }
            peaks[band] += Peak(spreadDone - 46, mag.toInt(), corrected)
        }
    }

    private fun magnitude(v: Float) = ln(max(1.0 / 64, v.toDouble())) * 1477.3 + 6144

    fun uri(): String = "data:audio/vnd.shazam.sig;base64," + Base64.encodeToString(encode(), Base64.NO_WRAP)

    fun peakCount() = peaks.sumOf { it.size }

    private fun encode(): ByteArray {
        val contents = ByteArrayOutputStream()
        for (band in 0 until 4) {
            val list = peaks[band]
            if (list.isEmpty()) continue
            val buf = ByteArrayOutputStream()
            var pass = 0
            for (p in list) {
                if (p.pass - pass >= 255) {
                    buf.write(0xff)
                    buf.write(le32(p.pass))
                    pass = p.pass
                }
                buf.write(p.pass - pass)
                buf.write(le16(p.magnitude))
                buf.write(le16(p.bin))
                pass = p.pass
            }
            val bytes = buf.toByteArray()
            contents.write(le32(0x60030040 + band))
            contents.write(le32(bytes.size))
            contents.write(bytes)
            repeat((4 - bytes.size % 4) % 4) { contents.write(0) }
        }
        val body = contents.toByteArray()
        val sizeMinusHeader = body.size + 8
        val out = ByteBuffer.allocate(48 + 8 + body.size).order(ByteOrder.LITTLE_ENDIAN)
        out.putInt(0xcafe2580.toInt())
        out.putInt(0)
        out.putInt(sizeMinusHeader)
        out.putInt(0x94119c00.toInt())
        out.putInt(0); out.putInt(0); out.putInt(0)
        out.putInt(SAMPLE_RATE_ID shl 27)
        out.putInt(0); out.putInt(0)
        out.putInt((totalSamples + SAMPLE_RATE * 0.24).toInt())
        out.putInt((15 shl 19) + 0x40000)
        out.putInt(0x40000000)
        out.putInt(sizeMinusHeader)
        out.put(body)
        val array = out.array()
        val crc = CRC32().apply { update(array, 8, array.size - 8) }.value.toInt()
        ByteBuffer.wrap(array, 4, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(crc)
        return array
    }

    private fun le32(v: Int) = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()
    private fun le16(v: Int) = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort()).array()

    companion object {
        const val SAMPLE_RATE = 16000
        private const val SAMPLE_RATE_ID = 3
        private const val WINDOW = 2048
        private const val BINS = 1025
        private const val CHUNK = 128
        private const val RING = 256
        private val NEIGHBORS = intArrayOf(-10, -7, -4, -3, 1, 2, 5, 8)
        private val OTHERS = intArrayOf(-53, -45, 165, 172, 179, 186, 193, 200, 214, 221, 228, 235, 242, 249)
        private val HANNING = DoubleArray(WINDOW) { 0.5 - 0.5 * cos(2 * PI * (it + 1) / 2049) }

        private fun fft(re: DoubleArray, im: DoubleArray) {
            val n = re.size
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
                j = j xor bit
                if (i < j) {
                    var t = re[i]; re[i] = re[j]; re[j] = t
                    t = im[i]; im[i] = im[j]; im[j] = t
                }
            }
            var len = 2
            while (len <= n) {
                val ang = -2 * PI / len
                val wr = cos(ang); val wi = sin(ang)
                var i = 0
                while (i < n) {
                    var cr = 1.0; var ci = 0.0
                    for (k in 0 until len / 2) {
                        val ar = re[i + k + len / 2] * cr - im[i + k + len / 2] * ci
                        val ai = re[i + k + len / 2] * ci + im[i + k + len / 2] * cr
                        re[i + k + len / 2] = re[i + k] - ar
                        im[i + k + len / 2] = im[i + k] - ai
                        re[i + k] += ar
                        im[i + k] += ai
                        val nr = cr * wr - ci * wi
                        ci = cr * wi + ci * wr
                        cr = nr
                    }
                    i += len
                }
                len = len shl 1
            }
        }
    }
}

const val RECOGNIZE_SAMPLE_RATE = 44100
const val RECOGNIZE_DURATION_MS = 10000

private fun pcmLevel(buffer: ShortArray, count: Int): Float {
    if (count <= 0) return 0f
    var sum = 0.0
    for (i in 0 until count) {
        val v = buffer[i] / 32768.0
        sum += v * v
    }
    return sqrt(sum / count).toFloat().coerceIn(0f, 1f)
}

suspend fun recordMicPcm(onLevel: (Float) -> Unit): ShortArray? = withContext(Dispatchers.IO) {
    val minBuffer = AudioRecord.getMinBufferSize(
        RECOGNIZE_SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
    )
    if (minBuffer <= 0) return@withContext null
    val recorder = try {
        AudioRecord.Builder()
            .setAudioSource(MediaRecorder.AudioSource.MIC)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RECOGNIZE_SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuffer * 2, 16384))
            .build()
    } catch (_: Exception) {
        return@withContext null
    }
    try {
        if (recorder.state != AudioRecord.STATE_INITIALIZED) return@withContext null
        recorder.startRecording()
        if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) return@withContext null
        val total = RECOGNIZE_SAMPLE_RATE * RECOGNIZE_DURATION_MS / 1000
        val samples = ShortArray(total)
        val chunk = ShortArray(4096)
        var offset = 0
        while (offset < total) {
            currentCoroutineContext().ensureActive()
            val count = recorder.read(chunk, 0, minOf(chunk.size, total - offset), AudioRecord.READ_NON_BLOCKING)
            if (count < 0) return@withContext null
            if (count == 0) {
                delay(8)
            } else {
                chunk.copyInto(samples, offset, 0, count)
                offset += count
                onLevel(pcmLevel(chunk, count))
            }
        }
        samples
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    } finally {
        runCatching { recorder.stop() }
        runCatching { recorder.release() }
    }
}

fun encodeAacM4a(context: Context, samples: ShortArray): ByteArray? {
    if (samples.isEmpty()) return null
    val file = File(context.cacheDir, "recognize_${System.currentTimeMillis()}.m4a")
    var codec: MediaCodec? = null
    var muxer: MediaMuxer? = null
    return try {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RECOGNIZE_SAMPLE_RATE, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 64000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        muxer = MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val info = MediaCodec.BufferInfo()
        val pcm = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { pcm.putShort(it) }
        pcm.flip()
        var inputDone = false
        var outputDone = false
        var fedSamples = 0L
        while (!outputDone) {
            if (!inputDone) {
                val inputIndex = codec.dequeueInputBuffer(10000)
                if (inputIndex >= 0) {
                    val inputBuffer = codec.getInputBuffer(inputIndex)
                    if (inputBuffer != null) {
                        inputBuffer.clear()
                        val chunk = minOf(inputBuffer.capacity(), pcm.remaining())
                        val slice = pcm.slice().order(ByteOrder.LITTLE_ENDIAN)
                        slice.limit(chunk)
                        inputBuffer.put(slice)
                        pcm.position(pcm.position() + chunk)
                        val ptsUs = fedSamples * 1000000L / RECOGNIZE_SAMPLE_RATE
                        fedSamples += chunk / 2
                        val flags = if (!pcm.hasRemaining()) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                        codec.queueInputBuffer(inputIndex, 0, chunk, ptsUs, flags)
                        if (flags != 0) inputDone = true
                    }
                }
            }
            var outputIndex = codec.dequeueOutputBuffer(info, 10000)
            while (outputIndex >= 0 || outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                } else {
                    val outputBuffer = codec.getOutputBuffer(outputIndex)
                    if (outputBuffer != null && info.size > 0 && muxerStarted &&
                        info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0
                    ) {
                        outputBuffer.position(info.offset)
                        outputBuffer.limit(info.offset + info.size)
                        muxer.writeSampleData(trackIndex, outputBuffer, info)
                    }
                    val eos = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    codec.releaseOutputBuffer(outputIndex, false)
                    if (eos) outputDone = true
                }
                if (outputDone) break
                outputIndex = codec.dequeueOutputBuffer(info, 0)
            }
        }
        if (muxerStarted) muxer.stop()
        val bytes = if (file.exists()) file.readBytes() else ByteArray(0)
        if (bytes.isEmpty()) null else bytes
    } catch (_: Exception) {
        null
    } finally {
        runCatching { codec?.stop() }
        runCatching { codec?.release() }
        runCatching { muxer?.release() }
        runCatching { file.delete() }
    }
}

fun hasAudioSignal(samples: ShortArray): Boolean {
    if (samples.isEmpty()) return false
    var sum = 0.0
    var peak = 0
    for (s in samples) {
        val v = s.toInt()
        if (kotlin.math.abs(v) > peak) peak = kotlin.math.abs(v)
        val d = v / 32768.0
        sum += d * d
    }
    val rms = sqrt(sum / samples.size)
    return peak > 300 && rms > 0.001
}

class SystemCaptureService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var worker: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val consent: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_CONSENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION") intent?.getParcelableExtra(EXTRA_CONSENT)
        }
        startForegroundWithNotification()
        if (consent == null) {
            finish(null)
            return START_NOT_STICKY
        }
        worker?.cancel()
        worker = scope.launch {
            val samples = try {
                withTimeoutOrNull(20000) { capturePlayback(consent) }
            } catch (e: CancellationException) {
                null
            } catch (_: Exception) {
                null
            }
            finish(samples)
        }
        return START_NOT_STICKY
    }

    private fun finish(samples: ShortArray?) {
        pending?.complete(samples)
        pending = null
        levelCallback = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onDestroy() {
        worker?.cancel()
        scope.cancel()
        pending?.complete(null)
        pending = null
        levelCallback = null
        super.onDestroy()
    }

    private fun startForegroundWithNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "听歌识曲", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = Notification.Builder(this, CHANNEL)
            .setContentTitle("ZYMusic 听歌识曲")
            .setContentText("正在采集系统声音…")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun capturePlayback(consent: Intent): ShortArray? {
        val manager = getSystemService(MediaProjectionManager::class.java)
        val projection = manager.getMediaProjection(Activity.RESULT_OK, consent) ?: return null
        val job = currentCoroutineContext()[Job]
        val callback = object : MediaProjection.Callback() {
            override fun onStop() {
                job?.cancel()
            }
        }
        return try {
            projection.registerCallback(callback, Handler(Looper.getMainLooper()))
            withContext(Dispatchers.IO) { readPlayback(projection) }
        } finally {
            runCatching { projection.unregisterCallback(callback) }
            runCatching { projection.stop() }
        }
    }

    private suspend fun readPlayback(projection: MediaProjection): ShortArray? {
        val config = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
            .build()
        val minBuffer = AudioRecord.getMinBufferSize(
            RECOGNIZE_SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) return null
        val recorder = try {
            AudioRecord.Builder()
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RECOGNIZE_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuffer * 2, 16384))
                .setAudioPlaybackCaptureConfig(config)
                .build()
        } catch (_: Exception) {
            return null
        }
        return try {
            if (recorder.state != AudioRecord.STATE_INITIALIZED) return null
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) return null
            val total = RECOGNIZE_SAMPLE_RATE * RECOGNIZE_DURATION_MS / 1000
            val samples = ShortArray(total)
            val chunk = ShortArray(4096)
            var offset = 0
            while (offset < total) {
                currentCoroutineContext().ensureActive()
                val count = recorder.read(chunk, 0, minOf(chunk.size, total - offset), AudioRecord.READ_NON_BLOCKING)
                if (count < 0) return null
                if (count == 0) {
                    delay(8)
                } else {
                    chunk.copyInto(samples, offset, 0, count)
                    offset += count
                    levelCallback?.invoke(pcmLevel(chunk, count))
                }
            }
            samples
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
    }

    companion object {
        private const val CHANNEL = "zymusic_recognize_capture"
        private const val NOTIFICATION_ID = 9107
        private const val EXTRA_CONSENT = "capture_consent"
        private var pending: CompletableDeferred<ShortArray?>? = null
        private var levelCallback: ((Float) -> Unit)? = null

        suspend fun capture(context: Context, consent: Intent, onLevel: (Float) -> Unit): ShortArray? {
            pending?.complete(null)
            val deferred = CompletableDeferred<ShortArray?>()
            pending = deferred
            levelCallback = onLevel
            return try {
                val command = Intent(context, SystemCaptureService::class.java)
                    .putExtra(EXTRA_CONSENT, consent)
                ContextCompat.startForegroundService(context, command)
                withTimeoutOrNull(25000) { deferred.await() }
            } catch (e: CancellationException) {
                runCatching { context.stopService(Intent(context, SystemCaptureService::class.java)) }
                throw e
            } catch (_: Exception) {
                null
            } finally {
                if (pending === deferred) pending = null
                levelCallback = null
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, SystemCaptureService::class.java)) }
        }
    }
}

private enum class RecognizeMode { MIC, SYSTEM }

private enum class RecognizePhase { IDLE, RECORDING, RECOGNIZING, RESULTS, ERROR }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecognizeScreen(
    cookie: String,
    paper: Color,
    ink: Color,
    muted: Color,
    cardBg: Color,
    chipBg: Color,
    accent: Color,
    onBack: () -> Unit,
    onPlay: (NeteaseTrack) -> Unit,
    onSearch: (String) -> Unit,
    onGoLogin: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(RecognizeMode.MIC) }
    var phase by remember { mutableStateOf(RecognizePhase.IDLE) }
    var errorText by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<RecognizedSong>>(emptyList()) }
    var remainingSec by remember { mutableIntStateOf(RECOGNIZE_DURATION_MS / 1000) }
    var level by remember { mutableFloatStateOf(0f) }
    val levels = remember { mutableStateListOf<Float>().apply { repeat(40) { add(0f) } } }
    var job by remember { mutableStateOf<Job?>(null) }
    var pendingSystem by remember { mutableStateOf(false) }

    fun pushLevel(value: Float) {
        level = value
        if (levels.size >= 40) levels.removeAt(0)
        levels.add(value)
    }

    fun resetLevels() {
        level = 0f
        levels.clear()
        repeat(40) { levels.add(0f) }
    }

    fun runRecognize(samples: ShortArray?) {
        if (samples == null) {
            phase = RecognizePhase.ERROR
            errorText = if (mode == RecognizeMode.SYSTEM) {
                "系统声音采集失败：请确认已允许录制，并让音乐保持播放后重试"
            } else {
                "录音失败：麦克风可能被占用，请重试"
            }
            return
        }
        if (!hasAudioSignal(samples)) {
            phase = RecognizePhase.ERROR
            errorText = if (mode == RecognizeMode.SYSTEM) {
                "没有采集到声音：请让其他应用的音乐保持播放，再重试"
            } else {
                "没有听清声音：请靠近音源、调大音量后重试"
            }
            return
        }
        phase = RecognizePhase.RECOGNIZING
        job = scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                MultiRecognize.recognize(context, cookie, samples)
            }
            when (outcome) {
                is RecognizeOutcome.Matched -> {
                    results = outcome.songs
                    phase = RecognizePhase.RESULTS
                }
                RecognizeOutcome.NoMatch -> {
                    phase = RecognizePhase.ERROR
                    errorText = "没听出来这首歌：换个片段、靠近音源或调大音量再试"
                }
                is RecognizeOutcome.Failed -> {
                    phase = RecognizePhase.ERROR
                    errorText = outcome.message
                }
            }
        }
    }

    fun startMic() {
        resetLevels()
        remainingSec = RECOGNIZE_DURATION_MS / 1000
        phase = RecognizePhase.RECORDING
        job = scope.launch {
            val samples = recordMicPcm { value ->
                scope.launch(Dispatchers.Main) { pushLevel(value) }
            }
            runRecognize(samples)
        }
    }

    fun startSystem(consent: Intent) {
        resetLevels()
        remainingSec = RECOGNIZE_DURATION_MS / 1000
        phase = RecognizePhase.RECORDING
        job = scope.launch {
            val samples = SystemCaptureService.capture(context, consent) { value ->
                scope.launch(Dispatchers.Main) { pushLevel(value) }
            }
            runRecognize(samples)
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            startSystem(data)
        } else {
            phase = RecognizePhase.ERROR
            errorText = "未允许采集系统声音，无法识曲"
        }
    }

    fun requestSystemCapture() {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        runCatching { projectionLauncher.launch(manager.createScreenCaptureIntent()) }
            .onFailure {
                phase = RecognizePhase.ERROR
                errorText = "系统声音采集不可用：" + (it.message ?: "设备不支持")
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            phase = RecognizePhase.ERROR
            errorText = "未授予录音权限，无法识曲"
        } else if (pendingSystem) {
            pendingSystem = false
            requestSystemCapture()
        } else {
            startMic()
        }
    }

    fun start() {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (mode == RecognizeMode.MIC) {
            if (granted) startMic() else {
                pendingSystem = false
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            if (granted) requestSystemCapture() else {
                pendingSystem = true
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        SystemCaptureService.stop(context)
        phase = RecognizePhase.IDLE
        resetLevels()
    }

    DisposableEffect(Unit) {
        onDispose {
            job?.cancel()
            SystemCaptureService.stop(context)
        }
    }

    LaunchedEffect(phase) {
        if (phase == RecognizePhase.RECORDING) {
            remainingSec = RECOGNIZE_DURATION_MS / 1000
            while (remainingSec > 0) {
                delay(1000)
                remainingSec -= 1
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(paper).padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { cancel(); onBack() }, modifier = Modifier.size(42.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = ink)
            }
            Text("听歌识曲", color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp))
                .background(chipBg).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                RecognizeMode.MIC to "麦克风",
                RecognizeMode.SYSTEM to "系统声音"
            ).forEach { (value, label) ->
                val selected = mode == value
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(999.dp))
                        .background(if (selected) cardBg else Color.Transparent)
                        .clickable(enabled = phase != RecognizePhase.RECORDING && phase != RecognizePhase.RECOGNIZING) {
                            mode = value
                            if (phase == RecognizePhase.ERROR) phase = RecognizePhase.IDLE
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (value == RecognizeMode.MIC) Icons.Filled.Mic else Icons.Filled.Speaker,
                            contentDescription = null,
                            tint = if (selected) accent else muted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            label,
                            color = if (selected) ink else muted,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Text(
            if (mode == RecognizeMode.MIC) "靠近正在播放音乐的音源，录制约 10 秒"
            else "先让其他应用的音乐保持播放，再开始采集约 10 秒",
            color = muted, fontSize = 13.sp,
            modifier = Modifier.padding(top = 12.dp)
        )

        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 26.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(132.dp).clip(CircleShape)
                        .background(if (phase == RecognizePhase.RECORDING) accent else chipBg)
                        .clickable(enabled = phase == RecognizePhase.IDLE || phase == RecognizePhase.ERROR || phase == RecognizePhase.RESULTS) {
                            start()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when (phase) {
                        RecognizePhase.RECORDING -> Text(
                            remainingSec.toString(),
                            color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold
                        )
                        RecognizePhase.RECOGNIZING -> CircularProgressIndicator(color = accent)
                        else -> Icon(
                            if (mode == RecognizeMode.MIC) Icons.Filled.Mic else Icons.Filled.Speaker,
                            contentDescription = "开始识曲",
                            tint = accent, modifier = Modifier.size(52.dp)
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    when (phase) {
                        RecognizePhase.IDLE -> "点按开始识曲"
                        RecognizePhase.RECORDING -> "正在聆听…"
                        RecognizePhase.RECOGNIZING -> "正在识别…"
                        RecognizePhase.RESULTS -> "识别结果"
                        RecognizePhase.ERROR -> "识别未成功"
                    },
                    color = ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(top = 18.dp, start = 8.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            levels.forEach { value ->
                val barHeight = (6 + value * 220).coerceIn(6f, 58f)
                Box(
                    modifier = Modifier.weight(1f).height(barHeight.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (phase == RecognizePhase.RECORDING) accent else chipBg)
                )
            }
        }

        if (phase == RecognizePhase.RECORDING || phase == RecognizePhase.RECOGNIZING) {
            Box(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 18.dp)
                    .clip(RoundedCornerShape(999.dp)).background(chipBg)
                    .clickable { cancel() }.padding(horizontal = 22.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("取消", color = ink, fontSize = 14.sp)
                }
            }
        }

        if (phase == RecognizePhase.ERROR) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                    .clip(RoundedCornerShape(20.dp)).background(cardBg).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(errorText, color = ink, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(chipBg)
                            .clickable { start() }.padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text("再试一次", color = ink, fontSize = 14.sp)
                    }
                }
            }
        }

        if (phase == RecognizePhase.RESULTS) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                            .background(cardBg)
                            .combinedClickable(
                                onClick = { onPlay(item.track) },
                                onLongClick = { onSearch(item.track.name + " " + item.track.artists) }
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(item.track.coverUrl, Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.track.name, color = ink, fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold, maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                item.track.artists.ifBlank { "未知歌手" } +
                                    if (item.startMs > 0) " · 匹配于 " + formatRecognizeTime(item.startMs) else "",
                                color = muted, fontSize = 12.5.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSearch(item.track.name + " " + item.track.artists) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "搜索同名", tint = muted, modifier = Modifier.size(20.dp))
                        }
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(accent)
                                .clickable { onPlay(item.track) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "播放", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(chipBg)
                                .clickable { start() }.padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("再识一首", color = ink, fontSize = 14.sp)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        Text(
            "录音只上传到你的网易云账号识别，不保存、不转发到我们的服务器",
            color = muted, fontSize = 11.5.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 18.dp, top = 10.dp)
        )
    }
}

private fun formatRecognizeTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
