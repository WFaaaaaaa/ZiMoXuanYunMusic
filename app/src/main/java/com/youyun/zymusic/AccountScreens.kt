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
fun BetaScreen(zyToken: String, zyPro: Boolean, onBack: () -> Unit, onToast: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val slideX by animateFloatAsState(if (entered && !leaving) 0f else 1f, tween(280, easing = FastOutSlowInEasing), label = "beta-slide")
    fun goBack() {
        if (leaving) return
        leaving = true
        scope.launch { kotlinx.coroutines.delay(280); onBack() }
    }
    var info by remember { mutableStateOf<JSONObject?>(null) }
    var loading by remember { mutableStateOf(true) }
    var joining by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadPercent by remember { mutableStateOf(-1) }
    val betaContext = androidx.compose.ui.platform.LocalContext.current
    fun load() {
        loading = true
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { zyApiJson("beta/info", zyToken) } }
                .onSuccess { info = it }
                .onFailure { onToast(it.message ?: "加载失败") }
            loading = false
        }
    }
    LaunchedEffect(Unit) { load() }
    val gold = Color(0xFFC9821E)
    val deep = Color(0xFF2A2118)
    Column(
        modifier = Modifier.fillMaxSize()
            .graphicsLayer { translationX = size.width * slideX; alpha = 1f - slideX * 0.25f }
            .background(Paper)
            .padding(horizontal = 18.dp).padding(top = 10.dp, bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { goBack() }) {
                Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = Ink)
            }
            Text("尝鲜测试", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier.clip(RoundedCornerShape(7.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF3E3B8), Color(0xFFE4C87E))))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text("PRO", color = Color(0xFF7A5C14), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(deep, Color(0xFF4A3826), Color(0xFF8A6A3B))))
                .padding(22.dp)
        ) {
            Column {
                Icon(Icons.Filled.Radar, contentDescription = null, tint = Color(0xFFE4C87E), modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(12.dp))
                Text("抢先体验新版本", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "尝鲜版本会先推送给报名用户，名额有限，先到先得。",
                    color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, lineHeight = 19.sp
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                when {
                    loading -> Text("正在加载…", color = Muted, fontSize = 14.sp)
                    info == null -> Text("加载失败，下拉重试", color = Muted, fontSize = 14.sp)
                    info!!.optBoolean("has_beta") -> {
                        val j = info!!
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("当前尝鲜版本", color = Muted, fontSize = 12.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(j.optString("version"), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                                    .background(if (j.optBoolean("is_open")) Color(0xFFEAF6EC) else ChipBg)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    if (j.optBoolean("is_open")) "报名开放中" else "报名未开放",
                                    color = if (j.optBoolean("is_open")) Color(0xFF2E7D32) else Muted,
                                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        if (j.optString("description").isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(j.optString("description"), color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                        }
                        Spacer(Modifier.height(18.dp))
                        val maxUsers = j.optInt("max_users")
                        val joinedCount = j.optInt("joined_count")
                        Row {
                            Column(Modifier.weight(1f)) {
                                Text("已报名", color = Muted, fontSize = 12.sp)
                                Text("$joinedCount 人", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("最多人数", color = Muted, fontSize = 12.sp)
                                Text(if (maxUsers > 0) "$maxUsers 人" else "不限", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("剩余名额", color = Muted, fontSize = 12.sp)
                                Text(
                                    if (maxUsers > 0) "${j.optInt("remaining")} 个" else "不限",
                                    color = gold, fontSize = 17.sp, fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (maxUsers > 0) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)).background(ChipBg)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(
                                        (joinedCount.toFloat() / maxUsers.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    ).fillMaxHeight().clip(RoundedCornerShape(999.dp))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFFE4C87E), gold)))
                                )
                            }
                        }
                    }
                    else -> {
                        Text("暂无尝鲜版本", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("有新版本开放尝鲜时会在这里显示，敬请期待。", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val j = info
        val joined = j?.optBoolean("joined") == true
        val canJoin = j?.optBoolean("can_join") == true
        val canDownload = j?.optBoolean("can_download") == true && zyPro
        val btnText = when {
            downloading -> if (downloadPercent in 0..100) "下载中 $downloadPercent%" else "下载中…"
            canDownload -> "下载尝鲜版本" + (j?.optLong("apk_size")?.takeIf { it > 0 }?.let { "（${it / 1048576} MB）" } ?: "")
            joined -> "已报名，等待推送"
            !zyPro -> "Pro 专属，开通后可报名"
            j?.optBoolean("has_beta") != true -> "暂无尝鲜版本"
            j.optBoolean("is_full") -> "名额已满"
            !j.optBoolean("is_open") -> "报名未开放"
            joining -> "报名中…"
            else -> "立即报名"
        }
        Box(
            modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(999.dp))
                .background(
                    if ((canJoin && !joining) || (canDownload && !downloading)) Brush.linearGradient(listOf(Color(0xFFE4C87E), gold))
                    else Brush.linearGradient(listOf(ChipBg, ChipBg))
                )
                .clickable(enabled = (canJoin && !joining) || (canDownload && !downloading)) {
                    if (canDownload) {
                        downloading = true
                        downloadPercent = -1
                        scope.launch {
                            runCatching {
                                val file = withContext(Dispatchers.IO) {
                                    val conn = java.net.URL("https://zymusic.cv/api/?action=beta/download")
                                        .openConnection() as java.net.HttpURLConnection
                                    conn.connectTimeout = 15000
                                    conn.readTimeout = 60000
                                    conn.setRequestProperty("Authorization", "Bearer " + zyToken)
                                    val code = conn.responseCode
                                    if (code !in 200..299) {
                                        val text = conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                                        conn.disconnect()
                                        throw IllegalStateException(
                                            runCatching { JSONObject(text).optString("error") }.getOrDefault("")
                                                .ifBlank { "下载失败（HTTP $code）" }
                                        )
                                    }
                                    val total = conn.contentLengthLong
                                    val expectedSize = j?.optLong("apk_size") ?: 0L
                                    if (expectedSize > 0 && total > 0 && total != expectedSize) {
                                        conn.disconnect()
                                        throw IllegalStateException("安装包大小不一致，请重试")
                                    }
                                    val dir = java.io.File(betaContext.cacheDir, "share").apply { mkdirs() }
                                    val outFile = java.io.File(dir, "ZYMusic-beta.apk")
                                    var done = 0L
                                    var lastPercent = -1
                                    conn.inputStream.use { input ->
                                        outFile.outputStream().use { output ->
                                            val buffer = ByteArray(64 * 1024)
                                            while (true) {
                                                val read = input.read(buffer)
                                                if (read < 0) break
                                                output.write(buffer, 0, read)
                                                done += read
                                                if (total > 0) {
                                                    val percent = (done * 100 / total).toInt().coerceIn(0, 100)
                                                    if (percent != lastPercent) {
                                                        lastPercent = percent
                                                        withContext(Dispatchers.Main) { downloadPercent = percent }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    conn.disconnect()
                                    if (outFile.length() <= 0L || done != outFile.length() ||
                                        (total > 0 && done != total) ||
                                        (expectedSize > 0 && done != expectedSize)
                                    ) {
                                        outFile.delete()
                                        throw IllegalStateException("下载不完整，请重试")
                                    }
                                    outFile
                                }
                                val uri = androidx.core.content.FileProvider.getUriForFile(
                                    betaContext, betaContext.packageName + ".fileprovider", file
                                )
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/vnd.android.package-archive")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                betaContext.startActivity(intent)
                                onToast("下载完成，正在打开安装")
                            }.onFailure { onToast(it.message ?: "下载失败") }
                            downloading = false
                            downloadPercent = -1
                        }
                        return@clickable
                    }
                    joining = true
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) { zyApiJson("beta/join", zyToken, JSONObject()) }
                        }.onSuccess { info = it; onToast(it.optString("msg").ifBlank { "报名成功" }) }
                            .onFailure { onToast(it.message ?: "报名失败"); load() }
                        joining = false
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                btnText,
                color = if ((canJoin && !joining) || canDownload || downloading) Color.White else Muted,
                fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}


internal data class AnnouncementItem(
    val id: Int,
    val title: String,
    val content: String,
    val createdAt: String,
    val isRead: Boolean = false,
    val displayMode: String = "detail",
    val feedbackTitle: String = "",
    val feedbackContent: String = ""
)

internal fun parseUserNotifications(json: JSONObject): List<AnnouncementItem> {
    val arr = json.optJSONArray("notifications")
    val items = mutableListOf<AnnouncementItem>()
    if (arr != null) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            items.add(
                AnnouncementItem(
                    id = obj.optInt("id"),
                    title = obj.optString("title").ifBlank { "通知" },
                    content = obj.optString("content"),
                    createdAt = obj.optString("created_at"),
                    isRead = obj.optBoolean("is_read"),
                    displayMode = obj.optString("display_mode", "detail"),
                    feedbackTitle = obj.optString("feedback_title"),
                    feedbackContent = obj.optString("feedback_content")
                )
            )
        }
    }
    return items
}

@Composable
internal fun NotifCenterEmpty(title: String, subtitle: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.Notifications, contentDescription = null, tint = Muted, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Surface(
                color = VinylOrange, shape = RoundedCornerShape(999.dp),
                modifier = Modifier.clickable { onAction() }
            ) {
                Text(
                    actionText, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                )
            }
        }
    }
}

@Composable
internal fun NotifCenterRow(item: AnnouncementItem, unread: Boolean, onClick: () -> Unit) {
    Surface(
        color = CardBg, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
            .border(1.dp, OutlineSoft.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            .clickable { onClick() }
    ) {
        Row(modifier = Modifier.padding(18.dp)) {
            Box(
                modifier = Modifier.padding(top = 7.dp).size(8.dp)
                    .clip(CircleShape)
                    .background(if (unread) Color(0xFFE5484D) else Color.Transparent)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title, color = Ink, fontSize = 16.sp,
                    fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                if (item.content.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        item.content, color = Muted, fontSize = 13.sp, lineHeight = 19.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatAnnouncementTime(item.createdAt),
                        color = Muted, fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (unread) "未读" else "已读",
                        color = if (unread) Color(0xFFE5484D) else Muted,
                        fontSize = 12.sp,
                        fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

internal fun parseAnnouncements(json: JSONObject): List<AnnouncementItem> {
    val arr = json.optJSONArray("announcements")
    val items = mutableListOf<AnnouncementItem>()
    if (arr != null) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            items.add(
                AnnouncementItem(
                    id = obj.optInt("id"),
                    title = obj.optString("title").ifBlank { "公告" },
                    content = obj.optString("content"),
                    createdAt = obj.optString("created_at")
                )
            )
        }
    }
    if (items.isEmpty()) {
        json.optJSONObject("latest")?.let { obj ->
            items.add(
                AnnouncementItem(
                    id = obj.optInt("id"),
                    title = obj.optString("title").ifBlank { "公告" },
                    content = obj.optString("content"),
                    createdAt = obj.optString("created_at")
                )
            )
        }
    }
    return items
}

internal fun loadReadAnnouncementIds(prefs: android.content.SharedPreferences): Set<Int> =
    runCatching {
        val arr = JSONArray(prefs.getString("zy_ann_read_ids", "") ?: "")
        buildSet { for (i in 0 until arr.length()) add(arr.optInt(i)) }
    }.getOrDefault(emptySet())

internal fun saveReadAnnouncementIds(prefs: android.content.SharedPreferences, ids: Set<Int>) {
    val arr = JSONArray()
    ids.forEach { arr.put(it) }
    prefs.edit().putString("zy_ann_read_ids", arr.toString()).apply()
}

internal fun formatAnnouncementTime(raw: String): String =
    raw.take(16).replace("T", " ")

@Composable
internal fun UnreadBadge(count: Int) {
    if (count <= 0) return
    Box(
        modifier = Modifier.size(9.dp).clip(CircleShape)
            .background(Color(0xFFE5484D))
    )
}

@Composable
internal fun DrawerMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = VinylOrange, modifier = Modifier.size(22.dp))
            if (badge > 0) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd)
                        .size(9.dp).clip(CircleShape)
                        .background(Color(0xFFE5484D))
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun SideDrawer(
    open: Boolean,
    zyName: String,
    zyAvatar: String,
    zyLoggedIn: Boolean,
    zyPro: Boolean,
    zyToken: String = "",
    unreadCount: Int,
    favoriteCount: Int = 0,
    playlistCount: Int = 0,
    onClose: () -> Unit,
    onNotifications: () -> Unit,
    onUserCenter: () -> Unit,
    onRank: () -> Unit = {},
    onPro: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var rankText by remember { mutableStateOf("") }
    var rankSub by remember { mutableStateOf("") }
    LaunchedEffect(open, zyToken, zyName) {
        if (!open) return@LaunchedEffect
        if (!zyLoggedIn || zyName.isBlank()) {
            rankText = "未登录"
            rankSub = "登录后查看你的听歌排行"
            return@LaunchedEffect
        }
        rankText = "加载中…"
        rankSub = "今日听歌时长榜"
        val json = runCatching {
            withContext(Dispatchers.IO) {
                zyApiJson("rank/list&period=day&metric=seconds&limit=50")
            }
        }.getOrNull()
        val arr = json?.optJSONArray("items")
        var found = -1
        var foundSeconds = 0L
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("name") == zyName) {
                    found = i
                    foundSeconds = o.optLong("seconds")
                    break
                }
            }
        }
        if (found >= 0) {
            rankText = "第 " + (found + 1) + " 名"
            val mins = foundSeconds / 60
            rankSub = "今日已听 " + if (mins >= 60) (mins / 60).toString() + "时" + (mins % 60) + "分" else mins.toString() + "分"
        } else if (arr != null) {
            rankText = "暂未上榜"
            rankSub = "今天听几首歌就能上榜"
        } else {
            rankText = "暂时拿不到"
            rankSub = "网络恢复后再打开看看"
        }
    }
    val stats = remember(open) {
        if (open) runCatching { PlayStats.summary(prefs) }.getOrNull() else null
    }
    fun fmtDuration(seconds: Long): String {
        val mins = seconds / 60
        return when {
            mins >= 60 -> (mins / 60).toString() + "时" + (mins % 60) + "分"
            mins > 0 -> mins.toString() + "分"
            else -> "0分"
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.38f))
                    .clickable { onClose() }
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = slideInHorizontally(animationSpec = spring(dampingRatio = GuaziSpringDamping, stiffness = GuaziSpringStiffness)) { -it } + fadeIn(tween(220)),
            exit = slideOutHorizontally(animationSpec = spring(dampingRatio = 0.9f, stiffness = 300f)) { -it } + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxHeight()
                    .width(300.dp)
                    .clip(RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp))
                    .background(Paper)
                    .clickable { }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .iosOverscroll().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Surface(
                    color = ChipBg, shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onUserCenter() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(18.dp)
                    ) {
                        if (zyLoggedIn && zyAvatar.isNotBlank()) {
                            CoverImage(zyAvatar, Modifier.size(56.dp).clip(CircleShape), noCache = true)
                        } else {
                            Box(
                                modifier = Modifier.size(56.dp).clip(CircleShape).background(VinylOrange),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (zyLoggedIn) zyName.ifBlank { "ZYMusic" } else "未登录",
                                color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                when {
                                    zyPro -> "Pro 已开通"
                                    zyLoggedIn -> "普通用户"
                                    else -> "登录后同步歌单与权益"
                                },
                                color = Muted, fontSize = 12.5.sp, maxLines = 1
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = ChipBg, shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, VinylOrange.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                        DrawerMenuRow(
                            icon = Icons.Filled.Notifications,
                            title = "通知中心",
                            subtitle = if (unreadCount > 0) "有未读通知" else "公告与定向通知",
                            badge = unreadCount,
                            onClick = onNotifications
                        )
                        DrawerMenuRow(
                            icon = Icons.Filled.Star,
                            title = "Pro 权益",
                            subtitle = if (zyPro) "Pro 已开通" else "开通后解锁全部权益",
                            onClick = onPro
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = ChipBg, shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, VinylOrange.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                        .clickable { onRank() }
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("当前排行", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            rankText.ifBlank { if (zyLoggedIn) "加载中…" else "未登录" },
                            color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            rankSub.ifBlank { "今日听歌时长榜" },
                            color = Muted, fontSize = 12.5.sp, maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = ChipBg, shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                        .border(1.dp, VinylOrange.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.BarChart, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("播放统计", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fmtDuration(stats?.todaySeconds ?: 0), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Spacer(Modifier.height(3.dp))
                                Text("今日听歌", color = Muted, fontSize = 12.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fmtDuration(stats?.totalSeconds ?: 0), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Spacer(Modifier.height(3.dp))
                                Text("累计听歌", color = Muted, fontSize = 12.sp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text((stats?.totalPlays ?: 0).toString(), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Spacer(Modifier.height(3.dp))
                                Text("累计播放", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("ZYMusic", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun DrawerInfoRow(label: String, value: String, last: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp)
    ) {
        Text(label, color = Muted, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Text(value, color = Ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    }
    if (!last) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(OutlineSoft.copy(alpha = 0.5f)))
    }
}


@Composable
internal fun FeedbackScreen(
    zyToken: String,
    onBack: () -> Unit,
    onGoLogin: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var uploadLog by remember { mutableStateOf(false) }
    var uploadDevice by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var mine by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    fun loadMine() {
        if (zyToken.isBlank()) return
        scope.launch {
            val json = runCatching { withContext(Dispatchers.IO) { zyApiJson("feedback", zyToken) } }.getOrNull()
            val arr = json?.optJSONArray("feedback")
            if (arr != null) mine = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        }
    }
    LaunchedEffect(zyToken) { loadMine() }
    Column(
        modifier = Modifier.fillMaxSize().background(Paper).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("问题反馈", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("处理后会通过通知回复你", color = Muted, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        if (zyToken.isBlank()) {
            Surface(color = ChipBg, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("请先登录 ZYMusic 账号", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("反馈要绑定你的账号，方便我们回复处理结果。", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = VinylOrange, shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { onGoLogin() }
                    ) {
                        Text("去登录", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            return@Column
        }
        OutlinedTextField(
            value = title, onValueChange = { title = it.take(120) },
            label = { Text("标题") }, placeholder = { Text("一句话说清问题") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = content, onValueChange = { content = it.take(5000) },
            label = { Text("反馈内容") }, placeholder = { Text("怎么复现、期望是什么，越具体越好") },
            minLines = 5, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(14.dp))
        Surface(color = CardBg, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("上传日志", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("帮助定位问题，最多上传最近日志", color = Muted, fontSize = 12.sp)
                    }
                    Switch(checked = uploadLog, onCheckedChange = { uploadLog = it })
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(OutlineSoft.copy(alpha = 0.5f)))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("上传设备信息", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("仅型号、安卓版本与应用版本", color = Muted, fontSize = 12.sp)
                    }
                    Switch(checked = uploadDevice, onCheckedChange = { uploadDevice = it })
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Surface(
            color = if (submitting) VinylOrange.copy(alpha = 0.5f) else VinylOrange,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().clickable(enabled = !submitting) {
                if (title.isBlank()) { onToast("请填写标题"); return@clickable }
                if (content.isBlank()) { onToast("请填写反馈内容"); return@clickable }
                submitting = true
                scope.launch {
                    val logText = if (uploadLog) {
                        runCatching {
                            listOf(AppLog.LOGIN, AppLog.PLAY, AppLog.CRASH, AppLog.SYSTEM)
                                .flatMap { cat -> AppLog.read(context, cat).map { cat + " " + it } }
                                .takeLast(600).joinToString("\n").takeLast(180000)
                        }.getOrDefault("")
                    } else ""
                    val pi = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
                    val device = if (uploadDevice) {
                        (Build.MANUFACTURER ?: "") + " " + (Build.MODEL ?: "") +
                            " · Android " + (Build.VERSION.RELEASE ?: "") +
                            " · ZYMusic " + (pi?.versionName ?: "")
                    } else ""
                    val json = runCatching {
                        withContext(Dispatchers.IO) {
                            zyApiJson("feedback", zyToken, JSONObject()
                                .put("title", title.trim())
                                .put("content", content.trim())
                                .put("log", logText)
                                .put("device", device))
                        }
                    }.getOrNull()
                    submitting = false
                    if (json != null && json.optBoolean("ok")) {
                        title = ""; content = ""
                        onToast("反馈已提交，处理后会通过通知回复你")
                        loadMine()
                    } else {
                        onToast(json?.optString("error")?.ifBlank { null } ?: "提交失败，请检查网络后重试")
                    }
                }
            }
        ) {
            Text(
                if (submitting) "提交中…" else "提交反馈",
                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp)
            )
        }
        if (mine.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Text("我的反馈", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            mine.forEach { f ->
                Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.optString("title"), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(
                                when (f.optString("status")) {
                                    "processing" -> "处理中"; "replied" -> "已回复"; "closed" -> "已关闭"; else -> "待处理"
                                },
                                color = VinylOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(f.optString("content"), color = Muted, fontSize = 13.sp, lineHeight = 19.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (f.optString("reply").isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(color = ChipBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("回复：" + f.optString("reply"), color = Ink, fontSize = 13.sp, lineHeight = 19.sp,
                                    modifier = Modifier.padding(12.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(f.optString("created_at"), color = Muted, fontSize = 11.5.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}


@Composable
internal fun NotifDetailBody(item: AnnouncementItem) {
    Column {
        if (item.feedbackContent.isNotBlank()) {
            Text("你的反馈", color = Muted, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (item.feedbackTitle.isNotBlank()) {
                        Text(item.feedbackTitle, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(item.feedbackContent, color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("我们的回复", color = Muted, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
        }
        Text(item.content.ifBlank { "（无内容）" }, color = Ink, fontSize = 15.5.sp, lineHeight = 25.sp)
    }
}

@Composable
internal fun NotificationCenterScreen(
    zyToken: String = "",
    onBack: () -> Unit,
    onUnreadChange: (Int) -> Unit,
    onGoLogin: () -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var announcements by remember { mutableStateOf<List<AnnouncementItem>>(emptyList()) }
    var readIds by remember { mutableStateOf(loadReadAnnouncementIds(prefs)) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<AnnouncementItem?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    var notifications by remember { mutableStateOf<List<AnnouncementItem>>(emptyList()) }
    var notifLoading by remember { mutableStateOf(false) }
    var notifError by remember { mutableStateOf<String?>(null) }
    val annUnread = announcements.count { it.id !in readIds }
    val notifUnread = notifications.count { !it.isRead }
    val unreadCount = annUnread + notifUnread

    fun load(isRefresh: Boolean) {
        if (loading && isRefresh) return
        if (refreshing) return
        if (isRefresh) refreshing = true else loading = true
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { zyApiJson("announcements&limit=50") } }
                .onSuccess { json ->
                    announcements = parseAnnouncements(json)
                    error = null
                }
                .onFailure {
                    val msg = it.message ?: "公告加载失败"
                    if (announcements.isEmpty()) error = msg else onToast("刷新失败：" + msg)
                }
            if (zyToken.isNotBlank()) {
                notifLoading = notifications.isEmpty()
                runCatching { withContext(Dispatchers.IO) { zyApiJson("notifications&limit=50", zyToken) } }
                    .onSuccess { json ->
                        notifications = parseUserNotifications(json)
                        notifError = null
                    }
                    .onFailure {
                        val msg = it.message ?: "通知加载失败"
                        if (notifications.isEmpty()) notifError = msg else onToast("刷新失败：" + msg)
                    }
                notifLoading = false
            }
            onUnreadChange(
                announcements.count { it.id !in readIds } + notifications.count { !it.isRead }
            )
            loading = false
            refreshing = false
        }
    }

    fun markRead(item: AnnouncementItem) {
        if (item.id in readIds) return
        val next = readIds + item.id
        readIds = next
        saveReadAnnouncementIds(prefs, next)
        onUnreadChange(announcements.count { it.id !in next } + notifications.count { !it.isRead })
    }

    fun markNotifRead(item: AnnouncementItem) {
        if (item.isRead) return
        notifications = notifications.map { if (it.id == item.id) it.copy(isRead = true) else it }
        onUnreadChange(annUnread + notifications.count { !it.isRead })
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    zyApiJson("notifications/read", zyToken, JSONObject().put("id", item.id))
                }
            }
        }
    }

    fun markAllRead() {
        if (tab == 0) {
            val next = readIds + announcements.map { it.id }
            readIds = next
            saveReadAnnouncementIds(prefs, next)
            onUnreadChange(notifications.count { !it.isRead })
        } else {
            notifications = notifications.map { it.copy(isRead = true) }
            onUnreadChange(annUnread)
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        zyApiJson("notifications/read", zyToken, JSONObject().put("all", true))
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) { load(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(Paper).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("通知中心", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    if (unreadCount > 0) unreadCount.toString() + " 条未读" else "公告与定向通知都在这里",
                    color = Muted, fontSize = 12.5.sp
                )
            }
            if ((tab == 0 && annUnread > 0) || (tab == 1 && notifUnread > 0)) {
                Text(
                    "全部已读", color = VinylOrange, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                        .clickable { markAllRead() }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
            IconButton(onClick = { load(true) }, enabled = !refreshing) {
                Icon(
                    Icons.Filled.Refresh, contentDescription = "刷新",
                    tint = if (refreshing) Muted.copy(alpha = 0.4f) else Muted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("公告" to annUnread, "通知" to notifUnread).forEachIndexed { index, (label, badge) ->
                    val selectedTab = tab == index
                    Surface(
                        color = if (selectedTab) CardBg else Color.Transparent,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).clickable { tab = index }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                label, color = if (selectedTab) Ink else Muted, fontSize = 14.sp,
                                fontWeight = if (selectedTab) FontWeight.Bold else FontWeight.Normal
                            )
                            if (badge > 0) {
                                Spacer(Modifier.width(6.dp))
                                UnreadBadge(badge)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (tab == 1) {
            when {
                zyToken.isBlank() -> NotifCenterEmpty(
                    "登录后查看你的通知",
                    "定向通知只发给指定账号，需要先登录 ZYMusic",
                    "去登录"
                ) { onGoLogin() }
                notifLoading && notifications.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = VinylOrange)
                        Spacer(Modifier.height(14.dp))
                        Text("正在加载通知…", color = Muted, fontSize = 13.sp)
                    }
                }
                notifError != null && notifications.isEmpty() -> NotifCenterEmpty(
                    "通知加载失败", notifError.orEmpty(), "重新加载"
                ) { load(true) }
                notifications.isEmpty() -> NotifCenterEmpty(
                    "暂无通知", "有发给你的通知时会出现在这里"
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 110.dp)
                    ) {
                        itemsIndexed(notifications, key = { index, item -> "n-" + index + "-" + item.id }) { _, item ->
                            NotifCenterRow(item, !item.isRead) {
                                markNotifRead(item)
                                selected = item
                            }
                        }
                    }
                }
            }
        } else when {
            loading && announcements.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = VinylOrange)
                    Spacer(Modifier.height(14.dp))
                    Text("正在加载通知…", color = Muted, fontSize = 13.sp)
                }
            }
            error != null && announcements.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = Muted, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(14.dp))
                    Text("通知加载失败", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(error.orEmpty(), color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        color = VinylOrange, shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { load(true) }
                    ) {
                        Text(
                            "重新加载", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp)
                        )
                    }
                }
            }
            announcements.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = Muted, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(14.dp))
                    Text("暂无公告", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("有新公告时会出现在这里", color = Muted, fontSize = 13.sp)
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 110.dp)
                ) {
                    itemsIndexed(announcements, key = { index, item -> index.toString() + "-" + item.id }) { _, item ->
                        val unread = item.id !in readIds
                        Surface(
                            color = CardBg, shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth()
                                .border(1.dp, OutlineSoft.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                                .clickable {
                                    markRead(item)
                                    selected = item
                                }
                        ) {
                            Row(modifier = Modifier.padding(18.dp)) {
                                Box(
                                    modifier = Modifier.padding(top = 7.dp).size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (unread) Color(0xFFE5484D) else Color.Transparent)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.title, color = Ink, fontSize = 16.sp,
                                        fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.content.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            item.content, color = Muted, fontSize = 13.sp, lineHeight = 19.sp,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            formatAnnouncementTime(item.createdAt),
                                            color = Muted, fontSize = 12.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            if (unread) "未读" else "已读",
                                            color = if (unread) Color(0xFFE5484D) else Muted,
                                            fontSize = 12.sp,
                                            fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal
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

    selected?.let { item ->
        when (item.displayMode) {
            "popup" -> ZyAlertDialog(
                icon = Icons.Filled.Notifications,
                title = item.title,
                confirmText = "知道了",
                onConfirm = { selected = null },
                onDismissRequest = { selected = null }
            ) {
                Column {
                    if (item.createdAt.isNotBlank()) {
                        Text(formatAnnouncementTime(item.createdAt), color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        NotifDetailBody(item)
                    }
                }
            }
            "drawer" -> Box(modifier = Modifier.fillMaxSize().zIndex(30f)) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.38f))
                        .clickable { selected = null }
                )
                Surface(
                    color = Paper, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .fillMaxHeight(0.72f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 14.dp)
                    ) {
                        Box(
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                .width(44.dp).height(5.dp).clip(RoundedCornerShape(999.dp))
                                .background(OutlineSoft)
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(item.title, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(formatAnnouncementTime(item.createdAt), color = Muted, fontSize = 12.5.sp)
                        Spacer(Modifier.height(18.dp))
                        NotifDetailBody(item)
                        Spacer(Modifier.height(28.dp))
                    }
                }
            }
            else -> Column(
                modifier = Modifier.fillMaxSize().zIndex(30f).background(Paper)
                    .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selected = null }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink)
                    }
                    Text(
                        if (item.feedbackTitle.isNotBlank()) "反馈回复" else "通知详情",
                        color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(14.dp))
                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        if (item.feedbackTitle.isNotBlank()) "问题反馈" else "通知",
                        color = VinylOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(item.title, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
                Spacer(Modifier.height(8.dp))
                Text(formatAnnouncementTime(item.createdAt), color = Muted, fontSize = 12.5.sp)
                Spacer(Modifier.height(22.dp))
                NotifDetailBody(item)
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}


@Composable
fun ProScreen(
    zyToken: String,
    zyPro: Boolean,
    onBack: () -> Unit,
    onUserUpdated: (JSONObject) -> Unit,
    onToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var busy by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var proInput by remember { mutableStateOf("") }
    var proInfo by remember { mutableStateOf<JSONObject?>(null) }
    var proGift by remember { mutableStateOf<JSONObject?>(null) }
    fun loadPro() {
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { zyApiJson("user/pro/status", zyToken) } }
                .onSuccess { proInfo = it.optJSONObject("pro"); it.optJSONObject("user")?.let { u -> onUserUpdated(u) } }
                .onFailure { onToast(it.message ?: "Pro 状态加载失败") }
            runCatching { withContext(Dispatchers.IO) { zyApiJson("pro_gift_status", zyToken) } }
                .onSuccess { proGift = it }
            loading = false
        }
    }
    fun createGift() {
        if (busy) return
        busy = true
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { zyApiJson("pro_gift_create", zyToken, JSONObject()) } }
                .onSuccess { json ->
                    val url = json.optString("url").takeIf { it.startsWith("http") }.orEmpty()
                    if (url.isBlank()) {
                        onToast(json.optString("msg").ifBlank { "赠送链接生成失败" })
                    } else {
                        proGift = JSONObject(proGift?.toString() ?: "{}")
                            .put("pending_url", url)
                        onToast(json.optString("msg").ifBlank { "赠送链接已生成" })
                        runCatching { withContext(Dispatchers.IO) { zyApiJson("pro_gift_status", zyToken) } }
                            .onSuccess { status ->
                                proGift = if (status.optString("pending_url").startsWith("http") ||
                                    status.opt("gifted_to") != null && status.opt("gifted_to") != JSONObject.NULL
                                ) status else JSONObject(status.toString()).put("pending_url", url)
                            }
                    }
                }
                .onFailure { onToast(it.message ?: "赠送链接生成失败") }
            busy = false
        }
    }
    fun proAction(action: String, body: JSONObject = JSONObject(), okMsg: String) {
        if (busy) return
        busy = true
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { zyApiJson(action, zyToken, body) } }
                .onSuccess { json ->
                    proInfo = json.optJSONObject("pro") ?: proInfo
                    json.optJSONObject("user")?.let { onUserUpdated(it) }
                    onToast(json.optString("msg").ifBlank { okMsg })
                    loadPro()
                }
                .onFailure { onToast(it.message ?: "操作失败") }
            busy = false
        }
    }
    LaunchedEffect(Unit) { loadPro() }
    val gold = Color(0xFFB98A2F)
    val deepGold = Color(0xFF7A5C14)
    val cream = if (IsDarkTheme) Color(0xFF2A2418) else Color(0xFFFBF6EA)
    val proUntil = proInfo?.optString("pro_until").orEmpty().takeIf { it != "null" }.orEmpty()
    val daysLeft = proInfo?.optInt("pro_days_left") ?: 0
    val trialUsed = proInfo?.optBoolean("trial_used") ?: false
    val permanent = proInfo?.optBoolean("pro_permanent") == true
    val giftPermanent = proGift?.optBoolean("is_permanent") == true || permanent
    val giftCanGift = proGift?.optBoolean("can_gift") == true
    val giftedToRaw = proGift?.opt("gifted_to")
    val giftedToName = when (giftedToRaw) {
        is JSONObject -> giftedToRaw.optString("name").ifBlank { giftedToRaw.optString("email") }
        is String -> giftedToRaw.takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        else -> ""
    }
    val giftedAt = proGift?.optString("gifted_at").orEmpty()
        .takeIf { it.isNotBlank() && it != "null" }.orEmpty()
    val hasGifted = giftedToName.isNotBlank() || giftedAt.isNotBlank() ||
        (giftedToRaw != null && giftedToRaw != JSONObject.NULL &&
            giftedToRaw.toString().isNotBlank() && giftedToRaw.toString() != "null" &&
            giftedToRaw.toString() != "0" && giftedToRaw.toString() != "false" &&
            giftedToRaw.toString() != "{}" && giftedToRaw.toString() != "[]")
    val giftPendingUrl = proGift?.optString("pending_url").orEmpty()
        .takeIf { it.startsWith("http") }.orEmpty()
    LazyColumn(modifier = Modifier.fillMaxSize().iosOverscroll().background(Paper).padding(horizontal = 20.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pro 权益", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("到期、激活、试用与赠送好友", color = Muted, fontSize = 12.5.sp)
                }
                IconButton(onClick = { loading = true; loadPro() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "刷新", tint = Muted, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2B2110), Color(0xFF6E5318), Color(0xFFC9A24B))))
                    .padding(24.dp)
            ) {
                Box(modifier = Modifier.align(Alignment.TopEnd).size(92.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFF3E3B8), modifier = Modifier.size(42.dp))
                }
                Column {
                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                        Text(if (zyPro) "PRO 已开通" else "PRO 未开通", color = Color(0xFFF7EBC8), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        when {
                            loading -> "正在确认权益…"
                            permanent -> "永久有效"
                            zyPro && daysLeft > 0 -> "还剩 " + daysLeft + " 天"
                            zyPro -> "权益生效中"
                            else -> "解锁全部 Pro 特权"
                        },
                        color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when {
                            permanent -> "你的 Pro 没有到期时间"
                            zyPro && proUntil.isNotBlank() -> "到期时间 " + proUntil.take(10)
                            zyPro -> "感谢你支持 ZYMusic"
                            trialUsed -> "输入激活码即可开通"
                            else -> "可先免费试用 7 天，再决定要不要开通"
                        },
                        color = Color.White.copy(alpha = 0.82f), fontSize = 13.5.sp
                    )
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("功能特权", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Surface(color = cream, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, gold.copy(alpha = 0.28f), RoundedCornerShape(24.dp))) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    listOf(
                        "黑胶与 iPod 播放主题" to "两套 Pro 专属播放界面",
                        "歌单 3D Coverflow" to "立体滑动浏览你的歌单",
                        "抖音链接导入完整音频" to "导入视频的完整声音",
                        "尝鲜测试抢先体验" to "新版本先于正式版推送",
                        "排行榜优雅橙金标识" to "听歌榜上的专属身份",
                        "赠送好友 30 天 Pro" to "永久 Pro 专属赠送权益"
                    ).forEach { (title, subtitle) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = if (IsDarkTheme) 0.08f else 0.72f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = gold, modifier = Modifier.size(19.dp))
                            }
                            Spacer(Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(subtitle, color = Muted, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("激活 Pro", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(if (zyPro) "输入新的激活码可以续期，时长会累加。" else "输入激活码立即开通，试用不影响之后激活。", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(14.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSoft.copy(alpha = 0.6f), RoundedCornerShape(24.dp))) {
                Column(modifier = Modifier.padding(20.dp)) {
                    OutlinedTextField(
                        value = proInput, onValueChange = { proInput = it.trim().uppercase() },
                        singleLine = true, label = { Text("激活码") }, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = if (!busy && proInput.isNotBlank()) deepGold else ChipBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !busy && proInput.isNotBlank()) {
                            proAction("user/pro/activate", JSONObject().put("code", proInput.trim()), "Pro 已激活")
                            proInput = ""
                        }
                    ) {
                        Text(
                            if (busy) "处理中…" else if (zyPro) "续期激活" else "激活 Pro",
                            color = if (!busy && proInput.isNotBlank()) Color.White else Muted,
                            fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(vertical = 15.dp)
                        )
                    }
                    if (!trialUsed) {
                        Spacer(Modifier.height(12.dp))
                        Surface(color = cream, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().border(1.dp, gold.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).clickable(enabled = !busy) {
                            proAction("user/pro/trial", JSONObject(), "已领取 7 天试用")
                        }) {
                            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 15.dp)) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = gold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("免费试用 7 天", color = deepGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (!zyPro) {
                        Spacer(Modifier.height(12.dp))
                        Text("免费试用已领取过，输入激活码即可继续使用 Pro。", color = Muted, fontSize = 12.5.sp)
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("赠送好友30天Pro", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    hasGifted -> "你已把 30 天 Pro 赠送给 " + giftedToName.ifBlank { "好友" } + "，好友领取后立即生效。"
                    !giftPermanent -> "仅永久Pro可赠送。开通永久 Pro 后，可把 30 天 Pro 赠送给一位好友。"
                    giftPendingUrl.isNotBlank() -> "赠送链接已生成，发给好友点开领取 30 天 Pro。链接只能使用一次，不要发给陌生人。"
                    else -> "生成一次性链接发给好友，好友点开即可领取 30 天 Pro。每位永久 Pro 只能赠送一次。"
                },
                color = Muted, fontSize = 13.sp, lineHeight = 20.sp
            )
            Spacer(Modifier.height(14.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().border(1.dp, OutlineSoft.copy(alpha = 0.6f), RoundedCornerShape(24.dp))) {
                Column(modifier = Modifier.padding(20.dp)) {
                    when {
                        loading && proGift == null -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = gold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Text("正在确认赠送资格…", color = Muted, fontSize = 13.5.sp)
                            }
                        }
                        hasGifted -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(cream), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = gold, modifier = Modifier.size(24.dp))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(giftedToName.ifBlank { "好友" }, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (giftedAt.isNotBlank()) "已赠送 30 天 Pro · " + giftedAt.take(16).replace("T", " ") else "已赠送 30 天 Pro",
                                        color = Muted, fontSize = 12.5.sp
                                    )
                                }
                                Surface(color = cream, shape = RoundedCornerShape(999.dp)) {
                                    Text("已赠送", color = deepGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                        !giftPermanent -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    if (zyPro) "仅永久Pro可赠送，你当前的 Pro 不是永久版，暂时不能赠送。"
                                    else "仅永久Pro可赠送，开通永久 Pro 后这里可以生成赠送链接。",
                                    color = Muted, fontSize = 13.5.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        giftPendingUrl.isNotBlank() -> {
                            Text("赠送链接", color = Muted, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Surface(color = ChipBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(giftPendingUrl, color = Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp))
                            }
                            Spacer(Modifier.height(14.dp))
                            Surface(color = deepGold, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable {
                                clipboard.setText(AnnotatedString(giftPendingUrl))
                                onToast("赠送链接已复制")
                            }) {
                                Text("复制赠送链接", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(vertical = 15.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("好友点开链接即可领取 30 天 Pro，链接只能使用一次。", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                        }
                        giftCanGift -> {
                            Surface(color = deepGold, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) {
                                createGift()
                            }) {
                                Text(if (busy) "生成中…" else "生成赠送链接", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(vertical = 15.dp))
                            }
                        }
                        else -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = gold, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(12.dp))
                                Text("当前没有可用的赠送机会，点右上角刷新可重新确认。", color = Muted, fontSize = 13.5.sp, lineHeight = 20.sp, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("ZYMusic Pro · 优雅地听下去", color = Muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}


@Composable
fun UserCenterScreen(
    zyName: String, zyAvatar: String, zyEmail: String, zyCreated: String, zyToken: String, zyPro: Boolean = false,
    platformPlaylists: List<NeteasePlaylist> = emptyList(),
    onPlaylistsSynced: () -> Unit = {},
    onSyncApplied: () -> Unit = {},
    onBack: () -> Unit, onAvatarPicked: (Uri) -> Unit,
    onUserUpdated: (JSONObject) -> Unit, onToast: (String) -> Unit, onOpenBeta: () -> Unit = {}, onOpenPro: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val centerContext = androidx.compose.ui.platform.LocalContext.current
    val centerPrefs = remember { centerContext.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var entered by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val slideX by animateFloatAsState(if (entered && !leaving) 0f else 1f, tween(280, easing = FastOutSlowInEasing), label = "user-center-slide")
    fun goBack() {
        if (leaving) return
        leaving = true
        scope.launch { kotlinx.coroutines.delay(280); onBack() }
    }
    var dialog by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf(zyName) }
    var emailInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }
    var passInput by remember { mutableStateOf("") }
    var syncMode by remember { mutableStateOf("") }
    var syncProgress by remember { mutableStateOf(0f) }
    var syncItems by remember { mutableStateOf<List<String>>(emptyList()) }
    var syncDone by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    LaunchedEffect(countdown) {
        if (countdown > 0) { kotlinx.coroutines.delay(1000); countdown-- }
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onAvatarPicked(uri)
    }
    fun sendCode(action: String, body: JSONObject) {
        if (busy || countdown > 0) return
        busy = true
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { zyApiJson(action, zyToken, body) } }
                .onSuccess { countdown = 60; onToast("验证码已发送到邮箱") }
                .onFailure { onToast(it.message ?: "发送失败") }
            busy = false
        }
    }
    fun submit(action: String, body: JSONObject, okMsg: String) {
        if (busy) return
        busy = true
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { zyApiJson(action, zyToken, body) } }
                .onSuccess { json ->
                    json.optJSONObject("user")?.let { onUserUpdated(it) }
                    dialog = ""; codeInput = ""; passInput = ""
                    onToast(okMsg)
                }
                .onFailure { onToast(it.message ?: "操作失败") }
            busy = false
        }
    }

    fun stripLocalTracks(raw: String): String {
        if (raw.isBlank()) return raw
        return runCatching {
            val arr = JSONArray(raw)
            val out = JSONArray()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (item.optString("localUri").isNotBlank() || item.optString("source") == "local") continue
                out.put(item)
            }
            out.toString()
        }.getOrDefault(raw)
    }
    fun collectPlaylists(): JSONObject {
        val obj = JSONObject()
        obj.put("favorite_tracks", stripLocalTracks(centerPrefs.getString("favorite_tracks", "") ?: ""))
        listOf("collected_playlists", "custom_playlist_names", "pinned_playlists", "hidden_playlists", "playlist_name_overrides", "playlist_cover_overrides", "playlist_track_remarks").forEach { k ->
            obj.put(k, centerPrefs.getString(k, "") ?: "")
        }
        val names = loadCustomPlaylistNames(centerPrefs)
        val tracks = JSONObject()
        names.forEach { n -> tracks.put(n, stripLocalTracks(centerPrefs.getString(customPlaylistKey(n), "") ?: "")) }
        obj.put("custom_tracks", tracks)
        val platform = JSONArray()
        platformPlaylists.forEach { playlist ->
            platform.put(
                JSONObject()
                    .put("id", playlist.id).put("name", playlist.name).put("coverUrl", playlist.coverUrl)
                    .put("trackCount", playlist.trackCount).put("playCount", playlist.playCount)
                    .put("source", playlist.source).put("liked", playlist.liked).put("extraId", playlist.extraId)
            )
        }
        obj.put("platform_playlists", platform.toString())
        return obj
    }
    fun applyPlaylists(obj: JSONObject) {
        fun parseArray(raw: String): JSONArray =
            runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        fun trackKey(o: JSONObject): String = listOf(
            o.optString("source"), o.optLong("neteaseId").toString(), o.optString("qqMid"),
            o.optString("extraId"), o.optString("localUri"), o.optString("title"), o.optString("artist")
        ).joinToString("|")
        fun mergeTracks(localRaw: String, cloudRaw: String): String {
            val out = JSONArray()
            val seen = mutableSetOf<String>()
            listOf(parseArray(localRaw), parseArray(cloudRaw)).forEach { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    if (seen.add(trackKey(item))) out.put(item)
                }
            }
            return out.toString()
        }
        fun mergePlaylists(localRaw: String, cloudRaw: String): String {
            val out = JSONArray()
            val seen = mutableSetOf<String>()
            listOf(parseArray(localRaw), parseArray(cloudRaw)).forEach { arr ->
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val key = item.optString("source") + "|" + item.optLong("id") + "|" + item.optString("extraId")
                    if (seen.add(key)) out.put(item)
                }
            }
            return out.toString()
        }
        fun mergeNames(localRaw: String, cloudRaw: String): String {
            val out = JSONArray()
            val seen = mutableSetOf<String>()
            listOf(parseArray(localRaw), parseArray(cloudRaw)).forEach { arr ->
                for (i in 0 until arr.length()) {
                    val name = arr.optString(i)
                    if (name.isNotBlank() && seen.add(name)) out.put(name)
                }
            }
            return out.toString()
        }
        fun mergeMap(localRaw: String, cloudRaw: String): String {
            val out = runCatching { JSONObject(localRaw) }.getOrDefault(JSONObject())
            val cloud = runCatching { JSONObject(cloudRaw) }.getOrNull()
            if (cloud != null) {
                val it = cloud.keys()
                while (it.hasNext()) { val k = it.next(); out.put(k, cloud.optString(k)) }
            }
            return out.toString()
        }
        val e = centerPrefs.edit()
        if (obj.has("favorite_tracks")) {
            e.putString("favorite_tracks", mergeTracks(
                centerPrefs.getString("favorite_tracks", "") ?: "", obj.optString("favorite_tracks")
            ))
        }
        if (obj.has("collected_playlists")) {
            e.putString("collected_playlists", mergePlaylists(
                centerPrefs.getString("collected_playlists", "") ?: "", obj.optString("collected_playlists")
            ))
        }
        if (obj.has("platform_playlists")) {
            e.putString("synced_platform_playlists", mergePlaylists(
                centerPrefs.getString("synced_platform_playlists", "") ?: "", obj.optString("platform_playlists")
            ))
        }
        val localNames = loadCustomPlaylistNames(centerPrefs)
        val cloudNames = runCatching {
            val arr = JSONArray(obj.optString("custom_playlist_names"))
            MutableList(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
        val tracks = obj.optJSONObject("custom_tracks")
        val trackNames = mutableListOf<String>()
        if (tracks != null) { val kit = tracks.keys(); while (kit.hasNext()) trackNames.add(kit.next()) }
        val mergedNames = (localNames + cloudNames + trackNames).distinct()
        if (obj.has("custom_playlist_names") || tracks != null) {
            val arr = JSONArray()
            mergedNames.forEach { arr.put(it) }
            e.putString("custom_playlist_names", arr.toString())
        }
        if (tracks != null) {
            val it = tracks.keys()
            while (it.hasNext()) {
                val n = it.next()
                e.putString(customPlaylistKey(n), mergeTracks(
                    centerPrefs.getString(customPlaylistKey(n), "") ?: "", tracks.optString(n)
                ))
            }
        }
        listOf("pinned_playlists", "hidden_playlists").forEach { k ->
            if (obj.has(k)) e.putString(k, mergeNames(centerPrefs.getString(k, "") ?: "", obj.optString(k)))
        }
        listOf("playlist_name_overrides", "playlist_cover_overrides", "playlist_track_remarks").forEach { k ->
            if (obj.has(k)) e.putString(k, mergeMap(centerPrefs.getString(k, "") ?: "", obj.optString(k)))
        }
        e.apply()
        UiState.playlistVersion++
        onPlaylistsSynced()
    }
    fun collectSettings(): JSONObject {
        val obj = JSONObject()
        centerPrefs.all.forEach { (k, v) ->
            if (k.startsWith("zy_") || k.contains("cookie") || k.contains("token") || k.contains("password") || k.contains("local") || k in listOf("downloaded_items", "recent_tracks", "favorite_tracks", "collected_playlists", "custom_playlist_names", "synced_platform_playlists", "pinned_playlists", "hidden_playlists", "playlist_name_overrides", "playlist_cover_overrides", "playlist_track_remarks", "track_cover_overrides") || k.startsWith("custom_playlist_")) return@forEach
            when (v) {
                is String -> obj.put(k, JSONObject().put("t", "s").put("v", v))
                is Boolean -> obj.put(k, JSONObject().put("t", "b").put("v", v))
                is Int -> obj.put(k, JSONObject().put("t", "i").put("v", v))
                is Long -> obj.put(k, JSONObject().put("t", "l").put("v", v))
                is Float -> obj.put(k, JSONObject().put("t", "f").put("v", v.toDouble()))
            }
        }
        return obj
    }
    fun applySettings(obj: JSONObject) {
        val e = centerPrefs.edit()
        val it = obj.keys()
        while (it.hasNext()) {
            val k = it.next()
            if (k.startsWith("zy_") || k.contains("cookie") || k.contains("token") || k.contains("local") || k in listOf("downloaded_items", "recent_tracks", "favorite_tracks", "collected_playlists", "custom_playlist_names", "synced_platform_playlists", "playlist_track_remarks", "track_cover_overrides")) continue
            val o = obj.optJSONObject(k) ?: continue
            when (o.optString("t")) {
                "s" -> e.putString(k, o.optString("v"))
                "b" -> e.putBoolean(k, o.optBoolean("v"))
                "i" -> e.putInt(k, o.optInt("v"))
                "l" -> e.putLong(k, o.optLong("v"))
                "f" -> e.putFloat(k, o.optDouble("v").toFloat())
            }
        }
        e.apply()
    }
    fun collectAccounts(): JSONObject {
        val obj = JSONObject()
        listOf("netease_cookie", "qq_cookie", "qq_nickname", "kugou_cookie", "kugou_concept_cookie", "kuwo_cookie", "bodian_session", "huawei_session", "huawei_sns",
            "soda_cookie", "bilibili_cookie", "bilibili_nickname", "ms_token").forEach { k ->
            centerPrefs.getString(k, "")?.takeIf { it.isNotBlank() }?.let { obj.put(k, it) }
        }
        val spotify = JSONObject()
        centerContext.getSharedPreferences("spotify_auth", Context.MODE_PRIVATE).all.forEach { (k, v) ->
            if (k in listOf("verifier", "state", "started")) return@forEach
            if (v is String && v.isNotBlank()) spotify.put(k, v)
            if (v is Long) spotify.put(k, v)
            if (v is Boolean) spotify.put(k, v)
        }
        obj.put("spotify", spotify)
        val web = JSONObject()
        listOf("https://music.apple.com", "https://music.youtube.com", "https://www.youtube.com",
            "https://accounts.google.com").forEach { url ->
            android.webkit.CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }
                ?.let { web.put(url, it) }
        }
        obj.put("web_cookies", web)
        centerContext.getSharedPreferences("apple_music", Context.MODE_PRIVATE)
            .getString("storefront", "")?.takeIf { it.isNotBlank() }?.let { obj.put("apple_storefront", it) }
        obj.put("youtube_confirmed",
            centerContext.getSharedPreferences("youtube_auth", Context.MODE_PRIVATE).getBoolean("confirmed", false))
        return obj
    }
    fun applyAccounts(obj: JSONObject) {
        val e = centerPrefs.edit()
        listOf("netease_cookie", "qq_cookie", "qq_nickname", "kugou_cookie", "kugou_concept_cookie", "kuwo_cookie", "bodian_session", "huawei_session", "huawei_sns",
            "soda_cookie", "bilibili_cookie", "bilibili_nickname", "ms_token").forEach { k ->
            if (obj.has(k)) e.putString(k, obj.optString(k))
        }
        e.apply()
        obj.optJSONObject("spotify")?.let { sp ->
            val localId = Spotify.clientId(centerContext)
            val cloudId = Spotify.sanitizeClientId(sp.optString("client_id"))
            val keepLocal = Spotify.validClientId(localId) && cloudId != localId
            val se = centerContext.getSharedPreferences("spotify_auth", Context.MODE_PRIVATE).edit()
            val it = sp.keys()
            while (it.hasNext()) {
                val k = it.next()
                if (k in listOf("verifier", "state", "started")) continue
                if (keepLocal && k in listOf("client_id", "access", "refresh", "expires", "name", "premium")) continue
                when (val v = sp.opt(k)) {
                    is String -> se.putString(k, if (k == "client_id") cloudId else v)
                    is Number -> se.putLong(k, v.toLong())
                    is Boolean -> se.putBoolean(k, v)
                }
            }
            se.apply()
        }
        obj.optJSONObject("web_cookies")?.let { web ->
            val cm = android.webkit.CookieManager.getInstance()
            cm.setAcceptCookie(true)
            val it = web.keys()
            while (it.hasNext()) {
                val url = it.next()
                web.optString(url).split(';').forEach { pair ->
                    val clean = pair.trim()
                    if (clean.contains("=")) cm.setCookie(url, clean + "; Path=/")
                }
            }
            cm.flush()
        }
        if (obj.has("apple_storefront")) {
            centerContext.getSharedPreferences("apple_music", Context.MODE_PRIVATE)
                .edit().putString("storefront", obj.optString("apple_storefront")).apply()
        }
        if (obj.has("youtube_confirmed")) {
            centerContext.getSharedPreferences("youtube_auth", Context.MODE_PRIVATE)
                .edit().putBoolean("confirmed", obj.optBoolean("youtube_confirmed")).apply()
        }
    }
    fun collectPluginScripts(): JSONArray {
        val arr = JSONArray()
        LxPluginStore.list(centerContext).forEach { pl ->
            val script = LxPluginStore.script(centerContext, pl.id)
            if (script.isNotBlank()) {
                arr.put(JSONObject().put("name", pl.name).put("version", pl.version)
                    .put("author", pl.author).put("enabled", pl.enabled).put("script", script))
            }
        }
        return arr
    }
    fun applyPluginScripts(arr: JSONArray) {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val script = o.optString("script")
            if (script.isBlank()) continue
            runCatching {
                val info = LxPluginStore.import(centerContext, script)
                LxPluginStore.setEnabled(centerContext, info.id, o.optBoolean("enabled", true))
            }
        }
    }
    fun runSync(upload: Boolean) {
        if (busy) return
        busy = true; syncDone = false; syncProgress = 0f; syncItems = emptyList()
        dialog = "sync"
        scope.launch {
            val labels = listOf("歌单数据", "软件设置", "听歌时长", "插件本体", "平台登录")
            val done = mutableListOf<String>()
            runCatching {
                var fullSettings: JSONObject? = null
                if (upload) {
                    val playlists = withContext(Dispatchers.IO) { collectPlaylists() }
                    val plugins = withContext(Dispatchers.IO) { collectPluginScripts() }
                    val accounts = collectAccounts()
                    val hasPlaylists = listOf("favorite_tracks", "collected_playlists", "custom_playlist_names")
                        .any { playlists.optString(it).let { v -> v.isNotBlank() && v != "[]" } } ||
                        (playlists.optJSONObject("custom_tracks")?.length() ?: 0) > 0 ||
                        (playlists.optString("platform_playlists").let { it.isNotBlank() && it != "[]" })
                    val hasAccounts = listOf("netease_cookie", "qq_cookie", "kugou_cookie", "kugou_concept_cookie", "kuwo_cookie", "bodian_session", "huawei_session", "huawei_sns",
                        "soda_cookie", "bilibili_cookie").any { accounts.optString(it).isNotBlank() } ||
                        (accounts.optJSONObject("spotify")?.length() ?: 0) > 0 ||
                        (accounts.optJSONObject("web_cookies")?.length() ?: 0) > 0
                    if (!hasPlaylists && plugins.length() == 0 && !hasAccounts) {
                        throw IllegalStateException("本机暂无可同步数据，已取消上传，避免覆盖云端")
                    }
                    fullSettings = collectSettings().put("_plugins_full", plugins).put("_accounts", accounts)
                    withContext(Dispatchers.IO) {
                        zyApiJson("backup/playlists", zyToken, JSONObject().put("data", playlists))
                    }
                    done.add(labels[0]); syncItems = done.toList(); syncProgress = 1f / labels.size
                    withContext(Dispatchers.IO) {
                        zyApiJson("backup/settings", zyToken, JSONObject().put("data", fullSettings))
                    }
                    done.add(labels[1]); syncItems = done.toList(); syncProgress = 2f / labels.size
                    withContext(Dispatchers.IO) {
                        zyApiJson("backup/listening", zyToken, JSONObject().put("data", PlayStats.exportJson(centerPrefs)))
                    }
                    done.add(labels[2]); syncItems = done.toList(); syncProgress = 3f / labels.size
                    done.add(labels[3]); syncItems = done.toList(); syncProgress = 4f / labels.size
                    done.add(labels[4]); syncItems = done.toList(); syncProgress = 1f
                } else {
                    labels.forEachIndexed { idx, label ->
                        withContext(Dispatchers.IO) {
                            when (idx) {
                                0 -> zyApiJson("backup/playlists", zyToken).optJSONObject("data")?.let { applyPlaylists(it) }
                                1 -> zyApiJson("backup/settings", zyToken).optJSONObject("data")?.let { applySettings(it) }
                                2 -> zyApiJson("backup/listening", zyToken).optJSONObject("data")?.let { PlayStats.importMerge(centerPrefs, it) }
                                3 -> zyApiJson("backup/settings", zyToken).optJSONObject("data")
                                    ?.optJSONArray("_plugins_full")?.let { applyPluginScripts(it) }
                                else -> zyApiJson("backup/settings", zyToken).optJSONObject("data")
                                    ?.optJSONObject("_accounts")?.let { applyAccounts(it) }
                            }
                        }
                        done.add(label)
                        syncItems = done.toList()
                        syncProgress = (idx + 1).toFloat() / labels.size
                    }
                    onSyncApplied()
                }
            }.onSuccess { syncDone = true; onToast(if (upload) "已上传至云端" else "已获取到本地") }
             .onFailure { syncDone = true; onToast(it.message ?: "同步失败") }
            busy = false
        }
    }
    val maskedEmail = remember(zyEmail) {
        val at = zyEmail.indexOf('@')
        if (at <= 1) zyEmail else zyEmail.take(2) + "***" + zyEmail.substring(at)
    }
    val joinedDate = zyCreated.take(10).replace('-', '.')
    val accompanyDays = remember(zyCreated) {
        runCatching {
            val d = java.time.LocalDate.parse(zyCreated.take(10))
            (java.time.temporal.ChronoUnit.DAYS.between(d, java.time.LocalDate.now()) + 1).coerceAtLeast(1)
        }.getOrDefault(1L)
    }
    if (dialog == "name") {
        ZyAlertDialog(
            icon = Icons.Outlined.Edit, title = "修改昵称", confirmText = "保存", dismissText = "取消",
            confirmEnabled = !busy && nameInput.isNotBlank(),
            onDismissRequest = { dialog = "" },
            onConfirm = { submit("user/profile", JSONObject().put("name", nameInput.trim()), "昵称已同步") }
        ) {
            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it.take(30) }, singleLine = true, label = { Text("昵称") }, modifier = Modifier.fillMaxWidth())
        }
    }
    if (dialog == "email") {
        ZyAlertDialog(
            icon = Icons.Filled.Email, title = "换绑邮箱", confirmText = "确认换绑", dismissText = "取消",
            confirmEnabled = !busy && emailInput.isNotBlank() && codeInput.length >= 6,
            onDismissRequest = { dialog = "" },
            onConfirm = { submit("user/email", JSONObject().put("email", emailInput.trim()).put("code", codeInput.trim()), "邮箱已换绑") }
        ) {
            Column {
                OutlinedTextField(value = emailInput, onValueChange = { emailInput = it }, singleLine = true, label = { Text("新邮箱") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = codeInput, onValueChange = { codeInput = it.filter { c -> c.isDigit() }.take(6) }, singleLine = true, label = { Text("验证码") }, modifier = Modifier.fillMaxWidth(), trailingIcon = {
                    TextButton(onClick = { sendCode("user/email/code", JSONObject().put("email", emailInput.trim())) }, enabled = !busy && countdown == 0 && emailInput.isNotBlank()) {
                        Text(if (countdown > 0) countdown.toString() + " 秒后重发" else "发送验证码", color = VinylOrange, fontSize = 13.sp)
                    }
                })
            }
        }
    }
    if (dialog == "password") {
        ZyAlertDialog(
            icon = Icons.Filled.Lock, title = "修改登录密码", confirmText = "保存", dismissText = "取消",
            confirmEnabled = !busy && codeInput.length >= 6 && passInput.length >= 6,
            onDismissRequest = { dialog = "" },
            onConfirm = { submit("user/password", JSONObject().put("code", codeInput.trim()).put("password", passInput), "密码已修改") }
        ) {
            Column {
                Text("验证码将发送到 " + maskedEmail, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = codeInput, onValueChange = { codeInput = it.filter { c -> c.isDigit() }.take(6) }, singleLine = true, label = { Text("验证码") }, modifier = Modifier.fillMaxWidth(), trailingIcon = {
                    TextButton(onClick = { sendCode("user/password/code", JSONObject()) }, enabled = !busy && countdown == 0) {
                        Text(if (countdown > 0) countdown.toString() + " 秒后重发" else "发送验证码", color = VinylOrange, fontSize = 13.sp)
                    }
                })
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = passInput, onValueChange = { passInput = it }, singleLine = true, label = { Text("新密码（至少 6 位）") }, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (dialog == "syncChoice") {
        ZyAlertDialog(
            icon = Icons.Outlined.Extension, title = "数据同步", confirmText = "上传至云端", dismissText = "取消",
            confirmEnabled = !busy,
            onDismissRequest = { dialog = "" },
            onConfirm = { syncMode = "upload"; runSync(true) }
        ) {
            Column {
                Text("歌单同步自建、收藏、喜欢的歌曲和平台歌单，不含本地音乐。另同步设置、听歌时长和插件列表。", color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(14.dp))
                Surface(color = ChipBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().clickable { syncMode = "download"; runSync(false) }) {
                    Text("获取到本地", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
                }
            }
        }
    }
    if (dialog == "sync") {
        ZyAlertDialog(
            icon = Icons.Outlined.Extension, title = if (syncMode == "upload") "上传至云端" else "获取到本地",
            confirmText = if (syncDone) "确定" else "同步中", dismissText = "取消",
            confirmEnabled = syncDone,
            onDismissRequest = { if (syncDone) dialog = "" },
            onConfirm = { dialog = "" }
        ) {
            Column {
                LinearProgressIndicator(progress = { syncProgress }, modifier = Modifier.fillMaxWidth(), color = VinylOrange)
                Spacer(Modifier.height(12.dp))
                if (syncItems.isEmpty()) Text("正在准备…", color = Muted, fontSize = 14.sp)
                syncItems.forEach { item ->
                    Text((if (syncMode == "upload") "已上传：" else "已获取：") + item, color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize().iosOverscroll().graphicsLayer { translationX = size.width * slideX; alpha = 1f - slideX * 0.25f }.background(Paper).padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
        item {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { goBack() }) { Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = Ink) }
                Text("个人中心", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(CardBg, ChipBg, lerp(SoftBlue, VinylOrange, 0.12f))))
                    .border(1.dp, OutlineSoft.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.clickable { avatarPicker.launch("image/*") }) {
                            if (zyAvatar.isNotBlank()) {
                                CoverImage(zyAvatar, Modifier.size(72.dp).clip(CircleShape))
                            } else {
                                Box(Modifier.size(72.dp).clip(CircleShape).background(VinylOrange), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(zyName.ifBlank { "ZYMusic" }, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier.width(76.dp).height(24.dp).clip(RoundedCornerShape(7.dp))
                                        .background(if (zyPro) Brush.linearGradient(listOf(Color(0xFFF3E3B8), Color(0xFFE4C87E))) else Brush.linearGradient(listOf(CardBg.copy(alpha = 0.8f), CardBg.copy(alpha = 0.8f))))
                                        .border(1.dp, if (zyPro) Color(0xFFD9BE7A) else OutlineSoft.copy(alpha = 0.7f), RoundedCornerShape(7.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (zyPro) "Pro用户" else "注册用户", color = if (zyPro) Color(0xFF7A5C14) else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text("@" + zyEmail.substringBefore('@').ifBlank { "ZYMusic" }, color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("资料与安全", color = Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    listOf(
                        Triple(Icons.Outlined.Edit, "昵称" to zyName.ifBlank { "ZYMusic" }, { nameInput = zyName; dialog = "name" }),
                        Triple(Icons.Filled.Email, "注册邮箱" to maskedEmail, { emailInput = ""; codeInput = ""; dialog = "email" }),
                        Triple(Icons.Filled.Lock, "登录密码" to "验证注册邮箱后修改", { codeInput = ""; passInput = ""; dialog = "password" })
                    ).forEachIndexed { index, (icon, texts, action) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { action() }.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(ChipBg), contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(texts.first, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(Modifier.height(2.dp))
                                Text(texts.second, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                        }
                        if (index < 2) Box(Modifier.padding(start = 66.dp).fillMaxWidth().height(1.dp).background(Ink.copy(alpha = 0.06f)))
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("操作", color = Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    listOf(
                        Triple(Icons.Outlined.Extension, "数据同步" to "上传至云端 / 获取到本地", { dialog = "syncChoice" }),
                        Triple(Icons.Filled.Star, "Pro权益" to if (zyPro) "Pro用户已激活" else "输入激活码激活", { onOpenPro() }),
                        Triple(Icons.Filled.Radar, "尝鲜测试" to if (zyPro) "Pro 专属 · 抢先体验新版本" else "Pro 专属权益", { onOpenBeta() })
                    ).forEachIndexed { index, (icon, texts, action) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { action() }.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(ChipBg), contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(texts.first, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(Modifier.height(2.dp))
                                Text(texts.second, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                        }
                        if (index < 2) Box(Modifier.padding(start = 66.dp).fillMaxWidth().height(1.dp).background(Ink.copy(alpha = 0.06f)))
                    }
                }
            }
        }
    }
}
