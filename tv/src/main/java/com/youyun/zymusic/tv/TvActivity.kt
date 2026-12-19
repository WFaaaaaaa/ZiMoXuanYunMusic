package com.youyun.zymusic.tv

import android.content.Context
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.youyun.zymusic.AppContextHolder
import com.youyun.zymusic.AppLog
import com.youyun.zymusic.FlowCoverBackground
import com.youyun.zymusic.ImageCache
import com.youyun.zymusic.Netease
import com.youyun.zymusic.NeteasePlaylist
import com.youyun.zymusic.NeteaseProfile
import com.youyun.zymusic.NeteaseTrack
import com.youyun.zymusic.QrState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TvActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContextHolder.context = applicationContext
        AppLog.init(applicationContext)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                TvApp()
            }
        }
    }
}

private enum class TvNav(val label: String, val icon: ImageVector) {
    Recommend("推荐", Icons.Filled.Home),
    Mine("我的歌单", Icons.Filled.LibraryMusic),
    Search("搜索", Icons.Filled.Search),
    Login("账号", Icons.Filled.Person),
    Player("正在播放", Icons.Filled.QueueMusic)
}

private val Accent = Color(0xFF8AB4F8)
private val Panel = Color(0xCC1B1E28)
private val PanelFocused = Color(0xFF2A3040)

@Composable
private fun TvApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("zymusic_tv", Context.MODE_PRIVATE) }
    var cookie by remember { mutableStateOf(prefs.getString("netease_cookie", "") ?: "") }
    var profile by remember { mutableStateOf<NeteaseProfile?>(null) }
    var nav by remember { mutableStateOf(TvNav.Recommend) }
    var recommend by remember { mutableStateOf<List<NeteasePlaylist>>(emptyList()) }
    var mine by remember { mutableStateOf<List<NeteasePlaylist>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("") }
    var openPlaylist by remember { mutableStateOf<NeteasePlaylist?>(null) }
    var openTracks by remember { mutableStateOf<List<NeteaseTrack>>(emptyList()) }
    var tracksLoading by remember { mutableStateOf(false) }
    var queue by remember { mutableStateOf<List<NeteaseTrack>>(emptyList()) }
    var queueIndex by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var lyrics by remember { mutableStateOf<List<Netease.LyricLine>>(emptyList()) }
    var qualityLabel by remember { mutableStateOf("") }

    val player = remember { ExoPlayer.Builder(context).build() }
    val currentTrack = queue.getOrNull(queueIndex)

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    fun playAt(tracks: List<NeteaseTrack>, index: Int) {
        val track = tracks.getOrNull(index) ?: return
        queue = tracks
        queueIndex = index
        status = "正在获取播放地址…"
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                Netease.fetchSongUrl(track.id, cookie.ifBlank { null }, "lossless")
            }
            if (result == null) {
                status = ""
                toast("拿不到播放地址，可能需要登录会员账号")
                return@launch
            }
            qualityLabel = result.second
            player.setMediaItem(MediaItem.fromUri(result.first))
            player.prepare()
            player.play()
            status = ""
            lyrics = withContext(Dispatchers.IO) {
                runCatching { Netease.fetchLyrics(track.id, cookie.ifBlank { null }) }
                    .getOrDefault(emptyList())
            }
        }
    }

    fun playNext(step: Int) {
        if (queue.isEmpty()) return
        val next = (queueIndex + step).coerceIn(0, queue.lastIndex)
        if (next != queueIndex) playAt(queue, next)
    }

    val playNextState = rememberUpdatedState { playNext(1) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) playNextState.value()
                if (playbackState == Player.STATE_READY) {
                    durationMs = player.duration.coerceAtLeast(0L)
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(currentTrack?.id) {
        positionMs = 0L
        durationMs = currentTrack?.durationMs ?: 0L
        while (true) {
            positionMs = player.currentPosition.coerceAtLeast(0L)
            val d = player.duration
            if (d > 0) durationMs = d
            delay(500)
        }
    }

    LaunchedEffect(Unit) {
        loading = true
        recommend = withContext(Dispatchers.IO) {
            runCatching { Netease.fetchRecommendedPlaylists(cookie.ifBlank { null }, 30) }
                .getOrDefault(emptyList())
        }
        loading = false
    }
    LaunchedEffect(cookie) {
        if (cookie.isBlank()) {
            profile = null
            mine = emptyList()
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            val p = runCatching { Netease.fetchProfile(cookie) }.getOrNull()
            val list = if (p != null) {
                runCatching { Netease.fetchUserPlaylists(p.userId, cookie) }.getOrDefault(emptyList())
            } else emptyList()
            p to list
        }
        profile = loaded.first
        mine = loaded.second
    }

    fun openDetail(playlist: NeteasePlaylist) {
        openPlaylist = playlist
        openTracks = emptyList()
        tracksLoading = true
        scope.launch {
            openTracks = withContext(Dispatchers.IO) {
                runCatching { Netease.fetchPlaylistTracks(playlist.id, cookie) }
                    .getOrDefault(emptyList())
            }
            tracksLoading = false
        }
    }

    BackHandler(enabled = openPlaylist != null) { openPlaylist = null }
    BackHandler(enabled = openPlaylist == null && nav != TvNav.Recommend) { nav = TvNav.Recommend }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF101218))
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.MediaPlayPause,
                    Key.MediaPlay,
                    Key.MediaPause -> {
                        if (player.isPlaying) player.pause() else player.play()
                        true
                    }
                    Key.MediaNext -> { playNext(1); true }
                    Key.MediaPrevious -> { playNext(-1); true }
                    else -> false
                }
            }
    ) {
        FlowCoverBackground(
            coverUrl = currentTrack?.coverUrl ?: recommend.firstOrNull()?.coverUrl.orEmpty(),
            playing = playing,
            active = true,
            lightTone = false
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        Row(Modifier.fillMaxSize()) {
            NavRail(nav = nav, profile = profile) { selected ->
                nav = selected
                openPlaylist = null
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 8.dp, end = 48.dp, top = 36.dp, bottom = 24.dp)
            ) {
                val detail = openPlaylist
                when {
                    detail != null -> PlaylistDetail(
                        playlist = detail,
                        tracks = openTracks,
                        loading = tracksLoading,
                        currentId = currentTrack?.id,
                        onPlayAll = { if (openTracks.isNotEmpty()) playAt(openTracks, 0) },
                        onTrack = { index -> playAt(openTracks, index) }
                    )
                    nav == TvNav.Recommend -> PlaylistGrid(
                        title = "推荐歌单",
                        playlists = recommend,
                        loading = loading,
                        emptyText = "暂时拿不到推荐歌单，检查网络后重启应用",
                        onOpen = { openDetail(it) }
                    )
                    nav == TvNav.Mine -> {
                        if (cookie.isBlank()) {
                            EmptyHint("还没有登录", "去左侧「账号」用网易云 App 扫码登录，就能看到你的歌单")
                        } else {
                            PlaylistGrid(
                                title = "我的歌单",
                                playlists = mine,
                                loading = profile == null,
                                emptyText = "这个账号暂时没有歌单",
                                onOpen = { openDetail(it) }
                            )
                        }
                    }
                    nav == TvNav.Search -> SearchScreen(
                        cookie = cookie,
                        currentId = currentTrack?.id,
                        onPlay = { tracks, index -> playAt(tracks, index) }
                    )
                    nav == TvNav.Login -> LoginScreen(
                        profile = profile,
                        onLoggedIn = { newCookie ->
                            cookie = newCookie
                            prefs.edit().putString("netease_cookie", newCookie).apply()
                            toast("登录成功")
                            nav = TvNav.Mine
                        },
                        onLogout = {
                            cookie = ""
                            prefs.edit().remove("netease_cookie").apply()
                            toast("已退出登录")
                        }
                    )
                    nav == TvNav.Player -> Box(Modifier.weight(1f)) { PlayerScreen(
                        track = currentTrack,
                        playing = playing,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        lyrics = lyrics,
                        qualityLabel = qualityLabel,
                        onToggle = { if (player.isPlaying) player.pause() else player.play() },
                        onNext = { playNext(1) },
                        onPrevious = { playNext(-1) },
                        onSeek = { delta ->
                            val target = (player.currentPosition + delta)
                                .coerceIn(0L, (player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE))
                            player.seekTo(target)
                        }
                    ) }
                }
                if (status.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(status, color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp)
                }
                if (currentTrack != null && nav != TvNav.Player) {
                    Spacer(Modifier.height(14.dp))
                    NowPlayingBar(
                        track = currentTrack,
                        playing = playing,
                        onOpen = { nav = TvNav.Player; openPlaylist = null },
                        onToggle = { if (player.isPlaying) player.pause() else player.play() },
                        onNext = { playNext(1) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavRail(nav: TvNav, profile: NeteaseProfile?, onSelect: (TvNav) -> Unit) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
    Column(
        Modifier
            .width(232.dp)
            .fillMaxHeight()
            .padding(start = 40.dp, end = 20.dp, top = 40.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ZYMusic", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(
            profile?.nickname?.let { "你好，$it" } ?: "TV 版",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 15.sp
        )
        Spacer(Modifier.height(22.dp))
        TvNav.entries.forEachIndexed { index, item ->
            TvFocusable(
                modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                selected = nav == item,
                onClick = { onSelect(item) }
            ) { focused ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                focused -> Accent
                                nav == item -> PanelFocused
                                else -> Color.Transparent
                            }
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (focused) Color(0xFF101218) else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        item.label,
                        color = if (focused) Color(0xFF101218) else Color.White,
                        fontSize = 19.sp,
                        fontWeight = if (nav == item) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            "方向键移动 · 确定键选择\n返回键上一级",
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun TvFocusable(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit,
    content: @Composable (Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .scale(if (focused) 1.04f else 1f)
            .onFocusChanged { focused = it.isFocused }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
    ) {
        content(focused)
    }
}

@Composable
private fun CoverImage(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = ImageCache.cached(url), url) {
        value = ImageCache.cached(url)
            ?: withContext(Dispatchers.IO) { ImageCache.load(context.applicationContext, url) }
    }
    Box(modifier.background(Color(0xFF262B38)), contentAlignment = Alignment.Center) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
private fun ColumnScope.PlaylistGrid(
    title: String,
    playlists: List<NeteasePlaylist>,
    loading: Boolean,
    emptyText: String,
    onOpen: (NeteasePlaylist) -> Unit
) {
    Text(title, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(20.dp))
    when {
        loading -> LoadingHint("正在加载…")
        playlists.isEmpty() -> EmptyHint("这里是空的", emptyText)
        else -> LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
        ) {
            items(playlists, key = { it.id }) { playlist ->
                TvFocusable(onClick = { onOpen(playlist) }) { focused ->
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (focused) PanelFocused else Panel)
                            .border(
                                width = if (focused) 3.dp else 1.dp,
                                color = if (focused) Accent else Color.Transparent,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(10.dp)
                    ) {
                        CoverImage(
                            playlist.coverUrl,
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            playlist.name,
                            color = Color.White,
                            fontSize = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 21.sp
                        )
                        Text(
                            "${playlist.trackCount} 首",
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.PlaylistDetail(
    playlist: NeteasePlaylist,
    tracks: List<NeteaseTrack>,
    loading: Boolean,
    currentId: Long?,
    onPlayAll: () -> Unit,
    onTrack: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CoverImage(
            playlist.coverUrl,
            Modifier.size(120.dp).clip(RoundedCornerShape(18.dp))
        )
        Spacer(Modifier.width(24.dp))
        Column(Modifier.weight(1f)) {
            Text(
                playlist.name,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "共 ${tracks.size} 首 · 返回键回到歌单列表",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 16.sp
            )
            Spacer(Modifier.height(14.dp))
            TvFocusable(onClick = onPlayAll) { focused ->
                Row(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (focused) Accent else PanelFocused)
                        .padding(horizontal = 26.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "播放全部",
                        tint = if (focused) Color(0xFF101218) else Color.White
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "播放全部",
                        color = if (focused) Color(0xFF101218) else Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(22.dp))
    when {
        loading -> LoadingHint("正在加载歌曲…")
        tracks.isEmpty() -> EmptyHint("歌单是空的", "这个歌单暂时没有能播放的歌曲")
        else -> TrackList(tracks, currentId, onTrack)
    }
}

@Composable
private fun ColumnScope.TrackList(tracks: List<NeteaseTrack>, currentId: Long?, onTrack: (Int) -> Unit) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
    ) {
        itemsIndexed(tracks, key = { index, track -> "${track.id}-$index" }) { index, track ->
            TvFocusable(onClick = { onTrack(index) }) { focused ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                focused -> Accent
                                track.id == currentId -> PanelFocused
                                else -> Panel
                            }
                        )
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${index + 1}",
                        color = if (focused) Color(0xFF101218) else Color.White.copy(alpha = 0.55f),
                        fontSize = 16.sp,
                        modifier = Modifier.width(44.dp)
                    )
                    CoverImage(track.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.name,
                            color = if (focused) Color(0xFF101218) else Color.White,
                            fontSize = 19.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artists,
                            color = if (focused) Color(0xFF101218).copy(alpha = 0.7f)
                            else Color.White.copy(alpha = 0.6f),
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        formatTime(track.durationMs),
                        color = if (focused) Color(0xFF101218) else Color.White.copy(alpha = 0.55f),
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.SearchScreen(
    cookie: String,
    currentId: Long?,
    onPlay: (List<NeteaseTrack>, Int) -> Unit
) {
    var keyword by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<NeteaseTrack>>(emptyList()) }
    var hot by remember { mutableStateOf<List<String>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        hot = withContext(Dispatchers.IO) {
            runCatching { Netease.fetchHotSearch(cookie.ifBlank { null }) }.getOrDefault(emptyList())
        }.take(10)
    }
    fun search(word: String) {
        if (word.isBlank()) return
        searching = true
        scope.launch {
            results = withContext(Dispatchers.IO) {
                runCatching { Netease.searchSongs(word, cookie.ifBlank { null }) }
                    .getOrDefault(emptyList())
            }
            searching = false
        }
    }
    Text("搜索", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(20.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        var fieldFocused by remember { mutableStateOf(false) }
        Box(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .border(
                    width = if (fieldFocused) 3.dp else 1.dp,
                    color = if (fieldFocused) Accent else Color.White.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 22.dp, vertical = 16.dp)
                .onFocusChanged { fieldFocused = it.isFocused }
        ) {
            if (keyword.isEmpty()) {
                Text("输入歌名或歌手", color = Color.White.copy(alpha = 0.45f), fontSize = 20.sp)
            }
            BasicTextField(
                value = keyword,
                onValueChange = { keyword = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 20.sp),
                cursorBrush = SolidColor(Accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.width(16.dp))
        TvFocusable(onClick = { search(keyword) }) { focused ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (focused) Accent else PanelFocused)
                    .padding(horizontal = 30.dp, vertical = 17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = "搜索",
                    tint = if (focused) Color(0xFF101218) else Color.White
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "搜索",
                    color = if (focused) Color(0xFF101218) else Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
    if (hot.isNotEmpty() && results.isEmpty()) {
        Spacer(Modifier.height(22.dp))
        Text("热门搜索", color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().height(132.dp)
        ) {
            items(hot) { word ->
                TvFocusable(onClick = { keyword = word; search(word) }) { focused ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (focused) Accent else Panel)
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            word,
                            color = if (focused) Color(0xFF101218) else Color.White,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    when {
        searching -> LoadingHint("正在搜索…")
        results.isNotEmpty() -> TrackList(results, currentId) { index -> onPlay(results, index) }
    }
}

@Composable
private fun LoginScreen(
    profile: NeteaseProfile?,
    onLoggedIn: (String) -> Unit,
    onLogout: () -> Unit
) {
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var qrStatus by remember { mutableStateOf("正在生成二维码…") }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(profile?.userId, round) {
        if (profile != null) return@LaunchedEffect
        qrStatus = "正在生成二维码…"
        qrBitmap = null
        val key = withContext(Dispatchers.IO) {
            runCatching { Netease.createQrKey() }.getOrDefault("")
        }
        if (key.isBlank()) {
            qrStatus = "二维码生成失败，检查网络后点刷新"
            return@LaunchedEffect
        }
        qrBitmap = withContext(Dispatchers.Default) { makeQrBitmap(Netease.qrContent(key), 520) }
        qrStatus = "用网易云音乐 App 扫码登录"
        while (true) {
            delay(2000)
            when (val state = withContext(Dispatchers.IO) {
                runCatching { Netease.checkQr(key) }.getOrDefault(QrState.Waiting)
            }) {
                QrState.Waiting -> qrStatus = "用网易云音乐 App 扫码登录"
                QrState.Scanned -> qrStatus = "已扫码，请在手机上确认"
                QrState.Expired -> {
                    qrStatus = "二维码过期了，正在刷新…"
                    round++
                    return@LaunchedEffect
                }
                is QrState.Success -> {
                    onLoggedIn(state.cookie)
                    return@LaunchedEffect
                }
                is QrState.Failed -> qrStatus = state.message
            }
        }
    }
    Text("账号", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(24.dp))
    if (profile != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverImage(profile.avatarUrl, Modifier.size(110.dp).clip(CircleShape))
            Spacer(Modifier.width(26.dp))
            Column {
                Text(profile.nickname, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (profile.vipType > 0) "网易云会员账号" else "网易云账号",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 17.sp
                )
                Spacer(Modifier.height(18.dp))
                TvFocusable(onClick = onLogout) { focused ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (focused) Accent else PanelFocused)
                            .padding(horizontal = 28.dp, vertical = 13.dp)
                    ) {
                        Text(
                            "退出登录",
                            color = if (focused) Color(0xFF101218) else Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(300.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = qrBitmap
                if (bmp != null) {
                    Image(bmp.asImageBitmap(), contentDescription = "登录二维码", Modifier.fillMaxSize())
                } else {
                    CircularProgressIndicator(color = Accent)
                }
            }
            Spacer(Modifier.width(36.dp))
            Column {
                Text("扫码登录网易云", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(qrStatus, color = Color.White.copy(alpha = 0.75f), fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "登录后能同步你的歌单，会员歌曲也能正常播放",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(20.dp))
                TvFocusable(onClick = { round++ }) { focused ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (focused) Accent else PanelFocused)
                            .padding(horizontal = 28.dp, vertical = 13.dp)
                    ) {
                        Text(
                            "刷新二维码",
                            color = if (focused) Color(0xFF101218) else Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerScreen(
    track: NeteaseTrack?,
    playing: Boolean,
    positionMs: Long,
    durationMs: Long,
    lyrics: List<Netease.LyricLine>,
    qualityLabel: String,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit
) {
    if (track == null) {
        EmptyHint("还没有在播放", "去推荐或搜索里选一首歌，确定键就能播放")
        return
    }
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier.width(430.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CoverImage(track.coverUrl, Modifier.size(330.dp).clip(RoundedCornerShape(26.dp)))
            Spacer(Modifier.height(24.dp))
            Text(
                track.name,
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                track.artists,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (qualityLabel.isNotBlank()) {
                Text(
                    qualityText(qualityLabel),
                    color = Accent,
                    fontSize = 15.sp
                )
            }
            Spacer(Modifier.height(22.dp))
            val progress = if (durationMs > 0) {
                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Accent)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
                Text(formatTime(durationMs), color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
            }
            Spacer(Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlButton(Icons.Filled.SkipPrevious, "上一首", 64.dp, onPrevious)
                ControlButton(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    if (playing) "暂停" else "播放",
                    84.dp,
                    onToggle
                )
                ControlButton(Icons.Filled.SkipNext, "下一首", 64.dp, onNext)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SeekButton("快退 10 秒") { onSeek(-10_000L) }
                SeekButton("快进 10 秒") { onSeek(10_000L) }
            }
        }
        Spacer(Modifier.width(48.dp))
        LyricsColumn(lyrics, positionMs, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun ControlButton(icon: ImageVector, label: String, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    TvFocusable(onClick = onClick) { focused ->
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (focused) Accent else PanelFocused)
                .border(
                    width = if (focused) 3.dp else 1.dp,
                    color = if (focused) Color.White else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (focused) Color(0xFF101218) else Color.White,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

@Composable
private fun SeekButton(label: String, onClick: () -> Unit) {
    TvFocusable(onClick = onClick) { focused ->
        Box(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (focused) Accent else Panel)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                label,
                color = if (focused) Color(0xFF101218) else Color.White,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun LyricsColumn(lyrics: List<Netease.LyricLine>, positionMs: Long, modifier: Modifier = Modifier) {
    if (lyrics.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("这首歌暂时没有歌词", color = Color.White.copy(alpha = 0.55f), fontSize = 20.sp)
        }
        return
    }
    val currentIndex = lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val listState = rememberLazyListState()
    LaunchedEffect(currentIndex) {
        runCatching { listState.animateScrollToItem((currentIndex - 3).coerceAtLeast(0)) }
    }
    LazyColumn(
        state = listState,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(vertical = 120.dp)
    ) {
        itemsIndexed(lyrics, key = { index, line -> "${line.timeMs}-$index" }) { index, line ->
            val active = index == currentIndex
            Column {
                Text(
                    line.text,
                    color = if (active) Color.White else Color.White.copy(alpha = 0.42f),
                    fontSize = if (active) 30.sp else 23.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    lineHeight = if (active) 38.sp else 30.sp
                )
                if (line.translation.isNotBlank()) {
                    Text(
                        line.translation,
                        color = if (active) Accent else Color.White.copy(alpha = 0.35f),
                        fontSize = 17.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingBar(
    track: NeteaseTrack,
    playing: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Panel)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TvFocusable(onClick = onOpen, modifier = Modifier.weight(1f)) { focused ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (focused) PanelFocused else Color.Transparent)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverImage(track.coverUrl, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        track.name,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        track.artists,
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(16.dp))
        ControlButton(
            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            if (playing) "暂停" else "播放",
            58.dp,
            onToggle
        )
        Spacer(Modifier.width(12.dp))
        ControlButton(Icons.Filled.SkipNext, "下一首", 58.dp, onNext)
    }
}

@Composable
private fun LoadingHint(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(color = Accent, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Text(text, color = Color.White.copy(alpha = 0.8f), fontSize = 19.sp)
    }
}

@Composable
private fun EmptyHint(title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(18.dp))
        Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(body, color = Color.White.copy(alpha = 0.65f), fontSize = 17.sp)
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun qualityText(label: String): String = when (label) {
    "sky" -> "沉浸环绕声"
    "jymaster" -> "超清母带"
    "jyeffect" -> "高清臻音"
    "hires" -> "Hi-Res"
    "lossless" -> "无损"
    "exhigh" -> "极高 320k"
    "standard" -> "标准"
    "trial" -> "试听片段"
    else -> label
}

private fun makeQrBitmap(content: String, size: Int): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
        }
    }
    bitmap
}.getOrNull()
