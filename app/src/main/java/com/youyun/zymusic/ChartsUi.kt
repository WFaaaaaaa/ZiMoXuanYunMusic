package com.youyun.zymusic

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun MoreChartsScreen(
    charts: List<NeteasePlaylist>,
    onBack: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit
) {
    val groups = remember(charts) {
        val grouped = charts.groupBy { it.source }
        val orderedSources = resultSourceOrder.filter { it in grouped } +
            grouped.keys.filter { it !in resultSourceOrder }
        orderedSources.map { source -> source to grouped[source].orEmpty() }
    }
    val pagerState = rememberPagerState(pageCount = { groups.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 18.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) {
                    Icon(
                        Icons.Filled.KeyboardArrowLeft,
                        contentDescription = "返回",
                        tint = Ink,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("热门榜单", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        "共 " + charts.size + " 个榜单 · 左右滑切换平台",
                        color = Muted,
                        fontSize = 13.sp
                    )
                }
            }
            if (charts.isEmpty() || groups.isEmpty()) {
                Box(modifier = Modifier.padding(horizontal = 18.dp)) { EmptyText("暂时没有榜单") }
            } else {
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp)
                ) {
                    itemsIndexed(groups, key = { _, group -> "chart-tab-" + group.first }) { index, group ->
                        val selected = pagerState.currentPage == index
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) VinylOrange else ChipBg)
                                .pressScaleClickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            PlatformIcon(group.first, size = 18.dp)
                            Spacer(Modifier.width(7.dp))
                            Text(
                                platformLabel(group.first),
                                color = if (selected) Color.White else Ink,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                group.second.size.toString(),
                                color = if (selected) Color.White.copy(alpha = 0.85f) else Muted,
                                fontSize = 11.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    groups.forEachIndexed { index, _ ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(width = if (pagerState.currentPage == index) 18.dp else 6.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pagerState.currentPage == index) VinylOrange
                                    else Muted.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val group = groups.getOrNull(page) ?: return@HorizontalPager
                    OverscrollBox(modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, top = 14.dp, bottom = 84.dp
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                group.second,
                                key = { _, playlist -> playlist.source + ":" + playlist.id + ":" + playlist.extraId }
                            ) { index, playlist ->
                                ChartCoverCard(playlist, rank = index + 1) { onPlaylist(playlist) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCoverCard(
    playlist: NeteasePlaylist,
    rank: Int,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.pressScaleClickable { onClick() }) {
        Box {
            CoverImage(
                playlist.coverUrl,
                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)),
                small = true
            )
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f))
                        )
                    )
            )
            PlatformIconBadge(
                playlist.source,
                Modifier.align(Alignment.TopStart).padding(7.dp),
                iconSize = 15.dp
            )
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(7.dp)
            ) {
                Text(
                    "TOP " + rank,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    if (playlist.playCount > 0) formatCount(playlist.playCount)
                    else if (playlist.trackCount > 0) playlist.trackCount.toString() + "首" else "",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            playlist.name,
            color = Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 17.sp,
            modifier = Modifier.height(36.dp)
        )
        Text(
            platformLabel(playlist.source) +
                if (playlist.trackCount > 0) " · " + playlist.trackCount + "首" else "",
            color = Muted,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
