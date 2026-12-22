package com.youyun.zymusic

import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.IconButton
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
                "kuwo" -> Platforms.kuwoArtistTracks(artist.name)
                "bodian" -> Bodian.artistTracks(artist.extraId.ifBlank { artist.id.toString() })
                "qianqian" -> Qianqian.artistTracks(artist.extraId)
                "huawei" -> Huawei.artistTracks(artist.extraId)
                "migu" -> Migu.artistTracks(artist.extraId)
                "apple" -> AppleMusic.artistTopSongs(context, artist.extraId)
                "youtube" -> YouTubeMusic.browseTracks(artist.extraId)
                "spotify" -> Spotify.artistTopSongs(context, artist.extraId)
                "soda" -> Platforms.sodaSearch(artist.name)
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
    engine: PlayerEngine,
    cookie: String = "",
    qqCookie: String = "",
    onBack: () -> Unit,
    onAlbum: (Netease.SearchAlbum) -> Unit,
    onToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var loading by remember(artist) { mutableStateOf(true) }
    var data by remember(artist) { mutableStateOf(ArtistPageData(avatarUrl = artist.avatarUrl)) }
    var aboutExpanded by remember(artist) { mutableStateOf(false) }
    var menuExpanded by remember(artist) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val palette = rememberCoverPalette(data.avatarUrl.ifBlank { artist.avatarUrl })
    val pageBg = androidx.compose.ui.graphics.lerp(Paper, palette.vibrant, if (IsDarkTheme) 0.22f else 0.10f)
    val pastHero by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    LaunchedEffect(artist) {
        loading = true
        data = withContext(Dispatchers.IO) {
            runCatching { loadArtistPageData(context, artist, cookie, qqCookie) }
                .getOrDefault(ArtistPageData(avatarUrl = artist.avatarUrl))
        }
        loading = false
        if (data.hotSongs.isEmpty() && data.albums.isEmpty() && data.singles.isEmpty()) {
            onToast("这个歌手暂时没有拿到数据")
        }
    }
    fun shareArtist() {
        val text = artist.name + " - " + platformLabel(artist.source) +
            if (artist.source == "netease" && artist.id > 0) " https://music.163.com/artist?id=" + artist.id else ""
        runCatching {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                }.let { android.content.Intent.createChooser(it, "分享歌手") }
            )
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
                                    ArtistCircleButton(Icons.Filled.Info, "关于", 46.dp) {
                                        scope.launch { listState.animateScrollToItem(aboutIndex) }
                                    }
                                    ArtistCircleButton(Icons.Filled.PlayArrow, "播放", 64.dp, filled = true) {
                                        playHot(0)
                                    }
                                    ArtistCircleButton(Icons.Filled.Shuffle, "随机播放", 46.dp) {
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
                                    Text("正在加载歌手资料…", color = Muted, fontSize = 13.sp)
                                }
                            }
                        }
                        data.hotSongs.isEmpty() -> item(key = "artist-hot-empty") {
                            Text(
                                "暂无歌曲",
                                color = Muted,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                        else -> item(key = "artist-hot") {
                            ArtistTopSongs(data.hotSongs.take(12), engine) { index -> playHot(index) }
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
                                            Text(date, fontSize = 12.sp, color = Muted)
                                        }
                                        Text(
                                            latest.name,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = buildList {
                                            add(if (isSingleOrEp(latest)) "单曲 / EP" else "专辑")
                                            if (latest.trackCount > 0) add(latest.trackCount.toString() + " 首歌曲")
                                        }.joinToString(" · ")
                                        Text(sub, fontSize = 13.sp, color = Muted)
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
                                        .background(ChipBg, RoundedCornerShape(14.dp))
                                        .clickable { aboutExpanded = !aboutExpanded }
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (data.about.isNotBlank()) {
                                        Text(
                                            data.about,
                                            color = Muted,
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
                                            color = Muted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .padding(
                        start = 12.dp, end = 12.dp,
                        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtistGlassButton(Icons.Filled.KeyboardArrowLeft, "返回", onBack)
                Spacer(Modifier.weight(1f))
                if (pastHero) {
                    Text(
                        artist.name,
                        color = Ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(2f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { shareArtist() }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Filled.Share, contentDescription = "分享", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        ZyDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            ZyDropdownMenuItem(
                                text = { Text("随机播放热门歌曲") },
                                onClick = {
                                    menuExpanded = false
                                    playHot(data.hotSongs.indices.randomOrNull() ?: 0, shuffle = true)
                                }
                            )
                            ZyDropdownMenuItem(
                                text = { Text("分享歌手") },
                                onClick = {
                                    menuExpanded = false
                                    shareArtist()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistGlassButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.28f))
            .pressScaleClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun ArtistCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    size: androidx.compose.ui.unit.Dp,
    filled: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape)
            .background(if (filled) VinylOrange else ChipBg.copy(alpha = 0.92f))
            .pressScaleClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (filled) Color.White else Ink,
            modifier = Modifier.size(if (filled) 32.dp else 22.dp)
        )
    }
}

@Composable
private fun ArtistTopSongs(
    tracks: List<NeteaseTrack>,
    engine: PlayerEngine,
    onPlay: (Int) -> Unit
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
                        color = if (isCurrent) VinylOrange else Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val caption = buildList {
                        if (track.artists.isNotBlank()) add(track.artists)
                        if (track.album.isNotBlank()) add(track.album)
                        if (track.durationMs > 0) add(formatMs(track.durationMs))
                    }.joinToString(" · ")
                    Text(caption, fontSize = 13.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Ink, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ArtistSectionTitle(title: String) {
    Text(
        title,
        color = Ink,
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
                    color = Ink,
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
                    Text(year, color = Muted, fontSize = 13.sp, maxLines = 1)
                }
            }
        }
    }
}
