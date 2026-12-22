package com.youyun.zymusic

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
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        OverscrollBox(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                item(key = "artist-hero") {
                    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
                        CoverImage(
                            data.avatarUrl.ifBlank { artist.avatarUrl },
                            Modifier.fillMaxSize(),
                            large = true
                        )
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.28f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.72f)
                                    )
                                )
                            )
                        )
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.align(Alignment.TopStart).padding(start = 8.dp, top = 10.dp)
                                .size(40.dp).clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.32f))
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowLeft,
                                contentDescription = "返回",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.align(Alignment.BottomStart)
                                .fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlatformIcon(artist.source, size = 18.dp)
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    platformLabel(artist.source) + " · 歌手",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    artist.name,
                                    color = Color.White,
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (data.hotSongs.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier.size(52.dp).clip(CircleShape)
                                            .background(VinylOrange)
                                            .pressScaleClickable {
                                                engine.playQueue(data.hotSongs.map { it.toQueueItem() }, 0)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.PlayArrow,
                                            contentDescription = "播放热门歌曲",
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                            val meta = buildList {
                                if (data.albumCount > 0) add(data.albumCount.toString() + " 张专辑")
                                if (data.musicCount > 0) add(data.musicCount.toString() + " 首歌曲")
                            }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(meta, color = Color.White.copy(alpha = 0.82f), fontSize = 13.sp)
                            }
                        }
                    }
                }
                if (loading) {
                    item(key = "artist-loading") {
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
                }
                if (!loading && data.hotSongs.isNotEmpty()) {
                    item(key = "artist-hot-title") {
                        ArtistSectionTitle("热门歌曲")
                    }
                    itemsIndexed(
                        data.hotSongs.take(10),
                        key = { index, track -> "hot-" + index + "-" + track.source + track.id + track.qqMid + track.extraId }
                    ) { index, track ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                                .pressScaleClickable {
                                    engine.playQueue(data.hotSongs.map { it.toQueueItem() }, index)
                                }
                                .padding(horizontal = 18.dp, vertical = 7.dp)
                        ) {
                            Text(
                                (index + 1).toString(),
                                color = if (index < 3) VinylOrange else Muted,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(28.dp)
                            )
                            Box {
                                CoverImage(track.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
                                PlatformIconBadge(
                                    track.source,
                                    Modifier.align(Alignment.BottomEnd).padding(2.dp),
                                    iconSize = 12.dp
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.name,
                                    color = Ink,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    track.artists + if (track.album.isNotBlank()) " · " + track.album else "",
                                    color = Muted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(formatMs(track.durationMs), color = Muted, fontSize = 12.sp)
                        }
                    }
                }
                val latest = data.latest
                if (!loading && latest != null) {
                    item(key = "artist-latest") {
                        ArtistSectionTitle("最新发布")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(ChipBg)
                                .pressScaleClickable { onAlbum(latest) }
                                .padding(14.dp)
                        ) {
                            Box {
                                CoverImage(latest.coverUrl, Modifier.size(76.dp).clip(RoundedCornerShape(14.dp)))
                                PlatformIconBadge(
                                    latest.source,
                                    Modifier.align(Alignment.BottomEnd).padding(3.dp),
                                    iconSize = 13.dp
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    latest.name,
                                    color = Ink,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                val sub = buildList {
                                    if (isSingleOrEp(latest)) add("单曲 / EP") else add("专辑")
                                    formatPublishDate(latest.publishTime).takeIf { it.isNotBlank() }?.let { add(it) }
                                    if (latest.trackCount > 0) add(latest.trackCount.toString() + " 首")
                                }.joinToString(" · ")
                                Text(sub, color = Muted, fontSize = 12.5.sp, maxLines = 1)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "打开最新发布", tint = VinylOrange, modifier = Modifier.size(26.dp))
                        }
                    }
                }
                if (!loading && data.albums.isNotEmpty()) {
                    item(key = "artist-albums") {
                        ArtistSectionTitle("专辑")
                        ArtistAlbumRow(data.albums, onAlbum)
                    }
                }
                if (!loading && data.singles.isNotEmpty()) {
                    item(key = "artist-singles") {
                        ArtistSectionTitle("单曲与 EP")
                        ArtistAlbumRow(data.singles, onAlbum)
                    }
                }
                if (!loading && data.about.isNotBlank()) {
                    item(key = "artist-about") {
                        ArtistSectionTitle("关于")
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(ChipBg)
                                .clickable { aboutExpanded = !aboutExpanded }
                                .padding(16.dp)
                        ) {
                            Text(
                                data.about,
                                color = Ink,
                                fontSize = 13.5.sp,
                                lineHeight = 21.sp,
                                maxLines = if (aboutExpanded) Int.MAX_VALUE else 5,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (data.about.length > 140) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (aboutExpanded) "收起" else "展开全部",
                                    color = VinylOrange,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (!loading && data.hotSongs.isEmpty() && data.albums.isEmpty() &&
                    data.singles.isEmpty() && data.about.isBlank()
                ) {
                    item(key = "artist-empty") {
                        Text(
                            "这个平台暂时没有返回歌手数据",
                            color = Muted,
                            fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 36.dp)
                        )
                    }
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
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 12.dp)
    )
}

@Composable
private fun ArtistAlbumRow(
    albums: List<Netease.SearchAlbum>,
    onAlbum: (Netease.SearchAlbum) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(horizontal = 18.dp)
    ) {
        items(albums, key = { it.source + ":" + it.id + ":" + it.extraId + ":" + it.name }) { album ->
            Column(
                modifier = Modifier.width(132.dp)
                    .pressScaleClickable { onAlbum(album) }
            ) {
                Box {
                    CoverImage(
                        album.coverUrl,
                        Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                    )
                    PlatformIconBadge(
                        album.source,
                        Modifier.align(Alignment.TopStart).padding(6.dp),
                        iconSize = 14.dp
                    )
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    album.name,
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp,
                    modifier = Modifier.height(36.dp)
                )
                val sub = buildList {
                    formatPublishDate(album.publishTime).takeIf { it.isNotBlank() }?.let { add(it) }
                    if (album.trackCount > 0) add(album.trackCount.toString() + " 首")
                }.joinToString(" · ")
                if (sub.isNotBlank()) {
                    Text(sub, color = Muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
