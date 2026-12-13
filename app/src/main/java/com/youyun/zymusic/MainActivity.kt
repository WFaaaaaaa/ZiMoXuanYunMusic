package com.youyun.zymusic

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.util.LruCache
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape as RRS
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.mocharealm.accompanist.lyrics.core.model.SyncedLyrics
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeAlignment
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeLine
import com.mocharealm.accompanist.lyrics.core.model.karaoke.KaraokeSyllable
import com.mocharealm.accompanist.lyrics.ui.composable.lyrics.KaraokeLyricsView
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

private var Paper by mutableStateOf(Color(0xFFF7F9FF))
private val VinylOrange = Color(0xFF5B8DEF)
private var Ink by mutableStateOf(Color(0xFF1B2340))
private var Muted by mutableStateOf(Color(0xFF8A94B8))
private var CardBg by mutableStateOf(Color(0xFFFFFFFF))
private var IsDarkTheme by mutableStateOf(false)

private fun applyAppTheme(dark: Boolean) {
    IsDarkTheme = dark
    if (dark) {
        Paper = Color(0xFF0E1424)
        Ink = Color(0xFFF2F5FF)
        Muted = Color(0xFF9AA7C7)
        CardBg = Color(0xFF1A2338)
        ChipBg = Color(0xFF1E2A44)
        SoftBlue = Color(0xFF2A3D63)
    } else {
        Paper = Color(0xFFF7F9FF)
        Ink = Color(0xFF1B2340)
        Muted = Color(0xFF8A94B8)
        CardBg = Color(0xFFFFFFFF)
        ChipBg = Color(0xFFEAF1FF)
        SoftBlue = Color(0xFFDCE9FF)
    }
}

data class LocalSong(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri
)

data class QueueItem(
    val title: String,
    val artist: String,
    val localUri: Uri? = null,
    val neteaseId: Long? = null,
    val coverUrl: String = "",
    val album: String = ""
)

data class SavedTrack(
    val title: String,
    val artist: String,
    val neteaseId: Long? = null,
    val localUri: String = "",
    val coverUrl: String = "",
    val album: String = ""
) {
    fun key(): String = neteaseId?.let { "n:$it" } ?: "l:$localUri:$title"
    fun toQueueItem(): QueueItem = QueueItem(
        title = title,
        artist = artist,
        localUri = localUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) },
        neteaseId = neteaseId,
        coverUrl = coverUrl,
        album = album
    )
}

private fun QueueItem.toSavedTrack(): SavedTrack = SavedTrack(
    title = title,
    artist = artist,
    neteaseId = neteaseId,
    localUri = localUri?.toString().orEmpty(),
    coverUrl = coverUrl,
    album = album
)

private fun loadSavedTracks(prefs: android.content.SharedPreferences, key: String): MutableList<SavedTrack> {
    val raw = prefs.getString(key, "") ?: ""
    if (raw.isBlank()) return mutableListOf()
    return runCatching {
        val arr = JSONArray(raw)
        MutableList(arr.length()) { i ->
            val item = arr.optJSONObject(i) ?: JSONObject()
            SavedTrack(
                title = item.optString("title"),
                artist = item.optString("artist"),
                neteaseId = item.optLong("neteaseId", 0L).takeIf { it > 0 },
                localUri = item.optString("localUri"),
                coverUrl = item.optString("coverUrl"),
                album = item.optString("album")
            )
        }.filter { it.title.isNotBlank() }.toMutableList()
    }.getOrDefault(mutableListOf())
}

private fun saveSavedTracks(prefs: android.content.SharedPreferences, key: String, tracks: List<SavedTrack>) {
    val arr = JSONArray()
    tracks.forEach { track ->
        arr.put(
            JSONObject()
                .put("title", track.title)
                .put("artist", track.artist)
                .put("neteaseId", track.neteaseId ?: 0L)
                .put("localUri", track.localUri)
                .put("coverUrl", track.coverUrl)
                .put("album", track.album)
        )
    }
    prefs.edit().putString(key, arr.toString()).apply()
}

object ImageCache {
    private val memory = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun cached(url: String): Bitmap? = memory.get(url)

    fun load(context: Context, url: String): Bitmap? {
        memory.get(url)?.let { return it }
        val dir = File(context.cacheDir, "image_cache").apply { mkdirs() }
        val name = MessageDigest.getInstance("MD5").digest(url.toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val file = File(dir, name)
        val bitmap = if (file.exists() && file.length() > 0) {
            decodeSampled(file.readBytes())
        } else {
            runCatching {
                val conn = java.net.URL(thumbnailUrl(url)).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("Referer", "https://music.163.com/")
                conn.inputStream.use { input ->
                    val bytes = input.readBytes()
                    runCatching { file.writeBytes(bytes) }
                    decodeSampled(bytes)
                }
            }.getOrNull()
        }
        if (bitmap != null) memory.put(url, bitmap)
        return bitmap
    }

    private fun thumbnailUrl(url: String): String {
        return if (url.contains("music.126.net") && !url.contains("param=")) {
            url + if (url.contains("?")) "&param=400y400" else "?param=400y400"
        } else url
    }

    private fun decodeSampled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    fun cacheSizeBytes(context: Context): Long {
        val dir = File(context.cacheDir, "image_cache")
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clear(context: Context) {
        memory.evictAll()
        File(context.cacheDir, "image_cache").listFiles()?.forEach { it.delete() }
    }
}

class PlayerEngine {
    private var player: MediaPlayer? = null
    var queue: List<QueueItem> = emptyList()
    var index: Int = -1
    var playing by mutableStateOf(false)
    var currentTitle by mutableStateOf("")
    var currentArtist by mutableStateOf("")
    var currentCover by mutableStateOf("")
    var currentAlbum by mutableStateOf("")
    var currentNeteaseId by mutableStateOf<Long?>(null)
    var qualityLabel by mutableStateOf("")
    var shuffle by mutableStateOf(false)
    var repeatOne by mutableStateOf(false)
    private var started = false
    private var attemptId = 0
    private var attemptStartedAt = 0L
    private var pendingError: String? = null
    private var failureReported = false
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var onNeedUrl: (suspend (Long) -> Pair<String, String>?)? = null
    var onError: ((String) -> Unit)? = null
    var onTrackStarted: ((QueueItem) -> Unit)? = null
    var effectPreset: String = "original"
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var scope: kotlinx.coroutines.CoroutineScope? = null

    fun attach(scope: kotlinx.coroutines.CoroutineScope) {
        this.scope = scope
        scope.launch {
            while (true) {
                val p = player
                if (p != null) {
                    runCatching {
                        positionMs = p.currentPosition.toLong()
                        durationMs = p.duration.toLong().coerceAtLeast(0)
                        playing = p.isPlaying
                    }
                }
                delay(50)
            }
        }
    }

    fun playQueue(items: List<QueueItem>, startIndex: Int) {
        queue = items
        playAt(startIndex)
    }

    fun restore(
        items: List<QueueItem>,
        startIndex: Int,
        position: Long,
        duration: Long,
        quality: String,
        shuffleMode: Boolean,
        repeatMode: Boolean
    ) {
        if (items.isEmpty() || startIndex !in items.indices) return
        queue = items
        index = startIndex
        val item = items[startIndex]
        currentTitle = item.title
        currentArtist = item.artist
        currentCover = item.coverUrl
        currentAlbum = item.album
        currentNeteaseId = item.neteaseId
        positionMs = position.coerceAtLeast(0)
        durationMs = duration.coerceAtLeast(0)
        qualityLabel = quality
        shuffle = shuffleMode
        repeatOne = repeatMode
        playing = false
        started = false
    }

    private fun beginAttempt(): Int {
        attemptId++
        val attempt = attemptId
        attemptStartedAt = System.currentTimeMillis()
        pendingError = null
        failureReported = false
        started = false
        scope?.launch {
            delay(5000)
            if (attempt == attemptId && !started && !failureReported) {
                val actuallyPlaying = runCatching { player?.isPlaying == true }.getOrDefault(false)
                if (!actuallyPlaying) {
                    failureReported = true
                    playing = false
                    onError?.invoke(pendingError ?: "播放失败，5 秒内没有开始播放，请换一首或降低音质试试")
                }
            }
        }
        return attempt
    }

    private fun recordPendingError(attempt: Int, message: String) {
        if (attempt != attemptId || started) return
        pendingError = message
        val elapsed = System.currentTimeMillis() - attemptStartedAt
        if (elapsed >= 5000 && !failureReported) {
            failureReported = true
            playing = false
            onError?.invoke(message)
        }
    }

    fun playAt(i: Int, resumePositionMs: Long = 0L) {
        if (i !in queue.indices) return
        index = i
        val item = queue[i]
        currentTitle = item.title
        currentArtist = item.artist
        currentCover = item.coverUrl
        currentAlbum = item.album
        currentNeteaseId = item.neteaseId
        val attempt = beginAttempt()
        onTrackStarted?.invoke(item)
        positionMs = resumePositionMs.coerceAtLeast(0)
        if (resumePositionMs <= 0) durationMs = 0
        scope?.launch {
            val source: Any? = when {
                item.localUri != null -> item.localUri
                item.neteaseId != null -> {
                    val resolved = withContext(Dispatchers.IO) { onNeedUrl?.invoke(item.neteaseId) }
                    val url = resolved?.first
                    if (url.isNullOrBlank()) {
                        recordPendingError(attempt, "播放失败，这首歌拿不到播放地址，可能需要 VIP 或版权受限")
                        return@launch
                    }
                    qualityLabel = Netease.qualityLevels.firstOrNull { it.first == resolved.second }?.second.orEmpty()
                    url
                }
                else -> null
            }
            if (source == null) return@launch
            withContext(Dispatchers.Main) { startPlayer(source, attempt, resumePositionMs) }
        }
    }

    private fun startPlayer(source: Any, attempt: Int, resumePositionMs: Long = 0L) {
        runCatching {
            player?.release()
            val mp = MediaPlayer()
            player = mp
            when (source) {
                is Uri -> mp.setDataSource(AppContextHolder.context, source)
                is String -> mp.setDataSource(source)
            }
            mp.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setOnPreparedListener {
                if (attempt != attemptId) return@setOnPreparedListener
                durationMs = it.duration.toLong().coerceAtLeast(0)
                if (resumePositionMs > 0) {
                    runCatching { it.seekTo(resumePositionMs.coerceAtMost(durationMs).toInt()) }
                    positionMs = resumePositionMs.coerceAtMost(durationMs)
                }
                applyEffect()
                it.start()
                started = true
                pendingError = null
                playing = true
            }
            mp.setOnCompletionListener {
                if (repeatOne) playAt(index) else next()
            }
            mp.setOnErrorListener { mp2, _, _ ->
                if (started || runCatching { mp2.isPlaying }.getOrDefault(false)) {
                    started = true
                    pendingError = null
                } else {
                    recordPendingError(attempt, "播放失败，5 秒内没有开始播放，请换一首或降低音质试试")
                }
                true
            }
            mp.prepareAsync()
        }.onFailure {
            recordPendingError(attempt, "播放失败，5 秒内没有开始播放，请换一首或降低音质试试")
        }
    }

    fun updateEffectPreset(preset: String) {
        effectPreset = preset
        applyEffect()
    }

    private fun applyEffect() {
        val mp = player ?: return
        runCatching {
            equalizer?.release()
            bassBoost?.release()
            equalizer = null
            bassBoost = null
            if (effectPreset == "original") return
            val gains = when (effectPreset) {
                "pop" -> listOf(2, 4, 6, 4, 2)
                "rock" -> listOf(6, 3, -1, 3, 6)
                "classical" -> listOf(4, 3, 1, 3, 5)
                "vocal" -> listOf(-2, 2, 6, 5, 1)
                "bass" -> listOf(8, 6, 2, 0, -1)
                else -> listOf(0, 0, 0, 0, 0)
            }
            val eq = Equalizer(0, mp.audioSessionId)
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            for (band in 0 until bands) {
                val gainDb = gains[(band * gains.size / bands).coerceIn(0, gains.lastIndex)]
                val level = (gainDb * 100).toShort().coerceIn(range[0], range[1])
                eq.setBandLevel(band.toShort(), level)
            }
            eq.enabled = true
            equalizer = eq
            if (effectPreset == "bass" || effectPreset == "rock") {
                val boost = BassBoost(0, mp.audioSessionId)
                boost.setStrength(if (effectPreset == "bass") 800 else 450)
                boost.enabled = true
                bassBoost = boost
            }
        }
    }

    fun toggle() {
        val p = player
        if (p == null) {
            if (index in queue.indices) playAt(index, positionMs)
            return
        }
        if (p.isPlaying) {
            p.pause()
            playing = false
        } else {
            runCatching {
                p.start()
                started = true
                pendingError = null
                playing = true
            }.onFailure {
                if (index in queue.indices) playAt(index, positionMs)
            }
        }
    }

    fun next() {
        if (queue.isEmpty()) return
        if (shuffle && queue.size > 1) {
            var target = index
            while (target == index) target = queue.indices.random()
            playAt(target)
        } else {
            playAt((index + 1) % queue.size)
        }
    }

    fun previous() {
        if (queue.isEmpty()) return
        playAt((index - 1 + queue.size) % queue.size)
    }

    fun seekTo(ms: Long) {
        val target = ms.coerceAtLeast(0)
        runCatching { player?.seekTo(target.toInt()) }
        positionMs = target
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        player?.release()
        player = null
    }
}

object AppContextHolder {
    lateinit var context: Context
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContextHolder.context = applicationContext
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = android.graphics.Color.rgb(247, 249, 255)
        window.navigationBarColor = android.graphics.Color.WHITE
        WindowInsetsControllerCompat(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
            show(WindowInsetsCompat.Type.navigationBars())
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent {
            MaterialTheme(
                colorScheme = if (IsDarkTheme) darkColorScheme(
                    primary = VinylOrange,
                    background = Paper,
                    surface = CardBg,
                    onBackground = Ink,
                    onSurface = Ink
                ) else lightColorScheme(
                    primary = VinylOrange,
                    background = Paper,
                    surface = CardBg,
                    onBackground = Ink,
                    onSurface = Ink
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                    ZYMusicApp()
                }
            }
        }
    }
}

private fun loadLocalSongs(context: Context): List<LocalSong> {
    val songs = mutableListOf<LocalSong>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 10000"
    context.contentResolver.query(
        collection, projection, selection, null,
        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            songs.add(
                LocalSong(
                    id = id,
                    title = cursor.getString(titleCol) ?: "未知歌曲",
                    artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "未知歌手",
                    album = cursor.getString(albumCol) ?: "",
                    durationMs = cursor.getLong(durationCol),
                    uri = ContentUris.withAppendedId(collection, id)
                )
            )
        }
    }
    return songs
}

private fun formatMs(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSec = ms / 1000
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

private fun makeQrBitmap(content: String, size: Int = 720): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bitmap
}

private var ChipBg by mutableStateOf(Color(0xFFEAF1FF))
private var SoftBlue by mutableStateOf(Color(0xFFDCE9FF))

@Composable
fun SectionTitle(title: String, action: String = "", onAction: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Box(Modifier.size(width = 4.dp, height = 18.dp).clip(RoundedCornerShape(2.dp)).background(VinylOrange))
        Spacer(Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Ink, modifier = Modifier.weight(1f))
        if (action.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.then(if (onAction != null) Modifier.clickable { onAction() }.padding(vertical = 6.dp) else Modifier)
            ) {
                Text(action, color = Muted, fontSize = 13.sp)
                if (onAction != null) Icon(Icons.Filled.ChevronRight, contentDescription = action, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun PlaylistGridCard(playlist: NeteasePlaylist, onClick: () -> Unit) {
    Column(modifier = Modifier.clickable { onClick() }) {
        Box {
            CoverImage(playlist.coverUrl, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)))
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(
                    if (playlist.playCount > 0) formatCount(playlist.playCount) else "${playlist.trackCount}首",
                    color = Color.White, fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(playlist.name, fontSize = 13.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun formatCount(count: Long): String = when {
    count >= 100000000 -> "%.1f亿".format(count / 100000000.0)
    count >= 10000 -> "%.1f万".format(count / 10000.0)
    else -> count.toString()
}

@Composable
fun TrackRow(track: NeteaseTrack, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(track.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.name, color = if (isCurrent) VinylOrange else Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artists} · ${track.album}", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(formatMs(track.durationMs), color = Muted, fontSize = 12.sp)
    }
}

private sealed class AppRoute(val key: String) {
    data class Playlist(val playlist: NeteasePlaylist) : AppRoute("playlist-${playlist.id}")
    object Local : AppRoute("local")
    object MorePlaylists : AppRoute("more-playlists")
    data class Saved(val title: String) : AppRoute("saved-$title")
    object Settings : AppRoute("settings")
    data class Search(val initialTab: Int) : AppRoute("search-$initialTab-${System.nanoTime()}")
    object Player : AppRoute("player")
}

@Composable
private fun AnimatedRoute(content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(animationSpec = tween(320)) { it / 3 } + fadeIn(tween(260)),
        exit = slideOutHorizontally(animationSpec = tween(240)) { it / 3 } + fadeOut(tween(200))
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZYMusicApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { PlayerEngine() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var toast by remember { mutableStateOf("") }
    val routeStack = remember { mutableStateListOf<AppRoute>() }

    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var cookie by remember { mutableStateOf(prefs.getString("netease_cookie", "") ?: "") }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "system") ?: "system") }
    val systemDark = isSystemInDarkTheme()
    val darkTheme = themeMode == "dark" || (themeMode == "system" && systemDark)
    LaunchedEffect(darkTheme) {
        applyAppTheme(darkTheme)
        val activity = context as? android.app.Activity
        activity?.window?.statusBarColor = if (darkTheme) android.graphics.Color.rgb(14, 20, 36) else android.graphics.Color.rgb(247, 249, 255)
        activity?.window?.navigationBarColor = if (darkTheme) android.graphics.Color.rgb(26, 35, 56) else android.graphics.Color.WHITE
        activity?.window?.let { window ->
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    var quality by remember { mutableStateOf(prefs.getString("netease_quality", "lossless") ?: "lossless") }
    var effect by remember { mutableStateOf(prefs.getString("audio_effect", "original") ?: "original") }
    var profile by remember { mutableStateOf<NeteaseProfile?>(null) }
    val myPlaylists = remember { mutableStateListOf<NeteasePlaylist>() }
    val recommended = remember { mutableStateListOf<NeteasePlaylist>() }
    val recentTracks = remember { mutableStateListOf<SavedTrack>().apply { addAll(loadSavedTracks(prefs, "recent_tracks")) } }
    val favoriteTracks = remember { mutableStateListOf<SavedTrack>().apply { addAll(loadSavedTracks(prefs, "favorite_tracks")) } }
    var accountLoading by remember { mutableStateOf(false) }
    var recommendedLoading by remember { mutableStateOf(false) }

    fun push(route: AppRoute) {
        if (routeStack.lastOrNull()?.key != route.key) routeStack.add(route)
    }

    fun popRoute() {
        if (routeStack.isNotEmpty()) routeStack.removeAt(routeStack.lastIndex)
    }

    BackHandler(enabled = routeStack.isNotEmpty()) { popRoute() }
    BackHandler(enabled = routeStack.isEmpty() && tab != 0) { tab = 0 }

    fun loadAccount() {
        if (cookie.isBlank()) return
        accountLoading = true
        scope.launch {
            runCatching {
                val p = withContext(Dispatchers.IO) { Netease.fetchProfile(cookie) }
                if (p == null) {
                    cookie = ""
                    prefs.edit().putString("netease_cookie", "").apply()
                    toast = "网易云登录已失效，请重新扫码"
                } else {
                    profile = p
                    val list = withContext(Dispatchers.IO) { Netease.fetchUserPlaylists(p.userId, cookie) }
                    myPlaylists.clear()
                    myPlaylists.addAll(list)
                }
            }.onFailure { toast = "获取歌单失败：${it.message}" }
            accountLoading = false
        }
    }

    fun loadRecommended() {
        recommendedLoading = true
        scope.launch {
            val list = withContext(Dispatchers.IO) { Netease.fetchRecommendedPlaylists(cookie.ifBlank { null }, 30) }
            if (list.isNotEmpty()) {
                recommended.clear()
                recommended.addAll(list)
            }
            recommendedLoading = false
        }
    }

    fun currentSavedTrack(): SavedTrack? {
        if (engine.currentTitle.isBlank()) return null
        return SavedTrack(
            title = engine.currentTitle,
            artist = engine.currentArtist,
            neteaseId = engine.currentNeteaseId,
            localUri = engine.queue.getOrNull(engine.index)?.localUri?.toString().orEmpty(),
            coverUrl = engine.currentCover,
            album = engine.currentAlbum
        )
    }

    fun toggleFavoriteCurrent() {
        val track = currentSavedTrack() ?: return
        val existing = favoriteTracks.firstOrNull { it.key() == track.key() }
        if (existing != null) {
            favoriteTracks.remove(existing)
            toast = "已取消收藏"
        } else {
            favoriteTracks.add(0, track)
            toast = "已加入我喜欢"
        }
        saveSavedTracks(prefs, "favorite_tracks", favoriteTracks)
    }

    fun savePlaybackState() {
        if (engine.queue.isEmpty() || engine.index !in engine.queue.indices) return
        saveSavedTracks(prefs, "playback_queue", engine.queue.map { it.toSavedTrack() })
        prefs.edit()
            .putInt("playback_index", engine.index)
            .putLong("playback_position", engine.positionMs)
            .putLong("playback_duration", engine.durationMs)
            .putString("playback_quality_label", engine.qualityLabel)
            .putBoolean("playback_shuffle", engine.shuffle)
            .putBoolean("playback_repeat_one", engine.repeatOne)
            .apply()
    }

    LaunchedEffect(Unit) {
        engine.attach(scope)
        engine.onError = { toast = it }
        engine.effectPreset = effect
        engine.onNeedUrl = { songId -> Netease.fetchSongUrl(songId, cookie.ifBlank { null }, quality) }
        engine.onTrackStarted = { item ->
            val saved = item.toSavedTrack()
            recentTracks.removeAll { it.key() == saved.key() }
            recentTracks.add(0, saved)
            while (recentTracks.size > 50) recentTracks.removeAt(recentTracks.lastIndex)
            saveSavedTracks(prefs, "recent_tracks", recentTracks)
        }
        val savedQueue = loadSavedTracks(prefs, "playback_queue")
        if (savedQueue.isNotEmpty()) {
            engine.restore(
                items = savedQueue.map { it.toQueueItem() },
                startIndex = prefs.getInt("playback_index", 0),
                position = prefs.getLong("playback_position", 0L),
                duration = prefs.getLong("playback_duration", 0L),
                quality = prefs.getString("playback_quality_label", "") ?: "",
                shuffleMode = prefs.getBoolean("playback_shuffle", false),
                repeatMode = prefs.getBoolean("playback_repeat_one", false)
            )
        }
        loadRecommended()
        if (cookie.isNotBlank()) loadAccount()
    }
    LaunchedEffect(cookie, quality) {
        engine.onNeedUrl = { songId -> Netease.fetchSongUrl(songId, cookie.ifBlank { null }, quality) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            savePlaybackState()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            savePlaybackState()
            engine.release()
        }
    }
    LaunchedEffect(toast) {
        if (toast.isNotBlank()) {
            delay(3000)
            toast = ""
        }
    }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1700)
        showSplash = false
    }

    Box(modifier = Modifier.fillMaxSize().background(Paper)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (slideInHorizontally(tween(280)) { if (targetState > initialState) it / 4 else -it / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { if (targetState > initialState) -it / 4 else it / 4 } + fadeOut(tween(180)))
                    },
                    label = "main-tab"
                ) { currentTab ->
                    when (currentTab) {
                        0 -> HomeScreen(
                            engine = engine, recommended = recommended,
                            onSearch = { push(AppRoute.Search(0)) },
                            onAlbums = { push(AppRoute.Search(2)) },
                            onLocal = { push(AppRoute.Local) },
                            onFavorites = { push(AppRoute.Saved("我喜欢")) },
                            onPlaylist = { push(AppRoute.Playlist(it)) },
                            onMorePlaylists = { push(AppRoute.MorePlaylists) }
                        )
                        1 -> PlaylistsScreen(
                            playlists = myPlaylists,
                            recommended = recommended,
                            recentTracks = recentTracks,
                            engine = engine,
                            loggedIn = cookie.isNotBlank(), loading = accountLoading,
                            onSearch = { push(AppRoute.Search(0)) },
                            onPlaylist = { push(AppRoute.Playlist(it)) },
                            onLogin = { tab = 2 },
                            onRefreshRecommended = { loadRecommended() }
                        )
                        else -> MineScreen(
                            profile = profile, loggedIn = cookie.isNotBlank(),
                            playlistCount = myPlaylists.size,
                            favoriteCount = favoriteTracks.size,
                            onLoginSuccess = { newCookie ->
                                cookie = newCookie
                                prefs.edit().putString("netease_cookie", newCookie).apply()
                                loadAccount()
                                loadRecommended()
                            },
                            onLogout = {
                                cookie = ""
                                profile = null
                                myPlaylists.clear()
                                prefs.edit().putString("netease_cookie", "").apply()
                                toast = "已退出网易云登录"
                            },
                            onLocal = { push(AppRoute.Local) },
                            onRecent = { push(AppRoute.Saved("最近播放")) },
                            onFavorites = { push(AppRoute.Saved("我喜欢")) },
                            onSettings = { push(AppRoute.Settings) },
                            onPlaylists = { tab = 1 },
                            onToast = { toast = it }
                        )
                    }
                }
            }
            BottomNav(tab) { tab = it }
        }

        routeStack.forEachIndexed { routeIndex, route ->
            val isTop = routeIndex == routeStack.lastIndex
            Box(
                modifier = Modifier.fillMaxSize()
                    .alpha(if (isTop) 1f else 0f)
                    .background(Paper)
            ) {
                AnimatedRoute {
                    when (route) {
                        is AppRoute.Playlist -> Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                            PlaylistDetailScreen(
                                playlist = route.playlist, engine = engine, cookie = cookie,
                                onBack = { popRoute() }, onToast = { toast = it }
                            )
                        }
                        AppRoute.Local -> Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                            LocalMusicScreen(engine, onBack = { popRoute() }) { toast = it }
                        }
                        AppRoute.MorePlaylists -> MorePlaylistsScreen(
                            playlists = recommended,
                            loading = recommendedLoading,
                            onBack = { popRoute() },
                            onRefresh = { loadRecommended() },
                            onPlaylist = { push(AppRoute.Playlist(it)) }
                        )
                        is AppRoute.Saved -> SavedTracksScreen(
                            title = route.title,
                            tracks = if (route.title == "我喜欢") favoriteTracks else recentTracks,
                            engine = engine,
                            onBack = { popRoute() },
                            onRemove = { track ->
                                if (route.title == "我喜欢") {
                                    favoriteTracks.remove(track)
                                    saveSavedTracks(prefs, "favorite_tracks", favoriteTracks)
                                } else {
                                    recentTracks.remove(track)
                                    saveSavedTracks(prefs, "recent_tracks", recentTracks)
                                }
                            },
                            onClear = {
                                if (route.title == "我喜欢") {
                                    favoriteTracks.clear()
                                    saveSavedTracks(prefs, "favorite_tracks", favoriteTracks)
                                } else {
                                    recentTracks.clear()
                                    saveSavedTracks(prefs, "recent_tracks", recentTracks)
                                }
                            }
                        )
                        AppRoute.Settings -> SettingsScreen(
                            themeMode = themeMode,
                            onThemeModeChange = { mode ->
                                themeMode = mode
                                prefs.edit().putString("theme_mode", mode).apply()
                            },
                            quality = quality,
                            effect = effect,
                            onQualityChange = { q ->
                                quality = q
                                prefs.edit().putString("netease_quality", q).apply()
                            },
                            onEffectChange = { value ->
                                effect = value
                                prefs.edit().putString("audio_effect", value).apply()
                                engine.updateEffectPreset(value)
                            },
                            onClearHistory = {
                                prefs.edit().remove("search_history").apply()
                                toast = "搜索历史已清空"
                            },
                            onClearRecent = {
                                recentTracks.clear()
                                saveSavedTracks(prefs, "recent_tracks", recentTracks)
                                toast = "最近播放已清空"
                            },
                            onToast = { toast = it },
                            onBack = { popRoute() }
                        )
                        is AppRoute.Search -> SearchScreen(
                            engine = engine,
                            cookie = cookie,
                            initialTab = route.initialTab,
                            onClose = { popRoute() },
                            onPlaylist = { push(AppRoute.Playlist(it)) },
                            onToast = { toast = it }
                        )
                        AppRoute.Player -> NowPlayingScreen(
                            engine = engine,
                            cookie = cookie,
                            isFavorite = currentSavedTrack()?.let { track -> favoriteTracks.any { it.key() == track.key() } } == true,
                            onToggleFavorite = { toggleFavoriteCurrent() },
                            onOpenSettings = { push(AppRoute.Settings) },
                            onToast = { toast = it },
                            onClose = { popRoute() }
                        )
                    }
                }
            }
        }

        val topRoute = routeStack.lastOrNull()
        if (topRoute !is AppRoute.Settings && topRoute !is AppRoute.Player) {
            AnimatedVisibility(
                visible = engine.currentTitle.isNotBlank(),
                enter = slideInVertically(tween(320)) { it } + fadeIn(tween(240)),
                exit = slideOutVertically(tween(240)) { it } + fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = if (routeStack.isEmpty()) 54.dp else 16.dp)
                    .zIndex(20f)
            ) {
                CapsulePlayer(engine) { push(AppRoute.Player) }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(520)),
            modifier = Modifier.fillMaxSize()
        ) {
            SplashScreen()
        }

        AnimatedVisibility(
            visible = toast.isNotBlank(),
            enter = slideInVertically(tween(240)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(bottom = if (routeStack.isEmpty() && engine.currentTitle.isNotBlank()) 172.dp else 84.dp)
        ) {
            Surface(color = Color.Black.copy(alpha = 0.78f), shape = RoundedCornerShape(18.dp), shadowElevation = 8.dp) {
                Text(
                    toast, color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.82f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 180f),
        label = "splash-logo"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(650),
        label = "splash-alpha"
    )
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(ChipBg, Paper, CardBg))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(contentAlpha)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = "ZYMusic",
                modifier = Modifier.size(132.dp)
                    .graphicsLayer(scaleX = logoScale, scaleY = logoScale)
                    .clip(RoundedCornerShape(32.dp))
            )
            Spacer(Modifier.height(22.dp))
            Text("ZYMusic", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("与音乐相伴，遇见更好的自己", color = Muted, fontSize = 14.sp)
        }
        Text(
            "Youyun",
            color = Muted.copy(alpha = 0.72f),
            fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp).alpha(contentAlpha)
        )
    }
}

@Composable
fun BottomNav(tab: Int, onSelect: (Int) -> Unit) {
    Surface(color = Paper, shadowElevation = 0.dp) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            val items = listOf(
                Triple(Icons.Outlined.Home, "主页", 0),
                Triple(Icons.Outlined.LibraryMusic, "歌单", 1),
                Triple(Icons.Outlined.Person, "我的", 2)
            )
            items.forEach { (icon, label, index) ->
                Column(
                    modifier = Modifier.weight(1f).clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val iconScale by animateFloatAsState(if (tab == index) 1.12f else 1f, spring(), label = "nav-icon")
                    Icon(
                        icon, contentDescription = label,
                        tint = if (tab == index) VinylOrange else Muted,
                        modifier = Modifier.size(26.dp).graphicsLayer(scaleX = iconScale, scaleY = iconScale)
                    )
                }
            }
        }
    }
}

@Composable
fun GlowLyricsView(lyrics: List<Netease.LyricLine>, positionMs: Long, onSeek: (Long) -> Unit) {
    val listState = rememberLazyListState()
    val currentIndex = remember(lyrics, positionMs) {
        val idx = lyrics.indexOfLast { it.timeMs <= positionMs }
        if (idx < 0) 0 else idx
    }
    LaunchedEffect(currentIndex) {
        if (!listState.isScrollInProgress && lyrics.isNotEmpty()) {
            listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp)
    ) {
        itemsIndexed(lyrics, key = { index, line -> "$index-${line.timeMs}" }) { index, line ->
            val isCurrent = index == currentIndex
            val distance = kotlin.math.abs(index - currentIndex)
            val alpha by animateFloatAsState(
                targetValue = when {
                    isCurrent -> 1f
                    distance == 1 -> 0.45f
                    distance == 2 -> 0.30f
                    else -> 0.18f
                },
                animationSpec = tween(durationMillis = 450),
                label = "lyric-alpha"
            )
            val scale by animateFloatAsState(
                targetValue = if (isCurrent) 1f else 0.94f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
                label = "lyric-scale"
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clickable { onSeek(line.timeMs) }
                    .padding(vertical = 10.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale, transformOrigin = TransformOrigin(0f, 0.5f))
                    .alpha(alpha)
            ) {
                if (isCurrent) {
                    val endMs = lyrics.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 4000)
                    val progress = if (endMs > line.timeMs) {
                        ((positionMs - line.timeMs).toFloat() / (endMs - line.timeMs)).coerceIn(0f, 1f)
                    } else 1f
                    val chars = line.text.toList()
                    val sungCount = (chars.size * progress).toInt()
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            chars.forEachIndexed { charIndex, char ->
                                val color = if (charIndex < sungCount) Ink else Ink.copy(alpha = 0.35f)
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = color))
                                append(char.toString())
                                pop()
                            }
                        },
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = line.text,
                        color = Ink,
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (line.translation.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = line.translation,
                        color = Muted,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CapsulePlayer(engine: PlayerEngine, onOpen: () -> Unit) {
    if (engine.currentTitle.isBlank()) return
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).zIndex(10f)) {
    Surface(
        color = CardBg.copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(ChipBg, CardBg, CardBg)),
                RoundedCornerShape(24.dp)
            )
            .clickable { onOpen() }
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val coverScale by animateFloatAsState(if (engine.playing) 1f else 0.88f, spring(), label = "capsule-cover")
                CoverImage(
                    engine.currentCover,
                    Modifier.size(30.dp).graphicsLayer(scaleX = coverScale, scaleY = coverScale)
                        .clip(RoundedCornerShape(15.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(engine.currentTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(engine.currentArtist, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { engine.previous() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Ink, modifier = Modifier.size(22.dp))
                }
                Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(30.dp).clickable { engine.toggle() }) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (engine.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (engine.playing) "暂停" else "播放", tint = Ink, modifier = Modifier.size(24.dp)
                        )
                    }
                }
                IconButton(onClick = { engine.next() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Ink, modifier = Modifier.size(22.dp))
                }
            }
            if (engine.durationMs > 0) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                        .height(2.dp).clip(RoundedCornerShape(1.dp)).background(SoftBlue)
                ) {
                    Box(
                        Modifier.fillMaxWidth((engine.positionMs.toFloat() / engine.durationMs).coerceIn(0f, 1f))
                            .height(2.dp).background(VinylOrange)
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
    }
}

@Composable
fun HomeScreen(
    engine: PlayerEngine,
    recommended: List<NeteasePlaylist>,
    onSearch: () -> Unit,
    onAlbums: () -> Unit,
    onLocal: () -> Unit,
    onFavorites: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onMorePlaylists: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(10.dp))
                Surface(
                    color = ChipBg, shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).clickable { onSearch() }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Muted)
                        Spacer(Modifier.width(8.dp))
                        Text("搜索歌曲、歌手、专辑...", color = Muted, fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF7FB2FF), Color(0xFFB9D6FF))))
                    .clickable { onMorePlaylists() }
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterStart)) {
                    Text("与音乐相伴", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("在旋律中，遇见更好的自己", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Surface(color = Color.White.copy(alpha = 0.28f), shape = RoundedCornerShape(16.dp)) {
                        Text("看看推荐歌单", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                Icon(
                    Icons.Filled.Album, contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(110.dp).align(Alignment.CenterEnd)
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val entries = listOf(
                    Triple(Icons.Filled.MusicNote, "全部歌曲", onLocal),
                    Triple(Icons.Filled.Album, "专辑", onAlbums),
                    Triple(Icons.Filled.Folder, "本地音乐", onLocal),
                    Triple(Icons.Filled.Favorite, "我喜欢", onFavorites)
                )
                entries.forEach { (icon, label, action) ->
                    Surface(
                        color = ChipBg, shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f).clickable { action() }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(icon, contentDescription = label, tint = Ink, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(label, fontSize = 13.sp, color = Ink)
                        }
                    }
                }
            }
            SectionTitle("推荐歌单", "查看更多", onMorePlaylists)
        }
        if (recommended.isEmpty()) {
            item { Text("推荐歌单加载中…", color = Muted, modifier = Modifier.padding(vertical = 16.dp)) }
        } else {
            val rows = recommended.take(9).chunked(3)
            itemsIndexed(rows) { _, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                    row.forEach { playlist ->
                        Box(modifier = Modifier.weight(1f)) { PlaylistGridCard(playlist) { onPlaylist(playlist) } }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun PlaylistsScreen(
    playlists: List<NeteasePlaylist>,
    recommended: List<NeteasePlaylist>,
    recentTracks: List<SavedTrack>,
    engine: PlayerEngine,
    loggedIn: Boolean,
    loading: Boolean,
    onSearch: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onLogin: () -> Unit,
    onRefreshRecommended: () -> Unit
) {
    var selectedTab by androidx.compose.runtime.remember { mutableIntStateOf(0) }
    var localQuery by rememberSaveable { mutableStateOf("") }
    val labels = listOf("我的歌单", "推荐歌单", "收藏歌单", "最近播放")
    val myOwn = playlists.filter { !it.subscribed }
    val subscribed = playlists.filter { it.subscribed }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Text("歌单", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = localQuery,
            onValueChange = { localQuery = it },
            placeholder = { Text("搜索本页歌单和歌曲", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (localQuery.isNotEmpty()) {
                    IconButton(onClick = { localQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "清除")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        )
        Spacer(Modifier.height(12.dp))
        if (localQuery.isNotBlank()) {
            val word = localQuery.trim()
            val matchedPlaylists = (playlists + recommended)
                .distinctBy { it.id }
                .filter { it.name.contains(word, ignoreCase = true) }
            val matchedTracks = recentTracks.filter {
                it.title.contains(word, ignoreCase = true) ||
                    it.artist.contains(word, ignoreCase = true) ||
                    it.album.contains(word, ignoreCase = true)
            }
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                if (matchedTracks.isNotEmpty()) {
                    item { SectionTitle("本页歌曲 (${matchedTracks.size})") }
                    itemsIndexed(matchedTracks, key = { _, track -> track.key() }) { _, track ->
                        SavedTrackRow(track, engine.currentTitle == track.title && engine.playing) {
                            engine.playQueue(matchedTracks.map { it.toQueueItem() }, matchedTracks.indexOf(track))
                        }
                    }
                }
                if (matchedPlaylists.isNotEmpty()) {
                    item { SectionTitle("本页歌单 (${matchedPlaylists.size})") }
                    itemsIndexed(matchedPlaylists, key = { _, playlist -> playlist.id }) { _, playlist ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onPlaylist(playlist) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverImage(playlist.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${playlist.trackCount} 首歌曲", color = Muted, fontSize = 12.sp)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                        }
                    }
                }
                if (matchedTracks.isEmpty() && matchedPlaylists.isEmpty()) {
                    item { EmptyText("本页没有找到“$word”") }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
            return@Column
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            labels.forEachIndexed { i, label ->
                val chipColor by animateColorAsState(if (selectedTab == i) SoftBlue else ChipBg, tween(240), label = "playlist-chip")
                Surface(
                    color = chipColor,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.wrapContentWidth().clickable { selectedTab = i }
                ) {
                    Text(
                        label, fontSize = 13.sp, maxLines = 1, softWrap = false,
                        color = if (selectedTab == i) VinylOrange else Muted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
        when (selectedTab) {
            0 -> {
                SectionTitle("我的歌单 (${myOwn.size})")
                when {
                    !loggedIn -> LoginPrompt(onLogin)
                    loading && playlists.isEmpty() -> LoadingBox()
                    myOwn.isEmpty() -> EmptyText("还没有自己创建的歌单")
                    else -> PlaylistGrid(myOwn, 96.dp, onPlaylist)
                }
            }
            1 -> {
                SectionTitle("推荐歌单 (${recommended.size})", "换一批", onRefreshRecommended)
                if (recommended.isEmpty()) LoadingBox() else PlaylistGrid(recommended, 96.dp, onPlaylist)
            }
            2 -> {
                SectionTitle("收藏歌单 (${subscribed.size})")
                when {
                    !loggedIn -> LoginPrompt(onLogin)
                    loading && playlists.isEmpty() -> LoadingBox()
                    subscribed.isEmpty() -> EmptyText("还没有收藏的歌单，去推荐歌单里逛逛吧")
                    else -> PlaylistGrid(subscribed, 96.dp, onPlaylist)
                }
            }
            else -> {
                SectionTitle("最近播放 (${recentTracks.size})")
                if (recentTracks.isEmpty()) {
                    EmptyText("还没有播放记录，点一首歌开始吧")
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                        itemsIndexed(recentTracks, key = { _, track -> track.key() }) { index, track ->
                            SavedTrackRow(track, engine.currentTitle == track.title && engine.playing) {
                                engine.playQueue(recentTracks.map { it.toQueueItem() }, index)
                            }
                        }
                        item { Spacer(Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = VinylOrange)
    }
}

@Composable
private fun EmptyText(text: String) {
    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LoginPrompt(onLogin: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 40.dp)) {
        Text("登录网易云后显示你的歌单", color = Muted)
        Spacer(Modifier.height(14.dp))
        Button(onClick = onLogin, colors = ButtonDefaults.buttonColors(containerColor = VinylOrange), shape = RoundedCornerShape(24.dp)) {
            Text("去扫码登录")
        }
    }
}

@Composable
private fun PlaylistGrid(playlists: List<NeteasePlaylist>, bottomPadding: androidx.compose.ui.unit.Dp = 0.dp, onPlaylist: (NeteasePlaylist) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier.fillMaxSize()
    ) {
        gridItemsIndexed(playlists, key = { _, p -> p.id }) { _, playlist ->
            PlaylistGridCard(playlist) { onPlaylist(playlist) }
        }
    }
}

@Composable
fun SavedTrackRow(track: SavedTrack, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(track.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, color = if (isCurrent) VinylOrange else Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · "), color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(if (isCurrent) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, tint = Muted)
    }
}

@Composable
fun MorePlaylistsScreen(
    playlists: List<NeteasePlaylist>,
    loading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
                Text("推荐歌单", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = "换一批", tint = VinylOrange) }
            }
            Text("来自网易云的推荐，点任意歌单查看歌曲", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            when {
                loading && playlists.isEmpty() -> LoadingBox()
                playlists.isEmpty() -> EmptyText("推荐歌单暂时没加载出来，点右上角刷新试试")
                else -> PlaylistGrid(playlists, onPlaylist = onPlaylist)
            }
        }
    }
}

@Composable
fun SavedTracksScreen(
    title: String,
    tracks: List<SavedTrack>,
    engine: PlayerEngine,
    onBack: () -> Unit,
    onRemove: (SavedTrack) -> Unit,
    onClear: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                if (tracks.isNotEmpty()) {
                    TextButton(onClick = onClear) { Text("清空", color = Muted) }
                }
            }
            Text("共 ${tracks.size} 首", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            if (tracks.isNotEmpty()) {
                Button(
                    onClick = { engine.playQueue(tracks.map { it.toQueueItem() }, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("播放全部")
                }
                Spacer(Modifier.height(8.dp))
            }
            if (tracks.isEmpty()) {
                EmptyText(if (title == "我喜欢") "还没有收藏的歌曲，在播放页点爱心添加" else "还没有播放记录")
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(tracks, key = { _, track -> track.key() }) { index, track ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                SavedTrackRow(track, engine.currentTitle == track.title && engine.playing) {
                                    engine.playQueue(tracks.map { it.toQueueItem() }, index)
                                }
                            }
                            IconButton(onClick = { onRemove(track) }) {
                                Icon(Icons.Filled.Close, contentDescription = "移除", tint = Muted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlist: NeteasePlaylist,
    engine: PlayerEngine,
    cookie: String,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val tracks = remember { mutableStateListOf<NeteaseTrack>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(playlist.id) {
        loading = true
        runCatching {
            val list = withContext(Dispatchers.IO) { Netease.fetchPlaylistTracks(playlist.id, cookie) }
            tracks.clear()
            tracks.addAll(list)
        }.onFailure { onToast("获取歌曲失败：${it.message}") }
        loading = false
    }
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(SoftBlue, Paper, Paper)))
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(20.dp), shadowElevation = 10.dp) {
                CoverImage(playlist.coverUrl, Modifier.size(122.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Text(
                    listOf(
                        "${if (tracks.isNotEmpty()) tracks.size else playlist.trackCount} 首歌曲",
                        if (playlist.playCount > 0) "播放 ${formatCount(playlist.playCount)}" else ""
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    color = Muted, fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (tracks.isNotEmpty()) {
                        engine.shuffle = false
                        engine.playQueue(tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, 0)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("播放全部", fontWeight = FontWeight.SemiBold)
            }
            Surface(
                color = CardBg.copy(alpha = 0.92f),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 3.dp,
                modifier = Modifier.weight(1f).height(48.dp).clickable {
                    if (tracks.isNotEmpty()) {
                        engine.shuffle = true
                        engine.repeatOne = false
                        engine.playQueue(
                            tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) },
                            tracks.indices.random()
                        )
                    }
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("随机播放", color = Ink, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = VinylOrange) }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackRow(track, engine.currentTitle == track.name && engine.playing) {
                        engine.playQueue(tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, index)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    engine: PlayerEngine,
    cookie: String,
    initialTab: Int = 0,
    onClose: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var loading by remember { mutableStateOf(false) }
    var searched by rememberSaveable { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var hotOffset by remember { mutableIntStateOf(0) }
    var openAlbum by remember { mutableStateOf<Netease.SearchAlbum?>(null) }
    var openArtist by remember { mutableStateOf<Netease.SearchArtist?>(null) }
    val songs = remember { mutableStateListOf<NeteaseTrack>() }
    val albums = remember { mutableStateListOf<Netease.SearchAlbum>() }
    val artists = remember { mutableStateListOf<Netease.SearchArtist>() }
    val playlists = remember { mutableStateListOf<NeteasePlaylist>() }
    val hot = remember { mutableStateListOf<String>() }
    val history = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getString("search_history", "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList())
        }
    }

    fun saveHistory() {
        prefs.edit().putString("search_history", history.joinToString("\n")).apply()
    }

    fun doSearch(keyword: String) {
        val word = keyword.trim()
        if (word.isEmpty()) return
        query = word
        loading = true
        searched = true
        openAlbum = null
        openArtist = null
        history.remove(word)
        history.add(0, word)
        while (history.size > 10) history.removeAt(history.lastIndex)
        saveHistory()
        searchJob?.cancel()
        searchJob = scope.launch {
            runCatching {
                coroutineScope {
                    val songsDeferred = async(Dispatchers.IO) { Netease.searchSongs(word, cookie.ifBlank { null }) }
                    val albumsDeferred = async(Dispatchers.IO) { Netease.searchAlbums(word, cookie.ifBlank { null }) }
                    val artistsDeferred = async(Dispatchers.IO) { Netease.searchArtists(word, cookie.ifBlank { null }) }
                    val playlistsDeferred = async(Dispatchers.IO) { Netease.searchPlaylists(word, cookie.ifBlank { null }) }
                    val songList = songsDeferred.await()
                    val albumList = albumsDeferred.await()
                    val artistList = artistsDeferred.await()
                    val playlistList = playlistsDeferred.await()
                    songs.clear(); songs.addAll(songList)
                    albums.clear(); albums.addAll(albumList)
                    artists.clear(); artists.addAll(artistList)
                    playlists.clear(); playlists.addAll(playlistList)
                }
            }.onFailure {
                if (it !is kotlinx.coroutines.CancellationException) onToast("搜索失败：${it.message}")
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        val list = withContext(Dispatchers.IO) { Netease.fetchHotSearch(cookie.ifBlank { null }) }
        hot.clear()
        hot.addAll(list)
    }

    BackHandler(enabled = openAlbum != null || openArtist != null || searched) {
        when {
            openAlbum != null -> openAlbum = null
            openArtist != null -> openArtist = null
            searched -> {
                searched = false
                query = ""
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        when {
            openAlbum != null -> AlbumDetailScreen(
                album = openAlbum!!,
                engine = engine,
                cookie = cookie,
                onBack = { openAlbum = null },
                onToast = onToast
            )
            openArtist != null -> ArtistDetailScreen(
                artist = openArtist!!,
                engine = engine,
                cookie = cookie,
                onBack = { openArtist = null },
                onToast = onToast
            )
            else -> Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (searched) {
                                searched = false
                                query = ""
                            } else onClose()
                        },
                        modifier = Modifier.size(34.dp).offset(x = (-7).dp)
                    ) {
                        Icon(
                            Icons.Filled.KeyboardArrowLeft,
                            contentDescription = "返回",
                            tint = Ink,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("搜索歌曲、歌手、专辑...", fontSize = 14.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "清除")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { doSearch(query) },
                            onDone = { doSearch(query) }
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
                if (!searched) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        if (hot.isNotEmpty()) {
                            item {
                                SectionTitle("热门搜索", "换一换") {
                                    hotOffset = if (hot.size <= 8) 0 else (hotOffset + 8) % hot.size
                                }
                            }
                            val visibleHot = List(minOf(8, hot.size)) { hot[(hotOffset + it) % hot.size] }
                            itemsIndexed(visibleHot.chunked(4)) { _, row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(bottom = 10.dp).horizontalScroll(rememberScrollState())
                                ) {
                                    row.forEach { word ->
                                        Surface(
                                            color = ChipBg, shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.wrapContentWidth().clickable { doSearch(word) }
                                        ) {
                                            Text(
                                                word, fontSize = 13.sp, color = Ink, maxLines = 1, softWrap = false,
                                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (history.isNotEmpty()) {
                            item { SectionTitle("搜索历史") }
                            itemsIndexed(history.toList(), key = { _, word -> word }) { _, word ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { doSearch(word) }.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(word, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    IconButton(onClick = { history.remove(word); saveHistory() }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Close, contentDescription = "删除这条历史", tint = Muted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(30.dp))
                            Text(
                                "输入关键词，按回车开始搜索",
                                color = Muted,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                } else {
                    TabRow(selectedTabIndex = tab, containerColor = Paper, contentColor = VinylOrange) {
                        listOf("全部", "歌曲", "专辑", "歌手", "歌单").forEachIndexed { i, label ->
                            Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, maxLines = 1) })
                        }
                    }
                    if (loading) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = VinylOrange)
                                Spacer(Modifier.height(12.dp))
                                Text("正在搜索…", color = Muted, fontSize = 13.sp)
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            if (tab == 0 || tab == 1) {
                                item { SectionTitle("歌曲", if (tab == 0 && songs.size > 5) "更多" else "") { tab = 1 } }
                                if (songs.isEmpty()) {
                                    item { Text("没有找到相关歌曲", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                itemsIndexed(if (tab == 0) songs.take(5) else songs, key = { _, t -> t.id }) { _, track ->
                                    TrackRow(track, engine.currentNeteaseId == track.id && engine.playing) {
                                        engine.playQueue(
                                            songs.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) },
                                            songs.indexOf(track)
                                        )
                                    }
                                }
                            }
                            if (tab == 0 || tab == 2) {
                                item { SectionTitle("专辑", if (tab == 0 && albums.size > 3) "更多" else "") { tab = 2 } }
                                if (albums.isEmpty()) {
                                    item { Text("没有找到相关专辑", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                val albumRows = (if (tab == 0) albums.take(3) else albums).chunked(3)
                                itemsIndexed(albumRows) { _, row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                                        row.forEach { album ->
                                            Column(modifier = Modifier.weight(1f).clickable { openAlbum = album }) {
                                                CoverImage(album.coverUrl, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)))
                                                Spacer(Modifier.height(6.dp))
                                                Text(album.name, fontSize = 13.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(album.artist, fontSize = 11.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            if (tab == 0 || tab == 3) {
                                item { SectionTitle("歌手", if (tab == 0 && artists.size > 5) "更多" else "") { tab = 3 } }
                                if (artists.isEmpty()) {
                                    item { Text("没有找到相关歌手", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                itemsIndexed(if (tab == 0) artists.take(5) else artists, key = { _, a -> a.id }) { _, artist ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { openArtist = artist }.padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CoverImage(artist.avatarUrl, Modifier.size(52.dp).clip(CircleShape))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(artist.name, color = Ink, fontWeight = FontWeight.SemiBold)
                                            Text("${artist.albumCount} 张专辑 · ${artist.musicCount} 首歌曲", color = Muted, fontSize = 12.sp)
                                        }
                                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                                    }
                                }
                            }
                            if (tab == 0 || tab == 4) {
                                item { SectionTitle("歌单", if (tab == 0 && playlists.size > 3) "更多" else "") { tab = 4 } }
                                if (playlists.isEmpty()) {
                                    item { Text("没有找到相关歌单", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                val playlistRows = (if (tab == 0) playlists.take(3) else playlists).chunked(3)
                                itemsIndexed(playlistRows) { _, row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                                        row.forEach { playlist ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                PlaylistGridCard(playlist) { onPlaylist(playlist) }
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(20.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    album: Netease.SearchAlbum,
    engine: PlayerEngine,
    cookie: String,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val tracks = remember { mutableStateListOf<NeteaseTrack>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(album.id) {
        loading = true
        runCatching {
            val list = withContext(Dispatchers.IO) { Netease.fetchAlbumTracks(album.id, cookie.ifBlank { null }) }
            tracks.clear()
            tracks.addAll(list)
        }.onFailure { onToast("获取专辑歌曲失败：${it.message}") }
        loading = false
    }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(10.dp))
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(album.coverUrl, Modifier.size(104.dp).clip(RoundedCornerShape(18.dp)))
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(album.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text("${album.artist} · ${tracks.size} 首", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (tracks.isNotEmpty()) {
                            engine.playQueue(tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, 0)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("播放全部")
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        if (loading) {
            LoadingBox()
        } else if (tracks.isEmpty()) {
            EmptyText("这张专辑暂时没有可播放的歌曲")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackRow(track, engine.currentNeteaseId == track.id && engine.playing) {
                        engine.playQueue(tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, index)
                    }
                }
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artist: Netease.SearchArtist,
    engine: PlayerEngine,
    cookie: String,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val tracks = remember { mutableStateListOf<NeteaseTrack>() }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(artist.id) {
        loading = true
        runCatching {
            val list = withContext(Dispatchers.IO) { Netease.fetchArtistTopSongs(artist.id, cookie.ifBlank { null }) }
            tracks.clear()
            tracks.addAll(list)
        }.onFailure { onToast("获取歌手歌曲失败：${it.message}") }
        loading = false
    }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(10.dp))
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(artist.avatarUrl, Modifier.size(104.dp).clip(CircleShape))
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(artist.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text("${artist.albumCount} 张专辑 · ${artist.musicCount} 首歌曲", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (tracks.isNotEmpty()) {
                            engine.playQueue(tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, 0)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("播放热门")
                }
            }
        }
        SectionTitle("热门歌曲")
        if (loading) {
            LoadingBox()
        } else if (tracks.isEmpty()) {
            EmptyText("暂时没有拿到这位歌手的热门歌曲")
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackRow(track, engine.currentNeteaseId == track.id && engine.playing) {
                        engine.playQueue(tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, index)
                    }
                }
            }
        }
    }
}

@Composable
fun MineScreen(
    profile: NeteaseProfile?,
    loggedIn: Boolean,
    playlistCount: Int,
    favoriteCount: Int,
    onLoginSuccess: (String) -> Unit,
    onLogout: () -> Unit,
    onLocal: () -> Unit,
    onRecent: () -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
    onPlaylists: () -> Unit,
    onToast: (String) -> Unit
) {
    var showQr by remember { mutableStateOf(false) }
    if (showQr) {
        QrLoginDialog(
            onDismiss = { showQr = false },
            onSuccess = { newCookie ->
                showQr = false
                onLoginSuccess(newCookie)
                onToast("网易云登录成功")
            },
            onToast = onToast
        )
    }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("我的", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                IconButton(onClick = onSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "设置", tint = Ink)
                }
            }
            Spacer(Modifier.height(16.dp))
            Surface(
                color = ChipBg, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().clickable {
                    if (loggedIn) onPlaylists() else showQr = true
                }
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (profile != null && profile.avatarUrl.isNotBlank()) {
                            CoverImage(profile.avatarUrl, Modifier.size(72.dp).clip(CircleShape))
                        } else {
                            Box(
                                Modifier.size(72.dp).clip(CircleShape).background(VinylOrange),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                (profile?.nickname ?: "小云的音乐库") + if ((profile?.vipType ?: 0) > 0) " · VIP" else "",
                                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(if (loggedIn) "享受音乐，享受生活 ~" else "扫码登录网易云，同步你的歌单", color = Muted, fontSize = 13.sp)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                    }
                    Spacer(Modifier.height(18.dp))
                    Row {
                        listOf<Triple<String, String, () -> Unit>>(
                            Triple(playlistCount.toString(), "歌单", onPlaylists),
                            Triple(favoriteCount.toString(), "我喜欢", onFavorites),
                            Triple(if (loggedIn) "已登录" else "未登录", "网易云") {
                                if (loggedIn) onPlaylists() else showQr = true
                            }
                        ).forEach { (value, label, action) ->
                            Column(
                                modifier = Modifier.weight(1f).clickable { action() }.padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(value, fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                                Text(label, color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            SectionTitle("音乐库管理")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    Triple(Icons.Filled.Search, "扫描音乐", onLocal),
                    Triple(Icons.Filled.Folder, "本地音乐", onLocal),
                    Triple(Icons.Filled.History, "最近播放", onRecent)
                ).forEach { (icon, label, action) ->
                    Surface(color = CardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f).clickable { action() }) {
                        Column(modifier = Modifier.padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, contentDescription = label, tint = VinylOrange, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(label, fontSize = 13.sp, color = Ink)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            if (loggedIn) {
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE3E3), contentColor = Color(0xFFD64545)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("退出网易云登录") }
            } else {
                Button(
                    onClick = { showQr = true },
                    colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("网易云扫码登录")
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("ZYMusic v2.6.6", color = Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun SettingsScreen(
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    quality: String,
    effect: String,
    onQualityChange: (String) -> Unit,
    onEffectChange: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClearRecent: () -> Unit,
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cacheBytes by remember { mutableLongStateOf(ImageCache.cacheSizeBytes(context)) }
    var settingsPage by rememberSaveable { mutableStateOf("main") }
    BackHandler(enabled = settingsPage != "main") { settingsPage = "main" }
    val qualityDescriptions = mapOf(
        "sky" to "空间感更强，适合耳机",
        "jymaster" to "母带级细节，文件最大",
        "jyeffect" to "人声与乐器更通透",
        "hires" to "高解析度音频",
        "lossless" to "无损音质，推荐",
        "exhigh" to "极高音质，省流量",
        "standard" to "标准音质，最省流量"
    )
    val effects = listOf(
        Triple("original", "原声", "不做任何均衡处理"),
        Triple("pop", "流行", "人声靠前，旋律更明亮"),
        Triple("rock", "摇滚", "低频和高频更有冲击力"),
        Triple("classical", "古典", "层次细腻，空间感更宽"),
        Triple("vocal", "人声", "突出演唱与歌词清晰度"),
        Triple("bass", "重低音", "加强低频与鼓点")
    )
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(40.dp).align(Alignment.CenterStart).clickable { if (settingsPage == "main") onBack() else settingsPage = "main" }) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(26.dp))
                        }
                    }
                    Text(
                        when (settingsPage) {
                            "appearance" -> "外观"
                            "quality" -> "音质"
                            "effect" -> "音效"
                            "data" -> "数据与缓存"
                            else -> "设置"
                        },
                        fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Ink,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                if (settingsPage == "main") {
                    Spacer(Modifier.height(22.dp))
                    Text("应用", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SettingsEntryRow(Icons.Outlined.LightMode, "外观", when (themeMode) { "dark" -> "暗色"; "light" -> "浅色"; else -> "跟随系统" }) { settingsPage = "appearance" }
                            SettingsEntryRow(Icons.Outlined.GraphicEq, "音质", Netease.qualityLevels.firstOrNull { it.first == quality }?.second ?: quality) { settingsPage = "quality" }
                            SettingsEntryRow(Icons.Outlined.MusicNote, "音效", effects.firstOrNull { it.first == effect }?.second ?: effect) { settingsPage = "effect" }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("数据", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        SettingsEntryRow(Icons.Outlined.Delete, "数据与缓存", "") { settingsPage = "data" }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("关于", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        SettingsEntryRow(Icons.Outlined.Info, "版本", "2.7.1") { }
                    }
                }
                if (settingsPage == "appearance") {
                SectionTitle("外观")
                Text("暗色模式会立即应用到整个应用", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        Triple("system", "跟随系统", "自动切换"),
                        Triple("light", "浅色", "淡蓝白界面"),
                        Triple("dark", "暗色", "深蓝黑界面")
                    ).forEach { (value, label, description) ->
                        val selected = themeMode == value
                        Surface(
                            color = if (selected) SoftBlue else CardBg,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = if (selected) 0.dp else 1.dp,
                            modifier = Modifier.weight(1f).heightIn(min = 92.dp).clickable { onThemeModeChange(value) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        when (value) {
                                            "dark" -> Icons.Filled.DarkMode
                                            "light" -> Icons.Filled.LightMode
                                            else -> Icons.Filled.PhoneAndroid
                                        },
                                        contentDescription = null,
                                        tint = if (selected) VinylOrange else Muted,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Icon(
                                        if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = if (selected) "已选择" else null,
                                        tint = if (selected) VinylOrange else Muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(description, color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                }
                }
                if (settingsPage == "quality") {
                SectionTitle("播放音质")
                Text("拿不到所选音质时会自动降档，播放页会显示实际音质", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                }
            }
            if (settingsPage == "quality") itemsIndexed(Netease.qualityLevels.chunked(2)) { _, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    row.forEach { (level, label) ->
                        val selected = quality == level
                        Surface(
                            color = if (selected) SoftBlue else CardBg,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = if (selected) 0.dp else 1.dp,
                            modifier = Modifier.weight(1f).heightIn(min = 92.dp).clickable { onQualityChange(level) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.GraphicEq, contentDescription = null,
                                        tint = if (selected) VinylOrange else Muted, modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Icon(
                                        if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = if (selected) "已选择" else null,
                                        tint = if (selected) VinylOrange else Muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(qualityDescriptions[level].orEmpty(), color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item {
                if (settingsPage == "quality") Spacer(Modifier.height(8.dp))
                if (settingsPage == "effect") {
                SectionTitle("播放音效")
                Text("切换后立即作用到正在播放的歌曲", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                }
            }
            if (settingsPage == "effect") itemsIndexed(effects.chunked(2)) { _, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                    row.forEach { (value, label, description) ->
                        val selected = effect == value
                        Surface(
                            color = if (selected) SoftBlue else CardBg,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = if (selected) 0.dp else 1.dp,
                            modifier = Modifier.weight(1f).heightIn(min = 92.dp).clickable { onEffectChange(value) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.MusicNote, contentDescription = null,
                                        tint = if (selected) VinylOrange else Muted, modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Icon(
                                        if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = if (selected) "已选择" else null,
                                        tint = if (selected) VinylOrange else Muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(description, color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item {
                if (settingsPage == "effect") Spacer(Modifier.height(8.dp))
                if (settingsPage == "data") {
                SectionTitle("数据与缓存")
                Surface(color = CardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            title = "清理图片缓存",
                            subtitle = "歌单、专辑和歌手图片缓存约 ${formatBytes(cacheBytes)}",
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { ImageCache.clear(context) }
                                    cacheBytes = ImageCache.cacheSizeBytes(context)
                                    onToast("图片缓存已清理")
                                }
                            }
                        )
                        SettingsActionRow("清空搜索历史", "删除搜索页保存的关键词", onClearHistory)
                        SettingsActionRow("清空最近播放", "删除本机保存的播放记录", onClearRecent)
                    }
                }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SettingsEntryRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 18.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = Muted, fontSize = 13.sp)
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
    }
}

@Composable
private fun SettingsActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Delete, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

@Composable
fun LocalMusicScreen(engine: PlayerEngine, onBack: () -> Unit, onToast: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val songs = remember { mutableStateListOf<LocalSong>() }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    fun reload() {
        loading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { loadLocalSongs(context) }
            songs.clear()
            songs.addAll(result)
            loading = false
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) reload() else onToast("没有音频读取权限，无法扫描本地音乐")
    }
    LaunchedEffect(Unit) { if (hasPermission) reload() }
    val filtered = if (query.isBlank()) songs else songs.filter {
        it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
    }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
            Text("本地音乐", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
            IconButton(onClick = { if (hasPermission) reload() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "重新扫描", tint = VinylOrange)
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("搜索本地音乐...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        when {
            !hasPermission -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 40.dp)) {
                Text("需要音频读取权限来扫描本地音乐", color = Muted)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                            else Manifest.permission.READ_EXTERNAL_STORAGE
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                    shape = RoundedCornerShape(24.dp)
                ) { Text("授权并扫描") }
            }
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = VinylOrange) }
            filtered.isEmpty() -> Text("没有找到本地歌曲", color = Muted, modifier = Modifier.padding(top = 30.dp))
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                item { Text("共 ${filtered.size} 首", color = Muted, fontSize = 12.sp) }
                itemsIndexed(filtered, key = { _, s -> s.id }) { index, song ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            engine.playQueue(filtered.map { QueueItem(it.title, it.artist, localUri = it.uri, album = it.album) }, index)
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(ChipBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(song.title, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${song.artist} · ${song.album}", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatMs(song.durationMs), color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun CoverImage(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(url) { mutableStateOf(ImageCache.cached(url)) }
    LaunchedEffect(url) {
        if (url.isNotBlank() && bitmap == null) {
            bitmap = withContext(Dispatchers.IO) { ImageCache.load(context.applicationContext, url) }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(ChipBg), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
fun QrLoginDialog(onDismiss: () -> Unit, onSuccess: (String) -> Unit, onToast: (String) -> Unit) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf("正在获取二维码…") }
    var round by remember { mutableIntStateOf(0) }

    LaunchedEffect(round) {
        bitmap = null
        status = "正在获取二维码…"
        val key = runCatching {
            withContext(Dispatchers.IO) { Netease.createQrKey() }
        }.getOrElse {
            status = "获取二维码失败：${it.message}"
            return@LaunchedEffect
        }
        bitmap = withContext(Dispatchers.Default) { makeQrBitmap(Netease.qrContent(key)) }
        status = "请用网易云音乐 App 扫码"
        while (true) {
            delay(2000)
            val state = runCatching {
                withContext(Dispatchers.IO) { Netease.checkQr(key) }
            }.getOrElse { QrState.Failed(it.message ?: "网络错误") }
            when (state) {
                is QrState.Waiting -> status = "请用网易云音乐 App 扫码"
                is QrState.Scanned -> status = "已扫码，请在手机上确认登录"
                is QrState.Expired -> {
                    status = "二维码已过期，正在刷新…"
                    delay(1000)
                    round++
                    return@LaunchedEffect
                }
                is QrState.Success -> {
                    onSuccess(state.cookie)
                    return@LaunchedEffect
                }
                is QrState.Failed -> {
                    status = state.message
                    onToast(state.message)
                    return@LaunchedEffect
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = CardBg)) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("网易云扫码登录", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier.size(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = bitmap
                    if (bmp != null) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "登录二维码", modifier = Modifier.fillMaxSize())
                    } else {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(status, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row {
                    TextButton(onClick = { round++ }) { Text("刷新二维码") }
                    TextButton(onClick = onDismiss) { Text("取消") }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    engine: PlayerEngine,
    cookie: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit,
    onClose: () -> Unit
) {
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    val lyrics = remember { mutableStateListOf<Netease.LyricLine>() }
    var lyricsLoading by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val songId = engine.currentNeteaseId
    val clipboard = LocalClipboardManager.current

    BackHandler(enabled = showQueue || showLyrics) {
        if (showQueue) showQueue = false else showLyrics = false
    }

    LaunchedEffect(songId) {
        lyrics.clear()
        if (songId != null) {
            lyricsLoading = true
            val list = withContext(Dispatchers.IO) {
                Netease.fetchLyrics(songId, cookie.ifBlank { null })
            }
            lyrics.clear()
            lyrics.addAll(list)
            lyricsLoading = false
        }
    }

    fun cyclePlayMode() {
        when {
            engine.repeatOne -> {
                engine.repeatOne = false
                engine.shuffle = false
            }
            engine.shuffle -> {
                engine.shuffle = false
                engine.repeatOne = true
            }
            else -> engine.shuffle = true
        }
    }

    fun copyTitle() {
        if (engine.currentTitle.isNotBlank()) {
            clipboard.setText(AnnotatedString(engine.currentTitle))
            onToast("歌名已复制")
        }
    }

    @Composable
    fun CircleAction(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        description: String,
        tint: Color = Ink,
        onClick: () -> Unit
    ) {
        Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(42.dp).clickable { onClick() }) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(21.dp))
            }
        }
    }

    @Composable
    fun MoreMenu() {
        Box {
            CircleAction(Icons.Filled.MoreVert, "更多") { showMore = true }
            DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                DropdownMenuItem(
                    text = { Text("播放队列") },
                    onClick = { showMore = false; showQueue = true }
                )
                DropdownMenuItem(
                    text = { Text(if (showLyrics) "查看封面" else "查看歌词") },
                    onClick = { showMore = false; showLyrics = !showLyrics }
                )
                DropdownMenuItem(
                    text = { Text(if (engine.shuffle) "关闭随机播放" else "随机播放") },
                    onClick = {
                        showMore = false
                        engine.shuffle = !engine.shuffle
                        if (engine.shuffle) engine.repeatOne = false
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (engine.repeatOne) "关闭单曲循环" else "单曲循环") },
                    onClick = {
                        showMore = false
                        engine.repeatOne = !engine.repeatOne
                        if (engine.repeatOne) engine.shuffle = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("音质与音效") },
                    onClick = { showMore = false; onOpenSettings() }
                )
            }
        }
    }

    val morph by animateFloatAsState(
        targetValue = if (showLyrics) 1f else 0f,
        animationSpec = tween(durationMillis = 560),
        label = "cover-to-lyrics"
    )
    val pauseScale by animateFloatAsState(
        targetValue = if (engine.playing) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "cover-pause-scale"
    )

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(ChipBg, Paper, CardBg))
            )
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp)) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    val largeCoverSize = maxWidth
                    val smallCoverSize = 56.dp
                    val coverSize = largeCoverSize + (smallCoverSize - largeCoverSize) * morph
                    val coverX = 0.dp
                    val coverTop = (maxHeight - largeCoverSize - 104.dp).coerceAtLeast(8.dp)
                    val coverY = coverTop * (1f - morph) + 6.dp * morph
                    val coverRadius = 18.dp + (10.dp - 18.dp) * morph
                    val effectiveScale = 1f - (1f - pauseScale) * (1f - morph)

                    if (morph > 0.02f) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(start = 68.dp)
                                .offset(y = 8.dp)
                                .alpha(morph),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    engine.currentTitle.ifBlank { "未在播放" },
                                    color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {},
                                        onLongClick = { copyTitle() }
                                    )
                                )
                                Text(
                                    engine.currentArtist,
                                    color = Muted, fontSize = 13.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            CircleAction(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                if (isFavorite) "取消收藏" else "收藏",
                                tint = if (isFavorite) Color(0xFFE5484D) else Ink
                            ) { onToggleFavorite() }
                            Spacer(Modifier.width(8.dp))
                            MoreMenu()
                        }

                        Box(
                            modifier = Modifier.fillMaxSize()
                                .padding(top = 82.dp)
                                .offset(y = (26 * (1f - morph)).dp)
                                .alpha(morph)
                        ) {
                            when {
                                lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = VinylOrange)
                                }
                                lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(if (songId == null) "本地歌曲暂无歌词" else "暂无歌词", color = Muted, fontSize = 16.sp)
                                }
                                else -> {
                                    val syncedLyrics = remember(lyrics.size, songId) {
                                        SyncedLyrics(
                                            lines = lyrics.mapIndexed { index, line ->
                                                val startMs = line.timeMs.toInt()
                                                val endMs = (lyrics.getOrNull(index + 1)?.timeMs?.toInt()
                                                    ?: (startMs + 4000)).coerceAtLeast(startMs + 300)
                                                val chars = line.text.toList()
                                                val step = if (chars.isEmpty()) 0 else (endMs - startMs) / chars.size
                                                KaraokeLine(
                                                    syllables = chars.mapIndexed { charIndex, char ->
                                                        KaraokeSyllable(
                                                            content = char.toString(),
                                                            start = startMs + step * charIndex,
                                                            end = if (charIndex == chars.lastIndex) endMs else startMs + step * (charIndex + 1)
                                                        )
                                                    },
                                                    translation = line.translation.ifBlank { null },
                                                    isAccompaniment = false,
                                                    alignment = KaraokeAlignment.Unspecified,
                                                    start = startMs,
                                                    end = endMs
                                                )
                                            }
                                        )
                                    }
                                    val lyricsListState = rememberLazyListState()
                                    val focusedLyricIndex = remember(lyrics, engine.positionMs) {
                                        val idx = lyrics.indexOfLast { it.timeMs <= engine.positionMs + 80 }
                                        if (idx < 0) 0 else idx
                                    }
                                    LaunchedEffect(focusedLyricIndex) {
                                        if (!lyricsListState.isScrollInProgress) {
                                            lyricsListState.animateScrollToItem((focusedLyricIndex - 2).coerceAtLeast(0))
                                        }
                                    }
                                    KaraokeLyricsView(
                                        listState = lyricsListState,
                                        lyrics = syncedLyrics,
                                        currentPosition = { (engine.positionMs + 80).toInt() },
                                        onLineClicked = { line -> engine.seekTo(line.start.toLong()) },
                                        onLinePressed = { line -> engine.seekTo(line.start.toLong()) },
                                        modifier = Modifier.fillMaxSize(),
                                        normalLineTextStyle = androidx.compose.ui.text.TextStyle(
                                            fontSize = 28.sp,
                                            lineHeight = 36.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        textColor = Ink,
                                        blendMode = androidx.compose.ui.graphics.BlendMode.SrcOver,
                                        useBlurEffect = false
                                    )
                                }
                            }
                        }
                    }

                    if (morph < 0.98f) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .offset(y = coverTop + largeCoverSize + 22.dp)
                                .alpha(1f - morph),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    engine.currentTitle.ifBlank { "未在播放" },
                                    color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {},
                                        onLongClick = { copyTitle() }
                                    )
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    engine.currentArtist,
                                    color = Muted, fontSize = 15.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            CircleAction(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                if (isFavorite) "取消收藏" else "收藏",
                                tint = if (isFavorite) Color(0xFFE5484D) else Ink
                            ) { onToggleFavorite() }
                            Spacer(Modifier.width(8.dp))
                            MoreMenu()
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(coverRadius),
                        shadowElevation = (14 * (1f - morph) + 4 * morph).dp,
                        modifier = Modifier
                            .offset(x = coverX, y = coverY)
                            .size(coverSize)
                            .graphicsLayer(scaleX = effectiveScale, scaleY = effectiveScale)
                            .clickable { showLyrics = !showLyrics }
                    ) {
                        CoverImage(engine.currentCover, Modifier.fillMaxSize())
                    }
                }

                AnimatedVisibility(
                    visible = !showLyrics,
                    enter = fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 3 },
                    exit = fadeOut(tween(260)) + slideOutVertically(tween(300)) { it / 3 }
                ) {
                    Column {
                Spacer(Modifier.height(8.dp))
                val progress = if (dragging) dragFraction
                    else if (engine.durationMs > 0) (engine.positionMs.toFloat() / engine.durationMs).coerceIn(0f, 1f)
                    else 0f
                AppleMusicProgress(
                    progress = progress,
                    dragging = dragging,
                    onDrag = {
                        dragging = true
                        dragFraction = it
                    },
                    onFinished = {
                        if (engine.durationMs > 0) engine.seekTo((dragFraction * engine.durationMs).toLong())
                        dragging = false
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(formatClock(engine.positionMs), color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Surface(
                        color = ChipBg, shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { onOpenSettings() }
                    ) {
                        Text(
                            engine.qualityLabel.ifBlank { "音质" },
                            color = Muted, fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(formatClock(engine.durationMs), color = Muted, fontSize = 12.sp)
                }
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { engine.previous() }, modifier = Modifier.size(64.dp)) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Ink, modifier = Modifier.size(52.dp))
                    }
                    val playScale by animateFloatAsState(if (engine.playing) 1f else 0.94f, spring(), label = "play-scale")
                    IconButton(
                        onClick = { engine.toggle() },
                        modifier = Modifier.size(76.dp).graphicsLayer(scaleX = playScale, scaleY = playScale)
                    ) {
                        AnimatedContent(
                            targetState = engine.playing,
                            transitionSpec = {
                                (scaleIn(tween(180), initialScale = 0.72f) + fadeIn(tween(160))) togetherWith
                                    (scaleOut(tween(180), targetScale = 1.18f) + fadeOut(tween(140)))
                            },
                            label = "play-pause-icon"
                        ) { playing ->
                            Icon(
                                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playing) "暂停" else "播放",
                                tint = Ink, modifier = Modifier.size(68.dp)
                            )
                        }
                    }
                    IconButton(onClick = { engine.next() }, modifier = Modifier.size(64.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Ink, modifier = Modifier.size(52.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showLyrics = !showLyrics }) {
                        Icon(
                            if (showLyrics) Icons.Filled.Album else Icons.Filled.FormatQuote,
                            contentDescription = if (showLyrics) "查看封面" else "查看歌词",
                            tint = Ink, modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { cyclePlayMode() }) {
                        Icon(
                            when {
                                engine.repeatOne -> Icons.Filled.RepeatOne
                                engine.shuffle -> Icons.Filled.Shuffle
                                else -> Icons.Filled.Repeat
                            },
                            contentDescription = when {
                                engine.repeatOne -> "单曲循环"
                                engine.shuffle -> "随机播放"
                                else -> "顺序播放"
                            },
                            tint = if (engine.shuffle || engine.repeatOne) VinylOrange else Ink,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { showQueue = true }) {
                        Icon(Icons.Filled.QueueMusic, contentDescription = "播放队列", tint = Ink, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

                    }
                }
            AnimatedVisibility(
                visible = showQueue,
                enter = slideInVertically(tween(340)) { it / 3 } + fadeIn(tween(240)),
                exit = slideOutVertically(tween(260)) { it / 3 } + fadeOut(tween(180))
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showQueue = false },
                                modifier = Modifier.offset(x = (-7).dp)
                            ) {
                                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp))
                            }
                            Text("播放队列", color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        if (engine.queue.isEmpty()) {
                            EmptyText("播放队列是空的")
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(engine.queue) { i, item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { engine.playAt(i) }.padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CoverImage(item.coverUrl, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                item.title,
                                                color = if (i == engine.index) VinylOrange else Ink,
                                                fontWeight = if (i == engine.index) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis
                                            )
                                            Text(item.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (i == engine.index) {
                                            Icon(
                                                if (engine.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = null, tint = VinylOrange
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleMusicProgress(
    progress: Float,
    dragging: Boolean,
    onDrag: (Float) -> Unit,
    onFinished: () -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val trackHeight by animateFloatAsState(
        targetValue = if (dragging) 7f else 4f,
        animationSpec = tween(180),
        label = "apple-progress-height"
    )
    Box(
        modifier = Modifier.fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(widthPx) {
                detectTapGestures { offset ->
                    onDrag((offset.x / widthPx).coerceIn(0f, 1f))
                    onFinished()
                }
            }
            .pointerInput(widthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> onDrag((offset.x / widthPx).coerceIn(0f, 1f)) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onDrag((change.position.x / widthPx).coerceIn(0f, 1f))
                    },
                    onDragEnd = { onFinished() },
                    onDragCancel = { onFinished() }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .height(trackHeight.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (IsDarkTheme) Color(0xFF33415E) else Color(0xFFD7DEEA))
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(trackHeight.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF8A94B8))
            )
        }
    }
}

private fun formatClock(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    return "%02d:%02d".format(totalSec / 60, totalSec % 60)
}
