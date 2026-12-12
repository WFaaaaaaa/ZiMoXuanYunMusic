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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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

private val Paper = Color(0xFFFFF8EE)
private val VinylOrange = Color(0xFFE86A2C)
private val Ink = Color(0xFF2B2118)
private val Muted = Color(0xFF8A7A68)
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
    val neteaseId: Long? = null
)

class PlayerEngine {
    private var player: MediaPlayer? = null
    var queue: List<QueueItem> = emptyList()
    var index: Int = -1
    var playing by mutableStateOf(false)
    var currentTitle by mutableStateOf("")
    var currentArtist by mutableStateOf("")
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
                    val label = Netease.qualityLevels.firstOrNull { it.first == resolved.second }?.second
                    if (label != null) onError?.invoke("正在播放 · $label")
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
            mp.setOnPreparedListener {
                durationMs = it.duration.toLong().coerceAtLeast(0)
                it.start()
                playing = true
            }
            mp.setOnCompletionListener { next() }
            mp.setOnErrorListener { _, _, _ ->
                playing = false
                onError?.invoke("播放失败")
                true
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
        playAt((index + 1) % queue.size)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZYMusicApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { PlayerEngine() }
    var tab by remember { mutableIntStateOf(0) }
    var toast by remember { mutableStateOf("") }

    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var cookie by remember { mutableStateOf(prefs.getString("netease_cookie", "") ?: "") }
    var quality by remember { mutableStateOf(prefs.getString("netease_quality", "lossless") ?: "lossless") }

    LaunchedEffect(Unit) {
        engine.attach(scope)
        engine.onError = { toast = it }
        engine.onNeedUrl = { songId -> Netease.fetchSongUrl(songId, cookie.ifBlank { null }, quality) }
    }
    LaunchedEffect(cookie, quality) {
        engine.onNeedUrl = { songId -> Netease.fetchSongUrl(songId, cookie.ifBlank { null }, quality) }
    }
    DisposableEffect(Unit) {
        onDispose { engine.release() }
    }
    LaunchedEffect(toast) {
        if (toast.isNotBlank()) {
            delay(3000)
            toast = ""
        }
    }

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E1B18)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(VinylOrange)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("ZYMusic", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Ink)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper)
            )
        },
        bottomBar = {
            Column {
                if (toast.isNotBlank()) {
                    Text(
                        toast,
                        color = Color.White,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Ink)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                PlayerBar(engine)
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab, containerColor = Paper, contentColor = VinylOrange) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("本地音乐") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("网易云") })
            }
            when (tab) {
                0 -> LocalMusicTab(engine) { toast = it }
                else -> NeteaseTab(
                    engine = engine,
                    quality = quality,
                    onQualityChange = { newQuality ->
                        quality = newQuality
                        prefs.edit().putString("netease_quality", newQuality).apply()
                    },
                    cookie = cookie,
                    onCookieChange = { newCookie ->
                        cookie = newCookie
                        prefs.edit().putString("netease_cookie", newCookie).apply()
                    },
                    onToast = { toast = it }
                )
            }
        }
    }
}

@Composable
fun PlayerBar(engine: PlayerEngine) {
    if (engine.currentTitle.isBlank()) return
    Surface(color = CardBg, shadowElevation = 8.dp) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E1B18)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(engine.currentTitle, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(engine.currentArtist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { engine.previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Ink)
                }
                IconButton(
                    onClick = { engine.toggle() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VinylOrange)
                ) {
                    Icon(
                        if (engine.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (engine.playing) "暂停" else "播放",
                        tint = Color.White
                    )
                }
                IconButton(onClick = { engine.next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Ink)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatMs(engine.positionMs), fontSize = 11.sp, color = Muted)
                Slider(
                    value = if (engine.durationMs > 0) engine.positionMs.toFloat() / engine.durationMs else 0f,
                    onValueChange = { fraction ->
                        if (engine.durationMs > 0) engine.seekTo((fraction * engine.durationMs).toLong())
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(thumbColor = VinylOrange, activeTrackColor = VinylOrange)
                )
                Text(formatMs(engine.durationMs), fontSize = 11.sp, color = Muted)
            }
        }
    }
}

@Composable
fun LocalMusicTab(engine: PlayerEngine, onToast: (String) -> Unit) {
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

    LaunchedEffect(Unit) {
        if (hasPermission) reload()
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("搜索本地歌曲") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        when {
            !hasPermission -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = Muted, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("需要读取手机里的音频文件", color = Muted)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                                else Manifest.permission.READ_EXTERNAL_STORAGE
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VinylOrange)
                    ) { Text("授权扫描本地音乐") }
                }
            }
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VinylOrange)
                }
            }
            songs.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("手机里没有找到音乐文件", color = Muted)
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { reload() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("重新扫描")
                    }
                }
            }
            else -> {
                val filtered = if (query.isBlank()) songs else songs.filter {
                    it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
                }
                Text("共 ${filtered.size} 首", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(filtered, key = { _, song -> song.id }) { index, song ->
                        SongRow(
                            title = song.title,
                            subtitle = "${song.artist} · ${song.album}",
                            trailing = formatMs(song.durationMs),
                            isCurrent = engine.currentTitle == song.title && engine.playing
                        ) {
                            engine.playQueue(
                                filtered.map { QueueItem(it.title, it.artist, localUri = it.uri) },
                                index
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SongRow(title: String, subtitle: String, trailing: String, isCurrent: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (isCurrent) VinylOrange else Color(0xFFF3E4D3)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = if (isCurrent) Color.White else VinylOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(trailing, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun NeteaseTab(
    engine: PlayerEngine,
    quality: String,
    onQualityChange: (String) -> Unit,
    cookie: String,
    onCookieChange: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<NeteaseProfile?>(null) }
    val playlists = remember { mutableStateListOf<NeteasePlaylist>() }
    var loading by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var openPlaylist by remember { mutableStateOf<NeteasePlaylist?>(null) }
    val tracks = remember { mutableStateListOf<NeteaseTrack>() }
    var tracksLoading by remember { mutableStateOf(false) }

    fun loadAccount() {
        if (cookie.isBlank()) return
        loading = true
        scope.launch {
            runCatching {
                val p = withContext(Dispatchers.IO) { Netease.fetchProfile(cookie) }
                if (p == null) {
                    onCookieChange("")
                    onToast("网易云登录已失效，请重新扫码")
                } else {
                    profile = p
                    val list = withContext(Dispatchers.IO) { Netease.fetchUserPlaylists(p.userId, cookie) }
                    playlists.clear()
                    playlists.addAll(list)
                }
            }.onFailure { onToast("获取歌单失败：${it.message}") }
            loading = false
        }
    }

    LaunchedEffect(cookie) {
        if (cookie.isNotBlank() && profile == null) loadAccount()
    }

    if (showQr) {
        QrLoginDialog(
            onDismiss = { showQr = false },
            onSuccess = { newCookie ->
                showQr = false
                profile = null
                onCookieChange(newCookie)
                onToast("网易云登录成功")
            },
            onToast = onToast
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        when {
            cookie.isBlank() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("扫码登录网易云音乐", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("登录后获取你自己的歌单并播放", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { showQr = true },
                        colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("扫码登录")
                    }
                }
            }
            openPlaylist != null -> {
                val playlist = openPlaylist!!
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { openPlaylist = null }) { Text("← 歌单列表") }
                    Spacer(Modifier.width(4.dp))
                    Text(playlist.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (tracksLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                } else {
                    Text("共 ${tracks.size} 首", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
                            SongRow(
                                title = track.name,
                                subtitle = "${track.artists} · ${track.album}",
                                trailing = formatMs(track.durationMs),
                                isCurrent = engine.currentTitle == track.name && engine.playing
                            ) {
                                engine.playQueue(
                                    tracks.map { QueueItem(it.name, it.artists, neteaseId = it.id) },
                                    index
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile?.nickname ?: "网易云用户", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("共 ${playlists.size} 个歌单", color = Muted, fontSize = 12.sp)
                    }
                    IconButton(onClick = { loadAccount() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新", tint = VinylOrange)
                    }
                    TextButton(onClick = {
                        profile = null
                        playlists.clear()
                        onCookieChange("")
                        onToast("已退出网易云登录")
                    }) { Text("退出") }
                }
                Spacer(Modifier.height(4.dp))
                Text("音质（拿不到会自动降档）", color = Muted, fontSize = 12.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Netease.qualityLevels.forEach { (level, label) ->
                        FilterChip(
                            selected = quality == level,
                            onClick = { onQualityChange(level) },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VinylOrange,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(playlists, key = { _, playlist -> playlist.id }) { _, playlist ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        openPlaylist = playlist
                                        tracks.clear()
                                        tracksLoading = true
                                        scope.launch {
                                            runCatching {
                                                val list = withContext(Dispatchers.IO) {
                                                    Netease.fetchPlaylistTracks(playlist.id, cookie)
                                                }
                                                tracks.clear()
                                                tracks.addAll(list)
                                            }.onFailure { onToast("获取歌曲失败：${it.message}") }
                                            tracksLoading = false
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CardBg),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFF3E4D3)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = VinylOrange)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(playlist.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${playlist.trackCount} 首", color = Muted, fontSize = 12.sp)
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
