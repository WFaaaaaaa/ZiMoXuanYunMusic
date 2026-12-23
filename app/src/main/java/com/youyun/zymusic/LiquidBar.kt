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
import androidx.compose.ui.graphics.asAndroidBitmap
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
fun FloatingBottomNav(
    tab: Int,
    coverUrl: String,
    hasSong: Boolean,
    playing: Boolean,
    backdropLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    backdropTopPx: Float = 0f,
    liquidStrength: Int = 0,
    onSelect: (Int) -> Unit,
    onVinylClick: () -> Unit,
    onCoverExpandDrag: (Float) -> Unit = {},
    onCoverExpandRelease: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    val selectedColor = Color(0xFFFF1F3D)
    val unselectedColor = if (IsDarkTheme) Color(0xFFB9C0D4) else Color(0xFF8A8A8A)
    var barOffset by remember { mutableStateOf(Offset.Zero) }
    val blurInset = 28.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val blurInsetPx = with(density) { blurInset.toPx() }
    val strength = liquidStrength.coerceIn(0, 3)
    val tintAlpha = when (strength) { 0 -> 0.40f; 1 -> if (IsDarkTheme) 0.45f else 0.40f; 2 -> if (IsDarkTheme) 0.46f else 0.40f; else -> if (IsDarkTheme) 0.45f else 0.40f }
    val blurRadius = when (strength) { 0 -> 18.dp; 1 -> 4.dp; 2 -> 5.dp; else -> 6.dp }
    val refractionPx = with(density) { when (strength) { 0 -> 0.dp; 1 -> 16.dp; 2 -> 20.dp; else -> 56.dp }.toPx() }
    val chromaPx = with(density) { when (strength) { 0 -> 0.dp; 1 -> 8.dp; 2 -> 6.dp; else -> 22.dp }.toPx() }
    var dragging by remember { mutableStateOf(false) }
    var frostBitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    var frostDstOffset by remember { mutableStateOf(IntOffset.Zero) }
    var frostDstSize by remember { mutableStateOf(IntSize.Zero) }
    var barSizePx by remember { mutableStateOf(IntSize.Zero) }
    val latestBarOffset by rememberUpdatedState(barOffset)
    val latestBarSize by rememberUpdatedState(barSizePx)
    val latestBackdropTop by rememberUpdatedState(backdropTopPx)
    if (Build.VERSION.SDK_INT < 31) {
        LaunchedEffect(backdropLayer) {
            while (true) {
                runCatching {
                    val src = backdropLayer.toImageBitmap().asAndroidBitmap()
                    val barX = latestBarOffset.x.toInt()
                    val barY = (latestBarOffset.y - latestBackdropTop).toInt()
                    val barW = if (latestBarSize.width > 0) latestBarSize.width
                        else (src.width - barX * 2).coerceAtLeast(1)
                    val barH = if (latestBarSize.height > 0) latestBarSize.height
                        else with(density) { 56.dp.toPx() }.toInt().coerceAtLeast(1)
                    val pad = with(density) { 24.dp.toPx() }.toInt().coerceAtLeast(1)
                    val x0 = (barX - pad).coerceAtLeast(0)
                    val y0 = (barY - pad).coerceAtLeast(0)
                    val x1 = (barX + barW + pad).coerceAtMost(src.width)
                    val y1 = (barY + barH + pad).coerceAtMost(src.height)
                    if (x1 > x0 && y1 > y0) {
                        val crop = Bitmap.createBitmap(src, x0, y0, x1 - x0, y1 - y0)
                        val targetW = (crop.width / 7).coerceAtLeast(1)
                        val targetH = (crop.height / 7).coerceAtLeast(1)
                        var scaled = crop
                        while (scaled.width > targetW * 2 || scaled.height > targetH * 2) {
                            val next = Bitmap.createScaledBitmap(
                                scaled,
                                (scaled.width / 2).coerceAtLeast(targetW),
                                (scaled.height / 2).coerceAtLeast(targetH),
                                true
                            )
                            if (scaled !== crop) scaled.recycle()
                            scaled = next
                        }
                        if (scaled.width != targetW || scaled.height != targetH) {
                            val next = Bitmap.createScaledBitmap(scaled, targetW, targetH, true)
                            if (scaled !== crop) scaled.recycle()
                            scaled = next
                        }
                        val blurred = boxBlurFrost(scaled, 2, 2)
                        if (!crop.isRecycled) crop.recycle()
                        frostDstOffset = IntOffset(x0 - barX, y0 - barY)
                        frostDstSize = IntSize(x1 - x0, y1 - y0)
                        frostBitmap = blurred.asImageBitmap()
                    }
                }
                delay(40)
            }
        }
    }
    val lensAnim = remember { Animatable(-1f) }
    val scope = rememberCoroutineScope()
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().height(56.dp)
            .onGloballyPositioned { barOffset = it.positionInRoot(); barSizePx = it.size }
            .clip(shape)
    ) {
        val barWidthPx = with(density) { maxWidth.toPx() }
        val barHeightPx = with(density) { 56.dp.toPx() }
        val vinylPx = if (hasSong) with(density) { 48.dp.toPx() } else 0f
        val padPx = with(density) { 6.dp.toPx() }
        val slotPx = ((barWidthPx - padPx * 2 - vinylPx) / 4f).coerceAtLeast(1f)
        fun slotCenter(index: Int): Float {
            val base = padPx + slotPx * (index + 0.5f)
            return if (index >= 2) base + vinylPx else base
        }
        val lensTarget = slotCenter(tab.coerceIn(0, 3))
        LaunchedEffect(tab, barWidthPx, hasSong) {
            if (!dragging) {
                if (lensAnim.value < 0f) lensAnim.snapTo(lensTarget)
                else lensAnim.animateTo(
                    lensTarget,
                    spring(dampingRatio = 1f, stiffness = 1000f)
                )
            }
        }
        val lensX = if (lensAnim.value < 0f) lensTarget else lensAnim.value
        val lensScale by animateFloatAsState(
            if (dragging) 1.027f else 1f,
            spring(dampingRatio = 0.65f, stiffness = 250f), label = "liquid-lens-scale"
        )
        val pressProgress by animateFloatAsState(
            if (dragging) 1f else 0f,
            spring(dampingRatio = 1f, stiffness = 1000f), label = "liquid-press"
        )
        val glassModifier = if (Build.VERSION.SDK_INT >= 33) {
            rememberLiquidGlassModifier(
                enabled = strength > 0,
                lensX = barWidthPx / 2f + blurInsetPx,
                lensY = barHeightPx / 2f + blurInsetPx,
                lensHalfX = barWidthPx / 2f,
                lensHalfY = barHeightPx / 2f,
                amount = refractionPx,
                chroma = chromaPx,
                highlight = when (strength) { 2 -> 0.7f; else -> 1.0f }
            )
        } else Modifier
        if (Build.VERSION.SDK_INT >= 31) {
            Canvas(
                modifier = Modifier.offset(x = -blurInset, y = -blurInset)
                    .requiredSize(maxWidth + blurInset * 2, 56.dp + blurInset * 2)
                    .blur(blurRadius)
                    .then(glassModifier)
            ) {
                drawContext.canvas.save()
                drawContext.canvas.translate(-(barOffset.x - blurInsetPx), -(barOffset.y - blurInsetPx - backdropTopPx))
                drawLayer(backdropLayer)
                drawContext.canvas.restore()
            }
            Box(modifier = Modifier.fillMaxSize().background(
                (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = tintAlpha)
            ).border(
                (1f / density.density).dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (IsDarkTheme) 0.38f else 0.70f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = if (IsDarkTheme) 0.16f else 0.32f)
                    )
                ),
                shape
            ))
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val frost = frostBitmap
                if (frost != null && frostDstSize.width > 0 && frostDstSize.height > 0) {
                    drawImage(
                        image = frost,
                        dstOffset = frostDstOffset,
                        dstSize = frostDstSize,
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                    )
                } else {
                    drawRect(
                        color = (if (IsDarkTheme) Color(0xFF1A2338) else Color.White)
                            .copy(alpha = 0.96f)
                    )
                }
            }
            Box(modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = 0.28f),
                    0.45f to (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = 0.35f),
                    1f to (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = 0.42f)
                )
            ).border(
                (1f / density.density).dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (IsDarkTheme) 0.38f else 0.70f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = if (IsDarkTheme) 0.16f else 0.32f)
                    )
                ),
                shape
            ))
        }
        if (strength > 0) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (IsDarkTheme) 0.14f else 0.30f),
                            0.35f to Color.White.copy(alpha = 0.02f),
                            1f to Color.White.copy(alpha = if (IsDarkTheme) 0.05f else 0.10f)
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (IsDarkTheme) 0.35f else 0.65f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = if (IsDarkTheme) 0.18f else 0.35f)
                            )
                        ),
                        shape
                    )
            )
            val lensWidthDp = with(density) { (slotPx * 0.92f).toDp() }
            Box(
                modifier = Modifier
                    .offset(x = with(density) { (lensX - slotPx * 0.46f).toDp() }, y = 6.dp)
                    .size(lensWidthDp, 44.dp)
                    .graphicsLayer {
                        scaleX = lensScale
                        scaleY = lensScale
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (IsDarkTheme) 0.16f else 0.34f),
                                Color.White.copy(alpha = if (IsDarkTheme) 0.05f else 0.10f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (IsDarkTheme) 0.45f else 0.80f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        ),
                        RoundedCornerShape(22.dp)
                    )
            )
        }
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftItems = listOf(
                Triple(Icons.Outlined.Home, Icons.Outlined.Home, 0),
                Triple(Icons.Outlined.LibraryMusic, Icons.Outlined.LibraryMusic, 1)
            )
            val rightItems = listOf(
                Triple(Icons.Outlined.Folder, Icons.Outlined.Folder, 2),
                Triple(Icons.Outlined.Person, Icons.Outlined.Person, 3)
            )
            @Composable
            fun TabItem(outlineIcon: androidx.compose.ui.graphics.vector.ImageVector,
                        filledIcon: androidx.compose.ui.graphics.vector.ImageVector,
                        index: Int) {
                val center = slotCenter(index)
                val proximity = (1f - kotlin.math.abs(lensX - center) / slotPx).coerceIn(0f, 1f)
                val iconScale = 1f + proximity * 0.04f
                Box(
                    modifier = Modifier.weight(1f).fillMaxSize()
                        .clickable { onSelect(index) }
                        .pointerInput(index, barWidthPx, hasSong, strength) {
                            if (strength <= 0) return@pointerInput
                            var dragX = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    dragging = true
                                    dragX = center - slotPx / 2f + offset.x
                                    scope.launch { lensAnim.animateTo(dragX.coerceIn(slotCenter(0), slotCenter(3)), spring(dampingRatio = 1f, stiffness = 1000f)) }
                                },
                                onDragEnd = {
                                    dragging = false
                                    val nearest = (0..3).minByOrNull { kotlin.math.abs(slotCenter(it) - lensAnim.value) } ?: tab
                                    onSelect(nearest)
                                    scope.launch {
                                        lensAnim.animateTo(
                                            slotCenter(nearest),
                                            spring(dampingRatio = 1f, stiffness = 1000f)
                                        )
                                    }
                                },
                                onDragCancel = {
                                    dragging = false
                                    scope.launch {
                                        lensAnim.animateTo(
                                            slotCenter(tab),
                                            spring(dampingRatio = 1f, stiffness = 1000f)
                                        )
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragX += dragAmount
                                    val clamped = dragX.coerceIn(slotCenter(0), slotCenter(3))
                                    scope.launch { lensAnim.animateTo(clamped, spring(dampingRatio = 1f, stiffness = 1000f)) }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (tab == index || proximity > 0.6f) filledIcon else outlineIcon,
                        contentDescription = null,
                        tint = if (proximity > 0.35f) selectedColor else unselectedColor,
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                    )
                }
            }
            leftItems.forEach { (outlineIcon, filledIcon, index) -> TabItem(outlineIcon, filledIcon, index) }
            if (hasSong) {
                val transition = rememberInfiniteTransition(label = "vinyl-rotation")
                val rotation by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Restart),
                    label = "vinyl-angle"
                )
                val coverDensity = androidx.compose.ui.platform.LocalDensity.current
                val coverScreenHeightPx = with(coverDensity) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
                Box(
                    modifier = Modifier.size(48.dp).clickable { onVinylClick() }
                        .pointerInput(coverScreenHeightPx) {
                            var totalY = 0f
                            var velocityY = 0f
                            var lastTime = 0L
                            detectVerticalDragGestures(
                                onDragStart = { totalY = 0f; velocityY = 0f; lastTime = System.nanoTime() },
                                onDragEnd = { onCoverExpandRelease(velocityY) },
                                onDragCancel = { onCoverExpandRelease(0f) },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    totalY += dragAmount
                                    val now = System.nanoTime()
                                    val dt = (now - lastTime) / 1e9f
                                    if (dt > 0.001f) velocityY = velocityY * 0.6f + (dragAmount / dt) * 0.4f
                                    lastTime = now
                                    onCoverExpandDrag((-totalY / (coverScreenHeightPx * 0.72f)).coerceIn(0f, 1f))
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CoverImage(
                        coverUrl,
                        Modifier.size(44.dp)
                            .graphicsLayer(rotationZ = if (playing) rotation else 0f)
                            .clip(CircleShape)
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    )
                }
            }
            rightItems.forEach { (outlineIcon, filledIcon, index) -> TabItem(outlineIcon, filledIcon, index) }
        }
    }
}

private fun boxBlurFrost(src: Bitmap, radius: Int, passes: Int): Bitmap {
    var current = src
    repeat(passes) { pass ->
        val w = current.width
        val h = current.height
        val pixels = IntArray(w * h)
        current.getPixels(pixels, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        val count = radius * 2 + 1
        for (y in 0 until h) {
            for (x in 0 until w) {
                var a = 0; var r = 0; var g = 0; var b = 0
                for (k in -radius..radius) {
                    val p = pixels[y * w + (x + k).coerceIn(0, w - 1)]
                    a += p ushr 24; r += p shr 16 and 0xFF
                    g += p shr 8 and 0xFF; b += p and 0xFF
                }
                tmp[y * w + x] = (a / count shl 24) or (r / count shl 16) or
                    (g / count shl 8) or (b / count)
            }
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                var a = 0; var r = 0; var g = 0; var b = 0
                for (k in -radius..radius) {
                    val p = tmp[(y + k).coerceIn(0, h - 1) * w + x]
                    a += p ushr 24; r += p shr 16 and 0xFF
                    g += p shr 8 and 0xFF; b += p and 0xFF
                }
                var rr = r / count; var gg = g / count; var bb = b / count
                if (pass == passes - 1) {
                    val gray = (rr * 299 + gg * 587 + bb * 114) / 1000
                    rr = ((gray + (rr - gray) * 5 / 4 - 128) * 27 / 25 + 128).coerceIn(0, 255)
                    gg = ((gray + (gg - gray) * 5 / 4 - 128) * 27 / 25 + 128).coerceIn(0, 255)
                    bb = ((gray + (bb - gray) * 5 / 4 - 128) * 27 / 25 + 128).coerceIn(0, 255)
                }
                pixels[y * w + x] = (0xFF shl 24) or (rr shl 16) or
                    (gg shl 8) or bb
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        current.recycle()
        current = out
    }
    return current
}

internal const val LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 lens;
uniform float2 lensHalf;
uniform float amount;
uniform float chroma;
uniform float highlight;
float sdRoundedRect(float2 p, float2 halfSize, float radius) {
    float2 q = abs(p) - halfSize + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}
float2 gradSdRoundedRect(float2 p, float2 halfSize, float radius) {
    float e = 1.0;
    float dx = sdRoundedRect(p + float2(e, 0.0), halfSize, radius) - sdRoundedRect(p - float2(e, 0.0), halfSize, radius);
    float dy = sdRoundedRect(p + float2(0.0, e), halfSize, radius) - sdRoundedRect(p - float2(0.0, e), halfSize, radius);
    float2 g = float2(dx, dy);
    float len = length(g);
    return len > 0.0 ? g / len : float2(0.0, 0.0);
}
half4 main(float2 coord) {
    float radius = min(lensHalf.y, 84.0);
    float2 centered = coord - lens;
    float sd = sdRoundedRect(centered, lensHalf, radius);
    float2 sampleCoord = coord;
    if (-sd < chroma) {
        float x = clamp(1.0 - max(-sd, 0.0) / max(chroma, 1.0), 0.0, 1.0);
        float circle = 1.0 - sqrt(max(1.0 - x * x, 0.0));
        float d = circle * (-amount);
        float gradRadius = min(radius * 1.5, min(lensHalf.x, lensHalf.y));
        float2 grad = gradSdRoundedRect(centered, lensHalf, gradRadius);
        sampleCoord = coord + d * grad;
    }
    half4 col = content.eval(sampleCoord);
    float r = col.r * 1.3935 + col.g * -0.3575 + col.b * -0.036;
    float g = col.r * -0.1065 + col.g * 1.1425 + col.b * -0.036;
    float b = col.r * -0.1065 + col.g * -0.3575 + col.b * 1.464;
    col.rgb = half3(r, g, b);
    float rim = (1.0 - smoothstep(0.0, 1.5, abs(sd))) * 0.14 * highlight;
    col.rgb += rim;
    return col;
}
"""
