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
                val m4a = encodeAacM4a(context, samples)
                if (m4a == null) {
                    RecognizeOutcome.Failed("录音编码失败，请重试")
                } else {
                    NeteaseRecognize.recognize(cookie, m4a, RECOGNIZE_DURATION_MS / 1000)
                }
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
        if (cookie.isBlank()) {
            phase = RecognizePhase.ERROR
            errorText = "听歌识曲需要先登录网易云账号"
            return
        }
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

        if (cookie.isBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                    .clip(RoundedCornerShape(18.dp)).background(chipBg).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "识曲走你的网易云账号，需要先登录网易云",
                    color = ink, fontSize = 14.sp, modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(accent)
                        .clickable { onGoLogin() }.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("去登录", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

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
                    if (cookie.isBlank()) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(accent)
                                .clickable { onGoLogin() }.padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text("去登录网易云", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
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
