package com.youyun.zymusic

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.WindowManager
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun MusicMvPlayerDialog(
    title: String,
    artist: String,
    resolve: () -> Pair<MusicMv?, String>,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var mvTitle by remember { mutableStateOf(title) }
    var mvArtist by remember { mutableStateOf(artist) }
    var playing by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var videoRatio by remember { mutableFloatStateOf(16f / 9f) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val exo = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(Unit) {
        val activity = context as? Activity
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            exo.release()
            activity?.requestedOrientation = previous
        }
    }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) { runCatching { resolve() }.getOrNull() }
        val mv = result?.first
        val playUrl = result?.second.orEmpty()
        if (mv != null) {
            if (mv.title.isNotBlank()) mvTitle = mv.title
            if (mv.artist.isNotBlank()) mvArtist = mv.artist
        }
        if (playUrl.isBlank() || playUrl.equals("null", true) ||
            !(playUrl.startsWith("http://") || playUrl.startsWith("https://"))) {
            error = when {
                mv == null -> "这首歌没有找到 MV"
                mv.blockReason.isNotBlank() -> mv.blockReason
                mv.source == "qq" -> "QQ 音乐 MV 拿不到播放地址：可能未登录、登录已过期，或该 MV 需要会员/受地区版权限制，请重新登录 QQ 音乐后再试"
                else -> "MV 拿不到播放地址，可能需要登录会员或受版权限制"
            }
            loading = false
        } else {
            url = playUrl
        }
    }

    LaunchedEffect(url) {
        if (url.isBlank() || url.equals("null", true) ||
            !(url.startsWith("http://") || url.startsWith("https://"))) return@LaunchedEffect
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoRatio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    loading = false
                    durationMs = exo.duration.coerceAtLeast(0L)
                }
                if (state == Player.STATE_ENDED) playing = false
            }
            override fun onPlayerError(e: PlaybackException) {
                loading = false
                error = "MV 播放失败（${e.errorCodeName}），请关闭后重试"
            }
        })
        exo.setMediaItem(MediaItem.fromUri(url))
        exo.prepare()
        exo.playWhenReady = true
        while (true) {
            if (!dragging) {
                positionMs = exo.currentPosition.coerceAtLeast(0L)
                if (exo.duration > 0) durationMs = exo.duration
            }
            delay(500)
        }
    }

    LaunchedEffect(controlsVisible, playing) {
        if (controlsVisible && playing) {
            delay(3500)
            controlsVisible = false
        }
    }

    BackHandler { onClose() }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.setBackgroundDrawable(ColorDrawable(AndroidColor.BLACK))
            window?.setDimAmount(0f)
            window?.addFlags(
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            )
            window?.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            onDispose { }
        }
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black)
                .clickable { controlsVisible = !controlsVisible }
        ) {
            if (url.isNotBlank()) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val screenRatio = maxWidth.value / maxHeight.value
                    val videoModifier = if (videoRatio > screenRatio) {
                        Modifier.width(maxWidth).height(maxWidth / videoRatio)
                    } else {
                        Modifier.height(maxHeight).width(maxHeight * videoRatio)
                    }
                    AndroidView(
                        factory = { ctx ->
                            SurfaceView(ctx).apply { exo.setVideoSurfaceView(this) }
                        },
                        onRelease = { exo.setVideoSurfaceView(null) },
                        modifier = videoModifier
                    )
                }
            }
            if (loading) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(14.dp))
                    Text("正在加载 MV…", color = Color.White, fontSize = 14.sp)
                }
            }
            if (error.isNotBlank()) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(error, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
                            .clickable { onClose() }.padding(horizontal = 26.dp, vertical = 11.dp)
                    ) {
                        Text("关闭", color = Color.White, fontSize = 14.sp)
                    }
                }
            }
            if (controlsVisible) {
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopStart)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            mvTitle.ifBlank { "MV" }, color = Color.White, fontSize = 17.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        if (mvArtist.isNotBlank()) {
                            Text(
                                mvArtist, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "关闭 MV", tint = Color.White)
                    }
                }
                if (url.isNotBlank() && error.isBlank()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (exo.isPlaying) exo.pause() else exo.play()
                                    controlsVisible = true
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playing) "暂停" else "播放",
                                    tint = Color.White, modifier = Modifier.size(34.dp)
                                )
                            }
                            Text(
                                formatMvTime(if (dragging) (dragFraction * durationMs).toLong() else positionMs),
                                color = Color.White, fontSize = 12.sp
                            )
                            Spacer(Modifier.width(10.dp))
                            Slider(
                                value = if (dragging) dragFraction
                                else if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                                else 0f,
                                onValueChange = { dragging = true; dragFraction = it; controlsVisible = true },
                                onValueChangeFinished = {
                                    if (durationMs > 0) exo.seekTo((dragFraction * durationMs).toLong())
                                    dragging = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = Color.White,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(formatMvTime(durationMs), color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun formatMvTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
