package com.youyun.zymusic

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Paper = Color(0xFFF7F9FF)
private val VinylOrange = Color(0xFF5B8DEF)
private val Ink = Color(0xFF1B2340)
private val Muted = Color(0xFF8A94B8)
private val CardBg = Color(0xFFFFFFFF)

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
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var onNeedUrl: (suspend (Long) -> Pair<String, String>?)? = null
    var onError: ((String) -> Unit)? = null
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
                delay(500)
            }
        }
    }

    fun playQueue(items: List<QueueItem>, startIndex: Int) {
        queue = items
        playAt(startIndex)
    }

    fun playAt(i: Int) {
        if (i !in queue.indices) return
        index = i
        val item = queue[i]
        currentTitle = item.title
        currentArtist = item.artist
        currentCover = item.coverUrl
        currentAlbum = item.album
        currentNeteaseId = item.neteaseId
        started = false
        positionMs = 0
        durationMs = 0
        scope?.launch {
            val source: Any? = when {
                item.localUri != null -> item.localUri
                item.neteaseId != null -> {
                    val resolved = withContext(Dispatchers.IO) { onNeedUrl?.invoke(item.neteaseId) }
                    val url = resolved?.first
                    if (url.isNullOrBlank()) {
                        onError?.invoke("这首歌拿不到播放地址，可能需要 VIP 或版权受限")
                        return@launch
                    }
                    qualityLabel = Netease.qualityLevels.firstOrNull { it.first == resolved.second }?.second.orEmpty()
                    url
                }
                else -> null
            }
            if (source == null) return@launch
            withContext(Dispatchers.Main) { startPlayer(source) }
        }
    }

    private fun startPlayer(source: Any) {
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
                durationMs = it.duration.toLong().coerceAtLeast(0)
                it.start()
                started = true
                playing = true
            }
            mp.setOnCompletionListener {
                if (repeatOne) playAt(index) else next()
            }
            mp.setOnErrorListener { mp2, _, _ ->
                if (started || runCatching { mp2.isPlaying }.getOrDefault(false)) {
                    true
                } else {
                    playing = false
                    onError?.invoke("播放失败，请换一首或降低音质试试")
                    true
                }
            }
            mp.prepareAsync()
        }.onFailure {
            onError?.invoke("播放失败：${it.message}")
        }
    }

    fun toggle() {
        val p = player ?: return
        if (p.isPlaying) {
            p.pause()
            playing = false
        } else {
            p.start()
            playing = true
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
        player?.seekTo(ms.toInt())
        positionMs = ms
    }

    fun release() {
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
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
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

private val ChipBg = Color(0xFFEAF1FF)
private val SoftBlue = Color(0xFFDCE9FF)

@Composable
fun SectionTitle(title: String, action: String = "") {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Box(Modifier.size(width = 4.dp, height = 18.dp).clip(RoundedCornerShape(2.dp)).background(VinylOrange))
        Spacer(Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Ink, modifier = Modifier.weight(1f))
        if (action.isNotBlank()) Text(action, color = Muted, fontSize = 13.sp)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZYMusicApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { PlayerEngine() }
    var tab by remember { mutableIntStateOf(0) }
    var toast by remember { mutableStateOf("") }
    var showPlayer by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var openPlaylist by remember { mutableStateOf<NeteasePlaylist?>(null) }
    var showLocal by remember { mutableStateOf(false) }

    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var cookie by remember { mutableStateOf(prefs.getString("netease_cookie", "") ?: "") }
    var quality by remember { mutableStateOf(prefs.getString("netease_quality", "lossless") ?: "lossless") }
    var profile by remember { mutableStateOf<NeteaseProfile?>(null) }
    val myPlaylists = remember { mutableStateListOf<NeteasePlaylist>() }
    val recommended = remember { mutableStateListOf<NeteasePlaylist>() }
    var accountLoading by remember { mutableStateOf(false) }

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

    LaunchedEffect(Unit) {
        engine.attach(scope)
        engine.onError = { toast = it }
        val list = withContext(Dispatchers.IO) { Netease.fetchRecommendedPlaylists(cookie.ifBlank { null }) }
        recommended.clear()
        recommended.addAll(list)
        if (cookie.isNotBlank()) loadAccount()
    }
    LaunchedEffect(cookie, quality) {
        engine.onNeedUrl = { songId -> Netease.fetchSongUrl(songId, cookie.ifBlank { null }, quality) }
    }
    DisposableEffect(Unit) { onDispose { engine.release() } }
    LaunchedEffect(toast) {
        if (toast.isNotBlank()) {
            delay(3000)
            toast = ""
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Paper)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when {
                    openPlaylist != null -> PlaylistDetailScreen(
                        playlist = openPlaylist!!, engine = engine, cookie = cookie,
                        onBack = { openPlaylist = null }, onToast = { toast = it }
                    )
                    showLocal -> LocalMusicScreen(engine, onBack = { showLocal = false }) { toast = it }
                    tab == 0 -> HomeScreen(
                        engine = engine, recommended = recommended,
                        onSearch = { showSearch = true },
                        onLocal = { showLocal = true },
                        onPlaylist = { openPlaylist = it },
                        onMorePlaylists = { tab = 1 }
                    )
                    tab == 1 -> PlaylistsScreen(
                        playlists = myPlaylists, loggedIn = cookie.isNotBlank(), loading = accountLoading,
                        onSearch = { showSearch = true },
                        onPlaylist = { openPlaylist = it },
                        onLogin = { tab = 2 }
                    )
                    else -> MineScreen(
                        profile = profile, loggedIn = cookie.isNotBlank(), quality = quality,
                        playlistCount = myPlaylists.size,
                        onQualityChange = { q ->
                            quality = q
                            prefs.edit().putString("netease_quality", q).apply()
                        },
                        onLoginSuccess = { newCookie ->
                            cookie = newCookie
                            prefs.edit().putString("netease_cookie", newCookie).apply()
                            loadAccount()
                        },
                        onLogout = {
                            cookie = ""
                            profile = null
                            myPlaylists.clear()
                            prefs.edit().putString("netease_cookie", "").apply()
                            toast = "已退出网易云登录"
                        },
                        onLocal = { showLocal = true },
                        onToast = { toast = it }
                    )
                }
            }
            if (toast.isNotBlank()) {
                Text(
                    toast, color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().background(Ink).padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            CapsulePlayer(engine) { showPlayer = true }
            BottomNav(tab) { tab = it; openPlaylist = null; showLocal = false }
        }
        if (showSearch) {
            SearchScreen(engine, cookie, onClose = { showSearch = false }) { toast = it }
        }
        if (showPlayer) {
            NowPlayingScreen(engine, cookie) { showPlayer = false }
        }
    }
}

@Composable
fun BottomNav(tab: Int, onSelect: (Int) -> Unit) {
    Surface(color = Color.White, shadowElevation = 8.dp) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            val items = listOf(
                Triple(Icons.Filled.Home, "主页", 0),
                Triple(Icons.Filled.LibraryMusic, "歌单", 1),
                Triple(Icons.Filled.Person, "我的", 2)
            )
            items.forEach { (icon, label, index) ->
                Column(
                    modifier = Modifier.weight(1f).clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = label, tint = if (tab == index) VinylOrange else Muted, modifier = Modifier.size(26.dp))
                    Text(label, fontSize = 12.sp, color = if (tab == index) VinylOrange else Muted)
                }
            }
        }
    }
}

@Composable
fun CapsulePlayer(engine: PlayerEngine, onOpen: () -> Unit) {
    if (engine.currentTitle.isBlank()) return
    Surface(
        color = ChipBg, shape = RoundedCornerShape(28.dp), shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clickable { onOpen() }
    ) {
        Column {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverImage(engine.currentCover, Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(engine.currentTitle, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(engine.currentArtist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { engine.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Ink)
                }
                IconButton(onClick = { engine.toggle() }) {
                    Icon(
                        if (engine.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (engine.playing) "暂停" else "播放", tint = Ink
                    )
                }
                IconButton(onClick = { engine.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Ink)
                }
            }
            if (engine.durationMs > 0) {
                Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(SoftBlue)) {
                    Box(
                        Modifier.fillMaxWidth(engine.positionMs.toFloat() / engine.durationMs)
                            .height(3.dp).background(VinylOrange)
                    )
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
    onLocal: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onMorePlaylists: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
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
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterStart)) {
                    Text("与音乐相伴", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("在旋律中，遇见更好的自己", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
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
                    Triple(Icons.Filled.Album, "专辑", onSearch),
                    Triple(Icons.Filled.Folder, "本地音乐", onLocal),
                    Triple(Icons.Filled.Favorite, "我喜欢", onMorePlaylists)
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
            SectionTitle("推荐歌单", "查看更多 >")
        }
        if (recommended.isEmpty()) {
            item { Text("推荐歌单加载中…", color = Muted, modifier = Modifier.padding(vertical = 16.dp)) }
        } else {
            val rows = recommended.chunked(3)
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
    loggedIn: Boolean,
    loading: Boolean,
    onSearch: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onLogin: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("歌单", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
            IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, contentDescription = "搜索", tint = Ink) }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("我的歌单", "推荐歌单", "收藏歌单", "最近播放").forEachIndexed { i, label ->
                Surface(color = if (i == 0) SoftBlue else ChipBg, shape = RoundedCornerShape(20.dp)) {
                    Text(
                        label, fontSize = 13.sp,
                        color = if (i == 0) VinylOrange else Muted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
        SectionTitle("我的歌单 (${playlists.size})")
        when {
            !loggedIn -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 40.dp)) {
                Text("登录网易云后显示你的歌单", color = Muted)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onLogin, colors = ButtonDefaults.buttonColors(containerColor = VinylOrange), shape = RoundedCornerShape(24.dp)) {
                    Text("去扫码登录")
                }
            }
            loading && playlists.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VinylOrange)
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                gridItemsIndexed(playlists, key = { _, p -> p.id }) { _, playlist ->
                    PlaylistGridCard(playlist) { onPlaylist(playlist) }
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
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(10.dp))
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(playlist.coverUrl, Modifier.size(104.dp).clip(RoundedCornerShape(18.dp)))
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text("${tracks.size} 首歌曲", color = Muted, fontSize = 13.sp)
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
fun SearchScreen(engine: PlayerEngine, cookie: String, onClose: () -> Unit, onToast: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    val songs = remember { mutableStateListOf<NeteaseTrack>() }
    val albums = remember { mutableStateListOf<Netease.SearchAlbum>() }
    val artists = remember { mutableStateListOf<Netease.SearchArtist>() }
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
        history.remove(word)
        history.add(0, word)
        while (history.size > 10) history.removeAt(history.lastIndex)
        saveHistory()
        scope.launch {
            runCatching {
                val s = withContext(Dispatchers.IO) { Netease.searchSongs(word, cookie.ifBlank { null }) }
                val a = withContext(Dispatchers.IO) { Netease.searchAlbums(word, cookie.ifBlank { null }) }
                val ar = withContext(Dispatchers.IO) { Netease.searchArtists(word, cookie.ifBlank { null }) }
                songs.clear(); songs.addAll(s)
                albums.clear(); albums.addAll(a)
                artists.clear(); artists.addAll(ar)
            }.onFailure { onToast("搜索失败：${it.message}") }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        val list = withContext(Dispatchers.IO) { Netease.fetchHotSearch(cookie.ifBlank { null }) }
        hot.clear()
        hot.addAll(list.ifEmpty { listOf("Luna", "夜空", "治愈", "纯音乐", "动漫", "流行", "轻音乐", "日语") })
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(14.dp))
            if (!searched) {
                Text("搜索", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(14.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (searched) {
                    IconButton(onClick = { searched = false; query = "" }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("搜索歌曲、歌手、专辑...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = "清除") }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { doSearch(query) }) { Text("搜索", color = VinylOrange) }
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Muted) }
            }
            if (!searched) {
                SectionTitle("热门搜索", "换一换")
                val rows = hot.take(8).chunked(4)
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                        row.forEach { word ->
                            Surface(color = ChipBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.clickable { doSearch(word) }) {
                                Text(word, fontSize = 13.sp, color = Ink, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
                            }
                        }
                    }
                }
                if (history.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { SectionTitle("搜索历史") }
                        IconButton(onClick = { history.clear(); saveHistory() }) {
                            Icon(Icons.Filled.Close, contentDescription = "清空历史", tint = Muted)
                        }
                    }
                    history.forEach { word ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { doSearch(word) }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(word, color = Ink, modifier = Modifier.weight(1f))
                            IconButton(onClick = { history.remove(word); saveHistory() }) {
                                Icon(Icons.Filled.Close, contentDescription = "删除", tint = Muted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
                Text("输入关键词，开始搜索吧~", color = Muted, modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                TabRow(selectedTabIndex = tab, containerColor = Paper, contentColor = VinylOrange) {
                    listOf("全部", "歌曲", "专辑", "歌手").forEachIndexed { i, label ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
                    }
                }
                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = VinylOrange) }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        if (tab == 0 || tab == 1) {
                            item { SectionTitle("歌曲", "更多 >") }
                            itemsIndexed(if (tab == 0) songs.take(5) else songs, key = { _, t -> t.id }) { index, track ->
                                TrackRow(track, engine.currentTitle == track.name && engine.playing) {
                                    engine.playQueue(songs.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, songs.indexOf(track))
                                }
                            }
                        }
                        if (tab == 0 || tab == 2) {
                            item { SectionTitle("专辑", "更多 >") }
                            val albumRows = (if (tab == 0) albums.take(3) else albums).chunked(3)
                            itemsIndexed(albumRows) { _, row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                                    row.forEach { album ->
                                        Column(modifier = Modifier.weight(1f).clickable {
                                            scope.launch {
                                                val list = withContext(Dispatchers.IO) { Netease.fetchAlbumTracks(album.id, cookie.ifBlank { null }) }
                                                if (list.isNotEmpty()) {
                                                    engine.playQueue(list.map { QueueItem(it.name, it.artists, neteaseId = it.id, coverUrl = it.coverUrl, album = it.album) }, 0)
                                                    onClose()
                                                } else onToast("专辑歌曲获取失败")
                                            }
                                        }) {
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
                            item { SectionTitle("歌手", "更多 >") }
                            itemsIndexed(if (tab == 0) artists.take(5) else artists, key = { _, a -> a.id }) { _, artist ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { doSearch(artist.name) }.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(artist.avatarUrl, Modifier.size(52.dp).clip(CircleShape))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(artist.name, color = Ink, fontWeight = FontWeight.SemiBold)
                                        Text("${artist.albumCount} 张专辑 · ${artist.musicCount} 首歌曲", color = Muted, fontSize = 12.sp)
                                    }
                                    Text(">", color = Muted)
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

@Composable
fun MineScreen(
    profile: NeteaseProfile?,
    loggedIn: Boolean,
    quality: String,
    playlistCount: Int,
    onQualityChange: (String) -> Unit,
    onLoginSuccess: (String) -> Unit,
    onLogout: () -> Unit,
    onLocal: () -> Unit,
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
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        item {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("我的", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.Settings, contentDescription = "设置", tint = Ink)
            }
            Spacer(Modifier.height(16.dp))
            Surface(color = ChipBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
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
                    }
                    Spacer(Modifier.height(18.dp))
                    Row {
                        listOf<Pair<String, String>>(
                            playlistCount.toString() to "歌单",
                            (if (loggedIn) "已登录" else "未登录") to "网易云",
                            (Netease.qualityLevels.firstOrNull { it.first == quality }?.second ?: quality) to "音质"
                        ).forEach { (value, label) ->
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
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
                    Triple(Icons.Filled.History, "最近播放", onLocal)
                ).forEach { (icon, label, action) ->
                    Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f).clickable { action() }) {
                        Column(modifier = Modifier.padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(icon, contentDescription = label, tint = VinylOrange, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(label, fontSize = 13.sp, color = Ink)
                        }
                    }
                }
            }
            SectionTitle("播放音质")
            Text("拿不到所选音质时会自动降档", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            val qualityRows = Netease.qualityLevels.chunked(4)
            qualityRows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    row.forEach { (level, label) ->
                        Surface(
                            color = if (quality == level) VinylOrange else ChipBg,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.clickable { onQualityChange(level) }
                        ) {
                            Text(
                                label, fontSize = 13.sp,
                                color = if (quality == level) Color.White else Ink,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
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
            Text("ZYMusic v2.0.0", color = Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
        }
    }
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
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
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
    var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isNotBlank()) {
            bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 10000
                    conn.readTimeout = 10000
                    conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(Color(0xFF1E1B18)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(40.dp))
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
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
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

@Composable
fun NowPlayingScreen(engine: PlayerEngine, cookie: String, onClose: () -> Unit) {
    var showLyrics by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    val lyrics = remember { mutableStateListOf<Netease.LyricLine>() }
    var lyricsLoading by remember { mutableStateOf(false) }
    val songId = engine.currentNeteaseId

    LaunchedEffect(songId, showLyrics) {
        if (showLyrics && songId != null) {
            lyricsLoading = true
            val list = withContext(Dispatchers.IO) {
                Netease.fetchLyrics(songId, cookie.ifBlank { null })
            }
            lyrics.clear()
            lyrics.addAll(list)
            lyricsLoading = false
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF2F6FF)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "收起", tint = Ink)
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(engine.currentTitle.ifBlank { "未在播放" }, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOf(engine.currentArtist, engine.currentAlbum).filter { it.isNotBlank() }.joinToString(" · "),
                        color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { showQueue = !showQueue }) {
                    Icon(Icons.Filled.QueueMusic, contentDescription = "播放队列", tint = Ink)
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                when {
                    showQueue -> {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(engine.queue) { i, item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { engine.playAt(i) }.padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(item.coverUrl, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, color = if (i == engine.index) VinylOrange else Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (i == engine.index) {
                                        Icon(if (engine.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, tint = VinylOrange)
                                    }
                                }
                            }
                        }
                    }
                    showLyrics -> {
                        if (lyricsLoading) {
                            CircularProgressIndicator(color = VinylOrange)
                        } else if (lyrics.isEmpty()) {
                            Text(if (songId == null) "本地歌曲暂无歌词" else "暂无歌词", color = Muted)
                        } else {
                            val currentLine = lyrics.indexOfLast { it.timeMs <= engine.positionMs }
                            val listState = rememberLazyListState()
                            LaunchedEffect(currentLine) {
                                if (currentLine >= 0) listState.animateScrollToItem(maxOf(0, currentLine - 3))
                            }
                            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                                itemsIndexed(lyrics) { i, line ->
                                    Text(
                                        line.text,
                                        color = if (i == currentLine) Ink else Color(0xFF5A6B96),
                                        fontSize = if (i == currentLine) 22.sp else 17.sp,
                                        fontWeight = if (i == currentLine) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).alpha(if (i == currentLine) 1f else 0.45f)
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        CoverImage(
                            engine.currentCover,
                            Modifier.fillMaxWidth(0.86f).aspectRatio(1f).clip(RoundedCornerShape(20.dp))
                        )
                    }
                }
            }
            if (engine.qualityLabel.isNotBlank()) {
                Text("音质 · ${engine.qualityLabel}", color = Muted, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Spacer(Modifier.height(4.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatMs(engine.positionMs), color = Muted, fontSize = 12.sp)
                Slider(
                    value = if (engine.durationMs > 0) engine.positionMs.toFloat() / engine.durationMs else 0f,
                    onValueChange = { fraction ->
                        if (engine.durationMs > 0) engine.seekTo((fraction * engine.durationMs).toLong())
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(thumbColor = VinylOrange, activeTrackColor = VinylOrange, inactiveTrackColor = Color(0xFFD7E3FA))
                )
                Text(formatMs(engine.durationMs), color = Muted, fontSize = 12.sp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { engine.shuffle = !engine.shuffle }) {
                    Icon(Icons.Filled.Shuffle, contentDescription = "随机播放", tint = if (engine.shuffle) VinylOrange else Muted)
                }
                IconButton(onClick = { engine.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Ink, modifier = Modifier.size(36.dp))
                }
                IconButton(
                    onClick = { engine.toggle() },
                    modifier = Modifier.size(68.dp).clip(CircleShape).background(VinylOrange)
                ) {
                    Icon(
                        if (engine.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (engine.playing) "暂停" else "播放",
                        tint = Ink, modifier = Modifier.size(36.dp)
                    )
                }
                IconButton(onClick = { engine.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Ink, modifier = Modifier.size(36.dp))
                }
                IconButton(onClick = { engine.repeatOne = !engine.repeatOne }) {
                    Icon(
                        if (engine.repeatOne) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "单曲循环",
                        tint = if (engine.repeatOne) VinylOrange else Muted
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = { showLyrics = !showLyrics; showQueue = false }) {
                    Icon(Icons.Filled.Lyrics, contentDescription = null, tint = if (showLyrics) VinylOrange else Muted)
                    Spacer(Modifier.width(6.dp))
                    Text(if (showLyrics) "封面" else "歌词", color = if (showLyrics) VinylOrange else Muted)
                }
            }
        }
    }
}
