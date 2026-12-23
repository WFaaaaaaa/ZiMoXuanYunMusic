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
internal fun PluginsSettingsContent(
    onToast: (String) -> Unit,
    addSignal: Int = 0,
    repoOpen: Boolean = false,
    onRepoOpenChange: (Boolean) -> Unit = {},
    onPluginsEmptied: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var plugins by remember { mutableStateOf(LxPluginStore.list(context)) }
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    LaunchedEffect(addSignal) { if (addSignal > 0) showAddSheet = true }
    var selectedRepo by remember { mutableStateOf(presetPluginRepos.first()) }
    var repoItems by remember { mutableStateOf<List<RepoPluginItem>>(emptyList()) }
    var repoSearch by remember { mutableStateOf("") }
    val repoCache = remember { mutableMapOf<String, List<RepoPluginItem>>() }
    var repoLoading by remember { mutableStateOf(false) }
    var repoError by remember { mutableStateOf("") }
    var platformPlugin by remember { mutableStateOf<LxPluginInfo?>(null) }
    var speedPlugin by remember { mutableStateOf<LxPluginInfo?>(null) }
    val speedResults = remember { mutableStateListOf<LxSpeedResult>() }
    var speedMessage by remember { mutableStateOf("") }
    val expandedSpeedPlatforms = remember { mutableStateListOf<String>() }
    var speedRunning by remember { mutableStateOf(false) }

    fun refresh() {
        plugins = LxPluginStore.list(context)
    }

    fun importScript(script: String) {
        scope.launch {
            busy = true
            val info = withContext(Dispatchers.IO) {
                runCatching { LxPluginStore.import(context, script) }
            }
            info.onSuccess { imported ->
                refresh()
                onToast("已导入插件：${imported.name}，正在初始化")
                val status = if (imported.kind == "mf") MusicFreeEngine.checkPlugin(context, imported)
                else LxPluginEngine.checkPlugin(context, imported)
                refresh()
                onToast("${imported.name} $status")
            }.onFailure {
                onToast("导入失败：${it.message ?: "脚本无效"}")
            }
            busy = false
        }
    }

    fun downloadAndImport(url: String) {
        scope.launch {
            busy = true
            val (script, error) = withContext(Dispatchers.IO) { httpGetText(url) }
            busy = false
            if (script.isBlank()) onToast("下载插件失败：$error") else importScript(script)
        }
    }

    fun downloadRepoAndImport(item: RepoPluginItem) {
        scope.launch {
            busy = true
            val (script, error) = withContext(Dispatchers.IO) { fetchRepoItemScript(item) }
            busy = false
            if (script.isBlank()) onToast("下载 ${item.name} 失败：$error") else importScript(script)
        }
    }

    fun loadRepoList(repo: PresetPluginRepo = selectedRepo) {
        repoCache[repo.id]?.let { repoItems = it; repoError = ""; return }
        scope.launch {
            repoLoading = true
            repoError = ""
            repoItems = emptyList()
            val (items, error) = withContext(Dispatchers.IO) { fetchPresetRepoItems(repo) }
            repoLoading = false
            if (items.isEmpty()) {
                repoError = "读取 ${repo.name} 失败：$error"
            } else {
                repoCache[repo.id] = items
                if (selectedRepo.id == repo.id) repoItems = items
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val script = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.readText().orEmpty()
                    }.getOrDefault("")
                }
                if (script.isBlank()) onToast("读取插件文件失败") else importScript(script)
            }
        }
    }

    AnimatedContent(
        targetState = repoOpen,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(tween(300)) { it / 4 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(260)) { it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "plugin-repo"
    ) { repo ->
        if (repo) {
            Column {
                Spacer(Modifier.height(4.dp))
                SectionTitle("预置仓库")
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .layout { measurable, constraints ->
                            val extra = 36.dp.roundToPx()
                            val placeable = measurable.measure(
                                constraints.copy(maxWidth = constraints.maxWidth + extra)
                            )
                            layout(constraints.maxWidth, placeable.height) {
                                placeable.place(-18.dp.roundToPx(), 0)
                            }
                        }
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    presetPluginRepos.forEach { preset ->
                        val selected = preset.id == selectedRepo.id
                        Surface(
                            color = if (selected) VinylOrange else CardBg,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.width(168.dp).clickable(enabled = !repoLoading) {
                                selectedRepo = preset
                                repoSearch = ""
                                loadRepoList(preset)
                            }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (preset.kind == "mf") Icons.Outlined.Extension else Icons.Outlined.LibraryMusic,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else VinylOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        if (preset.kind == "mf") "MusicFree" else "洛雪 LX",
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else Muted,
                                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    preset.name, color = if (selected) Color.White else Ink,
                                    fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1
                                )
                                Text(
                                    preset.owner, color = if (selected) Color.White.copy(alpha = 0.8f) else Muted,
                                    fontSize = 11.sp, maxLines = 1
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    preset.description, color = if (selected) Color.White.copy(alpha = 0.9f) else Muted,
                                    fontSize = 11.sp, maxLines = 2, lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        selectedRepo.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (repoItems.isNotEmpty()) {
                        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                "${repoItems.size} 个插件", color = Muted, fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (repoItems.size > 8) {
                    OutlinedTextField(
                        value = repoSearch,
                        onValueChange = { repoSearch = it },
                        placeholder = { Text("搜索插件", style = searchFieldTextStyle(14.sp)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VinylOrange,
                            unfocusedBorderColor = SoftBlue,
                            focusedContainerColor = CardBg,
                            unfocusedContainerColor = CardBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                }
                when {
                    repoLoading -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 18.dp)
                    ) {
                        CircularProgressIndicator(color = VinylOrange, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("正在读取 ${selectedRepo.name}…", color = Muted, fontSize = 13.sp)
                    }
                    repoError.isNotBlank() -> Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(repoError, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
                            Spacer(Modifier.height(12.dp))
                            Surface(color = VinylOrange, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { loadRepoList() }) {
                                Text("重试", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp))
                            }
                        }
                    }
                    else -> {
                        val shownItems = repoItems.filter {
                            repoSearch.isBlank() || it.name.contains(repoSearch.trim(), true) ||
                                it.description.contains(repoSearch.trim(), true)
                        }
                        if (shownItems.isEmpty()) {
                            Text("没有匹配的插件。", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 12.dp))
                        }
                        val avatarColors = listOf(
                            Color(0xFFFF7A45), Color(0xFF4C8DFF), Color(0xFF1FA855), Color(0xFF9B6DFF),
                            Color(0xFFFF4D8D), Color(0xFF00A8A8), Color(0xFFF5A623), Color(0xFF5B7FFF)
                        )
                        shownItems.forEach { item ->
                            val installed = plugins.any { it.name == item.name }
                            val avatarColor = avatarColors[(item.name.hashCode() and Int.MAX_VALUE) % avatarColors.size]
                            Surface(
                                color = CardBg, shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(color = avatarColor.copy(alpha = 0.16f), shape = RoundedCornerShape(14.dp), modifier = Modifier.size(46.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                item.name.trim().take(1).uppercase(), color = avatarColor,
                                                fontWeight = FontWeight.Bold, fontSize = 18.sp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                item.name, color = Ink, fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Surface(color = ChipBg, shape = RoundedCornerShape(999.dp)) {
                                                Text(
                                                    if (selectedRepo.kind == "mf") "MusicFree" else "洛雪",
                                                    color = Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            item.description.ifBlank { selectedRepo.description },
                                            color = Muted, fontSize = 12.sp, maxLines = 2, lineHeight = 16.sp
                                        )
                                        if (item.version.isNotBlank()) {
                                            Text("版本 ${item.version}", color = Muted, fontSize = 11.sp)
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Surface(
                                        color = if (installed) ChipBg else VinylOrange,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.clickable(enabled = !busy) {
                                            onRepoOpenChange(false)
                                            downloadRepoAndImport(item)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                if (installed) Icons.Filled.Refresh else Icons.Outlined.Download,
                                                contentDescription = null,
                                                tint = if (installed) Muted else Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (installed) "更新" else "下载",
                                                color = if (installed) Muted else Color.White,
                                                fontWeight = FontWeight.SemiBold, fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (busy) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = VinylOrange, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("正在下载导入…", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            Column {
                Spacer(Modifier.height(4.dp))
    SectionTitle("内置音源")
    listOf(
        Triple("内置音源（主）", "GD Studio 线路，播放兜底主力", "主"),
        Triple("内置音源（白姬）", "暮光·白姬酷我线路", "白姬"),
        Triple("内置音源（备）", "xfyun 线路，主线路失败时接替", "备")
    ).forEach { (name, desc, badge) ->
        Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(color = VinylOrange.copy(alpha = 0.14f), shape = RoundedCornerShape(14.dp), modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Extension, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Spacer(Modifier.width(8.dp))
                        Surface(color = VinylOrange.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp)) {
                            Text("内置 · $badge", color = VinylOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                        }
                    }
                    Text(desc, color = Muted, fontSize = 12.sp, maxLines = 2)
                }
            }
        }
    }
    SectionTitle("已导入音源")
    if (plugins.isEmpty()) {
        Text("还没有导入插件。点右上角 +，从文件导入或从仓库获取。", color = Muted, fontSize = 12.sp)
    } else {
        plugins.forEach { plugin ->
            Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(plugin.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Spacer(Modifier.width(8.dp))
                                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(if (plugin.kind == "mf") "MusicFree" else "洛雪", color = Muted, fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            if (plugin.sourcesLabel.isNotBlank()) {
                                Text(plugin.sourcesLabel, color = Muted, fontSize = 12.sp, maxLines = 1)
                            }
                            if (plugin.description.isNotBlank()) {
                                Text(plugin.description, color = Muted, fontSize = 12.sp, maxLines = 2)
                            }
                        }
                        IosSwitch(checked = plugin.enabled) { enabled ->
                            LxPluginStore.setEnabled(context, plugin.id, enabled)
                            refresh()
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable {
                            speedPlugin = plugin
                            speedResults.clear()
                            expandedSpeedPlatforms.clear()
                            speedMessage = ""
                            speedRunning = true
                            scope.launch {
                                if (plugin.kind == "mf") {
                                    val startedAt = System.currentTimeMillis()
                                    val status = MusicFreeEngine.checkPlugin(context, plugin)
                                    val tracks = runCatching { MusicFreeEngine.search(context, plugin, "海阔天空", 1) }
                                        .getOrDefault(emptyList())
                                    val elapsed = System.currentTimeMillis() - startedAt
                                    speedResults.add(
                                        LxSpeedResult(
                                            "musicfree", plugin.name, "search",
                                            if (tracks.isNotEmpty()) "ok" else "fail", elapsed,
                                            if (tracks.isEmpty()) status + "；搜索无结果" else "搜索到 ${tracks.size} 首"
                                        )
                                    )
                                    speedRunning = false
                                    refresh()
                                    return@launch
                                }
                                LxPluginEngine.testPluginDetailed(
                                    context, plugin,
                                    onMessage = { speedMessage = it }
                                ) { result ->
                                    val idx = speedResults.indexOfFirst {
                                        it.platform == result.platform && it.quality == result.quality
                                    }
                                    if (idx >= 0) speedResults[idx] = result else speedResults.add(result)
                                }
                                speedRunning = false
                                refresh()
                            }
                        }) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Speed, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("测速", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(color = Color(0xFFFDECEC), shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable {
                            LxPluginStore.delete(context, plugin.id)
                            refresh()
                            if (LxPluginStore.list(context).isEmpty()) {
                                context.getSharedPreferences("zymusic", Context.MODE_PRIVATE).edit()
                                    .putString("play_source", "official")
                                    .remove("playback_quality_label")
                                    .apply()
                                onPluginsEmptied()
                            }
                            onToast("已删除插件：${plugin.name}")
                        }) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color(0xFFE5484D), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("删除", color = Color(0xFFE5484D), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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


    platformPlugin?.let { shown ->
        val plugin = plugins.firstOrNull { it.id == shown.id } ?: shown
        val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.8f).dp
        ZyDialog(onDismissRequest = { platformPlugin = null }) {
            ZyDialogSurface(
                modifier = Modifier.fillMaxWidth().heightIn(max = maxDialogHeight)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("支持平台", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(32.dp).clickable { platformPlugin = null }) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Ink, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(plugin.name, color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(14.dp))
                    val names = mapOf("wy" to "网易云", "tx" to "QQ音乐", "kw" to "酷我", "kg" to "酷狗", "mg" to "咪咕", "local" to "本地")
                    val speedByPlatform = parseSpeedResults(plugin.speedJson).groupBy { it.platform }
                    val lines = mutableListOf<Pair<String, String>>()
                    runCatching {
                        val sources = org.json.JSONObject(plugin.sourcesJson)
                        val keys = sources.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val qualitys = sources.optJSONObject(key)?.optJSONArray("qualitys")
                            val qualityText = if (qualitys != null && qualitys.length() > 0) {
                                (0 until qualitys.length()).joinToString(" / ") { qualitys.optString(it) }
                            } else ""
                            lines.add(key to ( (names[key] ?: key) + if (qualityText.isBlank()) "" else "（$qualityText）"))
                        }
                    }
                    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        if (lines.isEmpty()) {
                            Text("未获取到支持平台，重新导入或测速后查看。", color = Muted, fontSize = 13.sp)
                        } else {
                            lines.forEach { line ->
                                val results = speedByPlatform[line.first].orEmpty()
                                val okResults = results.filter { it.state == "ok" }
                                val statusText: String
                                val statusColor: Color
                                when {
                                    okResults.isNotEmpty() -> {
                                        val best = okResults.minOf { it.elapsedMs }
                                        statusText = "可用 · ${best}ms"
                                        statusColor = speedLatencyColor(best)
                                    }
                                    results.any { it.state == "fail" } -> {
                                        statusText = "不可用"
                                        statusColor = Color(0xFFE5484D)
                                    }
                                    results.any { it.state == "skip" } -> {
                                        statusText = "跳过"
                                        statusColor = Muted
                                    }
                                    else -> {
                                        statusText = "未测速"
                                        statusColor = Muted
                                    }
                                }
                                Surface(color = ChipBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(line.second, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                        Surface(color = statusColor.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                statusText, color = statusColor, fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
    }

    speedPlugin?.let { plugin ->
        val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.8f).dp
        ZyDialog(onDismissRequest = { speedPlugin = null }) {
            ZyDialogSurface(
                modifier = Modifier.fillMaxWidth().heightIn(max = maxDialogHeight)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("测速", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(32.dp).clickable { speedPlugin = null }) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Ink, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(plugin.name, color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(14.dp))
                    Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        if (speedMessage.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                                if (speedRunning) {
                                    CircularProgressIndicator(color = VinylOrange, strokeWidth = 2.5.dp, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(speedMessage, color = Muted, fontSize = 13.sp)
                            }
                        }
                        if (speedResults.isEmpty() && speedMessage.isBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = VinylOrange, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("正在测速…", color = Muted, fontSize = 13.sp)
                            }
                        }
                        val grouped = speedResults.groupBy { it.platform }
                        grouped.forEach { (platformKey, results) ->
                            val expanded = expandedSpeedPlatforms.contains(platformKey)
                            val okResults = results.filter { it.state == "ok" }
                            val summaryText: String
                            val summaryColor: Color
                            when {
                                results.any { it.state == "testing" } && okResults.isEmpty() &&
                                    results.none { it.state == "fail" } -> {
                                    summaryText = "测速中…"
                                    summaryColor = Muted
                                }
                                okResults.isNotEmpty() -> {
                                    val best = okResults.minOf { it.elapsedMs }
                                    summaryText = "可用 ${okResults.size}/${results.count { it.state != "skip" }} · 最快 ${best}ms"
                                    summaryColor = speedLatencyColor(best)
                                }
                                results.all { it.state == "skip" } -> {
                                    summaryText = "跳过"
                                    summaryColor = Muted
                                }
                                results.any { it.state == "testing" } -> {
                                    summaryText = "测速中…"
                                    summaryColor = Muted
                                }
                                else -> {
                                    summaryText = "不可用"
                                    summaryColor = Color(0xFFE5484D)
                                }
                            }
                            Surface(color = ChipBg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            if (expanded) expandedSpeedPlatforms.remove(platformKey)
                                            else expandedSpeedPlatforms.add(platformKey)
                                        }.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            results.firstOrNull()?.platformName ?: platformKey,
                                            color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(summaryText, color = summaryColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(
                                            Icons.Filled.KeyboardArrowDown, contentDescription = if (expanded) "收起" else "展开",
                                            tint = Muted, modifier = Modifier.size(20.dp)
                                                .graphicsLayer(rotationZ = if (expanded) 180f else 0f)
                                        )
                                    }
                                    AnimatedVisibility(visible = expanded) {
                                        Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                                            results.forEach { result ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        result.quality.ifBlank { "—" }, color = Ink, fontSize = 13.sp,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    when (result.state) {
                                                        "testing" -> {
                                                            CircularProgressIndicator(color = VinylOrange, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("测速中…", color = Muted, fontSize = 12.sp)
                                                        }
                                                        "ok" -> Text(
                                                            "可用 · ${result.elapsedMs}ms",
                                                            color = speedLatencyColor(result.elapsedMs),
                                                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                                                        )
                                                        "skip" -> Text("跳过", color = Muted, fontSize = 12.sp)
                                                        else -> Text(
                                                            "不可用 · ${result.elapsedMs}ms",
                                                            color = Color(0xFFE5484D),
                                                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                                if (result.state == "fail" && result.error.isNotBlank()) {
                                                    Text(
                                                        result.error, color = Muted, fontSize = 11.sp,
                                                        modifier = Modifier.padding(bottom = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (speedRunning && speedResults.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                                CircularProgressIndicator(color = VinylOrange, strokeWidth = 2.5.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("继续测速中…", color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        ZyDialog(onDismissRequest = { showAddSheet = false }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("添加音源", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(32.dp).clickable { showAddSheet = false }) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "关闭", tint = Ink, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("选择一种方式导入洛雪插件脚本", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    AddSourceOption(Icons.Filled.Folder, "选择文件", "从本地文件导入插件脚本") {
                        showAddSheet = false
                        filePicker.launch("*/*")
                    }
                    Spacer(Modifier.height(10.dp))
                    AddSourceOption(Icons.Outlined.LibraryMusic, "仓库获取", "预置洛雪与 MusicFree 仓库，选择插件下载") {
                        showAddSheet = false
                        onRepoOpenChange(true)
                        if (repoItems.isEmpty() && !repoLoading) loadRepoList()
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        label = { Text("或粘贴插件链接") },
                        placeholder = { Text("https://…/latest.js", style = searchFieldTextStyle(16.sp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VinylOrange,
                            unfocusedBorderColor = SoftBlue,
                            focusedLabelColor = VinylOrange
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { showAddSheet = false }) {
                            Text("取消", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Surface(
                            color = VinylOrange, shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                val url = link.trim()
                                if (url.startsWith("http://") || url.startsWith("https://")) {
                                    showAddSheet = false
                                    downloadAndImport(url)
                                } else {
                                    onToast("请输入 http 或 https 开头的插件链接")
                                }
                            }
                        ) {
                            Text("链接导入", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun QualityPlatformCard(
    platform: String,
    current: String,
    options: List<Triple<String, String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    embedded: Boolean = false,
    auto: Boolean = false
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(color = if (embedded) Color.Transparent else CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { menuOpen = true }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(platform, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(current, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                ZyDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (auto) {
                        ZyDropdownMenuItem(
                            text = { Text("自动取最高可用，拿不到自动降档", color = Muted, fontSize = 12.sp) },
                            onClick = { menuOpen = false }
                        )
                    }
                    options.forEach { (value, label, description) ->
                        ZyDropdownMenuItem(
                            text = {
                                Column {
                                    Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp)
                                    if (description.isNotBlank()) {
                                        Text(description, color = Muted, fontSize = 11.sp)
                                    }
                                }
                            },
                            leadingIcon = { Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                            trailingIcon = if (!auto && selected == value) {
                                { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = { menuOpen = false; if (!auto) onSelect(value) }
                        )
                    }
                }
            }
        }
    }
}


internal fun dynamicCoverUri(value: String): Uri =
    if (value.startsWith("http://") || value.startsWith("https://")) Uri.parse(value)
    else Uri.fromFile(java.io.File(value))

@Composable
internal fun EqDropdownRow(
    title: String,
    currentLabel: String,
    options: List<Triple<String, String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    embedded: Boolean = false
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(color = if (embedded) Color.Transparent else CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { menuOpen = true }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(currentLabel, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                ZyDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    options.forEach { (value, label, _) ->
                        ZyDropdownMenuItem(
                            text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                            trailingIcon = if (selected == value) {
                                { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = { menuOpen = false; onSelect(value) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun EqualizerSettingsContent(
    eqMode: String = "system",
    onEqModeChange: (String) -> Unit = {},
    effect: String = "original",
    onEffectChange: (String) -> Unit = {},
    eqGains: List<Int>,
    onEqChange: (List<Int>) -> Unit,
    dspGains: List<Int> = List(10) { 0 },
    onDspEqChange: (List<Int>) -> Unit = {},
    eqExtras: List<Int> = listOf(100, 0, 0, 0, 0, 0),
    onEqExtrasChange: (List<Int>) -> Unit = {},
    onToast: (String) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val dsp = eqMode == "dsp"
    val frequencies = if (dsp) DspEqState.frequencyLabels else listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    val range = if (dsp) 12 else 15
    val presetGains: List<Int> = if (dsp) {
        if (effect == "custom") dspGains
        else DspEqState.presets.firstOrNull { it.first == effect }?.third ?: List(10) { 0 }
    } else when (effect) {
        "custom" -> eqGains
        "pop" -> listOf(2, 4, 6, 4, 2)
        "rock" -> listOf(6, 3, -1, 3, 6)
        "classical" -> listOf(4, 3, 1, 3, 5)
        "vocal" -> listOf(-2, 2, 6, 5, 1)
        "bass" -> listOf(8, 6, 2, 0, -1)
        "original" -> listOf(0, 0, 0, 0, 0)
        else -> DspEqState.presets.firstOrNull { it.first == effect }?.third
            ?.let { g -> listOf(g[1], g[3], g[5], g[7], g[9]) } ?: listOf(0, 0, 0, 0, 0)
    }
    val gains = List(frequencies.size) { presetGains.getOrElse(it) { 0 } }
    val presetName = DspEqState.presets.firstOrNull { it.first == effect }?.second ?: "原声"
    val presetSummaries = mapOf(
        "original" to "原始声音，不做修饰", "pop" to "人声靠前，流行耐听", "rock" to "乐器厚度，冲击更足",
        "classical" to "保留动态，层次分明", "vocal" to "突出人声，清晰靠前", "bass" to "低频下潜，重低音感",
        "jazz" to "温暖中频，氛围微醺", "blues" to "厚实中低，略带粗粝", "electronic" to "低频饱满，声场开阔",
        "dance" to "节奏强劲，舞池感", "hiphop" to "低频律动，人声有力", "acoustic" to "原木质感，弦乐细节",
        "piano" to "琴键触感，泛音保留", "treble" to "高频清亮，空气感足", "custom" to "手动调节，专属你的声音"
    )
    val presetOptions = if (dsp) DspEqState.presets.map { Triple(it.first, it.second, presetSummaries[it.first] ?: "自研 DSP 预设") }
        else listOf(
            Triple("original", "原声", presetSummaries["original"] ?: ""), Triple("pop", "流行", presetSummaries["pop"] ?: ""),
            Triple("rock", "摇滚", presetSummaries["rock"] ?: ""), Triple("classical", "古典", presetSummaries["classical"] ?: ""),
            Triple("vocal", "人声", presetSummaries["vocal"] ?: ""), Triple("bass", "重低音", presetSummaries["bass"] ?: ""),
            Triple("custom", "自定义", presetSummaries["custom"] ?: "")
        )
    Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            EqDropdownRow(
                title = "播放音效",
                currentLabel = presetOptions.firstOrNull { it.first == effect }?.second ?: presetName,
                options = presetOptions,
                selected = effect,
                onSelect = onEffectChange,
                embedded = true
            )
            Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(Muted.copy(alpha = 0.14f)))
            EqDropdownRow(
                title = "均衡器引擎",
                currentLabel = if (eqMode == "dsp") "自研 DSP" else "系统均衡器",
                options = listOf(
                    Triple("system", "系统均衡器", "安卓系统 5 频段"),
                    Triple("dsp", "自研 DSP", "10 频段 · 15 预设")
                ),
                selected = eqMode,
                onSelect = onEqModeChange,
                embedded = true
            )
            Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(Muted.copy(alpha = 0.14f)))
            EqDropdownRow(
                title = "音效预设",
                currentLabel = presetOptions.firstOrNull { it.first == effect }?.second ?: presetName,
                options = presetOptions,
                selected = effect,
                onSelect = onEffectChange,
                embedded = true
            )
            Text(presetSummaries[effect] ?: "自研 DSP 预设", color = Muted, fontSize = 12.sp,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 14.dp))
        }
    }
    Spacer(Modifier.height(18.dp))
    SectionTitle(if (dsp) "自研 DSP 均衡器" else "系统均衡器")
    Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(presetName, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(if (dsp) "10 频段 · ±12dB" else "5 频段 · ±15dB", color = Muted, fontSize = 12.sp)
                }
                TextButton(onClick = {
                    if (dsp) onDspEqChange(List(10) { 0 }) else onEqChange(listOf(0, 0, 0, 0, 0))
                }) { Text("重置为平直", color = VinylOrange) }
            }
            Spacer(Modifier.height(8.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                val w = size.width
                val h = size.height
                val midY = h / 2f
                for (i in -2..2) {
                    val y = midY + i * h / 6f
                    drawLine(
                        color = if (i == 0) VinylOrange.copy(alpha = 0.45f) else Muted.copy(alpha = 0.16f),
                        start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1.5f
                    )
                }
                val points = gains.mapIndexed { index, gain ->
                    Offset(
                        x = if (gains.size == 1) w / 2f else w * index / (gains.size - 1),
                        y = midY - gain.toFloat() / range * (h / 2f - 10f)
                    )
                }
                val path = androidx.compose.ui.graphics.Path()
                points.forEachIndexed { index, point ->
                    if (index == 0) path.moveTo(point.x, point.y)
                    else {
                        val prev = points[index - 1]
                        val cx = (prev.x + point.x) / 2f
                        path.cubicTo(cx, prev.y, cx, point.y, point.x, point.y)
                    }
                }
                val fillPath = androidx.compose.ui.graphics.Path().apply {
                    addPath(path)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(fillPath, color = VinylOrange.copy(alpha = 0.13f))
                drawPath(path, color = VinylOrange, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))
                points.forEach { point ->
                    drawCircle(color = VinylOrange, radius = 7f, center = point)
                    drawCircle(color = Color.White, radius = 3.5f, center = point)
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                frequencies.forEach { label ->
                    Text(label, color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("自定义调节 · 上下拖动频段推杆", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                frequencies.forEachIndexed { index, label ->
                    val value = gains.getOrElse(index) { 0 }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text((if (value > 0) "+" else "") + value, color = if (value == 0) Muted else VinylOrange,
                            fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        val gainsState = rememberUpdatedState(gains)
                        val valueState = rememberUpdatedState(value)
                        BoxWithConstraints(
                            modifier = Modifier.width(26.dp).height(168.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Muted.copy(alpha = 0.07f))
                                .border(1.dp, Muted.copy(alpha = 0.16f), RoundedCornerShape(13.dp))
                                .pointerInput(index, range, dsp) {
                                    detectTapGestures { offset ->
                                        val frac = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                                        val next = gainsState.value.toMutableList()
                                        next[index] = ((frac * 2f - 1f) * range).toInt().coerceIn(-range, range)
                                        if (dsp) onDspEqChange(next) else onEqChange(next)
                                    }
                                }
                                .pointerInput(index, range, dsp) {
                                    var startValue = 0
                                    var totalDrag = 0f
                                    detectVerticalDragGestures(
                                        onDragStart = { startValue = valueState.value; totalDrag = 0f },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            totalDrag += dragAmount
                                            val delta = (-totalDrag / size.height * range * 2f).toInt()
                                            val next = gainsState.value.toMutableList()
                                            next[index] = (startValue + delta).coerceIn(-range, range)
                                            if (dsp) onDspEqChange(next) else onEqChange(next)
                                        }
                                    )
                                },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val frac = (value.toFloat() / range + 1f) / 2f
                            Box(
                                Modifier.width(6.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp))
                                    .background(Muted.copy(alpha = 0.18f)).align(Alignment.Center)
                            )
                            Box(
                                Modifier.width(6.dp).height(maxHeight * frac).clip(RoundedCornerShape(3.dp))
                                    .background(VinylOrange.copy(alpha = 0.55f)).align(Alignment.BottomCenter)
                            )
                            Box(
                                Modifier.size(22.dp).offset(y = maxHeight * (1f - frac) - 11.dp)
                                    .clip(CircleShape).background(VinylOrange)
                                    .border(2.dp, Color.White, CircleShape)
                                    .align(Alignment.TopCenter)
                            )
                            Box(
                                Modifier.fillMaxWidth().height(1.dp).background(Muted.copy(alpha = 0.35f))
                                    .align(Alignment.Center)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(label, color = Muted, fontSize = 9.sp, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).clickable {
                    if (dsp) onDspEqChange(List(10) { 0 }) else onEqChange(listOf(0, 0, 0, 0, 0))
                    onToast("已重置为平直")
                }) {
                    Text("重置平直", color = Ink, fontSize = 13.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp))
                }
                Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).clickable {
                    val json = JSONObject().put("preset", effect).put("gains", JSONArray(gains)).put("extras", JSONArray(eqExtras)).toString()
                    clipboard.setText(AnnotatedString(json))
                    onToast("均衡器预设已复制")
                }) {
                    Text("复制预设", color = Ink, fontSize = 13.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp))
                }
                Surface(color = VinylOrange, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f).clickable {
                    val text = clipboard.getText()?.text.orEmpty()
                    val ok = runCatching {
                        val obj = JSONObject(text)
                        val arr = obj.optJSONArray("gains") ?: throw IllegalStateException("no gains")
                        val imported = List(frequencies.size) { i -> arr.optInt(i, 0).coerceIn(-range, range) }
                        if (dsp) onDspEqChange(imported) else onEqChange(imported)
                        val extras = obj.optJSONArray("extras")
                        if (dsp && extras != null) {
                            onEqExtrasChange(List(6) { i -> extras.optInt(i, listOf(100, 0, 0, 0, 0, 0)[i]) })
                        }
                    }.isSuccess
                    onToast(if (ok) "预设已导入" else "剪贴板里没有可导入的预设")
                }) {
                    Text("导入预设", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
                }
            }
        }
    }
    if (dsp) {
        Spacer(Modifier.height(16.dp))
        SectionTitle("音场与动态")
        Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                val extraRows = listOf(
                    Triple(0, "立体声宽度", 0..200),
                    Triple(1, "低域交叉馈送", 0..100),
                    Triple(2, "谐波染色", 0..100),
                    Triple(3, "动态压缩", 0..100),
                    Triple(4, "左右平衡", -100..100),
                    Triple(5, "前级增益", -12..12)
                )
                extraRows.forEach { (index, label, valueRange) ->
                    val defaults = listOf(100, 0, 0, 0, 0, 0)
                    val value = eqExtras.getOrElse(index) { defaults[index] }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.width(92.dp)) {
                            Text(label, color = Ink, fontSize = 13.sp)
                            Text(when (index) {
                                0 -> "声场宽窄"; 1 -> "耳机更自然"; 2 -> "模拟暖感"
                                3 -> "压住大动态"; 4 -> "左右声道"; else -> "整体电平"
                            }, color = Muted, fontSize = 10.sp)
                        }
                        Slider(
                            value = value.toFloat(),
                            onValueChange = { v ->
                                val next = List(6) { eqExtras.getOrElse(it) { defaults[it] } }.toMutableList()
                                next[index] = v.toInt().coerceIn(valueRange.first, valueRange.last)
                                onEqExtrasChange(next)
                            },
                            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = VinylOrange, activeTrackColor = VinylOrange),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            when (index) {
                                0 -> value.toString() + "%"
                                4 -> if (value == 0) "居中" else if (value < 0) "左" + (-value) else "右" + value
                                5 -> (if (value > 0) "+" else "") + value + "dB"
                                else -> value.toString() + "%"
                            },
                            color = Muted, fontSize = 12.sp, modifier = Modifier.width(48.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { onEqExtrasChange(listOf(100, 0, 0, 0, 0, 0)) }) {
                        Text("重置音场", color = VinylOrange)
                    }
                    TextButton(onClick = {
                        val json = JSONObject()
                            .put("preset", effect)
                            .put("gains", JSONArray(gains))
                            .put("extras", JSONArray(eqExtras))
                            .toString()
                        clipboard.setText(AnnotatedString(json))
                        onToast("均衡器预设已复制")
                    }) { Text("复制预设 JSON", color = VinylOrange) }
                }
            }
        }
    } else {
        Spacer(Modifier.height(12.dp))
        Text("立体声宽度、低域交叉馈送、谐波染色和动态压缩在自研 DSP 引擎里可用。",
            color = Muted, fontSize = 12.sp)
    }
}

@Composable
internal fun IosSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val thumbOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(220),
        label = "ios-switch-thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) VinylOrange else SoftBlue,
        animationSpec = tween(220),
        label = "ios-switch-track"
    )
    Box(
        modifier = Modifier.width(48.dp).height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
    ) {
        Surface(
            color = Color.White, shape = CircleShape, shadowElevation = 2.dp,
            modifier = Modifier.size(24.dp).offset(x = thumbOffset, y = 2.dp)
        ) {}
    }
}

@Composable
internal fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                IosSwitch(checked = checked, onCheckedChange = onCheckedChange)
            }
        }
        if (subtitle.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun SettingsSwitchLine(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
        IosSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun LiquidStrengthRow(strength: Int, onChange: (Int) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val labels = listOf("关闭", "弱", "中", "强")
    Box {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { menuOpen = true }
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("底部栏液态玻璃", color = Ink, fontSize = 15.sp)
            }
            Text(labels[strength.coerceIn(0, 3)], color = Muted, fontSize = 13.sp)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
        }
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            ZyDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                labels.forEachIndexed { value, label ->
                    ZyDropdownMenuItem(
                        text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                        trailingIcon = if (strength == value) {
                            { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                        } else null,
                        onClick = { menuOpen = false; onChange(value) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlaybackSettingsContent(
    resumeAfterInterrupt: Boolean,
    keepAlive: Boolean,
    simultaneousPlay: Boolean,
    autoplayOnOpen: Boolean,
    pauseOnHeadsetDisconnect: Boolean = true,
    dataReminder: Boolean = true,
    dataSaver: Boolean = false,
    fadeSec: Int = 0,
    onFadeChange: (Int) -> Unit = {},
    transitionMode: Int = 0,
    onTransitionModeChange: (Int) -> Unit = {},
    zyPro: Boolean = false,
    dynamicCoverEnabled: Boolean = false,
    onDynamicCoverChange: (Boolean) -> Unit = {},
    onChange: (String, Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    var batteryWhitelisted by remember {
        mutableStateOf(
            runCatching {
                (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
                    .isIgnoringBatteryOptimizations(context.packageName)
            }.getOrDefault(false)
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryWhitelisted = runCatching {
                    (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
                        .isIgnoringBatteryOptimizations(context.packageName)
                }.getOrDefault(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    SectionTitle("播放设置")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            SettingsSwitchLine("被打断后自动恢复", resumeAfterInterrupt) { onChange("resume", it) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            SettingsSwitchLine("后台保活", keepAlive) { value ->
                onChange("keepAlive", value)
                if (value) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (!batteryWhitelisted) {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:" + context.packageName)
                                )
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            SettingsSwitchLine("允许与其他应用同时播放", simultaneousPlay) { onChange("simultaneous", it) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            SettingsSwitchLine("打开应用自动播放", autoplayOnOpen) { onChange("autoplay", it) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            SettingsSwitchLine("耳机断连暂停音乐", pauseOnHeadsetDisconnect) { onChange("headset", it) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            SettingsSwitchLine("数据播放提醒", dataReminder) { onChange("dataReminder", it) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            SettingsSwitchLine("数据播放自动省流", dataSaver) { onChange("dataSaver", it) }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            val keepScreenPrefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
            var playerKeepScreenOn by remember {
                mutableStateOf(keepScreenPrefs.getBoolean("player_keep_screen_on", false))
            }
            SettingsSwitchLine("播放页常亮", playerKeepScreenOn) { value ->
                playerKeepScreenOn = value
                keepScreenPrefs.edit().putBoolean("player_keep_screen_on", value).apply()
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            var transitionMenuOpen by remember { mutableStateOf(false) }
            val transitionLabels = listOf("关闭", if (zyPro) "智能过渡" else "智能过渡 · Pro", "淡入淡出")
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { transitionMenuOpen = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("歌曲衔接", color = Ink, fontSize = 15.sp)
                    }
                    Text(transitionLabels[transitionMode.coerceIn(0, 2)], color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    ZyDropdownMenu(expanded = transitionMenuOpen, onDismissRequest = { transitionMenuOpen = false }) {
                        transitionLabels.forEachIndexed { value, label ->
                            ZyDropdownMenuItem(
                                text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                trailingIcon = if (transitionMode == value) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    transitionMenuOpen = false
                                    if (value == 1 && !zyPro) onToast("智能过渡是 Pro 权益，开通 Pro 后可用")
                                    else onTransitionModeChange(value)
                                }
                            )
                        }
                    }
                }
            }
            if (transitionMode == 2) {
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            var fadeMenuOpen by remember { mutableStateOf(false) }
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { fadeMenuOpen = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("切歌淡入淡出", color = Ink, fontSize = 15.sp)
                    }
                    Text(if (fadeSec <= 0) "关闭" else fadeSec.toString() + " 秒", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    ZyDropdownMenu(expanded = fadeMenuOpen, onDismissRequest = { fadeMenuOpen = false }) {
                        listOf(0, 1, 2, 3, 4, 6).forEach { sec ->
                            ZyDropdownMenuItem(
                                text = { Text(if (sec <= 0) "关闭" else sec.toString() + " 秒", color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                trailingIcon = if (fadeSec == sec) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = { fadeMenuOpen = false; onFadeChange(sec) }
                            )
                        }
                    }
                }
            }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        SettingsSwitchLine("动态封面", dynamicCoverEnabled) { onDynamicCoverChange(it) }
    }
    Spacer(Modifier.height(16.dp))
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text("电池优化白名单", color = Ink, fontSize = 16.sp)
            Spacer(Modifier.height(4.dp))
            Text("把 ZYMusic 加入白名单并在系统设置里完全允许后台行为，后台播放更稳定。", color = Muted, fontSize = 12.sp)
            if (batteryWhitelisted) {
                Spacer(Modifier.height(8.dp))
                Text("已加入白名单", color = VinylOrange, fontSize = 13.sp)
            } else {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    runCatching {
                        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                        if (powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                            batteryWhitelisted = true
                        } else {
                            context.startActivity(
                                Intent(
                                    AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:" + context.packageName)
                                )
                            )
                        }
                    }.onFailure {
                        runCatching {
                            context.startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }.onFailure { onToast("无法打开电池优化设置，请到系统设置里手动允许") }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                shape = RoundedCornerShape(24.dp)
            ) { Text("申请加入白名单") }
            }
        }
    }
}

@Composable
internal fun CoverCropDialog(
    bitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var boxSizePx by remember { mutableStateOf(0f) }
    ZyDialog(onDismissRequest = onDismiss) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("裁剪封面", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                Spacer(Modifier.height(6.dp))
                Text("拖动移动、双指缩放，框内为封面范围", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp))
                        .background(Paper)
                        .onSizeChanged { boxSizePx = it.width.toFloat() }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset += pan
                            }
                        }
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer(
                            scaleX = scale, scaleY = scale,
                            translationX = offset.x, translationY = offset.y
                        )
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZyDialogButton("取消", primary = false, modifier = Modifier.weight(1f)) { onDismiss() }
                    ZyDialogButton("确认使用", primary = true, modifier = Modifier.weight(1f)) {
                            val box = if (boxSizePx > 0f) boxSizePx else 1f
                            val baseScale = maxOf(box / bitmap.width, box / bitmap.height)
                            val effective = baseScale * scale
                            val left = (box - bitmap.width * effective) / 2f + offset.x
                            val top = (box - bitmap.height * effective) / 2f + offset.y
                            val sizeInBitmap = (box / effective).toInt().coerceIn(1, minOf(bitmap.width, bitmap.height))
                            val x = (-left / effective).toInt().coerceIn(0, bitmap.width - sizeInBitmap)
                            val y = (-top / effective).toInt().coerceIn(0, bitmap.height - sizeInBitmap)
                            val cropped = Bitmap.createBitmap(bitmap, x, y, sizeInBitmap, sizeInBitmap)
                            onConfirm(Bitmap.createScaledBitmap(cropped, 800, 800, true))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ImageAdjustDialog(
    title: String,
    bitmap: Bitmap,
    onDismiss: () -> Unit,
    onConfirm: (Float, Float, Float) -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    ZyDialog(onDismissRequest = onDismiss) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                Spacer(Modifier.height(6.dp))
                Text("双指缩放、拖动调整位置", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().height(420.dp).clip(RoundedCornerShape(18.dp))
                        .background(Paper)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(0.5f, 4f)
                                offset += pan
                            }
                        }
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer(
                            scaleX = scale, scaleY = scale,
                            translationX = offset.x, translationY = offset.y
                        )
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZyDialogButton("取消", primary = false, modifier = Modifier.weight(1f)) { onDismiss() }
                    ZyDialogButton("确认使用", primary = true, modifier = Modifier.weight(1f)) { onConfirm(scale, offset.x, offset.y) }
                }
            }
        }
    }
}

@Composable
internal fun BeautySettingsContent(
    themeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {},
    floatingBottomBar: Boolean = false,
    onFloatingBottomBarChange: (Boolean) -> Unit = {},
    liquidStrength: Int = 0,
    onLiquidStrengthChange: (Int) -> Unit = {},
    themeColorName: String,
    monetEnabled: Boolean = false,
    onMonetChange: (Boolean) -> Unit = {},
    onThemeColorChange: (String) -> Unit,
    flowBackground: Boolean = true,
    onFlowBackgroundChange: (Boolean) -> Unit = {},
    flowTone: String = "dark",
    onFlowToneChange: (String) -> Unit = {},
    capsuleTint: Boolean = false,
    onCapsuleTintChange: (Boolean) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var splashEnabled by remember { mutableStateOf(prefs.getBoolean("splash_custom_enabled", false)) }
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingKind by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                if (bytes == null || bitmap == null) onToast("这张图片读不出来，换一张试试")
                else {
                    pendingBytes = bytes
                    pendingBitmap = bitmap
                }
            }.onFailure { onToast("读取图片失败：${it.message}") }
        }
    }
    pendingBitmap?.let { bitmap ->
        ImageAdjustDialog(
            title = "预览开屏图片",
            bitmap = bitmap,
            onDismiss = { pendingBitmap = null; pendingBytes = null },
            onConfirm = { scale, offsetX, offsetY ->
                runCatching {
                    pendingBytes?.let { File(context.filesDir, "splash_custom.jpg").writeBytes(it) }
                    prefs.edit().putBoolean("splash_custom_enabled", true)
                        .putFloat("splash_scale", scale)
                        .putFloat("splash_offset_x", offsetX)
                        .putFloat("splash_offset_y", offsetY).apply()
                    splashEnabled = true
                    onToast("开屏图片已生效，下次打开应用时显示")
                }.onFailure { onToast("保存失败：${it.message}") }
                pendingBitmap = null
                pendingBytes = null
            }
        )
    }
    SectionTitle("美观")
    var themeMenuOpen by remember { mutableStateOf(false) }
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { themeMenuOpen = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("明暗切换", color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(
                        when (themeMode) { "dark" -> "暗色"; "light" -> "亮色"; else -> "跟随系统" },
                        color = Muted, fontSize = 13.sp
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp)
                    )
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                ZyDropdownMenu(expanded = themeMenuOpen, onDismissRequest = { themeMenuOpen = false }) {
                    listOf(
                        Triple("system", "跟随系统", Icons.Filled.PhoneAndroid),
                        Triple("light", "亮色", Icons.Filled.LightMode),
                        Triple("dark", "暗色", Icons.Filled.DarkMode)
                    ).forEach { (value, label, icon) ->
                        ZyDropdownMenuItem(
                            text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                            leadingIcon = { Icon(icon, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                            trailingIcon = if (themeMode == value) {
                                { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                            } else null,
                            onClick = {
                                themeMenuOpen = false
                                onThemeModeChange(value)
                            }
                        )
                    }
                }
                }
            }
            var flowToneMenuOpen by remember { mutableStateOf(false) }
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { flowToneMenuOpen = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("流光背景颜色", color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(if (flowTone == "dark") "偏暗" else "偏白", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    ZyDropdownMenu(expanded = flowToneMenuOpen, onDismissRequest = { flowToneMenuOpen = false }) {
                        listOf(Triple("light", "偏白", Icons.Filled.LightMode), Triple("dark", "偏暗", Icons.Filled.DarkMode)).forEach { (value, label, icon) ->
                            ZyDropdownMenuItem(
                                text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(icon, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                trailingIcon = if (flowTone == value) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = { flowToneMenuOpen = false; onFlowToneChange(value) }
                            )
                        }
                    }
                }
            }
            var playlistStyleMenuOpen by remember { mutableStateOf(false) }
            var playlistPageStyle by remember {
                mutableStateOf(prefs.getString("playlist_page_style", "default") ?: "default")
            }
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { playlistStyleMenuOpen = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("歌单页样式", color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(if (playlistPageStyle == "coverflow") "3D Coverflow" else "默认", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    ZyDropdownMenu(expanded = playlistStyleMenuOpen, onDismissRequest = { playlistStyleMenuOpen = false }) {
                        listOf(
                            Triple("default", "默认", Icons.Filled.LibraryMusic),
                            Triple("coverflow", "3D Coverflow · Pro", Icons.Filled.Album)
                        ).forEach { (value, label, icon) ->
                            ZyDropdownMenuItem(
                                text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(icon, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                trailingIcon = if (playlistPageStyle == value) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    playlistStyleMenuOpen = false
                                    if (value == "coverflow" && !prefs.getBoolean("zy_pro", false)) {
                                        onToast("3D Coverflow 是 Pro 权益，开通 Pro 后可用")
                                    } else {
                                        playlistPageStyle = value
                                        prefs.edit().putString("playlist_page_style", value).apply()
                                    }
                                }
                            )
                        }
                    }
                }
            }
            SettingsSwitchLine("悬浮底部栏", floatingBottomBar) { onFloatingBottomBarChange(it) }
            if (floatingBottomBar) LiquidStrengthRow(liquidStrength, onLiquidStrengthChange)
            SettingsSwitchLine("播放界面背景流光", flowBackground) { onFlowBackgroundChange(it) }
            SettingsSwitchLine("音乐胶囊背景取色", capsuleTint) { onCapsuleTintChange(it) }
            SettingsSwitchLine("莫奈取色", monetEnabled) { enabled ->
                onMonetChange(enabled)
                if (enabled && android.os.Build.VERSION.SDK_INT < 31) {
                    onToast("莫奈取色需安卓 12 以上，当前系统回退所选主题色")
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("开启后，悬浮音乐胶囊的背景会取当前专辑图的颜色，柔和显示。", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(16.dp))
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            SettingsEntryRow(Icons.Outlined.Image, "自定义开屏图片", if (splashEnabled) "已启用" else "未启用") {
                pendingKind = "splash"
                picker.launch("image/*")
            }
            if (splashEnabled) {
                SettingsEntryRow(Icons.Outlined.Close, "恢复默认开屏", "") {
                    prefs.edit().putBoolean("splash_custom_enabled", false).apply()
                    splashEnabled = false
                    onToast("已恢复默认开屏")
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("自定义开屏后，打开应用只显示你的图片，不再显示默认图标和文字。", color = Muted, fontSize = 12.sp)
    SectionTitle("主题色")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(
                "blue" to "淡蓝", "mint" to "薄荷", "peach" to "蜜桃",
                "lavender" to "薰衣草", "rose" to "玫瑰", "sky" to "天青"
            ).forEach { (name, label) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = themeColorValue(name),
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp).clickable {
                            onThemeColorChange(name)
                        }
                    ) {
                        if (themeColorName == name) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(label, color = if (themeColorName == name) Ink else Muted, fontSize = 12.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("开启莫奈取色后主题色跟随系统壁纸动态色（需安卓 12 以上），不开启则使用上方所选主题色。", color = Muted, fontSize = 12.sp)
}





@Composable
internal fun OtherSettingsContent(onToast: (String) -> Unit = {}) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    SectionTitle("通用")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            var ipodWheelSound by remember { mutableStateOf(prefs.getBoolean("ipod_wheel_sound", false)) }
            SettingsSwitchLine("iPod 转盘音效", ipodWheelSound) {
                ipodWheelSound = it
                prefs.edit().putBoolean("ipod_wheel_sound", it).apply()
            }
            var ipodWheelVibrate by remember { mutableStateOf(prefs.getBoolean("ipod_wheel_vibrate", false)) }
            SettingsSwitchLine("iPod 转盘震动", ipodWheelVibrate) {
                ipodWheelVibrate = it
                prefs.edit().putBoolean("ipod_wheel_vibrate", it).apply()
            }
        }
    }
    SectionTitle("其他")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            var lyricLibrary by remember { mutableStateOf(prefs.getString("lyric_library", "official") ?: "official") }
            var lyricMenuOpen by remember { mutableStateOf(false) }
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { lyricMenuOpen = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("歌词库", color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(if (lyricLibrary == "amll") "AMLL" else "官方", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    ZyDropdownMenu(expanded = lyricMenuOpen, onDismissRequest = { lyricMenuOpen = false }) {
                        listOf("official" to "官方", "amll" to "AMLL").forEach { (value, label) ->
                            ZyDropdownMenuItem(
                                text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                trailingIcon = if (lyricLibrary == value) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    lyricMenuOpen = false
                                    lyricLibrary = value
                                    prefs.edit().putString("lyric_library", value).apply()
                                }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Paper)
            var recognizePlatform by remember { mutableStateOf(prefs.getString("recognize_platform", "netease") ?: "netease") }
            var recognizeMenuOpen by remember { mutableStateOf(false) }
            val recognizeLabels = listOf(
                "netease" to "网易云", "qq" to "QQ音乐", "kugou" to "酷狗", "shazam" to "Shazam"
            )
            Box {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { recognizeMenuOpen = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("听歌识曲平台", color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(recognizeLabels.firstOrNull { it.first == recognizePlatform }?.second ?: "网易云", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    ZyDropdownMenu(expanded = recognizeMenuOpen, onDismissRequest = { recognizeMenuOpen = false }) {
                        recognizeLabels.forEach { (value, label) ->
                            ZyDropdownMenuItem(
                                text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                trailingIcon = if (recognizePlatform == value) {
                                    { Icon(Icons.Filled.CheckCircle, contentDescription = "已选择", tint = VinylOrange, modifier = Modifier.size(16.dp)) }
                                } else null,
                                onClick = {
                                    recognizeMenuOpen = false
                                    recognizePlatform = value
                                    prefs.edit().putString("recognize_platform", value).apply()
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
internal fun DebugSettingsContent() {
    var debugPage by remember { mutableStateOf("main") }
    val debugContext = LocalContext.current
    val debugScope = rememberCoroutineScope()
    var debugRunning by remember { mutableStateOf(false) }
    var debugResults by remember { mutableStateOf<List<String>>(emptyList()) }
    fun debugLog(line: String) { debugResults = debugResults + line }
    fun debugPrefs() = debugContext.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
    fun debugApplyLogins() {
        val p = debugPrefs()
        Platforms.kugouCookie = p.getString("kugou_cookie", "") ?: ""
        Platforms.kugouConceptCookie = p.getString("kugou_concept_cookie", "") ?: ""
        Platforms.sodaCookie = p.getString("soda_cookie", "") ?: ""
        Platforms.kuwoCookie = p.getString("kuwo_cookie", "") ?: ""
        Bodian.session = p.getString("bodian_session", "") ?: ""
        Huawei.token = p.getString("huawei_session", "") ?: ""
        Huawei.snsUserId = p.getString("huawei_sns", "") ?: ""
        Huawei.loginAtMs = p.getLong("huawei_login_at", 0L)
        Bilibili.loginCookie = p.getString("bilibili_cookie", "") ?: ""
        Migu.token = p.getString("migu_token", "") ?: ""
        Qianqian.token = p.getString("qianqian_token", "") ?: ""
    }
    fun debugLoggedPlatforms(): List<Pair<String, String>> {
        debugApplyLogins()
        val p = debugPrefs()
        val all = listOf(
            "netease" to "网易云", "qq" to "QQ音乐", "kugou" to "酷狗", "kugou_concept" to "酷狗概念版",
            "kuwo" to "酷我", "soda" to "汽水", "bodian" to "波点", "migu" to "咪咕",
            "qianqian" to "千千", "huawei" to "华为", "bilibili" to "哔哩哔哩"
        )
        return all.filter { (key, _) ->
            when (key) {
                "netease" -> (p.getString("netease_cookie", "") ?: "").isNotBlank()
                "qq" -> (p.getString("qq_cookie", "") ?: "").isNotBlank()
                "kugou" -> Platforms.kugouCookie.isNotBlank()
                "kugou_concept" -> Platforms.kugouConceptCookie.isNotBlank()
                "kuwo" -> Platforms.kuwoCookie.isNotBlank()
                "soda" -> Platforms.sodaCookie.isNotBlank()
                "bodian" -> Bodian.session.isNotBlank()
                "migu" -> Migu.token.isNotBlank()
                "qianqian" -> Qianqian.token.isNotBlank()
                "huawei" -> Huawei.token.isNotBlank()
                "bilibili" -> Bilibili.loginCookie.isNotBlank()
                else -> false
            }
        }
    }
    fun debugSearchTrack(platform: String): NeteaseTrack? {
        val p = debugPrefs()
        val keyword = "晴天 周杰伦"
        return runCatching {
            when (platform) {
                "netease" -> Netease.searchSongs(keyword, p.getString("netease_cookie", ""))
                "qq" -> QqMusic.searchSongs(keyword, p.getString("qq_cookie", ""))
                "kugou" -> Platforms.kugouSearch(keyword)
                "kugou_concept" -> Platforms.kugouSearch(keyword, true)
                "kuwo" -> Platforms.kuwoSearch(keyword)
                "soda" -> Platforms.sodaSearch(keyword)
                "bodian" -> Bodian.search(keyword)
                "migu" -> Migu.search(keyword)
                "qianqian" -> Qianqian.search(keyword)
                "huawei" -> Huawei.search(keyword)
                "bilibili" -> Bilibili.searchVideos(keyword)
                else -> emptyList()
            }.firstOrNull()
        }.getOrNull()
    }
    fun debugSpeedOf(url: String): String {
        return runCatching {
            val start = System.currentTimeMillis()
            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("Range", "bytes=0-524287")
            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
            val code = conn.responseCode
            var read = 0L
            conn.inputStream.use { input ->
                val buf = ByteArray(32768)
                while (read < 524288L) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    read += n
                }
            }
            conn.disconnect()
            val ms = (System.currentTimeMillis() - start).coerceAtLeast(1)
            val mbps = read / 1048576.0 * 1000.0 / ms
            "HTTP $code · ${read / 1024}KB/${ms}ms · %.2fMB/s".format(mbps)
        }.getOrElse { "测速失败 ${it.message ?: it.javaClass.simpleName}" }
    }
    fun debugRunSpeed() {
        if (debugRunning) return
        debugRunning = true
        debugResults = emptyList()
        debugScope.launch {
            withContext(Dispatchers.IO) {
                val platforms = debugLoggedPlatforms()
                if (platforms.isEmpty()) debugLog("没有已登录平台")
                for ((key, label) in platforms) {
                    val track = debugSearchTrack(key)
                    if (track == null) {
                        debugLog("$label：搜索无结果，跳过")
                        continue
                    }
                    debugLog("$label：${track.name} - ${track.artists}")
                    val qualities: List<Pair<String, String>> = when (key) {
                        "netease" -> Netease.qualityLevels
                        "qq" -> listOf(
                            "qqmaster" to "臻品母带", "qqhires" to "Hi-Res", "qqflac" to "无损",
                            "qq320" to "极高320", "qq128" to "高品128", "qq96" to "标准96"
                        )
                        else -> listOf("auto" to "自动最高")
                    }
                    for ((quality, qualityLabel) in qualities) {
                        val start = System.currentTimeMillis()
                        val result = runCatching {
                            val p = debugPrefs()
                            when (key) {
                                "netease" -> Netease.fetchSongUrl(track.id, p.getString("netease_cookie", ""), quality)
                                    ?.let { it.first to (Netease.qualityLevels.firstOrNull { q -> q.first == it.second }?.second ?: it.second) }
                                    ?: ("" to "无直链")
                                "qq" -> QqMusic.fetchSongUrl(track.qqMid, track.qqMediaMid, p.getString("qq_cookie", ""), quality)
                                    .let { (it.url ?: "") to it.qualityLabel.ifBlank { it.error } }
                                "kugou" -> Platforms.kugouPlayUrl(track.extraId).let { (it.first ?: "") to it.second }
                                "kugou_concept" -> Platforms.kugouPlayUrl(track.extraId, true).let { (it.first ?: "") to it.second }
                                "kuwo" -> Platforms.kuwoPlayUrl(track.extraId).let { (it.first ?: "") to it.second }
                                "soda" -> Platforms.sodaPlayUrl(track.extraId).let { (it.first ?: "") to it.second }
                                "bodian" -> Bodian.playUrl(track.extraId).let { (it.first ?: "") to it.second }
                                "migu" -> Migu.playUrl(track.extraId).let { (it.first ?: "") to it.second }
                                "qianqian" -> Qianqian.playUrl(track.extraId).let { (it.first ?: "") to it.second }
                                "huawei" -> Huawei.playUrl(track.extraId).let { (it.first ?: "") to it.second }
                                "bilibili" -> Bilibili.playUrl(track.extraId).let { (it.first ?: "") to it.second }
                                else -> "" to "不支持"
                            }
                        }.getOrElse { "" to (it.message ?: it.javaClass.simpleName) }
                        val resolveMs = System.currentTimeMillis() - start
                        if (result.first.isBlank()) {
                            debugLog("  $qualityLabel：无直链（${result.second}）取链${resolveMs}ms")
                        } else {
                            debugLog("  $qualityLabel→${result.second}：取链${resolveMs}ms · ${debugSpeedOf(result.first)}")
                        }
                    }
                }
                debugLog("直连测速完成")
            }
            debugRunning = false
        }
    }
    fun debugUserPlaylists(key: String): List<NeteasePlaylist> {
        val p = debugPrefs()
        return when (key) {
            "netease" -> {
                val cookie = p.getString("netease_cookie", "") ?: ""
                val profile = Netease.fetchProfile(cookie) ?: return emptyList()
                Netease.fetchUserPlaylists(profile.userId, cookie)
            }
            "qq" -> QqMusic.fetchUserPlaylists(p.getString("qq_cookie", "") ?: "")
            "kugou" -> Platforms.kugouUserPlaylists()
            "kugou_concept" -> Platforms.kugouUserPlaylists(true)
            "kuwo" -> Platforms.kuwoUserPlaylists()
            "bodian" -> Bodian.userPlaylists()
            "huawei" -> Huawei.userPlaylists()
            "bilibili" -> Bilibili.fetchFavFolders()
            else -> emptyList()
        }
    }
    fun debugRunPlaylistFetch() {
        if (debugRunning) return
        debugRunning = true
        debugResults = emptyList()
        debugScope.launch {
            withContext(Dispatchers.IO) {
                val platforms = debugLoggedPlatforms()
                if (platforms.isEmpty()) debugLog("没有已登录平台")
                for ((key, label) in platforms) {
                    val start = System.currentTimeMillis()
                    val list = runCatching { debugUserPlaylists(key) }
                    val ms = System.currentTimeMillis() - start
                    list.onSuccess {
                        debugLog("$label：${it.size} 个歌单 · ${ms}ms" + if (it.isNotEmpty()) " · 首个「${it.first().name}」" else "")
                    }.onFailure {
                        debugLog("$label：失败 ${it.message ?: it.javaClass.simpleName} · ${ms}ms")
                    }
                }
                debugLog("歌单获取完成")
            }
            debugRunning = false
        }
    }
    fun debugPlaylistTracks(playlist: NeteasePlaylist): List<NeteaseTrack> {
        val p = debugPrefs()
        return when (playlist.source) {
            "qq" -> QqMusic.fetchPlaylistTracks(playlist.id, p.getString("qq_cookie", ""))
            "kugou", "kugou_concept" -> Platforms.kugouPlaylistTracks(playlist.id, playlist.source == "kugou_concept")
            "bodian" -> Bodian.playlistTracks(playlist.id, playlist.extraId)
            "migu" -> Migu.playlistTracks(playlist.id)
            "qianqian" -> Qianqian.playlistTracks(playlist.id)
            "huawei" -> Huawei.playlistTracks(playlist.extraId)
            "kuwo" -> Platforms.kuwoPlaylistTracks(playlist.id)
            "bilibili" -> Bilibili.fetchFavTracks(playlist.id)
            "soda" -> Platforms.sodaPlaylistTracks(playlist.extraId)
            else -> Netease.fetchPlaylistTracks(playlist.id, p.getString("netease_cookie", "") ?: "")
        }
    }
    fun debugRunPlaylistLoad() {
        if (debugRunning) return
        debugRunning = true
        debugResults = emptyList()
        debugScope.launch {
            withContext(Dispatchers.IO) {
                debugApplyLogins()
                val p = debugPrefs()
                val keyword = "周杰伦"
                val searches: List<Pair<String, () -> List<NeteasePlaylist>>> = listOf(
                    "网易云" to { Netease.searchPlaylists(keyword, p.getString("netease_cookie", "")) },
                    "QQ音乐" to { QqMusic.searchPlaylists(keyword, p.getString("qq_cookie", "")) },
                    "酷狗" to { Platforms.kugouSearchPlaylists(keyword) },
                    "酷狗概念版" to { Platforms.kugouSearchPlaylists(keyword, true) },
                    "酷我" to { Platforms.kuwoSearchPlaylists(keyword) },
                    "汽水" to { Platforms.sodaSearchPlaylists(keyword) },
                    "波点" to { Bodian.searchPlaylists(keyword) },
                    "华为" to { Huawei.searchPlaylists(keyword) }
                )
                for ((label, search) in searches) {
                    val start = System.currentTimeMillis()
                    val playlist = runCatching { search().firstOrNull() }.getOrNull()
                    if (playlist == null) {
                        debugLog("$label：没搜到歌单")
                        continue
                    }
                    val tracks = runCatching { debugPlaylistTracks(playlist) }
                    val ms = System.currentTimeMillis() - start
                    tracks.onSuccess {
                        debugLog("$label：「${playlist.name}」${it.size} 首 · ${ms}ms")
                    }.onFailure {
                        debugLog("$label：「${playlist.name}」加载失败 ${it.message ?: it.javaClass.simpleName} · ${ms}ms")
                    }
                }
                debugLog("歌单加载完成")
            }
            debugRunning = false
        }
    }
    if (debugPage == "main") {
        SectionTitle("调试")
        Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column {
                SettingsEntryRow(Icons.Outlined.Extension, "组件调试", "弹窗") { debugPage = "component" }
                SettingsEntryRow(Icons.Outlined.GraphicEq, "直连测速", "已登录平台全部音质") { debugPage = "speed" }
                SettingsEntryRow(Icons.Outlined.LibraryMusic, "歌单获取", "已登录平台") { debugPage = "playlistFetch" }
                SettingsEntryRow(Icons.Outlined.PlaylistAdd, "歌单加载", "全部平台") { debugPage = "playlistLoad" }
            }
        }
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(40.dp).clickable { debugPage = "main" }) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回调试", tint = Ink, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            when (debugPage) {
                "component" -> "组件调试"
                "speed" -> "直连测速"
                "playlistFetch" -> "歌单获取"
                else -> "歌单加载"
            },
            color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold
        )
    }
    Spacer(Modifier.height(14.dp))
    if (debugPage != "component") {
        ZyDialogButton(
            if (debugRunning) "测试中…" else "开始测试",
            primary = true, modifier = Modifier.fillMaxWidth()
        ) {
            when (debugPage) {
                "speed" -> debugRunSpeed()
                "playlistFetch" -> debugRunPlaylistFetch()
                else -> debugRunPlaylistLoad()
            }
        }
        Spacer(Modifier.height(14.dp))
        if (debugResults.isNotEmpty()) {
            Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    debugResults.forEach { line ->
                        Text(line, color = Ink, fontSize = 13.sp, lineHeight = 19.sp)
                    }
                }
            }
        }
        return
    }
    var dialogKind by remember { mutableStateOf<String?>(null) }
    var inputText by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    SectionTitle("弹窗测试")
    Text("点击按钮显示不同弹窗，用于测试新弹窗样式。", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(14.dp))
    Surface(color = CardBg, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ZyDialogButton("单按钮提示弹窗", primary = true, modifier = Modifier.fillMaxWidth()) { dialogKind = "single" }
            ZyDialogButton("双按钮确认弹窗", primary = false, modifier = Modifier.fillMaxWidth()) { dialogKind = "double" }
            ZyDialogButton("危险操作弹窗", primary = false, modifier = Modifier.fillMaxWidth()) { dialogKind = "danger" }
            ZyDialogButton("输入弹窗", primary = false, modifier = Modifier.fillMaxWidth()) { dialogKind = "input" }
            ZyDialogButton("列表选择弹窗", primary = false, modifier = Modifier.fillMaxWidth()) { dialogKind = "list" }
            ZyDialogButton("加载弹窗", primary = false, modifier = Modifier.fillMaxWidth()) { dialogKind = "loading" }
            Box {
                ZyDialogButton("下拉菜单", primary = false, modifier = Modifier.fillMaxWidth()) { menuOpen = true }
                ZyDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    ZyDropdownMenuItem(
                        text = { Text("刷新歌单", color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                        onClick = { menuOpen = false }
                    )
                    ZyDropdownMenuItem(
                        text = { Text("导入音乐", color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Filled.PlaylistAdd, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                        trailingIcon = { Icon(Icons.Filled.Check, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(16.dp)) },
                        onClick = { menuOpen = false }
                    )
                    ZyDropdownMenuItem(
                        text = { Text("删除歌单", color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                        onClick = { menuOpen = false }
                    )
                }
            }
        }
    }
    when (dialogKind) {
        "single" -> ZyAlertDialog(
            icon = Icons.Outlined.Info,
            title = "单按钮提示",
            confirmText = "知道了",
            onConfirm = { dialogKind = null },
            onDismissRequest = { dialogKind = null }
        ) {
            ZyDialogBodyText("这是单按钮弹窗，图标圆底、标题和正文分层，按钮为实心胶囊。")
        }
        "double" -> ZyAlertDialog(
            icon = Icons.Outlined.LibraryMusic,
            title = "双按钮确认",
            confirmText = "确定",
            dismissText = "取消",
            onConfirm = { dialogKind = null },
            onDismissRequest = { dialogKind = null }
        ) {
            ZyDialogBodyText("这是双按钮弹窗，左边淡色按钮，右边实心按钮。")
        }
        "danger" -> ZyAlertDialog(
            icon = Icons.Outlined.Delete,
            title = "危险操作",
            confirmText = "确认删除",
            dismissText = "取消",
            danger = true,
            iconTint = Color(0xFFE5484D),
            onConfirm = { dialogKind = null },
            onDismissRequest = { dialogKind = null }
        ) {
            ZyDialogBodyText("这是危险操作弹窗，确认按钮为红色。")
        }
        "input" -> ZyAlertDialog(
            icon = Icons.Outlined.Search,
            title = "输入测试",
            confirmText = "确定",
            dismissText = "取消",
            onConfirm = { dialogKind = null },
            onDismissRequest = { dialogKind = null }
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("输入内容", style = searchFieldTextStyle(16.sp)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        "list" -> ZyDialog(onDismissRequest = { dialogKind = null }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZyDialogIcon(Icons.Outlined.GraphicEq)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("列表选择", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text("点任意一项关闭", color = Muted, fontSize = 13.sp)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    listOf("无损音质", "极高音质", "标准音质").forEachIndexed { index, label ->
                        Surface(
                            color = if (index == 0) ChipBg else Color.Transparent,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth().clickable { dialogKind = null }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                if (index == 0) Icon(Icons.Filled.Check, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (index < 2) Spacer(Modifier.height(6.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    ZyDialogButton("取消", primary = false, modifier = Modifier.fillMaxWidth()) { dialogKind = null }
                }
            }
        }
        "loading" -> ZyDialog(onDismissRequest = { dialogKind = null }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = VinylOrange, strokeWidth = 3.dp, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(18.dp))
                    Text("正在加载", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    ZyDialogBodyText("这是加载弹窗，点弹窗外或返回关闭。")
                    Spacer(Modifier.height(22.dp))
                    ZyDialogButton("关闭", primary = true, modifier = Modifier.fillMaxWidth()) { dialogKind = null }
                }
            }
        }
    }
}

@Composable
internal fun AboutSettingsContent(onSpecialThanks: () -> Unit, onDebugUnlocked: () -> Unit = {}, onFeedback: () -> Unit = {}) {
    var iconTapCount by remember { mutableIntStateOf(0) }
    var lastIconTapAt by remember { mutableLongStateOf(0L) }
    val aboutInfoContext = LocalContext.current
    val packageInfo = remember {
        runCatching {
            aboutInfoContext.packageManager.getPackageInfo(aboutInfoContext.packageName, 0)
        }.getOrNull()
    }
    val versionName = packageInfo?.versionName ?: "1.2.0"
    val versionCode = packageInfo?.let {
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else @Suppress("DEPRECATION") it.versionCode.toLong()
    } ?: 0L
    Surface(
        color = CardBg, shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    listOf(VinylOrange.copy(alpha = 0.16f), Color.Transparent)
                )
            )
        ) {
            Icon(
                Icons.Filled.Album, contentDescription = null,
                tint = VinylOrange.copy(alpha = 0.10f),
                modifier = Modifier.size(190.dp).align(Alignment.TopEnd).offset(x = 46.dp, y = (-46).dp)
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon),
                    contentDescription = "ZYMusic 图标",
                    modifier = Modifier.size(104.dp).clip(RoundedCornerShape(28.dp)).clickable {
                        val now = System.currentTimeMillis()
                        iconTapCount = if (now - lastIconTapAt > 2000L) 1 else iconTapCount + 1
                        lastIconTapAt = now
                        if (iconTapCount >= 10) {
                            iconTapCount = 0
                            onDebugUnlocked()
                        }
                    }
                )
                Spacer(Modifier.height(18.dp))
                Text("ZYMusic", color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("用心听歌", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                Surface(color = VinylOrange.copy(alpha = 0.14f), shape = RoundedCornerShape(999.dp)) {
                    Text(
                        "版本 $versionName" + if (versionCode > 0) " · $versionCode" else "",
                        color = VinylOrange, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Text(
        "一款简洁好看的音乐播放器，聚合多平台账号、本地音乐、逐字歌词与流光播放界面。",
        color = Muted, fontSize = 13.sp, lineHeight = 20.sp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
    )
    Spacer(Modifier.height(22.dp))
    val aboutContext = LocalContext.current
    listOf(
        Triple(Icons.Outlined.Language, "官网", "https://zymusic.cv")
    ).forEachIndexed { index, (icon, title, url) ->
        if (index > 0) Spacer(Modifier.height(12.dp))
        Surface(
            color = CardBg, shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().clickable {
                runCatching { aboutContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = VinylOrange, modifier = Modifier.size(23.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.height(3.dp))
                    Text(url.removePrefix("https://"), color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Surface(
        color = CardBg, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().clickable { onFeedback() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Feedback, contentDescription = "问题反馈", tint = VinylOrange, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("问题反馈", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(3.dp))
                Text("遇到问题告诉我们，回复会通知你", color = Muted, fontSize = 13.sp)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
        }
    }
    Spacer(Modifier.height(12.dp))
    Surface(
        color = CardBg, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().clickable { onSpecialThanks() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Favorite, contentDescription = "特别鸣谢", tint = VinylOrange, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("特别鸣谢", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(3.dp))
                Text("感谢为 ZYMusic 付出的人", color = Muted, fontSize = 13.sp)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
        }
    }
    var thanksOpen by remember { mutableStateOf(false) }
    val thanksContext = LocalContext.current
    Spacer(Modifier.height(12.dp))
    Surface(
        color = CardBg, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().clickable { thanksOpen = true }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.LibraryMusic, contentDescription = "致谢", tint = VinylOrange, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("开源项目致谢", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.height(3.dp))
                Text("感谢参考与使用的开源项目", color = Muted, fontSize = 13.sp)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
        }
    }
    if (thanksOpen) {
        ZyDialog(onDismissRequest = { thanksOpen = false }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("致谢", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp).clickable { thanksOpen = false })
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                        listOf(
                            Triple("松果 SONG", "GPL-3.0", "https://github.com/SongTuT666/Songguo-SONG"),
                            Triple("AuraPlayer", "AGPL-3.0", "https://coldp.github.io/Aura.Player/#motion"),
                            Triple("LyricKt", "AGPL-3.0", "https://github.com/Zennmn/LyricKt"),
                            Triple("Bili_Play_Android", "未声明", "https://github.com/soda-rx/Bili_Play_Android"),
                            Triple("otter-music", "未声明", "https://github.com/DJChanahCJD/otter-music"),
                            Triple("yieyu-music-app", "未声明", "https://github.com/Yieyuqwqs/yieyu-music-app"),
                            Triple("CurrentMusicX", "GPL-3.0", "https://github.com/bileizhen/CurrentMusicX"),
                            Triple("QsMusic", "MIT", "https://github.com/Qiersee/QsMusic"),
                            Triple("暮光音乐", "", "")
                        ).forEach { (name, license, url) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().then(
                                    if (url.isBlank()) Modifier else Modifier.clickable {
                                        runCatching { thanksContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                    }
                                ).padding(vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(12.dp))
                                Text(license, color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("音乐内容与账号权益归各音乐平台所有，请遵守各平台服务条款。", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
    Text(
        "ZYMusic · 用心听歌",
        color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

internal data class ThanksPerson(
    val name: String,
    val github: String?,
    val roleLabel: String,
    val role: String,
    val avatarUrl: String,
    val x: Float,
    val y: Float
)

@Composable
internal fun SpecialThanksContent() {
    val people = remember {
        listOf(
            ThanksPerson(
                name = "轻语优芸",
                github = "Xiao-youyu",
                roleLabel = "负责",
                role = "APP 设计/开发/运维",
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=3782426036&s=640",
                x = 130f, y = 150f
            ),
            ThanksPerson(
                name = "Karuha",
                github = null,
                roleLabel = "贡献",
                role = "提交 APP 漏洞",
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=3973245992&s=640",
                x = 235f, y = 255f
            ),
            ThanksPerson(
                name = "不会取名的屑星",
                github = null,
                roleLabel = "贡献",
                role = "软件功能测试",
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=2283851332&s=640",
                x = 105f, y = 410f
            ),
            ThanksPerson(
                name = "是风风呀",
                github = null,
                roleLabel = "贡献",
                role = "APP 宣传/推广",
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=2311764723&s=640",
                x = 285f, y = 500f
            )
        )
    }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var scale by remember { mutableFloatStateOf(1f) }
    var selected by remember { mutableStateOf<ThanksPerson?>(null) }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    Spacer(Modifier.height(14.dp))
    Box(
        modifier = Modifier.fillMaxWidth().height(620.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CardBg.copy(alpha = 0.55f))
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    val oldScale = scale
                    val newScale = (scale * zoom).coerceIn(0.55f, 2.4f)
                    val cx = centroid.x / density
                    val cy = centroid.y / density
                    panX += cx / newScale - cx / oldScale + pan.x / density / newScale
                    panY += cy / newScale - cy / oldScale + pan.y / density / newScale
                    scale = newScale
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val vx = tap.x / density / scale - panX
                    val vy = tap.y / density / scale - panY
                    selected = people.firstOrNull { person ->
                        val dx = vx - person.x
                        val dy = vy - person.y
                        dx * dx + dy * dy <= 52f * 52f
                    }
                }
            }
    ) {
        listOf(180f to 260f, 60f to 430f, 300f to 90f, 430f to 540f, 150f to 580f).forEach { (dx, dy) ->
            Box(
                Modifier
                    .offset(x = ((dx + panX) * scale).dp, y = ((dy + panY) * scale).dp)
                    .size((10f * scale).dp)
                    .clip(CircleShape)
                    .background(VinylOrange.copy(alpha = 0.28f))
            )
        }
        people.forEach { person ->
            val size = 88f * scale
            val centerX = (person.x + panX) * scale
            val centerY = (person.y + panY) * scale
            Box(
                Modifier
                    .offset(x = (centerX - size / 2).dp, y = (centerY - size / 2).dp)
                    .size(size.dp)
                    .clip(CircleShape)
                    .background(ChipBg)
                    .border(3.dp, CardBg, CircleShape)
            ) {
                CoverImage(person.avatarUrl, Modifier.fillMaxSize(), noCache = true)
            }
        }
        Surface(
            color = ChipBg.copy(alpha = 0.9f), shape = RoundedCornerShape(999.dp),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
        ) {
            Text(
                "拖动探索 · 双指缩放 · 点击头像查看",
                color = Muted, fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
    selected?.let { person ->
        ZyDialog(onDismissRequest = { selected = null }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(92.dp).clip(CircleShape).background(ChipBg)
                            .border(3.dp, ChipBg, CircleShape)
                    ) {
                        CoverImage(person.avatarUrl, Modifier.fillMaxSize(), noCache = true)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(person.name, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    if (!person.github.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(person.github, color = Muted, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(20.dp))
                    Surface(color = ChipBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(person.roleLabel, color = VinylOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                person.role, color = Ink, fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    ZyDialogButton("关闭", primary = true, modifier = Modifier.fillMaxWidth()) { selected = null }
                }
            }
        }
    }
}

@Composable
internal fun StatusLyricsSettingsContent(
    enabled: Boolean,
    colorArgb: Int,
    xDp: Float,
    yDp: Float,
    widthDp: Float,
    textSizeSp: Float = 13f,
    onChange: (Boolean, Int, Float, Float, Float, Float) -> Unit,
    onPreview: (Boolean) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(AndroidSettings.canDrawOverlays(context)) }
    LaunchedEffect(Unit) {
        hasPermission = AndroidSettings.canDrawOverlays(context)
        onPreview(true)
    }
    DisposableEffect(Unit) {
        onDispose { onPreview(false) }
    }
    fun requestPermission() {
        runCatching {
            context.startActivity(
                Intent(
                    AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + context.packageName)
                )
            )
        }.onFailure { onToast("打不开系统授权页，请在系统设置里给 ZYMusic 开启悬浮窗权限") }
    }
    SectionTitle("状态栏歌词")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            SettingsSwitchLine("显示状态栏歌词", enabled && hasPermission) { want ->
                hasPermission = AndroidSettings.canDrawOverlays(context)
                if (want && !hasPermission) {
                    onToast("需要悬浮窗权限，授权后回来再打开开关")
                    requestPermission()
                } else {
                    onChange(want, colorArgb, xDp, yDp, widthDp, textSizeSp)
                }
            }
            if (!hasPermission) {
                SettingsEntryRow(Icons.Outlined.Info, "悬浮窗权限", "未授权，点击去授权") { requestPermission() }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("开启后播放时会在状态栏区域悬浮显示当前歌词行，触摸不拦截、不影响状态栏图标点击；暂停或无歌词时自动隐藏。", color = Muted, fontSize = 12.sp)
    SectionTitle("位置与宽度")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
            val screenHeightDp = LocalConfiguration.current.screenHeightDp.toFloat().coerceAtLeast(1f)
            val previewXDp = if (screenWidthDp > screenHeightDp) ((screenWidthDp - widthDp) / 2f).coerceAtLeast(0f) else xDp
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().height(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF20242E))
            ) {
                val previewScale = maxWidth.value / screenWidthDp
                Box(
                    modifier = Modifier
                        .offset(x = (previewXDp * previewScale).dp, y = 9.dp)
                        .width((widthDp * previewScale).dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.5.dp, VinylOrange, RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "状态栏歌词预览",
                        color = Color(colorArgb),
                        fontSize = (textSizeSp * 0.9f).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                Text(
                    "最长宽度 ${widthDp.toInt()}dp",
                    color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 4.dp)
                )
                Text(
                    "屏幕 ${screenWidthDp.toInt()}dp",
                    color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 4.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0, 100, 200, 300).forEach { tick ->
                    Text(tick.toString(), color = Muted, fontSize = 10.sp)
                }
                Text(screenWidthDp.toInt().toString(), color = Muted, fontSize = 10.sp)
            }
            Text("橙框就是歌词在状态栏的显示范围，拖动下面滑杆实时看位置和宽度；歌词超过最长宽度会自动向左滚动。", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("左右", color = Ink, fontSize = 13.sp, modifier = Modifier.width(40.dp))
                Slider(
                    value = xDp, onValueChange = { onChange(enabled, colorArgb, it, yDp, widthDp, textSizeSp) },
                    valueRange = 0f..260f, modifier = Modifier.weight(1f)
                )
                Text(xDp.toInt().toString(), color = Muted, fontSize = 12.sp, modifier = Modifier.width(36.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("上下", color = Ink, fontSize = 13.sp, modifier = Modifier.width(40.dp))
                Slider(
                    value = yDp, onValueChange = { onChange(enabled, colorArgb, xDp, it, widthDp, textSizeSp) },
                    valueRange = 0f..80f, modifier = Modifier.weight(1f)
                )
                Text(yDp.toInt().toString(), color = Muted, fontSize = 12.sp, modifier = Modifier.width(36.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("最长宽度", color = Ink, fontSize = 13.sp, modifier = Modifier.width(64.dp))
                Slider(
                    value = widthDp, onValueChange = { onChange(enabled, colorArgb, xDp, yDp, it, textSizeSp) },
                    valueRange = 100f..360f, modifier = Modifier.weight(1f)
                )
                Text(widthDp.toInt().toString(), color = Muted, fontSize = 12.sp, modifier = Modifier.width(36.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("字号", color = Ink, fontSize = 13.sp, modifier = Modifier.width(64.dp))
                Slider(
                    value = textSizeSp, onValueChange = { onChange(enabled, colorArgb, xDp, yDp, widthDp, it) },
                    valueRange = 10f..20f, modifier = Modifier.weight(1f)
                )
                Text(textSizeSp.toInt().toString(), color = Muted, fontSize = 12.sp, modifier = Modifier.width(36.dp))
            }
            Text("宽度是歌词最长显示宽度，歌词超过这个宽度会自动向左滚动显示后面的部分。在本页开启开关后顶部会显示预览，拖动滑杆实时调整，避开状态栏图标。", color = Muted, fontSize = 12.sp)
        }
    }
    SectionTitle("颜色")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                listOf(
                    android.graphics.Color.WHITE,
                    android.graphics.Color.BLACK,
                    android.graphics.Color.rgb(91, 141, 239),
                    android.graphics.Color.rgb(255, 143, 163),
                    android.graphics.Color.rgb(255, 183, 77),
                    android.graphics.Color.rgb(102, 204, 153),
                    android.graphics.Color.rgb(186, 140, 255)
                ).forEach { color ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = Color(color), shape = CircleShape,
                            border = BorderStroke(1.dp, Muted.copy(alpha = 0.35f)),
                            modifier = Modifier.size(38.dp).clickable {
                                onChange(enabled, color, xDp, yDp, widthDp, textSizeSp)
                            }
                        ) {
                            if (colorArgb == color) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.CheckCircle, contentDescription = "已选择",
                                        tint = if (color == android.graphics.Color.WHITE) VinylOrange else Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            val red = android.graphics.Color.red(colorArgb).toFloat()
            val green = android.graphics.Color.green(colorArgb).toFloat()
            val blue = android.graphics.Color.blue(colorArgb).toFloat()
            listOf(
                Triple("红", red) { v: Float ->
                    onChange(enabled, android.graphics.Color.rgb(v.toInt(), green.toInt(), blue.toInt()), xDp, yDp, widthDp, textSizeSp)
                },
                Triple("绿", green) { v: Float ->
                    onChange(enabled, android.graphics.Color.rgb(red.toInt(), v.toInt(), blue.toInt()), xDp, yDp, widthDp, textSizeSp)
                },
                Triple("蓝", blue) { v: Float ->
                    onChange(enabled, android.graphics.Color.rgb(red.toInt(), green.toInt(), v.toInt()), xDp, yDp, widthDp, textSizeSp)
                }
            ).forEach { (label, value, onValue) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = Ink, fontSize = 13.sp, modifier = Modifier.width(24.dp))
                    Slider(
                        value = value, onValueChange = onValue, valueRange = 0f..255f,
                        modifier = Modifier.weight(1f)
                    )
                    Text(value.toInt().toString(), color = Muted, fontSize = 12.sp, modifier = Modifier.width(36.dp))
                }
            }
            Text("上方色板快速选色，也可以用红绿蓝滑杆自定义颜色，调整实时生效。", color = Muted, fontSize = 12.sp)
        }
    }

}

@Composable
internal fun SourceSettingsContent(
    musicSource: String,
    onMusicSourceChange: (String) -> Unit,
    playSource: String = "official",
    onPlaySourceChange: (String) -> Unit = {},
    neteaseLoggedIn: Boolean,
    qqLoggedIn: Boolean,
    qqNickname: String,
    onQqLoginSuccess: (QqSession) -> Unit,
    onQqLogout: () -> Unit,
    kugouLoggedIn: Boolean = false,
    sodaLoggedIn: Boolean = false,
    kuwoLoggedIn: Boolean = false,
    onKugouLoginSuccess: (String) -> Unit = {},
    onKugouLogout: () -> Unit = {},
    kugouConceptLoggedIn: Boolean = false,
    onKugouConceptLoginSuccess: (String) -> Unit = {},
    onKugouConceptLogout: () -> Unit = {},
    bodianLoggedIn: Boolean = false,
    onBodianLoginSuccess: (String) -> Unit = {},
    onBodianLogout: () -> Unit = {},
    huaweiLoggedIn: Boolean = false,
    onHuaweiLoginSuccess: (String, String) -> Unit = { _, _ -> },
    onHuaweiLogout: () -> Unit = {},
    onKuwoLoginSuccess: (String) -> Unit = {},
    onKuwoLogout: () -> Unit = {},
    onSodaLoginSuccess: (String) -> Unit = {},
    onSodaLogout: () -> Unit = {},
    biliLoggedIn: Boolean = false,
    biliNickname: String = "",
    onBiliLoginSuccess: (String) -> Unit = {},
    onBiliLogout: () -> Unit = {},
    onNeteaseLoginSuccess: (String) -> Unit,
    onNeteaseLogout: () -> Unit = {},
    onToast: (String) -> Unit
) {
    var showNeteaseQr by remember { mutableStateOf(false) }
    var showQqQr by remember { mutableStateOf(false) }
    var showKugouQr by remember { mutableStateOf(false) }
    var showKugouConceptQr by remember { mutableStateOf(false) }
    var showBodianQr by remember { mutableStateOf(false) }
    var showMiguQr by remember { mutableStateOf(false) }
    var showMiguWeb by remember { mutableStateOf(false) }
    var showQianqianWeb by remember { mutableStateOf(false) }
    var loginChoiceTarget by remember { mutableStateOf<String?>(null) }
    var showSodaWeb by remember { mutableStateOf(false) }
    var showKuwoWeb by remember { mutableStateOf(false) }
    var showBiliQr by remember { mutableStateOf(false) }
    var showAppleWeb by remember { mutableStateOf(false) }
    var showYoutubeWeb by remember { mutableStateOf(false) }
    var showSpotifyRisk by remember { mutableStateOf(false) }
    var showHuaweiRisk by remember { mutableStateOf(false) }
    var showHuaweiWeb by remember { mutableStateOf(false) }
    var showSpotifyGuide by remember { mutableStateOf(false) }
    val sourceContext = LocalContext.current
    var appleLoggedIn by remember { mutableStateOf(AppleMusic.loggedIn()) }
    var youtubeLoggedIn by remember { mutableStateOf(YouTubeMusic.loggedIn(sourceContext)) }
    var spotifyLoggedIn by remember { mutableStateOf(Spotify.loggedIn(sourceContext)) }
    var spotifyName by remember { mutableStateOf(Spotify.profileName(sourceContext)) }
    val sourcePrefs = remember { sourceContext.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var miguToken by remember { mutableStateOf(sourcePrefs.getString("migu_token", "") ?: "") }
    var qianqianToken by remember { mutableStateOf(sourcePrefs.getString("qianqian_token", "") ?: "") }
    var tokenTarget by remember { mutableStateOf<String?>(null) }
    Migu.token = miguToken
    Qianqian.token = qianqianToken
    tokenTarget?.let { platform ->
        var input by remember(platform) { mutableStateOf("") }
        ZyAlertDialog(
            icon = Icons.Outlined.Person,
            title = if (platform == "migu") "咪咕音乐登录" else "千千音乐登录",
            confirmText = "保存",
            dismissText = "取消",
            onDismissRequest = { tokenTarget = null },
            onConfirm = {
                val raw = input.trim()
                val value = when (platform) {
                    "migu" -> Regex("pacmtoken=([^;\\s]+)").find(raw)?.groupValues?.get(1) ?: raw
                    else -> {
                        val type = Regex("token_type=([^;\\s]+)").find(raw)?.groupValues?.get(1) ?: "Bearer"
                        val access = Regex("access_token=([^;\\s]+)").find(raw)?.groupValues?.get(1)
                        if (access != null) "$type $access" else raw
                    }
                }
                if (value.isBlank()) {
                    onToast("请先粘贴登录信息")
                } else if (platform == "migu") {
                    miguToken = value; Migu.token = value
                    sourcePrefs.edit().putString("migu_token", value).apply()
                    tokenTarget = null; onToast("咪咕音乐登录信息已保存")
                } else {
                    qianqianToken = value; Qianqian.token = value
                    sourcePrefs.edit().putString("qianqian_token", value).apply()
                    tokenTarget = null; onToast("千千音乐登录信息已保存")
                }
            }
        ) {
            ZyDialogBodyText(
                if (platform == "migu") "在浏览器登录咪咕音乐后，粘贴含 pacmtoken 的 Cookie，或直接粘贴 pacmtoken 值。"
                else "在浏览器登录千千音乐后，粘贴含 access_token 的 Cookie，或直接粘贴 token。"
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4
            )
        }
    }
    var logoutTarget by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    logoutTarget?.let { (platformName, action) ->
        ZyAlertDialog(
            icon = Icons.Outlined.Person,
            title = "退出登录",
            confirmText = "确认退出",
            dismissText = "取消",
            danger = true,
            iconTint = Color(0xFFE5484D),
            onDismissRequest = { logoutTarget = null },
            onConfirm = { logoutTarget = null; action() }
        ) {
            ZyDialogBodyText("确定要退出${platformName}账号吗？")
        }
    }
    loginChoiceTarget?.let { platform ->
        ZyDialog(onDismissRequest = { loginChoiceTarget = null }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        if (platform == "migu") "咪咕音乐登录" else "千千音乐登录",
                        fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink
                    )
                    Spacer(Modifier.height(16.dp))
                    if (platform == "migu") {
                        ZyDialogButton("扫码登录", primary = true, modifier = Modifier.fillMaxWidth()) {
                            loginChoiceTarget = null; showMiguQr = true
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    ZyDialogButton("网页登录", primary = platform != "migu", modifier = Modifier.fillMaxWidth()) {
                        loginChoiceTarget = null
                        if (platform == "migu") showMiguWeb = true else showQianqianWeb = true
                    }
                    Spacer(Modifier.height(10.dp))
                    ZyDialogButton("手动粘贴 token", primary = false, modifier = Modifier.fillMaxWidth()) {
                        loginChoiceTarget = null; tokenTarget = platform
                    }
                    Spacer(Modifier.height(10.dp))
                    ZyDialogButton("取消", primary = false, modifier = Modifier.fillMaxWidth()) {
                        loginChoiceTarget = null
                    }
                }
            }
        }
    }
    if (showMiguQr) {
        MiguQrLoginDialog(
            onDismiss = { showMiguQr = false },
            onSuccess = { value ->
                showMiguQr = false
                miguToken = value; Migu.token = value
                sourcePrefs.edit().putString("migu_token", value).apply()
                onToast("咪咕音乐登录成功")
            },
            onToast = onToast
        )
    }
    if (showMiguWeb) {
        TokenWebLoginDialog(
            title = "咪咕音乐登录",
            startUrl = "https://passport.migu.cn/login?sourceid=204040&apptype=2&forceAuthn=true&isPassive=false&display=wap&relayState=&logintype=3",
            cookieUrls = listOf(
                "https://music.migu.cn", "https://passport.migu.cn",
                "https://c.musicapp.migu.cn", "https://migu.cn"
            ),
            autoClickLogin = false,
            resolve = { cookies, url ->
                val direct = cookies["pacmtoken"]?.takeIf { it.isNotBlank() }
                if (direct != null) direct
                else {
                    val loginToken = Migu.loginTokenFromUrl(url)
                    if (loginToken.isBlank()) null
                    else Migu.exchangeLoginToken(loginToken).takeIf { it.isNotBlank() }
                }
            },
            onDismiss = { showMiguWeb = false },
            onSuccess = { value ->
                showMiguWeb = false
                miguToken = value; Migu.token = value
                sourcePrefs.edit().putString("migu_token", value).apply()
                onToast("咪咕音乐登录成功")
            },
            onToast = onToast
        )
    }
    if (showQianqianWeb) {
        TokenWebLoginDialog(
            title = "千千音乐登录",
            startUrl = "https://music.91q.com/",
            cookieUrls = listOf(
                "https://music.91q.com", "https://91q.com", "https://music.taihe.com"
            ),
            autoClickLogin = true,
            resolve = { cookies, _ ->
                val access = cookies["access_token"]?.takeIf { it.isNotBlank() }
                if (access == null) null
                else (cookies["token_type"]?.takeIf { it.isNotBlank() } ?: "Bearer") + " " + access
            },
            onDismiss = { showQianqianWeb = false },
            onSuccess = { value ->
                showQianqianWeb = false
                qianqianToken = value; Qianqian.token = value
                sourcePrefs.edit().putString("qianqian_token", value).apply()
                onToast("千千音乐登录成功")
            },
            onToast = onToast
        )
    }
    if (showKugouQr) {
        KugouQrLoginDialog(
            concept = false,
            onDismiss = { showKugouQr = false },
            onSuccess = { cookie ->
                showKugouQr = false
                onKugouLoginSuccess(cookie)
            },
            onToast = onToast
        )
    }
    if (showKugouConceptQr) {
        KugouQrLoginDialog(
            concept = true,
            onDismiss = { showKugouConceptQr = false },
            onSuccess = { cookie ->
                showKugouConceptQr = false
                onKugouConceptLoginSuccess(cookie)
            },
            onToast = onToast
        )
    }
    if (showBodianQr) {
        BodianQrLoginDialog(
            onDismiss = { showBodianQr = false },
            onSuccess = { session ->
                showBodianQr = false
                onBodianLoginSuccess(session)
            },
            onToast = onToast
        )
    }
    if (showKuwoWeb) {
        KuwoWebLoginDialog(
            onDismiss = { showKuwoWeb = false },
            onSuccess = { cookie ->
                showKuwoWeb = false
                onKuwoLoginSuccess(cookie)
            },
            onToast = onToast
        )
    }
    if (showSodaWeb) {
        SodaWebLoginDialog(
            onDismiss = { showSodaWeb = false },
            onSuccess = { cookie ->
                showSodaWeb = false
                onSodaLoginSuccess(cookie)
            },
            onToast = onToast
        )
    }
    if (showBiliQr) {
        BiliQrLoginDialog(
            onDismiss = { showBiliQr = false },
            onSuccess = { cookie ->
                showBiliQr = false
                onBiliLoginSuccess(cookie)
            },
            onToast = onToast
        )
    }
    if (showAppleWeb) {
        WebPlatformLoginDialog(
            title = "Apple Music 登录",
            startUrl = "https://music.apple.com/cn/browse",
            cookieUrl = "https://music.apple.com",
            cookieNames = listOf("media-user-token"),
            userAgent = AppleMusic.UA,
            onDismiss = { showAppleWeb = false },
            onSuccess = {
                showAppleWeb = false
                appleLoggedIn = true
                onToast("Apple Music 登录成功")
            }
        )
    }
    if (showYoutubeWeb) {
        WebPlatformLoginDialog(
            title = "YouTube Music 登录",
            startUrl = "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com",
            cookieUrl = "https://music.youtube.com",
            cookieNames = listOf("SAPISID", "__Secure-3PAPISID"),
            userAgent = YouTubeMusic.UA,
            googleLogin = true,
            onDismiss = { showYoutubeWeb = false },
            onSuccess = {
                showYoutubeWeb = false
                YouTubeMusic.confirmLogin(sourceContext)
                youtubeLoggedIn = true
                onToast("YouTube Music 登录成功")
            }
        )
    }
    if (showNeteaseQr) {
        QrLoginDialog(
            onDismiss = { showNeteaseQr = false },
            onSuccess = { cookie ->
                showNeteaseQr = false
                onNeteaseLoginSuccess(cookie)
                onToast("网易云登录成功")
            },
            onToast = onToast
        )
    }
    if (showQqQr) {
        QqQrLoginDialog(
            onDismiss = { showQqQr = false },
            onSuccess = { session ->
                showQqQr = false
                onQqLoginSuccess(session)
            },
            onToast = onToast
        )
    }
    if (showSpotifyRisk) {
        ZyAlertDialog(
            icon = Icons.Outlined.LibraryMusic,
            title = "Spotify 登录风险提示",
            confirmText = "确定",
            dismissText = "取消",
            onDismissRequest = { showSpotifyRisk = false },
            onConfirm = {
                showSpotifyRisk = false
                showSpotifyGuide = true
            }
        ) {
            ZyDialogBodyText(
                "Spotify 官方政策限制与其他音乐服务及歌词整合，个人 Client ID 不代表获得整合或分发授权。" +
                    "继续即表示你自行承担账号与应用被限制的风险。播放需要 Premium 账号，" +
                    "请勿在 Client ID 输入框填写 Client Secret、令牌或密码。"
            )
        }
    }
    if (showSpotifyGuide) {
        SpotifyGuideDialog(
            onDismiss = { showSpotifyGuide = false },
            onSuccess = {
                showSpotifyGuide = false
                spotifyLoggedIn = true
                spotifyName = Spotify.profileName(sourceContext)
                onToast("Spotify 登录成功")
            },
            onToast = onToast
        )
    }
    if (showHuaweiRisk) {
        ZyAlertDialog(
            icon = Icons.Outlined.LibraryMusic,
            title = "华为音乐登录风险提示",
            confirmText = "确定",
            dismissText = "取消",
            onDismissRequest = { showHuaweiRisk = false },
            onConfirm = {
                showHuaweiRisk = false
                showHuaweiWeb = true
            }
        ) {
            ZyDialogBodyText(
                "华为音乐登录使用的是华为音乐官方应用的 client_id，不是为本软件注册的第三方应用，" +
                    "随时可能被华为限制或封禁，登录也可能因此失效。继续即表示你自行承担账号被限制、" +
                    "会员权益受影响等风险。完整播放会员歌曲需要华为账号本身有相应会员权益，" +
                    "会话过期后需要重新登录。请勿在任何输入框填写华为账号密码、令牌或验证码给他人。"
            )
        }
    }
    if (showHuaweiWeb) {
        HuaweiWebLoginDialog(
            onDismiss = { showHuaweiWeb = false },
            onSuccess = { session, sns ->
                showHuaweiWeb = false
                onHuaweiLoginSuccess(session, sns)
            },
            onToast = onToast
        )
    }
    SectionTitle("账号登录")
    val accountRows = listOf(
        Triple("网易云音乐", if (neteaseLoggedIn) "已登录" else "未登录", neteaseLoggedIn),
        Triple("QQ音乐", if (qqLoggedIn) qqNickname.ifBlank { "已登录" } else "未登录", qqLoggedIn),
        Triple("酷狗音乐", if (kugouLoggedIn) "已登录" else "未登录", kugouLoggedIn),
        Triple("酷狗概念版", if (kugouConceptLoggedIn) "已登录" else "未登录", kugouConceptLoggedIn),
        Triple("波点音乐", if (bodianLoggedIn) Bodian.nickname().ifBlank { "已登录" } else "未登录", bodianLoggedIn),
        Triple("咪咕音乐", if (miguToken.isNotBlank()) "已登录" else "未登录", miguToken.isNotBlank()),
        Triple("千千音乐", if (qianqianToken.isNotBlank()) "已登录" else "未登录", qianqianToken.isNotBlank()),
        Triple("华为音乐", if (huaweiLoggedIn) "已登录" else "未登录", huaweiLoggedIn),
        Triple("酷我音乐", if (kuwoLoggedIn) "已登录" else "未登录", kuwoLoggedIn),
        Triple("汽水音乐", if (sodaLoggedIn) "已登录" else "未登录", sodaLoggedIn),
        Triple("哔哩哔哩", if (biliLoggedIn) biliNickname.ifBlank { "已登录" } else "未登录", biliLoggedIn),
        Triple("Apple Music", if (appleLoggedIn) "已登录" else "未登录", appleLoggedIn),
        Triple("YouTube Music", if (youtubeLoggedIn) "已登录" else "未登录", youtubeLoggedIn),
        Triple("Spotify", if (spotifyLoggedIn) spotifyName.ifBlank { "已登录" } else "未登录", spotifyLoggedIn)
    )
    accountRows.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            row.forEach { (name, state, loggedIn) ->
                Surface(
                    color = CardBg, shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).clickable {
                        when (name) {
                            "网易云音乐" -> if (!neteaseLoggedIn) showNeteaseQr = true else logoutTarget = name to onNeteaseLogout
                            "QQ音乐" -> if (!qqLoggedIn) showQqQr = true else logoutTarget = name to onQqLogout
                            "酷狗音乐" -> if (!kugouLoggedIn) showKugouQr = true else logoutTarget = name to onKugouLogout
                            "酷狗概念版" -> if (!kugouConceptLoggedIn) showKugouConceptQr = true else logoutTarget = name to onKugouConceptLogout
                            "波点音乐" -> if (!bodianLoggedIn) showBodianQr = true else logoutTarget = name to onBodianLogout
                            "咪咕音乐" -> if (miguToken.isBlank()) loginChoiceTarget = "migu" else logoutTarget = name to {
                                miguToken = ""; Migu.token = ""
                                sourcePrefs.edit().remove("migu_token").apply()
                            }
                            "千千音乐" -> if (qianqianToken.isBlank()) loginChoiceTarget = "qianqian" else logoutTarget = name to {
                                qianqianToken = ""; Qianqian.token = ""
                                sourcePrefs.edit().remove("qianqian_token").apply()
                            }
                            "华为音乐" -> if (!huaweiLoggedIn) showHuaweiRisk = true else logoutTarget = name to onHuaweiLogout
                            "酷我音乐" -> if (!kuwoLoggedIn) showKuwoWeb = true else logoutTarget = name to onKuwoLogout
                            "汽水音乐" -> if (!sodaLoggedIn) showSodaWeb = true else logoutTarget = name to onSodaLogout
                            "哔哩哔哩" -> if (!biliLoggedIn) showBiliQr = true else logoutTarget = name to onBiliLogout
                            "Apple Music" -> if (!appleLoggedIn) showAppleWeb = true else logoutTarget = name to {
                                AppleMusic.logout(); appleLoggedIn = false
                            }
                            "YouTube Music" -> if (!youtubeLoggedIn) showYoutubeWeb = true else logoutTarget = name to {
                                YouTubeMusic.logout(sourceContext); youtubeLoggedIn = false
                            }
                            else -> if (!spotifyLoggedIn) showSpotifyRisk = true else logoutTarget = name to {
                                Spotify.logout(sourceContext); spotifyLoggedIn = false; spotifyName = ""
                            }
                        }
                    }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(3.dp))
                        Text(state, color = if (loggedIn) VinylOrange else Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(8.dp))
    }
    Spacer(Modifier.height(8.dp))
    Text("点已登录的平台可退出登录。", color = Muted, fontSize = 12.sp)
    SectionTitle("结果返回")
    Text("决定搜索、推荐歌单等结果从哪些平台返回，可多选组合。", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(10.dp))
    val resultOptions = listOf(
        "netease" to "网易云", "qq" to "QQ音乐", "kugou" to "酷狗", "kugou_concept" to "酷狗概念版", "bodian" to "波点音乐",
        "kuwo" to "酷我", "soda" to "汽水音乐", "migu" to "咪咕音乐", "qianqian" to "千千音乐", "huawei" to "华为音乐", "bilibili" to "哔哩哔哩",
        "apple" to "Apple Music", "youtube" to "YouTube", "spotify" to "Spotify", "musicfree" to "MusicFree",
        "both" to "综合"
    )
    resultOptions.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            row.forEach { (value, label) ->
                val selected = if (value == "both") musicSource == "both" else value in resultSources(musicSource)
                Surface(
                    color = CardBg, shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).clickable {
                        if (value == "both") {
                            onMusicSourceChange("both")
                        } else {
                            val current = resultSources(musicSource).toMutableList()
                            if (value in current) {
                                if (current.size == 1) onToast("至少保留一个结果返回平台")
                                else {
                                    current.remove(value)
                                    onMusicSourceChange(encodeResultSources(current))
                                }
                            } else {
                                current.add(value)
                                onMusicSourceChange(encodeResultSources(current))
                            }
                        }
                    }
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(label, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text(if (selected) "已选择" else "未选择", color = if (selected) VinylOrange else Muted, fontSize = 12.sp, maxLines = 1)
                        }
                        if (selected) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "已选择",
                                tint = VinylOrange,
                                modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(18.dp)
                            )
                        }
                    }
                }
            }
            repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(8.dp))
    }
    Text("综合 = 网易云+QQ+酷狗+酷我+汽水合并返回。", color = Muted, fontSize = 12.sp)
    SectionTitle("当前音源")
    Text("决定播放地址从哪里获取，和上面的结果返回互不影响。", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            listOf(
                Triple("official", "官方", "用你登录的账号获取播放地址，拿不到时依次用内置、插件兜底"),
                Triple("plugin", "插件", "优先用你安装的洛雪 / MusicFree 插件获取播放地址，拿不到时依次用官方、内置兜底"),
                Triple("builtin", "内置音源", "优先内置音源（主），拿不到时用内置音源（备），再依次用官方、插件兜底")
            ).forEach { (value, label, description) ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onPlaySourceChange(value) }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, color = Ink, fontSize = 16.sp)
                        Text(description, color = Muted, fontSize = 12.sp)
                    }
                    Icon(
                        if (playSource == value) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (playSource == value) "已选择" else null,
                        tint = if (playSource == value) VinylOrange else Muted
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("实际播放来源会在播放页音质处如实标注。", color = Muted, fontSize = 12.sp)
}
