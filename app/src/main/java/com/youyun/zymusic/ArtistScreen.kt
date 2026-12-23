package com.youyun.zymusic

import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.border
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ModeComment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.filled.Info
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class ArtistPageData(
    val avatarUrl: String = "",
    val about: String = "",
    val albumCount: Int = 0,
    val musicCount: Int = 0,
    val hotSongs: List<NeteaseTrack> = emptyList(),
    val albums: List<Netease.SearchAlbum> = emptyList(),
    val singles: List<Netease.SearchAlbum> = emptyList(),
    val latest: Netease.SearchAlbum? = null
)

internal suspend fun loadArtistPageData(
    context: Context,
    artist: Netease.SearchArtist,
    cookie: String,
    qqCookie: String
): ArtistPageData = coroutineScope {
    val hotDeferred = async(Dispatchers.IO) {
        runCatching {
            when (artist.source) {
                "qq" -> QqMusic.searchSongs(artist.name, qqCookie.ifBlank { null })
                    .filter { it.artists.contains(artist.name, true) }
                    .ifEmpty { QqMusic.searchSongs(artist.name, qqCookie.ifBlank { null }) }
                "kugou", "kugou_concept" -> Platforms.kugouArtistTracks(
                    artist.extraId.ifBlank { artist.id.toString() }, artist.source == "kugou_concept"
                )
                "kuwo" -> if (artist.extraId.isNotBlank() && artist.extraId.all { it.isDigit() }) {
                    Platforms.kuwoArtistDetail(artist.extraId).second
                        .ifEmpty { Platforms.kuwoArtistTracks(artist.name) }
                } else Platforms.kuwoArtistTracks(artist.name)
                "bodian" -> Bodian.artistTracks(artist.extraId.ifBlank { artist.id.toString() })
                "qianqian" -> Qianqian.artistTracks(artist.extraId)
                "huawei" -> Huawei.artistTracks(artist.extraId)
                "migu" -> Migu.artistTracks(artist.extraId)
                "apple" -> AppleMusic.artistTopSongs(context, artist.extraId)
                "youtube" -> YouTubeMusic.browseTracks(artist.extraId)
                "spotify" -> Spotify.artistTopSongs(context, artist.extraId)
                "soda" -> if (artist.extraId.isNotBlank() && artist.extraId.all { it.isDigit() }) {
                    Platforms.sodaArtistDetail(artist.extraId).second
                        .ifEmpty { Platforms.sodaSearch(artist.name) }
                } else Platforms.sodaSearch(artist.name)
                "bilibili" -> Bilibili.searchVideos(artist.name)
                else -> Netease.fetchArtistTopSongs(artist.id, cookie.ifBlank { null })
            }
        }.getOrDefault(emptyList())
    }
    val albumsDeferred = async(Dispatchers.IO) {
        runCatching {
            when (artist.source) {
                "netease" -> Netease.fetchArtistAlbums(artist.id, cookie.ifBlank { null })
                "qq" -> QqMusic.fetchArtistAlbums(artist.extraId, artist.name)
                    .ifEmpty { filterArtistAlbums(QqMusic.searchAlbums(artist.name, qqCookie.ifBlank { null }), artist.name) }
                "kugou" -> filterArtistAlbums(Platforms.kugouSearchAlbums(artist.name), artist.name)
                "kugou_concept" -> filterArtistAlbums(Platforms.kugouSearchAlbums(artist.name, true), artist.name)
                "kuwo" -> filterArtistAlbums(Platforms.kuwoSearchAlbums(artist.name), artist.name)
                "bodian" -> filterArtistAlbums(Bodian.searchAlbums(artist.name), artist.name)
                "qianqian" -> filterArtistAlbums(Qianqian.searchAlbums(artist.name), artist.name)
                "huawei" -> filterArtistAlbums(Huawei.searchAlbums(artist.name), artist.name)
                "soda" -> filterArtistAlbums(Platforms.sodaSearchAlbums(artist.name), artist.name)
                "apple" -> filterArtistAlbums(AppleMusic.searchAlbums(context, artist.name), artist.name)
                "youtube" -> filterArtistAlbums(YouTubeMusic.searchAlbums(artist.name), artist.name)
                "spotify" -> filterArtistAlbums(Spotify.searchAlbums(context, artist.name), artist.name)
                else -> emptyList()
            }
        }.getOrDefault(emptyList())
    }
    val detailDeferred = async(Dispatchers.IO) {
        runCatching {
            when (artist.source) {
                "netease" -> {
                    val detail = Netease.fetchArtistDetail(artist.id, cookie.ifBlank { null })
                    val desc = detail.briefDesc.ifBlank {
                        Netease.fetchArtistDesc(artist.id, cookie.ifBlank { null })
                    }
                    Triple(detail.avatarUrl, desc, detail.albumCount to detail.musicCount)
                }
                "qq" -> Triple("", QqMusic.fetchArtistDesc(artist.extraId), 0 to 0)
                else -> Triple("", "", 0 to 0)
            }
        }.getOrDefault(Triple("", "", 0 to 0))
    }
    val hot = hotDeferred.await()
    val allAlbums = albumsDeferred.await()
        .distinctBy { it.source + ":" + it.id + ":" + it.extraId + ":" + it.name }
    val detail = detailDeferred.await()
    val singles = allAlbums.filter { isSingleOrEp(it) }
    val albums = allAlbums.filter { !isSingleOrEp(it) }
    val latest = allAlbums.maxByOrNull { it.publishTime }?.takeIf { it.publishTime > 0 }
        ?: allAlbums.firstOrNull()
    ArtistPageData(
        avatarUrl = detail.first.ifBlank { artist.avatarUrl },
        about = detail.second.trim(),
        albumCount = detail.third.first.takeIf { it > 0 } ?: artist.albumCount,
        musicCount = detail.third.second.takeIf { it > 0 } ?: artist.musicCount,
        hotSongs = hot,
        albums = albums,
        singles = singles,
        latest = latest
    )
}

private fun filterArtistAlbums(
    albums: List<Netease.SearchAlbum>,
    artistName: String
): List<Netease.SearchAlbum> {
    val matched = albums.filter {
        it.artist.contains(artistName, true) || artistName.contains(it.artist, true) && it.artist.isNotBlank()
    }
    return matched.ifEmpty { albums }
}

private fun isSingleOrEp(album: Netease.SearchAlbum): Boolean {
    if (album.trackCount in 1..3) return true
    val name = album.name
    return name.contains("EP", true) || name.contains("单曲") ||
        name.contains("Single", true) || name.endsWith("- Single", true)
}

private fun formatPublishDate(timeMs: Long): String {
    if (timeMs <= 0) return ""
    return runCatching {
        SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(Date(timeMs))
    }.getOrDefault("")
}

@Composable
internal fun ArtistScreen(
    artist: Netease.SearchArtist,
    initialTracks: List<NeteaseTrack> = emptyList(),
    engine: PlayerEngine,
    cookie: String = "",
    qqCookie: String = "",
    onBack: () -> Unit,
    onAlbum: (Netease.SearchAlbum) -> Unit,
    onToggleFavoriteTrack: (NeteaseTrack) -> Unit = {},
    onToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var loading by remember(artist) { mutableStateOf(initialTracks.isEmpty()) }
    var data by remember(artist) {
        mutableStateOf(ArtistPageData(avatarUrl = artist.avatarUrl, hotSongs = initialTracks))
    }
    var aboutExpanded by remember(artist) { mutableStateOf(false) }
    var opsTrack by remember(artist) { mutableStateOf<NeteaseTrack?>(null) }
    var addToTrack by remember(artist) { mutableStateOf<NeteaseTrack?>(null) }
    var commentTrack by remember(artist) { mutableStateOf<NeteaseTrack?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val tintTarget = rememberQsArtistTint(data.avatarUrl.ifBlank { artist.avatarUrl })
    val pageBg by animateColorAsState(tintTarget, tween(600), label = "coverTint")
    val accent = androidx.compose.ui.graphics.lerp(pageBg, Color.White, 0.58f)
    val accentText = Color.White
    val accentSoft = Color.White.copy(alpha = 0.16f)
    val accentIcon = Color.White
    val aboutBg = androidx.compose.ui.graphics.lerp(pageBg, Color.Black, 0.16f)
    val featherColor = pageBg
    val pastHero by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val featherAlpha by animateFloatAsState(
        targetValue = if (pastHero) 1f else 0f,
        animationSpec = tween(220),
        label = "artist-feather"
    )
    LaunchedEffect(artist) {
        loading = initialTracks.isEmpty()
        val loaded = withContext(Dispatchers.IO) {
            runCatching { loadArtistPageData(context, artist, cookie, qqCookie) }
                .getOrDefault(ArtistPageData(avatarUrl = artist.avatarUrl))
        }
        data = if (loaded.hotSongs.isEmpty() && initialTracks.isNotEmpty()) {
            loaded.copy(hotSongs = initialTracks)
        } else loaded
        loading = false
        if (data.hotSongs.isEmpty() && data.albums.isEmpty() && data.singles.isEmpty()) {
            onToast("这个歌手暂时没有拿到数据")
        }
    }
    fun playHot(index: Int = 0, shuffle: Boolean = false) {
        if (data.hotSongs.isEmpty()) return
        engine.shuffle = shuffle
        engine.playQueue(data.hotSongs.map { it.toQueueItem() }, index.coerceIn(0, data.hotSongs.lastIndex))
    }
    val aboutIndex = 2 + listOf(data.latest != null, data.albums.isNotEmpty(), data.singles.isNotEmpty()).count { it } +
        if (loading || data.hotSongs.isEmpty()) 1 else 1
    Surface(modifier = Modifier.fillMaxSize(), color = pageBg) {
        Box(modifier = Modifier.fillMaxSize()) {
            OverscrollBox(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    item(key = "artist-hero") {
                        Box(
                            modifier = Modifier.fillMaxWidth().aspectRatio(0.86f).background(pageBg)
                        ) {
                            CoverImage(
                                data.avatarUrl.ifBlank { artist.avatarUrl },
                                Modifier.fillMaxWidth().requiredHeight(180.dp)
                                    .align(Alignment.TopCenter).offset(y = (-180).dp)
                                    .graphicsLayer { scaleY = -1.12f; scaleX = 1.08f }
                                    .blur(20.dp),
                                large = true
                            )
                            CoverImage(
                                data.avatarUrl.ifBlank { artist.avatarUrl },
                                Modifier.fillMaxWidth().aspectRatio(0.92f),
                                large = true
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.18f),
                                        0.16f to Color.Transparent,
                                        0.48f to Color.Transparent,
                                        0.8f to pageBg.copy(alpha = 0.92f),
                                        1f to pageBg
                                    )
                                )
                            )
                            Column(
                                modifier = Modifier.align(Alignment.BottomCenter)
                                    .fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    artist.name,
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(16.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                                ) {
                                    ArtistCircleButton(Icons.Filled.Info, "关于", 46.dp, containerColor = accentSoft, contentColor = accentIcon) {
                                        scope.launch { listState.animateScrollToItem(aboutIndex) }
                                    }
                                    ArtistCircleButton(Icons.Filled.PlayArrow, "播放", 64.dp, filled = true, containerColor = accent, contentColor = accentText) {
                                        playHot(0)
                                    }
                                    ArtistCircleButton(Icons.Filled.Shuffle, "随机播放", 46.dp, containerColor = accentSoft, contentColor = accentIcon) {
                                        playHot(data.hotSongs.indices.randomOrNull() ?: 0, shuffle = true)
                                    }
                                }
                            }
                        }
                    }
                    item(key = "artist-hot-title") {
                        ArtistSectionTitle("热门歌曲")
                    }
                    when {
                        loading -> item(key = "artist-loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = VinylOrange)
                                    Spacer(Modifier.height(12.dp))
                                    Text("正在加载歌手资料…", color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp)
                                }
                            }
                        }
                        data.hotSongs.isEmpty() -> item(key = "artist-hot-empty") {
                            Text(
                                "暂无歌曲",
                                color = Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                        else -> item(key = "artist-hot") {
                            ArtistTopSongs(data.hotSongs.take(12), engine, onPlay = { index -> playHot(index) }, onOps = { track -> opsTrack = track })
                        }
                    }
                    val latest = data.latest
                    if (!loading && latest != null) {
                        item(key = "artist-latest") {
                            Column {
                                ArtistSectionTitle("最新发布")
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .pressScaleClickable { onAlbum(latest) }
                                        .padding(horizontal = 20.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(
                                        latest.coverUrl,
                                        Modifier.size(110.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        val date = formatPublishDate(latest.publishTime)
                                        if (date.isNotBlank()) {
                                            Text(date, fontSize = 12.sp, color = Color.White.copy(alpha = 0.62f))
                                        }
                                        Text(
                                            latest.name,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = buildList {
                                            add(if (isSingleOrEp(latest)) "单曲 / EP" else "专辑")
                                            if (latest.trackCount > 0) add(latest.trackCount.toString() + " 首歌曲")
                                        }.joinToString(" · ")
                                        Text(sub, fontSize = 13.sp, color = Color.White.copy(alpha = 0.62f))
                                    }
                                }
                            }
                        }
                    }
                    if (!loading && data.albums.isNotEmpty()) {
                        item(key = "artist-albums") {
                            Column {
                                ArtistSectionTitle("专辑")
                                ArtistAlbumRow(data.albums, onAlbum)
                            }
                        }
                    }
                    if (!loading && data.singles.isNotEmpty()) {
                        item(key = "artist-singles") {
                            Column {
                                ArtistSectionTitle("单曲与 EP")
                                ArtistAlbumRow(data.singles, onAlbum)
                            }
                        }
                    }
                    if (!loading && (data.about.isNotBlank() || data.musicCount > 0 || data.albumCount > 0)) {
                        item(key = "artist-about") {
                            Column {
                                ArtistSectionTitle("关于" + artist.name)
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                                        .background(aboutBg, RoundedCornerShape(14.dp))
                                        .clickable { aboutExpanded = !aboutExpanded }
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (data.about.isNotBlank()) {
                                        Text(
                                            data.about,
                                            color = Color.White.copy(alpha = 0.62f),
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp,
                                            maxLines = if (aboutExpanded) Int.MAX_VALUE else 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (data.musicCount > 0 || data.albumCount > 0) {
                                        Text(
                                            data.musicCount.toString() + " 首歌曲 · " +
                                                data.albumCount.toString() + " 张专辑",
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.62f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            if (featherAlpha > 0f) {
                Box(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                        .height(statusTop + 60.dp + 32.dp)
                        .alpha(featherAlpha)
                        .background(
                            Brush.verticalGradient(
                                0f to featherColor.copy(alpha = 0.97f),
                                ((statusTop.value + 60f) / (statusTop.value + 92f)) * 0.75f to featherColor.copy(alpha = 0.93f),
                                ((statusTop.value + 60f) / (statusTop.value + 92f)) to featherColor.copy(alpha = 0.78f),
                                1f to Color.Transparent
                            )
                        )
                )
            }
            Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(statusTop + 60.dp)
                    .padding(start = 16.dp, end = 16.dp, top = statusTop),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtistGlassButton(Icons.Filled.KeyboardArrowLeft, "返回", onBack)
                Text(
                    artist.name,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp).alpha(featherAlpha),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.size(44.dp))
            }
        }
    }
    ArtistOpsSheets(
        opsTrack = opsTrack,
        addToTrack = addToTrack,
        commentTrack = commentTrack,
        engine = engine,
        cookie = cookie,
        qqCookie = qqCookie,
        onDismissOps = { opsTrack = null },
        onDismissAddTo = { addToTrack = null },
        onDismissComment = { commentTrack = null },
        onPlay = { track ->
            val idx = data.hotSongs.indexOf(track)
            if (idx >= 0) playHot(idx) else engine.playQueue(listOf(track.toQueueItem()), 0)
        },
        onAddTo = { track -> opsTrack = null; addToTrack = track },
        onComment = { track -> opsTrack = null; commentTrack = track },
        onToggleFavoriteTrack = onToggleFavoriteTrack,
        onToast = onToast
    )
}

@Composable
private fun ArtistGlassButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(44.dp).clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .pressScaleClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ArtistCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    size: androidx.compose.ui.unit.Dp,
    filled: Boolean = false,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape)
            .background(containerColor)
            .pressScaleClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = contentColor,
            modifier = Modifier.size(if (filled) 32.dp else 22.dp)
        )
    }
}

@Composable
private fun ArtistTopSongs(
    tracks: List<NeteaseTrack>,
    engine: PlayerEngine,
    onPlay: (Int) -> Unit,
    onOps: (NeteaseTrack) -> Unit = {}
) {
    val pageWidth = (LocalConfiguration.current.screenWidthDp * 0.88f).dp
    LazyHorizontalGrid(
        rows = GridCells.Fixed(4),
        modifier = Modifier.fillMaxWidth().height(64.dp * 4),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        gridItemsIndexed(
            tracks,
            key = { index, track -> "hot-" + index + "-" + track.source + track.id + track.qqMid + track.extraId }
        ) { index, track ->
            val isCurrent = engine.currentTitle == track.name && engine.currentArtist == track.artists
            Row(
                modifier = Modifier.width(pageWidth).fillMaxHeight()
                    .pressScaleClickable { onPlay(index) }
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverImage(track.coverUrl, Modifier.size(48.dp).clip(RoundedCornerShape(5.dp)))
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        track.name,
                        fontSize = 16.sp,
                        color = if (isCurrent) VinylOrange else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val caption = buildList {
                        if (track.artists.isNotBlank()) add(track.artists)
                        if (track.album.isNotBlank()) add(track.album)
                        if (track.durationMs > 0) add(formatMs(track.durationMs))
                    }.joinToString(" · ")
                    Text(caption, fontSize = 13.sp, color = Color.White.copy(alpha = 0.62f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    modifier = Modifier.size(40.dp).pressScaleClickable { onOps(track) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ArtistSectionTitle(title: String) {
    Text(
        title,
        color = Color.White,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 22.dp, bottom = 10.dp)
    )
}

@Composable
private fun ArtistAlbumRow(
    albums: List<Netease.SearchAlbum>,
    onAlbum: (Netease.SearchAlbum) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        items(albums, key = { it.source + ":" + it.id + ":" + it.extraId + ":" + it.name }) { album ->
            Column(
                modifier = Modifier.width(160.dp)
                    .pressScaleClickable { onAlbum(album) }
            ) {
                CoverImage(
                    album.coverUrl,
                    Modifier.size(160.dp).clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    album.name,
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val year = if (album.publishTime > 0) {
                    runCatching {
                        SimpleDateFormat("yyyy年", Locale.CHINA).format(Date(album.publishTime))
                    }.getOrDefault("")
                } else ""
                if (year.isNotBlank()) {
                    Text(year, color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }
}


@Composable
private fun rememberQsArtistTint(url: String): Color {
    val context = LocalContext.current
    var tint by remember(url) { mutableStateOf(Color(0xFF3A3A3E)) }
    LaunchedEffect(url) {
        if (url.isBlank()) return@LaunchedEffect
        val bmp = ImageCache.cached(url)
            ?: withContext(Dispatchers.IO) { ImageCache.load(context.applicationContext, url) }
            ?: return@LaunchedEffect
        tint = withContext(Dispatchers.Default) { qsDominantTint(bmp) }
    }
    return tint
}

internal fun qsDominantTint(bitmap: android.graphics.Bitmap): Color {
    val small = runCatching { android.graphics.Bitmap.createScaledBitmap(bitmap, 96, 96, true) }.getOrNull() ?: bitmap
    val hsl = FloatArray(3)
    var r = 0.0; var g = 0.0; var b = 0.0; var total = 0.0
    var pr = 0.0; var pg = 0.0; var pb = 0.0
    for (y in 0 until small.height) {
        for (x in 0 until small.width) {
            val pixel = small.getPixel(x, y)
            val cr = android.graphics.Color.red(pixel)
            val cg = android.graphics.Color.green(pixel)
            val cb = android.graphics.Color.blue(pixel)
            pr += cr; pg += cg; pb += cb
            androidx.core.graphics.ColorUtils.RGBToHSL(cr, cg, cb, hsl)
            val l = hsl[2]
            if (l < 0.12f || l > 0.92f) continue
            val weight = (Math.pow(hsl[1].toDouble(), 1.6) + 0.04) * (1.0 - Math.abs(l - 0.5) * 0.8)
            r += cr * weight; g += cg * weight; b += cb * weight; total += weight
        }
    }
    val count = small.width * small.height
    val fr: Double; val fg: Double; val fb: Double
    if (total > 1e-3) { fr = r / total; fg = g / total; fb = b / total }
    else { fr = pr / count; fg = pg / count; fb = pb / count }
    androidx.core.graphics.ColorUtils.RGBToHSL(fr.toInt(), fg.toInt(), fb.toInt(), hsl)
    hsl[1] = hsl[1].coerceAtMost(0.72f)
    hsl[2] = hsl[2].coerceIn(0.24f, 0.40f)
    if (small !== bitmap) small.recycle()
    return Color(androidx.core.graphics.ColorUtils.HSLToColor(hsl))
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistOpsSheets(
    opsTrack: NeteaseTrack?,
    addToTrack: NeteaseTrack?,
    commentTrack: NeteaseTrack?,
    engine: PlayerEngine,
    cookie: String,
    qqCookie: String,
    onDismissOps: () -> Unit,
    onDismissAddTo: () -> Unit,
    onDismissComment: () -> Unit,
    onPlay: (NeteaseTrack) -> Unit,
    onAddTo: (NeteaseTrack) -> Unit,
    onComment: (NeteaseTrack) -> Unit,
    onToggleFavoriteTrack: (NeteaseTrack) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    if (opsTrack != null) {
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = onDismissOps,
            containerColor = CardBg,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoverImage(opsTrack.coverUrl, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(opsTrack.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            listOf(opsTrack.artists, opsTrack.album).filter { it.isNotBlank() }.joinToString(" · "),
                            color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismissOps) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                Spacer(Modifier.height(6.dp))
                listOf(
                    Triple(Icons.Filled.PlayArrow, "播放") {
                        onPlay(opsTrack); onDismissOps()
                    },
                    Triple(Icons.Filled.SkipNext, "下一首播放") {
                        engine.enqueueNext(listOf(opsTrack.toQueueItem()))
                        onToast("已加入下一首播放"); onDismissOps()
                    },
                    Triple(Icons.Filled.FavoriteBorder, "收藏") {
                        onToggleFavoriteTrack(opsTrack)
                        onToast("已收藏"); onDismissOps()
                    },
                    Triple(Icons.Filled.Download, "下载") {
                        DownloadManager.enqueue(context.applicationContext, listOf(opsTrack), cookie, qqCookie)
                        onDismissOps()
                    },
                    Triple(Icons.Filled.QueueMusic, "加入播放队列") {
                        engine.enqueueEnd(listOf(opsTrack.toQueueItem()))
                        onToast("已加入播放队列"); onDismissOps()
                    },
                    Triple(Icons.Filled.PlaylistAdd, "添加到歌单") {
                        onAddTo(opsTrack)
                    },
                    Triple(Icons.Outlined.ModeComment, "评论") {
                        onComment(opsTrack)
                    }
                ).forEach { (icon, label, action) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { action() }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(18.dp))
                        Text(label, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        if (label == "添加到歌单") {
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
    if (addToTrack != null) {
        var names by remember(addToTrack) { mutableStateOf(loadCustomPlaylistNames(prefs)) }
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = onDismissAddTo,
            containerColor = CardBg,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            tonalElevation = 0.dp
        ) {
            PlaylistPickerSheetContent(
                title = "添加到歌单",
                subtitle = "已选 1 首",
                names = names,
                prefs = prefs,
                onCreate = { onToast("先在歌单页创建歌单") },
                onPick = { name ->
                    val added = addTracksToCustomPlaylist(
                        prefs, name,
                        listOf(addToTrack.toQueueItem().toSavedTrack())
                    )
                    onToast(if (added > 0) "已添加 1 首到「$name」" else "这首歌已经在「$name」里了")
                    names = loadCustomPlaylistNames(prefs)
                    onDismissAddTo()
                }
            )
        }
    }
    if (commentTrack != null) {
        var comments by remember(commentTrack) { mutableStateOf<List<SongComment>>(emptyList()) }
        var loading by remember(commentTrack) { mutableStateOf(true) }
        LaunchedEffect(commentTrack) {
            loading = true
            comments = withContext(Dispatchers.IO) {
                runCatching {
                    Comments.fetch(
                        commentTrack.source,
                        if (commentTrack.id > 0) commentTrack.id else null,
                        commentTrack.qqMid,
                        commentTrack.extraId,
                        true, 0
                    ).first
                }.getOrDefault(emptyList())
            }
            loading = false
        }
        ModalBottomSheet(
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            onDismissRequest = onDismissComment,
            containerColor = CardBg,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.fillMaxHeight(0.85f).padding(horizontal = 22.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "评论 · " + Comments.platformName(commentTrack.source),
                        color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissComment) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                when {
                    !Comments.supported(commentTrack.source) -> Text(
                        Comments.platformName(commentTrack.source) + "暂无歌曲评论",
                        color = Muted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 36.dp)
                    )
                    loading -> Text("正在加载评论…", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 36.dp))
                    comments.isEmpty() -> Text("暂无评论", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 36.dp))
                    else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(comments) { c ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                                CoverImage(c.avatar, Modifier.size(42.dp).clip(CircleShape))
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.nick, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(5.dp))
                                    Text(c.content, color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
                                    if (c.timeText.isNotBlank()) {
                                        Spacer(Modifier.height(5.dp))
                                        Text(c.timeText, color = Muted, fontSize = 12.sp)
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
