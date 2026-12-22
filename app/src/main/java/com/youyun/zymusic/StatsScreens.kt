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
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.compose.ui.draw.blur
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape as RRS
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.FormatAlignLeft
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatAlignRight
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.combinedClickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SkipNext as SkipNextIcon
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Checklist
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import io.github.zennmn.lyrickt.LyricLine as KtLyricLine
import io.github.zennmn.lyrickt.LyricSong
import io.github.zennmn.lyrickt.LyricToken
import io.github.zennmn.lyrickt.LyricTypography
import io.github.zennmn.lyrickt.LyricVoice
import io.github.zennmn.lyrickt.NativeLyricsView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.withLock
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest


@Composable
internal fun DownloadInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.width(86.dp))
        Text(value.ifBlank { "未知" }, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
    }
}

@Composable
fun DownloadManagerScreen(engine: PlayerEngine, onBack: () -> Unit, onToast: (String) -> Unit) {
    val context = LocalContext.current
    var infoItem by remember { mutableStateOf<DownloadManager.DoneItem?>(null) }
    var infoTask by remember { mutableStateOf<DownloadManager.Task?>(null) }
    LaunchedEffect(Unit) { DownloadManager.ensureLoaded(context) }
    val totalSize = DownloadManager.doneItems.sumOf { it.sizeBytes }
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("下载管理", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text("下载进度与已下载音乐", color = Muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(color = CardBg, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(VinylOrange.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("已下载 ${DownloadManager.doneItems.size} 首", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("占用 ${formatDownloadBytes(totalSize)}", color = Muted, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(DownloadManager.tasks.size.toString(), color = VinylOrange, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("正在下载", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
            item { SectionTitle("正在下载 (${DownloadManager.tasks.size})") }
            if (DownloadManager.tasks.isEmpty()) {
                item {
                    Surface(color = CardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "暂无下载任务，在歌单里点下载后这里看进度",
                            color = Muted, fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)
                        )
                    }
                }
            }
            itemsIndexed(DownloadManager.tasks, key = { _, task -> task.id }) { _, task ->
                val failed = task.status.startsWith("失败") || task.status == "已取消"
                Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CoverImage(task.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(13.dp)))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Text(task.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DownloadInfoChip(task.status, highlighted = !failed)
                                    if (task.qualityLabel.isNotBlank()) DownloadInfoChip(task.qualityLabel)
                                    if (task.formatLabel.isNotBlank()) DownloadInfoChip(task.formatLabel)
                                }
                            }
                            Text(
                                if (task.totalBytes > 0) "${(task.progress * 100).toInt()}%" else "--",
                                color = VinylOrange, fontWeight = FontWeight.Bold, fontSize = 16.sp
                            )
                        }
                        Spacer(Modifier.height(13.dp))
                        LinearProgressIndicator(
                            progress = { task.progress },
                            color = VinylOrange,
                            trackColor = ChipBg,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                buildString {
                                    append(formatDownloadBytes(task.downloadedBytes))
                                    if (task.totalBytes > 0) append(" / " + formatDownloadBytes(task.totalBytes))
                                    if (task.speedBps > 0) append(" · " + formatDownloadBytes(task.speedBps) + "/s")
                                    if (task.speedBps > 0 && task.totalBytes > task.downloadedBytes) {
                                        val etaSeconds = (task.totalBytes - task.downloadedBytes) / task.speedBps
                                        append(" · 约剩 " + if (etaSeconds >= 60) "${etaSeconds / 60}分${etaSeconds % 60}秒" else "${etaSeconds}秒")
                                    }
                                },
                                color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            DownloadCircleButton(Icons.Outlined.Info, "音频信息", VinylOrange) { infoTask = task }
                            Spacer(Modifier.width(8.dp))
                            if (!failed) {
                                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { DownloadManager.togglePause(task) }) {
                                    Text(if (task.paused) "继续" else "暂停", color = VinylOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(color = Color(0xFFD64545).copy(alpha = 0.1f), shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { DownloadManager.cancel(task) }) {
                                    Text("取消", color = Color(0xFFD64545), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                }
                            } else {
                                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { DownloadManager.tasks.remove(task) }) {
                                    Text("清除", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                }
                            }
                        }
                    }
                }
            }
            item { SectionTitle("已下载 (${DownloadManager.doneItems.size})") }
            if (DownloadManager.doneItems.isEmpty()) {
                item {
                    Surface(color = CardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Download, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("还没有已下载的音乐", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("下载完成的歌曲会保存在这里", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                itemsIndexed(DownloadManager.doneItems, key = { index, item -> index.toString() + "|" + item.uri }) { index, item ->
                    val format = downloadFormatLabel(item.fileName)
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().clickable {
                                engine.playQueue(
                                    DownloadManager.doneItems.map {
                                        QueueItem(it.title, it.artist, localUri = Uri.parse(it.uri), coverUrl = it.coverUrl.ifBlank { "embedded:" + it.uri }, source = "local")
                                    },
                                    index
                                )
                            }.padding(horizontal = 16.dp, vertical = 15.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoverImage(item.coverUrl, Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)))
                                Spacer(Modifier.width(13.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(3.dp))
                                    Text(item.artist, color = Muted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(10.dp))
                                DownloadCircleButton(Icons.Filled.PlayArrow, "播放", VinylOrange, filled = true) {
                                    engine.playQueue(
                                        listOf(QueueItem(item.title, item.artist, localUri = Uri.parse(item.uri), coverUrl = item.coverUrl.ifBlank { "embedded:" + item.uri }, source = "local")),
                                        0
                                    )
                                }
                            }
                            Spacer(Modifier.height(13.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DownloadInfoChip(item.qualityLabel.ifBlank { inferredQualityLabel(format, 0, "") }, highlighted = true)
                                    DownloadInfoChip(format)
                                    DownloadInfoChip(formatDownloadBytes(item.sizeBytes))
                                }
                                Spacer(Modifier.width(10.dp))
                                DownloadCircleButton(Icons.Outlined.Info, "音频信息", VinylOrange) { infoItem = item }
                                Spacer(Modifier.width(8.dp))
                                DownloadCircleButton(Icons.Filled.Delete, "删除", Muted) {
                                    DownloadManager.removeDone(context, item, deleteFile = true)
                                    onToast("已删除下载文件")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    infoItem?.let { item ->
        var audioInfo by remember(item.uri) { mutableStateOf<DownloadedAudioInfo?>(null) }
        LaunchedEffect(item.uri) {
            audioInfo = withContext(Dispatchers.IO) { readDownloadedAudioInfo(context, item.uri) }
        }
        val format = downloadFormatLabel(item.fileName)
        val info = audioInfo
        ZyDialog(onDismissRequest = { infoItem = null }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoverImage(item.coverUrl, Modifier.size(58.dp).clip(RoundedCornerShape(15.dp)))
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text(item.artist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(
                            Icons.Filled.Close, contentDescription = "关闭", tint = Muted,
                            modifier = Modifier.size(23.dp).clickable { infoItem = null }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        DownloadInfoChip(
                            if (info == null) item.qualityLabel.ifBlank { "读取中" }
                            else inferredQualityLabel(format, info.bitrateBps, item.qualityLabel),
                            highlighted = true
                        )
                        DownloadInfoChip(format)
                        DownloadInfoChip(formatDownloadBytes(item.sizeBytes))
                        if (info != null && info.durationMs > 0) DownloadInfoChip(formatAudioDuration(info.durationMs))
                    }
                    Spacer(Modifier.height(10.dp))
                    if (info == null) {
                        Text("正在读取音频信息…", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 14.dp))
                    } else {
                        DownloadInfoRow("音质", inferredQualityLabel(format, info.bitrateBps, item.qualityLabel))
                        if (item.qualityLabel.isNotBlank()) DownloadInfoRow("下载音质", item.qualityLabel)
                        DownloadInfoRow("格式", if (info.mime.isNotBlank()) "$format（${info.mime}）" else format)
                        DownloadInfoRow("码率", if (info.bitrateBps > 0) "${info.bitrateBps / 1000} kbps" else "未知")
                        DownloadInfoRow("采样率", if (info.sampleRate > 0) String.format("%.1f kHz", info.sampleRate / 1000f) else "未知")
                        DownloadInfoRow(
                            "声道",
                            when (info.channels) {
                                1 -> "单声道"
                                2 -> "立体声"
                                else -> if (info.channels > 0) "${info.channels} 声道" else "未知"
                            }
                        )
                        DownloadInfoRow("时长", formatAudioDuration(info.durationMs))
                        DownloadInfoRow("文件大小", formatDownloadBytes(item.sizeBytes))
                        DownloadInfoRow("专辑", item.album.ifBlank { info.album })
                        if (info.year.isNotBlank()) DownloadInfoRow("年份", info.year)
                        if (info.genre.isNotBlank()) DownloadInfoRow("流派", info.genre)
                        DownloadInfoRow("来源", downloadSourceLabel(item.source))
                        DownloadInfoRow("下载时间", formatDownloadTime(item.timeMs))
                        DownloadInfoRow("文件名", item.fileName)
                    }
                    Spacer(Modifier.height(16.dp))
                    ZyDialogButton("知道了", primary = true, modifier = Modifier.fillMaxWidth()) { infoItem = null }
                }
            }
        }
    }
    infoTask?.let { task ->
        ZyDialog(onDismissRequest = { infoTask = null }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoverImage(task.coverUrl, Modifier.size(58.dp).clip(RoundedCornerShape(15.dp)))
                        Spacer(Modifier.width(13.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text(task.artist, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(
                            Icons.Filled.Close, contentDescription = "关闭", tint = Muted,
                            modifier = Modifier.size(23.dp).clickable { infoTask = null }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    DownloadInfoRow("状态", task.status)
                    DownloadInfoRow("音质", task.qualityLabel.ifBlank { "获取地址后确定" })
                    DownloadInfoRow("格式", task.formatLabel.ifBlank { "获取地址后确定" })
                    DownloadInfoRow("专辑", task.album)
                    DownloadInfoRow("来源", downloadSourceLabel(task.source))
                    DownloadInfoRow(
                        "进度",
                        buildString {
                            append(formatDownloadBytes(task.downloadedBytes))
                            if (task.totalBytes > 0) append(" / " + formatDownloadBytes(task.totalBytes) + "（${(task.progress * 100).toInt()}%）")
                        }
                    )
                    if (task.speedBps > 0) DownloadInfoRow("速度", formatDownloadBytes(task.speedBps) + "/s")
                    Spacer(Modifier.height(16.dp))
                    ZyDialogButton("知道了", primary = true, modifier = Modifier.fillMaxWidth()) { infoTask = null }
                }
            }
        }
    }
}

internal data class RankItem(val userId: Int, val name: String, val avatar: String, val isPro: Boolean, val plays: Int, val seconds: Long)

@Composable
fun PlayRankScreen(engine: PlayerEngine, onBack: () -> Unit, onToast: (String) -> Unit = {}, onOpenStats: () -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var period by remember { mutableStateOf("day") }
    var metric by remember { mutableStateOf("seconds") }
    var items by remember { mutableStateOf<List<RankItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var localFallback by remember { mutableStateOf(false) }
    var updatedAt by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(period, metric, refreshTick) {
        while (true) {
            loading = items.isEmpty()
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    zyApiJson("rank/list&period=" + period + "&metric=" + metric + "&limit=50")
                }
            }
            val json = result.getOrNull()
            if (json != null) {
                val arr = json.optJSONArray("items")
                val list = mutableListOf<RankItem>()
                if (arr != null) for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (!o.has("user_id")) continue
                    list += RankItem(o.optInt("user_id"), o.optString("name").ifBlank { "ZYMusic 用户" },
                        o.optString("avatar"), o.optBoolean("is_pro"), o.optInt("plays"), o.optLong("seconds"))
                }
                items = list
                localFallback = false
                updatedAt = java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            } else {
                val summary = runCatching { PlayStats.summary(prefs) }.getOrNull()
                val myName = prefs.getString("zy_name", "")?.ifBlank { "我" } ?: "我"
                items = if (summary != null && (summary.totalPlays > 0 || summary.totalSeconds > 0)) listOf(
                    RankItem(0, myName, prefs.getString("zy_avatar", "") ?: "", prefs.getBoolean("zy_pro", false), summary.totalPlays, summary.totalSeconds)
                ) else emptyList()
                localFallback = true
            }
            loading = false
            kotlinx.coroutines.delay(180000)
        }
    }
    val myName = prefs.getString("zy_name", "") ?: ""
    val myIndex = items.indexOfFirst { myName.isNotBlank() && it.name == myName }
    fun rankValue(item: RankItem): String =
        if (metric == "seconds") {
            val totalMinutes = item.seconds / 60
            if (totalMinutes >= 60) "${totalMinutes / 60}时${totalMinutes % 60}分" else "${totalMinutes}分"
        } else item.plays.toString() + " 次"
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        LazyColumn(modifier = Modifier.fillMaxSize().iosOverscroll().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = CardBg, shape = CircleShape, modifier = Modifier.size(42.dp).clickable { onBack() }) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(26.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("听歌排行榜", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Text(
                            if (localFallback) "服务器暂未连接，显示本机数据"
                            else "每 3 分钟自动刷新" + if (updatedAt.isNotBlank()) " · 更新于 " + updatedAt else "",
                            color = Muted, fontSize = 11.sp
                        )
                    }
                    Surface(color = CardBg, shape = CircleShape, modifier = Modifier.size(42.dp).clickable { refreshTick++ }) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Refresh, contentDescription = "刷新排行", tint = Ink, modifier = Modifier.size(21.dp))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("day" to "日榜", "week" to "周榜", "month" to "月榜", "all" to "总榜").forEach { (value, label) ->
                            val selected = period == value
                            Surface(
                                color = if (selected) CardBg else Color.Transparent,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f).clickable { period = value }
                            ) {
                                Text(label, color = if (selected) Ink else Muted, fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (loading) {
                    Text("正在加载排行…", color = Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(16.dp))
                } else if (items.isEmpty()) {
                    EmptyText("这个榜单还没有数据，登录后听几首歌再来看看")
                    Spacer(Modifier.height(16.dp))
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth()) {
                        listOf(1, 0, 2).forEach { idx ->
                            val item = items.getOrNull(idx)
                            val first = idx == 0
                            Surface(
                                color = CardBg,
                                shape = RoundedCornerShape(24.dp),
                                border = if (first) BorderStroke(1.5.dp, VinylOrange) else BorderStroke(1.dp, Muted.copy(alpha = 0.12f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = if (first) 20.dp else 16.dp)
                                ) {
                                    Text("0" + (idx + 1), color = if (first) VinylOrange else Muted,
                                        fontSize = if (first) 22.sp else 19.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(10.dp))
                                    if (item != null && item.avatar.isNotBlank()) {
                                        CoverImage(item.avatar, Modifier.size(if (first) 76.dp else 64.dp).clip(CircleShape), small = true)
                                    } else {
                                        Box(Modifier.size(if (first) 76.dp else 64.dp).clip(CircleShape).background(ChipBg), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Person, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(30.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(item?.name ?: "虚位以待", color = if (item?.isPro == true) Color(0xFFC9821E) else Ink, fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text(if (item != null) rankValue(item) else "—",
                                        color = if (first) VinylOrange else Ink, fontWeight = FontWeight.Bold,
                                        fontSize = if (first) 16.sp else 14.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                            val myItem = items.getOrNull(myIndex)
                            val myAvatar = myItem?.avatar?.ifBlank { prefs.getString("zy_avatar", "") ?: "" }
                                ?: (prefs.getString("zy_avatar", "") ?: "")
                            val myDisplayName = myItem?.name ?: myName.ifBlank { "我" }
                            Surface(color = ChipBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (myAvatar.isNotBlank()) {
                                        CoverImage(myAvatar, Modifier.size(58.dp).clip(CircleShape), small = true)
                                    } else {
                                        Box(Modifier.size(58.dp).clip(CircleShape).background(CardBg), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Person, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(30.dp))
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(myDisplayName,
                                            color = if (myItem?.isPro == true || prefs.getBoolean("zy_pro", false)) Color(0xFFC9821E) else Ink,
                                            fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(3.dp))
                                        Text(if (myItem != null) rankValue(myItem) else "听歌后上榜",
                                            color = Muted, fontSize = 13.sp, maxLines = 1)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(if (myIndex >= 0) "第 " + (myIndex + 1) + " 名" else "暂未上榜",
                                            color = VinylOrange, fontWeight = FontWeight.Bold,
                                            fontSize = if (myIndex >= 0) 22.sp else 17.sp, maxLines = 1)
                                        Text("我的排名", color = Muted, fontSize = 11.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).clickable { onOpenStats() }) {
                                    Row(modifier = Modifier.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center) {
                                        Text("查看统计", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).clickable { metric = if (metric == "seconds") "plays" else "seconds" }) {
                                    Row(modifier = Modifier.padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center) {
                                        Text(if (metric == "seconds") "时长榜" else "次数榜", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "切换榜单", tint = Muted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
            if (items.size > 3) {
                item {
                    Surface(color = CardBg, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), modifier = Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(6.dp))
                    }
                }
                items(items.size - 3) { i ->
                    val index = i + 3
                    val item = items[index]
                    val last = index == items.lastIndex
                    Surface(
                        color = CardBg,
                        shape = if (last) RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp) else RoundedCornerShape(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (index + 1 < 10) "0" + (index + 1) else (index + 1).toString(),
                                    color = Muted, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                                    modifier = Modifier.width(36.dp))
                                if (item.avatar.isNotBlank()) {
                                    CoverImage(item.avatar, Modifier.size(52.dp).clip(CircleShape), small = true)
                                } else {
                                    Box(Modifier.size(52.dp).clip(CircleShape).background(ChipBg), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = VinylOrange)
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Text(item.name, color = if (item.isPro) Color(0xFFC9821E) else Ink,
                                    fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f))
                                Text(rankValue(item), color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                            }
                            if (!last) {
                                Box(Modifier.fillMaxWidth().padding(start = 122.dp, end = 18.dp).height(1.dp).background(Muted.copy(alpha = 0.10f)))
                            } else {
                                Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayStatsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    val statsVersion = PlayStats.version
    val summary = remember(statsVersion) { runCatching { PlayStats.summary(prefs) }.getOrElse { PlayStats.Summary(0, 0, 0, 0, 0, 0, emptyList(), emptyList(), emptyList()) } }
    var selectedDay by remember { mutableStateOf<PlayStats.DayStat?>(null) }
    var curveByPlays by remember { mutableStateOf(false) }
    var artistAvatars by remember {
        mutableStateOf(summary.artists.filter { it.avatar.isNotBlank() }.associate { it.name to it.avatar })
    }
    val avatarAttempted = remember { mutableSetOf<String>() }
    LaunchedEffect(summary.artists.map { it.name }) {
        val missing = summary.artists.filter { it.avatar.isBlank() && it.name !in avatarAttempted }
        avatarAttempted.addAll(missing.map { it.name })
        val known0 = summary.artists.filter { it.avatar.isNotBlank() }.associate { it.name to it.avatar }
        if (known0.isNotEmpty()) artistAvatars = artistAvatars + known0
        if (missing.isEmpty()) return@LaunchedEffect
        val found = runCatching {
            withContext(Dispatchers.IO) {
            missing.mapNotNull { artist ->
                val query = artist.name.split("/", "、", "&", ",").firstOrNull()?.trim().orEmpty()
                if (query.isBlank()) return@mapNotNull null
                val results = Netease.searchArtists(query, null)
                val match = results.firstOrNull { it.name == query } ?: results.firstOrNull()
                val avatar = match?.avatarUrl.orEmpty()
                if (avatar.isBlank()) null else artist.name to avatar
            }.toMap()
            }
        }.getOrDefault(emptyMap())
        val known = summary.artists.filter { it.avatar.isNotBlank() }.associate { it.name to it.avatar }
        if (known.isNotEmpty()) artistAvatars = artistAvatars + known
        if (found.isNotEmpty()) {
            found.forEach { (name, avatar) -> PlayStats.cacheArtistAvatar(prefs, name, avatar) }
            artistAvatars = artistAvatars + found
        }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp))
                    }
                    Text("播放统计", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                Spacer(Modifier.height(12.dp))
                if (summary.totalPlays == 0 && summary.totalSeconds == 0L) {
                    EmptyText("还没有播放记录，听几首歌再来看看")
                    Spacer(Modifier.height(20.dp))
                }
                Column {
                    listOf(
                        Triple(formatListenDuration(summary.totalSeconds), "总聆听", "${summary.totalPlays} 次播放"),
                        Triple(formatListenDuration(summary.todaySeconds), "今日", "${summary.todayPlays} 次播放"),
                        Triple(formatListenDuration(summary.weekSeconds), "近7天", "${summary.weekPlays} 次播放")
                    ).forEach { (value, label, sub) ->
                        Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, color = Muted, fontSize = 13.sp)
                                    Text(sub, color = Muted, fontSize = 12.sp)
                                }
                                Text(value, fontWeight = FontWeight.Bold, color = Ink, fontSize = 24.sp, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                SectionTitle("时光藏馆")
                Text("近10周封面墙，点方格看当天记录", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        val weeks = summary.days.chunked(10)
                        weeks.forEach { week ->
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                week.forEach { day ->
                                    val cover = day.topCover.ifBlank { day.covers.lastOrNull().orEmpty() }.ifBlank { null }
                                    Box(
                                        modifier = Modifier.weight(1f).aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (day.seconds > 0 || day.plays > 0) ChipBg
                                                else Muted.copy(alpha = 0.12f)
                                            )
                                            .clickable { selectedDay = day },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (cover != null) {
                                            CoverImage(cover, Modifier.fillMaxSize())
                                        } else if (day.plays > 0) {
                                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        val sel = selectedDay
                        Text(
                            if (sel == null) "点一个方格查看当天"
                            else "${sel.date.monthValue}月${sel.date.dayOfMonth}日 · 聆听 ${formatListenDuration(sel.seconds)} · ${sel.plays} 次播放",
                            color = Muted, fontSize = 12.sp
                        )
                    }
                }
                SectionTitle("聆听曲线")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false to "分钟", true to "首数").forEach { (byPlays, label) ->
                        Surface(
                            color = if (curveByPlays == byPlays) VinylOrange else ChipBg,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable { curveByPlays = byPlays }
                        ) {
                            Text(
                                label,
                                color = if (curveByPlays == byPlays) Color.White else Ink,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    val last14 = summary.days.filter { !it.date.isAfter(java.time.LocalDate.now()) }.takeLast(14)
                    val values = last14.map { if (curveByPlays) it.plays.toFloat() else it.seconds / 60f }
                    val maxValue = (values.maxOrNull() ?: 0f).coerceAtLeast(1f)
                    val lineColor = VinylOrange
                    Column(modifier = Modifier.padding(14.dp)) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                            val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width
                            val points = values.mapIndexed { i, v ->
                                androidx.compose.ui.geometry.Offset(
                                    i * stepX,
                                    size.height - (v / maxValue) * (size.height - 16f) - 8f
                                )
                            }
                            for (i in 0 until points.size - 1) {
                                drawLine(lineColor, points[i], points[i + 1], strokeWidth = 5f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            }
                            points.forEach { drawCircle(lineColor, radius = 6f, center = it) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row {
                            Text(
                                "${last14.firstOrNull()?.date?.monthValue ?: 0}/${last14.firstOrNull()?.date?.dayOfMonth ?: 0}",
                                color = Muted, fontSize = 11.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Text("近14天 · 最高 ${if (curveByPlays) "${maxValue.toInt()} 首" else "${maxValue.toInt()} 分钟"}", color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.weight(1f))
                            Text("今天", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                SectionTitle("常听歌曲")
            }
            if (summary.songs.isEmpty()) {
                item { EmptyText("暂无数据") }
            } else {
                itemsIndexed(summary.songs, key = { index, s -> index.toString() + "|" + s.title + "|" + s.artist }) { index, song ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", color = Muted, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.width(28.dp))
                        CoverImage(song.cover, Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)))
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(song.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("${song.plays} 次 · ${formatListenDuration(song.seconds)}", color = Muted, fontSize = 12.sp)
                    }
                }
            }
            item { SectionTitle("常听歌手") }
            if (summary.artists.isEmpty()) {
                item { EmptyText("暂无数据") }
            } else {
                itemsIndexed(summary.artists, key = { index, a -> index.toString() + "|" + a.name }) { index, artist ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${index + 1}", color = Muted, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.width(28.dp))
                        val avatarUrl = artistAvatars[artist.name].orEmpty()
                        if (avatarUrl.isNotBlank()) {
                            CoverImage(avatarUrl, Modifier.size(40.dp).clip(CircleShape))
                        } else {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(ChipBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(artist.name.take(1), color = VinylOrange, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                        Text(
                            artist.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                        )
                        Text("${artist.plays} 次 · ${formatListenDuration(artist.seconds)}", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
