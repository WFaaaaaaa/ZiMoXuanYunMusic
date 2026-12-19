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
import androidx.compose.material.icons.outlined.LibraryMusic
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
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
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

private var Paper by mutableStateOf(Color(0xFFF7F9FF))
private var VinylOrange by mutableStateOf(Color(0xFF5B8DEF))
private var Ink by mutableStateOf(Color(0xFF1B2340))
private var Muted by mutableStateOf(Color(0xFF8A94B8))
private var CardBg by mutableStateOf(Color(0xFFFFFFFF))
private var OnPrimary by mutableStateOf(Color(0xFFFFFFFF))
private var OnChip by mutableStateOf(Color(0xFF1B2340))
private var OutlineSoft by mutableStateOf(Color(0xFFD7DEEA))
private var IsDarkTheme by mutableStateOf(false)

private fun themeColorValue(name: String): Color = when (name) {
    "mint" -> Color(0xFF3FA98A)
    "peach" -> Color(0xFFE08A6C)
    "lavender" -> Color(0xFF8B7FD4)
    "rose" -> Color(0xFFD46A8A)
    "sky" -> Color(0xFF4FA8C9)
    else -> Color(0xFF5B8DEF)
}

private fun applyAppTheme(dark: Boolean) {
    IsDarkTheme = dark
    if (dark) {
        Paper = Color(0xFF0E1424)
        Ink = Color(0xFFF2F5FF)
        Muted = Color(0xFF9AA7C7)
        CardBg = Color(0xFF1A2338)
        ChipBg = Color(0xFF1E2A44)
        SoftBlue = Color(0xFF2A3D63)
        OnChip = Color(0xFFF2F5FF)
        OutlineSoft = Color(0xFF33415E)
    } else {
        Paper = Color(0xFFF7F9FF)
        Ink = Color(0xFF1B2340)
        Muted = Color(0xFF8A94B8)
        CardBg = Color(0xFFFFFFFF)
        ChipBg = Color(0xFFEAF1FF)
        SoftBlue = Color(0xFFDCE9FF)
        OnChip = Color(0xFF1B2340)
        OutlineSoft = Color(0xFFD7DEEA)
    }
}

@Composable
private fun ZyDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }
        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
                initialScale = 0.84f,
                transformOrigin = TransformOrigin(0.5f, 0.62f)
            ) + fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
            ) { it / 10 },
            exit = scaleOut(tween(160), targetScale = 0.9f) + fadeOut(tween(140))
        ) {
            content()
        }
    }
}

@Composable
private fun ZyDialogSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Surface(
        color = CardBg,
        shape = shape,
        shadowElevation = 0.dp,
        modifier = modifier.border(1.dp, OutlineSoft.copy(alpha = if (IsDarkTheme) 0.5f else 0.65f), shape)
    ) {
        content()
    }
}

@Composable
private fun ZyDialogIcon(icon: ImageVector, tint: Color = VinylOrange) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(ChipBg, SoftBlue)))
            .border(1.dp, VinylOrange.copy(alpha = 0.18f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(25.dp))
    }
}

@Composable
private fun ZyDialogButton(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> ChipBg
        danger -> Color(0xFFE5484D)
        primary -> VinylOrange
        else -> ChipBg
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        shadowElevation = 0.dp,
        modifier = modifier.height(48.dp).clickable(enabled = enabled) { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text,
                color = if (primary && enabled) Color.White else if (enabled) Ink else Muted,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ZyAlertDialog(
    icon: ImageVector,
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    dismissText: String? = null,
    confirmEnabled: Boolean = true,
    danger: Boolean = false,
    iconTint: Color = VinylOrange,
    hero: Boolean = false,
    body: @Composable () -> Unit
) {
    ZyDialog(onDismissRequest = onDismissRequest) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
            if (hero) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(24.dp))
                            .background(if (danger) Color(0xFFE5484D) else VinylOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(title, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    body()
                    Spacer(Modifier.height(22.dp))
                    ZyDialogButton(confirmText, primary = true, modifier = Modifier.fillMaxWidth(), enabled = confirmEnabled, danger = danger) { onConfirm() }
                    if (dismissText != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            dismissText, color = Muted, fontSize = 15.sp,
                            modifier = Modifier.clickable { onDismissRequest() }.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.padding(top = 22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = if (danger) Color(0xFFE5484D) else iconTint, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(title, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(
                            Icons.Filled.Close, contentDescription = "关闭", tint = Muted,
                            modifier = Modifier.size(22.dp).clickable { onDismissRequest() }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) { body() }
                    Spacer(Modifier.height(20.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.copy(alpha = 0.07f)))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (dismissText != null) {
                            Text(
                                dismissText, color = Ink, fontSize = 15.sp,
                                modifier = Modifier.clickable { onDismissRequest() }.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                        Text(
                            confirmText,
                            color = when {
                                !confirmEnabled -> Muted
                                danger -> Color(0xFFE5484D)
                                else -> VinylOrange
                            },
                            fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(enabled = confirmEnabled) { onConfirm() }.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZyDialogBodyText(text: String) {
    Text(text, color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
}

@Composable
private fun ZyDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    offset: androidx.compose.ui.unit.DpOffset = androidx.compose.ui.unit.DpOffset(0.dp, 4.dp),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        shape = RoundedCornerShape(16.dp),
        containerColor = if (IsDarkTheme) Color(0xFF1E2A44) else Color.White,
        tonalElevation = 0.dp,
        shadowElevation = 3.dp,
        modifier = Modifier.padding(8.dp).widthIn(min = 118.dp, max = 184.dp)
    ) {
        Spacer(Modifier.height(2.dp))
        content()
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun ZyDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    leadingIcon: @Composable () -> Unit,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 0.dp).heightIn(min = 34.dp),
        colors = MenuDefaults.itemColors(
            textColor = if (IsDarkTheme) Ink else Color.Black,
            leadingIconColor = if (IsDarkTheme) Ink else Color.Black,
            trailingIconColor = VinylOrange
        ),
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp)
    )
}


data class LocalSong(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val folder: String = "",
    val dateAdded: Long = 0L,
    val coverUrl: String = "",
    val lyricsText: String = "",
    val matchedNeteaseId: Long = 0L
)

data class QueueItem(
    val title: String,
    val artist: String,
    val localUri: Uri? = null,
    val neteaseId: Long? = null,
    val coverUrl: String = "",
    val album: String = "",
    val qqMid: String = "",
    val qqMediaMid: String = "",
    val source: String = "netease",
    val extraId: String = "",
    val lyricsText: String = "",
    val durationMs: Long = 0L
)

data class SavedTrack(
    val title: String,
    val artist: String,
    val neteaseId: Long? = null,
    val localUri: String = "",
    val coverUrl: String = "",
    val album: String = "",
    val qqMid: String = "",
    val qqMediaMid: String = "",
    val source: String = "netease",
    val extraId: String = "",
    val durationMs: Long = 0L
) {
    fun key(): String = when {
        extraId.isNotBlank() -> "$source:$extraId"
        qqMid.isNotBlank() -> "q:$qqMid"
        neteaseId != null -> "n:$neteaseId"
        else -> "l:$localUri:$title"
    }
    fun toQueueItem(): QueueItem = QueueItem(
        title = title,
        artist = artist,
        localUri = localUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) },
        neteaseId = neteaseId,
        coverUrl = coverUrl,
        album = album,
        qqMid = qqMid,
        qqMediaMid = qqMediaMid,
        source = source,
        extraId = extraId,
        durationMs = durationMs
    )
}

private fun NeteaseTrack.toQueueItem(): QueueItem = QueueItem(
    title = name, artist = artists,
    localUri = localUri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) },
    neteaseId = if (source == "netease") id else null,
    coverUrl = coverUrl, album = album,
    qqMid = qqMid, qqMediaMid = qqMediaMid,
    source = source, extraId = extraId, durationMs = durationMs
)

private fun QueueItem.toSavedTrack(): SavedTrack = SavedTrack(
    title = title,
    artist = artist,
    neteaseId = neteaseId,
    localUri = localUri?.toString().orEmpty(),
    coverUrl = coverUrl,
    album = album,
    qqMid = qqMid,
    qqMediaMid = qqMediaMid,
    source = source,
    extraId = extraId,
    durationMs = durationMs
)

private fun loadSavedTracks(prefs: android.content.SharedPreferences, key: String): MutableList<SavedTrack> {
    val raw = prefs.getString(key, "") ?: ""
    if (raw.isBlank()) return mutableListOf()
    return runCatching {
        val arr = JSONArray(raw)
        MutableList(arr.length()) { i ->
            val item = arr.optJSONObject(i) ?: JSONObject()
            SavedTrack(
                title = item.optString("title"),
                artist = item.optString("artist"),
                neteaseId = item.optLong("neteaseId", 0L).takeIf { it > 0 },
                localUri = item.optString("localUri"),
                coverUrl = item.optString("coverUrl"),
                album = item.optString("album"),
                qqMid = item.optString("qqMid"),
                qqMediaMid = item.optString("qqMediaMid"),
                source = item.optString("source").ifBlank { "netease" },
                extraId = item.optString("extraId"),
                durationMs = item.optLong("durationMs")
            )
        }.filter { it.title.isNotBlank() }.toMutableList()
    }.getOrDefault(mutableListOf())
}

private fun saveSavedTracks(prefs: android.content.SharedPreferences, key: String, tracks: List<SavedTrack>) {
    val arr = JSONArray()
    tracks.forEach { track ->
        arr.put(
            JSONObject()
                .put("title", track.title)
                .put("artist", track.artist)
                .put("neteaseId", track.neteaseId ?: 0L)
                .put("localUri", track.localUri)
                .put("coverUrl", track.coverUrl)
                .put("album", track.album)
                .put("qqMid", track.qqMid)
                .put("qqMediaMid", track.qqMediaMid)
                .put("source", track.source)
                .put("extraId", track.extraId)
                .put("durationMs", track.durationMs)
        )
    }
    prefs.edit().putString(key, arr.toString()).apply()
}

private fun loadCollectedPlaylists(prefs: android.content.SharedPreferences, key: String = "collected_playlists"): MutableList<NeteasePlaylist> {
    val raw = prefs.getString(key, "") ?: ""
    if (raw.isBlank()) return mutableListOf()
    return runCatching {
        val arr = JSONArray(raw)
        MutableList(arr.length()) { i ->
            val item = arr.optJSONObject(i) ?: JSONObject()
            NeteasePlaylist(
                id = item.optLong("id"),
                name = item.optString("name"),
                coverUrl = item.optString("coverUrl"),
                trackCount = item.optInt("trackCount"),
                playCount = item.optLong("playCount"),
                source = item.optString("source").ifBlank { "netease" },
                liked = item.optBoolean("liked"),
                extraId = item.optString("extraId")
            )
        }.filter { it.id > 0 && it.name.isNotBlank() }.toMutableList()
    }.getOrDefault(mutableListOf())
}

private fun saveCollectedPlaylists(prefs: android.content.SharedPreferences, playlists: List<NeteasePlaylist>) {
    val arr = JSONArray()
    playlists.forEach { playlist ->
        arr.put(
            JSONObject()
                .put("id", playlist.id)
                .put("name", playlist.name)
                .put("coverUrl", playlist.coverUrl)
                .put("trackCount", playlist.trackCount)
                .put("playCount", playlist.playCount)
                .put("source", playlist.source)
                .put("liked", playlist.liked)
                .put("extraId", playlist.extraId)
        )
    }
    prefs.edit().putString("collected_playlists", arr.toString()).apply()
    UiState.playlistVersion++
}

private fun loadCustomPlaylistNames(prefs: android.content.SharedPreferences): MutableList<String> {
    val raw = prefs.getString("custom_playlist_names", "") ?: ""
    if (raw.isBlank()) return mutableListOf()
    return runCatching {
        val arr = JSONArray(raw)
        MutableList(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }.distinct().toMutableList()
    }.getOrDefault(mutableListOf())
}

private fun saveCustomPlaylistNames(prefs: android.content.SharedPreferences, names: List<String>) {
    val arr = JSONArray()
    names.forEach { arr.put(it) }
    prefs.edit().putString("custom_playlist_names", arr.toString()).apply()
    UiState.playlistVersion++
}

private fun customPlaylistKey(name: String): String = "custom_playlist_tracks_" + name.hashCode().toString()

private fun customPlaylistCoverPath(prefs: android.content.SharedPreferences, name: String): String =
    prefs.getString("custom_playlist_cover_" + name.hashCode().toString(), "") ?: ""

private fun saveCustomPlaylistCover(prefs: android.content.SharedPreferences, name: String, path: String) {
    prefs.edit().putString("custom_playlist_cover_" + name.hashCode().toString(), path).apply()
    UiState.playlistVersion++
}

private fun loadPrefStringSet(prefs: android.content.SharedPreferences, key: String): MutableSet<String> =
    runCatching {
        val arr = JSONArray(prefs.getString(key, "") ?: "")
        MutableList(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }.toMutableSet()
    }.getOrDefault(mutableSetOf())

private fun savePrefStringSet(prefs: android.content.SharedPreferences, key: String, values: Set<String>) {
    val arr = JSONArray()
    values.forEach { arr.put(it) }
    prefs.edit().putString(key, arr.toString()).apply()
    UiState.playlistVersion++
}

private fun loadPrefStringMap(prefs: android.content.SharedPreferences, key: String): MutableMap<String, String> =
    runCatching {
        val obj = JSONObject(prefs.getString(key, "") ?: "")
        val map = mutableMapOf<String, String>()
        obj.keys().forEach { map[it] = obj.optString(it) }
        map
    }.getOrDefault(mutableMapOf())

private fun savePrefStringMap(prefs: android.content.SharedPreferences, key: String, values: Map<String, String>) {
    val obj = JSONObject()
    values.forEach { (k, v) -> obj.put(k, v) }
    prefs.edit().putString(key, obj.toString()).apply()
    UiState.playlistVersion++
}

private fun renameCustomPlaylist(prefs: android.content.SharedPreferences, oldName: String, newName: String): Boolean {
    val names = loadCustomPlaylistNames(prefs)
    if (newName in names) return false
    val index = names.indexOf(oldName)
    if (index < 0) return false
    names[index] = newName
    saveSavedTracks(prefs, customPlaylistKey(newName), loadCustomPlaylistTracks(prefs, oldName))
    val cover = customPlaylistCoverPath(prefs, oldName)
    if (cover.isNotBlank()) saveCustomPlaylistCover(prefs, newName, cover)
    prefs.edit().remove(customPlaylistKey(oldName)).remove("custom_playlist_cover_" + oldName.hashCode().toString()).apply()
    saveCustomPlaylistNames(prefs, names)
    return true
}

private fun loadCustomPlaylistTracks(prefs: android.content.SharedPreferences, name: String): MutableList<SavedTrack> =
    loadSavedTracks(prefs, customPlaylistKey(name))

private fun clearCustomPlaylistData(prefs: android.content.SharedPreferences, name: String) {
    prefs.edit()
        .remove(customPlaylistKey(name))
        .remove("custom_playlist_cover_" + name.hashCode().toString())
        .apply()
}

private fun deleteCustomPlaylist(prefs: android.content.SharedPreferences, name: String) {
    val names = loadCustomPlaylistNames(prefs)
    names.remove(name)
    saveCustomPlaylistNames(prefs, names)
    clearCustomPlaylistData(prefs, name)
    val key = "custom:$name"
    savePrefStringSet(prefs, "pinned_playlists", loadPrefStringSet(prefs, "pinned_playlists") - key)
    savePrefStringSet(prefs, "hidden_playlists", loadPrefStringSet(prefs, "hidden_playlists") - key)
    savePrefStringMap(prefs, "playlist_name_overrides", loadPrefStringMap(prefs, "playlist_name_overrides") - key)
    savePrefStringMap(prefs, "playlist_cover_overrides", loadPrefStringMap(prefs, "playlist_cover_overrides") - key)
    UiState.playlistVersion++
}

private fun addTracksToCustomPlaylist(
    prefs: android.content.SharedPreferences,
    name: String,
    tracks: List<SavedTrack>
): Int {
    val names = loadCustomPlaylistNames(prefs)
    if (name !in names) {
        clearCustomPlaylistData(prefs, name)
        names.add(0, name)
        saveCustomPlaylistNames(prefs, names)
    }
    val existing = loadCustomPlaylistTracks(prefs, name)
    val keys = existing.map { it.key() }.toMutableSet()
    var added = 0
    tracks.forEach { track ->
        if (keys.add(track.key())) {
            existing.add(track)
            added++
        }
    }
    saveSavedTracks(prefs, customPlaylistKey(name), existing)
    UiState.playlistVersion++
    return added
}

fun searchFieldTextStyle(size: androidx.compose.ui.unit.TextUnit): androidx.compose.ui.text.TextStyle =
    androidx.compose.ui.text.TextStyle(
        fontSize = size,
        lineHeight = size * 1.45f,
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
            alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
            trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.None
        )
    )

private fun platformLabel(source: String): String = when (source) {
    "qq" -> "QQ音乐"
    "kugou" -> "酷狗"
    "kuwo" -> "酷我"
    "soda" -> "汽水音乐"
    "bilibili" -> "哔哩哔哩"
    "apple" -> "Apple Music"
    "youtube" -> "YouTube Music"
    "spotify" -> "Spotify"
    "local" -> "本地"
    else -> "网易云"
}

private val resultSourceOrder = listOf(
    "netease", "qq", "kugou", "kuwo", "soda", "bilibili", "apple", "youtube", "spotify"
)
private val combinedResultSources = listOf("netease", "qq", "kugou", "kuwo", "soda")

private fun resultSources(musicSource: String): List<String> {
    if (musicSource == "both" || musicSource == "builtin") return combinedResultSources
    val selected = musicSource.split(",").map { it.trim() }
        .filter { it in resultSourceOrder }.distinct()
    return selected.ifEmpty { listOf("netease") }
}

private fun encodeResultSources(selected: List<String>): String {
    val ordered = resultSourceOrder.filter { it in selected }
    return if (ordered == combinedResultSources) "both" else ordered.joinToString(",")
}

private fun resultSourceLabel(musicSource: String): String {
    if (musicSource == "both" || musicSource == "builtin") return "综合"
    val selected = resultSources(musicSource)
    return when {
        selected.size == 1 -> platformLabel(selected.first())
        selected.size <= 3 -> selected.joinToString("+") { platformLabel(it) }
        else -> selected.take(2).joinToString("+") { platformLabel(it) } + " 等${selected.size}个"
    }
}


@Composable
private fun SelectCircle(selected: Boolean) {
    Box(
        modifier = Modifier.size(22.dp).clip(CircleShape)
            .background(if (selected) Color(0xFFE5484D) else Color.Transparent)
            .border(
                if (selected) 0.dp else 1.5.dp,
                if (selected) Color.Transparent else Muted.copy(alpha = 0.55f),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = "已选", tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

object UiState {
    var multiSelectActive by mutableStateOf(false)
    var playlistVersion by mutableIntStateOf(0)
}

object DownloadManager {
    class Task(
        val id: Long,
        val title: String,
        val artist: String,
        val coverUrl: String,
        val fileName: String
    ) {
        var progress by mutableStateOf(0f)
        var downloadedBytes by mutableStateOf(0L)
        var totalBytes by mutableStateOf(0L)
        var speedBps by mutableStateOf(0L)
        var status by mutableStateOf("等待中")
        @Volatile var paused = false
        @Volatile var cancelled = false
    }

    data class DoneItem(
        val title: String, val artist: String, val coverUrl: String,
        val fileName: String, val uri: String, val sizeBytes: Long, val timeMs: Long
    )

    val tasks = mutableStateListOf<Task>()
    val doneItems = mutableStateListOf<DoneItem>()
    private var nextId = 1L
    private var loaded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        runCatching {
            val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
            val arr = JSONArray(prefs.getString("downloaded_items", "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                doneItems.add(
                    DoneItem(
                        o.optString("title"), o.optString("artist"), o.optString("cover"),
                        o.optString("fileName"), o.optString("uri"),
                        o.optLong("size"), o.optLong("time")
                    )
                )
            }
        }
    }

    private fun persistDone(context: Context) {
        runCatching {
            val arr = JSONArray()
            doneItems.forEach { item ->
                arr.put(
                    JSONObject().put("title", item.title).put("artist", item.artist)
                        .put("cover", item.coverUrl).put("fileName", item.fileName)
                        .put("uri", item.uri).put("size", item.sizeBytes).put("time", item.timeMs)
                )
            }
            context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
                .edit().putString("downloaded_items", arr.toString()).apply()
        }
    }

    private fun toast(context: Context, message: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching { android.widget.Toast.makeText(context.applicationContext, message, android.widget.Toast.LENGTH_SHORT).show() }
        }
    }

    fun enqueue(context: Context, tracks: List<NeteaseTrack>, neteaseCookie: String, qqCookie: String) {
        ensureLoaded(context)
        val downloadable = tracks.filter { it.source !in listOf("apple", "youtube", "spotify") }
        val skipped = tracks.size - downloadable.size
        if (skipped > 0) {
            toast(
                context,
                if (downloadable.isEmpty()) "Apple Music / YouTube Music / Spotify 歌曲不支持下载"
                else "已跳过 $skipped 首不支持下载的网页平台歌曲"
            )
        }
        if (downloadable.isNotEmpty()) {
            toast(context, if (downloadable.size == 1) "开始下载：${downloadable.first().name}" else "开始下载 ${downloadable.size} 首歌曲")
        }
        val appContext = context.applicationContext
        downloadable.forEach { track ->
            val safeName = (track.name + " - " + track.artists)
                .replace(Regex("[\\/:*?\"<>|]"), "_").take(80)
            val task = Task(nextId++, track.name, track.artists, track.coverUrl, safeName)
            tasks.add(task)
            scope.launch { runTask(appContext, task, track, neteaseCookie, qqCookie) }
        }
    }

    fun togglePause(task: Task) {
        task.paused = !task.paused
        task.status = if (task.paused) "已暂停" else "下载中"
    }

    fun cancel(task: Task) {
        task.cancelled = true
        task.paused = false
        task.status = "已取消"
    }

    fun removeDone(context: Context, item: DoneItem, deleteFile: Boolean) {
        doneItems.remove(item)
        if (deleteFile && item.uri.isNotBlank()) {
            runCatching { context.contentResolver.delete(Uri.parse(item.uri), null, null) }
        }
        persistDone(context)
    }

    private suspend fun runTask(
        context: Context, task: Task, track: NeteaseTrack,
        neteaseCookie: String, qqCookie: String
    ) {
        task.status = "获取地址"
        val url = when {
            track.source == "qq" || track.qqMid.isNotBlank() ->
                runCatching { QqMusic.fetchSongUrl(track.qqMid, track.qqMediaMid, qqCookie.ifBlank { null }, "qq320").url }.getOrNull()
            track.source == "bilibili" ->
                runCatching { Bilibili.playUrl(track.extraId).first }.getOrNull()
            track.source == "netease" && track.id > 0 ->
                runCatching { Netease.fetchSongUrl(track.id, neteaseCookie.ifBlank { null }, "exhigh")?.takeIf { it.second != "trial" }?.first }.getOrNull()
            track.source == "kugou" ->
                runCatching { Platforms.kugouPlayUrl(track.extraId).first }.getOrNull()
            track.source == "kuwo" ->
                runCatching { Platforms.kuwoPlayUrl(track.extraId).first }.getOrNull()
            else -> null
        }
        val finalUrl = if (!url.isNullOrBlank()) url else runCatching {
            BuiltinSource.fetchSongUrl(
                track.source,
                if (track.source == "qq") track.qqMid else track.id.toString(),
                track.name, track.artists, track.album, 320
            ).url
        }.getOrNull()
        if (finalUrl.isNullOrBlank()) {
            task.status = "失败：拿不到地址"
            toast(context, "下载失败：${task.title}（拿不到地址）")
            return
        }
        val ext = when {
            track.source == "bilibili" -> "m4a"
            finalUrl.contains(".flac", ignoreCase = true) -> "flac"
            finalUrl.contains(".m4a", ignoreCase = true) -> "m4a"
            else -> "mp3"
        }
        var uri: Uri? = null
        try {
            val conn = java.net.URL(finalUrl).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 60000
            conn.setRequestProperty("Referer", if (track.source == "bilibili") Bilibili.REFERER else "https://music.163.com/")
            if (track.source == "bilibili") conn.setRequestProperty("User-Agent", Bilibili.UA)
            val total = conn.contentLengthLong
            task.totalBytes = if (total > 0) total else 0L
            val resolver = context.contentResolver
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "${task.fileName}.$ext")
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, when (ext) { "flac" -> "audio/flac"; "m4a" -> "audio/mp4"; else -> "audio/mpeg" })
                if (Build.VERSION.SDK_INT >= 29) {
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Music/ZYMusic")
                    put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val collection = if (Build.VERSION.SDK_INT >= 29) {
                android.provider.MediaStore.Audio.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            uri = resolver.insert(collection, values)
            if (uri == null) {
                task.status = "失败：无法创建文件"
                toast(context, "下载失败：${task.title}（无法创建文件）")
                return
            }
            task.status = "下载中"
            var done = 0L
            var windowStart = System.currentTimeMillis()
            var windowBytes = 0L
            conn.inputStream.use { input ->
                resolver.openOutputStream(uri)?.use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (task.cancelled) break
                        while (task.paused && !task.cancelled) delay(200)
                        if (task.cancelled) break
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        windowBytes += read
                        task.downloadedBytes = done
                        if (task.totalBytes > 0) task.progress = (done.toFloat() / task.totalBytes).coerceIn(0f, 1f)
                        val now = System.currentTimeMillis()
                        if (now - windowStart >= 500) {
                            task.speedBps = windowBytes * 1000 / (now - windowStart).coerceAtLeast(1)
                            windowStart = now
                            windowBytes = 0
                        }
                    }
                }
            }
            if (task.cancelled) {
                runCatching { resolver.delete(uri, null, null) }
                task.status = "已取消"
                task.speedBps = 0
                return
            }
            if (done == 0L) {
                runCatching { resolver.delete(uri, null, null) }
                task.status = "失败：文件为空"
                toast(context, "下载失败：${task.title}（文件为空）")
                return
            }
            if (Build.VERSION.SDK_INT >= 29) {
                values.clear()
                values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            task.progress = 1f
            task.speedBps = 0
            task.status = "已完成"
            toast(context, "下载完成：${task.title}")
            withContext(Dispatchers.Main) {
                tasks.remove(task)
                doneItems.add(
                    0,
                    DoneItem(
                        task.title, task.artist, task.coverUrl,
                        "${task.fileName}.$ext", uri.toString(), done, System.currentTimeMillis()
                    )
                )
                persistDone(context)
            }
        } catch (e: Exception) {
            uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
            task.status = if (task.cancelled) "已取消" else "失败：${e.message ?: "网络错误"}"
            if (!task.cancelled) toast(context, "下载失败：${task.title}（${e.message ?: "网络错误"}）")
            task.speedBps = 0
        }
    }
}

object ImageCache {
    private val memory = object : LruCache<String, Bitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private val loadLocks = java.util.concurrent.ConcurrentHashMap<String, Any>()

    fun cached(url: String, large: Boolean = false, small: Boolean = false): Bitmap? =
        memory.get(if (large) url + "#large" else if (small) url + "#small" else url)

    fun load(context: Context, url: String, large: Boolean = false, noCache: Boolean = false, small: Boolean = false): Bitmap? = runCatching {
        if (noCache) {
            val bust = url + (if (url.contains("?")) "&" else "?") + "_t=" + System.currentTimeMillis()
            val conn = java.net.URL(bust).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 10000
            conn.readTimeout = 10000
            conn.useCaches = false
            conn.setRequestProperty("Cache-Control", "no-cache")
            conn.inputStream.use { decodeSampled(it.readBytes(), large, small) }
        } else loadInternal(context, url, large, small)
    }.getOrNull()

    private fun loadInternal(context: Context, url: String, large: Boolean = false, small: Boolean = false): Bitmap? {
        val cacheKey = if (large) url + "#large" else if (small) url + "#small" else url
        memory.get(cacheKey)?.let { return it }
        val lock = loadLocks.computeIfAbsent(cacheKey) { Any() }
        try {
            synchronized(lock) {
                memory.get(cacheKey)?.let { return it }
                return loadInternalLocked(context, url, large, small, cacheKey)
            }
        } finally {
            loadLocks.remove(cacheKey, lock)
        }
    }

    private fun loadInternalLocked(context: Context, url: String, large: Boolean, small: Boolean, cacheKey: String): Bitmap? {
        val dir = File(context.cacheDir, "image_cache").apply { mkdirs() }
        val name = MessageDigest.getInstance("MD5").digest(cacheKey.toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val file = File(dir, name)
        val bitmap = if (url.startsWith("/") && File(url).exists()) {
            decodeSampled(File(url).readBytes(), large, small)
        } else if (file.exists() && file.length() > 0) {
            decodeSampled(file.readBytes(), large, small)
        } else {
            runCatching {
                val conn = java.net.URL(thumbnailUrl(url, large, small)).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("Referer", "https://music.163.com/")
                conn.inputStream.use { input ->
                    val bytes = input.readBytes()
                    runCatching { file.writeBytes(bytes) }
                    decodeSampled(bytes, large, small)
                }
            }.getOrNull()
        }
        if (bitmap != null) memory.put(cacheKey, bitmap)
        return bitmap
    }

    private fun thumbnailUrl(url: String, large: Boolean = false, small: Boolean = false): String {
        if (url.contains("music.126.net")) {
            val base = url.substringBefore("?param=").substringBefore("&param=")
            val size = if (large) "1000y1000" else if (small) "200y200" else "400y400"
            return base + if (base.contains("?")) "&param=$size" else "?param=$size"
        }
        if (url.contains("y.gtimg.cn")) {
            if (large) return url.replace(Regex("R[0-9]+x[0-9]+"), "R800x800")
            if (small) return url.replace(Regex("R[0-9]+x[0-9]+"), "R150x150")
        }
        return url
    }

    private fun decodeSampled(bytes: ByteArray, large: Boolean = false, small: Boolean = false): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxSide = if (large) 1280 else if (small) 256 else 640
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    fun cacheSizeBytes(context: Context): Long {
        val dir = File(context.cacheDir, "image_cache")
        return dir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clear(context: Context) {
        memory.evictAll()
        File(context.cacheDir, "image_cache").listFiles()?.forEach { it.delete() }
    }
}

object StatusLyricsStore {
    @Volatile var lines: List<Netease.LyricLine> = emptyList()
    @Volatile var key: String = ""
}

object StatusBarLyricsOverlay {
    private var textView: android.widget.TextView? = null
    private var params: android.view.WindowManager.LayoutParams? = null
    private var currentText: String = ""
    private var currentWidthPx: Int = 0
    private var currentTextSizeSp: Float = 13f
    private var currentColorArgb: Int = Int.MIN_VALUE
    private var currentXDp: Float = Float.NaN
    private var currentYDp: Float = Float.NaN
    private var scrollOffsetPx = 0f
    private var scrollMaxPx = 0
    private var scrollStartNanos = 0L
    private var scrollResetAtNanos = 0L
    private var scrollCallbackPosted = false
    private val scrollCallback = object : android.view.Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            scrollCallbackPosted = false
            val view = textView ?: return
            if (scrollMaxPx <= 0) return
            if (scrollResetAtNanos > 0L) {
                if (frameTimeNanos >= scrollResetAtNanos) {
                    scrollResetAtNanos = 0L
                    scrollOffsetPx = 0f
                    scrollStartNanos = frameTimeNanos + 1_200_000_000L
                    view.scrollTo(0, 0)
                }
            } else if (frameTimeNanos >= scrollStartNanos) {
                val elapsedSeconds = (frameTimeNanos - scrollStartNanos) / 1_000_000_000f
                scrollOffsetPx = elapsedSeconds * 67f
                if (scrollOffsetPx >= scrollMaxPx) {
                    scrollOffsetPx = scrollMaxPx.toFloat()
                    scrollResetAtNanos = frameTimeNanos + 900_000_000L
                }
                view.scrollTo(scrollOffsetPx.toInt(), 0)
            }
            postScrollCallback()
        }
    }

    private fun postScrollCallback() {
        if (!scrollCallbackPosted && scrollMaxPx > 0) {
            scrollCallbackPosted = true
            android.view.Choreographer.getInstance().postFrameCallback(scrollCallback)
        }
    }

    private fun stopScroll() {
        android.view.Choreographer.getInstance().removeFrameCallback(scrollCallback)
        scrollCallbackPosted = false
        scrollOffsetPx = 0f
        scrollMaxPx = 0
        scrollStartNanos = 0L
        scrollResetAtNanos = 0L
        textView?.scrollTo(0, 0)
    }

    fun show(context: Context, text: String, colorArgb: Int, xDp: Float, yDp: Float, widthDp: Float, textSizeSp: Float = 13f) {
        if (!AndroidSettings.canDrawOverlays(context)) return
        val density = context.resources.displayMetrics.density
        val widthPx = (widthDp * density).toInt().coerceAtLeast(1)
        val existing = textView
        if (existing != null && existing.parent != null && text == currentText && widthPx == currentWidthPx &&
            textSizeSp == currentTextSizeSp && colorArgb == currentColorArgb && xDp == currentXDp && yDp == currentYDp
        ) return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
        val view = existing ?: android.widget.TextView(context.applicationContext).apply {
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            maxLines = 1
            setSingleLine(true)
            setHorizontallyScrolling(true)
            ellipsize = null
            gravity = android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.argb(160, 0, 0, 0))
            setPadding((8 * density).toInt(), (2 * density).toInt(), (8 * density).toInt(), (2 * density).toInt())
        }.also { textView = it }
        val textChanged = text != currentText
        val widthChanged = widthPx != currentWidthPx
        val sizeChanged = textSizeSp != currentTextSizeSp
        if (sizeChanged) {
            currentTextSizeSp = textSizeSp
            view.textSize = textSizeSp
        }
        if (textChanged) {
            currentText = text
            view.text = text
        }
        if (colorArgb != currentColorArgb) {
            currentColorArgb = colorArgb
            view.setTextColor(colorArgb)
        }
        if (textChanged || widthChanged || sizeChanged) {
            val measuredTextPx = view.paint.measureText(text)
            val availableTextPx = widthPx - view.paddingLeft - view.paddingRight
            view.gravity = if (measuredTextPx > availableTextPx) {
                android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            } else {
                android.view.Gravity.CENTER
            }
        }
        val lp = params ?: android.view.WindowManager.LayoutParams(
            widthPx,
            android.view.WindowManager.LayoutParams.WRAP_CONTENT,
            android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            android.graphics.PixelFormat.TRANSLUCENT
        ).also { params = it }
        lp.width = widthPx
        lp.gravity = android.view.Gravity.TOP or android.view.Gravity.START
        lp.x = (xDp * density).toInt()
        lp.y = (yDp * density).toInt()
        currentXDp = xDp
        currentYDp = yDp
        runCatching {
            if (view.parent == null) wm.addView(view, lp) else wm.updateViewLayout(view, lp)
        }
        if (textChanged || widthChanged || sizeChanged) {
            currentWidthPx = widthPx
            stopScroll()
            val textWidthPx = view.paint.measureText(text).toInt()
            val availablePx = widthPx - view.paddingLeft - view.paddingRight
            scrollMaxPx = (textWidthPx - availablePx).coerceAtLeast(0)
            if (scrollMaxPx > 0) {
                scrollStartNanos = System.nanoTime() + 1_200_000_000L
                postScrollCallback()
            }
        }
    }

    fun hide(context: Context) {
        stopScroll()
        currentText = ""
        currentWidthPx = 0
        currentTextSizeSp = 13f
        currentColorArgb = Int.MIN_VALUE
        currentXDp = Float.NaN
        currentYDp = Float.NaN
        val view = textView ?: return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
        runCatching { if (view.parent != null) wm.removeView(view) }
    }
}

fun isMobileDataNetwork(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) &&
        !caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
}.getOrDefault(false)

fun isWifiNetwork(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
}.getOrDefault(false)

class PlayerEngine {
    private var player: ExoPlayer? = null
    var queue: List<QueueItem> = emptyList()
    var index: Int = -1
    var queueVersion by mutableIntStateOf(0)

    fun moveQueue(from: Int, to: Int) {
        if (from !in queue.indices || to !in queue.indices || from == to) return
        val items = queue.toMutableList()
        val item = items.removeAt(from)
        items.add(to, item)
        queue = items
        index = when {
            index == from -> to
            from < index && to >= index -> index - 1
            from > index && to <= index -> index + 1
            else -> index
        }
        queueVersion++
    }

    fun removeQueue(i: Int) {
        if (i !in queue.indices) return
        val wasCurrent = i == index
        queue = queue.toMutableList().also { it.removeAt(i) }
        queueVersion++
        when {
            queue.isEmpty() -> {
                index = -1
                WebPlayer.stop()
                webSource = ""
                runCatching { player?.pause() }
                playing = false
                currentTitle = ""
                currentArtist = ""
                currentCover = ""
                updateMediaService()
            }
            i < index -> index--
            wasCurrent -> playAt(i.coerceAtMost(queue.lastIndex))
        }
    }
    var playing by mutableStateOf(false)
    var currentTitle by mutableStateOf("")
    var currentArtist by mutableStateOf("")
    var currentCover by mutableStateOf("")
    var currentAlbum by mutableStateOf("")
    var currentNeteaseId by mutableStateOf<Long?>(null)
    var currentQqMid by mutableStateOf("")
    var qualityLabel by mutableStateOf("")
    var sleepTimerMinutes by mutableIntStateOf(0)
    var sleepTimerEndMs by mutableLongStateOf(0L)
    private var sleepTimerJob: Job? = null
    fun sleepTimerRemainingMinutes(): Int {
        if (sleepTimerEndMs <= 0L) return 0
        val remainMs = sleepTimerEndMs - System.currentTimeMillis()
        if (remainMs <= 0L) return 0
        return ((remainMs + 59_999L) / 60_000L).toInt()
    }
    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerMinutes = minutes
        if (minutes <= 0) { sleepTimerEndMs = 0L; return }
        sleepTimerEndMs = System.currentTimeMillis() + minutes * 60_000L
        sleepTimerJob = scope?.launch {
            delay(minutes * 60_000L)
            if (webSource.isNotBlank()) WebPlayer.pause() else runCatching { player?.pause() }
            playing = false
            sleepTimerMinutes = 0
            sleepTimerEndMs = 0L
            updateMediaService()
        }
    }
    var shuffle by mutableStateOf(false)
    var repeatOne by mutableStateOf(false)
    private var started = false
    private var pendingSoda: SodaStream? = null
    var webSource: String = ""
        private set
    private var pendingBiliUrl: String? = null
    private var attemptId = 0
    private var attemptStartedAt = 0L
    private var attemptRequestedAt = 0L
    private var attemptItem: QueueItem? = null
    private var attemptResumeMs = 0L
    private var attemptBuiltin: BuiltinPlayResult? = null
    private val attemptTried = mutableSetOf<String>()
    private var fallbackInProgress = false
    private var pendingError: String? = null
    private var failureReported = false
    var positionMs by mutableLongStateOf(0L)
    var durationMs by mutableLongStateOf(0L)
    var onNeedUrl: (suspend (Long) -> Pair<String, String>?)? = null
    var onNeedQqUrl: (suspend (String, String) -> QqPlayResult?)? = null
    var playSource: String = "official"
    var onNeedPluginUrl: (suspend (QueueItem) -> LxPlayResult?)? = null
    var resumeAfterInterrupt: Boolean = true
    var simultaneousPlay: Boolean = false
    var keepAlive: Boolean = false
    var pauseOnHeadsetDisconnect: Boolean = true
    var dataReminder: Boolean = true
    var dataSaver: Boolean = false
    private var startedAttempt: Int = -1
    var manualQualityOverride: Boolean = false
    var dataReminderSignal by mutableIntStateOf(0)
    private var dataReminded = false
    private var networkCallbackRegistered = false
    private var wasMobileData = false
    private val networkCallback = object : android.net.ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: android.net.Network) { checkMobileDataSwitch() }
        override fun onLost(network: android.net.Network) { checkMobileDataSwitch() }
        override fun onCapabilitiesChanged(network: android.net.Network, caps: android.net.NetworkCapabilities) { checkMobileDataSwitch() }
    }
    private fun checkMobileDataSwitch() {
        val ctx = runCatching { AppContextHolder.context }.getOrNull() ?: return
        val mobile = isMobileDataNetwork(ctx)
        if (!mobile) {
            wasMobileData = false
            dataReminded = false
            manualQualityOverride = false
            return
        }
        val switched = !wasMobileData
        wasMobileData = true
        val item = queue.getOrNull(index)
        val isPlayingNow = playing || runCatching { player?.isPlaying == true }.getOrDefault(false)
        if (switched && isPlayingNow && item != null && item.localUri == null) {
            remindMobileData(ctx)
        }
    }
    private fun checkResumeMobileData() {
        val ctx = runCatching { AppContextHolder.context }.getOrNull() ?: return
        val item = queue.getOrNull(index)
        if (item != null && item.localUri == null && isMobileDataNetwork(ctx)) {
            wasMobileData = true
            remindMobileData(ctx)
        }
    }
    private fun remindMobileData(ctx: Context) {
        if (!dataReminder || dataReminded) return
        dataReminded = true
        dataReminderSignal++
        runCatching {
            val manager = ctx.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= 26) {
                manager.createNotificationChannel(
                    android.app.NotificationChannel("data_reminder", "数据播放提醒", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val notification = android.app.Notification.Builder(ctx, "data_reminder")
                .setSmallIcon(R.drawable.app_icon)
                .setContentTitle("正在使用移动数据播放")
                .setContentText("当前未连接 Wi-Fi，播放音乐会消耗移动数据流量")
                .setAutoCancel(true)
                .build()
            manager.notify(2001, notification)
        }
    }
    private var noisyReceiverRegistered = false
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY &&
                pauseOnHeadsetDisconnect && (player?.isPlaying == true || (webSource.isNotBlank() && playing))
            ) {
                pausedByInterrupt = false
                if (webSource.isNotBlank()) WebPlayer.pause() else runCatching { player?.pause() }
                playing = false
                updateMediaService()
            }
        }
    }
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var pausedByInterrupt = false
    private var ducked = false
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS -> {
                if (player?.isPlaying == true || (webSource.isNotBlank() && playing)) {
                    if (resumeAfterInterrupt && change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                        pausedByInterrupt = true
                    }
                    if (webSource.isNotBlank()) WebPlayer.pause() else runCatching { player?.pause() }
                    playing = false
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (resumeAfterInterrupt) {
                    if (player?.isPlaying == true || (webSource.isNotBlank() && playing)) {
                        pausedByInterrupt = true
                        if (webSource.isNotBlank()) WebPlayer.pause() else runCatching { player?.pause() }
                        playing = false
                    }
                } else {
                    ducked = true
                    runCatching { player?.volume = 0.2f }
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (ducked) {
                    ducked = false
                    runCatching { player?.volume = 1f }
                }
                if (pausedByInterrupt && resumeAfterInterrupt) {
                    pausedByInterrupt = false
                    runCatching {
                        checkResumeMobileData()
                        val item = queue.getOrNull(index)
                        if (webSource.isNotBlank() && item != null) {
                            WebPlayer.resume(AppContextHolder.context, webSource, item.extraId, positionMs)
                        } else {
                            player?.play()
                        }
                        playing = true
                        started = true
                    }
                }
            }
        }
    }

    private fun requestFocus() {
        if (simultaneousPlay) return
        val ctx = runCatching { AppContextHolder.context }.getOrNull() ?: return
        val am = audioManager ?: (ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager).also { audioManager = it }
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(focusListener)
            .setWillPauseWhenDucked(resumeAfterInterrupt)
            .build()
        focusRequest = request
        runCatching { am.requestAudioFocus(request) }
    }

    fun updateMediaService() {
        val ctx = runCatching { AppContextHolder.context }.getOrNull() ?: return
        MusicWidget.update(ctx, currentTitle, currentArtist, currentCover, playing)
        if (currentTitle.isBlank()) return
        runCatching {
            val intent = Intent(ctx, PlaybackService::class.java)
                .setAction(PlaybackService.ACTION_UPDATE)
                .putExtra("title", currentTitle)
                .putExtra("artist", currentArtist)
                .putExtra("album", currentAlbum)
                .putExtra("cover", currentCover)
                .putExtra("playing", playing)
                .putExtra("position", positionMs)
                .putExtra("duration", durationMs)
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(intent) else ctx.startService(intent)
        }
    }
    var onError: ((String) -> Unit)? = null
    var onTrackStarted: ((QueueItem) -> Unit)? = null
    var effectPreset: String = "original"
    var eqMode: String = "system"
    var dspEqGains: List<Int> = List(10) { 0 }
    var dspExtras: List<Int> = listOf(100, 0, 0, 0, 0, 0)
    var fadeSec: Int = 0
    private var fadeJob: kotlinx.coroutines.Job? = null
    private var attemptOfficialUrl: String? = null
    private var attemptPreviewChecked: Boolean = false
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var scope: kotlinx.coroutines.CoroutineScope? = null

    fun attach(scope: kotlinx.coroutines.CoroutineScope) {
        this.scope = scope
        WebPlayer.onState = { paused, pos, dur ->
            if (webSource.isNotBlank()) {
                positionMs = pos.coerceAtLeast(0)
                if (dur > 0) durationMs = dur
                playing = !paused
                if (!paused) {
                    started = true
                    pendingError = null
                }
            }
        }
        WebPlayer.onError = { message ->
            if (webSource.isNotBlank()) {
                playing = false
                onError?.invoke(message)
                updateMediaService()
            }
        }
        WebPlayer.onEnded = {
            if (webSource.isNotBlank()) {
                if (repeatOne) playAt(index) else next()
            }
        }
        PlaybackService.commandHandler = { action, seekPos ->
            scope.launch(Dispatchers.Main) {
                when (action) {
                    PlaybackService.ACTION_PLAY -> if (!playing) toggle()
                    PlaybackService.ACTION_PAUSE -> if (playing) toggle()
                    PlaybackService.ACTION_TOGGLE -> toggle()
                    PlaybackService.ACTION_NEXT -> next()
                    PlaybackService.ACTION_PREV -> previous()
                    PlaybackService.ACTION_SEEK -> { seekTo(seekPos); updateMediaService() }
                }
            }
        }
        if (!networkCallbackRegistered) {
            runCatching {
                val ctx = AppContextHolder.context
                wasMobileData = isMobileDataNetwork(ctx)
                val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                cm.registerDefaultNetworkCallback(networkCallback)
                networkCallbackRegistered = true
            }
        }
        if (!noisyReceiverRegistered) {
            runCatching {
                AppContextHolder.context.registerReceiver(
                    noisyReceiver,
                    IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                )
                noisyReceiverRegistered = true
            }
        }
        scope.launch {
            while (true) {
                val p = player
                if (p != null && webSource.isBlank()) {
                    runCatching {
                        positionMs = p.currentPosition
                        durationMs = p.duration.coerceAtLeast(0)
                        playing = p.isPlaying
                        if (p.isPlaying && !attemptPreviewChecked && attemptOfficialUrl != null &&
                            attemptBuiltin == null && durationMs in 5000..32000 &&
                            (attemptItem?.durationMs ?: 0L) > 45000L &&
                            durationMs < (attemptItem?.durationMs ?: Long.MAX_VALUE) * 3 / 5 &&
                            "builtin" !in attemptTried && attemptItem?.localUri == null
                        ) {
                            attemptPreviewChecked = true
                            started = false
                            failureReported = false
                            handlePlaybackFailure(attemptId)
                        } else if (p.isPlaying && fadeSec > 0 && fadeJob?.isActive != true && !ducked && durationMs > 0) {
                            val fadeMs = minOf(fadeSec * 1000L, (durationMs / 2).coerceAtLeast(1L))
                            val remaining = (durationMs - positionMs).coerceAtLeast(0)
                            val target = when {
                                remaining in 1..fadeMs && positionMs >= fadeMs / 2 -> (remaining.toFloat() / fadeMs).coerceIn(0.08f, 1f)
                                positionMs in 0 until (fadeMs / 2) -> (positionMs.toFloat() / (fadeMs / 2f)).coerceIn(0.25f, 1f)
                                remaining in 1..fadeMs -> (remaining.toFloat() / fadeMs).coerceIn(0.08f, 1f)
                                else -> 1f
                            }
                            if (kotlin.math.abs(p.volume - target) > 0.03f) p.volume = target
                        }
                    }
                }
                delay(50)
            }
        }
    }

    fun playQueue(items: List<QueueItem>, startIndex: Int) {
        queue = items
        playAt(startIndex)
    }

    fun enqueueNext(items: List<QueueItem>) {
        if (items.isEmpty()) return
        if (queue.isEmpty() || index !in queue.indices) {
            queue = items
            index = 0
            queueVersion++
            return
        }
        val list = queue.toMutableList()
        list.addAll(index + 1, items)
        queue = list
        queueVersion++
    }

    fun enqueueEnd(items: List<QueueItem>) {
        if (items.isEmpty()) return
        if (queue.isEmpty()) {
            queue = items
            index = 0
        } else {
            queue = queue + items
        }
        queueVersion++
    }

    fun restore(
        items: List<QueueItem>,
        startIndex: Int,
        position: Long,
        duration: Long,
        quality: String,
        shuffleMode: Boolean,
        repeatMode: Boolean
    ) {
        if (items.isEmpty() || startIndex !in items.indices) return
        queue = items
        index = startIndex
        val item = items[startIndex]
        currentTitle = item.title
        currentArtist = item.artist
        currentCover = item.coverUrl
        currentAlbum = item.album
        currentNeteaseId = item.neteaseId
        currentQqMid = item.qqMid
        positionMs = position.coerceAtLeast(0)
        durationMs = duration.coerceAtLeast(0)
        qualityLabel = quality
        shuffle = shuffleMode
        repeatOne = repeatMode
        playing = false
        started = false
    }

    private fun beginAttempt(item: QueueItem? = null, resumePositionMs: Long = 0L): Int {
        attemptId++
        val attempt = attemptId
        attemptStartedAt = 0L
        attemptRequestedAt = System.currentTimeMillis()
        attemptItem = item
        attemptResumeMs = resumePositionMs
        attemptBuiltin = null
        attemptOfficialUrl = null
        attemptPreviewChecked = false
        attemptTried.clear()
        fallbackInProgress = false
        pendingError = null
        failureReported = false
        started = false
        return attempt
    }

    private fun armPlaybackTimeout(attempt: Int) {
        attemptStartedAt = System.currentTimeMillis()
        scope?.launch {
            delay(5000)
            if (attempt == attemptId && !started && !failureReported) {
                val actuallyPlaying = runCatching { player?.isPlaying == true }.getOrDefault(false)
                if (!actuallyPlaying) {
                    AppLog.event(AppLog.PLAY, "playback_timeout", "title" to currentTitle,
                        "qualityLabel" to qualityLabel, "timeoutMs" to 5000,
                        "totalElapsedMs" to (System.currentTimeMillis() - attemptRequestedAt))
                    handlePlaybackFailure(attempt)
                }
            }
        }
    }

    private fun gdBr(): Int {
        val ctx = runCatching { AppContextHolder.context }.getOrNull() ?: return 320
        if (dataSaver && !manualQualityOverride && isMobileDataNetwork(ctx)) return 128
        val prefs = ctx.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        val neteaseQ = prefs.getString("netease_quality", "lossless") ?: "lossless"
        val qqQ = prefs.getString("qq_quality", "qqflac") ?: "qqflac"
        val lossless = neteaseQ in listOf("lossless", "hires", "jyeffect", "jymaster", "sky") ||
            qqQ in listOf("qqflac", "qqhires", "qqmaster")
        return if (lossless && isWifiNetwork(ctx)) 740 else 320
    }

    private fun platformAndId(item: QueueItem): Pair<String, String> {
        val platform = when {
            item.qqMid.isNotBlank() -> "qq"
            item.source in listOf("kugou", "kuwo", "soda", "bilibili") -> item.source
            else -> "netease"
        }
        val songId = when { platform == "qq" -> item.qqMid; platform == "netease" -> item.neteaseId.toString(); else -> item.extraId }
        return platform to songId
    }

    private fun handlePlaybackFailure(attempt: Int) {
        if (attempt != attemptId || started || failureReported || fallbackInProgress) return
        val item = attemptItem
        if (item == null || item.localUri != null) {
            failureReported = true
            playing = false
            onError?.invoke(pendingError ?: "播放失败，5 秒内没有开始播放，请换一首或降低音质试试")
            return
        }
        fallbackInProgress = true
        scope?.launch {
            val (platform, songId) = platformAndId(item)
            var next: BuiltinPlayResult? = null
            val current = attemptBuiltin
            if (current?.kind == "gd" && current.br > 128) {
                val lower = if (current.br > 320) 320 else 128
                next = withContext(Dispatchers.IO) {
                    BuiltinSource.fetchGd(platform, songId, item.title, item.artist, item.album, lower)
                }
                if (next?.url.isNullOrBlank()) next = null
            }
            if (next == null && current == null && "builtin" !in attemptTried) {
                attemptTried.add("builtin")
                val builtinResult = withContext(Dispatchers.IO) {
                    BuiltinSource.fetchSongUrl(platform, songId, item.title, item.artist, item.album, gdBr())
                }
                if (!builtinResult.url.isNullOrBlank()) {
                    next = builtinResult
                    if (builtinResult.kind == "backup") attemptTried.add("backup")
                    if (builtinResult.rateLimited && builtinResult.error.isNotBlank()) {
                        onError?.invoke(builtinResult.error + "，已切换备用音源")
                    }
                }
            }
            if (next == null && "backup" !in attemptTried) {
                attemptTried.add("backup")
                val backup = withContext(Dispatchers.IO) { BuiltinSource.fetchBackup(platform, songId) }
                if (!backup.url.isNullOrBlank()) next = backup
            }
            if (attempt != attemptId) return@launch
            if (next != null) {
                attemptBuiltin = next
                qualityLabel = next.qualityLabel
                fallbackInProgress = false
                started = false
                withContext(Dispatchers.Main) {
                    if (attempt == attemptId) startPlayer(next.url!!, attempt, attemptResumeMs)
                }
                return@launch
            }
            var failureMessage: String? = null
            val url = resolvePlayUrl(item, attempt, excludeBuiltin = true) { failureMessage = it }
            if (attempt != attemptId) return@launch
            fallbackInProgress = false
            if (url != null) {
                started = false
                withContext(Dispatchers.Main) {
                    if (attempt == attemptId) startPlayer(url, attempt, attemptResumeMs)
                }
            } else if (attemptOfficialUrl != null && attemptPreviewChecked) {
                started = false
                attemptPreviewChecked = true
                withContext(Dispatchers.Main) {
                    if (attempt == attemptId) startPlayer(attemptOfficialUrl!!, attempt, attemptResumeMs)
                }
            } else {
                failureReported = true
                playing = false
                onError?.invoke(failureMessage ?: pendingError ?: "播放失败，5 秒内没有开始播放，请换一首或降低音质试试")
            }
        }
    }

    private fun recordPendingError(attempt: Int, message: String) {
        if (attempt != attemptId || started) return
        pendingError = message
        if (attemptStartedAt > 0) handlePlaybackFailure(attempt)
    }

    fun playAt(i: Int, resumePositionMs: Long = 0L) {
        if (i !in queue.indices) return
        val item = queue[i]
        if (resumePositionMs <= 0L) {
            AppLog.event(AppLog.PLAY, "play_request", "title" to item.title,
                "artist" to item.artist, "source" to item.source, "playSource" to playSource,
                "neteaseId" to item.neteaseId, "qqMid" to item.qqMid,
                "extraId" to item.extraId, "local" to (item.localUri != null),
                "queueIndex" to i, "queueSize" to queue.size)
        }
        runCatching {
            val ctx = AppContextHolder.context
            if (item.localUri == null && isMobileDataNetwork(ctx)) {
                wasMobileData = true
                remindMobileData(ctx)
            } else if (!isMobileDataNetwork(ctx)) {
                wasMobileData = false
                dataReminded = false
            }
        }
        val attempt = beginAttempt(item, resumePositionMs)
        if (item.source == "apple" || item.source == "youtube" || item.source == "spotify") {
            if (item.extraId.isBlank()) {
                failureReported = true
                onError?.invoke("播放失败，这首歌没有可用的播放来源")
                return
            }
            runCatching { player?.pause() }
            index = i
            currentTitle = item.title
            currentArtist = item.artist
            currentCover = item.coverUrl
            currentAlbum = item.album
            currentNeteaseId = item.neteaseId
            currentQqMid = item.qqMid
            qualityLabel = platformLabel(item.source)
            webSource = item.source
            positionMs = resumePositionMs.coerceAtLeast(0)
            if (resumePositionMs <= 0) durationMs = 0
            playing = true
            started = false
            onTrackStarted?.invoke(item)
            requestFocus()
            WebPlayer.play(AppContextHolder.context, item.source, item.extraId, resumePositionMs)
            updateMediaService()
            return
        }
        scope?.launch {
            var failureMessage: String? = null
            val source: Any? = when {
                item.localUri != null -> item.localUri
                item.qqMid.isNotBlank() || item.neteaseId != null || item.extraId.isNotBlank() ->
                    resolvePlayUrl(item, attempt) { failureMessage = it }
                else -> {
                    failureMessage = "播放失败，这首歌没有可用的播放来源"
                    null
                }
            }
            if (attempt != attemptId) return@launch
            if (source == null) {
                failureReported = true
                started = runCatching { player?.isPlaying == true }.getOrDefault(false)
                if (started && startedAttempt >= 0) attemptId = startedAttempt
                playing = started
                onError?.invoke(failureMessage ?: "播放失败，拿不到播放地址")
                return@launch
            }
            withContext(Dispatchers.Main) {
                if (attempt != attemptId) return@withContext
                index = i
                currentTitle = item.title
                currentArtist = item.artist
                currentCover = item.coverUrl
                currentAlbum = item.album
                currentNeteaseId = item.neteaseId
                currentQqMid = item.qqMid
                onTrackStarted?.invoke(item)
                positionMs = resumePositionMs.coerceAtLeast(0)
                if (resumePositionMs <= 0) durationMs = 0
                startPlayer(source, attempt, resumePositionMs)
            }
        }
    }

    private suspend fun resolvePlayUrl(item: QueueItem, attempt: Int, excludeBuiltin: Boolean = false, onFailure: (String) -> Unit): String? {
        pendingSoda = null
        pendingBiliUrl = null
        val platform = when {
            item.qqMid.isNotBlank() -> "qq"
            item.source in listOf("kugou", "kuwo", "soda", "bilibili") -> item.source
            else -> "netease"
        }
        val songId = when { platform == "qq" -> item.qqMid; platform == "netease" -> item.neteaseId.toString(); else -> item.extraId }
        var officialError = ""
        var trialUrl: String? = null
        var builtinError = ""
        var pluginError = ""
        suspend fun official(): String? {
            if ("official" in attemptTried) return null
            attemptTried.add("official")
            if (platform == "bilibili") {
                val result = withContext(Dispatchers.IO) { Bilibili.playUrl(item.extraId) }
                if (result.first.isNullOrBlank()) { officialError = result.second; return null }
                if (attempt == attemptId) {
                    qualityLabel = result.second
                    pendingBiliUrl = result.first
                }
                return result.first
            }
            if (platform in listOf("kugou", "kuwo", "soda")) {
                if (platform == "soda") {
                    val result = withContext(Dispatchers.IO) { Platforms.sodaResolve(item.extraId) }
                    val stream = result.first
                    if (stream == null) { officialError = result.second; return null }
                    if (stream.preview) {
                        officialError = "汽水音乐当前只能试听，已切换内置音源"
                        trialUrl = stream.url
                        if (attempt == attemptId) pendingSoda = stream
                        return null
                    }
                    if (attempt == attemptId) {
                        qualityLabel = result.second
                        pendingSoda = stream
                        attemptOfficialUrl = stream.url
                    }
                    return stream.url
                }
                val result = withContext(Dispatchers.IO) {
                    if (platform == "kuwo") Platforms.kuwoPlayUrl(item.extraId)
                    else Platforms.kugouPlayUrl(item.extraId)
                }
                if (result.first.isNullOrBlank()) { officialError = result.second; return null }
                if (attempt == attemptId) {
                    qualityLabel = result.second
                    attemptOfficialUrl = result.first
                }
                return result.first
            }
            if (platform == "qq") {
                val result = withContext(Dispatchers.IO) { onNeedQqUrl?.invoke(item.qqMid, item.qqMediaMid) }
                val url = result?.url
                if (url.isNullOrBlank()) {
                    officialError = result?.error?.ifBlank { null }
                        ?: "QQ 音乐拿不到播放地址，请在设置-音源登录 QQ 音乐后重试"
                    trialUrl = result?.trialUrl
                    return null
                }
                if (attempt == attemptId) {
                    qualityLabel = result.qualityLabel
                    attemptOfficialUrl = url
                }
                return url
            }
            val resolved = withContext(Dispatchers.IO) { onNeedUrl?.invoke(item.neteaseId!!) }
            val url = resolved?.first
            if (url.isNullOrBlank() || resolved?.second == "trial") {
                officialError = "网易云当前只能试听，已切换内置音源"
                if (!url.isNullOrBlank()) trialUrl = url
                return null
            }
            if (attempt == attemptId) {
                qualityLabel = Netease.qualityLevels.firstOrNull { it.first == resolved.second }?.second.orEmpty()
                attemptOfficialUrl = url
            }
            return url
        }
        suspend fun builtin(): String? {
            if (excludeBuiltin || "builtin" in attemptTried) return null
            attemptTried.add("builtin")
            val result = withContext(Dispatchers.IO) {
                BuiltinSource.fetchSongUrl(platform, songId, item.title, item.artist, item.album, gdBr())
            }
            val url = result.url
            if (url.isNullOrBlank()) {
                builtinError = result.error.ifBlank { "内置音源拿不到播放地址" }
                return null
            }
            if (attempt == attemptId) {
                qualityLabel = result.qualityLabel
                attemptBuiltin = result
                if (result.kind == "backup") attemptTried.add("backup")
                if (result.rateLimited && result.error.isNotBlank()) onError?.invoke(result.error + "，已切换备用音源")
            }
            return url
        }
        suspend fun plugin(): String? {
            if ("plugin" in attemptTried) return null
            attemptTried.add("plugin")
            val result = onNeedPluginUrl?.invoke(item)
            val pluginUrl = result?.url
            if (pluginUrl.isNullOrBlank()) {
                pluginError = result?.error.orEmpty()
                return null
            }
            if (attempt == attemptId) qualityLabel = result.qualityLabel.ifBlank { "插件" }
            return pluginUrl
        }
        val url = when (playSource) {
            "plugin" -> plugin() ?: official() ?: builtin()
            "builtin" -> builtin() ?: official() ?: plugin()
            else -> official() ?: builtin() ?: plugin()
        }
        if (url == null && !trialUrl.isNullOrBlank() && attempt == attemptId) {
            qualityLabel = "试听"
            attemptOfficialUrl = trialUrl
            attemptPreviewChecked = true
            return trialUrl
        }
        if (url == null) {
            val parts = when (playSource) {
                "plugin" -> listOf(pluginError, officialError, builtinError)
                "builtin" -> listOf(builtinError, officialError, pluginError)
                else -> listOf(officialError, builtinError, pluginError)
            }
            onFailure("播放失败：" + parts.filter { it.isNotBlank() }.joinToString("；"))
        }
        AppLog.event(AppLog.PLAY, "url_resolved", "platform" to platform,
            "songId" to songId, "playSource" to playSource,
            "tried" to attemptTried.joinToString(","), "qualityLabel" to qualityLabel,
            "success" to (url != null), "officialError" to officialError,
            "builtinError" to builtinError, "pluginError" to pluginError,
            "elapsedMs" to (System.currentTimeMillis() - attemptRequestedAt))
        return url
    }

    @androidx.media3.common.util.UnstableApi
    private fun startPlayer(source: Any, attempt: Int, resumePositionMs: Long = 0L) {
        if (attempt != attemptId) return
        if (webSource.isNotBlank()) {
            WebPlayer.stop()
            webSource = ""
        }
        runCatching {
            val oldPlayer = player
            runCatching { oldPlayer?.release() }
            val ctx = AppContextHolder.context
            val sodaStream = pendingSoda?.takeIf { it.encrypted && it.url == source.toString() }
            val renderersFactory = object : DefaultRenderersFactory(ctx) {
                @androidx.media3.common.util.UnstableApi
                override fun buildAudioSink(
                    context: Context,
                    enableFloatOutput: Boolean,
                    enableAudioTrackPlaybackParams: Boolean
                ): AudioSink = DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(VocalAudioProcessor(), DspEqAudioProcessor()))
                    .build()
            }
            if (sodaStream == null) renderersFactory
                .setMediaCodecSelector(MediaCodecSelector { mimeType, requiresSecure, requiresTunneling ->
                    val infos = MediaCodecUtil.getDecoderInfos(mimeType, requiresSecure, requiresTunneling)
                    infos.sortedBy { info ->
                        val name = info.name.lowercase()
                        val software = name.startsWith("omx.google") || name.startsWith("c2.android") ||
                            name.contains("software") || runCatching {
                                android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS)
                                    .codecInfos.firstOrNull { it.name == info.name }?.isSoftwareOnly == true
                            }.getOrDefault(false)
                        if (software) 0 else 1
                    }
                })
            val mp = ExoPlayer.Builder(ctx, renderersFactory)
                .setAudioAttributes(
                    androidx.media3.common.AudioAttributes.Builder()
                        .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                        .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    false
                )
                .build()
            player = mp
            runCatching { mp.setPlaybackSpeed(playbackSpeed) }
            runCatching { mp.volume = if (ducked) 0.2f else if (fadeSec > 0 && resumePositionMs <= 0) 0.25f else 1f }
            var preparedHandled = false
            mp.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (attempt != attemptId) return
                    if (state == Player.STATE_READY && !preparedHandled) {
                        preparedHandled = true
                        durationMs = mp.duration.coerceAtLeast(0)
                        if (resumePositionMs > 0) {
                            runCatching { mp.seekTo(resumePositionMs.coerceAtMost(durationMs)) }
                            positionMs = resumePositionMs.coerceAtMost(durationMs)
                        }
                        applyEffect()
                        requestFocus()
                        started = true
                        startedAttempt = attempt
                        pendingError = null
                        playing = true
                        AppLog.event(AppLog.PLAY, "playback_ready",
                            "title" to currentTitle, "qualityLabel" to qualityLabel,
                            "durationMs" to durationMs, "resumeMs" to resumePositionMs,
                            "prepareElapsedMs" to (System.currentTimeMillis() - attemptStartedAt),
                            "totalElapsedMs" to (System.currentTimeMillis() - attemptRequestedAt))
                        updateMediaService()
                    } else if (state == Player.STATE_ENDED) {
                        if (repeatOne) playAt(index) else next()
                    }
                }
                override fun onPlayerError(error: PlaybackException) {
                    if (attempt != attemptId) return
                    AppLog.error(AppLog.PLAY, "player_error", error,
                        "title" to currentTitle, "qualityLabel" to qualityLabel,
                        "errorCode" to error.errorCode, "errorCodeName" to error.errorCodeName,
                        "started" to started,
                        "elapsedMs" to (System.currentTimeMillis() - attemptRequestedAt))
                    if (started || mp.isPlaying) {
                        started = true
                        pendingError = null
                    } else {
                        recordPendingError(attempt, "播放失败，5 秒内没有开始播放，请换一首或降低音质试试")
                    }
                }
            })
            val uri = when (source) {
                is Uri -> source
                is String -> Uri.parse(source)
                else -> Uri.parse(source.toString())
            }
            if (sodaStream != null) {
                mp.setMediaSource(SodaPlayer.mediaSource(ctx, sodaStream))
            } else if (pendingBiliUrl != null && pendingBiliUrl == source.toString()) {
                val httpFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent(Bilibili.UA)
                    .setDefaultRequestProperties(mapOf("Referer" to Bilibili.REFERER))
                mp.setMediaSource(
                    ProgressiveMediaSource.Factory(httpFactory)
                        .createMediaSource(MediaItem.fromUri(uri))
                )
            } else {
                mp.setMediaItem(MediaItem.fromUri(uri))
            }
            mp.prepare()
            mp.playWhenReady = true
            armPlaybackTimeout(attempt)
        }.onFailure { error ->
            AppLog.error(AppLog.PLAY, "player_start_failed", error,
                "title" to currentTitle,
                "elapsedMs" to (System.currentTimeMillis() - attemptRequestedAt))
            recordPendingError(attempt, "播放失败，5 秒内没有开始播放，请换一首或降低音质试试")
        }
    }

    var customEqGains: List<Int> = listOf(0, 0, 0, 0, 0)

    fun updateEffectPreset(preset: String) {
        effectPreset = preset
        applyEffect()
    }

    fun updateCustomEq(gains: List<Int>) {
        customEqGains = gains
        effectPreset = "custom"
        applyEffect()
    }

    fun updateEqMode(mode: String) {
        eqMode = mode
        applyEffect()
    }

    fun updateDspEq(gains: List<Int>) {
        dspEqGains = gains
        effectPreset = "custom"
        applyEffect()
    }

    fun updateDspExtras(extras: List<Int>) {
        dspExtras = extras
        applyEffect()
    }

    private fun applyEffect() {
        if (eqMode == "dsp") {
            runCatching {
                equalizer?.release()
                bassBoost?.release()
                equalizer = null
                bassBoost = null
            }
            val gains = if (effectPreset == "custom") dspEqGains
                else DspEqState.presets.firstOrNull { it.first == effectPreset }?.third ?: List(10) { 0 }
            DspEqState.applyExtras(
                dspExtras.getOrElse(0) { 100 }, dspExtras.getOrElse(1) { 0 },
                dspExtras.getOrElse(2) { 0 }, dspExtras.getOrElse(3) { 0 },
                dspExtras.getOrElse(4) { 0 }, dspExtras.getOrElse(5) { 0 }
            )
            DspEqState.apply(effectPreset != "original" || DspEqState.extrasActive(), gains)
            return
        }
        DspEqState.apply(false, List(10) { 0 })
        val mp = player ?: return
        runCatching {
            equalizer?.release()
            bassBoost?.release()
            equalizer = null
            bassBoost = null
            if (effectPreset == "original") return
            val gains = when (effectPreset) {
                "custom" -> customEqGains.ifEmpty { listOf(0, 0, 0, 0, 0) }
                "pop" -> listOf(2, 4, 6, 4, 2)
                "rock" -> listOf(6, 3, -1, 3, 6)
                "classical" -> listOf(4, 3, 1, 3, 5)
                "vocal" -> listOf(-2, 2, 6, 5, 1)
                "bass" -> listOf(8, 6, 2, 0, -1)
                else -> DspEqState.presets.firstOrNull { it.first == effectPreset }?.third
                    ?.let { g -> listOf(g[1], g[3], g[5], g[7], g[9]) } ?: listOf(0, 0, 0, 0, 0)
            }
            val eq = Equalizer(0, mp.audioSessionId)
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            for (band in 0 until bands) {
                val gainDb = gains[(band * gains.size / bands).coerceIn(0, gains.lastIndex)]
                val level = (gainDb * 100).toShort().coerceIn(range[0], range[1])
                eq.setBandLevel(band.toShort(), level)
            }
            eq.enabled = true
            equalizer = eq
            if (effectPreset == "bass" || effectPreset == "rock") {
                val boost = BassBoost(0, mp.audioSessionId)
                boost.setStrength(if (effectPreset == "bass") 800 else 450)
                boost.enabled = true
                bassBoost = boost
            }
        }
    }

    fun toggle() {
        if (webSource.isNotBlank()) {
            val item = queue.getOrNull(index)
            if (playing) {
                pausedByInterrupt = false
                WebPlayer.pause()
                playing = false
            } else if (item != null) {
                requestFocus()
                checkResumeMobileData()
                WebPlayer.resume(AppContextHolder.context, webSource, item.extraId, positionMs)
                playing = true
                started = true
            }
            updateMediaService()
            return
        }
        val p = player
        if (p == null) {
            if (index in queue.indices) playAt(index, positionMs)
            return
        }
        fadeJob?.cancel()
        if (p.isPlaying) {
            pausedByInterrupt = false
            playing = false
            updateMediaService()
            if (fadeSec > 0) {
                fadeJob = scope?.launch {
                    for (step in 4 downTo 0) {
                        runCatching { p.volume = step / 4f }
                        delay(45)
                    }
                    runCatching { p.pause(); p.volume = 1f }
                }
            } else {
                p.pause()
            }
        } else {
            runCatching {
                requestFocus()
                checkResumeMobileData()
                if (fadeSec > 0) p.volume = 0.05f
                p.play()
                started = true
                pendingError = null
                playing = true
                updateMediaService()
                if (fadeSec > 0) {
                    fadeJob = scope?.launch {
                        for (step in 1..5) {
                            runCatching { p.volume = step / 5f }
                            delay(45)
                        }
                    }
                }
            }.onFailure {
                if (index in queue.indices) playAt(index, positionMs)
            }
        }
    }

    fun next() {
        if (queue.isEmpty()) return
        if (shuffle && queue.size > 1) {
            var target = index
            while (target == index) target = queue.indices.random()
            playAt(target)
        } else {
            playAt((index + 1) % queue.size)
        }
    }

    fun previous() {
        if (queue.isEmpty()) return
        playAt((index - 1 + queue.size) % queue.size)
    }

    fun seekTo(ms: Long) {
        val target = ms.coerceAtLeast(0)
        if (webSource.isNotBlank()) WebPlayer.seek(target)
        else runCatching { player?.seekTo(target) }
        positionMs = target
    }

    var playbackSpeed by mutableFloatStateOf(1f)
    fun updatePlaybackSpeed(speed: Float) {
        playbackSpeed = speed
        if (webSource.isBlank()) runCatching { player?.setPlaybackSpeed(speed) }
    }

    fun release() {
        runCatching { focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) } }
        runCatching {
            AppContextHolder.context.stopService(Intent(AppContextHolder.context, PlaybackService::class.java))
        }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        WebPlayer.stop()
        webSource = ""
        player?.release()
        player = null
    }
}

object AppContextHolder {
    lateinit var context: Context
}

class PlaybackService : Service() {
    companion object {
        const val ACTION_UPDATE = "com.youyun.zymusic.action.UPDATE"
        const val ACTION_PLAY = "com.youyun.zymusic.action.PLAY"
        const val ACTION_PAUSE = "com.youyun.zymusic.action.PAUSE"
        const val ACTION_TOGGLE = "com.youyun.zymusic.action.TOGGLE"
        const val ACTION_NEXT = "com.youyun.zymusic.action.NEXT"
        const val ACTION_PREV = "com.youyun.zymusic.action.PREV"
        const val ACTION_SEEK = "com.youyun.zymusic.action.SEEK"
        @Volatile var commandHandler: ((String, Long) -> Unit)? = null
    }

    private var mediaSession: MediaSession? = null
    private var title = "ZYMusic"
    private var artist = ""
    private var album = ""
    private var coverUrl = ""
    private var coverBitmap: Bitmap? = null
    private var playing = false
    private var positionMs = 0L
    private var durationMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val session = MediaSession(this, "ZYMusicSession")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() { commandHandler?.invoke(ACTION_PLAY, 0L) }
            override fun onPause() { commandHandler?.invoke(ACTION_PAUSE, 0L) }
            override fun onSkipToNext() { commandHandler?.invoke(ACTION_NEXT, 0L) }
            override fun onSkipToPrevious() { commandHandler?.invoke(ACTION_PREV, 0L) }
            override fun onSeekTo(pos: Long) { commandHandler?.invoke(ACTION_SEEK, pos) }
            override fun onStop() { commandHandler?.invoke(ACTION_PAUSE, 0L) }
        })
        session.setFlags(
            MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS
        )
        session.isActive = true
        mediaSession = session
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY, ACTION_PAUSE, ACTION_TOGGLE, ACTION_NEXT, ACTION_PREV -> {
                commandHandler?.invoke(intent.action!!, 0L)
                return START_STICKY
            }
            else -> {
                title = intent?.getStringExtra("title").orEmpty().ifBlank { title }
                artist = intent?.getStringExtra("artist").orEmpty()
                album = intent?.getStringExtra("album").orEmpty()
                val newCover = intent?.getStringExtra("cover").orEmpty()
                playing = intent?.getBooleanExtra("playing", playing) ?: playing
                positionMs = intent?.getLongExtra("position", positionMs) ?: positionMs
                durationMs = intent?.getLongExtra("duration", durationMs) ?: durationMs
                if (newCover != coverUrl) {
                    coverUrl = newCover
                    coverBitmap = ImageCache.cached(newCover)
                    if (coverBitmap == null && newCover.isNotBlank()) {
                        Thread {
                            val bmp = runCatching { ImageCache.load(applicationContext, newCover) }.getOrNull()
                            if (bmp != null && coverUrl == newCover) {
                                coverBitmap = bmp
                                android.os.Handler(mainLooper).post { publish() }
                            }
                        }.start()
                    }
                }
            }
        }
        publish()
        return START_STICKY
    }

    private fun publish() {
        val session = mediaSession ?: return
        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, album)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs)
        coverBitmap?.let {
            metadata.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, it)
            metadata.putBitmap(MediaMetadata.METADATA_KEY_ART, it)
        }
        session.setMetadata(metadata.build())
        val state = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SEEK_TO
            )
            .setState(
                if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                positionMs,
                if (playing) 1f else 0f
            )
            .build()
        session.setPlaybackState(state)

        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel("playback", "播放", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        fun actionIntent(action: String, requestCode: Int): PendingIntent =
            PendingIntent.getService(
                this, requestCode,
                Intent(this, PlaybackService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "playback")
        else Notification.Builder(this)
        val notification = builder
            .setContentTitle(title)
            .setContentText(artist.ifBlank { "ZYMusic" })
            .setSubText(album.ifBlank { null })
            .setSmallIcon(R.drawable.app_icon)
            .setLargeIcon(coverBitmap)
            .setContentIntent(openIntent)
            .setOngoing(playing)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(
                Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif_previous), "上一首", actionIntent(ACTION_PREV, 1)
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(
                        this, if (playing) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
                    ),
                    if (playing) "暂停" else "播放",
                    actionIntent(ACTION_TOGGLE, 2)
                ).build()
            )
            .addAction(
                Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif_next), "下一首", actionIntent(ACTION_NEXT, 3)
                ).build()
            )
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
        runCatching {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(1001, notification)
            }
        }.onFailure {
            runCatching { manager.notify(1001, notification) }
        }
    }

    override fun onDestroy() {
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}

private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        object : Modifier.Node(), DrawModifierNode {
            override fun ContentDrawScope.draw() { drawContent() }
        }
    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
}


object ZyAuthDeepLink {
    var code by mutableStateOf("")
    var state by mutableStateOf("")
    var nonce by mutableIntStateOf(0)
}

private fun zyApiJson(path: String, token: String = "", body: JSONObject? = null): JSONObject {
    val conn = java.net.URL("https://zymusic.cv/api/?action=" + path).openConnection() as java.net.HttpURLConnection
    conn.connectTimeout = 12000
    conn.readTimeout = 12000
    if (token.isNotBlank()) conn.setRequestProperty("Authorization", "Bearer " + token)
    if (body != null) {
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
    }
    val text = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    if (conn.responseCode !in 200..299) throw IllegalStateException(JSONObject(text).optString("error").ifBlank { "请求失败" })
    return JSONObject(text)
}

private fun zyUploadAvatar(context: Context, uri: Uri, token: String): String {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalStateException("头像读取失败")
    if (bytes.size > 3 * 1024 * 1024) throw IllegalStateException("头像不能超过 3MB")
    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
    val ext = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "jpg" }
    val boundary = "----ZYMusic" + System.currentTimeMillis()
    val conn = java.net.URL("https://zymusic.cv/api/?action=user/avatar").openConnection() as java.net.HttpURLConnection
    conn.connectTimeout = 15000
    conn.readTimeout = 30000
    conn.requestMethod = "POST"
    conn.doOutput = true
    conn.setRequestProperty("Authorization", "Bearer " + token)
    conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary)
    conn.outputStream.use { out ->
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"avatar\"; filename=\"avatar." + ext + "\"\r\nContent-Type: " + mime + "\r\n\r\n").toByteArray())
        out.write(bytes)
        out.write(("\r\n--" + boundary + "--\r\n").toByteArray())
    }
    val text = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    val json = JSONObject(text)
    if (conn.responseCode !in 200..299 || !json.optBoolean("ok")) throw IllegalStateException(json.optString("error").ifBlank { "头像上传失败" })
    return json.optString("avatar_url")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAuthIntent(intent)
        AppContextHolder.context = applicationContext
        AppLog.init(this)
        AppLog.event(AppLog.SYSTEM, "app_start",
            "android" to android.os.Build.VERSION.SDK_INT,
            "device" to android.os.Build.MODEL,
            "versionCode" to runCatching {
                packageManager.getPackageInfo(packageName, 0).longVersionCode
            }.getOrDefault(-1L))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            show(WindowInsetsCompat.Type.statusBars())
            show(WindowInsetsCompat.Type.navigationBars())
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContent {
            MaterialTheme(
                colorScheme = if (IsDarkTheme) darkColorScheme(
                    primary = VinylOrange, onPrimary = OnPrimary,
                    primaryContainer = ChipBg, onPrimaryContainer = OnChip,
                    secondary = VinylOrange, onSecondary = OnPrimary,
                    secondaryContainer = SoftBlue, onSecondaryContainer = OnChip,
                    tertiary = VinylOrange, onTertiary = OnPrimary,
                    tertiaryContainer = SoftBlue, onTertiaryContainer = OnChip,
                    background = Paper, onBackground = Ink,
                    surface = CardBg, onSurface = Ink,
                    surfaceVariant = ChipBg, onSurfaceVariant = Muted,
                    surfaceContainerLowest = CardBg, surfaceContainerLow = CardBg,
                    surfaceContainer = ChipBg, surfaceContainerHigh = SoftBlue,
                    surfaceContainerHighest = SoftBlue,
                    outline = Muted, outlineVariant = OutlineSoft
                ) else lightColorScheme(
                    primary = VinylOrange, onPrimary = OnPrimary,
                    primaryContainer = ChipBg, onPrimaryContainer = OnChip,
                    secondary = VinylOrange, onSecondary = OnPrimary,
                    secondaryContainer = SoftBlue, onSecondaryContainer = OnChip,
                    tertiary = VinylOrange, onTertiary = OnPrimary,
                    tertiaryContainer = SoftBlue, onTertiaryContainer = OnChip,
                    background = Paper, onBackground = Ink,
                    surface = CardBg, onSurface = Ink,
                    surfaceVariant = ChipBg, onSurfaceVariant = Muted,
                    surfaceContainerLowest = CardBg, surfaceContainerLow = CardBg,
                    surfaceContainer = ChipBg, surfaceContainerHigh = SoftBlue,
                    surfaceContainerHighest = SoftBlue,
                    outline = Muted, outlineVariant = OutlineSoft
                )
            ) {
                CompositionLocalProvider(LocalIndication provides NoIndication) {
                    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                        ZYMusicApp()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "zymusic" && data.host == "auth") {
            ZyAuthDeepLink.code = data.getQueryParameter("code").orEmpty()
            ZyAuthDeepLink.state = data.getQueryParameter("state").orEmpty()
            if (ZyAuthDeepLink.code.isNotBlank()) ZyAuthDeepLink.nonce++
        }
    }
}

private fun loadLocalSongs(context: Context): List<LocalSong> {
    val songs = mutableListOf<LocalSong>()
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.RELATIVE_PATH,
        MediaStore.Audio.Media.DATE_ADDED
    )
    val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 10000"
    context.contentResolver.query(
        collection, projection, selection, null,
        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val folderCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
        val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            songs.add(
                LocalSong(
                    id = id,
                    title = cursor.getString(titleCol) ?: "未知歌曲",
                    artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "未知歌手",
                    album = cursor.getString(albumCol) ?: "",
                    durationMs = cursor.getLong(durationCol),
                    uri = ContentUris.withAppendedId(collection, id),
                    folder = if (folderCol >= 0) cursor.getString(folderCol)?.trim('/')?.substringAfterLast('/') ?: "" else "",
                    dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                )
            )
        }
    }
    return songs
}

private fun formatMs(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSec = ms / 1000
    return "%d:%02d".format(totalSec / 60, totalSec % 60)
}

private fun makeQrBitmap(content: String, size: Int = 720): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bitmap
}

private var ChipBg by mutableStateOf(Color(0xFFEAF1FF))
private var SoftBlue by mutableStateOf(Color(0xFFDCE9FF))

@Composable
fun SectionTitle(title: String, action: String = "", onAction: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Box(Modifier.size(width = 4.dp, height = 18.dp).clip(RoundedCornerShape(2.dp)).background(VinylOrange))
        Spacer(Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Ink, modifier = Modifier.weight(1f))
        if (action.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.then(if (onAction != null) Modifier.clickable { onAction() }.padding(vertical = 6.dp) else Modifier)
            ) {
                Text(action, color = Muted, fontSize = 13.sp)
                if (onAction != null) Icon(Icons.Filled.ChevronRight, contentDescription = action, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun PlaylistGridCard(playlist: NeteasePlaylist, onClick: () -> Unit) {
    Column(modifier = Modifier.clickable { onClick() }) {
        Box {
            CoverImage(playlist.coverUrl, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)), small = true)
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(
                    if (playlist.playCount > 0) formatCount(playlist.playCount) else "${playlist.trackCount}首",
                    color = Color.White, fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(playlist.name, fontSize = 13.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private fun formatCount(count: Long): String = when {
    count >= 100000000 -> "%.1f亿".format(count / 100000000.0)
    count >= 10000 -> "%.1f万".format(count / 10000.0)
    else -> count.toString()
}

@Composable
fun TrackRow(track: NeteaseTrack, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(track.coverUrl, Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.name, color = if (isCurrent) VinylOrange else Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artists} · ${track.album}", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(formatMs(track.durationMs), color = Muted, fontSize = 12.sp)
    }
}

private sealed class AppRoute(val key: String) {
    data class Playlist(
        val playlist: NeteasePlaylist,
        val kind: String = "playlist",
        val subtitle: String? = null,
        val playLabel: String = "播放全部",
        val collectable: Boolean = true,
        val customName: String? = null
    ) : AppRoute("playlist-$kind-${playlist.source}-${playlist.id}-${customName ?: ""}")
    data class Local(val forceScan: Boolean = false) : AppRoute("local")
    data class LocalGroup(val title: String, val subtitle: String, val songs: List<LocalSong>) : AppRoute("local-group-$subtitle-$title")
    object MorePlaylists : AppRoute("more-playlists")
    data class Saved(val title: String) : AppRoute("saved-$title")
    data class Settings(val page: String = "main") : AppRoute("settings-$page-${System.nanoTime()}")
    data class Search(val initialTab: Int) : AppRoute("search-$initialTab-${System.nanoTime()}")
    object Player : AppRoute("player")
    object Stats : AppRoute("stats")
    object Rank : AppRoute("rank")
    object Downloads : AppRoute("downloads")
    object UserCenter : AppRoute("user-center")
}

@Composable
private fun AnimatedRoute(content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(animationSpec = tween(320)) { it / 3 } + fadeIn(tween(260)),
        exit = slideOutHorizontally(animationSpec = tween(240)) { it / 3 } + fadeOut(tween(200))
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZYMusicApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { PlayerEngine() }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                val askPrefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
                if (!askPrefs.getBoolean("notification_permission_asked", false)) {
                    askPrefs.edit().putBoolean("notification_permission_asked", true).apply()
                    runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                }
            }
        }
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var toast by remember { mutableStateOf("") }
    LaunchedEffect(toast) {
        if (toast.contains("登录")) AppLog.event(AppLog.LOGIN, "login_result",
            "success" to toast.contains("成功"), "message" to toast)
        else if (toast.contains("播放失败") || toast.contains("拿不到"))
            AppLog.event(AppLog.PLAY, "play_failure_toast", "message" to toast)
    }
    val routeStack = remember { mutableStateListOf<AppRoute>() }

    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var cookie by remember { mutableStateOf(prefs.getString("netease_cookie", "") ?: "") }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "system") ?: "system") }
    val systemDark = isSystemInDarkTheme()
    val darkTheme = themeMode == "dark" || (themeMode == "system" && systemDark)
    LaunchedEffect(darkTheme) {
        applyAppTheme(darkTheme)
        val activity = context as? android.app.Activity
        activity?.window?.statusBarColor = android.graphics.Color.TRANSPARENT
        activity?.window?.navigationBarColor = android.graphics.Color.TRANSPARENT
        activity?.window?.let { window ->
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    var quality by remember { mutableStateOf(prefs.getString("netease_quality", "lossless") ?: "lossless") }
    var qqQuality by remember { mutableStateOf(prefs.getString("qq_quality", "qqflac") ?: "qqflac") }
    var pluginQuality by remember { mutableStateOf(prefs.getString("plugin_quality", "320k") ?: "320k") }
    var effect by remember { mutableStateOf(prefs.getString("audio_effect", "original") ?: "original") }
    var eqGains by remember {
        mutableStateOf(
            (prefs.getString("eq_custom_gains", "0,0,0,0,0") ?: "0,0,0,0,0")
                .split(",").mapNotNull { it.trim().toIntOrNull() }
                .let { if (it.size == 5) it else listOf(0, 0, 0, 0, 0) }
        )
    }
    var eqMode by remember { mutableStateOf(prefs.getString("eq_mode", "system") ?: "system") }
    var dspGains by remember {
        mutableStateOf(
            (prefs.getString("eq_dsp_gains", "") ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }
                .let { if (it.size == 10) it else List(10) { 0 } }
        )
    }
    var fadeSec by remember { mutableIntStateOf(prefs.getInt("fade_duration_sec", 0)) }
    var eqExtras by remember {
        mutableStateOf(
            (prefs.getString("eq_extras", "") ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }
                .let { if (it.size == 6) it else listOf(100, 0, 0, 0, 0, 0) }
        )
    }
    var dynamicCoverEnabled by remember { mutableStateOf(prefs.getBoolean("dynamic_cover_enabled", false)) }
    var qqCookie by remember { mutableStateOf(prefs.getString("qq_cookie", "") ?: "") }
    var qqNickname by remember { mutableStateOf(prefs.getString("qq_nickname", "") ?: "") }
    var kugouCookie by remember { mutableStateOf(prefs.getString("kugou_cookie", "") ?: "") }
    var sodaCookie by remember { mutableStateOf(prefs.getString("soda_cookie", "") ?: "") }
    var kuwoCookie by remember { mutableStateOf(prefs.getString("kuwo_cookie", "") ?: "") }
    var biliCookie by remember { mutableStateOf(prefs.getString("bilibili_cookie", "") ?: "") }
    var biliNickname by remember { mutableStateOf(prefs.getString("bilibili_nickname", "") ?: "") }
    var zyToken by remember { mutableStateOf(prefs.getString("zy_token", "") ?: "") }
    var zyName by remember { mutableStateOf(prefs.getString("zy_name", "") ?: "") }
    var zyAvatar by remember { mutableStateOf(prefs.getString("zy_avatar", "") ?: "") }
    var zyEmail by remember { mutableStateOf(prefs.getString("zy_email", "") ?: "") }
    var zyCreated by remember { mutableStateOf(prefs.getString("zy_created", "") ?: "") }
    var zyPro by remember { mutableStateOf(prefs.getBoolean("zy_pro", false)) }
    var zyAnnouncement by remember { mutableStateOf<JSONObject?>(null) }
    var zyUpdate by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(Unit) {
        val vc = runCatching {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode.toInt() else @Suppress("DEPRECATION") pi.versionCode
        }.getOrDefault(0)
        val json = runCatching { withContext(Dispatchers.IO) { zyApiJson("update&version_code=" + vc) } }.getOrNull()
        if (json != null && json.optBoolean("has_update")) zyUpdate = json
    }
    fun kickZyLogin(msg: String) {
        zyToken = ""; zyName = ""; zyAvatar = ""; zyEmail = ""; zyCreated = ""; zyPro = false; zyPro = false
        prefs.edit().remove("zy_token").remove("zy_pro").remove("zy_name").remove("zy_avatar").remove("zy_email").remove("zy_created").apply()
        toast = msg
    }
    suspend fun syncListening(token: String) {
        val remote = runCatching { withContext(Dispatchers.IO) { zyApiJson("backup/listening", token) } }.getOrNull()
        remote?.optJSONObject("data")?.let { PlayStats.importMerge(prefs, it) }
        runCatching {
            withContext(Dispatchers.IO) {
                zyApiJson("backup/listening", token, JSONObject().put("data", PlayStats.exportJson(prefs)))
            }
        }
    }
    suspend fun checkAnnouncement() {
        val json = runCatching { withContext(Dispatchers.IO) { zyApiJson("announcements&limit=1") } }.getOrNull() ?: return
        val latest = json.optJSONObject("latest") ?: return
        val mark = latest.optInt("id").toString() + ":" + latest.optString("updated_at")
        if (prefs.getString("zy_ann_seen", "") != mark) zyAnnouncement = latest
    }
    fun saveZyUser(user: JSONObject) {
        zyName = user.optString("name")
        zyAvatar = user.optString("avatar_url")
        zyEmail = user.optString("email")
        zyCreated = user.optString("created_at")
        zyPro = user.optBoolean("is_pro") || user.optInt("is_pro") == 1 || user.optString("plan") == "pro"
        prefs.edit().putString("zy_name", zyName).putString("zy_avatar", zyAvatar).putString("zy_email", zyEmail).putString("zy_created", zyCreated).putBoolean("zy_pro", zyPro).apply()
    }
    LaunchedEffect(Unit) { checkAnnouncement() }
    LaunchedEffect(ZyAuthDeepLink.nonce) {
        val code = ZyAuthDeepLink.code
        if (code.isBlank()) return@LaunchedEffect
        val expected = prefs.getString("zy_auth_state", "") ?: ""
        if (expected.isNotBlank() && ZyAuthDeepLink.state.isNotBlank() && expected != ZyAuthDeepLink.state) {
            toast = "授权校验失败，请重新登录"
            ZyAuthDeepLink.code = ""
            return@LaunchedEffect
        }
        ZyAuthDeepLink.code = ""
        runCatching {
            withContext(Dispatchers.IO) {
                zyApiJson("auth/exchange", body = JSONObject().put("code", code).put("device", Build.MODEL ?: "Android"))
            }
        }.onSuccess { json ->
            zyToken = json.optString("token")
            prefs.edit().putString("zy_token", zyToken).remove("zy_auth_state").apply()
            json.optJSONObject("user")?.let { saveZyUser(it) }
            tab = 3
            toast = "登录成功"
            scope.launch { syncListening(zyToken); checkAnnouncement() }
        }.onFailure { toast = it.message ?: "授权失败，请重新登录" }
    }
    LaunchedEffect(zyToken) {
        if (zyToken.isBlank()) return@LaunchedEffect
        val token = zyToken
        var first = true
        while (true) {
            val result = runCatching { withContext(Dispatchers.IO) { zyApiJson("user/profile", token) } }
            result.onSuccess { it.optJSONObject("user")?.let { u -> saveZyUser(u) } }
                .onFailure {
                    val m = it.message.orEmpty()
                    if (m.contains("未登录") || m.contains("失效") || m.contains("不可用") || m.contains("禁用")) {
                        kickZyLogin("账号已被禁用或删除，已退出登录")
                        return@LaunchedEffect
                    }
                }
            if (first) { syncListening(token); checkAnnouncement(); first = false }
            kotlinx.coroutines.delay(30000)
        }
    }
    LaunchedEffect(PlayStats.version, zyToken) {
        if (zyToken.isBlank() || PlayStats.version == 0) return@LaunchedEffect
        kotlinx.coroutines.delay(15000)
        if (zyToken.isNotBlank()) {
            runCatching {
                withContext(Dispatchers.IO) {
                    zyApiJson("backup/listening", zyToken, JSONObject().put("data", PlayStats.exportJson(prefs)))
                }
            }
        }
    }
    var musicSource by remember {
        mutableStateOf(
            prefs.getString("result_source", null) ?: run {
                val old = prefs.getString("music_source", "netease") ?: "netease"
                val migratedResult = if (old == "builtin") "both" else old
                val migratedPlay = if (old == "builtin") "builtin" else "official"
                prefs.edit().putString("result_source", migratedResult)
                    .putString("play_source", migratedPlay).apply()
                migratedResult
            }
        )
    }
    var playSource by remember { mutableStateOf(prefs.getString("play_source", "official") ?: "official") }
    LaunchedEffect(kugouCookie, sodaCookie, kuwoCookie, biliCookie) {
        Platforms.kugouCookie = kugouCookie
        Platforms.sodaCookie = sodaCookie
        Platforms.kuwoCookie = kuwoCookie
        Bilibili.loginCookie = biliCookie
    }
    LaunchedEffect(Unit) {
        val valid = musicSource == "both" || musicSource.split(",")
            .all { it.trim() in resultSourceOrder }
        if (!valid || musicSource.isBlank()) {
            musicSource = "netease"
            prefs.edit().putString("result_source", "netease").apply()
        }
    }
    var resumeAfterInterrupt by remember { mutableStateOf(prefs.getBoolean("resume_after_interrupt", true)) }
    var keepAlive by remember { mutableStateOf(prefs.getBoolean("keep_alive", false)) }
    var simultaneousPlay by remember { mutableStateOf(prefs.getBoolean("simultaneous_play", false)) }
    var autoplayOnOpen by remember { mutableStateOf(prefs.getBoolean("autoplay_on_open", false)) }
    var pauseOnHeadsetDisconnect by remember { mutableStateOf(prefs.getBoolean("pause_on_headset_disconnect", true)) }
    var dataReminder by remember { mutableStateOf(prefs.getBoolean("data_reminder", true)) }
    var dataSaver by remember { mutableStateOf(prefs.getBoolean("data_saver", false)) }
    var showDataReminderDialog by remember { mutableStateOf(false) }
    LaunchedEffect(engine.dataReminderSignal) {
        if (engine.dataReminderSignal > 0) showDataReminderDialog = true
    }
    LaunchedEffect(dataReminder, dataSaver) {
        engine.dataReminder = dataReminder
        engine.dataSaver = dataSaver
        engine.manualQualityOverride = false
    }
    var flowBackground by remember { mutableStateOf(prefs.getBoolean("flow_background", true)) }
    var flowTone by remember { mutableStateOf(prefs.getString("flow_tone", "dark") ?: "dark") }
    var capsuleTint by remember { mutableStateOf(prefs.getBoolean("capsule_tint", false)) }
    var floatingBottomBar by remember { mutableStateOf(prefs.getBoolean("floating_bottom_bar", false)) }
    var statusLyricsEnabled by remember { mutableStateOf(prefs.getBoolean("status_lyrics_enabled", false)) }
    var statusLyricsColor by remember { mutableIntStateOf(prefs.getInt("status_lyrics_color", android.graphics.Color.WHITE)) }
    var statusLyricsX by remember { mutableFloatStateOf(prefs.getFloat("status_lyrics_x", 70f)) }
    var statusLyricsY by remember { mutableFloatStateOf(prefs.getFloat("status_lyrics_y", 2f)) }
    var statusLyricsWidth by remember { mutableFloatStateOf(prefs.getFloat("status_lyrics_width", 220f)) }
    var statusLyricsSize by remember { mutableFloatStateOf(prefs.getFloat("status_lyrics_size", 13f)) }
    var statusLyricsPreview by remember { mutableStateOf(false) }
    var themeColorName by remember {
        mutableStateOf((prefs.getString("theme_color", "blue") ?: "blue").let { if (it == "monet") "blue" else it })
    }
    var monetEnabled by remember {
        mutableStateOf(
            if (prefs.contains("monet_enabled")) prefs.getBoolean("monet_enabled", false)
            else (prefs.getString("theme_color", "blue") == "monet")
        )
    }
    LaunchedEffect(monetEnabled, themeColorName, darkTheme) {
        if (monetEnabled && android.os.Build.VERSION.SDK_INT >= 31) {
            applyAppTheme(darkTheme)
            val scheme = if (darkTheme) androidx.compose.material3.dynamicDarkColorScheme(context)
                else androidx.compose.material3.dynamicLightColorScheme(context)
            VinylOrange = scheme.primary
            OnPrimary = scheme.onPrimary
            Paper = lerp(scheme.background, scheme.primaryContainer, if (darkTheme) 0.10f else 0.22f)
            CardBg = scheme.surfaceContainerLowest
            Ink = scheme.onSurface
            Muted = lerp(scheme.onSurfaceVariant, scheme.onSurface, 0.42f)
            ChipBg = lerp(scheme.primaryContainer, scheme.surface, if (darkTheme) 0.18f else 0.30f)
            OnChip = scheme.onPrimaryContainer
            SoftBlue = lerp(scheme.secondaryContainer, scheme.surface, if (darkTheme) 0.12f else 0.22f)
            OutlineSoft = scheme.outlineVariant
        } else {
            applyAppTheme(darkTheme)
            val primary = themeColorValue(themeColorName)
            VinylOrange = primary
            OnPrimary = if (primary.luminance() > 0.55f) Color(0xFF1B2340) else Color.White
            Paper = lerp(Paper, primary, if (darkTheme) 0.06f else 0.05f)
            ChipBg = lerp(primary, CardBg, if (darkTheme) 0.74f else 0.86f)
            OnChip = lerp(primary, Ink, 0.45f)
            SoftBlue = lerp(primary, CardBg, if (darkTheme) 0.58f else 0.72f)
            Muted = lerp(Muted, primary, 0.18f)
            OutlineSoft = lerp(OutlineSoft, primary, 0.25f)
        }
    }
    LaunchedEffect(resumeAfterInterrupt, keepAlive, simultaneousPlay, pauseOnHeadsetDisconnect) {
        engine.resumeAfterInterrupt = resumeAfterInterrupt
        engine.keepAlive = keepAlive
        engine.simultaneousPlay = simultaneousPlay
        engine.pauseOnHeadsetDisconnect = pauseOnHeadsetDisconnect
    }
    var profile by remember { mutableStateOf<NeteaseProfile?>(null) }
    var qqProfile by remember {
        mutableStateOf(
            if ((prefs.getString("qq_cookie", "") ?: "").isNotBlank()) QqProfile(
                nickname = prefs.getString("qq_nickname", "") ?: "",
                avatarUrl = prefs.getString("qq_avatar", "") ?: "",
                vip = prefs.getBoolean("qq_vip", false),
                uin = QqMusic.normalizedUin(prefs.getString("qq_cookie", ""))
            ) else null
        )
    }
    val myPlaylists = remember { mutableStateListOf<NeteasePlaylist>() }
    val qqPlaylists = remember { mutableStateListOf<NeteasePlaylist>() }
    val kugouPlaylists = remember { mutableStateListOf<NeteasePlaylist>() }
    val kuwoPlaylists = remember { mutableStateListOf<NeteasePlaylist>() }
    val biliPlaylists = remember { mutableStateListOf<NeteasePlaylist>() }
    val collectedPlaylists = remember { mutableStateListOf<NeteasePlaylist>().apply { addAll(loadCollectedPlaylists(prefs)) } }
    val syncedPlatformPlaylists = remember { mutableStateListOf<NeteasePlaylist>().apply { addAll(loadCollectedPlaylists(prefs, "synced_platform_playlists")) } }
    val recommended = remember { mutableStateListOf<NeteasePlaylist>() }
    val homeSections = remember { mutableStateListOf<Pair<String, List<NeteasePlaylist>>>() }
    val recentTracks = remember { mutableStateListOf<SavedTrack>().apply { addAll(loadSavedTracks(prefs, "recent_tracks")) } }
    val favoriteTracks = remember { mutableStateListOf<SavedTrack>().apply { addAll(loadSavedTracks(prefs, "favorite_tracks")) } }
    var accountLoading by remember { mutableStateOf(false) }
    var recommendedLoading by remember { mutableStateOf(false) }

    fun push(route: AppRoute) {
        if (routeStack.lastOrNull()?.key != route.key) routeStack.add(route)
    }

    var playerClosing by remember { mutableStateOf(false) }
    var playerCapsuleBottom by remember { mutableStateOf(62.dp) }
    var suppressCapsuleEnter by remember { mutableStateOf(false) }
    val playerExpansion = remember { Animatable(0f) }
    var playerGestureActive by remember { mutableStateOf(false) }
    val playerSpring = spring<Float>(dampingRatio = if (floatingBottomBar) 1f else 0.88f, stiffness = 300f, visibilityThreshold = 0.0005f)
    fun closePlayerAnimated() {
        if (routeStack.lastOrNull() is AppRoute.Player && !playerClosing) playerClosing = true
    }
    fun releasePlayerExpansion(velocityY: Float, opening: Boolean) {
        playerGestureActive = false
        val e = playerExpansion.value
        val shouldOpen = if (opening) {
            velocityY < -800f || (velocityY <= 800f && e > 0.30f)
        } else {
            velocityY < -800f || (velocityY <= 800f && e > 0.65f)
        }
        if (shouldOpen) {
            scope.launch { playerExpansion.animateTo(1f, playerSpring) }
        } else {
            closePlayerAnimated()
        }
    }
    fun popRoute() {
        if (routeStack.lastOrNull() is AppRoute.Player && !playerClosing) {
            playerClosing = true
            return
        }
        if (routeStack.isNotEmpty()) routeStack.removeAt(routeStack.lastIndex)
    }

    BackHandler(enabled = routeStack.isNotEmpty()) { popRoute() }
    BackHandler(enabled = routeStack.isEmpty() && tab != 0) { tab = 0 }

    fun loadAccount() {
        if (cookie.isBlank()) return
        accountLoading = true
        scope.launch {
            runCatching {
                val p = withContext(Dispatchers.IO) { Netease.fetchProfile(cookie) }
                if (p == null) {
                    cookie = ""
                    prefs.edit().putString("netease_cookie", "").apply()
                    toast = "网易云登录已失效，请重新扫码"
                } else {
                    profile = p
                    val list = withContext(Dispatchers.IO) { Netease.fetchUserPlaylists(p.userId, cookie) }
                    myPlaylists.clear()
                    myPlaylists.addAll(list)
                }
            }.onFailure { toast = "获取歌单失败：${it.message}" }
            accountLoading = false
        }
    }

    fun loadQqAccount() {
        if (qqCookie.isBlank()) return
        scope.launch {
            runCatching {
                val p = withContext(Dispatchers.IO) { QqMusic.fetchProfile(qqCookie) }
                if (p != null) {
                    qqProfile = p
                    qqNickname = p.nickname
                    prefs.edit().putString("qq_nickname", p.nickname)
                        .putString("qq_avatar", p.avatarUrl)
                        .putBoolean("qq_vip", p.vip).apply()
                }
                val list = withContext(Dispatchers.IO) { QqMusic.fetchUserPlaylists(qqCookie) }
                if (list.isNotEmpty()) {
                    qqPlaylists.clear()
                    qqPlaylists.addAll(list)
                }
            }
        }
    }

    fun loadBiliAccount() {
        if (biliCookie.isBlank()) return
        Bilibili.loginCookie = biliCookie
        scope.launch {
            runCatching {
                val profile = withContext(Dispatchers.IO) { Bilibili.fetchProfile() }
                if (profile == null) {
                    biliCookie = ""
                    biliNickname = ""
                    Bilibili.loginCookie = ""
                    biliPlaylists.clear()
                    prefs.edit().remove("bilibili_cookie").remove("bilibili_nickname").apply()
                    toast = "哔哩哔哩登录已失效，请重新扫码"
                    return@launch
                }
                biliNickname = profile.nickname
                prefs.edit().putString("bilibili_nickname", profile.nickname).apply()
                val list = withContext(Dispatchers.IO) { Bilibili.fetchFavFolders() }
                biliPlaylists.clear()
                biliPlaylists.addAll(list)
            }
        }
    }

    fun toggleCollectPlaylist(playlist: NeteasePlaylist) {
        val existing = collectedPlaylists.firstOrNull { it.source == playlist.source && it.id == playlist.id }
        if (existing != null) {
            collectedPlaylists.remove(existing)
            toast = "已取消收藏歌单"
        } else {
            collectedPlaylists.add(0, playlist)
            toast = "已收藏到收藏歌单"
        }
        saveCollectedPlaylists(prefs, collectedPlaylists)
    }

    var recommendedGeneration by remember { mutableIntStateOf(0) }
    fun loadRecommended() {
        val generation = ++recommendedGeneration
        recommendedLoading = true
        val selected = resultSources(musicSource)
        if (selected.isEmpty()) {
            recommendedLoading = false
            return
        }
        var cleared = false
        var remaining = selected.size
        selected.forEach { source ->
            scope.launch {
                val clean = withContext(Dispatchers.IO) {
                    runCatching {
                        when (source) {
                            "qq" -> QqMusic.homeSections(qqCookie.ifBlank { null })
                            "kugou" -> Platforms.kugouHomeSections()
                            "kuwo" -> Platforms.kuwoHomeSections()
                            "soda" -> Platforms.sodaHomeSections()
                            "bilibili" -> Bilibili.homeSections()
                            "apple" -> AppleMusic.homeSections()
                            "youtube" -> YouTubeMusic.homeSections()
                            "spotify" -> Spotify.homeSections(context)
                            else -> Netease.homeSections(cookie.ifBlank { null })
                        }
                    }.getOrDefault(emptyList())
                }.map { (title, list) ->
                    title to list.distinctBy { it.source + ":" + it.id + ":" + it.extraId }.take(12)
                }.filter { it.second.isNotEmpty() }
                if (generation == recommendedGeneration) {
                    if (clean.isNotEmpty()) {
                        if (!cleared) {
                            homeSections.clear()
                            recommended.clear()
                            cleared = true
                        }
                        clean.forEach { section ->
                            if (homeSections.none { it.first == section.first }) homeSections.add(section)
                        }
                        val existing = recommended.mapTo(HashSet()) { it.source + ":" + it.id + ":" + it.extraId }
                        recommended.addAll(
                            clean.flatMap { it.second }
                                .filter { existing.add(it.source + ":" + it.id + ":" + it.extraId) }
                        )
                    }
                    remaining--
                    if (remaining <= 0) recommendedLoading = false
                }
            }
        }
    }
    LaunchedEffect(musicSource, pluginQuality) { loadRecommended() }

    fun currentSavedTrack(): SavedTrack? {
        if (engine.currentTitle.isBlank()) return null
        val item = engine.queue.getOrNull(engine.index)
        if (item != null) {
            return item.toSavedTrack().copy(
                title = engine.currentTitle,
                artist = engine.currentArtist,
                coverUrl = engine.currentCover.ifBlank { item.coverUrl },
                album = engine.currentAlbum.ifBlank { item.album }
            )
        }
        return SavedTrack(
            title = engine.currentTitle,
            artist = engine.currentArtist,
            neteaseId = engine.currentNeteaseId,
            coverUrl = engine.currentCover,
            album = engine.currentAlbum
        )
    }

    fun toggleFavoriteCurrent() {
        val track = currentSavedTrack() ?: return
        val existing = favoriteTracks.firstOrNull { it.key() == track.key() }
        if (existing != null) {
            favoriteTracks.remove(existing)
            toast = "已取消收藏"
        } else {
            favoriteTracks.add(0, track)
            toast = "已加入我喜欢"
        }
        saveSavedTracks(prefs, "favorite_tracks", favoriteTracks)
    }

    fun toggleFavoriteTrack(track: NeteaseTrack) {
        val saved = track.toQueueItem().toSavedTrack()
        val existing = favoriteTracks.firstOrNull { it.key() == saved.key() }
        if (existing != null) {
            favoriteTracks.remove(existing)
            toast = "已取消收藏"
        } else {
            favoriteTracks.add(0, saved)
            toast = "已加入红心音乐"
        }
        saveSavedTracks(prefs, "favorite_tracks", favoriteTracks)
    }

    fun savePlaybackState() {
        if (engine.queue.isEmpty() || engine.index !in engine.queue.indices) return
        saveSavedTracks(prefs, "playback_queue", engine.queue.map { it.toSavedTrack() })
        prefs.edit()
            .putInt("playback_index", engine.index)
            .putLong("playback_position", engine.positionMs)
            .putLong("playback_duration", engine.durationMs)
            .putString("playback_quality_label", engine.qualityLabel)
            .putBoolean("playback_shuffle", engine.shuffle)
            .putBoolean("playback_repeat_one", engine.repeatOne)
            .apply()
    }

    LaunchedEffect(Unit) {
        engine.attach(scope)
        engine.onError = { toast = it }
        engine.effectPreset = effect
        engine.customEqGains = eqGains
        engine.eqMode = eqMode
        engine.dspEqGains = dspGains
        engine.fadeSec = fadeSec
        engine.dspExtras = eqExtras
        engine.updateEqMode(eqMode)
        engine.onNeedUrl = { songId -> Netease.fetchSongUrl(songId, cookie.ifBlank { null }, if (engine.dataSaver && !engine.manualQualityOverride && isMobileDataNetwork(context)) "standard" else quality) }
        engine.onNeedQqUrl = { mid, mediaMid -> QqMusic.fetchSongUrl(mid, mediaMid, qqCookie.ifBlank { null }, if (engine.dataSaver && !engine.manualQualityOverride && isMobileDataNetwork(context)) "qq96" else qqQuality) }
        engine.playSource = playSource
        engine.onNeedPluginUrl = { item ->
            val platform = if (item.qqMid.isNotBlank()) "qq" else "netease"
            val info = org.json.JSONObject()
                .put("name", item.title)
                .put("singer", item.artist)
                .put("source", if (platform == "qq") "tx" else "wy")
                .put("songmid", if (platform == "qq") item.qqMid else item.neteaseId?.toString().orEmpty())
                .put("id", if (platform == "qq") item.qqMid else item.neteaseId?.toString().orEmpty())
                .put("strMediaMid", item.qqMediaMid)
                .put("albumName", item.album)
                .put("album", item.album)
                .put("img", item.coverUrl)
                .put("pic", item.coverUrl)
                .put("interval", 0)
            LxPluginEngine.fetchMusicUrl(context, platform, info, if (engine.dataSaver && !engine.manualQualityOverride && isMobileDataNetwork(context)) "128k" else pluginQuality)
        }
        engine.resumeAfterInterrupt = resumeAfterInterrupt
        engine.keepAlive = keepAlive
        engine.simultaneousPlay = simultaneousPlay
        engine.onTrackStarted = { item ->
            val saved = item.toSavedTrack()
            PlayStats.recordPlay(prefs, saved)
            val rankToken = prefs.getString("zy_token", "") ?: ""
            if (rankToken.isNotBlank() && saved.localUri.isBlank()) {
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            zyApiJson("rank/report", rankToken, JSONObject()
                                .put("key", saved.key()).put("title", saved.title)
                                .put("artist", saved.artist).put("cover", saved.coverUrl)
                                .put("source", saved.source).put("plays", 1).put("seconds", 0))
                        }
                    }
                }
            }
            recentTracks.removeAll { it.key() == saved.key() }
            recentTracks.add(0, saved)
            while (recentTracks.size > 50) recentTracks.removeAt(recentTracks.lastIndex)
            saveSavedTracks(prefs, "recent_tracks", recentTracks)
        }
        val savedQueue = loadSavedTracks(prefs, "playback_queue")
        if (savedQueue.isNotEmpty()) {
            engine.restore(
                items = savedQueue.map { it.toQueueItem() },
                startIndex = prefs.getInt("playback_index", 0),
                position = prefs.getLong("playback_position", 0L),
                duration = prefs.getLong("playback_duration", 0L),
                quality = prefs.getString("playback_quality_label", "") ?: "",
                shuffleMode = prefs.getBoolean("playback_shuffle", false),
                repeatMode = prefs.getBoolean("playback_repeat_one", false)
            )
            if (autoplayOnOpen && engine.index in engine.queue.indices) {
                engine.playAt(engine.index, engine.positionMs)
            }
        }
        loadRecommended()
        if (cookie.isNotBlank()) loadAccount()
        if (qqCookie.isNotBlank()) loadQqAccount()
        if (kugouCookie.isNotBlank()) {
            Platforms.kugouCookie = kugouCookie
            scope.launch {
                val list = withContext(Dispatchers.IO) { Platforms.kugouUserPlaylists() }
                if (list.isNotEmpty()) {
                    kugouPlaylists.clear()
                    kugouPlaylists.addAll(list)
                }
            }
        }
        if (sodaCookie.isNotBlank()) Platforms.sodaCookie = sodaCookie
        if (biliCookie.isNotBlank()) loadBiliAccount()
        if (kuwoCookie.isNotBlank()) {
            Platforms.kuwoCookie = kuwoCookie
            scope.launch {
                val list = withContext(Dispatchers.IO) { Platforms.kuwoUserPlaylists() }
                if (list.isNotEmpty()) {
                    kuwoPlaylists.clear()
                    kuwoPlaylists.addAll(list)
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        var lastTickMs = android.os.SystemClock.elapsedRealtime()
        var lastKey = ""
        var rankTrack: SavedTrack? = null
        var rankPendingSeconds = 0
        fun flushRankSeconds() {
            val track = rankTrack
            val seconds = rankPendingSeconds
            rankPendingSeconds = 0
            if (track == null || seconds <= 0 || track.localUri.isNotBlank()) return
            val rankToken = prefs.getString("zy_token", "") ?: ""
            if (rankToken.isBlank()) return
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        zyApiJson("rank/report", rankToken, JSONObject()
                            .put("key", track.key()).put("title", track.title)
                            .put("artist", track.artist).put("cover", track.coverUrl)
                            .put("source", track.source).put("plays", 0).put("seconds", seconds))
                    }
                }
            }
        }
        while (true) {
            delay(1000)
            val nowMs = android.os.SystemClock.elapsedRealtime()
            val item = engine.queue.getOrNull(engine.index)
            if (engine.playing && item != null && engine.currentTitle.isNotBlank()) {
                val saved = item.toSavedTrack()
                val elapsedSec = if (saved.key() == lastKey) {
                    ((nowMs - lastTickMs) / 1000L).toInt().coerceIn(0, 3600)
                } else 1
                if (elapsedSec > 0) PlayStats.recordSeconds(prefs, saved, elapsedSec)
                if (rankTrack?.key() != saved.key()) {
                    flushRankSeconds()
                    rankTrack = saved
                }
                rankPendingSeconds += elapsedSec
                if (rankPendingSeconds >= 30) flushRankSeconds()
                lastKey = saved.key()
            } else {
                flushRankSeconds()
                rankTrack = null
                lastKey = ""
            }
            lastTickMs = nowMs
        }
    }
    LaunchedEffect(engine.currentTitle, engine.currentArtist, engine.currentNeteaseId, engine.currentQqMid, statusLyricsEnabled) {
        val curItem0 = engine.queue.getOrNull(engine.index)
        val key = listOf(
            curItem0?.source.orEmpty(), curItem0?.extraId.orEmpty(),
            engine.currentNeteaseId?.toString().orEmpty(), engine.currentQqMid,
            engine.currentTitle, engine.currentArtist
        ).joinToString("|")
        if (engine.currentTitle.isBlank()) {
            StatusLyricsStore.key = ""
            StatusLyricsStore.lines = emptyList()
            return@LaunchedEffect
        }
        if (!statusLyricsEnabled) return@LaunchedEffect
        if (StatusLyricsStore.key == key) return@LaunchedEffect
        StatusLyricsStore.key = key
        StatusLyricsStore.lines = emptyList()
        val list = withContext(Dispatchers.IO) {
            val curItem = engine.queue.getOrNull(engine.index)
            when {
                curItem?.source == "bilibili" -> Bilibili.lyrics(curItem.extraId)
                curItem?.source == "kugou" -> Platforms.kugouLyrics(engine.currentTitle, engine.currentArtist, curItem.extraId, engine.durationMs)
                curItem?.source == "kuwo" -> Platforms.kuwoLyrics(curItem.extraId, engine.currentTitle, engine.currentArtist)
                curItem?.lyricsText?.isNotBlank() == true -> Platforms.parseLrc(curItem.lyricsText)
                curItem?.source == "soda" -> Platforms.sodaLyrics(curItem.extraId)
                engine.currentQqMid.isNotBlank() -> QqMusic.fetchLyrics(engine.currentQqMid, qqCookie.ifBlank { null })
                else -> engine.currentNeteaseId?.let { Netease.fetchLyrics(it, cookie.ifBlank { null }) } ?: emptyList()
            }
        }
        if (StatusLyricsStore.key == key) StatusLyricsStore.lines = list
    }
    LaunchedEffect(statusLyricsEnabled, statusLyricsColor, statusLyricsX, statusLyricsY, statusLyricsWidth, statusLyricsSize, statusLyricsPreview) {
        val appContext = context.applicationContext
        if (!statusLyricsEnabled) {
            StatusBarLyricsOverlay.hide(appContext)
            return@LaunchedEffect
        }
        while (true) {
            val curItem1 = engine.queue.getOrNull(engine.index)
            val curKey = listOf(
                curItem1?.source.orEmpty(), curItem1?.extraId.orEmpty(),
                engine.currentNeteaseId?.toString().orEmpty(), engine.currentQqMid,
                engine.currentTitle, engine.currentArtist
            ).joinToString("|")
            val line = if (engine.playing && StatusLyricsStore.key == curKey) {
                StatusLyricsStore.lines.lastOrNull { it.timeMs <= engine.positionMs + 80 }?.text.orEmpty()
            } else ""
            when {
                line.isNotBlank() -> StatusBarLyricsOverlay.show(
                    appContext, line, statusLyricsColor, statusLyricsX, statusLyricsY, statusLyricsWidth, statusLyricsSize
                )
                statusLyricsPreview -> StatusBarLyricsOverlay.show(
                    appContext, "状态栏歌词预览", statusLyricsColor, statusLyricsX, statusLyricsY, statusLyricsWidth, statusLyricsSize
                )
                else -> StatusBarLyricsOverlay.hide(appContext)
            }
            delay(200)
        }
    }
    LaunchedEffect(cookie, quality) {
        engine.onNeedUrl = { songId -> Netease.fetchSongUrl(songId, cookie.ifBlank { null }, if (engine.dataSaver && !engine.manualQualityOverride && isMobileDataNetwork(context)) "standard" else quality) }
    }
    LaunchedEffect(qqCookie, qqQuality) {
        engine.onNeedQqUrl = { mid, mediaMid -> QqMusic.fetchSongUrl(mid, mediaMid, qqCookie.ifBlank { null }, if (engine.dataSaver && !engine.manualQualityOverride && isMobileDataNetwork(context)) "qq96" else qqQuality) }
    }
    LaunchedEffect(playSource) {
        engine.playSource = playSource
        engine.onNeedPluginUrl = { item ->
            val platform = if (item.qqMid.isNotBlank()) "qq" else "netease"
            val info = org.json.JSONObject()
                .put("name", item.title)
                .put("singer", item.artist)
                .put("source", if (platform == "qq") "tx" else "wy")
                .put("songmid", if (platform == "qq") item.qqMid else item.neteaseId?.toString().orEmpty())
                .put("id", if (platform == "qq") item.qqMid else item.neteaseId?.toString().orEmpty())
                .put("strMediaMid", item.qqMediaMid)
                .put("albumName", item.album)
                .put("album", item.album)
                .put("img", item.coverUrl)
                .put("pic", item.coverUrl)
                .put("interval", 0)
            LxPluginEngine.fetchMusicUrl(context, platform, info, if (engine.dataSaver && !engine.manualQualityOverride && isMobileDataNetwork(context)) "128k" else pluginQuality)
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            savePlaybackState()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            savePlaybackState()
            engine.release()
        }
    }
    LaunchedEffect(toast) {
        if (toast.isNotBlank()) {
            delay(3000)
            toast = ""
        }
    }
    var easterEggKey by remember { mutableStateOf("") }
    LaunchedEffect(engine.currentTitle, engine.currentArtist, engine.playing) {
        val title = engine.currentTitle
        val key = title + "|" + engine.currentArtist
        if (engine.playing && title.isNotBlank() && key != easterEggKey &&
            listOf("杂口", "杂鱼", "雑魚").any { title.contains(it) } || title.contains("zako", ignoreCase = true)
        ) {
            easterEggKey = key
            toast = "❤️杂鱼～杂鱼～❤️"
        }
    }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1700)
        showSplash = false
    }

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topRouteForStatus = routeStack.lastOrNull()
    LaunchedEffect(topRouteForStatus, darkTheme, flowBackground) {
        val activity = context as? android.app.Activity
        activity?.window?.let { window ->
            WindowInsetsControllerCompat(window, window.decorView).apply {
                val whiteIcons = topRouteForStatus is AppRoute.Playlist || topRouteForStatus is AppRoute.LocalGroup ||
                    (topRouteForStatus is AppRoute.Player && flowBackground)
                isAppearanceLightStatusBars = if (whiteIcons) false else !darkTheme
                isAppearanceLightNavigationBars = if (whiteIcons) false else !darkTheme
            }
        }
    }
    val floatingBackdropLayer = rememberGraphicsLayer()
    val floatingBackdropTopPx = remember { mutableFloatStateOf(0f) }
    val floatingBackdropEnabled = floatingBottomBar
    Box(modifier = Modifier.fillMaxSize().background(Paper)) {
        Column(modifier = Modifier.fillMaxSize()
            .then(if (floatingBackdropEnabled) Modifier.drawWithContent {
                val stripPx = minOf(size.height, 180.dp.toPx())
                val topPx = size.height - stripPx
                if (floatingBackdropTopPx.floatValue != topPx) floatingBackdropTopPx.floatValue = topPx
                floatingBackdropLayer.record(size = IntSize(size.width.toInt().coerceAtLeast(1), stripPx.toInt().coerceAtLeast(1))) {
                    translate(top = -topPx) {
                        drawRect(Paper, topLeft = Offset(0f, topPx), size = androidx.compose.ui.geometry.Size(size.width, stripPx))
                        this@drawWithContent.drawContent()
                    }
                }
                drawContent()
            } else Modifier)
            .padding(top = statusBarPadding, bottom = if (floatingBottomBar) 0.dp else navBarPadding)) {
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (slideInHorizontally(tween(280)) { if (targetState > initialState) it / 4 else -it / 4 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(220)) { if (targetState > initialState) -it / 4 else it / 4 } + fadeOut(tween(180)))
                    },
                    label = "main-tab"
                ) { currentTab ->
                    when (currentTab) {
                        0 -> HomeScreen(
                            engine = engine, recommended = recommended, sections = homeSections, sectionsLoading = recommendedLoading,
                            onSearch = { push(AppRoute.Search(0)) },
                            onAlbums = { push(AppRoute.Search(2)) },
                            onLocal = { push(AppRoute.Local()) },
                            onFavorites = { push(AppRoute.Playlist(playlist = NeteasePlaylist(-1L, "喜欢的歌曲", favoriteTracks.firstOrNull()?.coverUrl.orEmpty(), favoriteTracks.size, 0, source = "local", liked = true), kind = "favorites", subtitle = "本地歌单", collectable = false)) },
                            onPlaylist = { push(AppRoute.Playlist(it)) },
                            onMorePlaylists = { push(AppRoute.MorePlaylists) },
                            onRadar = {
                                if (cookie.isBlank()) toast = "请先登录网易云"
                                else push(AppRoute.Playlist(NeteasePlaylist(3136952023L, "私人雷达", "https://p1.music.126.net/J5Gf2W1XSuwOS0gegA9ryA==/109951168645398914.jpg", 35, 0L)))
                            }
                        )
                        1 -> PlaylistsScreen(
                            playlists = (myPlaylists + qqPlaylists + kugouPlaylists + kuwoPlaylists + biliPlaylists + syncedPlatformPlaylists).distinctBy { it.source + ":" + it.id + ":" + it.extraId },
                            collectedPlaylists = collectedPlaylists,
                            recommended = recommended,
                            favoriteTracks = favoriteTracks,
                            recentTracks = recentTracks,
                            engine = engine,
                            cookie = cookie, qqCookie = qqCookie,
                            onToggleFavoriteTrack = { track -> toggleFavoriteTrack(track) },
                            loggedIn = cookie.isNotBlank() || qqCookie.isNotBlank() || kugouCookie.isNotBlank() || kuwoCookie.isNotBlank() || biliCookie.isNotBlank(), loading = accountLoading,
                            onSearch = { push(AppRoute.Search(0)) },
                            onPlaylist = { push(AppRoute.Playlist(it)) },
                            onOpenCustom = { name ->
                                val customTracks = loadCustomPlaylistTracks(prefs, name)
                                push(
                                    AppRoute.Playlist(
                                        playlist = NeteasePlaylist(
                                            id = name.hashCode().toLong(), name = name,
                                            coverUrl = customPlaylistCoverPath(prefs, name).ifBlank { customTracks.firstOrNull()?.coverUrl.orEmpty() },
                                            trackCount = customTracks.size, playCount = 0L, source = "local"
                                        ),
                                        subtitle = "本地歌单",
                                        collectable = false,
                                        customName = name
                                    )
                                )
                            },
                            onOpenFavorites = { push(AppRoute.Playlist(playlist = NeteasePlaylist(-1L, "喜欢的歌曲", favoriteTracks.firstOrNull()?.coverUrl.orEmpty(), favoriteTracks.size, 0, source = "local", liked = true), kind = "favorites", subtitle = "本地歌单", collectable = false)) },
                            onOpenRecent = { push(AppRoute.Playlist(playlist = NeteasePlaylist(-3L, "最近播放", recentTracks.firstOrNull()?.coverUrl.orEmpty(), recentTracks.size, 0, source = "local"), kind = "recent", subtitle = "本地歌单", collectable = false)) },
                            onLogin = { tab = 3 },
                            onRefreshRecommended = { loadRecommended() },
                            onToast = { toast = it }
                        )
                        2 -> LocalMusicScreen(engine, onBack = { tab = 0 }, onOpenGroup = { title, subtitle, songs -> push(AppRoute.LocalGroup(title, subtitle, songs)) }) { toast = it }
                        else -> MineScreen(
                            zyName = zyName, zyAvatar = zyAvatar, zyEmail = zyEmail, zyLoggedIn = zyToken.isNotBlank(),
                            onZyLogin = {
                                val state = java.util.UUID.randomUUID().toString().replace("-", "")
                                prefs.edit().putString("zy_auth_state", state).apply()
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://zymusic.cv/Auth/?client=app&state=" + state)))
                                }.onFailure { toast = "没有可用的浏览器" }
                            },
                            onZyAvatarPicked = { uri ->
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) { zyUploadAvatar(context, uri, zyToken) } }
                                        .onSuccess { url ->
                                            zyAvatar = url
                                            prefs.edit().putString("zy_avatar", url).apply()
                                            toast = "头像已同步"
                                        }
                                        .onFailure { toast = it.message ?: "头像上传失败" }
                                }
                            },
                            onZyLogout = {
                                val oldToken = zyToken
                                zyToken = ""; zyName = ""; zyAvatar = ""; zyEmail = ""; zyCreated = ""; zyPro = false
                                prefs.edit().remove("zy_token").remove("zy_name").remove("zy_avatar").remove("zy_email").remove("zy_created").apply()
                                scope.launch { runCatching { withContext(Dispatchers.IO) { zyApiJson("auth/logout", oldToken, JSONObject()) } } }
                                toast = "已退出登录"
                            },
                            onOpenUserCenter = { push(AppRoute.UserCenter) },
                            onGoSource = { push(AppRoute.Settings("source")) },
                            playlistCount = run { val pv = UiState.playlistVersion; (myPlaylists + qqPlaylists + kugouPlaylists + kuwoPlaylists + biliPlaylists + syncedPlatformPlaylists).distinctBy { it.source + ":" + it.id + ":" + it.extraId }.size + collectedPlaylists.size + loadCustomPlaylistNames(prefs).size },
                            favoriteCount = favoriteTracks.size,
                            onFavorites = { push(AppRoute.Playlist(playlist = NeteasePlaylist(-1L, "喜欢的歌曲", favoriteTracks.firstOrNull()?.coverUrl.orEmpty(), favoriteTracks.size, 0, source = "local", liked = true), kind = "favorites", subtitle = "本地歌单", collectable = false)) },
                            onSettings = { push(AppRoute.Settings()) },
                            onPlaylists = { tab = 1 },
                            onStats = { push(AppRoute.Stats) },
                            onRank = { push(AppRoute.Rank) },
                            onDownloads = { push(AppRoute.Downloads) },
                            onToast = { toast = it }
                        )
                    }
                }
            }
            if (!floatingBottomBar) BottomNav(tab) { tab = it }
        }

        val playerInStack = routeStack.any { it is AppRoute.Player }
        if (floatingBottomBar && !showSplash && !UiState.multiSelectActive && topRouteForStatus !is AppRoute.Settings) {
            FloatingBottomNav(
                tab = tab,
                coverUrl = engine.currentCover,
                hasSong = engine.currentTitle.isNotBlank(),
                playing = engine.playing,
                backdropLayer = floatingBackdropLayer,
                backdropTopPx = floatingBackdropTopPx.floatValue,
                onSelect = {
                    tab = it
                    if (!playerInStack) routeStack.clear()
                },
                onVinylClick = {
                    playerCapsuleBottom = 92.dp
                    suppressCapsuleEnter = false
                    push(AppRoute.Player)
                },
                onCoverExpandDrag = { fraction ->
                    if (routeStack.none { it is AppRoute.Player }) {
                        playerCapsuleBottom = 92.dp
                        suppressCapsuleEnter = false
                        playerGestureActive = true
                        push(AppRoute.Player)
                    }
                    scope.launch { playerExpansion.snapTo(fraction.coerceIn(0f, 1f)) }
                },
                onCoverExpandRelease = { velocityY -> releasePlayerExpansion(velocityY, opening = true) },
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 0.dp)
                    .padding(bottom = navBarPadding + 10.dp)
                    .zIndex(if (playerInStack) 5f else 15f)
            )
        }

        routeStack.forEachIndexed { routeIndex, route ->
            val isTop = routeIndex == routeStack.lastIndex
            if (route is AppRoute.Player) {
                LaunchedEffect(playerClosing) {
                    if (playerClosing) {
                        playerExpansion.animateTo(0f, playerSpring)
                        suppressCapsuleEnter = true
                        routeStack.remove(route)
                        playerClosing = false
                    } else if (!playerGestureActive) {
                        playerExpansion.animateTo(1f, playerSpring)
                    }
                }
            }
            val expansion = if (route is AppRoute.Player) playerExpansion.value else 1f
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
                    .alpha(if (isTop || (routeStack.lastOrNull() is AppRoute.Player && routeIndex == routeStack.lastIndex - 1)) 1f else 0f)
                    .zIndex(if (route is AppRoute.Player) 10f else 0f)
                    .then(if (floatingBackdropEnabled && route !is AppRoute.Player && (isTop || (routeStack.lastOrNull() is AppRoute.Player && routeIndex == routeStack.lastIndex - 1))) Modifier.drawWithContent {
                        val stripPx = minOf(size.height, 180.dp.toPx())
                        val topPx = size.height - stripPx
                        if (floatingBackdropTopPx.floatValue != topPx) floatingBackdropTopPx.floatValue = topPx
                        floatingBackdropLayer.record(size = IntSize(size.width.toInt().coerceAtLeast(1), stripPx.toInt().coerceAtLeast(1))) {
                            translate(top = -topPx) { this@drawWithContent.drawContent() }
                        }
                        drawContent()
                    } else Modifier)
            ) {
              if (route is AppRoute.Player) {
                val e = expansion.coerceIn(0f, 1f)
                val miniHeight = if (floatingBottomBar) 44.dp else 40.dp
                val miniWidth = if (floatingBottomBar) 44.dp else maxWidth - 16.dp
                val miniX = if (floatingBottomBar) (maxWidth - 44.dp) / 2 else 8.dp
                val miniY = if (floatingBottomBar) maxHeight - navBarPadding - 60.dp
                    else maxHeight - navBarPadding - playerCapsuleBottom - miniHeight
                val settledFullScreen = e >= 0.999f && !playerClosing
                val restingCorner by animateDpAsState(
                    targetValue = if (settledFullScreen) 0.dp else 28.dp,
                    animationSpec = if (settledFullScreen) tween(180, easing = FastOutSlowInEasing) else snap(),
                    label = "player-resting-corner"
                )
                val radius = if (settledFullScreen) restingCorner
                    else if (floatingBottomBar) (22f * (1f - e) + 28f * e).dp else (24f * (1f - e) + 28f * e).dp
                val surfaceWidth = miniWidth * (1f - e) + maxWidth * e
                val surfaceHeight = miniHeight * (1f - e) + maxHeight * e
                val surfaceShape = RoundedCornerShape(radius)
                val screenWidth = maxWidth
                val screenHeight = maxHeight
                Box(
                    modifier = Modifier
                        .offset(x = miniX * (1f - e), y = miniY * (1f - e))
                        .size(surfaceWidth, surfaceHeight)
                        .background(
                            Brush.horizontalGradient(listOf(ChipBg, CardBg, CardBg)),
                            surfaceShape
                        )
                        .background(
                            (if (flowBackground) Color.Black else Paper).copy(alpha = e),
                            surfaceShape
                        )
                        .clip(surfaceShape)
                ) {
                    Box(
                        modifier = Modifier
                            .wrapContentSize(Alignment.TopStart, unbounded = true)
                            .requiredSize(screenWidth, screenHeight)
                    ) {
                    NowPlayingScreen(
                        active = isTop,
                        expansion = e,
                        flowBackground = flowBackground,
                        flowTone = flowTone,
                        engine = engine,
                        qqCookie = qqCookie,
                        cookie = cookie,
                        isFavorite = currentSavedTrack()?.let { track -> favoriteTracks.any { it.key() == track.key() } } == true,
                        onToggleFavorite = { toggleFavoriteCurrent() },
                        quality = quality,
                        qqQuality = qqQuality,
                        pluginQuality = pluginQuality,
                        onQualityChange = { q ->
                            val changed = quality != q
                            quality = q
                            prefs.edit().putString("netease_quality", q).apply()
                            engine.manualQualityOverride = true
                            val cur = engine.queue.getOrNull(engine.index)
                            if (changed && engine.playing && cur != null && cur.qqMid.isBlank() && cur.source == "netease") engine.playAt(engine.index, engine.positionMs)
                        },
                        onQqQualityChange = { q ->
                            val changed = qqQuality != q
                            qqQuality = q
                            prefs.edit().putString("qq_quality", q).apply()
                            engine.manualQualityOverride = true
                            val cur = engine.queue.getOrNull(engine.index)
                            if (changed && engine.playing && cur != null && cur.qqMid.isNotBlank()) engine.playAt(engine.index, engine.positionMs)
                        },
                        onPluginQualityChange = { q ->
                            val changed = pluginQuality != q
                            pluginQuality = q
                            prefs.edit().putString("plugin_quality", q).apply()
                            engine.manualQualityOverride = true
                            if (changed && engine.playing && engine.playSource == "plugin" && engine.queue.isNotEmpty()) engine.playAt(engine.index, engine.positionMs)
                        },
                        onToast = { toast = it },
                        onClose = { popRoute() },
                        dynamicCoverEnabled = dynamicCoverEnabled,
                        playSource = playSource,
                        onPlaySourceChange = { source ->
                            val changed = playSource != source
                            playSource = source
                            engine.playSource = source
                            prefs.edit().putString("play_source", source).apply()
                            val cur = engine.queue.getOrNull(engine.index)
                            if (changed && engine.playing && cur != null && cur.localUri == null && cur.source !in listOf("local", "apple", "youtube", "spotify")) engine.playAt(engine.index, engine.positionMs)
                        },
                        onHandleDrag = { fraction ->
                            playerGestureActive = true
                            scope.launch { playerExpansion.snapTo(fraction.coerceIn(0f, 1f)) }
                        },
                        onHandleRelease = { velocityY -> releasePlayerExpansion(velocityY, opening = false) }
                    )
                    }
                    val miniAlpha = (1f - e / 0.34f).coerceIn(0f, 1f)
                    if (floatingBottomBar && miniAlpha > 0f) {
                        Box(
                            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = miniAlpha },
                            contentAlignment = Alignment.Center
                        ) {
                            CoverImage(
                                engine.currentCover,
                                Modifier.size(44.dp).clip(CircleShape)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            )
                        }
                    } else if (miniAlpha > 0f) {
                        Column(
                            modifier = Modifier.fillMaxWidth().height(miniHeight)
                                .graphicsLayer { alpha = miniAlpha }
                                .blur((e * 24f).dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CoverImage(
                                    engine.currentCover,
                                    Modifier.size(30.dp).clip(RoundedCornerShape(15.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(engine.currentTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(engine.currentArtist, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                    Icon(painterResource(R.drawable.ic_player_previous), contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp))
                                }
                                Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(30.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painterResource(if (engine.playing) R.drawable.ic_player_pause else R.drawable.ic_player_play),
                                            contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                    Icon(painterResource(R.drawable.ic_player_next), contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }
              } else Box(
                modifier = Modifier.fillMaxSize()
                    .background(Paper)
                    .padding(
                        top = if (route is AppRoute.Playlist || route is AppRoute.LocalGroup) 0.dp else statusBarPadding,
                        bottom = navBarPadding
                    )
              ) {
                AnimatedRoute {
                    when (route) {
                        is AppRoute.Playlist -> Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                            PlaylistDetailScreen(
                                playlist = route.playlist, engine = engine, cookie = cookie, qqCookie = qqCookie,
                                tracksLoader = when {
                                    route.kind == "recent" -> {
                                        {
                                            recentTracks.map {
                                                NeteaseTrack(
                                                    id = it.neteaseId ?: 0L, name = it.title, artists = it.artist,
                                                    album = it.album, coverUrl = it.coverUrl, durationMs = 0L,
                                                    source = it.source, qqMid = it.qqMid, qqMediaMid = it.qqMediaMid,
                                                    extraId = it.extraId, localUri = it.localUri
                                                )
                                            }
                                        }
                                    }
                                    route.kind == "favorites" -> {
                                        {
                                            favoriteTracks.map {
                                                NeteaseTrack(
                                                    id = it.neteaseId ?: 0L, name = it.title, artists = it.artist,
                                                    album = it.album, coverUrl = it.coverUrl, durationMs = 0L,
                                                    source = it.source, qqMid = it.qqMid, qqMediaMid = it.qqMediaMid,
                                                    extraId = it.extraId, localUri = it.localUri
                                                )
                                            }
                                        }
                                    }
                                    route.customName != null -> {
                                        {
                                            loadCustomPlaylistTracks(prefs, route.customName).map {
                                                NeteaseTrack(
                                                    id = it.neteaseId ?: 0L, name = it.title, artists = it.artist,
                                                    album = it.album, coverUrl = it.coverUrl, durationMs = 0L,
                                                    source = it.source, qqMid = it.qqMid, qqMediaMid = it.qqMediaMid,
                                                    extraId = it.extraId, localUri = it.localUri
                                                )
                                            }
                                        }
                                    }
                                    route.kind == "album" -> {
                                        {
                                            withContext(Dispatchers.IO) {
                                                when (route.playlist.source) {
                                                    "qq" -> QqMusic.fetchAlbumTracks(route.playlist.extraId, route.playlist.name, qqCookie.ifBlank { null })
                                                    "kugou" -> Platforms.kugouAlbumTracks(route.playlist.extraId.ifBlank { route.playlist.id.toString() })
                                                    "kuwo" -> Platforms.kuwoAlbumTracks(route.playlist.name, "")
                                                    "apple" -> AppleMusic.albumTracks(context, route.playlist.extraId)
                                                    "youtube" -> YouTubeMusic.browseTracks(route.playlist.extraId)
                                                    "spotify" -> Spotify.albumTracks(context, route.playlist.extraId)
                                                    "soda" -> Platforms.sodaSearch(route.playlist.name).filter { it.album == route.playlist.name }
                                                        .ifEmpty { Platforms.sodaSearch(route.playlist.name) }
                                                    else -> Netease.fetchAlbumTracks(route.playlist.id, cookie.ifBlank { null })
                                                }
                                            }
                                        }
                                    }
                                    route.kind == "artist" -> {
                                        {
                                            withContext(Dispatchers.IO) {
                                                when (route.playlist.source) {
                                                    "qq" -> runCatching {
                                                        QqMusic.searchSongs(route.playlist.name, qqCookie.ifBlank { null })
                                                            .filter { it.artists.contains(route.playlist.name, true) }
                                                            .ifEmpty { QqMusic.searchSongs(route.playlist.name, qqCookie.ifBlank { null }) }
                                                    }.getOrDefault(emptyList())
                                                    "kugou" -> Platforms.kugouArtistTracks(route.playlist.extraId.ifBlank { route.playlist.id.toString() })
                                                    "kuwo" -> Platforms.kuwoArtistTracks(route.playlist.name)
                                                    "apple" -> AppleMusic.artistTopSongs(context, route.playlist.extraId)
                                                    "youtube" -> YouTubeMusic.browseTracks(route.playlist.extraId)
                                                    "spotify" -> Spotify.artistTopSongs(context, route.playlist.extraId)
                                                    "soda" -> Platforms.sodaSearch(route.playlist.name)
                                                    else -> Netease.fetchArtistTopSongs(route.playlist.id, cookie.ifBlank { null })
                                                }
                                            }
                                        }
                                    }
                                    else -> null
                                },
                                coverKind = route.kind,
                                subtitlePrefix = route.subtitle,
                                playLabel = route.playLabel,
                                collectable = route.collectable,
                                isCollected = collectedPlaylists.any { it.source == route.playlist.source && it.id == route.playlist.id },
                                onToggleCollect = { toggleCollectPlaylist(route.playlist) },
                                favoriteTracks = favoriteTracks,
                                onToggleFavoriteTrack = { track -> toggleFavoriteTrack(track) },
                                customName = route.customName,
                                onBack = { popRoute() }, onToast = { toast = it }
                            )
                        }
                        is AppRoute.LocalGroup -> Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                            PlaylistDetailScreen(
                                playlist = NeteasePlaylist(-2L, route.title, "", route.songs.size, 0L, source = "local"),
                                engine = engine, cookie = cookie, qqCookie = qqCookie,
                                tracksLoader = {
                                    route.songs.map {
                                        NeteaseTrack(
                                            id = it.id, name = it.title, artists = it.artist,
                                            album = it.album, coverUrl = it.coverUrl, durationMs = it.durationMs,
                                            source = "local", localUri = it.uri.toString()
                                        )
                                    }
                                },
                                coverKind = "local",
                                subtitlePrefix = route.subtitle,
                                collectable = false,
                                favoriteTracks = favoriteTracks,
                                onToggleFavoriteTrack = { track -> toggleFavoriteTrack(track) },
                                onBack = { popRoute() }, onToast = { toast = it }
                            )
                        }
                        is AppRoute.Local -> Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                            LocalMusicScreen(engine, forceScan = route.forceScan, onBack = { popRoute() }, onOpenGroup = { title, subtitle, songs -> push(AppRoute.LocalGroup(title, subtitle, songs)) }) { toast = it }
                        }
                        AppRoute.MorePlaylists -> MorePlaylistsScreen(
                            playlists = recommended,
                            loading = recommendedLoading,
                            onBack = { popRoute() },
                            onRefresh = { loadRecommended() },
                            onPlaylist = { push(AppRoute.Playlist(it)) }
                        )
                        is AppRoute.Saved -> SavedTracksScreen(
                            title = route.title,
                            tracks = if (route.title == "我喜欢") favoriteTracks else recentTracks,
                            engine = engine,
                            onBack = { popRoute() },
                            onRemove = { track ->
                                if (route.title == "我喜欢") {
                                    favoriteTracks.remove(track)
                                    saveSavedTracks(prefs, "favorite_tracks", favoriteTracks)
                                } else {
                                    recentTracks.remove(track)
                                    saveSavedTracks(prefs, "recent_tracks", recentTracks)
                                }
                            },
                            onClear = {
                                if (route.title == "我喜欢") {
                                    favoriteTracks.clear()
                                    saveSavedTracks(prefs, "favorite_tracks", favoriteTracks)
                                } else {
                                    recentTracks.clear()
                                    saveSavedTracks(prefs, "recent_tracks", recentTracks)
                                }
                            }
                        )
                        AppRoute.Stats -> PlayStatsScreen(onBack = { popRoute() })
                        AppRoute.Rank -> PlayRankScreen(engine = engine, onBack = { popRoute() }, onToast = { toast = it }, onOpenStats = { push(AppRoute.Stats) })
                        AppRoute.Downloads -> DownloadManagerScreen(engine = engine, onBack = { popRoute() }, onToast = { toast = it })
                        AppRoute.UserCenter -> UserCenterScreen(
                            zyName = zyName, zyAvatar = zyAvatar, zyEmail = zyEmail, zyCreated = zyCreated, zyToken = zyToken, zyPro = zyPro,
                            platformPlaylists = (myPlaylists + qqPlaylists + kugouPlaylists + kuwoPlaylists + biliPlaylists).distinctBy { it.source + ":" + it.id + ":" + it.extraId },
                            onPlaylistsSynced = {
                                favoriteTracks.clear(); favoriteTracks.addAll(loadSavedTracks(prefs, "favorite_tracks"))
                                collectedPlaylists.clear(); collectedPlaylists.addAll(loadCollectedPlaylists(prefs))
                                syncedPlatformPlaylists.clear(); syncedPlatformPlaylists.addAll(loadCollectedPlaylists(prefs, "synced_platform_playlists"))
                            },
                            onSyncApplied = {
                                cookie = prefs.getString("netease_cookie", "") ?: ""
                                qqCookie = prefs.getString("qq_cookie", "") ?: ""
                                qqNickname = prefs.getString("qq_nickname", "") ?: ""
                                kugouCookie = prefs.getString("kugou_cookie", "") ?: ""
                                sodaCookie = prefs.getString("soda_cookie", "") ?: ""
                                kuwoCookie = prefs.getString("kuwo_cookie", "") ?: ""
                                biliCookie = prefs.getString("bilibili_cookie", "") ?: ""
                                biliNickname = prefs.getString("bilibili_nickname", "") ?: ""
                                quality = prefs.getString("netease_quality", "lossless") ?: "lossless"
                                qqQuality = prefs.getString("qq_quality", "qqflac") ?: "qqflac"
                                pluginQuality = prefs.getString("plugin_quality", "320k") ?: "320k"
                                fadeSec = prefs.getInt("fade_duration_sec", 0)
                                engine.fadeSec = fadeSec
                                effect = prefs.getString("audio_effect", "original") ?: "original"
                                eqMode = prefs.getString("eq_mode", "system") ?: "system"
                                eqGains = (prefs.getString("eq_custom_gains", "0,0,0,0,0") ?: "0,0,0,0,0")
                                    .split(",").mapNotNull { it.trim().toIntOrNull() }
                                    .let { if (it.size == 5) it else listOf(0, 0, 0, 0, 0) }
                                dspGains = (prefs.getString("eq_dsp_gains", "") ?: "")
                                    .split(",").mapNotNull { it.trim().toIntOrNull() }
                                    .let { if (it.size == 10) it else List(10) { 0 } }
                                engine.effectPreset = effect
                                engine.customEqGains = eqGains
                                engine.dspEqGains = dspGains
                                engine.updateEqMode(eqMode)
                                playSource = prefs.getString("play_source", "official") ?: "official"
                                engine.playSource = playSource
                                dataSaver = prefs.getBoolean("data_saver", false)
                                engine.dataSaver = dataSaver
                                dynamicCoverEnabled = prefs.getBoolean("dynamic_cover_enabled", false)
                                Platforms.kugouCookie = kugouCookie
                                Platforms.sodaCookie = sodaCookie
                                if (cookie.isNotBlank()) loadAccount()
                                if (qqCookie.isNotBlank()) loadQqAccount()
                                if (biliCookie.isNotBlank()) loadBiliAccount()
                                loadRecommended()
                            },
                            onBack = { popRoute() },
                            onAvatarPicked = { uri ->
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) { zyUploadAvatar(context, uri, zyToken) } }
                                        .onSuccess { url -> zyAvatar = url; prefs.edit().putString("zy_avatar", url).apply(); toast = "头像已同步" }
                                        .onFailure { toast = it.message ?: "头像上传失败" }
                                }
                            },
                            onUserUpdated = { user -> saveZyUser(user) },
                            onToast = { toast = it }
                        )
                        is AppRoute.Settings -> SettingsScreen(
                            active = isTop,
                            initialPage = route.page,
                            themeMode = themeMode,
                            onThemeModeChange = { mode ->
                                themeMode = mode
                                prefs.edit().putString("theme_mode", mode).apply()
                            },
                            quality = quality,
                            effect = effect,
                            onQualityChange = { q ->
                                val changed = quality != q
                                quality = q
                                prefs.edit().putString("netease_quality", q).apply()
                                engine.manualQualityOverride = true
                                val cur = engine.queue.getOrNull(engine.index)
                                if (changed && engine.playing && cur != null && cur.qqMid.isBlank() && cur.source == "netease") engine.playAt(engine.index, engine.positionMs)
                            },
                            qqQuality = qqQuality,
                            onQqQualityChange = { q ->
                                val changed = qqQuality != q
                                qqQuality = q
                                prefs.edit().putString("qq_quality", q).apply()
                                engine.manualQualityOverride = true
                                val cur = engine.queue.getOrNull(engine.index)
                                if (changed && engine.playing && cur != null && cur.qqMid.isNotBlank()) engine.playAt(engine.index, engine.positionMs)
                            },
                            onEffectChange = { value ->
                                effect = value
                                prefs.edit().putString("audio_effect", value).apply()
                                engine.updateEffectPreset(value)
                            },
                            eqMode = eqMode,
                            onEqModeChange = { mode ->
                                eqMode = mode
                                prefs.edit().putString("eq_mode", mode).apply()
                                engine.updateEqMode(mode)
                            },
                            dspGains = dspGains,
                            eqExtras = eqExtras,
                            onEqExtrasChange = { extras ->
                                eqExtras = extras
                                prefs.edit().putString("eq_extras", extras.joinToString(",")).apply()
                                engine.updateDspExtras(extras)
                            },
                            dynamicCoverEnabled = dynamicCoverEnabled,
                            onDynamicCoverChange = { enabled ->
                                dynamicCoverEnabled = enabled
                                prefs.edit().putBoolean("dynamic_cover_enabled", enabled).apply()
                            },
                            onDspEqChange = { gains ->
                                dspGains = gains
                                effect = "custom"
                                prefs.edit().putString("eq_dsp_gains", gains.joinToString(","))
                                    .putString("audio_effect", "custom").apply()
                                engine.updateDspEq(gains)
                            },
                            pluginQuality = pluginQuality,
                            onPluginQualityChange = { q ->
                                val changed = pluginQuality != q
                                pluginQuality = q
                                prefs.edit().putString("plugin_quality", q).apply()
                                engine.manualQualityOverride = true
                                if (changed && engine.playing && engine.playSource == "plugin" && engine.queue.isNotEmpty()) engine.playAt(engine.index, engine.positionMs)
                            },
                            fadeSec = fadeSec,
                            onFadeChange = { sec ->
                                fadeSec = sec
                                prefs.edit().putInt("fade_duration_sec", sec).apply()
                                engine.fadeSec = sec
                            },
                            eqGains = eqGains,
                            onEqChange = { gains ->
                                eqGains = gains
                                effect = "custom"
                                prefs.edit().putString("eq_custom_gains", gains.joinToString(","))
                                    .putString("audio_effect", "custom").apply()
                                engine.updateCustomEq(gains)
                            },
                            onClearHistory = {
                                prefs.edit().remove("search_history").apply()
                                toast = "搜索历史已清空"
                            },
                            onClearRecent = {
                                recentTracks.clear()
                                saveSavedTracks(prefs, "recent_tracks", recentTracks)
                                toast = "最近播放已清空"
                            },
                            resumeAfterInterrupt = resumeAfterInterrupt,
                            keepAlive = keepAlive,
                            simultaneousPlay = simultaneousPlay,
                            autoplayOnOpen = autoplayOnOpen,
                            pauseOnHeadsetDisconnect = pauseOnHeadsetDisconnect,
                            dataReminder = dataReminder,
                            dataSaver = dataSaver,
                            flowBackground = flowBackground,
                            onFlowBackgroundChange = { value ->
                                flowBackground = value
                                prefs.edit().putBoolean("flow_background", value).apply()
                            },
                            flowTone = flowTone,
                            onFlowToneChange = { value ->
                                flowTone = value
                                prefs.edit().putString("flow_tone", value).apply()
                            },
                            capsuleTint = capsuleTint,
                            onCapsuleTintChange = { value ->
                                capsuleTint = value
                                prefs.edit().putBoolean("capsule_tint", value).apply()
                            },
                            floatingBottomBar = floatingBottomBar,
                            onFloatingBottomBarChange = { value ->
                                floatingBottomBar = value
                                prefs.edit().putBoolean("floating_bottom_bar", value).apply()
                            },
                            statusLyricsEnabled = statusLyricsEnabled,
                            statusLyricsColor = statusLyricsColor,
                            statusLyricsX = statusLyricsX,
                            statusLyricsY = statusLyricsY,
                            statusLyricsWidth = statusLyricsWidth,
                            statusLyricsSize = statusLyricsSize,
                            onStatusLyricsChange = { enabled, color, x, y, width, size ->
                                statusLyricsEnabled = enabled
                                statusLyricsColor = color
                                statusLyricsX = x
                                statusLyricsY = y
                                statusLyricsWidth = width
                                statusLyricsSize = size
                                prefs.edit().putBoolean("status_lyrics_enabled", enabled)
                                    .putInt("status_lyrics_color", color)
                                    .putFloat("status_lyrics_x", x)
                                    .putFloat("status_lyrics_y", y)
                                    .putFloat("status_lyrics_width", width)
                                    .putFloat("status_lyrics_size", size).apply()
                            },
                            onStatusLyricsPreview = { statusLyricsPreview = it },
                            onPlaybackSettingChange = { key, value ->
                                when (key) {
                                    "resume" -> { resumeAfterInterrupt = value; prefs.edit().putBoolean("resume_after_interrupt", value).apply() }
                                    "keepAlive" -> { keepAlive = value; prefs.edit().putBoolean("keep_alive", value).apply() }
                                    "simultaneous" -> { simultaneousPlay = value; prefs.edit().putBoolean("simultaneous_play", value).apply() }
                                    "autoplay" -> { autoplayOnOpen = value; prefs.edit().putBoolean("autoplay_on_open", value).apply() }
                                    "headset" -> { pauseOnHeadsetDisconnect = value; prefs.edit().putBoolean("pause_on_headset_disconnect", value).apply() }
                                    "dataReminder" -> { dataReminder = value; prefs.edit().putBoolean("data_reminder", value).apply() }
                                    "dataSaver" -> { dataSaver = value; prefs.edit().putBoolean("data_saver", value).apply() }
                                }
                            },
                            themeColorName = themeColorName,
                            monetEnabled = monetEnabled,
                            onMonetChange = { enabled ->
                                monetEnabled = enabled
                                prefs.edit().putBoolean("monet_enabled", enabled).apply()
                            },
                            onThemeColorChange = { name ->
                                themeColorName = name
                                prefs.edit().putString("theme_color", name).apply()
                            },
                            musicSource = musicSource,
                            onMusicSourceChange = { source ->
                                musicSource = source
                                prefs.edit().putString("result_source", source).apply()
                            },
                            playSource = playSource,
                            onPlaySourceChange = { source ->
                                playSource = source
                                engine.playSource = source
                                prefs.edit().putString("play_source", source).apply()
                            },
                            neteaseLoggedIn = cookie.isNotBlank(),
                            qqLoggedIn = qqCookie.isNotBlank(),
                            qqNickname = qqNickname,
                            onQqLoginSuccess = { session ->
                                qqCookie = session.cookie
                                qqNickname = session.nickname
                                prefs.edit().putString("qq_cookie", session.cookie)
                                    .putString("qq_nickname", session.nickname).apply()
                                toast = "QQ 音乐登录成功"
                                loadRecommended()
                                loadQqAccount()
                            },
                            onQqLogout = {
                                qqCookie = ""
                                qqNickname = ""
                                qqProfile = null
                                qqPlaylists.clear()
                                prefs.edit().remove("qq_cookie").remove("qq_nickname")
                                    .remove("qq_avatar").remove("qq_vip").apply()
                                toast = "已退出 QQ 音乐登录"
                            },
                            kugouLoggedIn = kugouCookie.isNotBlank(),
                            sodaLoggedIn = sodaCookie.isNotBlank(),
                            onKugouLoginSuccess = { newCookie ->
                                kugouCookie = newCookie
                                Platforms.kugouCookie = newCookie
                                prefs.edit().putString("kugou_cookie", newCookie).apply()
                                toast = "酷狗登录成功"
                                scope.launch {
                                    val list = withContext(Dispatchers.IO) { Platforms.kugouUserPlaylists() }
                                    if (list.isNotEmpty()) {
                                        kugouPlaylists.clear()
                                        kugouPlaylists.addAll(list)
                                    }
                                }
                            },
                            onKugouLogout = {
                                kugouCookie = ""
                                Platforms.kugouCookie = ""
                                kugouPlaylists.clear()
                                prefs.edit().remove("kugou_cookie").apply()
                                toast = "已退出酷狗登录"
                            },
                            kuwoLoggedIn = kuwoCookie.isNotBlank(),
                            onKuwoLoginSuccess = { newCookie ->
                                kuwoCookie = newCookie
                                Platforms.kuwoCookie = newCookie
                                prefs.edit().putString("kuwo_cookie", newCookie).apply()
                                toast = "酷我登录成功"
                                scope.launch {
                                    val list = withContext(Dispatchers.IO) { Platforms.kuwoUserPlaylists() }
                                    if (list.isNotEmpty()) {
                                        kuwoPlaylists.clear()
                                        kuwoPlaylists.addAll(list)
                                    } else {
                                        toast = "酷我已登录，歌单暂时没拿到，可先用搜索和推荐"
                                    }
                                }
                            },
                            onKuwoLogout = {
                                kuwoCookie = ""
                                Platforms.kuwoCookie = ""
                                kuwoPlaylists.clear()
                                prefs.edit().remove("kuwo_cookie").apply()
                                toast = "已退出酷我登录"
                            },
                            onSodaLoginSuccess = { newCookie ->
                                sodaCookie = newCookie
                                Platforms.sodaCookie = newCookie
                                prefs.edit().putString("soda_cookie", newCookie).apply()
                                toast = "汽水音乐登录成功"
                            },
                            onSodaLogout = {
                                sodaCookie = ""
                                Platforms.sodaCookie = ""
                                prefs.edit().remove("soda_cookie").apply()
                                toast = "已退出汽水音乐登录"
                            },
                            biliLoggedIn = biliCookie.isNotBlank(),
                            biliNickname = biliNickname,
                            onBiliLoginSuccess = { newCookie ->
                                biliCookie = newCookie
                                Bilibili.loginCookie = newCookie
                                prefs.edit().putString("bilibili_cookie", newCookie).apply()
                                toast = "哔哩哔哩登录成功"
                                loadBiliAccount()
                            },
                            onBiliLogout = {
                                biliCookie = ""
                                biliNickname = ""
                                Bilibili.loginCookie = ""
                                biliPlaylists.clear()
                                prefs.edit().remove("bilibili_cookie").remove("bilibili_nickname").apply()
                                toast = "已退出哔哩哔哩登录"
                            },
                            onNeteaseLoginSuccess = { newCookie ->
                                cookie = newCookie
                                prefs.edit().putString("netease_cookie", newCookie).apply()
                                loadAccount()
                                loadRecommended()
                            },
                            onNeteaseLogout = {
                                cookie = ""
                                profile = null
                                myPlaylists.clear()
                                prefs.edit().putString("netease_cookie", "").apply()
                                toast = "已退出网易云登录"
                            },
                            onToast = { toast = it },
                            onBack = { popRoute() }
                        )
                        is AppRoute.Search -> SearchScreen(
                            active = isTop,
                            engine = engine,
                            qqCookie = qqCookie,
                            musicSource = musicSource,
                            cookie = cookie,
                            initialTab = route.initialTab,
                            onClose = { popRoute() },
                            onPlaylist = { push(AppRoute.Playlist(it)) },
                            onAlbum = { album ->
                                push(
                                    AppRoute.Playlist(
                                        playlist = NeteasePlaylist(album.id, album.name, album.coverUrl, 0, 0, source = album.source, extraId = album.extraId),
                                        kind = "album",
                                        subtitle = platformLabel(album.source) + " · 专辑 · " + album.artist,
                                        collectable = false
                                    )
                                )
                            },
                            onArtist = { artist ->
                                push(
                                    AppRoute.Playlist(
                                        playlist = NeteasePlaylist(artist.id, artist.name, artist.avatarUrl, artist.musicCount, 0, source = artist.source, extraId = artist.extraId),
                                        kind = "artist",
                                        subtitle = platformLabel(artist.source) + " · 歌手" + if (artist.albumCount > 0) " · " + artist.albumCount + " 张专辑" else "",
                                        playLabel = "播放热门",
                                        collectable = false
                                    )
                                )
                            },
                            onToast = { toast = it }
                        )
                        AppRoute.Player -> NowPlayingScreen(
                            active = isTop,
                            flowBackground = flowBackground,
                            flowTone = flowTone,
                            engine = engine,
                            qqCookie = qqCookie,
                            cookie = cookie,
                            isFavorite = currentSavedTrack()?.let { track -> favoriteTracks.any { it.key() == track.key() } } == true,
                            onToggleFavorite = { toggleFavoriteCurrent() },
                            quality = quality,
                        qqQuality = qqQuality,
                        pluginQuality = pluginQuality,
                        onQualityChange = { q ->
                            val changed = quality != q
                            quality = q
                            prefs.edit().putString("netease_quality", q).apply()
                            engine.manualQualityOverride = true
                            val cur = engine.queue.getOrNull(engine.index)
                            if (changed && engine.playing && cur != null && cur.qqMid.isBlank() && cur.source == "netease") engine.playAt(engine.index, engine.positionMs)
                        },
                        onQqQualityChange = { q ->
                            val changed = qqQuality != q
                            qqQuality = q
                            prefs.edit().putString("qq_quality", q).apply()
                            engine.manualQualityOverride = true
                            val cur = engine.queue.getOrNull(engine.index)
                            if (changed && engine.playing && cur != null && cur.qqMid.isNotBlank()) engine.playAt(engine.index, engine.positionMs)
                        },
                        onPluginQualityChange = { q ->
                            val changed = pluginQuality != q
                            pluginQuality = q
                            prefs.edit().putString("plugin_quality", q).apply()
                            engine.manualQualityOverride = true
                            if (changed && engine.playing && engine.playSource == "plugin" && engine.queue.isNotEmpty()) engine.playAt(engine.index, engine.positionMs)
                        },
                            onToast = { toast = it },
                            onClose = { popRoute() },
                            dynamicCoverEnabled = dynamicCoverEnabled,
                        playSource = playSource,
                        onPlaySourceChange = { source ->
                            val changed = playSource != source
                            playSource = source
                            engine.playSource = source
                            prefs.edit().putString("play_source", source).apply()
                            val cur = engine.queue.getOrNull(engine.index)
                            if (changed && engine.playing && cur != null && cur.localUri == null && cur.source !in listOf("local", "apple", "youtube", "spotify")) engine.playAt(engine.index, engine.positionMs)
                        },
                            onGoModels = { push(AppRoute.Settings("models")) }
                        )
                    }
                }
              }
            }
        }

        LaunchedEffect(suppressCapsuleEnter, routeStack.size) {
            if (suppressCapsuleEnter && routeStack.none { it is AppRoute.Player }) {
                delay(400)
                suppressCapsuleEnter = false
            }
        }
        val topRoute = routeStack.lastOrNull()
        val capsuleBottom by androidx.compose.animation.core.animateDpAsState(
            targetValue = (if (routeStack.any { it is AppRoute.Player }) playerCapsuleBottom else if (routeStack.isEmpty()) (if (floatingBottomBar) 92.dp else 62.dp) else 16.dp) + navBarPadding,
            animationSpec = tween(360),
            label = "capsule-bottom"
        )
        if (!floatingBottomBar && !showSplash && !UiState.multiSelectActive && topRoute !is AppRoute.Settings && (topRoute !is AppRoute.Player || playerGestureActive)) {
            AnimatedVisibility(
                visible = engine.currentTitle.isNotBlank(),
                enter = if (suppressCapsuleEnter) androidx.compose.animation.EnterTransition.None
                    else slideInVertically(tween(320)) { it } + fadeIn(tween(240)),
                exit = slideOutVertically(tween(240)) { it } + fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = capsuleBottom)
                    .zIndex(20f)
                    .graphicsLayer { alpha = if (routeStack.any { it is AppRoute.Player }) 0f else 1f }
            ) {
                CapsulePlayer(
                    engine = engine,
                    tintEnabled = capsuleTint,
                    onOpen = {
                        playerCapsuleBottom = if (routeStack.isEmpty()) (if (floatingBottomBar) 92.dp else 62.dp) else 16.dp
                        suppressCapsuleEnter = false
                        push(AppRoute.Player)
                    },
                    onExpandDrag = { fraction ->
                        if (routeStack.none { it is AppRoute.Player }) {
                            playerCapsuleBottom = if (routeStack.isEmpty()) (if (floatingBottomBar) 92.dp else 62.dp) else 16.dp
                            suppressCapsuleEnter = false
                            playerGestureActive = true
                            push(AppRoute.Player)
                        }
                        scope.launch { playerExpansion.snapTo(fraction.coerceIn(0f, 1f)) }
                    },
                    onExpandRelease = { velocityY -> releasePlayerExpansion(velocityY, opening = true) }
                )
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(520)),
            modifier = Modifier.fillMaxSize()
        ) {
            SplashScreen()
        }

        zyUpdate?.let { upd ->
            val force = upd.optBoolean("force_update")
            ZyAlertDialog(
                icon = Icons.Filled.Notifications,
                title = "发现新版本 " + upd.optString("version"),
                confirmText = "立即更新",
                dismissText = if (force) null else "稍后再说",
                onConfirm = {
                    val url = upd.optString("download_url")
                    if (url.isNotBlank()) runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    if (!force) zyUpdate = null
                },
                onDismissRequest = { if (!force) zyUpdate = null }
            ) {
                ZyDialogBodyText(upd.optString("changelog").ifBlank { "有新版本可用" })
            }
        }
        zyAnnouncement?.let { ann ->
            ZyAlertDialog(
                icon = Icons.Filled.Notifications,
                title = ann.optString("title").ifBlank { "公告" },
                confirmText = "确定",
                onConfirm = {
                    prefs.edit().putString("zy_ann_seen", ann.optInt("id").toString() + ":" + ann.optString("updated_at")).apply()
                    zyAnnouncement = null
                },
                onDismissRequest = {
                    prefs.edit().putString("zy_ann_seen", ann.optInt("id").toString() + ":" + ann.optString("updated_at")).apply()
                    zyAnnouncement = null
                }
            ) {
                ZyDialogBodyText(ann.optString("content"))
            }
        }
        if (showDataReminderDialog) {
            ZyAlertDialog(
                icon = Icons.Outlined.Speed,
                title = "正在使用移动数据播放",
                confirmText = "知道了",
                onConfirm = { showDataReminderDialog = false },
                onDismissRequest = { showDataReminderDialog = false }
            ) {
                ZyDialogBodyText("当前未连接 Wi-Fi，播放音乐会消耗移动数据流量。可在设置-播放设置里开启「数据播放自动省流」。")
            }
        }
        AnimatedVisibility(
            visible = toast.isNotBlank(),
            enter = slideInVertically(tween(240)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(bottom = if (floatingBottomBar) 82.dp else if (routeStack.isEmpty() && engine.currentTitle.isNotBlank()) 172.dp else 84.dp)
        ) {
            Surface(color = Color.Black.copy(alpha = 0.78f), shape = RoundedCornerShape(18.dp), shadowElevation = 8.dp) {
                Text(
                    toast, color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SplashScreen() {
    val context = LocalContext.current
    val customSplash = remember {
        val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        val file = File(context.filesDir, "splash_custom.jpg")
        if (prefs.getBoolean("splash_custom_enabled", false) && file.exists()) {
            BitmapFactory.decodeFile(file.absolutePath)?.let { bitmap ->
                Triple(
                    bitmap,
                    prefs.getFloat("splash_scale", 1f),
                    prefs.getFloat("splash_offset_x", 0f) to prefs.getFloat("splash_offset_y", 0f)
                )
            }
        } else null
    }
    if (customSplash != null) {
        Box(modifier = Modifier.fillMaxSize().background(Paper)) {
            Image(
                bitmap = customSplash.first.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer(
                    scaleX = customSplash.second,
                    scaleY = customSplash.second,
                    translationX = customSplash.third.first,
                    translationY = customSplash.third.second
                )
            )
        }
        return
    }
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.82f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 180f),
        label = "splash-logo"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(650),
        label = "splash-alpha"
    )
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(ChipBg, Paper, CardBg))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(contentAlpha)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon),
                contentDescription = "ZYMusic",
                modifier = Modifier.size(132.dp)
                    .graphicsLayer(scaleX = logoScale, scaleY = logoScale)
                    .clip(RoundedCornerShape(32.dp))
            )
            Spacer(Modifier.height(22.dp))
            Text("ZYMusic", color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("与音乐相伴，遇见更好的自己", color = Muted, fontSize = 14.sp)
        }
        Text(
            "Youyun",
            color = Muted.copy(alpha = 0.72f),
            fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 34.dp).alpha(contentAlpha)
        )
    }
}

@Composable
fun BottomNav(tab: Int, onSelect: (Int) -> Unit) {
    Surface(color = Paper, shadowElevation = 0.dp) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp)) {
            val items = listOf(
                Triple(Icons.Outlined.Home, "主页", 0),
                Triple(Icons.Outlined.LibraryMusic, "歌单", 1),
                Triple(Icons.Outlined.Folder, "本地", 2),
                Triple(Icons.Outlined.Person, "我的", 3)
            )
            items.forEach { (icon, label, index) ->
                Column(
                    modifier = Modifier.weight(1f).clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val iconScale by animateFloatAsState(if (tab == index) 1.12f else 1f, spring(), label = "nav-icon")
                    Icon(
                        icon, contentDescription = label,
                        tint = if (tab == index) VinylOrange else Muted,
                        modifier = Modifier.size(26.dp).graphicsLayer(scaleX = iconScale, scaleY = iconScale)
                    )
                }
            }
        }
    }
}


@Composable
fun FloatingBottomNav(
    tab: Int,
    coverUrl: String,
    hasSong: Boolean,
    playing: Boolean,
    backdropLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    backdropTopPx: Float = 0f,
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
    val blurInsetPx = with(androidx.compose.ui.platform.LocalDensity.current) { blurInset.toPx() }
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().height(56.dp)
            .onGloballyPositioned { barOffset = it.positionInRoot() }
            .clip(shape)
    ) {
        if (Build.VERSION.SDK_INT >= 31) {
            Canvas(
                modifier = Modifier.offset(x = -blurInset, y = -blurInset)
                    .requiredSize(maxWidth + blurInset * 2, 56.dp + blurInset * 2)
                    .blur(24.dp)
            ) {
                drawContext.canvas.save()
                drawContext.canvas.translate(-(barOffset.x - blurInsetPx), -(barOffset.y - blurInsetPx - backdropTopPx))
                drawLayer(backdropLayer)
                drawContext.canvas.restore()
            }
            Box(modifier = Modifier.fillMaxSize().background(
                (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = 0.55f)
            ))
        } else {
            val frostSample = rememberGraphicsLayer()
            val frostHorizontal = rememberGraphicsLayer()
            val frostVertical = rememberGraphicsLayer()
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = (density * 5f).coerceAtLeast(4f)
                val w = kotlin.math.ceil(size.width / step).toInt().coerceAtLeast(1)
                val h = kotlin.math.ceil(size.height / step).toInt().coerceAtLeast(1)
                for (layer in listOf(frostSample, frostHorizontal)) {
                    layer.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
                    layer.blendMode = androidx.compose.ui.graphics.BlendMode.Plus
                    layer.alpha = 0.2f
                }
                frostVertical.compositingStrategy = androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
                frostSample.record(size = IntSize(w + 4, h + 4)) {
                    translate(left = 2f, top = 2f) {
                        scale(1f / step, 1f / step, Offset.Zero) {
                            translate(left = -barOffset.x, top = -(barOffset.y - backdropTopPx)) {
                                drawLayer(backdropLayer)
                            }
                        }
                    }
                }
                frostHorizontal.record(size = IntSize(w, h + 4)) {
                    repeat(5) { i -> translate(left = -i.toFloat(), top = 0f) { drawLayer(frostSample) } }
                }
                frostVertical.record(size = IntSize(w, h)) {
                    repeat(5) { i -> translate(left = 0f, top = -i.toFloat()) { drawLayer(frostHorizontal) } }
                }
                clipRect { scale(step, step, Offset.Zero) { drawLayer(frostVertical) } }
            }
            Box(modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = 0.62f),
                    0.45f to (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = 0.72f),
                    1f to (if (IsDarkTheme) Color(0xFF1A2338) else Color.White).copy(alpha = 0.80f)
                )
            ))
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
            leftItems.forEach { (outlineIcon, filledIcon, index) ->
                Box(
                    modifier = Modifier.weight(1f).fillMaxSize().clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (tab == index) filledIcon else outlineIcon,
                        contentDescription = null,
                        tint = if (tab == index) selectedColor else unselectedColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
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
            rightItems.forEach { (outlineIcon, filledIcon, index) ->
                Box(
                    modifier = Modifier.weight(1f).fillMaxSize().clickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (tab == index) filledIcon else outlineIcon,
                        contentDescription = null,
                        tint = if (tab == index) selectedColor else unselectedColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

fun buildLyricSong(lyrics: List<Netease.LyricLine>, lyricAlign: String = "left", mainMode: String = "original"): LyricSong {
    val creditPattern = Regex("^\\s*(作词|作曲|编曲|制作人|制作|混音|母带|录音|和声编写|词曲|词|曲|Producer|Composer|Lyricist|Arranger)\\s*[:：].*")
    var creditCount = 0
    while (creditCount < lyrics.size - 1 && creditCount < 8 && creditPattern.matches(lyrics[creditCount].text)) creditCount++
    val credits = lyrics.take(creditCount).map { it.text.trim() }
    val body = lyrics.drop(creditCount)
    var hasTokens = false
    val lines = body.mapIndexed { index, line ->
        val startMs = line.timeMs
        val nextStartMs = body.getOrNull(index + 1)?.timeMs
        val endMs = if (line.syllables.size >= 2) {
            val rawEnd = line.syllables.maxOf { it.endMs }
            val capped = if (nextStartMs != null) minOf(rawEnd, nextStartMs) else rawEnd
            (if (nextStartMs != null) minOf(capped, nextStartMs) else capped).coerceAtLeast(startMs + 1)
        } else {
            val chars = line.text.count { !it.isWhitespace() }.coerceAtLeast(1)
            val estimated = startMs + (chars * 260).coerceIn(1500, 4500)
            val capped = if (nextStartMs != null) minOf(estimated, nextStartMs) else estimated
            (if (nextStartMs != null) minOf(capped, nextStartMs) else capped).coerceAtLeast(startMs + 1)
        }
        val tokens = if (mainMode == "original" && line.syllables.size >= 2) {
            hasTokens = true
            line.syllables.filter { nextStartMs == null || it.startMs < nextStartMs }.map { syllable ->
                LyricToken(
                    begin = syllable.startMs,
                    end = (if (nextStartMs != null) minOf(syllable.endMs, nextStartMs) else syllable.endMs).coerceAtLeast(syllable.startMs + 1),
                    text = syllable.text.trimEnd(),
                    spaceAfter = syllable.text.endsWith(" ")
                )
            }.filter { it.text.isNotEmpty() }
        } else emptyList()
        KtLyricLine(
            begin = startMs,
            end = endMs,
            main = LyricVoice(
                text = when {
                    mainMode == "translation" && line.translation.isNotBlank() -> line.translation
                    mainMode == "pronunciation" && line.pronunciation.isNotBlank() -> line.pronunciation
                    else -> line.text
                },
                tokens = tokens,
                translation = when (mainMode) {
                    "translation" -> if (line.translation.isNotBlank()) line.text else ""
                    else -> line.translation
                },
                pronunciation = if (mainMode == "pronunciation") "" else line.pronunciation
            ),
            duetRightAligned = when (lyricAlign) { "right" -> true; "left" -> false; else -> null }
        )
    }
    return LyricSong(
        timing = if (hasTokens) "Word" else "Line",
        duration = lines.lastOrNull()?.end ?: 0,
        lines = lines,
        credits = credits
    )
}

@Composable
fun LyricKtLyricsView(
    lyrics: List<Netease.LyricLine>,
    songKey: String,
    positionMs: Long,
    playing: Boolean,
    mainTextSizeSp: Float,
    focusCenterPx: Float?,
    onSeek: (Long) -> Unit,
    lyricAlign: String = "left",
    fontScale: Float = 1f,
    mainMode: String = "original",
    onLongPressLine: ((Int) -> Unit)? = null,
    selectedBegins: Set<Long> = emptySet()
) {
    val song = remember(songKey, lyrics.size, lyrics.firstOrNull()?.timeMs, lyrics.lastOrNull()?.timeMs, lyrics.sumOf { it.pronunciation.length }, lyricAlign, mainMode) { buildLyricSong(lyrics, lyricAlign, mainMode) }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            NativeLyricsView(context).apply {
                setTypography(
                    LyricTypography(
                        mainTextSizeSp = mainTextSizeSp * fontScale,
                        translationTextSizeSp = 17f,
                        leftContentInsetDp = if (lyricAlign == "center") 16f else 24f,
                        rightContentInsetDp = 16f,
                        centerAligned = lyricAlign == "center"
                    )
                )
                setFocusCenter(focusCenterPx)
                showAnnotations(true, true)
            }
        },
        update = { view ->
            view.onSeek = onSeek
            view.selectedLineBegins = selectedBegins
            view.onLyricLongPress = if (onLongPressLine == null) null else { begin ->
                val idx = lyrics.indexOfFirst { it.timeMs == begin }
                if (idx >= 0) { onLongPressLine(idx); true } else false
            }
            view.setTypography(
                LyricTypography(
                    mainTextSizeSp = mainTextSizeSp * fontScale,
                    translationTextSizeSp = 17f,
                    leftContentInsetDp = if (lyricAlign == "center") 16f else 24f,
                    rightContentInsetDp = 16f,
                    centerAligned = lyricAlign == "center"
                )
            )
            view.showAnnotations(true, true)
            val contentKey = songKey + "|" + lyricAlign + "|" + mainMode + "|" + lyrics.size + "|" + (lyrics.firstOrNull()?.timeMs ?: 0) + "|" + (lyrics.lastOrNull()?.timeMs ?: 0) + "|" + lyrics.sumOf { it.text.length + it.pronunciation.length }
            val previousTag = view.tag as? String
            when {
                previousTag == null || !previousTag.startsWith(songKey + "|") -> {
                    view.tag = contentKey
                    view.setFocusCenter(focusCenterPx)
                    view.setSong(song, positionMs, playing)
                }
                previousTag != contentKey -> {
                    view.tag = contentKey
                    view.replaceSong(song)
                    view.syncPlayback(positionMs, playing)
                }
                else -> view.syncPlayback(positionMs, playing)
            }
        }
    )
}

@Composable
fun GlowLyricsView(lyrics: List<Netease.LyricLine>, positionMs: Long, onSeek: (Long) -> Unit) {
    val listState = rememberLazyListState()
    val currentIndex = remember(lyrics, positionMs) {
        val idx = lyrics.indexOfLast { it.timeMs <= positionMs }
        if (idx < 0) 0 else idx
    }
    LaunchedEffect(currentIndex) {
        if (!listState.isScrollInProgress && lyrics.isNotEmpty()) {
            listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0))
        }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp)
    ) {
        itemsIndexed(lyrics, key = { index, line -> "$index-${line.timeMs}" }) { index, line ->
            val isCurrent = index == currentIndex
            val distance = kotlin.math.abs(index - currentIndex)
            val alpha by animateFloatAsState(
                targetValue = when {
                    isCurrent -> 1f
                    distance == 1 -> 0.45f
                    distance == 2 -> 0.30f
                    else -> 0.18f
                },
                animationSpec = tween(durationMillis = 450),
                label = "lyric-alpha"
            )
            val scale by animateFloatAsState(
                targetValue = if (isCurrent) 1f else 0.94f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
                label = "lyric-scale"
            )
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clickable { onSeek(line.timeMs) }
                    .padding(vertical = 10.dp)
                    .graphicsLayer(scaleX = scale, scaleY = scale, transformOrigin = TransformOrigin(0f, 0.5f))
                    .alpha(alpha)
            ) {
                if (isCurrent) {
                    val endMs = lyrics.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 4000)
                    val progress = if (endMs > line.timeMs) {
                        ((positionMs - line.timeMs).toFloat() / (endMs - line.timeMs)).coerceIn(0f, 1f)
                    } else 1f
                    val chars = line.text.toList()
                    val sungCount = (chars.size * progress).toInt()
                    Text(
                        text = androidx.compose.ui.text.buildAnnotatedString {
                            chars.forEachIndexed { charIndex, char ->
                                val color = if (charIndex < sungCount) Ink else Ink.copy(alpha = 0.35f)
                                pushStyle(androidx.compose.ui.text.SpanStyle(color = color))
                                append(char.toString())
                                pop()
                            }
                        },
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = line.text,
                        color = Ink,
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (line.translation.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = line.translation,
                        color = Muted,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CapsulePlayer(
    engine: PlayerEngine,
    tintEnabled: Boolean = false,
    onOpen: () -> Unit,
    onExpandDrag: (Float) -> Unit = {},
    onExpandRelease: (Float) -> Unit = {}
) {
    if (engine.currentTitle.isBlank()) return
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val screenHeightPx = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).zIndex(10f)
            .graphicsLayer(translationX = dragOffset.value)
            .pointerInput(engine.currentTitle) {
                val threshold = with(density) { 72.dp.toPx() }
                val maxDrag = with(density) { 110.dp.toPx() }
                var totalX = 0f
                var totalY = 0f
                var axis = 0
                var lastTime = 0L
                var velocityY = 0f
                detectDragGestures(
                    onDragStart = {
                        totalX = 0f
                        totalY = 0f
                        axis = 0
                        velocityY = 0f
                        lastTime = System.nanoTime()
                    },
                    onDragEnd = {
                        if (axis == 2) {
                            onExpandRelease(velocityY)
                        } else if (axis == 1) {
                            val offset = dragOffset.value
                            scope.launch {
                                when {
                                    offset <= -threshold -> engine.next()
                                    offset >= threshold -> engine.previous()
                                }
                                dragOffset.animateTo(0f, tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                            }
                        }
                        axis = 0
                    },
                    onDragCancel = {
                        if (axis == 2) onExpandRelease(0f)
                        scope.launch { dragOffset.animateTo(0f, tween(220)) }
                        axis = 0
                    },
                    onDrag = { change, dragAmount ->
                        totalX += dragAmount.x
                        totalY += dragAmount.y
                        if (axis == 0 && (kotlin.math.abs(totalX) > 12f || kotlin.math.abs(totalY) > 12f)) {
                            axis = if (kotlin.math.abs(totalY) >= kotlin.math.abs(totalX) * 0.6f) 2 else 1
                        }
                        if (axis != 0) {
                            change.consume()
                            val now = System.nanoTime()
                            val dt = (now - lastTime) / 1e9f
                            if (dt > 0.001f) {
                                velocityY = velocityY * 0.6f + (dragAmount.y / dt) * 0.4f
                            }
                            lastTime = now
                            if (axis == 1) {
                                scope.launch {
                                    dragOffset.snapTo(totalX.coerceIn(-maxDrag, maxDrag))
                                }
                            } else if (totalY < 0f) {
                                onExpandDrag((-totalY / (screenHeightPx * 0.72f)).coerceIn(0f, 1f))
                            } else {
                                onExpandDrag(0f)
                            }
                        }
                    }
                )
            }
    ) {
    val capsulePalette = rememberCoverPalette(engine.currentCover)
    val tintTarget = if (IsDarkTheme) lerp(capsulePalette.orb0, Color.Black, 0.42f)
        else lerp(capsulePalette.orb0, Color.White, 0.50f)
    val tintSoftTarget = if (IsDarkTheme) lerp(capsulePalette.orb1, Color.Black, 0.55f)
        else lerp(capsulePalette.orb1, Color.White, 0.70f)
    val capsuleTintColor by animateColorAsState(
        if (tintEnabled) tintTarget else ChipBg, tween(600), label = "capsule-tint"
    )
    val capsuleTintSoft by animateColorAsState(
        if (tintEnabled) tintSoftTarget else CardBg, tween(600), label = "capsule-tint-soft"
    )
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
            .background(
                Brush.horizontalGradient(listOf(capsuleTintColor, capsuleTintSoft, capsuleTintSoft)),
                RoundedCornerShape(24.dp)
            )
            .clickable { onOpen() }
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val coverScale by animateFloatAsState(if (engine.playing) 1f else 0.88f, spring(), label = "capsule-cover")
                CoverImage(
                    engine.currentCover,
                    Modifier.size(30.dp).graphicsLayer(scaleX = coverScale, scaleY = coverScale)
                        .clip(RoundedCornerShape(15.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(engine.currentTitle, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = androidx.compose.ui.text.TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
                    Text(engine.currentArtist, color = Muted, fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = androidx.compose.ui.text.TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
                }
                IconButton(onClick = { engine.previous() }, modifier = Modifier.size(36.dp)) {
                    Icon(painterResource(R.drawable.ic_player_previous), contentDescription = "上一首", tint = Ink, modifier = Modifier.size(22.dp))
                }
                Surface(color = if (tintEnabled) Color.White.copy(alpha = if (IsDarkTheme) 0.18f else 0.55f) else ChipBg, shape = CircleShape, modifier = Modifier.size(30.dp).clickable { engine.toggle() }) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(if (engine.playing) R.drawable.ic_player_pause else R.drawable.ic_player_play),
                            contentDescription = if (engine.playing) "暂停" else "播放", tint = Ink, modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = { engine.next() }, modifier = Modifier.size(36.dp)) {
                    Icon(painterResource(R.drawable.ic_player_next), contentDescription = "下一首", tint = Ink, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)

@Composable
private fun HomeFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) VinylOrange else ChipBg,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            label,
            color = if (selected) Color.White else Ink,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
        )
    }
}

private fun homeSectionKind(title: String): String = when {
    title.contains("排行榜") || title.contains("榜单") || title.contains("音乐区排行") -> "chart"
    title.contains("每日") || title.contains("私人") || title.contains("常听") ||
        title.contains("我的") || title.contains("收藏") || title.contains("稍后") ||
        title.contains("订阅") || title.contains("资料库") -> "personal"
    title.contains("推荐") || title.contains("精选") || title.contains("发现") ||
        title.contains("浏览") || title.contains("Mix") || title.contains("探索") ||
        title.contains("主题") -> "featured"
    else -> "category"
}

private fun homeShortTitle(title: String): String =
    title.substringAfter("·").trim().ifBlank { title }

private fun interleavePlaylists(
    sections: List<Pair<String, List<NeteasePlaylist>>>,
    limit: Int
): List<NeteasePlaylist> {
    val out = mutableListOf<NeteasePlaylist>()
    val seen = HashSet<String>()
    var index = 0
    while (out.size < limit) {
        var added = false
        for ((_, list) in sections) {
            val item = list.getOrNull(index) ?: continue
            added = true
            if (seen.add(item.source + ":" + item.id + ":" + item.extraId)) {
                out.add(item)
                if (out.size >= limit) break
            }
        }
        if (!added) break
        index++
    }
    return out
}

@Composable
private fun HomeSectionTitle(title: String, subtitle: String = "", onMore: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 14.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Ink)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = Muted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onMore != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onMore() }.padding(vertical = 6.dp)
            ) {
                Text("查看更多", color = Muted, fontSize = 13.sp)
                Icon(Icons.Filled.ChevronRight, contentDescription = "查看更多", tint = Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HomePlaylistCard(playlist: NeteasePlaylist, widthDp: Int = 128, onClick: () -> Unit) {
    Column(
        modifier = (if (widthDp > 0) Modifier.width(widthDp.dp) else Modifier.fillMaxWidth())
            .clickable { onClick() }
    ) {
        Box {
            CoverImage(
                playlist.coverUrl,
                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp)),
                small = true
            )
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
            ) {
                Text(
                    platformLabel(playlist.source),
                    color = Color.White, fontSize = 10.sp, maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                Text(
                    if (playlist.playCount > 0) formatCount(playlist.playCount)
                    else if (playlist.trackCount > 0) "${playlist.trackCount}首" else "",
                    color = Color.White, fontSize = 11.sp, maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            playlist.name, fontSize = 13.5.sp, color = Ink, maxLines = 2,
            overflow = TextOverflow.Ellipsis, lineHeight = 18.sp, modifier = Modifier.height(38.dp)
        )
    }
}

@Composable
private fun HomeWideCard(playlist: NeteasePlaylist, onClick: () -> Unit) {
    Box(
        modifier = Modifier.width(248.dp).height(156.dp)
            .clip(RoundedCornerShape(22.dp)).clickable { onClick() }
    ) {
        CoverImage(playlist.coverUrl, Modifier.fillMaxSize())
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                )
            )
        )
        Surface(
            color = Color.White.copy(alpha = 0.88f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
        ) {
            Text(
                platformLabel(playlist.source),
                color = Color(0xFF1B2340), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                playlist.name, color = Color.White, fontSize = 17.sp,
                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                if (playlist.playCount > 0) "${formatCount(playlist.playCount)} 次播放"
                else if (playlist.trackCount > 0) "${playlist.trackCount} 首" else platformLabel(playlist.source),
                color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp, maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeCompactRow(playlist: NeteasePlaylist, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }.padding(horizontal = 7.dp, vertical = 8.dp)
    ) {
        CoverImage(
            playlist.coverUrl,
            Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
            small = true
        )
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                playlist.name, color = Ink, fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                platformLabel(playlist.source) +
                    if (playlist.trackCount > 0) " · ${playlist.trackCount}首" else "",
                color = Muted, fontSize = 12.sp, maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeRankRow(rank: Int, playlist: NeteasePlaylist, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }.padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(
            rank.toString(),
            color = if (rank <= 3) VinylOrange else Muted,
            fontSize = if (rank <= 3) 20.sp else 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(34.dp)
        )
        CoverImage(
            playlist.coverUrl,
            Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
            small = true
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                playlist.name, color = Ink, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                platformLabel(playlist.source) +
                    if (playlist.playCount > 0) " · ${formatCount(playlist.playCount)} 次播放"
                    else if (playlist.trackCount > 0) " · ${playlist.trackCount}首" else "",
                color = Muted, fontSize = 12.sp, maxLines = 1
            )
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
    }
}

@Composable
fun HomeScreen(
    engine: PlayerEngine,
    recommended: List<NeteasePlaylist>,
    sections: List<Pair<String, List<NeteasePlaylist>>> = emptyList(),
    sectionsLoading: Boolean = false,
    onSearch: () -> Unit,
    onAlbums: () -> Unit,
    onLocal: () -> Unit,
    onFavorites: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onMorePlaylists: () -> Unit,
    onRadar: () -> Unit = {}
) {
    var platformFilter by remember { mutableStateOf("all") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    val sectionSnapshot = sections.toList()
    val presentSources = remember(sectionSnapshot) {
        resultSourceOrder.filter { src ->
            sectionSnapshot.any { sec -> sec.second.any { it.source == src } }
        }
    }
    val grouped = remember(sectionSnapshot, platformFilter) {
        val filtered = if (platformFilter == "all") sectionSnapshot
        else sectionSnapshot.map { (title, list) ->
            title to list.filter { it.source == platformFilter }
        }.filter { it.second.isNotEmpty() }
        filtered.groupBy { homeSectionKind(it.first) }
    }
    val personal = interleavePlaylists(grouped["personal"].orEmpty(), 8)
    val featured = interleavePlaylists(grouped["featured"].orEmpty(), 10)
        .ifEmpty { if (platformFilter == "all") recommended.take(10) else emptyList() }
    val charts = interleavePlaylists(grouped["chart"].orEmpty(), 6)
    val categories = grouped["category"].orEmpty()
    val activeCategory = categories.firstOrNull { it.first == selectedCategory }
        ?: categories.firstOrNull()
    val extraSections = remember(sectionSnapshot, platformFilter) {
        if (platformFilter == "all") emptyList()
        else sectionSnapshot
            .map { (title, list) -> title to list.filter { it.source == platformFilter } }
            .filter { it.second.isNotEmpty() && homeSectionKind(it.first) == "featured" }
            .drop(1)
            .take(3)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(10.dp))
                Surface(
                    color = ChipBg, shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).clickable { onSearch() }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Muted)
                        Spacer(Modifier.width(8.dp))
                        Text("搜索歌曲、歌手、专辑...", color = Muted, style = searchFieldTextStyle(14.sp))
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val bannerPagerState = rememberPagerState(pageCount = { 3 })
            LaunchedEffect(bannerPagerState) {
                while (true) {
                    delay(3000)
                    if (!bannerPagerState.isScrollInProgress) {
                        bannerPagerState.animateScrollToPage((bannerPagerState.currentPage + 1) % 3)
                    }
                }
            }
            var dailyImageSeed by remember { mutableLongStateOf(System.currentTimeMillis()) }
            val dailyContext = LocalContext.current
            val dailyPrefs = remember { dailyContext.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
            var dailyTextVisible by remember {
                mutableStateOf(!dailyPrefs.getBoolean("daily_image_text_hidden", false))
            }
            LaunchedEffect(bannerPagerState.currentPage) {
                if (bannerPagerState.currentPage == 2) {
                    dailyImageSeed = System.currentTimeMillis()
                }
            }
            Box {
                HorizontalPager(state = bannerPagerState, modifier = Modifier.fillMaxWidth().height(144.dp)) { page ->
                    if (page == 0) {
                        Box(
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                                .background(Brush.horizontalGradient(listOf(lerp(VinylOrange, Color.White, 0.18f), lerp(VinylOrange, Color.White, 0.55f))))
                                .clickable { onMorePlaylists() }
                                .padding(20.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                                Text("与音乐相伴", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text("在旋律中，遇见更好的自己", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                                Spacer(Modifier.height(12.dp))
                                Surface(color = Color.White.copy(alpha = 0.28f), shape = RoundedCornerShape(16.dp)) {
                                    Text("看看发现歌单", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                            Icon(
                                Icons.Filled.Album, contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(96.dp).align(Alignment.BottomEnd)
                            )
                        }
                    } else if (page == 1) {
                        Box(
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                                .background(Brush.horizontalGradient(listOf(lerp(VinylOrange, Color(0xFF8E6FD8), 0.45f), lerp(VinylOrange, Color(0xFFFF8FA3), 0.45f))))
                                .clickable { onRadar() }
                                .padding(20.dp)
                        ) {
                            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                                Text("私人雷达", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                Text("每日更新 · 35 首", color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                                Spacer(Modifier.height(12.dp))
                                Surface(color = Color.White.copy(alpha = 0.28f), shape = RoundedCornerShape(16.dp)) {
                                    Text("开始播放", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                            Icon(
                                Icons.Filled.Radar, contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(96.dp).align(Alignment.BottomEnd)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
                                .background(Brush.horizontalGradient(listOf(VinylOrange, lerp(VinylOrange, Color(0xFF8E6FD8), 0.55f))))
                                .clickable {
                                    if (dailyTextVisible) {
                                        dailyTextVisible = false
                                        dailyPrefs.edit().putBoolean("daily_image_text_hidden", true).apply()
                                    }
                                }
                        ) {
                            CoverImage(
                                "https://t.alcy.cc/moe?r=$dailyImageSeed",
                                Modifier.fillMaxSize(),
                                large = true
                            )
                            Box(
                                modifier = Modifier.fillMaxSize()
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.22f))
                                        )
                                    )
                            )
                            AnimatedVisibility(
                                visible = dailyTextVisible,
                                enter = fadeIn(tween(260)),
                                exit = fadeOut(tween(260)),
                                modifier = Modifier.align(Alignment.BottomStart)
                            ) {
                                Column(modifier = Modifier.padding(start = 20.dp, bottom = 22.dp)) {
                                    Text("每日美图", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text("点按隐藏文字", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(3) { index ->
                        val selected = bannerPagerState.currentPage == index
                        Box(
                            modifier = Modifier.height(6.dp).width(if (selected) 18.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.White.copy(alpha = if (selected) 0.95f else 0.45f))
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        if (presentSources.size > 1) {
            item(key = "home-platform-filter") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 14.dp)
                ) {
                    item {
                        HomeFilterChip("全部平台", platformFilter == "all") { platformFilter = "all" }
                    }
                    items(presentSources, key = { it }) { src ->
                        HomeFilterChip(platformLabel(src), platformFilter == src) { platformFilter = src }
                    }
                }
            }
        }
        if (personal.isNotEmpty()) {
            item(key = "home-personal") {
                HomeSectionTitle("为你准备", "每日推荐、我的歌单与收藏")
                Surface(color = CardBg, shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                        personal.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { playlist ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        HomeCompactRow(playlist) { onPlaylist(playlist) }
                                    }
                                }
                                repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
        if (featured.isNotEmpty()) {
            item(key = "home-featured") {
                HomeSectionTitle("精选推荐", "各平台编辑精选与热门歌单", onMorePlaylists)
                BoxWithConstraints {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(start = 20.dp, end = 0.dp),
                        modifier = Modifier.layout { measurable, constraints ->
                            val extra = 40.dp.roundToPx()
                            val placeable = measurable.measure(
                                constraints.copy(
                                    minWidth = constraints.maxWidth + extra,
                                    maxWidth = constraints.maxWidth + extra
                                )
                            )
                            layout(constraints.maxWidth, placeable.height) {
                                placeable.placeRelative(-extra / 2, 0)
                            }
                        }
                    ) {
                    items(
                        featured,
                        key = { it.source + ":" + it.id + ":" + it.extraId }
                    ) { playlist ->
                        HomeWideCard(playlist) { onPlaylist(playlist) }
                    }
                    }
                }
            }
        }
        if (charts.isNotEmpty()) {
            item(key = "home-charts") {
                HomeSectionTitle("排行榜", "现在大家都在听什么")
                Surface(color = CardBg, shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                        charts.forEachIndexed { index, playlist ->
                            HomeRankRow(index + 1, playlist) { onPlaylist(playlist) }
                        }
                    }
                }
            }
        }
        if (categories.isNotEmpty() && activeCategory != null) {
            item(key = "home-categories") {
                HomeSectionTitle("按心情选歌单", "风格、场景与流派分类")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(categories, key = { index, item -> index.toString() + "-" + item.first }) { _, (title, _) ->
                        HomeFilterChip(
                            homeShortTitle(title),
                            activeCategory.first == title
                        ) { selectedCategory = title }
                    }
                }
                Spacer(Modifier.height(16.dp))
                activeCategory.second.take(9).chunked(3).forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        row.forEach { playlist ->
                            Box(modifier = Modifier.weight(1f)) {
                                HomePlaylistCard(playlist, widthDp = 0) { onPlaylist(playlist) }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        itemsIndexed(extraSections, key = { index, item -> "extra-" + index + "-" + item.first }) { _, (title, list) ->
            HomeSectionTitle(homeShortTitle(title), platformLabel(list.first().source))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(
                    list.take(10),
                    key = { it.source + ":" + it.id + ":" + it.extraId }
                ) { playlist ->
                    HomePlaylistCard(playlist) { onPlaylist(playlist) }
                }
            }
        }
        if (sectionSnapshot.isEmpty()) {
            item(key = "home-loading") {
                if (sectionsLoading || recommended.isEmpty()) {
                    Text("歌单加载中…", color = Muted, modifier = Modifier.padding(vertical = 24.dp))
                }
            }
        }
        item(key = "home-bottom") { Spacer(Modifier.height(20.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    playlists: List<NeteasePlaylist>,
    collectedPlaylists: List<NeteasePlaylist> = emptyList(),
    recommended: List<NeteasePlaylist>,
    favoriteTracks: List<SavedTrack> = emptyList(),
    recentTracks: List<SavedTrack>,
    engine: PlayerEngine,
    loggedIn: Boolean,
    loading: Boolean,
    cookie: String = "",
    qqCookie: String = "",
    onToggleFavoriteTrack: (NeteaseTrack) -> Unit = {},
    onSearch: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onOpenCustom: (String) -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenRecent: () -> Unit = {},
    onLogin: () -> Unit,
    onRefreshRecommended: () -> Unit,
    onToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    var localQuery by rememberSaveable { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var platformFilter by remember { mutableStateOf("all") }
    var filterMenuOpen by remember { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("default") }
    var multiSelect by remember { mutableStateOf(false) }
    val selectedPlaylistKeys = remember { mutableStateListOf<String>() }
    var confirmDeletePlaylists by remember { mutableStateOf(false) }
    var showMultiOps by remember { mutableStateOf(false) }
    var showHiddenSheet by remember { mutableStateOf(false) }
    LaunchedEffect(multiSelect) { UiState.multiSelectActive = multiSelect }
    DisposableEffect(Unit) { onDispose { UiState.multiSelectActive = false } }
    var randomSeed by remember { mutableIntStateOf(0) }
    var showNewDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var customNames by remember { mutableStateOf(loadCustomPlaylistNames(prefs)) }
    var pinnedKeys by remember { mutableStateOf<Set<String>>(loadPrefStringSet(prefs, "pinned_playlists")) }
    var hiddenKeys by remember { mutableStateOf<Set<String>>(loadPrefStringSet(prefs, "hidden_playlists")) }
    var nameOverrides by remember { mutableStateOf<Map<String, String>>(loadPrefStringMap(prefs, "playlist_name_overrides")) }
    var coverOverrides by remember { mutableStateOf<Map<String, String>>(loadPrefStringMap(prefs, "playlist_cover_overrides")) }
    var opsKind by remember { mutableStateOf("") }
    var opsPlaylist by remember { mutableStateOf<NeteasePlaylist?>(null) }
    var opsCustomName by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf(false) }
    var pendingOpsCover by remember { mutableStateOf<Bitmap?>(null) }
    fun opsKey(): String = when (opsKind) {
        "recent" -> "recent"
        "fav" -> "fav"
        "custom" -> "custom:" + opsCustomName.orEmpty()
        else -> (opsPlaylist?.source ?: "") + ":" + (opsPlaylist?.id ?: 0L)
    }
    fun opsTitle(): String = when (opsKind) {
        "recent" -> nameOverrides["recent"] ?: "最近播放"
        "fav" -> nameOverrides["fav"] ?: "喜欢的歌曲"
        "custom" -> opsCustomName.orEmpty()
        else -> opsPlaylist?.let { nameOverrides[it.source + ":" + it.id] ?: it.name }.orEmpty()
    }
    fun opsCover(): String = when (opsKind) {
        "recent" -> coverOverrides["recent"] ?: recentTracks.firstOrNull()?.coverUrl.orEmpty()
        "fav" -> coverOverrides["fav"] ?: favoriteTracks.firstOrNull()?.coverUrl.orEmpty()
        "custom" -> opsCustomName?.let { customPlaylistCoverPath(prefs, it).ifBlank { loadCustomPlaylistTracks(prefs, it).firstOrNull()?.coverUrl.orEmpty() } }.orEmpty()
        else -> opsPlaylist?.let { coverOverrides[it.source + ":" + it.id] ?: it.coverUrl }.orEmpty()
    }
    val opsCoverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: return@runCatching null
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                    }.getOrNull()
                }
                if (bitmap != null) pendingOpsCover = bitmap else onToast("封面读取失败，换张图片试试")
            }
        }
    }
    val playlistVersion = UiState.playlistVersion
    LaunchedEffect(playlistVersion) { customNames = loadCustomPlaylistNames(prefs) }
    val allPlaylists = (playlists + collectedPlaylists)
        .distinctBy { it.source + ":" + it.id }
    val filteredOwn = allPlaylists.filter {
        (platformFilter == "all" || it.source == platformFilter) && (it.source + ":" + it.id) !in hiddenKeys
    }
    val sortedOwnBase = when (sortMode) {
        "name" -> filteredOwn.sortedBy { (nameOverrides[it.source + ":" + it.id] ?: it.name).lowercase() }
        "count" -> filteredOwn.sortedByDescending { it.trackCount }
        else -> filteredOwn
    }
    val sortedOwn = sortedOwnBase.sortedByDescending { (it.source + ":" + it.id) in pinnedKeys }
    val customVisible = (if (platformFilter == "all" || platformFilter == "local") customNames else emptyList())
        .filter { "custom:$it" !in hiddenKeys }
        .sortedByDescending { "custom:$it" in pinnedKeys }
    val showFavorites = (platformFilter == "all" || platformFilter == "local")
    val showRecent = (platformFilter == "all" || platformFilter == "local")
    val totalCount = sortedOwn.size + customVisible.size + (if (showFavorites) 1 else 0) + (if (showRecent) 1 else 0)
    val randomPlaylist = remember(sortedOwn, randomSeed) {
        if (sortedOwn.isEmpty()) null
        else sortedOwn[(randomSeed * 7919).mod(sortedOwn.size.coerceAtLeast(1))]
    }

    fun playPlaylist(playlist: NeteasePlaylist) {
        scope.launch {
            val list = runCatching {
                withContext(Dispatchers.IO) {
                    when (playlist.source) {
                        "qq" -> if (playlist.extraId.startsWith("hub:")) QqMusic.hubTracks(playlist.extraId, qqCookie.ifBlank { null }) else QqMusic.fetchPlaylistTracks(playlist.id, qqCookie.ifBlank { null })
                        "kugou" -> if (playlist.extraId.startsWith("hub:")) Platforms.kugouHubTracks(playlist.extraId) else Platforms.kugouPlaylistTracks(playlist.id)
                        "kuwo" -> if (playlist.extraId.startsWith("hub:")) Platforms.kuwoHubTracks(playlist.extraId) else Platforms.kuwoPlaylistTracks(playlist.id)
                        "bilibili" -> if (playlist.extraId.startsWith("hub:")) Bilibili.hubTracks(playlist.extraId) else Bilibili.fetchFavTracks(playlist.id)
                        "apple" -> if (playlist.extraId.startsWith("hub:")) AppleMusic.hubTracks(playlist.extraId) else AppleMusic.playlistTracks(context, playlist.extraId)
                        "youtube" -> if (playlist.extraId.startsWith("hub:")) YouTubeMusic.hubTracks(playlist.extraId) else YouTubeMusic.playlistTracks(playlist.extraId)
                        "spotify" -> if (playlist.extraId.startsWith("hub:")) Spotify.hubTracks(context, playlist.extraId) else Spotify.playlistTracks(context, playlist.extraId)
                        "soda" -> Platforms.sodaPlaylistTracks(playlist.extraId)
                        else -> if (playlist.extraId.startsWith("hub:")) Netease.hubTracks(playlist.extraId, cookie.ifBlank { null }) else Netease.fetchPlaylistTracks(playlist.id, cookie)
                    }
                }
            }.getOrDefault(emptyList())
            if (list.isEmpty()) onToast("这个歌单暂时没有拿到歌曲")
            else engine.playQueue(list.map { it.toQueueItem() }, 0)
        }
    }

    if (opsKind.isNotBlank()) {
        ModalBottomSheet(
            onDismissRequest = { opsKind = "" },
            containerColor = CardBg,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoverImage(opsCover(), Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(opsTitle(), color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            when (opsKind) {
                                "recent" -> "本地歌单 · ${recentTracks.size} 首"
                                "fav" -> "本地歌单 · ${favoriteTracks.size} 首"
                                "custom" -> "本地歌单 · ${opsCustomName?.let { loadCustomPlaylistTracks(prefs, it).size } ?: 0} 首"
                                else -> "${platformLabel(opsPlaylist?.source ?: "")} · ${opsPlaylist?.trackCount ?: 0} 首"
                            },
                            color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { opsKind = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                Spacer(Modifier.height(6.dp))
                val pinned = opsKey() in pinnedKeys
                listOf(
                    Triple(Icons.Outlined.PlayArrow, "播放") {
                        when (opsKind) {
                            "recent" -> if (recentTracks.isEmpty()) onToast("还没有最近播放") else engine.playQueue(recentTracks.map { it.toQueueItem() }, 0)
                            "fav" -> if (favoriteTracks.isEmpty()) onToast("还没有喜欢的歌曲") else engine.playQueue(favoriteTracks.map { it.toQueueItem() }, 0)
                            "custom" -> {
                                val list = opsCustomName?.let { loadCustomPlaylistTracks(prefs, it) }.orEmpty()
                                if (list.isEmpty()) onToast("这个歌单还没有歌曲") else engine.playQueue(list.map { it.toQueueItem() }, 0)
                            }
                            else -> opsPlaylist?.let { playPlaylist(it) }
                        }
                        opsKind = ""
                    },
                    Triple(Icons.Outlined.PushPin, if (pinned) "取消置顶" else "置顶歌单") {
                        val key = opsKey()
                        pinnedKeys = if (pinned) pinnedKeys - key else pinnedKeys + key
                        savePrefStringSet(prefs, "pinned_playlists", pinnedKeys)
                        onToast(if (pinned) "已取消置顶" else "已置顶歌单")
                        opsKind = ""
                    },
                    Triple(Icons.Outlined.Image, "修改封面") {
                        opsCoverPicker.launch("image/*")
                    },
                    Triple(Icons.Outlined.Edit, "重命名") {
                        renameTarget = true
                    }
                ).forEach { (icon, label, action) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { action() }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(18.dp))
                        Text(label, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    }
                }
                if (opsKind != "fav" && opsKind != "recent") {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            when (opsKind) {
                                "custom" -> {
                                    val name = opsCustomName.orEmpty()
                                    deleteCustomPlaylist(prefs, name)
                                    customNames = loadCustomPlaylistNames(prefs)
                                    pinnedKeys = loadPrefStringSet(prefs, "pinned_playlists")
                                    hiddenKeys = loadPrefStringSet(prefs, "hidden_playlists")
                                    nameOverrides = loadPrefStringMap(prefs, "playlist_name_overrides")
                                    coverOverrides = loadPrefStringMap(prefs, "playlist_cover_overrides")
                                    onToast("已删除歌单「$name」")
                                }
                                else -> {
                                    hiddenKeys = hiddenKeys + opsKey()
                                    savePrefStringSet(prefs, "hidden_playlists", hiddenKeys)
                                    onToast("已删除歌单「${opsTitle()}」")
                                }
                            }
                            opsKind = ""
                        }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color(0xFFE5484D), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(18.dp))
                        Text("删除", color = Color(0xFFE5484D), fontSize = 16.sp, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
    if (renameTarget) {
        var newName by remember(opsKind, opsCustomName, opsPlaylist?.id) { mutableStateOf(opsTitle()) }
        ZyAlertDialog(
            icon = Icons.Outlined.Edit,
            title = "重命名歌单",
            confirmText = "保存",
            dismissText = "取消",
            onDismissRequest = { renameTarget = false },
            onConfirm = {
                val trimmed = newName.trim()
                when {
                    trimmed.isBlank() -> onToast("先输入歌单名称")
                    opsKind == "custom" -> {
                        val old = opsCustomName.orEmpty()
                        if (trimmed == old) renameTarget = false
                        else if (renameCustomPlaylist(prefs, old, trimmed)) {
                            if ("custom:$old" in pinnedKeys) {
                                pinnedKeys = pinnedKeys - "custom:$old" + "custom:$trimmed"
                                savePrefStringSet(prefs, "pinned_playlists", pinnedKeys)
                            }
                            customNames = loadCustomPlaylistNames(prefs)
                            opsCustomName = trimmed
                            renameTarget = false
                            onToast("已重命名为「$trimmed」")
                        } else onToast("已经有这个歌单了")
                    }
                    else -> {
                        nameOverrides = nameOverrides + (opsKey() to trimmed)
                        savePrefStringMap(prefs, "playlist_name_overrides", nameOverrides)
                        renameTarget = false
                        onToast("已重命名为「$trimmed」")
                    }
                }
            }
        ) {
            OutlinedTextField(
                value = newName, onValueChange = { newName = it },
                placeholder = { Text("歌单名称", style = searchFieldTextStyle(16.sp)) }, singleLine = true,
                shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
            )
        }
    }
    pendingOpsCover?.let { bitmap ->
        CoverCropDialog(
            bitmap = bitmap,
            onDismiss = { pendingOpsCover = null },
            onConfirm = { cropped ->
                scope.launch {
                    val savedPath = withContext(Dispatchers.IO) {
                        runCatching {
                            val file = File(context.filesDir, "playlist_cover_" + opsKey().hashCode().toString() + "_" + System.currentTimeMillis() + ".jpg")
                            file.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                            file.absolutePath
                        }.getOrDefault("")
                    }
                    pendingOpsCover = null
                    if (savedPath.isNotBlank()) {
                        if (opsKind == "custom") {
                            saveCustomPlaylistCover(prefs, opsCustomName.orEmpty(), savedPath)
                            customNames = loadCustomPlaylistNames(prefs)
                        } else {
                            coverOverrides = coverOverrides + (opsKey() to savedPath)
                            savePrefStringMap(prefs, "playlist_cover_overrides", coverOverrides)
                        }
                        onToast("已修改封面")
                    } else onToast("封面保存失败，换张图片试试")
                }
            }
        )
    }
    if (showNewDialog) {
        var name by remember { mutableStateOf("") }
        ZyAlertDialog(
            icon = Icons.Outlined.LibraryMusic,
            title = "新建歌单", hero = true,
            confirmText = "创建",
            dismissText = "取消",
            onDismissRequest = { showNewDialog = false },
            onConfirm = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        onToast("先输入歌单名称")
                    } else if (trimmed in customNames) {
                        onToast("已经有这个歌单了")
                    } else {
                        addTracksToCustomPlaylist(prefs, trimmed, emptyList())
                        customNames = loadCustomPlaylistNames(prefs)
                        showNewDialog = false
                        onToast("已新建歌单「$trimmed」")
                    }
            }
        ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    placeholder = { Text("歌单名称", style = searchFieldTextStyle(16.sp)) }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                )
        }
    }
    if (showImportDialog) {
        var link by remember { mutableStateOf("") }
        ZyAlertDialog(
            icon = Icons.Filled.Download,
            title = "导入歌单",
            confirmText = "导入",
            dismissText = "取消",
            onDismissRequest = { showImportDialog = false },
            onConfirm = {
                scope.launch {
                    val text = withContext(Dispatchers.IO) { Netease.expandShareLink(link.trim()) }
                    val qqSongMid = Regex("""(?:songDetail/|songmid=)([A-Za-z0-9]{10,})""").find(text)
                        ?.groupValues?.get(1)
                    val neteaseSongId = Regex("""(?:song\?id=|song/)(\d+)""").find(text)
                        ?.groupValues?.get(1)?.toLongOrNull()
                    when {
                        Bilibili.isBiliLink(text) || qqSongMid != null || neteaseSongId != null -> {
                            scope.launch {
                                val imported = withContext(Dispatchers.IO) {
                                    runCatching {
                                        when {
                                            Bilibili.isBiliLink(text) -> Bilibili.fetchTracks(text)
                                            qqSongMid != null -> listOfNotNull(QqMusic.fetchSongDetail(qqSongMid))
                                            else -> listOfNotNull(
                                                Netease.fetchSongDetail(neteaseSongId!!, cookie.ifBlank { null })
                                            )
                                        }
                                    }.getOrDefault(emptyList())
                                }
                                if (imported.isEmpty()) {
                                    onToast("没认出这个链接，或拿不到歌曲，换个分享链接试试")
                                } else {
                                    val targetName = if (Bilibili.isBiliLink(text)) "哔哩哔哩导入" else "链接导入"
                                    val added = addTracksToCustomPlaylist(
                                        prefs, targetName,
                                        imported.map { it.toQueueItem().toSavedTrack() }
                                    )
                                    customNames = loadCustomPlaylistNames(prefs)
                                    showImportDialog = false
                                    onToast(if (added > 0) "已导入 $added 首到「$targetName」" else "这些歌已经在「$targetName」里了")
                                    onOpenCustom(targetName)
                                }
                            }
                        }
                        else -> {
                            val id = Regex("""(?:id=|playlist/|disstid=)(\d+)""").find(text)?.groupValues?.get(1)?.toLongOrNull()
                                ?: text.toLongOrNull()
                            if (id == null || id <= 0) {
                                onToast("没认出歌单 ID，换个链接试试")
                            } else {
                                val source = if (text.contains("qq.com") || text.contains("disstid")) "qq" else "netease"
                                showImportDialog = false
                                onPlaylist(NeteasePlaylist(id, "导入歌单", "", 0, 0L, source = source))
                            }
                        }
                    }
                }
            }
        ) {
                Column {
                    Text("粘贴网易云 / QQ 音乐歌单链接、单曲链接，或哔哩哔哩分享链接", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = link, onValueChange = { link = it },
                        placeholder = { Text("歌单链接或 ID", style = searchFieldTextStyle(16.sp)) }, singleLine = false,
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                    )
                }
        }
    }


    if (showHiddenSheet) {
        val hiddenPlaylists = allPlaylists.filter { (it.source + ":" + it.id) in hiddenKeys }
        val hiddenCustom = customNames.filter { "custom:$it" in hiddenKeys }
        ModalBottomSheet(
            onDismissRequest = { showHiddenSheet = false },
            containerColor = CardBg,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("已隐藏的歌单", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    if (hiddenKeys.isNotEmpty()) {
                        Text("全部恢复", color = VinylOrange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                hiddenKeys = emptySet()
                                savePrefStringSet(prefs, "hidden_playlists", hiddenKeys)
                                showHiddenSheet = false
                                onToast("已恢复全部隐藏歌单")
                            }.padding(vertical = 6.dp))
                    }
                    IconButton(onClick = { showHiddenSheet = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("平台歌单删除只是从这里隐藏，恢复后会重新显示", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                Spacer(Modifier.height(6.dp))
                if (hiddenPlaylists.isEmpty() && hiddenCustom.isEmpty()) {
                    Text("没有已隐藏的歌单", color = Muted, fontSize = 14.sp, modifier = Modifier.padding(vertical = 16.dp))
                }
                hiddenCustom.forEach { name ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(customPlaylistCoverPath(prefs, name), Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("本地歌单", color = Muted, fontSize = 12.sp)
                        }
                        Text("恢复", color = VinylOrange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                hiddenKeys = hiddenKeys - "custom:$name"
                                savePrefStringSet(prefs, "hidden_playlists", hiddenKeys)
                                onToast("已恢复「$name」")
                            }.padding(8.dp))
                    }
                }
                hiddenPlaylists.forEach { playlist ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(playlist.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nameOverrides[playlist.source + ":" + playlist.id] ?: playlist.name,
                                color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${platformLabel(playlist.source)} · ${playlist.trackCount} 首", color = Muted, fontSize = 12.sp)
                        }
                        Text("恢复", color = VinylOrange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                hiddenKeys = hiddenKeys - (playlist.source + ":" + playlist.id)
                                savePrefStringSet(prefs, "hidden_playlists", hiddenKeys)
                                onToast("已恢复「${playlist.name}」")
                            }.padding(8.dp))
                    }
                }
                val unknownHidden = hiddenKeys.filter { key ->
                    !key.startsWith("custom:") && hiddenPlaylists.none { it.source + ":" + it.id == key }
                }
                if (unknownHidden.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            hiddenKeys = hiddenKeys - unknownHidden.toSet()
                            savePrefStringSet(prefs, "hidden_playlists", hiddenKeys)
                            onToast("已清理 ${unknownHidden.size} 条失效隐藏记录")
                        }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(18.dp))
                        Text("清理失效隐藏记录（${unknownHidden.size} 条）", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("我的歌单", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                Box {
                    Surface(
                        color = CardBg, shape = RoundedCornerShape(999.dp),
                        shadowElevation = 1.dp,
                        modifier = Modifier.clickable { filterMenuOpen = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (platformFilter == "all") "平台筛选" else platformLabel(platformFilter),
                                color = Ink, fontSize = 13.sp
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                        }
                    }
                    ZyDropdownMenu(expanded = filterMenuOpen, onDismissRequest = { filterMenuOpen = false }) {
                        listOf(Triple("all", "全部平台", Icons.Filled.LibraryMusic), Triple("netease", "网易云", Icons.Filled.MusicNote), Triple("qq", "QQ音乐", Icons.Filled.Album), Triple("kugou", "酷狗", Icons.Filled.GraphicEq), Triple("kuwo", "酷我", Icons.Filled.GraphicEq), Triple("soda", "汽水音乐", Icons.Filled.Lyrics), Triple("bilibili", "哔哩哔哩", Icons.Filled.PlayArrow), Triple("local", "本地歌单", Icons.Filled.Folder)).forEach { (value, label, icon) ->
                            ZyDropdownMenuItem(
                                text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(icon, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                trailingIcon = {
                                    if (platformFilter == value) Icon(Icons.Filled.Check, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(16.dp))
                                },
                                onClick = { platformFilter = value; filterMenuOpen = false; randomSeed++ }
                            )
                        }
                    }
                }
            }
            if (hiddenKeys.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = CardBg, shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.clickable { showHiddenSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("已隐藏歌单 ${hiddenKeys.size} 个，点这里恢复", color = Ink, fontSize = 13.sp)
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Spacer(Modifier.height(14.dp))
        }
                item {
                    Surface(
                        color = CardBg, shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "随机歌单", color = Muted, fontSize = 12.sp,
                                        modifier = Modifier.clickable { randomSeed++ }.padding(vertical = 2.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        randomPlaylist?.name ?: "还没有歌单",
                                        color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        lineHeight = 24.sp
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        if (randomPlaylist != null) "${randomPlaylist.trackCount} 首 · ${platformLabel(randomPlaylist.source)}"
                                        else "登录后同步你的歌单",
                                        color = Muted, fontSize = 12.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier.width(142.dp).height(124.dp)
                                        .clickable { randomPlaylist?.let(onPlaylist) }
                                ) {
                                    Box(
                                        modifier = Modifier.size(106.dp).offset(x = 40.dp, y = 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(
                                                        Color(0xFFF7F9FA), Color(0xFFC7D0DA),
                                                        Color(0xFFEDF1F4), Color(0xFFAEBCC9),
                                                        Color(0xFFE4EAF0)
                                                    )
                                                )
                                            )
                                    ) {
                                        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                            val center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
                                            listOf(0.92f, 0.78f, 0.64f, 0.50f).forEach { fraction ->
                                                drawCircle(
                                                    color = Color.White.copy(alpha = 0.35f),
                                                    radius = size.minDimension / 2 * fraction,
                                                    center = center,
                                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
                                                )
                                            }
                                            drawCircle(Color(0xFFD8DEE5), radius = size.minDimension * 0.13f, center = center)
                                            drawCircle(Color.White, radius = size.minDimension * 0.045f, center = center)
                                        }
                                    }
                                    val backCover = sortedOwn.getOrNull(1)?.coverUrl ?: randomPlaylist?.coverUrl.orEmpty()
                                    CoverImage(
                                        backCover,
                                        Modifier.size(94.dp).offset(x = 13.dp, y = 0.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    CoverImage(
                                        randomPlaylist?.coverUrl.orEmpty(),
                                        Modifier.size(98.dp).offset(x = 0.dp, y = 13.dp)
                                            .shadow(8.dp, RoundedCornerShape(10.dp))
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                Row(
                                    modifier = Modifier.weight(1f).clickable { showNewDialog = true }.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("新建歌单", color = Ink, fontSize = 14.sp)
                                }
                                Box(Modifier.width(1.dp).height(28.dp).background(OutlineSoft.copy(alpha = 0.6f)).align(Alignment.CenterVertically))
                                Row(
                                    modifier = Modifier.weight(1f).clickable { showImportDialog = true }.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.PlaylistAdd, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("导入歌单", color = Ink, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = CardBg,
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("全部歌单", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(10.dp))
                                Text("$totalCount 个", color = Muted, fontSize = 13.sp)
                                Spacer(Modifier.weight(1f))
                                Box {
                                    IconButton(onClick = { sortMenuOpen = true }) {
                                        Icon(Icons.Outlined.Sort, contentDescription = "排序", tint = Muted)
                                    }
                                    ZyDropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                        listOf(Triple("default", "默认顺序", Icons.Outlined.Sort), Triple("name", "按名称排序", Icons.Outlined.SwapVert), Triple("count", "按歌曲数排序", Icons.Filled.BarChart)).forEach { (value, label, icon) ->
                                            ZyDropdownMenuItem(
                                                text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                                leadingIcon = { Icon(icon, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                                trailingIcon = {
                                                    if (sortMode == value) Icon(Icons.Filled.Check, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(16.dp))
                                                },
                                                onClick = { sortMode = value; sortMenuOpen = false }
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = {
                                    multiSelect = !multiSelect
                                    if (!multiSelect) selectedPlaylistKeys.clear()
                                }) {
                                    Icon(
                                        if (multiSelect) Icons.Filled.Close else Icons.Filled.Checklist,
                                        contentDescription = if (multiSelect) "退出多选" else "多选歌单",
                                        tint = Muted
                                    )
                                }
                                IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) localQuery = "" }) {
                                    Icon(Icons.Outlined.Search, contentDescription = "搜索歌单", tint = Muted)
                                }
                            }
                            if (searchOpen) {
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(10.dp))
                                    androidx.compose.foundation.text.BasicTextField(
                                        value = localQuery,
                                        onValueChange = { localQuery = it },
                                        singleLine = true,
                                        textStyle = searchFieldTextStyle(15.sp).copy(color = Ink),
                                        modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                                        decorationBox = { inner ->
                                            if (localQuery.isEmpty()) {
                                                Text("搜索歌单", color = Muted, style = searchFieldTextStyle(15.sp))
                                            }
                                            inner()
                                        }
                                    )
                                    IconButton(onClick = { searchOpen = false; localQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "关闭搜索", tint = Muted)
                                    }
                                }
                            }
                            HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f), modifier = Modifier.padding(top = 10.dp))
                            if (!loggedIn && sortedOwn.isEmpty() && customVisible.isEmpty()) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp)
                                ) {
                                    Text("登录后显示你的歌单", color = Muted)
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = onLogin,
                                        colors = ButtonDefaults.buttonColors(containerColor = VinylOrange, contentColor = OnPrimary),
                                        shape = RoundedCornerShape(24.dp)
                                    ) { Text("去扫码登录") }
                                }
                            } else if (loading && playlists.isEmpty() && customVisible.isEmpty()) {
                                Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = VinylOrange)
                                }
                            } else if (totalCount == 0) {
                                Text("这个平台下还没有歌单", color = Muted, modifier = Modifier.padding(vertical = 24.dp))
                            }
                        }
                    }
                }
                val query = localQuery.trim()
                val visibleOwn = sortedOwn.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
                val visibleCustom = customVisible.filter { query.isBlank() || it.contains(query, ignoreCase = true) }
                val showFavEntry = showFavorites && (query.isBlank() || "喜欢的歌曲".contains(query, true) || (nameOverrides["fav"] ?: "").contains(query, true))
                val showRecentEntry = showRecent && (query.isBlank() || "最近播放".contains(query, true) || (nameOverrides["recent"] ?: "").contains(query, true))
                val playlistEntries: List<Triple<String, String?, NeteasePlaylist?>> =
                    ((if (showRecentEntry) listOf(Triple("recent", null, null)) else emptyList()) +
                        (if (showFavEntry) listOf(Triple("fav", null, null)) else emptyList()) +
                        visibleCustom.map { Triple("custom", it, null) } +
                        visibleOwn.map { Triple("own", null, it) })
                        .sortedWith(compareBy { entry ->
                            val key = when (entry.first) {
                                "recent" -> "recent"
                                "fav" -> "fav"
                                "custom" -> "custom:" + entry.second.orEmpty()
                                else -> (entry.third?.source ?: "") + ":" + (entry.third?.id ?: 0L)
                            }
                            when {
                                key in pinnedKeys -> 0
                                entry.first == "recent" || entry.first == "fav" -> 1
                                else -> 2
                            }
                        })
                itemsIndexed(
                    playlistEntries,
                    key = { _, entry ->
                        when (entry.first) {
                            "recent" -> "recent-playlist"
                            "fav" -> "favorites-playlist"
                            "custom" -> "custom|" + entry.second.orEmpty()
                            else -> "own|" + (entry.third?.source ?: "") + "|" + (entry.third?.id ?: 0L)
                        }
                    }
                ) { _, entry ->
                    when (entry.first) {
                        "recent" -> {
                            Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (multiSelect) onToast("最近播放不能删除") else onOpenRecent()
                                    }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(coverOverrides["recent"] ?: recentTracks.firstOrNull()?.coverUrl.orEmpty(), Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)))
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(nameOverrides["recent"] ?: "最近播放", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(VinylOrange))
                                            Spacer(Modifier.width(6.dp))
                                            Text("本地歌单 · ${recentTracks.size} 首", color = Muted, fontSize = 12.sp)
                                        }
                                    }
                                    if (!multiSelect) {
                                        IconButton(onClick = {
                                            if (recentTracks.isEmpty()) onToast("还没有最近播放")
                                            else engine.playQueue(recentTracks.map { it.toQueueItem() }, 0)
                                        }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "播放", tint = Muted)
                                        }
                                        IconButton(onClick = { opsKind = "recent"; opsPlaylist = null; opsCustomName = null }) {
                                            Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Muted)
                                        }
                                    }
                                }
                            }
                        }
                        "fav" -> {
                            Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (multiSelect) onToast("喜欢的歌曲不能删除") else onOpenFavorites()
                                    }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(coverOverrides["fav"] ?: favoriteTracks.firstOrNull()?.coverUrl.orEmpty(), Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)))
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(nameOverrides["fav"] ?: "喜欢的歌曲", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(VinylOrange))
                                            Spacer(Modifier.width(6.dp))
                                            Text("本地歌单 · ${favoriteTracks.size} 首", color = Muted, fontSize = 12.sp)
                                        }
                                    }
                                    if (!multiSelect) {
                                        IconButton(onClick = {
                                            if (favoriteTracks.isEmpty()) onToast("还没有喜欢的歌曲")
                                            else engine.playQueue(favoriteTracks.map { it.toQueueItem() }, 0)
                                        }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "播放", tint = Muted)
                                        }
                                        IconButton(onClick = { opsKind = "fav"; opsPlaylist = null; opsCustomName = null }) {
                                            Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Muted)
                                        }
                                    }
                                }
                            }
                        }
                        "custom" -> {
                            val name = entry.second.orEmpty()
                            val tracks = remember(name, customNames, playlistVersion) { loadCustomPlaylistTracks(prefs, name) }
                            val selectKey = "custom:$name"
                            Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (multiSelect) {
                                            if (selectKey in selectedPlaylistKeys) selectedPlaylistKeys.remove(selectKey)
                                            else selectedPlaylistKeys.add(selectKey)
                                        } else onOpenCustom(name)
                                    }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(customPlaylistCoverPath(prefs, name).ifBlank { tracks.firstOrNull()?.coverUrl.orEmpty() }, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)))
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(VinylOrange))
                                            Spacer(Modifier.width(6.dp))
                                            Text("本地歌单 · ${tracks.size} 首", color = Muted, fontSize = 12.sp)
                                        }
                                    }
                                    if (multiSelect) {
                                        SelectCircle(selectKey in selectedPlaylistKeys)
                                    } else {
                                        IconButton(onClick = {
                                            if (tracks.isEmpty()) onToast("这个歌单还没有歌曲")
                                            else engine.playQueue(tracks.map { it.toQueueItem() }, 0)
                                        }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "播放", tint = Muted)
                                        }
                                        IconButton(onClick = { opsKind = "custom"; opsCustomName = name; opsPlaylist = null }) {
                                            Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Muted)
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            val playlist = entry.third!!
                            val selectKey = playlist.source + ":" + playlist.id
                            Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (multiSelect) {
                                            if (selectKey in selectedPlaylistKeys) selectedPlaylistKeys.remove(selectKey)
                                            else selectedPlaylistKeys.add(selectKey)
                                        } else onPlaylist(playlist)
                                    }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CoverImage(coverOverrides[playlist.source + ":" + playlist.id] ?: playlist.coverUrl, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)))
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(nameOverrides[playlist.source + ":" + playlist.id] ?: playlist.name, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(VinylOrange))
                                            Spacer(Modifier.width(6.dp))
                                            Text((if (playlist.subscribed) "收藏 · " else "") + "${platformLabel(playlist.source)} · ${playlist.trackCount} 首", color = Muted, fontSize = 12.sp)
                                        }
                                    }
                                    if (multiSelect) {
                                        SelectCircle(selectKey in selectedPlaylistKeys)
                                    } else {
                                        IconButton(onClick = { playPlaylist(playlist) }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "播放", tint = Muted)
                                        }
                                        IconButton(onClick = { opsKind = "own"; opsPlaylist = playlist; opsCustomName = null }) {
                                            Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Muted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (visibleOwn.isEmpty() && visibleCustom.isEmpty() && localQuery.isNotBlank()) {
                    item {
                        Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                            Text("本页没有找到“${localQuery.trim()}”", color = Muted, modifier = Modifier.padding(18.dp))
                        }
                    }
                }

                item {
                    Surface(
                        color = CardBg,
                        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                        modifier = Modifier.fillMaxWidth().height(14.dp)
                    ) {}
                }
    }

        if (multiSelect) {
            val queryText = localQuery.trim()
            val allKeys = customVisible.filter { queryText.isBlank() || it.contains(queryText, ignoreCase = true) }.map { "custom:$it" } +
                sortedOwn.filter { queryText.isBlank() || it.name.contains(queryText, ignoreCase = true) }.map { it.source + ":" + it.id }
            val allSelected = allKeys.isNotEmpty() && allKeys.all { it in selectedPlaylistKeys }
            Surface(
                color = CardBg, shape = RoundedCornerShape(999.dp), shadowElevation = 10.dp,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 24.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ChipBg, shape = CircleShape,
                        modifier = Modifier.size(42.dp).clickable {
                            multiSelect = false
                            selectedPlaylistKeys.clear()
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "退出多选", tint = Ink, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text("已选 ${selectedPlaylistKeys.size} 个", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier.clickable {
                            if (allSelected) selectedPlaylistKeys.removeAll(allKeys.toSet())
                            else allKeys.forEach { if (it !in selectedPlaylistKeys) selectedPlaylistKeys.add(it) }
                        }.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SelectCircle(allSelected)
                        Spacer(Modifier.width(7.dp))
                        Text("全选", color = Ink, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = VinylOrange, shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable {
                            if (selectedPlaylistKeys.isEmpty()) onToast("先选择歌单")
                            else showMultiOps = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = null, tint = OnPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("操作", color = OnPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (showMultiOps) {
            ModalBottomSheet(
                onDismissRequest = { showMultiOps = false },
                containerColor = CardBg,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("已选 ${selectedPlaylistKeys.size} 个歌单", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { showMultiOps = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            showMultiOps = false
                            confirmDeletePlaylists = true
                        }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color(0xFFE5484D), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(18.dp))
                        Text("删除所选", color = Color(0xFFE5484D), fontSize = 16.sp, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
        if (confirmDeletePlaylists) {
            ZyAlertDialog(
                icon = Icons.Filled.Delete,
                title = "删除所选歌单",
                confirmText = "删除",
                dismissText = "取消",
                danger = true,
                onDismissRequest = { confirmDeletePlaylists = false },
                onConfirm = {
                    val keys = selectedPlaylistKeys.toList()
                    keys.forEach { key ->
                        if (key.startsWith("custom:")) {
                            deleteCustomPlaylist(prefs, key.removePrefix("custom:"))
                        }
                    }
                    customNames = loadCustomPlaylistNames(prefs)
                    pinnedKeys = loadPrefStringSet(prefs, "pinned_playlists")
                    hiddenKeys = loadPrefStringSet(prefs, "hidden_playlists")
                    nameOverrides = loadPrefStringMap(prefs, "playlist_name_overrides")
                    coverOverrides = loadPrefStringMap(prefs, "playlist_cover_overrides")
                    val ownKeys = keys.filter { !it.startsWith("custom:") }
                    if (ownKeys.isNotEmpty()) {
                        hiddenKeys = hiddenKeys + ownKeys
                        savePrefStringSet(prefs, "hidden_playlists", hiddenKeys)
                    }
                    confirmDeletePlaylists = false
                    multiSelect = false
                    selectedPlaylistKeys.clear()
                    onToast("已删除 ${keys.size} 个歌单")
                }
            ) {
                Text("删除后本地歌单不可恢复，平台歌单只从这里移除", color = Muted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = VinylOrange)
    }
}

@Composable
private fun EmptyText(text: String) {
    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LoginPrompt(onLogin: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 40.dp)) {
        Text("登录网易云后显示你的歌单", color = Muted)
        Spacer(Modifier.height(14.dp))
        Button(onClick = onLogin, colors = ButtonDefaults.buttonColors(containerColor = VinylOrange), shape = RoundedCornerShape(24.dp)) {
            Text("去扫码登录")
        }
    }
}

@Composable
private fun PlaylistGrid(playlists: List<NeteasePlaylist>, bottomPadding: androidx.compose.ui.unit.Dp = 0.dp, onPlaylist: (NeteasePlaylist) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = bottomPadding),
        modifier = Modifier.fillMaxSize()
    ) {
        gridItemsIndexed(playlists, key = { _, p -> p.source + p.id }) { _, playlist ->
            PlaylistGridCard(playlist) { onPlaylist(playlist) }
        }
    }
}

@Composable
fun SavedTrackRow(track: SavedTrack, isCurrent: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverImage(track.coverUrl, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, color = if (isCurrent) VinylOrange else Ink, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · "), color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(if (isCurrent) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, tint = Muted)
    }
}

@Composable
fun MorePlaylistsScreen(
    playlists: List<NeteasePlaylist>,
    loading: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
                Text("推荐歌单", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = "换一批", tint = VinylOrange) }
            }
            Text("来自网易云的推荐，点任意歌单查看歌曲", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            when {
                loading && playlists.isEmpty() -> LoadingBox()
                playlists.isEmpty() -> EmptyText("推荐歌单暂时没加载出来，点右上角刷新试试")
                else -> PlaylistGrid(playlists, 72.dp, onPlaylist)
            }
        }
    }
}

@Composable
fun SavedTracksScreen(
    title: String,
    tracks: List<SavedTrack>,
    engine: PlayerEngine,
    onBack: () -> Unit,
    onRemove: (SavedTrack) -> Unit,
    onClear: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.offset(x = (-7).dp)) { Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(30.dp)) }
                Text(title, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                if (tracks.isNotEmpty()) {
                    TextButton(onClick = onClear) { Text("清空", color = Muted) }
                }
            }
            Text("共 ${tracks.size} 首", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            if (tracks.isNotEmpty()) {
                Button(
                    onClick = { engine.playQueue(tracks.map { it.toQueueItem() }, 0) },
                    colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text("播放全部")
                }
                Spacer(Modifier.height(8.dp))
            }
            if (tracks.isEmpty()) {
                EmptyText(if (title == "我喜欢") "还没有收藏的歌曲，在播放页点爱心添加" else "还没有播放记录")
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 72.dp)) {
                    itemsIndexed(tracks, key = { index, track -> index.toString() + "|" + track.key() }) { index, track ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.weight(1f)) {
                                SavedTrackRow(track, engine.currentTitle == track.title && engine.playing) {
                                    engine.playQueue(tracks.map { it.toQueueItem() }, index)
                                }
                            }
                            IconButton(onClick = { onRemove(track) }) {
                                Icon(Icons.Filled.Close, contentDescription = "移除", tint = Muted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlist: NeteasePlaylist,
    engine: PlayerEngine,
    tracksLoader: (suspend () -> List<NeteaseTrack>)? = null,
    coverKind: String = "playlist",
    subtitlePrefix: String? = null,
    playLabel: String = "播放全部",
    qqCookie: String = "",
    isCollected: Boolean = false,
    collectable: Boolean = true,
    onToggleCollect: () -> Unit = {},
    favoriteTracks: List<SavedTrack> = emptyList(),
    onToggleFavoriteTrack: (NeteaseTrack) -> Unit = {},
    customName: String? = null,
    cookie: String,
    onBack: () -> Unit,
    onToast: (String) -> Unit
) {
    val tracks = remember { mutableStateListOf<NeteaseTrack>() }
    var loading by remember { mutableStateOf(true) }
    var refreshSeed by remember { mutableIntStateOf(0) }
    LaunchedEffect(playlist.source, playlist.id, refreshSeed) {
        loading = true
        runCatching {
            val list = if (tracksLoader != null) tracksLoader()
            else withContext(Dispatchers.IO) {
                when (playlist.source) {
                    "qq" -> if (playlist.extraId.startsWith("hub:")) QqMusic.hubTracks(playlist.extraId, qqCookie.ifBlank { null }) else QqMusic.fetchPlaylistTracks(playlist.id, qqCookie.ifBlank { null })
                    "kugou" -> if (playlist.extraId.startsWith("hub:")) Platforms.kugouHubTracks(playlist.extraId) else Platforms.kugouPlaylistTracks(playlist.id)
                    "kuwo" -> if (playlist.extraId.startsWith("hub:")) Platforms.kuwoHubTracks(playlist.extraId) else Platforms.kuwoPlaylistTracks(playlist.id)
                    "bilibili" -> if (playlist.extraId.startsWith("hub:")) Bilibili.hubTracks(playlist.extraId) else Bilibili.fetchFavTracks(playlist.id)
                    "apple" -> if (playlist.extraId.startsWith("hub:")) AppleMusic.hubTracks(playlist.extraId) else AppleMusic.playlistTracks(AppContextHolder.context, playlist.extraId)
                    "youtube" -> if (playlist.extraId.startsWith("hub:")) YouTubeMusic.hubTracks(playlist.extraId) else YouTubeMusic.playlistTracks(playlist.extraId)
                    "spotify" -> if (playlist.extraId.startsWith("hub:")) Spotify.hubTracks(AppContextHolder.context, playlist.extraId) else Spotify.playlistTracks(AppContextHolder.context, playlist.extraId)
                    "soda" -> Platforms.sodaPlaylistTracks(playlist.extraId)
                    else -> if (playlist.extraId.startsWith("hub:")) Netease.hubTracks(playlist.extraId, cookie.ifBlank { null }) else Netease.fetchPlaylistTracks(playlist.id, cookie)
                }
            }
            tracks.clear()
            tracks.addAll(list)
        }.onFailure { onToast("获取歌曲失败：${it.message}") }
        loading = false
    }
    val isLocalFavorites = coverKind == "favorites" || (playlist.source == "local" && playlist.liked)
    val sourceLabel = if (customName != null && tracks.isNotEmpty() && tracks.all { it.source == "bilibili" }) "哔哩哔哩"
        else platformLabel(playlist.source)
    val count = if (tracks.isNotEmpty()) tracks.size else playlist.trackCount
    var fetchedCover by remember(playlist.source, playlist.id, coverKind) { mutableStateOf("") }
    LaunchedEffect(playlist.source, playlist.id, coverKind, refreshSeed) {
        if (playlist.source == "local" || playlist.id <= 0) return@LaunchedEffect
        val cover = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    coverKind == "album" && playlist.source == "netease" -> Netease.fetchAlbumCover(playlist.id, cookie.ifBlank { null })
                    coverKind == "artist" && playlist.source == "netease" -> Netease.fetchArtistCover(playlist.id, cookie.ifBlank { null })
                    playlist.source == "qq" -> QqMusic.fetchPlaylistCover(playlist.id, qqCookie.ifBlank { null })
                    playlist.source == "kugou" -> Platforms.kugouPlaylistCover(playlist.id)
                    playlist.source == "netease" -> Netease.fetchPlaylistCover(playlist.id, cookie.ifBlank { null })
                    else -> ""
                }
            }.getOrDefault("")
        }
        if (cover.isNotBlank()) fetchedCover = cover
    }
    val detailContext = LocalContext.current
    val detailPrefs = remember { detailContext.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    val detailScope = rememberCoroutineScope()
    var customCoverPath by remember(customName) {
        mutableStateOf(if (customName != null) customPlaylistCoverPath(detailPrefs, customName) else "")
    }
    val rawHeaderCover = if (customCoverPath.isNotBlank()) customCoverPath else if (playlist.liked) {
        tracks.firstOrNull()?.coverUrl?.takeIf { it.isNotBlank() } ?: fetchedCover.ifBlank { playlist.coverUrl }
    } else fetchedCover.ifBlank { playlist.coverUrl }
    val headerCover = rawHeaderCover
        .substringBefore("?param=").substringBefore("&param=")
        .replace(Regex("R[0-9]+x[0-9]+"), "R800x800")
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val palette = rememberCoverPalette(headerCover)
    val accent = lerp(palette.orb0, Color.White, 0.16f)
    val accentText = if (accent.luminance() > 0.52f) Ink else Color.White
    val accentSoft = lerp(palette.orb0, Color.White, 0.82f)
    val accentIcon = lerp(palette.orb0, Color.Black, 0.18f)
    val headerHeight = 380.dp
    val listState = rememberLazyListState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val collapseFraction by remember {
        derivedStateOf {
            val headerPx = with(density) { headerHeight.toPx() }
            val offset = if (listState.firstVisibleItemIndex == 0) {
                listState.firstVisibleItemScrollOffset.toFloat()
            } else headerPx
            (offset / (headerPx * 0.72f)).coerceIn(0f, 1f)
        }
    }
    var sortMode by remember { mutableStateOf("original") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var multiSelect by remember { mutableStateOf(false) }
    LaunchedEffect(multiSelect) { UiState.multiSelectActive = multiSelect }
    DisposableEffect(Unit) { onDispose { UiState.multiSelectActive = false } }
    val selectedIndices = remember { mutableStateListOf<Int>() }
    var showSortSheet by remember { mutableStateOf(false) }
    var opsTracks by remember { mutableStateOf<List<NeteaseTrack>>(emptyList()) }
    var showOpsSheet by remember { mutableStateOf(false) }
    var addToTracks by remember { mutableStateOf<List<NeteaseTrack>>(emptyList()) }
    var showAddToSheet by remember { mutableStateOf(false) }
    var showDetailMenu by remember { mutableStateOf(false) }
    var pendingCoverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && customName != null) {
            detailScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = detailContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: return@runCatching null
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                    }.getOrNull()
                }
                if (bitmap != null) pendingCoverBitmap = bitmap
                else onToast("封面读取失败，换张图片试试")
            }
        }
    }
    pendingCoverBitmap?.let { bitmap ->
        CoverCropDialog(
            bitmap = bitmap,
            onDismiss = { pendingCoverBitmap = null },
            onConfirm = { cropped ->
                detailScope.launch {
                    val savedPath = withContext(Dispatchers.IO) {
                        runCatching {
                            val file = File(
                                detailContext.filesDir,
                                "custom_cover_" + customName.hashCode().toString() + "_" + System.currentTimeMillis() + ".jpg"
                            )
                            file.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                            file.absolutePath
                        }.getOrDefault("")
                    }
                    pendingCoverBitmap = null
                    if (savedPath.isNotBlank()) {
                        val oldPath = customCoverPath
                        customCoverPath = savedPath
                        saveCustomPlaylistCover(detailPrefs, customName.orEmpty(), savedPath)
                        if (oldPath.isNotBlank() && oldPath != savedPath) {
                            withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
                        }
                        onToast("已设置自定义封面")
                    } else onToast("封面保存失败，换张图片试试")
                }
            }
        )
    }
    var showImportMusic by remember { mutableStateOf(false) }
    var importingMusic by remember { mutableStateOf(false) }
    val displayTracks = remember(tracks.toList(), sortMode, searchQuery) {
        val indexed = tracks.mapIndexed { index, track -> index to track }
        val filtered = if (searchQuery.isBlank()) indexed else indexed.filter { (_, track) ->
            val word = searchQuery.trim()
            track.name.contains(word, ignoreCase = true) ||
                track.artists.contains(word, ignoreCase = true) ||
                track.album.contains(word, ignoreCase = true)
        }
        when (sortMode) {
            "name" -> filtered.sortedBy { it.second.name.lowercase() }
            "album" -> filtered.sortedBy { it.second.album.lowercase() }
            "artist" -> filtered.sortedBy { it.second.artists.lowercase() }
            else -> filtered
        }
    }
    fun openOps(list: List<NeteaseTrack>) {
        if (list.isEmpty()) {
            onToast("先选择歌曲")
            return
        }
        opsTracks = list
        showOpsSheet = true
    }
    fun doDownload(list: List<NeteaseTrack>) {
        DownloadManager.enqueue(detailContext.applicationContext, list, cookie, qqCookie)
            }
    fun doImportMusic(rawText: String) {
        val text = rawText.trim()
        if (text.isBlank() || importingMusic) return
        importingMusic = true
        detailScope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    val text = Netease.expandShareLink(text)
                    when {
                        Bilibili.isBiliLink(text) -> Bilibili.fetchTracks(text)
                        text.contains("qq.com") -> {
                            val dissId = Regex("""(?:disstid=|dissid=|playlist/)(\d+)""").find(text)
                                ?.groupValues?.get(1)?.toLongOrNull()
                            val songMid = Regex("""(?:songDetail/|songmid=|mid=)([A-Za-z0-9]{10,})""").find(text)
                                ?.groupValues?.get(1)
                            when {
                                dissId != null && dissId > 0 ->
                                    QqMusic.fetchPlaylistTracks(dissId, qqCookie.ifBlank { null })
                                !songMid.isNullOrBlank() ->
                                    listOfNotNull(QqMusic.fetchSongDetail(songMid))
                                else -> emptyList()
                            }
                        }
                        else -> {
                            val playlistId = Regex("""(?:playlist\?id=|playlist/)(\d+)""").find(text)
                                ?.groupValues?.get(1)?.toLongOrNull()
                            val songId = Regex("""(?:song\?id=|song/)(\d+)""").find(text)
                                ?.groupValues?.get(1)?.toLongOrNull()
                                ?: Regex("""id=(\d+)""").find(text)?.groupValues?.get(1)?.toLongOrNull()
                            when {
                                playlistId != null && playlistId > 0 ->
                                    Netease.fetchPlaylistTracks(playlistId, cookie)
                                songId != null && songId > 0 ->
                                    listOfNotNull(Netease.fetchSongDetail(songId, cookie.ifBlank { null }))
                                else -> emptyList()
                            }
                        }
                    }
                }.getOrDefault(emptyList())
            }
            importingMusic = false
            if (imported.isEmpty()) {
                onToast("没认出这个链接，或拿不到歌曲，换个分享链接试试")
                return@launch
            }
            showImportMusic = false
            if (customName != null) {
                val added = addTracksToCustomPlaylist(
                    detailPrefs, customName,
                    imported.map { it.toQueueItem().toSavedTrack() }
                )
                refreshSeed++
                onToast(if (added > 0) "已导入 $added 首到当前歌单" else "这些歌已经在当前歌单里了")
            } else {
                val existingKeys = tracks.map { it.toQueueItem().toSavedTrack().key() }.toSet()
                val fresh = imported.filter { it.toQueueItem().toSavedTrack().key() !in existingKeys }
                tracks.addAll(fresh)
                onToast(
                    if (fresh.isNotEmpty()) "已导入 ${fresh.size} 首到当前列表（平台歌单不能写回，本地歌单可保存）"
                    else "这些歌已经在当前歌单里了"
                )
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize().background(Paper)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(headerHeight + 40.dp)
                .graphicsLayer {
                    translationY = -collapseFraction * with(density) { 120.dp.toPx() }
                    alpha = 1f - collapseFraction * 0.55f
                }
        ) {
            CoverImage(
                headerCover,
                Modifier.fillMaxSize(),
                large = true
            )
            Box(
                modifier = Modifier.fillMaxWidth().height(210.dp).align(Alignment.BottomCenter).background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f), Color.Black.copy(alpha = 0.52f))
                    )
                )
            )
            Box(
                modifier = Modifier.fillMaxWidth().height(statusBarPadding + 56.dp).background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent)
                    )
                )
            )
        }
        Box(
            modifier = Modifier.fillMaxSize()
                .padding(top = headerHeight + 62.dp)
                .background(CardBg)
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            item(key = "header") {
                Column(modifier = Modifier.fillMaxWidth().height(headerHeight)) {
                    Spacer(Modifier.weight(1f))
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            playlist.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                            Spacer(Modifier.width(8.dp))
                            Text((if (sourceLabel == "哔哩哔哩") sourceLabel else subtitlePrefix ?: sourceLabel) + "  $count 首 · SELECTED SONGS", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = accent, shape = RoundedCornerShape(23.dp), shadowElevation = 3.dp,
                                modifier = Modifier.weight(1f).height(46.dp).clickable {
                                    if (tracks.isNotEmpty()) {
                                        engine.shuffle = false
                                        engine.playQueue(tracks.map { it.toQueueItem() }, 0)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = accentText, modifier = Modifier.size(21.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(playLabel, color = accentText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                }
                            }
                            Surface(
                                color = accentSoft, shape = RoundedCornerShape(16.dp), shadowElevation = 3.dp,
                                modifier = Modifier.size(46.dp).clickable {
                                    if (tracks.isNotEmpty()) {
                                        engine.shuffle = true
                                        engine.repeatOne = false
                                        engine.playQueue(tracks.map { it.toQueueItem() }, tracks.indices.random())
                                    }
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Shuffle, contentDescription = "随机播放", tint = accentIcon, modifier = Modifier.size(21.dp))
                                }
                            }
                            Surface(
                                color = accentSoft, shape = RoundedCornerShape(16.dp), shadowElevation = 3.dp,
                                modifier = Modifier.size(46.dp).clickable {
                                    if (collectable) onToggleCollect() else onToast("该功能正在开发中")
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isCollected) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = if (isCollected) "取消收藏歌单" else "收藏歌单",
                                        tint = if (isCollected) Color(0xFFE5484D) else accentIcon,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
            stickyHeader(key = "sheet-toolbar") {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .background(CardBg, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .padding(horizontal = 18.dp)
                ) {
                    Spacer(Modifier.height(16.dp))
                    if (searchOpen) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            androidx.compose.foundation.text.BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = searchFieldTextStyle(15.sp).copy(color = Ink),
                                modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text("搜索歌曲、歌手或专辑", color = Muted, style = searchFieldTextStyle(15.sp))
                                    }
                                    inner()
                                }
                            )
                            IconButton(onClick = { searchOpen = false; searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "关闭搜索", tint = Muted)
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("歌曲", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(if (searchQuery.isBlank()) "$count 首" else "${displayTracks.size} 首", color = Muted, fontSize = 13.sp)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { showSortSheet = true }) {
                                Icon(Icons.Outlined.SwapVert, contentDescription = "排序方式", tint = Ink)
                            }
                            if (multiSelect) {
                                IconButton(onClick = { multiSelect = false; selectedIndices.clear() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "退出多选", tint = Ink)
                                }
                            } else {
                                IconButton(onClick = { multiSelect = true }) {
                                    Icon(Icons.Outlined.Sort, contentDescription = "多选", tint = Ink)
                                }
                            }
                            IconButton(onClick = { searchOpen = true }) {
                                Icon(Icons.Outlined.Search, contentDescription = "搜索", tint = Ink)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            if (loading) {
                item(key = "loading") {
                    Box(
                        Modifier.fillMaxWidth().height(240.dp).background(CardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accent)
                    }
                }
            } else if (tracks.isEmpty() || displayTracks.isEmpty()) {
                item(key = "empty") {
                    Box(Modifier.fillMaxWidth().background(CardBg)) {
                        EmptyText(if (tracks.isEmpty()) "这个歌单暂时没有拿到歌曲" else "没有找到符合的歌曲")
                    }
                }
            } else {
                itemsIndexed(displayTracks, key = { _, pair -> pair.first.toString() + "|" + pair.second.source + pair.second.id + pair.second.qqMid }) { displayIndex, pair ->
                    val index = pair.first
                    val track = pair.second
                    val savedKey = track.toQueueItem().toSavedTrack().key()
                    val isFav = favoriteTracks.any { it.key() == savedKey }
                    val isSelected = index in selectedIndices
                    Row(
                        modifier = Modifier.fillMaxWidth().background(CardBg).clickable {
                            if (multiSelect) {
                                if (isSelected) selectedIndices.remove(index) else selectedIndices.add(index)
                            } else {
                                engine.playQueue(displayTracks.map { it.second.toQueueItem() }, displayIndex)
                            }
                        }.padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(track.coverUrl, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                track.name,
                                color = if (engine.currentTitle == track.name && engine.playing) accentIcon else Ink,
                                fontWeight = FontWeight.Bold, fontSize = 15.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    platformLabel(track.source) + "  " + listOf(track.artists, track.album)
                                        .filter { it.isNotBlank() }.joinToString(" / "),
                                    color = Muted, fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (multiSelect) {
                            Box(
                                modifier = Modifier.size(22.dp).clip(CircleShape)
                                    .background(if (isSelected) Color(0xFFE5484D) else Color.Transparent)
                                    .border(
                                        if (isSelected) 0.dp else 1.5.dp,
                                        if (isSelected) Color.Transparent else Muted.copy(alpha = 0.55f),
                                        CircleShape
                                    )
                                    .clickable {
                                        if (isSelected) selectedIndices.remove(index) else selectedIndices.add(index)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = "已选", tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        } else {
                            IconButton(onClick = {
                                onToggleFavoriteTrack(track)
                                if (isLocalFavorites && isFav) tracks.remove(track)
                            }) {
                                Icon(
                                    if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (isFav) "取消收藏" else "收藏",
                                    tint = if (isFav) Color(0xFFE5484D) else Muted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(onClick = { openOps(listOf(track)) }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Muted, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
        val topBarFraction = ((collapseFraction - 0.55f) / 0.45f).coerceIn(0f, 1f)
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Paper.copy(alpha = topBarFraction))
                .padding(top = statusBarPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                    Icon(
                        Icons.Filled.ArrowBack, contentDescription = "返回",
                        tint = lerp(Color.White, Ink, topBarFraction), modifier = Modifier.size(26.dp)
                    )
                }
                Text(
                    playlist.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).alpha(topBarFraction)
                )
                Box {
                    IconButton(onClick = { showDetailMenu = true }, modifier = Modifier.size(42.dp)) {
                        Icon(
                            Icons.Filled.MoreVert, contentDescription = "更多",
                            tint = lerp(Color.White, Ink, topBarFraction), modifier = Modifier.size(26.dp)
                        )
                    }
                    ZyDropdownMenu(expanded = showDetailMenu, onDismissRequest = { showDetailMenu = false }) {
                        ZyDropdownMenuItem(
                            text = { Text("刷新歌单", color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                showDetailMenu = false
                                refreshSeed++
                            }
                        )
                        if (customName != null) {
                            ZyDropdownMenuItem(
                                text = { Text("自定义封面", color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                onClick = {
                                    showDetailMenu = false
                                    coverPicker.launch("image/*")
                                }
                            )
                        }
                        ZyDropdownMenuItem(
                            text = { Text("导入音乐", color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Filled.PlaylistAdd, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                showDetailMenu = false
                                showImportMusic = true
                            }
                        )
                    }
                }
            }
        }
        if (multiSelect && !showOpsSheet && !showAddToSheet) {
            Surface(
                color = CardBg, shape = RoundedCornerShape(999.dp), shadowElevation = 10.dp,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 24.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ChipBg, shape = CircleShape,
                        modifier = Modifier.size(42.dp).clickable {
                            multiSelect = false
                            selectedIndices.clear()
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "退出多选", tint = Ink, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text("已选 ${selectedIndices.size} 首", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.weight(1f))
                    val allSelected = displayTracks.isNotEmpty() && displayTracks.all { it.first in selectedIndices }
                    Row(
                        modifier = Modifier.clickable {
                            if (allSelected) {
                                selectedIndices.removeAll(displayTracks.map { it.first }.toSet())
                            } else {
                                displayTracks.forEach { if (it.first !in selectedIndices) selectedIndices.add(it.first) }
                            }
                        }.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(26.dp).clip(CircleShape)
                                .background(if (allSelected) Color(0xFFE5484D) else Color.Transparent)
                                .border(
                                    if (allSelected) 0.dp else 1.5.dp,
                                    if (allSelected) Color.Transparent else Muted.copy(alpha = 0.55f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (allSelected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.width(7.dp))
                        Text("全选", color = Ink, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = ChipBg, shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable {
                            openOps(selectedIndices.mapNotNull { tracks.getOrNull(it) })
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("操作", color = OnChip, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, tint = OnChip, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        if (showImportMusic) {
            var importLink by remember { mutableStateOf("") }
            ZyAlertDialog(
                icon = Icons.Filled.Download,
                title = "导入音乐",
                confirmText = "导入",
                dismissText = "取消",
                confirmEnabled = !importingMusic,
                onDismissRequest = { if (!importingMusic) showImportMusic = false },
                onConfirm = { doImportMusic(importLink) }
            ) {
                    Column {
                        Text(
                            "粘贴网易云 / QQ 音乐 / 哔哩哔哩分享链接，单曲、歌单、B站视频都可以",
                            color = Muted, fontSize = 13.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = importLink, onValueChange = { importLink = it },
                            placeholder = { Text("分享链接", color = Muted, style = searchFieldTextStyle(16.sp)) },
                            textStyle = searchFieldTextStyle(16.sp).copy(color = Ink),
                            singleLine = false,
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                        )
                        if (importingMusic) {
                            Spacer(Modifier.height(10.dp))
                            Text("正在解析链接…", color = Muted, fontSize = 13.sp)
                        }
                    }
            }
        }
        if (showSortSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSortSheet = false },
                containerColor = CardBg,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(14.dp))
                        Text("排序方式", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                    listOf(
                        Triple("original", "歌单原顺序", Icons.Outlined.LibraryMusic),
                        Triple("name", "按歌曲名排序", Icons.Outlined.GraphicEq),
                        Triple("album", "按专辑名排序", Icons.Outlined.Album),
                        Triple("artist", "按歌手名排序", Icons.Outlined.Person)
                    ).forEach { (value, label, icon) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                sortMode = value
                                showSortSheet = false
                            }.padding(vertical = 17.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(18.dp))
                            Text(label, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            if (sortMode == value) {
                                Icon(Icons.Filled.Check, contentDescription = "当前排序", tint = Color(0xFFE5484D), modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
        if (showOpsSheet && opsTracks.isNotEmpty()) {
            ModalBottomSheet(
                onDismissRequest = { showOpsSheet = false },
                containerColor = CardBg,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CoverImage(opsTracks.first().coverUrl, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (opsTracks.size == 1) opsTracks.first().name else "已选 ${opsTracks.size} 首",
                                color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (opsTracks.size == 1) {
                                    listOf(opsTracks.first().artists, opsTracks.first().album)
                                        .filter { it.isNotBlank() }.joinToString(" · ")
                                } else {
                                    "${opsTracks.first().name} · ${opsTracks.first().artists} 等 ${opsTracks.size} 首"
                                },
                                color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { showOpsSheet = false }) {
                            Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                    Spacer(Modifier.height(6.dp))
                    listOf(
                        Triple(Icons.Filled.SkipNextIcon, "下一首播放") {
                            engine.enqueueNext(opsTracks.map { it.toQueueItem() })
                            onToast("已加入下一首播放")
                            showOpsSheet = false
                        },
                        Triple(Icons.Filled.FavoriteBorder, "收藏") {
                            var added = 0
                            opsTracks.forEach { track ->
                                val savedKey = track.toQueueItem().toSavedTrack().key()
                                if (favoriteTracks.none { it.key() == savedKey }) {
                                    onToggleFavoriteTrack(track)
                                    added++
                                }
                            }
                            onToast(if (added > 0) "已收藏 $added 首" else "这些歌已经在红心音乐里了")
                            showOpsSheet = false
                        },
                        Triple(Icons.Filled.Download, "下载") {
                            val list = opsTracks
                            showOpsSheet = false
                            doDownload(list)
                        },
                        Triple(Icons.Filled.QueueMusic, "加入播放队列") {
                            engine.enqueueEnd(opsTracks.map { it.toQueueItem() })
                            onToast("已加入播放队列")
                            showOpsSheet = false
                        },
                        Triple(Icons.Filled.PlaylistAdd, "添加到歌单") {
                            addToTracks = opsTracks
                            showOpsSheet = false
                            showAddToSheet = true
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
                    if (customName != null || isLocalFavorites) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val removing = opsTracks
                                if (customName != null) {
                                    val keys = removing.map { it.toQueueItem().toSavedTrack().key() }.toSet()
                                    val remaining = loadCustomPlaylistTracks(detailPrefs, customName)
                                        .filter { it.key() !in keys }
                                    saveSavedTracks(detailPrefs, customPlaylistKey(customName), remaining)
                                    UiState.playlistVersion++
                                } else {
                                    removing.forEach { track ->
                                        if (favoriteTracks.any { it.key() == track.toQueueItem().toSavedTrack().key() }) {
                                            onToggleFavoriteTrack(track)
                                        }
                                    }
                                }
                                tracks.removeAll(removing)
                                selectedIndices.clear()
                                if (multiSelect) multiSelect = false
                                onToast("已移除 ${removing.size} 首")
                                showOpsSheet = false
                            }.padding(vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFE5484D), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(18.dp))
                            Text("从歌单移除", color = Color(0xFFE5484D), fontSize = 16.sp, modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
        if (showAddToSheet && addToTracks.isNotEmpty()) {
            var newName by remember { mutableStateOf("") }
        var showCreateDialog by remember { mutableStateOf(false) }
            var names by remember { mutableStateOf(loadCustomPlaylistNames(detailPrefs)) }
            ModalBottomSheet(
                onDismissRequest = { showAddToSheet = false },
                containerColor = CardBg,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("添加到歌单", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("创建歌单", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { showCreateDialog = true }.padding(vertical = 6.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("已选 ${addToTracks.size} 首", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))
                    if (names.isEmpty()) {
                        Text("还没有本地歌单，点右上角创建歌单", color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(10.dp))
                    }
                    names.forEach { name ->
                        val playlistTracks = loadCustomPlaylistTracks(detailPrefs, name)
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val added = addTracksToCustomPlaylist(
                                    detailPrefs, name,
                                    addToTracks.map { it.toQueueItem().toSavedTrack() }
                                )
                                onToast(if (added > 0) "已添加 $added 首到「$name」" else "这些歌已经在「$name」里了")
                                showAddToSheet = false
                                if (multiSelect) {
                                    multiSelect = false
                                    selectedIndices.clear()
                                }
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverImage(
                                customPlaylistCoverPath(detailPrefs, name).ifBlank { playlistTracks.firstOrNull()?.coverUrl.orEmpty() },
                                Modifier.size(58.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(3.dp))
                                Text("本地歌单 · ${playlistTracks.size} 首", color = Muted, fontSize = 13.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
                if (showCreateDialog) {
                    ZyAlertDialog(
                        icon = Icons.Outlined.LibraryMusic,
                        title = "创建歌单", hero = true,
                        confirmText = "创建",
                        dismissText = "取消",
                        onDismissRequest = { showCreateDialog = false },
                        onConfirm = {
                        val trimmed = newName.trim()
                        if (trimmed.isBlank()) {
                            onToast("先输入歌单名称")
                        } else {
                            val added = addTracksToCustomPlaylist(
                                detailPrefs, trimmed,
                                addToTracks.map { it.toQueueItem().toSavedTrack() }
                            )
                            names = loadCustomPlaylistNames(detailPrefs)
                            showCreateDialog = false
                            onToast("已添加 $added 首到「$trimmed」")
                            showAddToSheet = false
                            if (multiSelect) {
                                multiSelect = false
                                selectedIndices.clear()
                            }
                        }
                        }
                    ) {
                        OutlinedTextField(
                            value = newName, onValueChange = { newName = it },
                            placeholder = { Text("歌单名称", style = searchFieldTextStyle(16.sp)) }, singleLine = true,
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    active: Boolean = true,
    engine: PlayerEngine,
    qqCookie: String = "",
    musicSource: String = "netease",
    cookie: String,
    initialTab: Int = 0,
    onClose: () -> Unit,
    onPlaylist: (NeteasePlaylist) -> Unit,
    onAlbum: (Netease.SearchAlbum) -> Unit = {},
    onArtist: (Netease.SearchArtist) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var loading by remember { mutableStateOf(false) }
    var searched by rememberSaveable { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var hotOffset by remember { mutableIntStateOf(0) }
    val songs = remember { mutableStateListOf<NeteaseTrack>() }
    val albums = remember { mutableStateListOf<Netease.SearchAlbum>() }
    val artists = remember { mutableStateListOf<Netease.SearchArtist>() }
    val playlists = remember { mutableStateListOf<NeteasePlaylist>() }
    val hot = remember { mutableStateListOf<String>() }
    val history = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getString("search_history", "")?.split("\n")?.filter { it.isNotBlank() } ?: emptyList())
        }
    }

    fun saveHistory() {
        prefs.edit().putString("search_history", history.joinToString("\n")).apply()
    }

    fun doSearch(keyword: String) {
        val word = keyword.trim()
        if (word.isEmpty()) return
        query = word
        loading = true
        searched = true
        history.remove(word)
        history.add(0, word)
        while (history.size > 10) history.removeAt(history.lastIndex)
        saveHistory()
        searchJob?.cancel()
        searchJob = scope.launch {
            runCatching {
                coroutineScope {
                    val selectedSources = resultSources(musicSource)
                    val songsDeferred = async(Dispatchers.IO) {
                        val perSource = selectedSources.map { source ->
                            runCatching {
                                when (source) {
                                    "qq" -> QqMusic.searchSongs(word, qqCookie.ifBlank { null })
                                    "kugou" -> Platforms.kugouSearch(word)
                                    "kuwo" -> Platforms.kuwoSearch(word)
                                    "soda" -> Platforms.sodaSearch(word)
                                    "bilibili" -> Bilibili.searchVideos(word)
                                    "apple" -> AppleMusic.searchSongs(context, word)
                                    "youtube" -> YouTubeMusic.searchSongs(word)
                                    "spotify" -> Spotify.searchSongs(context, word)
                                    else -> Netease.searchSongs(word, cookie.ifBlank { null })
                                }
                            }.getOrDefault(emptyList())
                        }
                        val seen = mutableSetOf<String>()
                        perSource.flatten().filter { track ->
                            seen.add(track.name.trim().lowercase() + "|" + track.artists.trim().lowercase())
                        }
                    }
                    val albumsDeferred = async(Dispatchers.IO) {
                        selectedSources.flatMap { source ->
                            runCatching {
                                when (source) {
                                    "qq" -> QqMusic.searchAlbums(word, qqCookie.ifBlank { null })
                                    "kugou" -> Platforms.kugouSearchAlbums(word)
                                    "kuwo" -> Platforms.kuwoSearchAlbums(word)
                                    "soda" -> Platforms.sodaSearchAlbums(word)
                                    "apple" -> AppleMusic.searchAlbums(context, word)
                                    "youtube" -> YouTubeMusic.searchAlbums(word)
                                    "spotify" -> Spotify.searchAlbums(context, word)
                                    "bilibili" -> emptyList()
                                    else -> Netease.searchAlbums(word, cookie.ifBlank { null })
                                }
                            }.getOrDefault(emptyList())
                        }.distinctBy { it.source + ":" + it.id + ":" + it.extraId }
                    }
                    val artistsDeferred = async(Dispatchers.IO) {
                        selectedSources.flatMap { source ->
                            runCatching {
                                when (source) {
                                    "qq" -> QqMusic.searchArtists(word, qqCookie.ifBlank { null })
                                    "kugou" -> Platforms.kugouSearchArtists(word)
                                    "kuwo" -> Platforms.kuwoSearchArtists(word)
                                    "soda" -> Platforms.sodaSearchArtists(word)
                                    "apple" -> AppleMusic.searchArtists(context, word)
                                    "youtube" -> YouTubeMusic.searchArtists(word)
                                    "spotify" -> Spotify.searchArtists(context, word)
                                    "bilibili" -> emptyList()
                                    else -> Netease.searchArtists(word, cookie.ifBlank { null })
                                }
                            }.getOrDefault(emptyList())
                        }.distinctBy { it.source + ":" + it.id + ":" + it.extraId }
                    }
                    val playlistsDeferred = async(Dispatchers.IO) {
                        selectedSources.flatMap { source ->
                            runCatching {
                                when (source) {
                                    "qq" -> QqMusic.searchPlaylists(word, qqCookie.ifBlank { null })
                                    "kugou" -> Platforms.kugouSearchPlaylists(word)
                                    "kuwo" -> Platforms.kuwoSearchPlaylists(word)
                                    "apple" -> AppleMusic.searchPlaylists(context, word)
                                    "youtube" -> YouTubeMusic.searchPlaylists(word)
                                    "spotify" -> Spotify.searchPlaylists(context, word)
                                    "soda" -> Platforms.sodaSearchPlaylists(word)
                                    "bilibili" -> emptyList()
                                    else -> Netease.searchPlaylists(word, cookie.ifBlank { null })
                                }
                            }.getOrDefault(emptyList())
                        }.distinctBy { it.source + ":" + it.id + ":" + it.extraId }
                    }
                    val songList = songsDeferred.await()
                    val albumList = albumsDeferred.await()
                    val artistList = artistsDeferred.await()
                    val playlistList = playlistsDeferred.await()
                    if (resultSources(musicSource) != listOf("netease") && songList.isEmpty()) {
                        onToast("所选平台搜索没有返回结果，可能需要登录或接口受限")
                    }
                    songs.clear(); songs.addAll(songList)
                    albums.clear(); albums.addAll(albumList)
                    artists.clear(); artists.addAll(artistList)
                    playlists.clear(); playlists.addAll(playlistList)
                }
            }.onFailure {
                if (it !is kotlinx.coroutines.CancellationException) onToast("搜索失败：${it.message}")
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        val list = withContext(Dispatchers.IO) { Netease.fetchHotSearch(cookie.ifBlank { null }) }
        hot.clear()
        hot.addAll(list)
    }

    BackHandler(enabled = active && searched) {
        searched = false
        query = ""
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        run {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (searched) {
                                searched = false
                                query = ""
                            } else onClose()
                        },
                        modifier = Modifier.size(34.dp).offset(x = (-7).dp)
                    ) {
                        Icon(
                            Icons.Filled.KeyboardArrowLeft,
                            contentDescription = "返回",
                            tint = Ink,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("搜索歌曲、歌手、专辑...", color = Muted, style = searchFieldTextStyle(14.sp)) },
                        textStyle = searchFieldTextStyle(14.sp).copy(color = Ink),
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "清除")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { doSearch(query) },
                            onDone = { doSearch(query) }
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                    )
                }
                if (!searched) {
                    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 72.dp)) {
                        if (hot.isNotEmpty()) {
                            item {
                                SectionTitle("热门搜索", "换一换") {
                                    hotOffset = if (hot.size <= 8) 0 else (hotOffset + 8) % hot.size
                                }
                            }
                            val visibleHot = List(minOf(8, hot.size)) { hot[(hotOffset + it) % hot.size] }
                            itemsIndexed(visibleHot.chunked(4)) { _, row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(bottom = 10.dp).horizontalScroll(rememberScrollState())
                                ) {
                                    row.forEach { word ->
                                        Surface(
                                            color = ChipBg, shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier.wrapContentWidth().clickable { doSearch(word) }
                                        ) {
                                            Text(
                                                word, fontSize = 13.sp, color = Ink, maxLines = 1, softWrap = false,
                                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (history.isNotEmpty()) {
                            item { SectionTitle("搜索历史") }
                            itemsIndexed(history.toList(), key = { _, word -> word }) { _, word ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { doSearch(word) }.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(word, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    IconButton(onClick = { history.remove(word); saveHistory() }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Filled.Close, contentDescription = "删除这条历史", tint = Muted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(30.dp))
                            Text(
                                "输入关键词，按回车开始搜索",
                                color = Muted,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                } else {
                    TabRow(selectedTabIndex = tab, containerColor = Paper, contentColor = VinylOrange) {
                        listOf("全部", "歌曲", "专辑", "歌手", "歌单").forEachIndexed { i, label ->
                            Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label, maxLines = 1) })
                        }
                    }
                    if (loading) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = VinylOrange)
                                Spacer(Modifier.height(12.dp))
                                Text("正在搜索…", color = Muted, fontSize = 13.sp)
                            }
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 72.dp)) {
                            if (tab == 0 || tab == 1) {
                                item { SectionTitle("歌曲", if (tab == 0 && songs.size > 5) "更多" else "") { tab = 1 } }
                                if (songs.isEmpty()) {
                                    item { Text("没有找到相关歌曲", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                itemsIndexed(if (tab == 0) songs.take(5) else songs, key = { index, t -> index.toString() + "|" + t.source + t.id + t.qqMid + t.extraId }) { _, track ->
                                    TrackRow(track, engine.currentNeteaseId == track.id && engine.playing) {
                                        engine.playQueue(
                                            songs.map { it.toQueueItem() },
                                            songs.indexOf(track)
                                        )
                                    }
                                }
                            }
                            if (tab == 0 || tab == 2) {
                                item { SectionTitle("专辑", if (tab == 0 && albums.size > 3) "更多" else "") { tab = 2 } }
                                if (albums.isEmpty()) {
                                    item { Text("没有找到相关专辑", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                val albumRows = (if (tab == 0) albums.take(3) else albums).chunked(3)
                                itemsIndexed(albumRows) { _, row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                                        row.forEach { album ->
                                            Column(modifier = Modifier.weight(1f).clickable { onAlbum(album) }) {
                                                CoverImage(album.coverUrl, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)))
                                                Spacer(Modifier.height(6.dp))
                                                Text(album.name, fontSize = 13.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(album.artist, fontSize = 11.sp, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            if (tab == 0 || tab == 3) {
                                item { SectionTitle("歌手", if (tab == 0 && artists.size > 5) "更多" else "") { tab = 3 } }
                                if (artists.isEmpty()) {
                                    item { Text("没有找到相关歌手", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                itemsIndexed(if (tab == 0) artists.take(5) else artists, key = { index, a -> index.toString() + "|" + a.source + a.id + a.extraId + a.name }) { _, artist ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { onArtist(artist) }.padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CoverImage(artist.avatarUrl, Modifier.size(52.dp).clip(CircleShape))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(artist.name, color = Ink, fontWeight = FontWeight.SemiBold)
                                            Text("${artist.albumCount} 张专辑 · ${artist.musicCount} 首歌曲", color = Muted, fontSize = 12.sp)
                                        }
                                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                                    }
                                }
                            }
                            if (tab == 0 || tab == 4) {
                                item { SectionTitle("歌单", if (tab == 0 && playlists.size > 3) "更多" else "") { tab = 4 } }
                                if (playlists.isEmpty()) {
                                    item { Text("没有找到相关歌单", color = Muted, modifier = Modifier.padding(vertical = 12.dp)) }
                                }
                                val playlistRows = (if (tab == 0) playlists.take(3) else playlists).chunked(3)
                                itemsIndexed(playlistRows) { _, row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                                        row.forEach { playlist ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                PlaylistGridCard(playlist) { onPlaylist(playlist) }
                                            }
                                        }
                                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(20.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MineScreen(
    zyName: String = "",
    zyAvatar: String = "",
    zyEmail: String = "",
    zyLoggedIn: Boolean = false,
    onZyLogin: () -> Unit = {},
    onZyAvatarPicked: (Uri) -> Unit = {},
    onZyLogout: () -> Unit = {},
    onOpenUserCenter: () -> Unit = {},
    onGoSource: () -> Unit = {},
    playlistCount: Int,
    favoriteCount: Int,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
    onPlaylists: () -> Unit,
    onStats: () -> Unit = {},
    onRank: () -> Unit = {},
    onDownloads: () -> Unit = {},
    onToast: (String) -> Unit
) {
    var showLoginConfirm by remember { mutableStateOf(false) }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onZyAvatarPicked(uri)
    }
    if (showLoginConfirm) {
        ZyAlertDialog(
            icon = Icons.Filled.Person,
            title = "登录 ZYMusic",
            confirmText = "去登录",
            dismissText = "取消",
            onDismissRequest = { showLoginConfirm = false },
            onConfirm = { showLoginConfirm = false; onZyLogin() }
        ) {
            Text("将打开浏览器登录，完成后自动返回应用", color = Muted, fontSize = 14.sp)
        }
    }
    val mineContext = LocalContext.current
    val statsVersion = PlayStats.version
    val totalListenSeconds = remember(statsVersion) { PlayStats.summary(mineContext.getSharedPreferences("zymusic", Context.MODE_PRIVATE)).totalSeconds }
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("我的", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                IconButton(onClick = onSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "设置", tint = Ink)
                }
            }
            Spacer(Modifier.height(16.dp))
            Surface(
                color = ChipBg, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().clickable {
                    if (!zyLoggedIn) showLoginConfirm = true else onOpenUserCenter()
                }
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.clickable {
                            if (zyLoggedIn) avatarPicker.launch("image/*") else showLoginConfirm = true
                        }) {
                            if (zyLoggedIn && zyAvatar.isNotBlank()) {
                                CoverImage(zyAvatar, Modifier.size(72.dp).clip(CircleShape), noCache = true)
                            } else {
                                Box(
                                    Modifier.size(72.dp).clip(CircleShape).background(VinylOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (zyLoggedIn) zyName.ifBlank { "ZYMusic" } else "ZYMusic",
                                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(if (zyLoggedIn) zyEmail.ifBlank { "已登录" } else "点击登录，同步歌单与插件", color = OnChip.copy(alpha = 0.72f), fontSize = 13.sp)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = OnChip.copy(alpha = 0.72f))
                    }
                    Spacer(Modifier.height(18.dp))
                    Row {
                        listOf<Triple<String, String, () -> Unit>>(
                            Triple(playlistCount.toString(), "歌单", onPlaylists),
                            Triple(favoriteCount.toString(), "我喜欢", onFavorites),
                            Triple(formatListenDuration(totalListenSeconds), "听歌总时长", onStats)
                        ).forEach { (value, label, action) ->
                            Column(
                                modifier = Modifier.weight(1f).clickable { action() }.padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(value, fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                                Text(label, color = OnChip.copy(alpha = 0.72f), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(
                color = CardBg, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().clickable { onGoSource() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.LibraryMusic, contentDescription = "平台账号登录", tint = VinylOrange, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("平台账号登录", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(3.dp))
                        Text("登录您的音乐平台账号", color = Muted, fontSize = 13.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                color = CardBg, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().clickable { onStats() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.BarChart, contentDescription = "播放统计", tint = VinylOrange, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("播放统计", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(3.dp))
                        Text("聆听时长、时光藏馆与常听排行", color = Muted, fontSize = 13.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                color = CardBg, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().clickable { onRank() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = "播放排行", tint = VinylOrange, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("播放排行", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(3.dp))
                        Text("听歌排行榜", color = Muted, fontSize = 13.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                color = CardBg, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().clickable { onDownloads() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(ChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "下载管理", tint = VinylOrange, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("下载管理", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(3.dp))
                        Text("查看下载进度与已下载音乐", color = Muted, fontSize = 13.sp)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
                }
            }
            Spacer(Modifier.height(22.dp))
            if (zyLoggedIn) {
                Button(
                    onClick = onZyLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = lerp(Color(0xFFE5484D), CardBg, 0.86f), contentColor = Color(0xFFD64545)),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("退出登录") }
            } else {
                Button(
                    onClick = { showLoginConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = VinylOrange),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("登录 ZYMusic")
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("ZYMusic v1.1.0", color = Muted, fontSize = 12.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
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
    onUserUpdated: (JSONObject) -> Unit, onToast: (String) -> Unit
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
    var proInput by remember { mutableStateOf("") }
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
        listOf("collected_playlists", "custom_playlist_names", "pinned_playlists", "hidden_playlists", "playlist_name_overrides", "playlist_cover_overrides").forEach { k ->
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
        val e = centerPrefs.edit()
        listOf("favorite_tracks", "collected_playlists", "custom_playlist_names", "pinned_playlists", "hidden_playlists", "playlist_name_overrides", "playlist_cover_overrides").forEach { k ->
            if (obj.has(k)) e.putString(k, obj.optString(k))
        }
        if (obj.has("platform_playlists")) e.putString("synced_platform_playlists", obj.optString("platform_playlists"))
        val tracks = obj.optJSONObject("custom_tracks")
        if (tracks != null) {
            val it = tracks.keys()
            while (it.hasNext()) { val n = it.next(); e.putString(customPlaylistKey(n), tracks.optString(n)) }
        }
        e.apply()
        UiState.playlistVersion++
        onPlaylistsSynced()
    }
    fun collectSettings(): JSONObject {
        val obj = JSONObject()
        centerPrefs.all.forEach { (k, v) ->
            if (k.startsWith("zy_") || k.contains("cookie") || k.contains("token") || k.contains("password") || k.contains("local") || k in listOf("downloaded_items", "recent_tracks", "favorite_tracks", "collected_playlists", "custom_playlist_names", "synced_platform_playlists", "pinned_playlists", "hidden_playlists", "playlist_name_overrides", "playlist_cover_overrides") || k.startsWith("custom_playlist_")) return@forEach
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
            if (k.startsWith("zy_") || k.contains("cookie") || k.contains("token") || k.contains("local") || k in listOf("downloaded_items", "recent_tracks", "favorite_tracks", "collected_playlists", "custom_playlist_names", "synced_platform_playlists")) continue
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
        listOf("netease_cookie", "qq_cookie", "qq_nickname", "kugou_cookie", "kuwo_cookie",
            "soda_cookie", "bilibili_cookie", "bilibili_nickname", "ms_token").forEach { k ->
            centerPrefs.getString(k, "")?.takeIf { it.isNotBlank() }?.let { obj.put(k, it) }
        }
        val spotify = JSONObject()
        centerContext.getSharedPreferences("spotify_auth", Context.MODE_PRIVATE).all.forEach { (k, v) ->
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
        listOf("netease_cookie", "qq_cookie", "qq_nickname", "kugou_cookie", "kuwo_cookie",
            "soda_cookie", "bilibili_cookie", "bilibili_nickname", "ms_token").forEach { k ->
            if (obj.has(k)) e.putString(k, obj.optString(k))
        }
        e.apply()
        obj.optJSONObject("spotify")?.let { sp ->
            val se = centerContext.getSharedPreferences("spotify_auth", Context.MODE_PRIVATE).edit()
            val it = sp.keys()
            while (it.hasNext()) {
                val k = it.next()
                when (val v = sp.opt(k)) {
                    is String -> se.putString(k, v)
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
                    val hasAccounts = listOf("netease_cookie", "qq_cookie", "kugou_cookie", "kuwo_cookie",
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
    if (dialog == "pro") {
        ZyAlertDialog(
            icon = Icons.Filled.Star, title = "Pro权益", confirmText = if (zyPro) "已激活" else "激活", dismissText = "取消",
            confirmEnabled = !busy && !zyPro && proInput.isNotBlank(),
            onDismissRequest = { dialog = "" },
            onConfirm = { submit("user/pro/activate", JSONObject().put("code", proInput.trim()), "Pro权益已激活") }
        ) {
            Column {
                Text(if (zyPro) "当前账号已是 Pro用户。" else "输入激活码激活 Pro权益。", color = Muted, fontSize = 14.sp)
                if (!zyPro) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = proInput, onValueChange = { proInput = it.trim().uppercase() }, singleLine = true, label = { Text("激活码") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize().graphicsLayer { translationX = size.width * slideX; alpha = 1f - slideX * 0.25f }.background(Paper).padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 110.dp)) {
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
                        Triple(Icons.Filled.Star, "Pro权益" to if (zyPro) "Pro用户已激活" else "输入激活码激活", { proInput = ""; dialog = "pro" })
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
                        if (index < 1) Box(Modifier.padding(start = 66.dp).fillMaxWidth().height(1.dp).background(Ink.copy(alpha = 0.06f)))
                    }
                }
            }
        }
    }
}

object PlayStats {
    private const val KEY = "play_stats_v1"
    var version by mutableIntStateOf(0)

    private fun load(prefs: android.content.SharedPreferences): JSONObject {
        val raw = prefs.getString(KEY, "") ?: ""
        if (raw.isBlank()) return JSONObject()
        val root = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        if (!root.optBoolean("key_migrated_v3")) {
            runCatching {
                val songs = root.optJSONObject("songs")
                if (songs != null) {
                    val legacyKeys = mutableListOf<String>()
                    val iter = songs.keys()
                    while (iter.hasNext()) {
                        val k = iter.next()
                        if (k.startsWith("l::")) legacyKeys.add(k)
                    }
                    legacyKeys.forEach { legacyKey ->
                        val legacy = songs.optJSONObject(legacyKey) ?: return@forEach
                        val title = legacy.optString("title").ifBlank { legacyKey.removePrefix("l::") }
                        var targetKey: String? = null
                        val iter2 = songs.keys()
                        while (iter2.hasNext()) {
                            val k = iter2.next()
                            if (k == legacyKey) continue
                            val obj = songs.optJSONObject(k) ?: continue
                            if (obj.optString("title").trim() == title.trim() && !k.startsWith("l::")) { targetKey = k; break }
                        }
                        if (targetKey != null) {
                            val target = songs.optJSONObject(targetKey)
                            if (target != null) {
                                target.put("sec", target.optLong("sec") + legacy.optLong("sec"))
                                if (target.optString("cover").isBlank()) target.put("cover", legacy.optString("cover"))
                                songs.remove(legacyKey)
                            }
                        }
                    }
                }
            }
            root.put("key_migrated_v3", true)
            prefs.edit().putString(KEY, root.toString()).apply()
        }
        return root
    }

    private fun save(prefs: android.content.SharedPreferences, root: JSONObject) {
        prefs.edit().putString(KEY, root.toString()).apply()
        version++
    }

    private fun today(): String = java.time.LocalDate.now().toString()

    fun splitArtists(raw: String): List<String> =
        raw.split("/", "、", ",", "，", " & ", " feat. ", " feat ", " ft. ", " ft ")
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }
            .distinctBy { artistKey(it) }

    fun artistKey(name: String): String {
        val cleaned = name.lowercase()
            .replace(Regex("""[\s\u3000·・._\-—'’"“”()（）\[\]【】]"""), "")
        val sb = StringBuilder()
        var last: Char? = null
        var run = 0
        for (ch in cleaned) {
            if (ch == last) run++ else { last = ch; run = 1 }
            if (run <= 2) sb.append(ch)
        }
        return sb.toString()
    }

    private fun dayObj(root: JSONObject, date: String): JSONObject {
        val days = root.optJSONObject("days") ?: JSONObject().also { root.put("days", it) }
        return days.optJSONObject(date) ?: JSONObject().also { days.put(date, it) }
    }

    fun recordPlay(prefs: android.content.SharedPreferences, track: SavedTrack) {
        runCatching {
            val root = load(prefs)
            val day = dayObj(root, today())
            day.put("plays", day.optInt("plays") + 1)
            if (track.coverUrl.isNotBlank()) {
                val covers = day.optJSONArray("covers") ?: JSONArray().also { day.put("covers", it) }
                val existing = (0 until covers.length()).map { covers.optString(it) }
                if (track.coverUrl !in existing) {
                    covers.put(track.coverUrl)
                    while (covers.length() > 12) covers.remove(0)
                }
            }
            val songs = root.optJSONObject("songs") ?: JSONObject().also { root.put("songs", it) }
            val song = songs.optJSONObject(track.key()) ?: JSONObject().also { songs.put(track.key(), it) }
            song.put("title", track.title)
            song.put("artist", track.artist)
            song.put("cover", track.coverUrl)
            song.put("plays", song.optInt("plays") + 1)
            splitArtists(track.artist).forEach { name ->
                val artists = root.optJSONObject("artists") ?: JSONObject().also { root.put("artists", it) }
                val artist = artists.optJSONObject(name) ?: JSONObject().also { artists.put(name, it) }
                artist.put("plays", artist.optInt("plays") + 1)
            }
            save(prefs, root)
        }
    }

    fun recordSeconds(prefs: android.content.SharedPreferences, track: SavedTrack, seconds: Int) {
        if (seconds <= 0) return
        runCatching {
            val root = load(prefs)
            val day = dayObj(root, today())
            day.put("sec", day.optLong("sec") + seconds)
            val daySongs = day.optJSONObject("songs") ?: JSONObject().also { day.put("songs", it) }
            val daySong = daySongs.optJSONObject(track.key()) ?: JSONObject().also { daySongs.put(track.key(), it) }
            if (track.coverUrl.isNotBlank()) daySong.put("cover", track.coverUrl)
            daySong.put("sec", daySong.optLong("sec") + seconds)
            val songs = root.optJSONObject("songs") ?: JSONObject().also { root.put("songs", it) }
            val song = songs.optJSONObject(track.key()) ?: JSONObject().also { songs.put(track.key(), it) }
            song.put("title", track.title)
            song.put("artist", track.artist)
            if (track.coverUrl.isNotBlank()) song.put("cover", track.coverUrl)
            song.put("sec", song.optLong("sec") + seconds)
            splitArtists(track.artist).forEach { name ->
                val artists = root.optJSONObject("artists") ?: JSONObject().also { root.put("artists", it) }
                val artist = artists.optJSONObject(name) ?: JSONObject().also { artists.put(name, it) }
                artist.put("sec", artist.optLong("sec") + seconds)
            }
            save(prefs, root)
        }
    }

    data class DayStat(val date: java.time.LocalDate, val seconds: Long, val plays: Int, val covers: List<String>, val topCover: String = "")
    data class SongStat(val title: String, val artist: String, val cover: String, val plays: Int, val seconds: Long)
    data class ArtistStat(val name: String, val plays: Int, val seconds: Long, val avatar: String = "")
    data class Summary(
        val totalSeconds: Long, val totalPlays: Int,
        val todaySeconds: Long, val todayPlays: Int,
        val weekSeconds: Long, val weekPlays: Int,
        val days: List<DayStat>, val songs: List<SongStat>, val artists: List<ArtistStat>
    )

    fun cacheArtistAvatar(prefs: android.content.SharedPreferences, name: String, avatar: String) {
        if (name.isBlank() || avatar.isBlank()) return
        runCatching {
            val root = load(prefs)
            val artists = root.optJSONObject("artists") ?: JSONObject().also { root.put("artists", it) }
            val artist = artists.optJSONObject(name) ?: JSONObject().also { artists.put(name, it) }
            artist.put("avatar", avatar)
            save(prefs, root)
        }
    }


    fun exportJson(prefs: android.content.SharedPreferences): JSONObject = load(prefs)

    fun importMerge(prefs: android.content.SharedPreferences, remote: JSONObject) {
        runCatching {
            val root = load(prefs)
            listOf("days", "songs", "artists").forEach { section ->
                val localSec = root.optJSONObject(section) ?: JSONObject().also { root.put(section, it) }
                val remoteSec = remote.optJSONObject(section) ?: return@forEach
                val keys = remoteSec.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val r = remoteSec.optJSONObject(k) ?: continue
                    val l = localSec.optJSONObject(k)
                    if (l == null) { localSec.put(k, JSONObject(r.toString())); continue }
                    if (r.optLong("sec") > l.optLong("sec")) l.put("sec", r.optLong("sec"))
                    if (r.optInt("plays") > l.optInt("plays")) l.put("plays", r.optInt("plays"))
                    listOf("title", "artist", "cover", "avatar").forEach { f ->
                        if (l.optString(f).isBlank() && r.optString(f).isNotBlank()) l.put(f, r.optString(f))
                    }
                    val rc = r.optJSONArray("covers")
                    if (rc != null && rc.length() > 0 && (l.optJSONArray("covers")?.length() ?: 0) == 0) l.put("covers", rc)
                    val rs = r.optJSONObject("songs")
                    if (rs != null) {
                        val ls = l.optJSONObject("songs") ?: JSONObject().also { l.put("songs", it) }
                        val sk = rs.keys()
                        while (sk.hasNext()) {
                            val kk = sk.next(); val rv = rs.optJSONObject(kk) ?: continue
                            val lv = ls.optJSONObject(kk)
                            if (lv == null || rv.optLong("sec") > lv.optLong("sec")) ls.put(kk, JSONObject(rv.toString()))
                        }
                    }
                }
            }
            save(prefs, root)
        }
    }

    fun summary(prefs: android.content.SharedPreferences): Summary {
        val root = load(prefs)
        val daysObj = root.optJSONObject("days") ?: JSONObject()
        val allDays = mutableListOf<DayStat>()
        val keys = daysObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val date = runCatching { java.time.LocalDate.parse(key) }.getOrNull() ?: continue
            val obj = daysObj.optJSONObject(key) ?: continue
            val coversArr = obj.optJSONArray("covers")
            val covers = if (coversArr == null) emptyList()
            else (0 until coversArr.length()).map { coversArr.optString(it) }.filter { it.isNotBlank() }
            var topCover = covers.lastOrNull().orEmpty()
            var topSec = -1L
            val daySongs = obj.optJSONObject("songs")
            if (daySongs != null) {
                val sk = daySongs.keys()
                while (sk.hasNext()) {
                    val so = daySongs.optJSONObject(sk.next()) ?: continue
                    if (so.optLong("sec") > topSec && so.optString("cover").isNotBlank()) {
                        topSec = so.optLong("sec"); topCover = so.optString("cover")
                    }
                }
            }
            allDays.add(DayStat(date, obj.optLong("sec"), obj.optInt("plays"), covers, topCover))
        }
        allDays.sortBy { it.date }
        val today = java.time.LocalDate.now()
        val firstDataDate = allDays.firstOrNull { it.plays > 0 || it.seconds > 0 }?.date
        val startDate = if (firstDataDate != null && firstDataDate.isAfter(today.minusDays(69))) firstDataDate else today.minusDays(69)
        val last70 = (0 until 70).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            allDays.firstOrNull { it.date == date } ?: DayStat(date, 0, 0, emptyList())
        }
        val songsObj = root.optJSONObject("songs") ?: JSONObject()
        val mergedSongs = linkedMapOf<String, SongStat>()
        val songKeys = songsObj.keys()
        while (songKeys.hasNext()) {
            val obj = songsObj.optJSONObject(songKeys.next()) ?: continue
            val title = obj.optString("title").trim()
            if (title.isBlank()) continue
            val artist = obj.optString("artist").trim()
            val mergeKey = title.lowercase() + "|" + artist.lowercase()
            val existing = mergedSongs[mergeKey]
            mergedSongs[mergeKey] = if (existing == null) {
                SongStat(title, artist, obj.optString("cover"), obj.optInt("plays"), obj.optLong("sec"))
            } else {
                SongStat(
                    existing.title,
                    existing.artist.ifBlank { artist },
                    existing.cover.ifBlank { obj.optString("cover") },
                    existing.plays + obj.optInt("plays"),
                    existing.seconds + obj.optLong("sec")
                )
            }
        }
        val songs = mergedSongs.values.toList()
        val artistsObj = root.optJSONObject("artists") ?: JSONObject()
        val mergedArtists = linkedMapOf<String, ArtistStat>()
        val artistKeys = artistsObj.keys()
        while (artistKeys.hasNext()) {
            val rawName = artistKeys.next()
            val obj = artistsObj.optJSONObject(rawName) ?: continue
            val names = splitArtists(rawName).ifEmpty { listOf(rawName.trim()) }
            names.forEach { name ->
                val key = artistKey(name)
                if (key.isBlank()) return@forEach
                val existing = mergedArtists[key]
                mergedArtists[key] = if (existing == null) {
                    ArtistStat(name, obj.optInt("plays"), obj.optLong("sec"), obj.optString("avatar"))
                } else {
                    ArtistStat(
                        if (name.length < existing.name.length) name else existing.name,
                        existing.plays + obj.optInt("plays"),
                        existing.seconds + obj.optLong("sec"),
                        existing.avatar.ifBlank { obj.optString("avatar") }
                    )
                }
            }
        }
        val artists = mergedArtists.values.toList()
        return Summary(
            totalSeconds = allDays.sumOf { it.seconds },
            totalPlays = allDays.sumOf { it.plays },
            todaySeconds = allDays.firstOrNull { it.date == today }?.seconds ?: 0,
            todayPlays = allDays.firstOrNull { it.date == today }?.plays ?: 0,
            weekSeconds = allDays.filter { !it.date.isBefore(today.minusDays(6)) }.sumOf { it.seconds },
            weekPlays = allDays.filter { !it.date.isBefore(today.minusDays(6)) }.sumOf { it.plays },
            days = last70,
            songs = songs.sortedWith(compareByDescending<SongStat> { it.plays }.thenByDescending { it.seconds }).take(10),
            artists = artists.sortedWith(compareByDescending<ArtistStat> { it.plays }.thenByDescending { it.seconds }).take(10)
        )
    }
}

private fun formatListenDuration(seconds: Long): String {
    if (seconds < 60) return "${seconds}秒"
    val minutes = seconds / 60
    if (minutes < 60) return "${minutes}分钟"
    val hours = minutes / 60
    val rest = minutes % 60
    return if (rest == 0L) "${hours}小时" else "${hours}小时${rest}分钟"
}


private fun formatDownloadBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024 -> String.format("%.1f MB", bytes / 1024f / 1024f)
    bytes >= 1024 -> String.format("%.0f KB", bytes / 1024f)
    else -> "$bytes B"
}

@Composable
fun DownloadManagerScreen(engine: PlayerEngine, onBack: () -> Unit, onToast: (String) -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { DownloadManager.ensureLoaded(context) }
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
                    Text("下载管理", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
                SectionTitle("正在下载 (${DownloadManager.tasks.size})")
                if (DownloadManager.tasks.isEmpty()) {
                    Text("暂无下载任务，在歌单里点下载后这里看进度", color = Muted, fontSize = 13.sp)
                }
            }
            itemsIndexed(DownloadManager.tasks, key = { _, task -> task.id }) { _, task ->
                Surface(color = CardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CoverImage(task.coverUrl, Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(task.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                if (task.totalBytes > 0) "${(task.progress * 100).toInt()}%" else task.status,
                                color = VinylOrange, fontWeight = FontWeight.Bold, fontSize = 14.sp
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { task.progress },
                            color = VinylOrange,
                            trackColor = ChipBg,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                buildString {
                                    append(task.status)
                                    append(" · ")
                                    append(formatDownloadBytes(task.downloadedBytes))
                                    if (task.totalBytes > 0) append(" / " + formatDownloadBytes(task.totalBytes))
                                    if (task.speedBps > 0) append(" · " + formatDownloadBytes(task.speedBps) + "/s")
                                },
                                color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f)
                            )
                            if (!task.status.startsWith("失败") && task.status != "已取消") {
                                TextButton(onClick = { DownloadManager.togglePause(task) }) {
                                    Text(if (task.paused) "继续" else "暂停", color = VinylOrange, fontSize = 13.sp)
                                }
                                TextButton(onClick = { DownloadManager.cancel(task) }) {
                                    Text("取消", color = Color(0xFFD64545), fontSize = 13.sp)
                                }
                            } else {
                                TextButton(onClick = { DownloadManager.tasks.remove(task) }) {
                                    Text("清除", color = Muted, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
            item { SectionTitle("已下载 (${DownloadManager.doneItems.size})") }
            if (DownloadManager.doneItems.isEmpty()) {
                item { Text("还没有已下载的音乐", color = Muted, fontSize = 13.sp) }
            } else {
                itemsIndexed(DownloadManager.doneItems, key = { index, item -> index.toString() + "|" + item.uri }) { index, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            engine.playQueue(
                                DownloadManager.doneItems.map {
                                    QueueItem(it.title, it.artist, localUri = Uri.parse(it.uri), coverUrl = it.coverUrl, source = "local")
                                },
                                index
                            )
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(item.coverUrl, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.artist} · ${formatDownloadBytes(item.sizeBytes)}", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = {
                            engine.playQueue(
                                listOf(QueueItem(item.title, item.artist, localUri = Uri.parse(item.uri), coverUrl = item.coverUrl, source = "local")),
                                0
                            )
                        }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "播放", tint = Muted)
                        }
                        IconButton(onClick = {
                            DownloadManager.removeDone(context, item, deleteFile = true)
                            onToast("已删除下载文件")
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "删除", tint = Muted, modifier = Modifier.size(21.dp))
                        }
                    }
                }
            }
        }
    }
}


private data class RankItem(val userId: Int, val name: String, val avatar: String, val isPro: Boolean, val plays: Int, val seconds: Long)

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
        if (metric == "seconds") formatListenDuration(item.seconds) else item.plays.toString() + " 次"
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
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
                                color = if (first) SoftBlue else CardBg,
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
                                    Text(item?.name ?: "虚位以待", color = Ink, fontWeight = FontWeight.Bold,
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
                            Text(
                                if (myIndex >= 0) "你排在第 " + (myIndex + 1) + " 名" else "暂未上榜",
                                color = Muted, fontSize = 13.sp
                            )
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
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    if (item.isPro) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(color = Color(0xFFF3D9A4), shape = RoundedCornerShape(6.dp)) {
                                            Text("Pro", color = Color(0xFF8A6414), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                        }
                                    }
                                }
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

@Composable
fun SettingsScreen(
    active: Boolean = true,
    initialPage: String = "main",
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    quality: String,
    effect: String,
    onQualityChange: (String) -> Unit,
    qqQuality: String = "qqflac",
    onQqQualityChange: (String) -> Unit = {},
    onEffectChange: (String) -> Unit,
    eqGains: List<Int> = listOf(0, 0, 0, 0, 0),
    onEqChange: (List<Int>) -> Unit = {},
    eqMode: String = "system",
    onEqModeChange: (String) -> Unit = {},
    dspGains: List<Int> = List(10) { 0 },
    onDspEqChange: (List<Int>) -> Unit = {},
    eqExtras: List<Int> = listOf(100, 0, 0, 0, 0, 0),
    onEqExtrasChange: (List<Int>) -> Unit = {},
    dynamicCoverEnabled: Boolean = false,
    onDynamicCoverChange: (Boolean) -> Unit = {},
    pluginQuality: String = "320k",
    onPluginQualityChange: (String) -> Unit = {},
    fadeSec: Int = 0,
    onFadeChange: (Int) -> Unit = {},
    onClearHistory: () -> Unit,
    onClearRecent: () -> Unit,
    resumeAfterInterrupt: Boolean = true,
    keepAlive: Boolean = false,
    simultaneousPlay: Boolean = false,
    autoplayOnOpen: Boolean = false,
    pauseOnHeadsetDisconnect: Boolean = true,
    dataReminder: Boolean = true,
    dataSaver: Boolean = false,
    flowBackground: Boolean = true,
    onFlowBackgroundChange: (Boolean) -> Unit = {},
    flowTone: String = "dark",
    onFlowToneChange: (String) -> Unit = {},
    capsuleTint: Boolean = false,
    onCapsuleTintChange: (Boolean) -> Unit = {},
    floatingBottomBar: Boolean = false,
    onFloatingBottomBarChange: (Boolean) -> Unit = {},
    statusLyricsEnabled: Boolean = false,
    statusLyricsColor: Int = android.graphics.Color.WHITE,
    statusLyricsX: Float = 70f,
    statusLyricsY: Float = 2f,
    statusLyricsWidth: Float = 220f,
    statusLyricsSize: Float = 13f,
    onStatusLyricsChange: (Boolean, Int, Float, Float, Float, Float) -> Unit = { _, _, _, _, _, _ -> },
    onStatusLyricsPreview: (Boolean) -> Unit = {},
    onPlaybackSettingChange: (String, Boolean) -> Unit = { _, _ -> },
    themeColorName: String = "blue",
    monetEnabled: Boolean = false,
    onMonetChange: (Boolean) -> Unit = {},
    onThemeColorChange: (String) -> Unit = {},
    musicSource: String = "netease",
    onMusicSourceChange: (String) -> Unit = {},
    playSource: String = "official",
    onPlaySourceChange: (String) -> Unit = {},
    neteaseLoggedIn: Boolean = false,
    qqLoggedIn: Boolean = false,
    qqNickname: String = "",
    onQqLoginSuccess: (QqSession) -> Unit = {},
    onQqLogout: () -> Unit = {},
    kugouLoggedIn: Boolean = false,
    sodaLoggedIn: Boolean = false,
    kuwoLoggedIn: Boolean = false,
    onKugouLoginSuccess: (String) -> Unit = {},
    onKugouLogout: () -> Unit = {},
    onKuwoLoginSuccess: (String) -> Unit = {},
    onKuwoLogout: () -> Unit = {},
    onSodaLoginSuccess: (String) -> Unit = {},
    onSodaLogout: () -> Unit = {},
    biliLoggedIn: Boolean = false,
    biliNickname: String = "",
    onBiliLoginSuccess: (String) -> Unit = {},
    onBiliLogout: () -> Unit = {},
    onNeteaseLoginSuccess: (String) -> Unit = {},
    onNeteaseLogout: () -> Unit = {},
    onToast: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cacheBytes by remember { mutableLongStateOf(ImageCache.cacheSizeBytes(context)) }
    var settingsPage by rememberSaveable { mutableStateOf(initialPage) }
    var pluginAddSignal by remember { mutableIntStateOf(0) }
    var pluginRepoOpen by remember { mutableStateOf(false) }
    val debugPrefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var debugUnlocked by remember { mutableStateOf(debugPrefs.getBoolean("debug_unlocked", false)) }
    BackHandler(enabled = active && (settingsPage != "main" || pluginRepoOpen)) {
        if (pluginRepoOpen) pluginRepoOpen = false else if (settingsPage == "thanks") settingsPage = "about" else settingsPage = "main"
    }
    val qualityDescriptions = mapOf(
        "sky" to "空间感更强，适合耳机",
        "jymaster" to "母带级细节，文件最大",
        "jyeffect" to "人声与乐器更通透",
        "hires" to "高解析度音频",
        "lossless" to "无损音质，推荐",
        "exhigh" to "极高音质，省流量",
        "standard" to "标准音质，最省流量"
    )
    val qqQualityLevels = listOf(
        Triple("qqmaster", "臻品母带", "需 SVIP/臻品权益，文件最大"),
        Triple("qqhires", "Hi-Res", "高解析度，需会员权益"),
        Triple("qqflac", "无损音质", "会员无损，推荐"),
        Triple("qq320", "极高音质", "320k，省流量"),
        Triple("qq128", "高品音质", "128k"),
        Triple("qq96", "标准音质", "96k，最省流量")
    )
    val effects = if (eqMode == "dsp") {
        DspEqState.presets.map { Triple(it.first, it.second, if (it.first == "custom") "在均衡器里手动调节" else "自研 DSP 10 频段预设") }
    } else listOf(
        Triple("original", "原声", "不做任何均衡处理"),
        Triple("pop", "流行", "人声靠前，旋律更明亮"),
        Triple("rock", "摇滚", "低频和高频更有冲击力"),
        Triple("classical", "古典", "层次细腻，空间感更宽"),
        Triple("vocal", "人声", "突出演唱与歌词清晰度"),
        Triple("bass", "重低音", "加强低频与鼓点"),
        Triple("custom", "自定义", "在均衡器里手动调节")
    )
    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        AnimatedContent(
            targetState = settingsPage,
            transitionSpec = {
                if (targetState == "main") {
                    (slideInHorizontally(tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(260)) { it / 4 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(180)))
                }
            },
            label = "settings-page"
        ) { page ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Spacer(Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(40.dp).align(Alignment.CenterStart).clickable { if (pluginRepoOpen) pluginRepoOpen = false else if (page == "main") onBack() else if (page == "thanks") settingsPage = "about" else settingsPage = "main" }) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Ink, modifier = Modifier.size(26.dp))
                        }
                    }
                    Text(
                        when (page) {
                            "appearance" -> "外观"
                            "quality" -> "音质"
                            "effect" -> "均衡器"
                            "equalizer" -> "均衡器"
                            "plugins" -> if (pluginRepoOpen) "仓库音源" else "插件"
                            "data" -> "数据与缓存"
                            "playback" -> "播放设置"
                            "beauty" -> "美观"
                            "statuslyrics" -> "状态栏歌词"
                            "about" -> "关于"
                            "thanks" -> "特别鸣谢"
                            "source" -> "音源"
                            "models" -> "模型"
                            "debug" -> "DebugGing"
                            "logs" -> "日志"
                            else -> "设置"
                        },
                        fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Ink,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    if (page == "plugins" && !pluginRepoOpen) {
                        Surface(color = ChipBg, shape = CircleShape, modifier = Modifier.size(40.dp).align(Alignment.CenterEnd).clickable { pluginAddSignal++ }) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Add, contentDescription = "添加音源", tint = Ink, modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                }
                if (page == "main") {
                    Spacer(Modifier.height(22.dp))
                    Text("应用", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SettingsEntryRow(Icons.Outlined.GraphicEq, "音质", Netease.qualityLevels.firstOrNull { it.first == quality }?.second ?: quality) { settingsPage = "quality" }
                            SettingsEntryRow(Icons.Outlined.GraphicEq, "均衡器", DspEqState.presets.firstOrNull { it.first == effect }?.second ?: effects.firstOrNull { it.first == effect }?.second ?: "原声") { settingsPage = "equalizer" }
                            SettingsEntryRow(Icons.Outlined.PlayArrow, "播放设置", "") { settingsPage = "playback" }
                            SettingsEntryRow(Icons.Outlined.Palette, "美观", "") { settingsPage = "beauty" }
                            SettingsEntryRow(Icons.Outlined.MusicNote, "状态栏歌词", if (statusLyricsEnabled) "已开启" else "已关闭") { settingsPage = "statuslyrics" }
                            SettingsEntryRow(Icons.Outlined.LibraryMusic, "音源", "结果 " + resultSourceLabel(musicSource) + " · 播放 " + when (playSource) { "plugin" -> "插件"; "builtin" -> "内置"; else -> "官方" }) { settingsPage = "source" }
                            SettingsEntryRow(Icons.Outlined.Extension, "插件", "洛雪音源") { pluginRepoOpen = false; settingsPage = "plugins" }
                            SettingsEntryRow(Icons.Outlined.GraphicEq, "模型", VocalSeparation.appliedModel(context)?.name ?: "人声分离") { settingsPage = "models" }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("数据", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SettingsEntryRow(Icons.Outlined.Delete, "数据与缓存", "") { settingsPage = "data" }
                            SettingsEntryRow(Icons.Outlined.Info, "日志", if (AppLog.isEnabled(context)) "已开启" else "已关闭") { settingsPage = "logs" }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("关于", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SettingsEntryRow(Icons.Outlined.Info, "关于 ZYMusic", "1.0.0") { settingsPage = "about" }
                            if (debugUnlocked) {
                                SettingsEntryRow(Icons.Outlined.Extension, "DebugGing", "调试") { settingsPage = "debug" }
                            }
                        }
                    }
                }

                if (page == "logs") {
                    var logEnabled by remember { mutableStateOf(AppLog.isEnabled(context)) }
                    var logFilter by remember { mutableStateOf("all") }
                    var logTick by remember { mutableIntStateOf(0) }
                    val logClipboard = LocalClipboardManager.current
                    LaunchedEffect(Unit) {
                        while (true) {
                            delay(1000)
                            logTick++
                        }
                    }
                    val logLines = remember(logFilter, logTick, logEnabled) { AppLog.read(context, logFilter) }
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                            SettingsSwitchLine("记录日志", logEnabled) { value ->
                                logEnabled = value
                                AppLog.setEnabled(context, value)
                                logTick++
                            }
                            Text("默认关闭，关闭时不记录任何日志。开启后记录结构化诊断日志（时间、类别、取链档位与返回码、试听判定、起播耗时、失败原因、登录状态码、崩溃堆栈），只保存在本机。", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    EqDropdownRow(
                        title = "日志筛选",
                        currentLabel = when (logFilter) {
                            AppLog.LOGIN -> "登录"; AppLog.PLAY -> "播放"
                            AppLog.CRASH -> "崩溃"; AppLog.SYSTEM -> "系统"; else -> "全部"
                        },
                        options = listOf(
                            Triple("all", "全部", ""), Triple(AppLog.LOGIN, "登录", ""),
                            Triple(AppLog.PLAY, "播放", ""), Triple(AppLog.CRASH, "崩溃", ""),
                            Triple(AppLog.SYSTEM, "系统", "")
                        ),
                        selected = logFilter,
                        onSelect = { logFilter = it }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { logTick++ }) {
                            Text("刷新", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
                        }
                        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable {
                            if (logLines.isEmpty()) onToast("暂无日志可复制")
                            else {
                                logClipboard.setText(AnnotatedString(logLines.reversed().joinToString("\n")))
                                onToast("日志已复制")
                            }
                        }) {
                            Text("复制日志", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
                        }
                        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { AppLog.clear(context); logTick++ }) {
                            Text("清空日志", color = Color(0xFFD64545), fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    if (logLines.isEmpty()) {
                        EmptyText(if (logEnabled) "暂无日志" else "日志已关闭，开启后开始记录")
                    } else {
                        Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                logLines.take(200).forEach { line ->
                                    val parts = line.split("|", limit = 3)
                                    Text((parts.getOrNull(0) ?: "") + "  " + when (parts.getOrNull(1)) {
                                        AppLog.LOGIN -> "登录"; AppLog.PLAY -> "播放"; AppLog.CRASH -> "崩溃"; else -> "系统"
                                    }, color = Muted, fontSize = 11.sp)
                                    Text(parts.getOrNull(2) ?: line, color = Ink, fontSize = 13.sp, lineHeight = 18.sp)
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
                if (page == "models") {
                    VocalSeparation.init(context)
                    SectionTitle("人声分离模型")
                    Text(
                        "模型在本机运行，不上传音频。先安装推理运行库，再下载模型；当前设备可用的排在前面，下载后点应用，再到播放页三点抽屉里调节人声和伴奏。",
                        color = Muted, fontSize = 13.sp, lineHeight = 20.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    val npuArch = VocalSeparation.npuArchitecture()
                    val runtimesInstalled = VocalSeparation.runtimeInstalled && (npuArch == null || VocalSeparation.npuRuntimeInstalled)
                    val runtimesDownloading = VocalSeparation.runtimeDownloading || VocalSeparation.npuRuntimeDownloading
                    val runtimesProgress = when {
                        VocalSeparation.runtimeDownloading -> VocalSeparation.runtimeProgress * 0.85f
                        VocalSeparation.npuRuntimeDownloading -> 0.85f + VocalSeparation.npuRuntimeProgress * 0.15f
                        else -> 0f
                    }
                    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("推理运行库", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                if (runtimesInstalled) {
                                    Surface(color = VinylOrange, shape = RoundedCornerShape(999.dp)) {
                                        Text("已安装", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (npuArch != null) "约 13.9MB，依赖库和 NPU 运行库一起装，不占安装包体积。卸载后人声分离不可用，模型文件保留。"
                                else "约 11.9MB（含依赖库），人声分离必需，不占安装包体积。卸载后人声分离不可用，模型文件保留。",
                                color = Muted, fontSize = 13.sp, lineHeight = 19.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(VocalSeparation.npuNote(), color = Muted, fontSize = 12.sp)
                            if (runtimesDownloading) {
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { runtimesProgress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = VinylOrange
                                )
                                Spacer(Modifier.height(6.dp))
                                Text("下载中 ${(runtimesProgress * 100).roundToInt()}%", color = Muted, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(14.dp))
                            if (runtimesInstalled) {
                                Surface(
                                    color = ChipBg, shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        VocalSeparation.uninstallAllRuntimes(context)
                                        onToast("运行库已卸载")
                                    }
                                ) {
                                    Text("卸载运行库", color = Color(0xFFE5484D), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
                                }
                            } else {
                                Surface(
                                    color = if (runtimesDownloading) ChipBg else VinylOrange,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.fillMaxWidth().clickable(enabled = !runtimesDownloading) {
                                        VocalSeparation.downloadAllRuntimes(context) { error ->
                                            scope.launch {
                                                onToast(if (error.isBlank()) "运行库已安装，可以下载模型了" else error)
                                            }
                                        }
                                    }
                                ) {
                                    Text(
                                        if (runtimesDownloading) "下载中" else "下载运行库",
                                        color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val sortedModels = VocalSeparation.models.sortedByDescending {
                        VocalSeparation.modelAvailable(context, it).first
                    }
                    sortedModels.forEach { model ->
                        val downloaded = VocalSeparation.isDownloaded(context, model)
                        val applied = VocalSeparation.appliedModelId == model.id && downloaded
                        val (available, availableNote) = VocalSeparation.modelAvailable(context, model)
                        val downloading = VocalSeparation.downloadingId == model.id
                        val runtimeOk = if (model.tier == "npu") VocalSeparation.npuRuntimeInstalled else VocalSeparation.runtimeInstalled
                        Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(model.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    if (applied) {
                                        Surface(color = VinylOrange, shape = RoundedCornerShape(999.dp)) {
                                            Text("使用中", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(model.note, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (available) availableNote else availableNote,
                                    color = if (available) Muted else Color(0xFFE5484D), fontSize = 12.sp
                                )
                                if (downloading) {
                                    Spacer(Modifier.height(12.dp))
                                    LinearProgressIndicator(
                                        progress = { VocalSeparation.downloadProgress },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = VinylOrange
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text("下载中 ${(VocalSeparation.downloadProgress * 100).roundToInt()}%", color = Muted, fontSize = 12.sp)
                                }
                                Spacer(Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (!downloaded) {
                                        Surface(
                                            color = if (available && runtimeOk && VocalSeparation.downloadingId.isEmpty()) VinylOrange else ChipBg,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f).clickable(enabled = available && runtimeOk && VocalSeparation.downloadingId.isEmpty()) {
                                                VocalSeparation.download(context, model) { error ->
                                                    scope.launch {
                                                        if (error.isBlank()) {
                                                            VocalSeparation.apply(context, model)
                                                            onToast("模型已下载并应用")
                                                        } else onToast(error)
                                                    }
                                                }
                                            }
                                        ) {
                                            Text(
                                                if (downloading) "下载中" else if (!runtimeOk) "先安装运行库" else "下载并应用",
                                                color = if (available && runtimeOk) Color.White else Muted,
                                                fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 12.dp)
                                            )
                                        }
                                    } else {
                                        if (!applied) {
                                            Surface(
                                                color = VinylOrange, shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier.weight(1f).clickable {
                                                    VocalSeparation.apply(context, model)
                                                    onToast("已应用${model.name}")
                                                }
                                            ) {
                                                Text("应用", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
                                            }
                                        }
                                        Surface(
                                            color = ChipBg, shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f).clickable {
                                                VocalSeparation.delete(context, model)
                                                onToast("已删除${model.name}")
                                            }
                                        ) {
                                            Text("删除", color = Color(0xFFE5484D), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "设备：${Build.SUPPORTED_ABIS.firstOrNull() ?: "未知"} · 内存约 ${"%.1f".format(VocalSeparation.totalRamGb(context))}GB · 安卓 ${Build.VERSION.RELEASE}",
                        color = Muted, fontSize = 12.sp
                    )
                }
                if (page == "about") {
                    AboutSettingsContent(
                        onSpecialThanks = { settingsPage = "thanks" },
                        onDebugUnlocked = {
                            debugPrefs.edit().putBoolean("debug_unlocked", true).apply()
                            debugUnlocked = true
                        }
                    )
                }
                if (page == "debug") {
                    DebugSettingsContent()
                }
                if (page == "thanks") {
                    SpecialThanksContent()
                }
                if (page == "appearance") {
                SectionTitle("外观")
                Text("暗色模式会立即应用到整个应用", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(
                        Triple("system", "跟随系统", "自动切换"),
                        Triple("light", "浅色", "淡蓝白界面"),
                        Triple("dark", "暗色", "深蓝黑界面")
                    ).forEach { (value, label, description) ->
                        val selected = themeMode == value
                        Surface(
                            color = if (selected) SoftBlue else CardBg,
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = if (selected) 0.dp else 1.dp,
                            modifier = Modifier.weight(1f).heightIn(min = 92.dp).clickable { onThemeModeChange(value) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        when (value) {
                                            "dark" -> Icons.Filled.DarkMode
                                            "light" -> Icons.Filled.LightMode
                                            else -> Icons.Filled.PhoneAndroid
                                        },
                                        contentDescription = null,
                                        tint = if (selected) VinylOrange else Color.White.copy(alpha = 0.62f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Icon(
                                        if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = if (selected) "已选择" else null,
                                        tint = if (selected) VinylOrange else Muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(description, color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchLine("悬浮底部栏", floatingBottomBar) { onFloatingBottomBarChange(it) }
                }
                }
                if (page == "quality") {
                    SectionTitle("各平台音质")
                    Text("点卡片选择音质，拿不到所选音质时自动降档，播放页显示实际音质", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    QualityPlatformCard(
                        platform = "网易云音乐",
                        current = Netease.qualityLevels.firstOrNull { it.first == quality }?.second ?: quality,
                        options = Netease.qualityLevels.map { Triple(it.first, it.second, qualityDescriptions[it.first].orEmpty()) },
                        selected = quality,
                        onSelect = onQualityChange
                    )
                    Spacer(Modifier.height(12.dp))
                    QualityPlatformCard(
                        platform = "QQ音乐",
                        current = qqQualityLevels.firstOrNull { it.first == qqQuality }?.second ?: qqQuality,
                        options = qqQualityLevels,
                        selected = qqQuality,
                        onSelect = onQqQualityChange
                    )
                    Spacer(Modifier.height(12.dp))
                    QualityPlatformCard(
                        platform = "洛雪插件",
                        current = pluginQuality,
                        options = listOf(
                            Triple("flac24bit", "flac24bit", "Hi-Res 无损，插件支持时生效"),
                            Triple("flac", "flac", "无损音质，推荐"),
                            Triple("320k", "320k", "极高音质，省流量"),
                            Triple("128k", "128k", "标准音质，最省流量")
                        ),
                        selected = pluginQuality,
                        onSelect = onPluginQualityChange
                    )
                    Spacer(Modifier.height(12.dp))
                    listOf(
                        "酷狗音乐" to "官方音质（登录会员后自动取最高可用）",
                        "酷我音乐" to "官方音质（登录会员后自动取最高可用）",
                        "汽水音乐" to "官方音质（登录会员后自动取完整版）",
                        "哔哩哔哩" to "官方音质（登录后取最高可用码率）",
                        "Apple Music" to "网页播放器音质（随订阅权益）",
                        "YouTube Music" to "网页播放器音质（随账号权益）",
                        "Spotify" to "网页播放器音质（Premium 最高）"
                    ).forEach { (platform, desc) ->
                        QualityPlatformCard(
                            platform = platform,
                            current = "官方音质",
                            options = listOf(Triple("official", "官方音质", desc)),
                            selected = "official",
                            onSelect = {}
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            item {
                if (page == "quality") Spacer(Modifier.height(8.dp))
                if (page == "effect") {
                SectionTitle("播放音效")
                Text("切换后立即作用到正在播放的歌曲", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                EqDropdownRow(
                    title = "播放音效",
                    currentLabel = effects.firstOrNull { it.first == effect }?.second ?: "原声",
                    options = effects,
                    selected = effect,
                    onSelect = onEffectChange
                )
                Spacer(Modifier.height(12.dp))
                }
            }
            item {
                if (page == "equalizer" || page == "effect") Spacer(Modifier.height(8.dp))
                if (page == "data") {
                SectionTitle("数据与缓存")
                Surface(color = CardBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            title = "清理图片缓存",
                            subtitle = "歌单、专辑和歌手图片缓存约 ${formatBytes(cacheBytes)}",
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { ImageCache.clear(context) }
                                    cacheBytes = ImageCache.cacheSizeBytes(context)
                                    onToast("图片缓存已清理")
                                }
                            }
                        )
                        SettingsActionRow("清空搜索历史", "删除搜索页保存的关键词", onClearHistory)
                        SettingsActionRow("清空最近播放", "删除本机保存的播放记录", onClearRecent)
                    }
                }
                }
                if (page == "equalizer") {
                    EqualizerSettingsContent(
                        eqMode = eqMode, onEqModeChange = onEqModeChange,
                        effect = effect, onEffectChange = onEffectChange,
                        eqGains = eqGains, onEqChange = onEqChange,
                        dspGains = dspGains, onDspEqChange = onDspEqChange,
                        eqExtras = eqExtras, onEqExtrasChange = onEqExtrasChange,
                        onToast = onToast
                    )
                }
                if (page == "playback") {
                    PlaybackSettingsContent(
                        resumeAfterInterrupt = resumeAfterInterrupt,
                        keepAlive = keepAlive,
                        simultaneousPlay = simultaneousPlay,
                        autoplayOnOpen = autoplayOnOpen,
                        pauseOnHeadsetDisconnect = pauseOnHeadsetDisconnect,
                        dataReminder = dataReminder,
                        dataSaver = dataSaver,
                        fadeSec = fadeSec,
                        onFadeChange = onFadeChange,
                        dynamicCoverEnabled = dynamicCoverEnabled,
                        onDynamicCoverChange = onDynamicCoverChange,
                        onChange = onPlaybackSettingChange,
                        onToast = onToast
                    )
                }
                if (page == "beauty") {
                    BeautySettingsContent(
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        floatingBottomBar = floatingBottomBar,
                        onFloatingBottomBarChange = onFloatingBottomBarChange,
                        themeColorName = themeColorName,
                        monetEnabled = monetEnabled,
                        onMonetChange = onMonetChange,
                        onThemeColorChange = onThemeColorChange,
                        flowBackground = flowBackground,
                        onFlowBackgroundChange = onFlowBackgroundChange,
                        flowTone = flowTone,
                        onFlowToneChange = onFlowToneChange,
                        capsuleTint = capsuleTint,
                        onCapsuleTintChange = onCapsuleTintChange,
                        onToast = onToast
                    )
                }
                if (page == "statuslyrics") {
                    StatusLyricsSettingsContent(
                        enabled = statusLyricsEnabled,
                        colorArgb = statusLyricsColor,
                        xDp = statusLyricsX,
                        yDp = statusLyricsY,
                        widthDp = statusLyricsWidth,
                        textSizeSp = statusLyricsSize,
                        onChange = onStatusLyricsChange,
                        onPreview = onStatusLyricsPreview,
                        onToast = onToast
                    )
                }
                if (page == "plugins") {
                    PluginsSettingsContent(
                        onToast = onToast,
                        addSignal = pluginAddSignal,
                        repoOpen = pluginRepoOpen,
                        onRepoOpenChange = { pluginRepoOpen = it }
                    )
                }
                if (page == "source") {
                    SourceSettingsContent(
                        musicSource = musicSource,
                        onMusicSourceChange = onMusicSourceChange,
                        playSource = playSource,
                        onPlaySourceChange = onPlaySourceChange,
                        neteaseLoggedIn = neteaseLoggedIn,
                        qqLoggedIn = qqLoggedIn,
                        qqNickname = qqNickname,
                        onQqLoginSuccess = onQqLoginSuccess,
                        onQqLogout = onQqLogout,
                        kugouLoggedIn = kugouLoggedIn,
                        sodaLoggedIn = sodaLoggedIn,
                        kuwoLoggedIn = kuwoLoggedIn,
                        onKugouLoginSuccess = onKugouLoginSuccess,
                        onKugouLogout = onKugouLogout,
                        onKuwoLoginSuccess = onKuwoLoginSuccess,
                        onKuwoLogout = onKuwoLogout,
                        onSodaLoginSuccess = onSodaLoginSuccess,
                        onSodaLogout = onSodaLogout,
                        biliLoggedIn = biliLoggedIn,
                        biliNickname = biliNickname,
                        onBiliLoginSuccess = onBiliLoginSuccess,
                        onBiliLogout = onBiliLogout,
                        onNeteaseLoginSuccess = onNeteaseLoginSuccess,
                        onNeteaseLogout = onNeteaseLogout,
                        onToast = onToast
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        }
    }
}


private fun httpGetText(url: String, accept: String = "*/*"): Pair<String, String> {
    return try {
        val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = 12000
        conn.readTimeout = 15000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36")
        conn.setRequestProperty("Accept", accept)
        val code = conn.responseCode
        val text = if (code in 200..299) {
            conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
        } else ""
        conn.disconnect()
        if (text.isNotBlank()) text to "" else "" to "HTTP $code"
    } catch (e: Exception) {
        "" to (e.javaClass.simpleName + (e.message?.let { ": $it" } ?: ""))
    }
}

private fun fetchRepoNames(): Pair<List<String>, String> {
    val errors = mutableListOf<String>()
    val (jsText, jsError) = httpGetText(
        "https://data.jsdelivr.com/v1/packages/gh/pdone/lx-music-source@main",
        "application/json"
    )
    if (jsText.isNotBlank()) {
        val names = runCatching {
            val files = org.json.JSONObject(jsText).optJSONArray("files")
            val result = mutableListOf<String>()
            if (files != null) {
                for (i in 0 until files.length()) {
                    val item = files.optJSONObject(i) ?: continue
                    if (item.optString("type") != "directory") continue
                    val name = item.optString("name")
                    val children = item.optJSONArray("files")
                    var hasLatest = false
                    if (children != null) {
                        for (j in 0 until children.length()) {
                            if (children.optJSONObject(j)?.optString("name") == "latest.js") hasLatest = true
                        }
                    }
                    if (name.isNotBlank() && hasLatest && !name.startsWith(".")) result.add(name)
                }
            }
            result.sorted()
        }.getOrDefault(emptyList())
        if (names.isNotEmpty()) return names to ""
        errors.add("jsDelivr 返回内容无法解析")
    } else {
        errors.add("jsDelivr $jsError")
    }
    val (ghText, ghError) = httpGetText(
        "https://api.github.com/repos/pdone/lx-music-source/contents/",
        "application/vnd.github+json"
    )
    if (ghText.isNotBlank()) {
        val names = runCatching {
            val arr = org.json.JSONArray(ghText)
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val name = item.optString("name")
                if (item.optString("type") == "dir" && name.isNotBlank() &&
                    name != "archive" && name != "tests" && !name.startsWith(".")
                ) result.add(name)
            }
            result.sorted()
        }.getOrDefault(emptyList())
        if (names.isNotEmpty()) return names to ""
        errors.add("GitHub 返回内容无法解析")
    } else {
        errors.add("GitHub $ghError")
    }
    return emptyList<String>() to errors.joinToString("；")
}

private fun fetchRepoScript(name: String): Pair<String, String> {
    val channels = listOf(
        "jsDelivr" to "https://cdn.jsdelivr.net/gh/pdone/lx-music-source@main/$name/latest.js",
        "gh-proxy" to "https://gh-proxy.org/https://raw.githubusercontent.com/pdone/lx-music-source/main/$name/latest.js",
        "GitHub" to "https://raw.githubusercontent.com/pdone/lx-music-source/main/$name/latest.js",
        "ghfast" to "https://ghfast.top/https://raw.githubusercontent.com/pdone/lx-music-source/main/$name/latest.js"
    )
    val errors = mutableListOf<String>()
    for ((label, url) in channels) {
        val (text, error) = httpGetText(url)
        if (text.length > 100 && !text.trimStart().startsWith("<")) return text to ""
        errors.add("$label ${if (error.isNotBlank()) error else "内容无效"}")
    }
    return "" to errors.joinToString("；")
}

@Composable
private fun AddSourceOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(color = ChipBg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { onClick() }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(subtitle, color = Muted, fontSize = 12.sp)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
        }
    }
}

private fun speedLatencyColor(elapsedMs: Long): Color = when {
    elapsedMs < 0L -> Muted
    elapsedMs < 800L -> Color(0xFF1FA855)
    elapsedMs <= 2000L -> Color(0xFFE8A100)
    else -> Color(0xFFE5484D)
}

private fun parseSpeedResults(json: String): List<LxSpeedResult> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        val arr = org.json.JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            LxSpeedResult(
                platform = o.optString("platform"),
                platformName = o.optString("platformName"),
                quality = o.optString("quality"),
                state = o.optString("state"),
                elapsedMs = o.optLong("elapsedMs", -1L),
                error = o.optString("error")
            )
        }
    }.getOrDefault(emptyList())
}

@Composable
private fun PluginsSettingsContent(
    onToast: (String) -> Unit,
    addSignal: Int = 0,
    repoOpen: Boolean = false,
    onRepoOpenChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var plugins by remember { mutableStateOf(LxPluginStore.list(context)) }
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    LaunchedEffect(addSignal) { if (addSignal > 0) showAddSheet = true }
    var repoNames by remember { mutableStateOf<List<String>>(emptyList()) }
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
                val status = LxPluginEngine.checkPlugin(context, imported)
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

    fun downloadRepoAndImport(name: String) {
        scope.launch {
            busy = true
            val (script, error) = withContext(Dispatchers.IO) { fetchRepoScript(name) }
            busy = false
            if (script.isBlank()) onToast("下载音源 $name 失败：$error") else importScript(script)
        }
    }

    fun loadRepoList() {
        scope.launch {
            repoLoading = true
            repoError = ""
            val (names, error) = withContext(Dispatchers.IO) { fetchRepoNames() }
            repoLoading = false
            if (names.isEmpty()) {
                repoError = "读取仓库音源列表失败：$error"
            } else {
                repoNames = names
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
                when {
                    repoLoading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = VinylOrange, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("正在读取仓库音源列表…", color = Muted, fontSize = 13.sp)
                    }
                    repoError.isNotBlank() -> Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(repoError, color = Ink, fontSize = 13.sp)
                            Spacer(Modifier.height(12.dp))
                            Surface(color = VinylOrange, shape = RoundedCornerShape(999.dp), modifier = Modifier.clickable { loadRepoList() }) {
                                Text("重试", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp))
                            }
                        }
                    }
                    else -> repoNames.forEach { name ->
                        Surface(
                            color = CardBg, shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clickable(enabled = !busy) {
                                onRepoOpenChange(false)
                                downloadRepoAndImport(name)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    
                                }
                                Text("下载", color = VinylOrange, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
                if (busy) {
                    Spacer(Modifier.height(8.dp))
                    Text("正在下载导入…", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            Column {
                Spacer(Modifier.height(4.dp))
    SectionTitle("已导入音源")
    if (plugins.isEmpty()) {
        Text("还没有插件。点右上角 +，从文件导入或从仓库获取。", color = Muted, fontSize = 12.sp)
    } else {
        plugins.forEach { plugin ->
            Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plugin.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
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
                    AddSourceOption(Icons.Outlined.LibraryMusic, "仓库获取", "从 lx-music-source 仓库选择音源下载") {
                        showAddSheet = false
                        onRepoOpenChange(true)
                        if (repoNames.isEmpty() && !repoLoading) loadRepoList()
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
private fun QualityPlatformCard(
    platform: String,
    current: String,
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
                Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(platform, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                Text(current, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
            }
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                ZyDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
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


private fun dynamicCoverUri(value: String): Uri =
    if (value.startsWith("http://") || value.startsWith("https://")) Uri.parse(value)
    else Uri.fromFile(java.io.File(value))

@Composable
private fun EqDropdownRow(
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
private fun EqualizerSettingsContent(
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
private fun IosSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
private fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
private fun SettingsSwitchLine(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
        IosSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PlaybackSettingsContent(
    resumeAfterInterrupt: Boolean,
    keepAlive: Boolean,
    simultaneousPlay: Boolean,
    autoplayOnOpen: Boolean,
    pauseOnHeadsetDisconnect: Boolean = true,
    dataReminder: Boolean = true,
    dataSaver: Boolean = false,
    fadeSec: Int = 0,
    onFadeChange: (Int) -> Unit = {},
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
                if (value && Build.VERSION.SDK_INT >= 33) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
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
private fun CoverCropDialog(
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
private fun ImageAdjustDialog(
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
private fun BeautySettingsContent(
    themeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {},
    floatingBottomBar: Boolean = false,
    onFloatingBottomBarChange: (Boolean) -> Unit = {},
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
            SettingsSwitchLine("悬浮底部栏", floatingBottomBar) { onFloatingBottomBarChange(it) }
            SettingsSwitchLine("播放界面背景流光", flowBackground) { onFlowBackgroundChange(it) }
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
private fun DebugSettingsContent() {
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
private fun AboutSettingsContent(onSpecialThanks: () -> Unit, onDebugUnlocked: () -> Unit = {}) {
    var iconTapCount by remember { mutableIntStateOf(0) }
    var lastIconTapAt by remember { mutableLongStateOf(0L) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.app_icon),
            contentDescription = "ZYMusic 图标",
            modifier = Modifier.size(92.dp).clip(RoundedCornerShape(24.dp)).clickable {
                val now = System.currentTimeMillis()
                iconTapCount = if (now - lastIconTapAt > 2000L) 1 else iconTapCount + 1
                lastIconTapAt = now
                if (iconTapCount >= 20) {
                    iconTapCount = 0
                    onDebugUnlocked()
                }
            }
        )
        Spacer(Modifier.height(16.dp))
        Text("ZYMusic", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Surface(color = ChipBg, shape = RoundedCornerShape(999.dp)) {
            Text(
                "版本 1.0.0", color = Muted, fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "一款简洁好看的音乐播放器，支持网易云与 QQ 音乐账号、本地音乐、逐字歌词和流光播放界面。",
            color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
    Spacer(Modifier.height(22.dp))
    val aboutContext = LocalContext.current
    listOf(
        Triple(Icons.Outlined.Code, "GitHub", "https://github.com/Xiao-youyu/ZYMusic"),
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

private data class ThanksPerson(
    val name: String,
    val github: String?,
    val roleLabel: String,
    val role: String,
    val avatarUrl: String,
    val x: Float,
    val y: Float
)

@Composable
private fun SpecialThanksContent() {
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
private fun StatusLyricsSettingsContent(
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
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().height(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF20242E))
            ) {
                val previewScale = maxWidth.value / screenWidthDp
                Box(
                    modifier = Modifier
                        .offset(x = (xDp * previewScale).dp, y = 9.dp)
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
private fun SourceSettingsContent(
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
    var showSodaWeb by remember { mutableStateOf(false) }
    var showKuwoWeb by remember { mutableStateOf(false) }
    var showBiliQr by remember { mutableStateOf(false) }
    var showAppleWeb by remember { mutableStateOf(false) }
    var showYoutubeWeb by remember { mutableStateOf(false) }
    var showSpotifyRisk by remember { mutableStateOf(false) }
    var showSpotifyGuide by remember { mutableStateOf(false) }
    val sourceContext = LocalContext.current
    var appleLoggedIn by remember { mutableStateOf(AppleMusic.loggedIn()) }
    var youtubeLoggedIn by remember { mutableStateOf(YouTubeMusic.loggedIn(sourceContext)) }
    var spotifyLoggedIn by remember { mutableStateOf(Spotify.loggedIn(sourceContext)) }
    var spotifyName by remember { mutableStateOf(Spotify.profileName(sourceContext)) }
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
    if (showKugouQr) {
        KugouQrLoginDialog(
            onDismiss = { showKugouQr = false },
            onSuccess = { cookie ->
                showKugouQr = false
                onKugouLoginSuccess(cookie)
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
    SectionTitle("账号登录")
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            SettingsEntryRow(Icons.Outlined.MusicNote, "网易云音乐", if (neteaseLoggedIn) "已登录" else "未登录") {
                if (!neteaseLoggedIn) showNeteaseQr = true else logoutTarget = "网易云音乐" to onNeteaseLogout
            }
            SettingsEntryRow(Icons.Outlined.LibraryMusic, "QQ音乐", if (qqLoggedIn) qqNickname.ifBlank { "已登录" } else "未登录") {
                if (!qqLoggedIn) showQqQr = true else logoutTarget = "QQ音乐" to onQqLogout
            }
            SettingsEntryRow(Icons.Outlined.LibraryMusic, "酷狗音乐", if (kugouLoggedIn) "已登录" else "未登录") {
                if (!kugouLoggedIn) showKugouQr = true else logoutTarget = "酷狗音乐" to onKugouLogout
            }
            SettingsEntryRow(Icons.Outlined.LibraryMusic, "酷我音乐", if (kuwoLoggedIn) "已登录" else "未登录") {
                if (!kuwoLoggedIn) showKuwoWeb = true else logoutTarget = "酷我音乐" to onKuwoLogout
            }
            SettingsEntryRow(Icons.Outlined.LibraryMusic, "汽水音乐", if (sodaLoggedIn) "已登录" else "未登录") {
                if (!sodaLoggedIn) showSodaWeb = true else logoutTarget = "汽水音乐" to onSodaLogout
            }
            SettingsEntryRow(Icons.Outlined.LibraryMusic, "哔哩哔哩", if (biliLoggedIn) biliNickname.ifBlank { "已登录" } else "未登录") {
                if (!biliLoggedIn) showBiliQr = true else logoutTarget = "哔哩哔哩" to onBiliLogout
            }
            SettingsEntryRow(Icons.Outlined.LibraryMusic, "Apple Music", if (appleLoggedIn) "已登录" else "未登录") {
                if (!appleLoggedIn) showAppleWeb = true else logoutTarget = "Apple Music" to {
                    AppleMusic.logout()
                    appleLoggedIn = false
                }
            }
            SettingsEntryRow(Icons.Outlined.LibraryMusic, "YouTube Music", if (youtubeLoggedIn) "已登录" else "未登录") {
                if (!youtubeLoggedIn) showYoutubeWeb = true else logoutTarget = "YouTube Music" to {
                    YouTubeMusic.logout(sourceContext)
                    youtubeLoggedIn = false
                }
            }
            SettingsEntryRow(
                Icons.Outlined.LibraryMusic, "Spotify",
                if (spotifyLoggedIn) spotifyName.ifBlank { "已登录" } else "未登录"
            ) {
                if (!spotifyLoggedIn) showSpotifyRisk = true else logoutTarget = "Spotify" to {
                    Spotify.logout(sourceContext)
                    spotifyLoggedIn = false
                    spotifyName = ""
                }
            }
        }
    }
    SectionTitle("结果返回")
    Text("决定搜索、推荐歌单等结果从哪些平台返回，可多选组合，不影响播放地址从哪里获取。", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            listOf(
                Triple("netease", "网易云", "搜索与推荐返回网易云的结果"),
                Triple("qq", "QQ音乐", "搜索与推荐返回 QQ 音乐的结果"),
                Triple("kugou", "酷狗", "搜索与推荐返回酷狗的结果"),
                Triple("kuwo", "酷我", "搜索与推荐返回酷我的结果"),
                Triple("soda", "汽水音乐", "搜索返回汽水音乐的结果（加密流播放已接）"),
                Triple("bilibili", "哔哩哔哩", "搜索返回哔哩哔哩视频，点开导入播放"),
                Triple("apple", "Apple Music", "搜索返回 Apple Music 的结果，网页播放器播放"),
                Triple("youtube", "YouTube Music", "搜索返回 YouTube Music 的结果，网页播放器播放"),
                Triple("spotify", "Spotify", "搜索返回 Spotify 的结果，网页播放器播放（需 Premium）"),
                Triple("both", "综合", "网易云+QQ+酷狗+酷我+汽水合并返回，重复歌曲合并为一条")
            ).forEach { (value, label, description) ->
                val selected = if (value == "both") {
                    musicSource == "both"
                } else {
                    value in resultSources(musicSource)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (value == "both") {
                            onMusicSourceChange("both")
                        } else {
                            val current = resultSources(musicSource).toMutableList()
                            if (value in current) {
                                if (current.size == 1) {
                                    onToast("至少保留一个结果返回平台")
                                } else {
                                    current.remove(value)
                                    onMusicSourceChange(encodeResultSources(current))
                                }
                            } else {
                                current.add(value)
                                onMusicSourceChange(encodeResultSources(current))
                            }
                        }
                    }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(label, color = Ink, fontSize = 16.sp)
                        Text(description, color = Muted, fontSize = 12.sp)
                    }
                    Icon(
                        if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (selected) "已选择" else null,
                        tint = if (selected) VinylOrange else Muted
                    )
                }
            }
        }
    }
    SectionTitle("当前音源")
    Text("决定播放地址从哪里获取，和上面的结果返回互不影响。", color = Muted, fontSize = 12.sp)
    Spacer(Modifier.height(8.dp))
    Surface(color = CardBg, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            listOf(
                Triple("official", "官方", "用你登录的网易云 / QQ 账号获取播放地址，拿不到时依次用内置、插件兜底"),
                Triple("plugin", "插件", "优先用你安装的洛雪插件获取播放地址，拿不到时依次用官方、内置兜底"),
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


@Composable
private fun BiliQrLoginDialog(
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var ticket by remember { mutableStateOf<Bilibili.QrTicket?>(null) }
    var status by remember { mutableStateOf("正在获取二维码…") }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        ticket = null
        status = "正在获取二维码…"
        val created = runCatching { withContext(Dispatchers.IO) { Bilibili.createQr() } }
            .getOrElse {
                status = "获取二维码失败：${it.message}"
                return@LaunchedEffect
            }
        ticket = created
        status = "请用哔哩哔哩 App 扫码登录"
        while (true) {
            delay(2000)
            when (val state = withContext(Dispatchers.IO) { Bilibili.checkQr(created) }) {
                is Bilibili.QrState.Waiting -> status = "请用哔哩哔哩 App 扫码登录"
                is Bilibili.QrState.Scanned -> status = "已扫码，请在哔哩哔哩 App 里确认登录"
                is Bilibili.QrState.Expired -> {
                    status = "二维码已过期，正在刷新…"
                    delay(1000)
                    round++
                    return@LaunchedEffect
                }
                is Bilibili.QrState.Success -> {
                    onSuccess(state.cookie)
                    return@LaunchedEffect
                }
                is Bilibili.QrState.Failed -> {
                    status = state.message
                    onToast(state.message)
                    return@LaunchedEffect
                }
            }
        }
    }
    ZyDialog(onDismissRequest = onDismiss) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("哔哩哔哩扫码登录", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                Spacer(Modifier.height(16.dp))
                Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                    val current = ticket
                    if (current != null) {
                        val image = remember(current.url) { makeQrBitmap(current.url) }
                        Image(bitmap = image.asImageBitmap(), contentDescription = "哔哩哔哩登录二维码", modifier = Modifier.fillMaxSize())
                    } else {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(status, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZyDialogButton("取消", primary = false, modifier = Modifier.weight(1f)) { onDismiss() }
                    ZyDialogButton("刷新二维码", primary = true, modifier = Modifier.weight(1f)) { round++ }
                }
            }
        }
    }
}

@Composable
private fun QqQrLoginDialog(
    onDismiss: () -> Unit,
    onSuccess: (QqSession) -> Unit,
    onToast: (String) -> Unit
) {
    var ticket by remember { mutableStateOf<QqQrTicket?>(null) }
    var status by remember { mutableStateOf("正在获取二维码…") }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        ticket = null
        status = "正在获取二维码…"
        val created = runCatching { withContext(Dispatchers.IO) { QqMusic.createQr() } }
            .getOrElse {
                status = "获取二维码失败：${it.message}"
                return@LaunchedEffect
            }
        ticket = created
        status = "请用 QQ 扫码登录 QQ 音乐"
        while (true) {
            delay(2000)
            val state = withContext(Dispatchers.IO) { QqMusic.checkQr(created) }
            when (state) {
                is QqQrState.Waiting -> status = "请用 QQ 扫码登录 QQ 音乐"
                is QqQrState.Scanned -> status = "已扫码，请在手机上确认登录"
                is QqQrState.Expired -> {
                    status = "二维码已过期，正在刷新…"
                    delay(1000)
                    round++
                    return@LaunchedEffect
                }
                is QqQrState.Success -> {
                    onSuccess(state.session)
                    return@LaunchedEffect
                }
                is QqQrState.Failed -> {
                    status = state.message
                    onToast(state.message)
                    return@LaunchedEffect
                }
            }
        }
    }
    ZyDialog(onDismissRequest = onDismiss) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("QQ 音乐扫码登录", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                Spacer(Modifier.height(16.dp))
                Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                    val current = ticket
                    if (current != null) {
                        Image(bitmap = current.image.asImageBitmap(), contentDescription = "QQ 登录二维码", modifier = Modifier.fillMaxSize())
                    } else {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(status, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZyDialogButton("取消", primary = false, modifier = Modifier.weight(1f)) { onDismiss() }
                    ZyDialogButton("刷新二维码", primary = true, modifier = Modifier.weight(1f)) { round++ }
                }
            }
        }
    }
}


@Composable
private fun KugouQrLoginDialog(
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var ticket by remember { mutableStateOf<Platforms.KugouQrTicket?>(null) }
    var status by remember { mutableStateOf("正在获取二维码…") }
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        ticket = null
        status = "正在获取二维码…"
        val created = runCatching { withContext(Dispatchers.IO) { Platforms.createKugouQr() } }
            .getOrElse {
                status = "获取二维码失败：${it.message}"
                return@LaunchedEffect
            }
        ticket = created
        status = "请用酷狗音乐扫码登录"
        while (true) {
            delay(2000)
            when (val state = withContext(Dispatchers.IO) { Platforms.checkKugouQr(created) }) {
                is Platforms.KugouQrState.Waiting -> status = "请用酷狗音乐扫码登录"
                is Platforms.KugouQrState.Scanned -> status = "已扫码，请在手机上确认登录"
                is Platforms.KugouQrState.Expired -> {
                    status = "二维码已过期，正在刷新…"
                    delay(1000)
                    round++
                    return@LaunchedEffect
                }
                is Platforms.KugouQrState.Success -> {
                    onSuccess(state.cookie)
                    return@LaunchedEffect
                }
                is Platforms.KugouQrState.Failed -> {
                    status = state.message
                    onToast(state.message)
                    return@LaunchedEffect
                }
            }
        }
    }
    ZyDialog(onDismissRequest = onDismiss) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("酷狗扫码登录", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                Spacer(Modifier.height(16.dp))
                Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                    val image = ticket?.image
                    if (image != null) {
                        Image(bitmap = image.asImageBitmap(), contentDescription = "酷狗登录二维码", modifier = Modifier.fillMaxSize())
                    } else {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(status, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZyDialogButton("取消", primary = false, modifier = Modifier.weight(1f)) { onDismiss() }
                    ZyDialogButton("刷新二维码", primary = true, modifier = Modifier.weight(1f)) { round++ }
                }
            }
        }
    }
}



@Composable
private fun SpotifyGuideDialog(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var clientId by remember { mutableStateOf(Spotify.clientId(context)) }
    var status by remember { mutableStateOf("") }
    var showOAuth by remember { mutableStateOf(false) }
    var oauthUrl by remember { mutableStateOf("") }
    val exampleBitmap = remember {
        runCatching {
            val encoded = context.assets.open("spotify_tutorial.jpg.b64")
                .bufferedReader().use { it.readText() }.trim()
            val bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
    if (showOAuth) {
        SpotifyOAuthDialog(
            startUrl = oauthUrl,
            onDismiss = { showOAuth = false },
            onRedirect = { url ->
                showOAuth = false
                status = "正在完成登录…"
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) { Spotify.finishLogin(context, url) }
                    }.onSuccess { onSuccess() }
                        .onFailure { status = it.message ?: "Spotify 登录失败，请重试" }
                }
            }
        )
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(color = Paper, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Spotify 登录教程", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                        Text("用你自己的开发者应用登录", color = Muted, fontSize = 12.sp)
                    }
                    ZyDialogButton("取消", primary = false) { onDismiss() }
                }
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    listOf(
                        "1. 点下方按钮打开 Spotify 开发者控制台，登录你的 Spotify 账号，点 Create app 创建应用。",
                        "2. 应用名称和应用描述都填 ZYMusic（如下图），网站可以不填。",
                        "3. 重定向 URI 填 http://127.0.0.1:8989/login，点添加后保存。",
                        "4. 打开应用详情，复制 Client ID（32 位），粘贴到下面输入框。",
                        "5. 点保存并登录，在授权页登录并同意即可。播放需要 Premium 账号。"
                    ).forEach { step ->
                        Text(step, color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
                        Spacer(Modifier.height(10.dp))
                    }
                    if (exampleBitmap != null) {
                        Image(
                            bitmap = exampleBitmap.asImageBitmap(),
                            contentDescription = "Spotify 应用创建示例图",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("示例图：应用名称、描述填 ZYMusic，重定向 URI 填 http://127.0.0.1:8989/login",
                            color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                        Spacer(Modifier.height(16.dp))
                    }
                    ZyDialogButton("打开 Spotify 开发者控制台", primary = false, modifier = Modifier.fillMaxWidth()) {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://developer.spotify.com/dashboard"))
                            )
                        }.onFailure { onToast("打开浏览器失败") }
                    }
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = clientId,
                        onValueChange = { clientId = it.trim() },
                        label = { Text("Client ID") },
                        placeholder = { Text("32 位字母数字") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("只填 Client ID，不要填 Client Secret、令牌或密码。", color = Muted, fontSize = 12.sp)
                    if (status.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(status, color = Color(0xFFE5484D), fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    Spacer(Modifier.height(20.dp))
                }
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    ZyDialogButton(
                        "保存并登录", primary = true, modifier = Modifier.fillMaxWidth(),
                        enabled = Spotify.validClientId(clientId)
                    ) {
                        runCatching {
                            Spotify.configure(context, clientId)
                            oauthUrl = Spotify.authorizeUrl(context)
                            status = ""
                            showOAuth = true
                        }.onFailure { status = it.message ?: "Client ID 不正确" }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyOAuthDialog(
    startUrl: String,
    onDismiss: () -> Unit,
    onRedirect: (String) -> Unit
) {
    var captured by remember { mutableStateOf(false) }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(color = Color.White, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Spotify 授权登录", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                        Text("登录并同意后自动返回", color = Muted, fontSize = 12.sp)
                    }
                    ZyDialogButton("取消", primary = false) { onDismiss() }
                }
                Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.White)) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.webkit.WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.userAgentString =
                                    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
                                val cookieManager = android.webkit.CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)
                                webViewClient = object : android.webkit.WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: android.webkit.WebView?,
                                        request: android.webkit.WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        if (Spotify.isRedirect(url)) {
                                            if (!captured) {
                                                captured = true
                                                onRedirect(url)
                                            }
                                            return true
                                        }
                                        return false
                                    }
                                }
                                loadUrl(startUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun WebPlatformLoginDialog(
    title: String,
    startUrl: String,
    cookieUrl: String,
    cookieNames: List<String>,
    userAgent: String,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    var status by remember { mutableStateOf("请在页面里完成登录，成功后自动返回") }
    var captured by remember { mutableStateOf(false) }
    fun detected(): Boolean {
        val cookie = android.webkit.CookieManager.getInstance().getCookie(cookieUrl) ?: return false
        return cookie.split(';').any { part ->
            val name = part.substringBefore('=').trim()
            val value = part.substringAfter('=', "").trim()
            name in cookieNames && value.isNotBlank()
        }
    }
    fun checkLogin(): Boolean {
        if (captured) return true
        if (detected()) {
            captured = true
            status = "登录成功，正在返回…"
            android.webkit.CookieManager.getInstance().flush()
            onSuccess()
            return true
        }
        return false
    }
    LaunchedEffect(Unit) {
        while (!captured) {
            delay(1200)
            if (checkLogin()) break
        }
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(color = Color.White, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                        Text(status, color = Muted, fontSize = 12.sp)
                    }
                    ZyDialogButton("取消", primary = false) { onDismiss() }
                }
                Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.White)) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.webkit.WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.javaScriptCanOpenWindowsAutomatically = true
                                settings.setSupportMultipleWindows(true)
                                settings.userAgentString = userAgent
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.setSupportZoom(true)
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                val cookieManager = android.webkit.CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)
                                webViewClient = object : android.webkit.WebViewClient() {
                                    override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        checkLogin()
                                    }
                                }
                                webChromeClient = object : android.webkit.WebChromeClient() {
                                    override fun onCreateWindow(
                                        view: android.webkit.WebView?,
                                        isDialog: Boolean,
                                        isUserGesture: Boolean,
                                        resultMsg: android.os.Message?
                                    ): Boolean {
                                        val transport = resultMsg?.obj as? android.webkit.WebView.WebViewTransport
                                            ?: return false
                                        val child = android.webkit.WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            settings.userAgentString = userAgent
                                            cookieManager.setAcceptThirdPartyCookies(this, true)
                                            webViewClient = object : android.webkit.WebViewClient() {
                                                override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                                                    super.onPageFinished(view, url)
                                                    checkLogin()
                                                }
                                            }
                                        }
                                        transport.webView = child
                                        resultMsg.sendToTarget()
                                        return true
                                    }
                                }
                                loadUrl(startUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    ZyDialogButton("我已登录完成", primary = true, modifier = Modifier.fillMaxWidth()) {
                        if (!checkLogin()) status = "还没检测到登录状态，请确认已在页面里登录成功"
                    }
                }
            }
        }
    }
}

@Composable
private fun SodaWebLoginDialog(
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("正在生成汽水音乐登录二维码…") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showManualCookie by remember { mutableStateOf(false) }
    var manualCookie by remember { mutableStateOf("") }
    val sodaScope = rememberCoroutineScope()
    var round by remember { mutableIntStateOf(0) }
    LaunchedEffect(round) {
        qrBitmap = null
        status = "正在生成汽水音乐登录二维码…"
        val ticket = runCatching {
            withContext(Dispatchers.IO) { SodaPassport.createQr(context) { stage -> status = stage } }
        }.getOrElse {
            status = it.message ?: "汽水二维码生成失败，请重试"
            null
        } ?: return@LaunchedEffect
        qrBitmap = runCatching { makeQrBitmap(ticket.scanUrl) }.getOrNull()
        status = "请用汽水音乐 App 扫码登录"
        val deadline = System.currentTimeMillis() + 4 * 60_000L
        while (System.currentTimeMillis() < deadline) {
            delay(2600)
            val state = withContext(Dispatchers.IO) {
                SodaPassport.checkQr(context.applicationContext, ticket)
            }
            when (state) {
                is SodaPassport.QrState.Success -> {
                    onSuccess(state.cookie)
                    return@LaunchedEffect
                }
                SodaPassport.QrState.Scanned -> status = "已扫码，请在汽水音乐 App 里确认登录"
                is SodaPassport.QrState.Retrying -> status = state.message
                SodaPassport.QrState.Waiting -> Unit
                SodaPassport.QrState.Expired -> {
                    status = "二维码已过期，请刷新"
                    return@LaunchedEffect
                }
                is SodaPassport.QrState.Failed -> {
                    status = state.message
                    return@LaunchedEffect
                }
            }
        }
        status = "二维码已过期，请刷新"
    }
    ZyDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("汽水音乐登录", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink, modifier = Modifier.weight(1f))
                    ZyDialogButton("取消", primary = false) { onDismiss() }
                }
                Spacer(Modifier.height(16.dp))
                Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                    val image = qrBitmap
                    if (image != null) {
                        Image(bitmap = image.asImageBitmap(), contentDescription = "汽水登录二维码", modifier = Modifier.fillMaxSize())
                    } else {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(status, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                ZyDialogButton("刷新二维码", primary = true, modifier = Modifier.fillMaxWidth()) { round++ }
                Spacer(Modifier.height(10.dp))
                Text(
                    "手动输入 Cookie / sessionid",
                    color = VinylOrange,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { showManualCookie = true }.padding(6.dp)
                )
            }
        }
    }
    if (showManualCookie) {
        ZyDialog(onDismissRequest = { showManualCookie = false }) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text("粘贴 Cookie 或 sessionid", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = manualCookie,
                        onValueChange = { manualCookie = it },
                        placeholder = { Text("sessionid=...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ZyDialogButton("取消", primary = false, modifier = Modifier.weight(1f)) {
                            showManualCookie = false
                        }
                        ZyDialogButton("完成", primary = true, modifier = Modifier.weight(1f)) {
                            val cookie = SodaPassport.normalizeManualCookie(manualCookie)
                            if (cookie == null) {
                                status = "请先粘贴 Cookie 或 sessionid"
                            } else {
                                status = "正在验证 Cookie…"
                                sodaScope.launch {
                                    val ok = withContext(Dispatchers.IO) { SodaPassport.verifyCookie(cookie) }
                                    if (ok) {
                                        showManualCookie = false
                                        onSuccess(cookie)
                                    } else {
                                        status = "Cookie 验证失败，请确认 sessionid 有效"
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KuwoWebLoginDialog(
    onDismiss: () -> Unit,
    onSuccess: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var status by remember { mutableStateOf("请在页面里完成登录，成功后自动返回") }
    var captured by remember { mutableStateOf(false) }
    fun collectCookies(extraUrl: String = ""): Map<String, String> {
        val cookieManager = android.webkit.CookieManager.getInstance()
        val merged = linkedMapOf<String, String>()
        listOf("https://www.kuwo.cn", "https://m.kuwo.cn", "https://kuwo.cn", extraUrl).forEach { u ->
            if (u.isBlank()) return@forEach
            cookieManager.getCookie(u)?.split(";")?.forEach { part ->
                val kv = part.trim().split("=", limit = 2)
                if (kv.size == 2 && kv[0].isNotBlank()) merged[kv[0]] = kv[1]
            }
        }
        return merged
    }
    fun checkLogin(extraUrl: String = ""): Boolean {
        if (captured) return true
        val merged = collectCookies(extraUrl)
        val loginKeys = listOf("uid", "userid", "userId", "loginUid", "kw_uid", "sid", "sessionid")
        val hasLogin = loginKeys.any { key -> merged[key]?.let { it.isNotBlank() && it != "0" } == true }
        if (hasLogin && merged.isNotEmpty()) {
            captured = true
            status = "登录成功，正在返回…"
            onSuccess(merged.entries.joinToString("; ") { it.key + "=" + it.value })
            return true
        }
        return false
    }
    LaunchedEffect(Unit) {
        while (!captured) {
            delay(1500)
            if (checkLogin()) break
        }
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(color = Color.White, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("酷我音乐登录", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
                        Text(status, color = Muted, fontSize = 12.sp)
                    }
                    ZyDialogButton("取消", primary = false) { onDismiss() }
                }
                Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.White)) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.webkit.WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.userAgentString =
                                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.setSupportZoom(true)
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                val cookieManager = android.webkit.CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)
                                webViewClient = object : android.webkit.WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: android.webkit.WebView?,
                                        request: android.webkit.WebResourceRequest?
                                    ): Boolean {
                                        val u = request?.url?.toString().orEmpty()
                                        if (u.contains(".apk", true) || u.contains("download", true) && u.contains("kuwo", true)) return true
                                        return false
                                    }
                                    override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                                        super.onPageFinished(view, url)
                                        view?.evaluateJavascript(
                                            "(function(){var els=document.querySelectorAll('a,button,span,div');for(var i=0;i<els.length;i++){var t=(els[i].innerText||'').trim();if(t==='登录'||t==='立即登录'){els[i].click();return 'clicked';}}return 'notfound';})()",
                                            null
                                        )
                                        checkLogin(url.orEmpty())
                                    }
                                }
                                loadUrl("https://www.kuwo.cn/")
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    ZyDialogButton("我已登录完成", primary = true, modifier = Modifier.fillMaxWidth()) {
                        if (!checkLogin()) onToast("还没有拿到登录状态，请先在页面里完成登录")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsEntryRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 18.dp, vertical = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Text(value, color = Muted, fontSize = 13.sp)
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
    }
}

@Composable
private fun SettingsActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Delete, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Muted)
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    bytes >= 1024 -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalMusicScreen(engine: PlayerEngine, forceScan: Boolean = false, onBack: () -> Unit, onOpenGroup: (String, String, List<LocalSong>) -> Unit = { _, _, _ -> }, onToast: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localPrefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    val songs = remember {
        mutableStateListOf<LocalSong>().apply {
            runCatching {
                val raw = localPrefs.getString("local_songs_cache", "").orEmpty()
                if (raw.isNotBlank()) {
                    val arr = org.json.JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        if (o.optLong("id").toString() in loadPrefStringSet(localPrefs, "local_removed_ids")) continue
                        add(LocalSong(o.optLong("id"), o.optString("title"), o.optString("artist"),
                            o.optString("album"), o.optLong("duration"), Uri.parse(o.optString("uri")),
                            o.optString("folder"), o.optLong("dateAdded"),
                            o.optString("coverUrl"), o.optString("lyricsText"), o.optLong("matchedNeteaseId")))
                    }
                }
            }
        }
    }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var localTab by remember { mutableStateOf("songs") }
    var localSort by remember { mutableStateOf("default") }
    var localSortMenuOpen by remember { mutableStateOf(false) }
    var multiSelect by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var showLocalOps by remember { mutableStateOf(false) }
    var showMoveSheet by remember { mutableStateOf(false) }
    var confirmDeleteFiles by remember { mutableStateOf(false) }
    LaunchedEffect(multiSelect) { UiState.multiSelectActive = multiSelect }
    DisposableEffect(Unit) { onDispose { UiState.multiSelectActive = false } }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                else Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    fun reload() {
        loading = true
        scope.launch {
            val removedIds = loadPrefStringSet(localPrefs, "local_removed_ids")
            val previousById = songs.associateBy { it.id }
            val result = withContext(Dispatchers.IO) { loadLocalSongs(context) }
                .filter { it.id.toString() !in removedIds }
                .map { fresh ->
                    val old = previousById[fresh.id]
                    if (old == null) fresh else fresh.copy(
                        album = old.album.ifBlank { fresh.album },
                        coverUrl = old.coverUrl,
                        lyricsText = old.lyricsText,
                        matchedNeteaseId = old.matchedNeteaseId
                    )
                }
            songs.clear()
            songs.addAll(result)
            runCatching {
                val arr = org.json.JSONArray()
                result.forEach { song ->
                    arr.put(org.json.JSONObject().put("id", song.id).put("title", song.title)
                        .put("artist", song.artist).put("album", song.album)
                        .put("duration", song.durationMs).put("uri", song.uri.toString())
                        .put("folder", song.folder).put("dateAdded", song.dateAdded)
                        .put("coverUrl", song.coverUrl).put("lyricsText", song.lyricsText)
                        .put("matchedNeteaseId", song.matchedNeteaseId))
                }
                localPrefs.edit().putString("local_songs_cache", arr.toString())
                    .putBoolean("local_songs_scanned", true).apply()
            }
            loading = false
            onToast("扫描完成，共 ${result.size} 首本地歌曲")
        }
    }
    fun persistSongs() {
        runCatching {
            val arr = org.json.JSONArray()
            songs.forEach { song ->
                arr.put(org.json.JSONObject().put("id", song.id).put("title", song.title)
                    .put("artist", song.artist).put("album", song.album)
                    .put("duration", song.durationMs).put("uri", song.uri.toString())
                    .put("folder", song.folder).put("dateAdded", song.dateAdded)
                    .put("coverUrl", song.coverUrl).put("lyricsText", song.lyricsText)
                    .put("matchedNeteaseId", song.matchedNeteaseId))
            }
            localPrefs.edit().putString("local_songs_cache", arr.toString()).apply()
        }
    }
    fun exitMulti() {
        multiSelect = false
        selectedIds.clear()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) reload() else onToast("没有音频读取权限，无法扫描本地音乐")
    }
    fun scan() {
        if (hasPermission) reload()
        else permissionLauncher.launch(
            if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
            else Manifest.permission.READ_EXTERNAL_STORAGE
        )
    }
    LaunchedEffect(Unit) { if (forceScan) scan() else if (hasPermission && !localPrefs.getBoolean("local_songs_scanned", false)) reload() }
    val filteredBase = if (query.isBlank()) songs.toList() else songs.filter {
        it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true) || it.folder.contains(query, true)
    }
    val filtered = when (localSort) {
        "name" -> filteredBase.sortedBy { it.title.lowercase() }
        "recent" -> filteredBase.sortedByDescending { it.dateAdded }
        else -> filteredBase
    }
    val localGroups: List<Pair<String, List<LocalSong>>> = when (localTab) {
        "albums" -> filtered.groupBy { it.album.ifBlank { "未知专辑" } }.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value }
        "artists" -> filtered.groupBy { it.artist.ifBlank { "未知歌手" } }.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value }
        "folders" -> filtered.groupBy { it.folder.ifBlank { "根目录" } }.entries.sortedBy { it.key.lowercase() }.map { it.key to it.value }
        else -> emptyList()
    }

    var completingCover by remember { mutableStateOf(false) }
    var coverDone by remember { mutableIntStateOf(0) }
    var coverTotal by remember { mutableIntStateOf(0) }
    var coverCurrent by remember { mutableStateOf("") }
    fun smartCompleteCover(targets: List<LocalSong>) {
        if (targets.isEmpty() || completingCover) return
        completingCover = true
        coverDone = 0
        coverTotal = targets.size
        coverCurrent = targets.first().title
        scope.launch {
            var success = 0
            val updated = mutableListOf<LocalSong>()
            for (song in targets) {
                coverCurrent = song.title
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        fun norm(v: String) = v.lowercase()
                            .replace(Regex("[\\s\\-_/·・,，.。!！?？'\"“”‘’()（）\\[\\]【】]"), "")
                        val cleanTitle = song.title.substringBefore("(").substringBefore("（").trim()
                        val cleanArtist = song.artist.substringBefore("/").substringBefore("、").trim()
                            .takeIf { it.isNotBlank() && it != "<unknown>" && it != "未知歌手" }.orEmpty()
                        val keyword = listOf(cleanTitle, cleanArtist).filter { it.isNotBlank() }.joinToString(" ")
                        val candidates = Netease.searchSongs(keyword, null) +
                            Platforms.kuwoSearch(keyword) + Platforms.kugouSearch(keyword)
                        val match = candidates.firstOrNull { c ->
                            norm(c.name.substringBefore("(").substringBefore("（")) == norm(cleanTitle) &&
                                (cleanArtist.isBlank() || norm(c.artists).contains(norm(cleanArtist)) ||
                                    norm(cleanArtist).contains(norm(c.artists.substringBefore("/"))))
                        } ?: candidates.firstOrNull { c ->
                            norm(c.name.substringBefore("(").substringBefore("（")) == norm(cleanTitle)
                        }
                        if (match == null) song else {
                            val lyricsText = when {
                                match.source == "netease" && match.id > 0 ->
                                    Netease.fetchLyrics(match.id, null).joinToString("\n") { line ->
                                        val ms = line.timeMs
                                        "[%02d:%02d.%02d]%s".format(ms / 60000, (ms / 1000) % 60, (ms % 1000) / 10, line.text)
                                    }
                                else -> BuiltinSource.fetchLyrics(match.name, match.artists).joinToString("\n") { line ->
                                    val ms = line.timeMs
                                    "[%02d:%02d.%02d]%s".format(ms / 60000, (ms / 1000) % 60, (ms % 1000) / 10, line.text)
                                }
                            }
                            song.copy(
                                album = match.album.ifBlank { song.album },
                                coverUrl = match.coverUrl.ifBlank { song.coverUrl },
                                lyricsText = lyricsText.ifBlank { song.lyricsText },
                                matchedNeteaseId = if (match.source == "netease") match.id else song.matchedNeteaseId
                            )
                        }
                    }.getOrDefault(song)
                }
                updated.add(result)
                coverDone++
            }
            updated.forEach { newSong ->
                val idx = songs.indexOfFirst { it.id == newSong.id }
                if (idx >= 0) {
                    if (newSong.coverUrl.isNotBlank() && newSong.coverUrl != songs[idx].coverUrl) success++
                    else if (newSong.coverUrl.isNotBlank() && songs[idx].coverUrl.isBlank()) success++
                    songs[idx] = newSong
                }
            }
            persistSongs()
            completingCover = false
            showLocalOps = false
            exitMulti()
            onToast(
                if (success > 0) "智能补全完成，成功 $success 首，未匹配 ${targets.size - success} 首"
                else "没有匹配到可补全的封面，换个歌名歌手再试试"
            )
        }
    }
    if (completingCover) {
        ZyDialog(onDismissRequest = {}) {
            ZyDialogSurface(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text("智能补全封面", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "正在匹配：$coverCurrent",
                        color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(16.dp))
                    LinearProgressIndicator(
                        progress = { if (coverTotal == 0) 0f else coverDone.toFloat() / coverTotal },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = VinylOrange,
                        trackColor = ChipBg
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("$coverDone / $coverTotal", color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
    val selectedSongs = songs.filter { it.id in selectedIds }
    if (showLocalOps && selectedSongs.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { showLocalOps = false; if (!multiSelect) selectedIds.clear() },
            containerColor = CardBg,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedSongs.size == 1 && selectedSongs.first().coverUrl.isNotBlank()) {
                        CoverImage(selectedSongs.first().coverUrl, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)))
                    } else {
                        Box(Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(ChipBg), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = VinylOrange)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (selectedSongs.size == 1) selectedSongs.first().title else "已选 ${selectedSongs.size} 首",
                            color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (selectedSongs.size == 1) {
                                listOf(selectedSongs.first().artist, selectedSongs.first().album)
                                    .filter { it.isNotBlank() }.joinToString(" · ")
                            } else {
                                "${selectedSongs.first().title} · ${selectedSongs.first().artist} 等 ${selectedSongs.size} 首"
                            },
                            color = Muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { showLocalOps = false; if (!multiSelect) selectedIds.clear() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        engine.enqueueEnd(selectedSongs.map { QueueItem(it.title, it.artist, localUri = it.uri, coverUrl = it.coverUrl, album = it.album, source = "local", lyricsText = it.lyricsText) })
                        onToast("已加入播放队列 ${selectedSongs.size} 首")
                        showLocalOps = false
                        if (!multiSelect) selectedIds.clear()
                    }.padding(vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.QueueMusic, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(18.dp))
                    Text("加入播放队列", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        showLocalOps = false
                        showMoveSheet = true
                    }.padding(vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.PlaylistAdd, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(18.dp))
                    Text("移入歌单", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Muted)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        smartCompleteCover(selectedSongs)
                    }.padding(vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = Ink, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(18.dp))
                    Text(if (completingCover) "正在智能补全…" else "智能补全封面", color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        val removing = selectedSongs
                        val removedIds = loadPrefStringSet(localPrefs, "local_removed_ids")
                        removing.forEach { removedIds.add(it.id.toString()) }
                        savePrefStringSet(localPrefs, "local_removed_ids", removedIds)
                        songs.removeAll(removing)
                        persistSongs()
                        showLocalOps = false
                        exitMulti()
                        onToast("已移除 ${removing.size} 首，文件还在手机里")
                    }.padding(vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = null, tint = Color(0xFFE5484D), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(18.dp))
                    Text("移除所选音乐", color = Color(0xFFE5484D), fontSize = 16.sp, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        showLocalOps = false
                        confirmDeleteFiles = true
                    }.padding(vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color(0xFFE5484D), modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(18.dp))
                    Text("删除音乐文件", color = Color(0xFFE5484D), fontSize = 16.sp, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
    if (confirmDeleteFiles && selectedSongs.isNotEmpty()) {
        ZyAlertDialog(
            icon = Icons.Outlined.Delete,
            title = "删除音乐文件",
            confirmText = "删除",
            dismissText = "取消",
            danger = true,
            onDismissRequest = { confirmDeleteFiles = false; if (!multiSelect) selectedIds.clear() },
            onConfirm = {
                val deleting = selectedSongs
                confirmDeleteFiles = false
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) {
                        deleting.filter {
                            runCatching { context.contentResolver.delete(it.uri, null, null) > 0 }
                                .getOrDefault(false)
                        }
                    }
                    if (deleted.isNotEmpty()) {
                        songs.removeAll(deleted)
                        persistSongs()
                    }
                    exitMulti()
                    onToast(
                        when {
                            deleted.size == deleting.size -> "已删除 ${deleted.size} 个音乐文件"
                            deleted.isEmpty() -> "删除失败，系统没有给删除权限"
                            else -> "已删除 ${deleted.size} 个，${deleting.size - deleted.size} 个没删掉"
                        }
                    )
                }
            }
        ) {
            Text("会把所选 ${selectedSongs.size} 首的音乐文件从手机里删掉，不能恢复", color = Muted, fontSize = 14.sp)
        }
    }
    if (showMoveSheet && selectedSongs.isNotEmpty()) {
        var newName by remember { mutableStateOf("") }
        var showCreateDialog by remember { mutableStateOf(false) }
        var names by remember { mutableStateOf(loadCustomPlaylistNames(localPrefs)) }
        ModalBottomSheet(
            onDismissRequest = { showMoveSheet = false; if (!multiSelect) selectedIds.clear() },
            containerColor = CardBg,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            tonalElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("移入歌单", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("创建歌单", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { showCreateDialog = true }.padding(vertical = 6.dp))
                }
                Spacer(Modifier.height(6.dp))
                Text("已选 ${selectedSongs.size} 首", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                if (names.isEmpty()) {
                    Text("还没有本地歌单，点右上角创建歌单", color = Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))
                }
                names.forEach { name ->
                    val playlistTracks = loadCustomPlaylistTracks(localPrefs, name)
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            val added = addTracksToCustomPlaylist(
                                localPrefs, name,
                                selectedSongs.map {
                                    SavedTrack(it.title, it.artist, localUri = it.uri.toString(), coverUrl = it.coverUrl, album = it.album, source = "local")
                                }
                            )
                            onToast(if (added > 0) "已移入 $added 首到「$name」" else "这些歌已经在「$name」里了")
                            showMoveSheet = false
                            exitMulti()
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverImage(
                            customPlaylistCoverPath(localPrefs, name).ifBlank { playlistTracks.firstOrNull()?.coverUrl.orEmpty() },
                            Modifier.size(58.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text("本地歌单 · ${playlistTracks.size} 首", color = Muted, fontSize = 13.sp)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
            if (showCreateDialog) {
                ZyAlertDialog(
                    icon = Icons.Outlined.LibraryMusic,
                    title = "创建歌单", hero = true,
                    confirmText = "创建",
                    dismissText = "取消",
                    onDismissRequest = { showCreateDialog = false },
                    onConfirm = {
                    val trimmed = newName.trim()
                    if (trimmed.isBlank()) {
                        onToast("先输入歌单名称")
                    } else {
                        val added = addTracksToCustomPlaylist(
                            localPrefs, trimmed,
                            selectedSongs.map {
                                SavedTrack(it.title, it.artist, localUri = it.uri.toString(), coverUrl = it.coverUrl, album = it.album, source = "local")
                            }
                        )
                        names = loadCustomPlaylistNames(localPrefs)
                        showCreateDialog = false
                        onToast("已移入 $added 首到「$trimmed」")
                        showMoveSheet = false
                        exitMulti()
                    }
                    }
                ) {
                    OutlinedTextField(
                        value = newName, onValueChange = { newName = it },
                        placeholder = { Text("歌单名称", style = searchFieldTextStyle(16.sp)) }, singleLine = true,
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                    )
                }
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("本地音乐", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                IconButton(onClick = { scan() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "扫描本地音乐", tint = Ink)
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("随机歌曲", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(remember(songs.size) { songs.randomOrNull()?.title } ?: "还没有本地歌曲", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 24.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(if (songs.isNotEmpty()) "${songs.size} 首 · 本地音乐" else "点右上角刷新扫描", color = Muted, fontSize = 12.sp)
                        }
                        Box(modifier = Modifier.width(142.dp).height(124.dp)) {
                            Box(
                                modifier = Modifier.size(106.dp).offset(x = 40.dp, y = 6.dp).clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(Color(0xFFF7F9FA), Color(0xFFC7D0DA), Color(0xFFEDF1F4), Color(0xFFAEBCC9), Color(0xFFE4EAF0))))
                            ) {
                                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                    val center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
                                    listOf(0.92f, 0.78f, 0.64f, 0.50f).forEach { fraction ->
                                        drawCircle(color = Color.White.copy(alpha = 0.35f), radius = size.minDimension / 2 * fraction, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f))
                                    }
                                    drawCircle(Color(0xFFD8DEE5), radius = size.minDimension * 0.13f, center = center)
                                    drawCircle(Color.White, radius = size.minDimension * 0.045f, center = center)
                                }
                            }
                            Box(Modifier.size(94.dp).offset(x = 13.dp, y = 0.dp).clip(RoundedCornerShape(10.dp)).background(ChipBg), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(36.dp))
                            }
                            Box(Modifier.size(98.dp).offset(x = 0.dp, y = 13.dp).shadow(8.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(ChipBg), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(40.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f))
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                        Row(
                            modifier = Modifier.weight(1f).clickable {
                                if (songs.isEmpty()) onToast("还没有本地歌曲，点右上角刷新扫描")
                                else engine.playQueue(songs.map { QueueItem(it.title, it.artist, localUri = it.uri, coverUrl = it.coverUrl, album = it.album, source = "local", lyricsText = it.lyricsText) }, 0)
                            }.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("播放全部", color = Ink, fontSize = 14.sp)
                        }
                        Box(Modifier.width(1.dp).height(28.dp).background(OutlineSoft.copy(alpha = 0.6f)).align(Alignment.CenterVertically))
                        Row(
                            modifier = Modifier.weight(1f).clickable { scan() }.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = Ink, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("扫描本地音乐", color = Ink, fontSize = 14.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (searchOpen) {
                    Surface(color = CardBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            androidx.compose.foundation.text.BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = searchFieldTextStyle(15.sp).copy(color = Ink),
                                modifier = Modifier.weight(1f).padding(vertical = 13.dp),
                                decorationBox = { inner ->
                                    if (query.isEmpty()) Text("搜索本地音乐", color = Muted, style = searchFieldTextStyle(15.sp))
                                    inner()
                                }
                            )
                            IconButton(onClick = { searchOpen = false; query = "" }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "关闭搜索", tint = Muted)
                            }
                        }
                    }
                } else {
                    Surface(color = CardBg, shape = RoundedCornerShape(999.dp), modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.padding(5.dp)) {
                            listOf("songs" to "歌曲", "albums" to "专辑", "artists" to "歌手", "folders" to "文件夹").forEach { (value, label) ->
                                val selected = localTab == value
                                Surface(
                                    color = if (selected) VinylOrange else Color.Transparent,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).clickable {
                                        localTab = value
                                        if (value != "songs" && multiSelect) exitMulti()
                                    }
                                ) {
                                    Text(
                                        label,
                                        color = if (selected) OnPrimary else Muted,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = CardBg, shape = CircleShape,
                        modifier = Modifier.size(46.dp).clickable { searchOpen = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Search, contentDescription = "搜索本地音乐", tint = Muted, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Surface(color = CardBg, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            when (localTab) { "albums" -> "全部专辑"; "artists" -> "全部歌手"; "folders" -> "全部文件夹"; else -> "全部歌曲" },
                            color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (localTab == "songs") "${filtered.size} 首" else "${localGroups.size} 个 · ${filtered.size} 首",
                            color = Muted, fontSize = 13.sp
                        )
                        Spacer(Modifier.weight(1f))
                        Box {
                            IconButton(onClick = { localSortMenuOpen = true }) {
                                Icon(Icons.Outlined.Sort, contentDescription = "排序", tint = Muted)
                            }
                            ZyDropdownMenu(expanded = localSortMenuOpen, onDismissRequest = { localSortMenuOpen = false }) {
                                listOf(Triple("default", "默认顺序", Icons.Outlined.Sort), Triple("name", "按名称排序", Icons.Outlined.SwapVert), Triple("recent", "最近添加", Icons.Filled.Refresh)).forEach { (value, label, icon) ->
                                    ZyDropdownMenuItem(
                                        text = { Text(label, color = if (IsDarkTheme) Ink else Color.Black, fontSize = 13.sp) },
                                        leadingIcon = { Icon(icon, contentDescription = null, tint = if (IsDarkTheme) Ink else Color.Black, modifier = Modifier.size(16.dp)) },
                                        trailingIcon = {
                                            if (localSort == value) Icon(Icons.Filled.Check, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(16.dp))
                                        },
                                        onClick = { localSort = value; localSortMenuOpen = false }
                                    )
                                }
                            }
                        }
                        if (localTab == "songs") {
                            IconButton(onClick = {
                                if (multiSelect) exitMulti() else multiSelect = true
                            }) {
                                Icon(
                                    if (multiSelect) Icons.Filled.Close else Icons.Filled.Checklist,
                                    contentDescription = if (multiSelect) "退出多选" else "多选歌曲",
                                    tint = Muted
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = OutlineSoft.copy(alpha = 0.55f), modifier = Modifier.padding(top = 10.dp))
                    when {
                        !hasPermission -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp)) {
                            Text("点右上角刷新扫描本地音乐", color = Muted)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { scan() }, colors = ButtonDefaults.buttonColors(containerColor = VinylOrange, contentColor = OnPrimary), shape = RoundedCornerShape(24.dp)) { Text("授权并扫描") }
                        }
                        loading -> Box(Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = VinylOrange) }
                        filtered.isEmpty() -> Text("没有找到本地歌曲，点右上角刷新重新扫描", color = Muted, modifier = Modifier.padding(vertical = 24.dp))
                    }
                }
            }
        }
        if (localTab != "songs") {
            itemsIndexed(localGroups, key = { _, group -> localTab + "|" + group.first }) { _, group ->
                Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onOpenGroup(group.first, when (localTab) { "albums" -> "本地专辑"; "artists" -> "本地歌手"; else -> "本地文件夹" }, group.second)
                        }.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val groupCover = group.second.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty()
                        if (groupCover.isNotBlank()) {
                            CoverImage(groupCover, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)))
                        } else {
                            Box(Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(ChipBg), contentAlignment = Alignment.Center) {
                                Icon(
                                    when (localTab) { "albums" -> Icons.Filled.Album; "artists" -> Icons.Filled.Person; else -> Icons.Filled.Folder },
                                    contentDescription = null, tint = VinylOrange
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.first, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(VinylOrange))
                                Spacer(Modifier.width(6.dp))
                                Text("本地 · ${group.second.size} 首", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = {
                            engine.playQueue(group.second.map { QueueItem(it.title, it.artist, localUri = it.uri, coverUrl = it.coverUrl, album = it.album, source = "local", lyricsText = it.lyricsText) }, 0)
                        }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "播放", tint = Muted)
                        }
                        IconButton(onClick = {
                            selectedIds.clear()
                            selectedIds.addAll(group.second.map { it.id })
                            showLocalOps = true
                        }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Muted)
                        }
                    }
                }
            }
        } else itemsIndexed(filtered, key = { _, song -> song.id }) { index, song ->
            Surface(color = CardBg, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (multiSelect) {
                            if (song.id in selectedIds) selectedIds.remove(song.id) else selectedIds.add(song.id)
                        } else {
                            engine.playQueue(filtered.map { QueueItem(it.title, it.artist, localUri = it.uri, coverUrl = it.coverUrl, album = it.album, source = "local", lyricsText = it.lyricsText) }, index)
                        }
                    }.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (song.coverUrl.isNotBlank()) {
                        CoverImage(song.coverUrl, Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)))
                    } else {
                        Box(Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(ChipBg), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(song.title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(VinylOrange))
                            Spacer(Modifier.width(6.dp))
                            Text("本地 · ${song.artist} · ${song.album}", color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (multiSelect) {
                        SelectCircle(song.id in selectedIds)
                    } else {
                        Text(formatMs(song.durationMs), color = Muted, fontSize = 12.sp)
                        IconButton(onClick = {
                            selectedIds.clear()
                            selectedIds.add(song.id)
                            showLocalOps = true
                        }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "更多", tint = Muted)
                        }
                    }
                }
            }
        }
        item {
            Surface(color = CardBg, shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp), modifier = Modifier.fillMaxWidth().height(14.dp)) {}
        }
    }

        if (multiSelect && localTab == "songs" && !showLocalOps && !showMoveSheet) {
            val allSelected = filtered.isNotEmpty() && filtered.all { it.id in selectedIds }
            Surface(
                color = CardBg, shape = RoundedCornerShape(999.dp), shadowElevation = 10.dp,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 24.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ChipBg, shape = CircleShape,
                        modifier = Modifier.size(42.dp).clickable { exitMulti() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "退出多选", tint = Ink, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text("已选 ${selectedIds.size} 首", color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier.clickable {
                            if (allSelected) selectedIds.removeAll(filtered.map { it.id }.toSet())
                            else filtered.forEach { if (it.id !in selectedIds) selectedIds.add(it.id) }
                        }.padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SelectCircle(allSelected)
                        Spacer(Modifier.width(7.dp))
                        Text("全选", color = Ink, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = ChipBg, shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable {
                            if (selectedIds.isEmpty()) onToast("先选择歌曲") else showLocalOps = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("操作", color = OnChip, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, tint = OnChip, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

private data class LandscapeGeom(
    val leftPaneX: androidx.compose.ui.unit.Dp,
    val leftPaneWidth: androidx.compose.ui.unit.Dp,
    val rightPaneX: androidx.compose.ui.unit.Dp,
    val rightPaneWidth: androidx.compose.ui.unit.Dp,
    val usableTop: androidx.compose.ui.unit.Dp,
    val usableBottom: androidx.compose.ui.unit.Dp,
    val usableHeight: androidx.compose.ui.unit.Dp,
    val heroCoverSize: androidx.compose.ui.unit.Dp,
    val heroCoverX: androidx.compose.ui.unit.Dp,
    val heroCoverY: androidx.compose.ui.unit.Dp,
    val compactCoverSize: androidx.compose.ui.unit.Dp,
    val compactCoverX: androidx.compose.ui.unit.Dp,
    val compactCoverY: androidx.compose.ui.unit.Dp,
    val controlStackHeight: androidx.compose.ui.unit.Dp,
    val controlStackTop: androidx.compose.ui.unit.Dp,
    val controlsScale: Float
)

private fun landscapeGeom(
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    leftInset: androidx.compose.ui.unit.Dp,
    topInset: androidx.compose.ui.unit.Dp,
    rightInset: androidx.compose.ui.unit.Dp,
    bottomInset: androidx.compose.ui.unit.Dp
): LandscapeGeom {
    val edgeMargin = maxOf(18.dp, width * 0.032f)
    val safeLeft = leftInset + edgeMargin
    val safeRight = width - rightInset - edgeMargin
    val safeWidth = (safeRight - safeLeft).coerceAtLeast(220.dp)
    val paneGap = maxOf(22.dp, safeWidth * 0.045f)
    val leftPaneWidth = ((safeWidth - paneGap) * 0.43f).coerceAtLeast(120.dp)
    val rightPaneX = safeLeft + leftPaneWidth + paneGap
    val rightPaneWidth = (safeRight - rightPaneX).coerceAtLeast(180.dp)
    val usableTop = topInset + 24.dp
    val usableBottom = (height - bottomInset - 8.dp).coerceAtLeast(usableTop + 100.dp)
    val usableHeight = (usableBottom - usableTop).coerceAtLeast(100.dp)
    val heroCoverSize = minOf(leftPaneWidth * 0.88f, usableHeight * 0.84f, 340.dp).coerceAtLeast(84.dp)
    val heroCoverX = safeLeft + (leftPaneWidth - heroCoverSize) / 2
    val heroCoverY = usableTop + (usableHeight - heroCoverSize) / 2
    val baseControlHeight = 234.dp
    val controlsScale = (usableHeight.value / baseControlHeight.value).coerceIn(0.76f, 1.04f)
    val controlStackHeight = minOf(usableHeight, (baseControlHeight * controlsScale).coerceAtLeast(168.dp))
    val controlStackTop = usableTop + (usableHeight - controlStackHeight) / 2
    val compactCoverSize = minOf(usableHeight * 0.36f, leftPaneWidth * 0.40f, 128.dp).coerceAtLeast(64.dp)
    return LandscapeGeom(
        leftPaneX = safeLeft,
        leftPaneWidth = leftPaneWidth,
        rightPaneX = rightPaneX,
        rightPaneWidth = rightPaneWidth,
        usableTop = usableTop,
        usableBottom = usableBottom,
        usableHeight = usableHeight,
        heroCoverSize = heroCoverSize,
        heroCoverX = heroCoverX,
        heroCoverY = heroCoverY,
        compactCoverSize = compactCoverSize,
        compactCoverX = safeLeft,
        compactCoverY = usableTop + 6.dp,
        controlStackHeight = controlStackHeight,
        controlStackTop = controlStackTop,
        controlsScale = controlsScale
    )
}

@Composable
fun CoverImage(url: String, modifier: Modifier = Modifier, large: Boolean = false, noCache: Boolean = false, small: Boolean = false) {
    val context = LocalContext.current
    var bitmap by remember(url, large, noCache, small) { mutableStateOf(if (large || noCache) null else ImageCache.cached(url, large, small)) }
    LaunchedEffect(url, large, noCache, small) {
        if (url.isNotBlank() && bitmap == null) {
            bitmap = withContext(Dispatchers.IO) { ImageCache.load(context.applicationContext, url, large, noCache, small) }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(ChipBg), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = VinylOrange, modifier = Modifier.size(36.dp))
        }
    }
}

@Composable
fun QrLoginDialog(onDismiss: () -> Unit, onSuccess: (String) -> Unit, onToast: (String) -> Unit) {
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf("正在获取二维码…") }
    var round by remember { mutableIntStateOf(0) }

    LaunchedEffect(round) {
        bitmap = null
        status = "正在获取二维码…"
        val key = runCatching {
            withContext(Dispatchers.IO) { Netease.createQrKey() }
        }.getOrElse {
            status = "获取二维码失败：${it.message}"
            return@LaunchedEffect
        }
        bitmap = withContext(Dispatchers.Default) { makeQrBitmap(Netease.qrContent(key)) }
        status = "请用网易云音乐 App 扫码"
        while (true) {
            delay(2000)
            val state = runCatching {
                withContext(Dispatchers.IO) { Netease.checkQr(key) }
            }.getOrElse { QrState.Failed(it.message ?: "网络错误") }
            when (state) {
                is QrState.Waiting -> status = "请用网易云音乐 App 扫码"
                is QrState.Scanned -> status = "已扫码，请在手机上确认登录"
                is QrState.Expired -> {
                    status = "二维码已过期，正在刷新…"
                    delay(1000)
                    round++
                    return@LaunchedEffect
                }
                is QrState.Success -> {
                    onSuccess(state.cookie)
                    return@LaunchedEffect
                }
                is QrState.Failed -> {
                    status = state.message
                    onToast(state.message)
                    return@LaunchedEffect
                }
            }
        }
    }

    ZyDialog(onDismissRequest = onDismiss) {
        ZyDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("网易云扫码登录", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier.size(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = bitmap
                    if (bmp != null) {
                        Image(bitmap = bmp.asImageBitmap(), contentDescription = "登录二维码", modifier = Modifier.fillMaxSize())
                    } else {
                        CircularProgressIndicator(color = VinylOrange)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(status, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ZyDialogButton("取消", primary = false, modifier = Modifier.weight(1f)) { onDismiss() }
                    ZyDialogButton("刷新二维码", primary = true, modifier = Modifier.weight(1f)) { round++ }
                }
            }
        }
    }
}

@Composable
fun TileCoverWall(
    engine: PlayerEngine,
    enabled: Boolean,
    wallActive: Boolean,
    panXState: androidx.compose.runtime.MutableFloatState,
    panYState: androidx.compose.runtime.MutableFloatState,
    interactTick: Int,
    externalDragging: Boolean,
    onIdleReturn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = if (engine.queue.isEmpty()) {
        listOf(QueueItem(engine.currentTitle, engine.currentArtist, coverUrl = engine.currentCover))
    } else engine.queue
    val count = items.size
    val stride = remember(count) {
        if (count <= 2) 1 else (2 until count).firstOrNull { java.math.BigInteger.valueOf(it.toLong()).gcd(java.math.BigInteger.valueOf(count.toLong())).toInt() == 1 } ?: 1
    }
    var anchorIndex by remember { mutableIntStateOf(engine.index.coerceIn(0, (count - 1).coerceAtLeast(0))) }
    var panX by panXState
    var panY by panYState
    var dragging by remember { mutableStateOf(false) }
    var localTick by remember { mutableIntStateOf(0) }
    var returning by remember { mutableStateOf(false) }
    var cellPx by remember { mutableFloatStateOf(1f) }
    var focusX by remember { mutableFloatStateOf(0f) }
    var focusY by remember { mutableFloatStateOf(0f) }
    var ignoreIndexChange by remember { mutableStateOf(false) }
    val tileScope = rememberCoroutineScope()

    LaunchedEffect(engine.index, count) {
        if (ignoreIndexChange) {
            ignoreIndexChange = false
        } else if (!dragging && !wallActive && engine.queue.isNotEmpty()) {
            anchorIndex = engine.index.coerceIn(0, count - 1)
            panX = 0f
            panY = 0f
        }
    }
    LaunchedEffect(wallActive, dragging, externalDragging, interactTick, localTick, enabled) {
        if (wallActive && enabled && !dragging && !externalDragging) {
            delay(3000)
            if (cellPx > 1f && engine.queue.isNotEmpty()) {
                val delta = ((engine.index - anchorIndex) % count + count) % count
                var bestX = panX
                var bestY = panY
                var bestDist = Float.MAX_VALUE
                for (row in -count..count) {
                    val baseCol = delta - row * stride
                    for (k in -2..2) {
                        val col = baseCol + k * count
                        val tx = -col * cellPx
                        val ty = -row * cellPx
                        val d = kotlin.math.hypot(tx - panX, ty - panY)
                        if (d < bestDist) { bestDist = d; bestX = tx; bestY = ty }
                    }
                }
                val needsReturn = bestDist > 1f
                if (needsReturn) {
                    returning = true
                    val startX = panX
                    val startY = panY
                    val progress = Animatable(0f)
                    progress.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) {
                        panX = startX + (bestX - startX) * value
                        panY = startY + (bestY - startY) * value
                    }
                    panX = bestX
                    panY = bestY
                    returning = false
                }
                anchorIndex = engine.index.coerceIn(0, count - 1)
                panX = 0f
                panY = 0f
                if (needsReturn) delay(3000)
            } else {
                anchorIndex = 0
                panX = 0f
                panY = 0f
            }
            onIdleReturn()
        }
    }

    BoxWithConstraints(
        modifier = modifier.background(Color.Black)
            .then(
                if (enabled && wallActive) Modifier
                    .pointerInput(count, anchorIndex) {
                        detectTapGestures { offset ->
                            if (cellPx > 1f && engine.queue.isNotEmpty()) {
                                var col = kotlin.math.round((offset.x - focusX - panX) / cellPx).toInt()
                                var row = kotlin.math.round((offset.y - focusY - panY) / cellPx).toInt()
                                val centerCol = kotlin.math.round(-panX / cellPx).toInt()
                                val centerRow = kotlin.math.round(-panY / cellPx).toInt()
                                val centerTileX = focusX + centerCol * cellPx + panX
                                val centerTileY = focusY + centerRow * cellPx + panY
                                val centerDist = kotlin.math.hypot(centerTileX - focusX, centerTileY - focusY) / cellPx
                                val centerScale = 1f + 0.83f * (1f - (centerDist / 0.7071f)).coerceIn(0f, 1f)
                                val centerHalf = cellPx * centerScale / 2f
                                if (kotlin.math.abs(offset.x - centerTileX) <= centerHalf && kotlin.math.abs(offset.y - centerTileY) <= centerHalf) {
                                    col = centerCol
                                    row = centerRow
                                }
                                val idx = ((anchorIndex + col + row * stride) % count + count) % count
                                localTick++
                                if (idx != engine.index) {
                                    ignoreIndexChange = true
                                    engine.playAt(idx)
                                    val targetX = -col * cellPx
                                    val targetY = -row * cellPx
                                    if (kotlin.math.hypot(targetX - panX, targetY - panY) > 1f) {
                                        val startX = panX
                                        val startY = panY
                                        tileScope.launch {
                                            val progress = Animatable(0f)
                                            progress.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) {
                                                panX = startX + (targetX - startX) * value
                                                panY = startY + (targetY - startY) * value
                                            }
                                            panX = targetX
                                            panY = targetY
                                        }
                                    }
                                } else if (!engine.playing) {
                                    engine.toggle()
                                }
                            }
                        }
                    }
                    .pointerInput(count, anchorIndex) {
                        detectDragGestures(
                            onDragStart = { dragging = true },
                            onDragEnd = { dragging = false; localTick++ },
                            onDragCancel = { dragging = false; localTick++ },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                panX += dragAmount.x
                                panY += dragAmount.y
                            }
                        )
                    }
                else Modifier
            )
    ) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val cell = maxWidth / 4f
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cellValuePx = with(density) { cell.toPx() }
        val focusValueX = widthPx / 2f
        val focusValueY = heightPx * 0.34f
        LaunchedEffect(cellValuePx, focusValueX, focusValueY) {
            cellPx = cellValuePx
            focusX = focusValueX
            focusY = focusValueY
        }
        val cellOffsetX by remember(cellValuePx) {
            derivedStateOf { kotlin.math.floor(panXState.floatValue / cellValuePx).toInt() }
        }
        val cellOffsetY by remember(cellValuePx) {
            derivedStateOf { kotlin.math.floor(panYState.floatValue / cellValuePx).toInt() }
        }
        val panIntX = cellOffsetX * cellValuePx
        val panIntY = cellOffsetY * cellValuePx
        val minCol = kotlin.math.floor((-focusValueX - panIntX) / cellValuePx).toInt() - 1
        val maxCol = kotlin.math.ceil((widthPx - focusValueX - panIntX) / cellValuePx).toInt() + 1
        val minRow = kotlin.math.floor((-focusValueY - panIntY) / cellValuePx).toInt() - 1
        val maxRow = kotlin.math.ceil((heightPx - focusValueY - panIntY) / cellValuePx).toInt() + 1
        Box(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                translationX = panXState.floatValue - cellOffsetX * cellValuePx
                translationY = panYState.floatValue - cellOffsetY * cellValuePx
            }
        ) {
            for (row in minRow..maxRow) {
                for (col in minCol..maxCol) {
                    val itemIndex = ((anchorIndex + col + row * stride) % count + count) % count
                    val centerX = focusValueX + col * cellValuePx + panIntX
                    val centerY = focusValueY + row * cellValuePx + panIntY
                    val distanceCells = kotlin.math.hypot(centerX - focusValueX, centerY - focusValueY) / cellValuePx
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((centerX - cellValuePx / 2f).toInt(), (centerY - cellValuePx / 2f).toInt()) }
                            .size(cell)
                    ) {
                        CoverImage(items[itemIndex].coverUrl, Modifier.fillMaxSize(), small = true)
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (distanceCells * 0.08f).coerceIn(0f, 0.40f))))
                        if (itemIndex == engine.index && engine.queue.isNotEmpty()) {
                            Box(Modifier.fillMaxSize().border(2.dp, Color.White.copy(alpha = 0.85f)))
                        }
                    }
                }
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.30f),
                    0.22f to Color.Transparent,
                    0.55f to Color.Black.copy(alpha = 0.18f),
                    0.78f to Color.Black.copy(alpha = 0.72f),
                    1f to Color.Black.copy(alpha = 0.88f)
                )
            )
        )
        val centerItemIndex by remember(anchorIndex, count, stride, cellValuePx) {
            derivedStateOf {
                val cCol = kotlin.math.round(-panXState.floatValue / cellValuePx).toInt()
                val cRow = kotlin.math.round(-panYState.floatValue / cellValuePx).toInt()
                ((anchorIndex + cCol + cRow * stride) % count + count) % count
            }
        }
        Box(
            modifier = Modifier
                .size(cell * 1.83f)
                .graphicsLayer {
                    val px = panXState.floatValue
                    val py = panYState.floatValue
                    val cCol = kotlin.math.round(-px / cellValuePx).toInt()
                    val cRow = kotlin.math.round(-py / cellValuePx).toInt()
                    val tileX = focusValueX + cCol * cellValuePx + px
                    val tileY = focusValueY + cRow * cellValuePx + py
                    val distCells = kotlin.math.hypot(tileX - focusValueX, tileY - focusValueY) / cellValuePx
                    val scale = 1f + 0.83f * (1f - (distCells / 0.7071f)).coerceIn(0f, 1f)
                    val fixedPx = cellValuePx * 1.83f
                    translationX = tileX - fixedPx / 2f
                    translationY = tileY - fixedPx / 2f
                    scaleX = scale / 1.83f
                    scaleY = scale / 1.83f
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .shadow(24.dp, RoundedCornerShape(12.dp), clip = false)
                .clip(RoundedCornerShape(12.dp))
                .border(2.dp, Color.White.copy(alpha = 0.90f), RoundedCornerShape(12.dp))
        ) {
            CoverImage(items[centerItemIndex].coverUrl, Modifier.fillMaxSize())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricShareSheet(
    file: File,
    title: String,
    artist: String,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bitmap = remember(file.absolutePath) {
        runCatching { android.graphics.BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1B1B1D),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text("分享歌词", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "歌词分享图预览",
                    modifier = Modifier.fillMaxWidth().height(420.dp).clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = Color.White.copy(alpha = 0.12f), shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).clickable {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    val values = android.content.ContentValues().apply {
                                        put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, file.name)
                                        put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                                        put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ZYMusic")
                                    }
                                    val uri = context.contentResolver.insert(
                                        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                                    ) ?: error("insert failed")
                                    context.contentResolver.openOutputStream(uri)?.use { out ->
                                        file.inputStream().use { it.copyTo(out) }
                                    } ?: error("open failed")
                                }.isSuccess
                            }
                            onToast(if (ok) "已保存到相册" else "保存失败，请重试")
                            if (ok) onDismiss()
                        }
                    }
                ) {
                    Text("保存", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 14.dp))
                }
                Surface(
                    color = VinylOrange, shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f).clickable {
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            context, context.packageName + ".fileprovider", file
                        )
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TEXT, title + " - " + artist + "\nhttps://zymusic.cv")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "分享歌词")) }
                            .onFailure { onToast("没有可用的分享应用") }
                    }
                ) {
                    Text("分享", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 14.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun buildLyricShareImage(
    context: Context,
    lines: List<String>,
    title: String,
    artist: String,
    coverUrl: String,
    palette: FlowPalette,
    lightTone: Boolean,
    highlightIndex: Int = 0
): File {
    val width = 1080
    val height = 1350
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    val flowBitmap = renderFlowCoverBitmap(palette, lightTone, width, height)
    canvas.drawBitmap(flowBitmap, 0f, 0f, paint)
    val cover = if (coverUrl.isNotBlank()) ImageCache.load(context, coverUrl, large = true) else null
    val textPaint = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    textPaint.color = android.graphics.Color.WHITE
    textPaint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    textPaint.textSize = 58f
    canvas.drawText("ZYMusic", 72f, 130f, textPaint)
    val fontSize = when {
        lines.size <= 2 -> 82f
        lines.size <= 4 -> 72f
        lines.size <= 6 -> 60f
        else -> 52f
    }
    textPaint.textSize = fontSize
    var y = 300f
    val maxY = height - 330f
    lines.forEachIndexed { index, line ->
        if (y > maxY) return@forEachIndexed
        textPaint.alpha = if (index == highlightIndex) 255 else 95
        val layout = android.text.StaticLayout.Builder
            .obtain(line, 0, line.length, textPaint, width - 168)
            .setLineSpacing(10f, 1.12f)
            .build()
        canvas.save()
        canvas.translate(84f, y)
        layout.draw(canvas)
        canvas.restore()
        y += layout.height + 44f
    }
    textPaint.alpha = 255
    val barTop = height - 228f
    paint.color = android.graphics.Color.argb(110, 255, 255, 255)
    canvas.drawRoundRect(android.graphics.RectF(0f, barTop, width.toFloat(), height + 52f), 52f, 52f, paint)
    if (cover != null) {
        val thumb = 150f
        val path = android.graphics.Path().apply {
            addRoundRect(android.graphics.RectF(48f, barTop + 39f, 48f + thumb, barTop + 39f + thumb), 28f, 28f, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(path)
        paint.colorFilter = android.graphics.ColorMatrixColorFilter(
            android.graphics.ColorMatrix(floatArrayOf(
                1.22f, 0f, 0f, 0f, 14f,
                0f, 1.22f, 0f, 0f, 14f,
                0f, 0f, 1.22f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            ))
        )
        canvas.drawBitmap(cover, null, android.graphics.RectF(48f, barTop + 39f, 48f + thumb, barTop + 39f + thumb), paint)
        paint.colorFilter = null
        canvas.restore()
    }
    textPaint.textSize = 46f
    val titleText = if (title.length > 14) title.take(14) + "…" else title
    canvas.drawText(titleText, 238f, barTop + 99f, textPaint)
    textPaint.typeface = android.graphics.Typeface.DEFAULT
    textPaint.textSize = 34f
    textPaint.alpha = 215
    val artistText = if (artist.length > 20) artist.take(20) + "…" else artist
    canvas.drawText(artistText, 238f, barTop + 161f, textPaint)
    textPaint.alpha = 255
    val qrSize = 168
    val qrLeft = width - 48f - qrSize
    val qrTop = barTop + 30f
    paint.color = android.graphics.Color.argb(120, 255, 255, 255)
    canvas.drawRoundRect(android.graphics.RectF(qrLeft - 14f, qrTop - 14f, qrLeft + qrSize + 14f, qrTop + qrSize + 14f), 30f, 30f, paint)
    runCatching {
        val matrix = com.google.zxing.qrcode.QRCodeWriter()
            .encode("https://zymusic.cv", com.google.zxing.BarcodeFormat.QR_CODE, qrSize, qrSize)
        paint.color = android.graphics.Color.WHITE
        for (x in 0 until qrSize) for (yy in 0 until qrSize) {
            if (matrix.get(x, yy)) canvas.drawRect(qrLeft + x, qrTop + yy, qrLeft + x + 1f, qrTop + yy + 1f, paint)
        }
    }
    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "zymusic-lyric-" + System.currentTimeMillis() + ".png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return file
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    active: Boolean = true,
    expansion: Float = 1f,
    flowBackground: Boolean = true,
    flowTone: String = "dark",
    engine: PlayerEngine,
    qqCookie: String = "",
    cookie: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    quality: String = "lossless",
    qqQuality: String = "qqflac",
    pluginQuality: String = "320k",
    onQualityChange: (String) -> Unit = {},
    onQqQualityChange: (String) -> Unit = {},
    onPluginQualityChange: (String) -> Unit = {},
    onToast: (String) -> Unit,
    onClose: () -> Unit,
    dynamicCoverEnabled: Boolean = false,
    playSource: String = "official",
    onPlaySourceChange: (String) -> Unit = {},
    onGoModels: () -> Unit = {},
    onHandleDrag: (Float) -> Unit = {},
    onHandleRelease: (Float) -> Unit = {}
) {
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var lyricSelectMode by remember { mutableStateOf(false) }
    var lyricSelected by remember { mutableStateOf<List<Int>>(emptyList()) }
    var lyricShareFile by remember { mutableStateOf<File?>(null) }
    var lyricGenerating by remember { mutableStateOf(false) }
    var lyricsControlsVisible by rememberSaveable { mutableStateOf(false) }
    var lyricsControlsTick by remember { mutableIntStateOf(0) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    var showQualitySheet by rememberSaveable { mutableStateOf(false) }
    var showMoreSheet by rememberSaveable { mutableStateOf(false) }
    var showTimerSheet by rememberSaveable { mutableStateOf(false) }
    var showLyricSheet by rememberSaveable { mutableStateOf(false) }
    var showAddToSheet by rememberSaveable { mutableStateOf(false) }
    var showQueueSheet by rememberSaveable { mutableStateOf(false) }
    var showThemeSheet by rememberSaveable { mutableStateOf(false) }
    var showVocalSheet by rememberSaveable { mutableStateOf(false) }
    var showSourceSheet by rememberSaveable { mutableStateOf(false) }
    var showSpeedSheet by rememberSaveable { mutableStateOf(false) }
    var playerStyle by rememberSaveable { mutableStateOf("classic") }
    var lyricAlign by rememberSaveable { mutableStateOf("left") }
    var lyricFontScale by rememberSaveable { mutableFloatStateOf(1f) }
    var lyricMainMode by rememberSaveable { mutableStateOf("original") }
    val lyrics = remember { mutableStateListOf<Netease.LyricLine>() }
    var lyricsLoading by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val songId = engine.currentNeteaseId
    val qqMid = engine.currentQqMid
    val clipboard = LocalClipboardManager.current
    val posterStyle = playerStyle == "poster"
    val md3Style = playerStyle == "md3"
    val tileStyle = playerStyle == "tile"
    var tileWallActive by remember { mutableStateOf(false) }
    var tileInteractTick by remember { mutableIntStateOf(0) }
    var tileExternalDragging by remember { mutableStateOf(false) }
    val tilePanXState = remember { mutableFloatStateOf(0f) }
    val tilePanYState = remember { mutableFloatStateOf(0f) }
    val flow = flowBackground || posterStyle || md3Style || (tileStyle && tileWallActive)
    val flowLight = flowBackground && flowTone != "dark" && !posterStyle && !md3Style && !(tileStyle && tileWallActive)
    LaunchedEffect(tileStyle, active) {
        if (tileStyle && active) { tileWallActive = true; tileInteractTick++ }
    }
    LaunchedEffect(showLyrics, showQueue) {
        if (showLyrics || showQueue) tileWallActive = false
    }
    val coverPalette = rememberCoverPalette(engine.currentCover)
    val playerTitleColor = if (flow) Color.White else Ink
    val playerSubColor = if (flow) Color.White.copy(alpha = 0.65f) else Muted
    val playerIconColor = if (flow) lerp(Color.White, coverPalette.orb0, 0.20f) else Ink
    val playerIconDimColor = if (flow) lerp(Color.White, coverPalette.orb0, 0.20f).copy(alpha = 0.55f) else Muted
    val playerCircleBg = if (flow) Color.White.copy(alpha = 0.12f) else ChipBg
    val context = LocalContext.current
    val playerPrefs = remember { context.getSharedPreferences("zymusic", Context.MODE_PRIVATE) }
    var dynamicCoverUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(dynamicCoverEnabled, engine.currentTitle, engine.currentArtist, engine.currentAlbum) {
        dynamicCoverUrl = null
        if (!dynamicCoverEnabled || engine.currentTitle.isBlank()) return@LaunchedEffect
        val title = engine.currentTitle
        val artist = engine.currentArtist
        val album = engine.currentAlbum
        val url = withContext(Dispatchers.IO) {
            runCatching { AppleMusic.dynamicCoverUrl(context.applicationContext, title, artist, album) }.getOrNull()
        }
        if (engine.currentTitle == title && engine.currentArtist == artist) dynamicCoverUrl = url
    }
    @Composable
    fun PlayerCover(modifier: Modifier, large: Boolean = false) {
        val url = dynamicCoverUrl
        var videoDone by remember(url) { mutableStateOf(false) }
        if (dynamicCoverEnabled && !url.isNullOrBlank() && !videoDone) {
            Box(modifier = modifier.clip(RoundedCornerShape(0.dp))) {
                CoverImage(engine.currentCover, Modifier.fillMaxSize(), large = large)
                AndroidView(
                    factory = { ctx ->
                        android.view.TextureView(ctx).apply {
                            alpha = 0f
                            isOpaque = false
                            val exo = ExoPlayer.Builder(ctx).build()
                            tag = exo
                            exo.volume = 0f
                            exo.repeatMode = Player.REPEAT_MODE_ONE
                            exo.setVideoTextureView(this)
                            var retries = 0
                            exo.addListener(object : Player.Listener {
                                override fun onRenderedFirstFrame() { alpha = 1f; retries = 0 }
                                override fun onPlayerError(error: PlaybackException) {
                                    if (retries < 3) {
                                        retries++
                                        alpha = 0f
                                        postDelayed({
                                            runCatching {
                                                exo.setMediaItem(MediaItem.fromUri(dynamicCoverUri(url)))
                                                exo.prepare(); exo.playWhenReady = true
                                            }
                                        }, 700L * retries)
                                    } else videoDone = true
                                }
                            })
                            exo.setMediaItem(MediaItem.fromUri(dynamicCoverUri(url)))
                            exo.prepare()
                            exo.playWhenReady = true
                        }
                    },
                    update = { view ->
                        val exo = view.tag as? ExoPlayer
                        val current = exo?.currentMediaItem?.localConfiguration?.uri?.toString()
                        if (exo != null && current != dynamicCoverUri(url).toString()) {
                            view.alpha = 0f
                            exo.repeatMode = Player.REPEAT_MODE_ONE
                            exo.setMediaItem(MediaItem.fromUri(dynamicCoverUri(url)))
                            exo.prepare()
                            exo.playWhenReady = true
                        }
                    },
                    onRelease = { view ->
                        (view.tag as? ExoPlayer)?.let { it.setVideoTextureView(null); it.release() }
                        view.tag = null
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            CoverImage(engine.currentCover, modifier, large = large)
        }
    }
    LaunchedEffect(Unit) {
        lyricAlign = playerPrefs.getString("lyric_align", "left") ?: "left"
        lyricFontScale = playerPrefs.getFloat("lyric_font_scale", 1f)
        lyricMainMode = playerPrefs.getString("lyric_main_mode", "original") ?: "original"
        playerStyle = playerPrefs.getString("player_style", "classic") ?: "classic"
    }
    DisposableEffect(flow, flowLight, active) {
        val activity = context as? android.app.Activity
        if (activity != null && active) {
            val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
            controller.isAppearanceLightStatusBars = if (flow) false else !IsDarkTheme
            controller.isAppearanceLightNavigationBars = if (flow) false else !IsDarkTheme
        }
        onDispose {
            if (activity != null) {
                val controller = WindowInsetsControllerCompat(activity.window, activity.window.decorView)
                controller.isAppearanceLightStatusBars = !IsDarkTheme
                controller.isAppearanceLightNavigationBars = !IsDarkTheme
            }
        }
    }

    BackHandler(enabled = active && (showQueue || showLyrics || showQualitySheet || showMoreSheet || showTimerSheet || showLyricSheet || showAddToSheet || showQueueSheet || showThemeSheet || showSpeedSheet || showVocalSheet)) {
        when {
            showVocalSheet -> showVocalSheet = false
            showSpeedSheet -> showSpeedSheet = false
            showThemeSheet -> showThemeSheet = false
            showQueueSheet -> showQueueSheet = false
            showAddToSheet -> showAddToSheet = false
            showLyricSheet -> showLyricSheet = false
            showTimerSheet -> showTimerSheet = false
            showMoreSheet -> showMoreSheet = false
            showQualitySheet -> showQualitySheet = false
            showQueue -> showQueue = false
            else -> showLyrics = false
        }
    }

    LaunchedEffect(showLyrics, lyricsControlsVisible, lyricsControlsTick) {
        if (showLyrics && lyricsControlsVisible) {
            delay(3000)
            lyricsControlsVisible = false
        }
    }
    LaunchedEffect(showLyrics) {
        if (showLyrics) {
            lyricsControlsVisible = true
            lyricsControlsTick++
        }
    }

    val currentQueueItem = engine.queue.getOrNull(engine.index)
    LaunchedEffect(songId, qqMid, currentQueueItem?.source, currentQueueItem?.extraId, engine.currentTitle) {
        lyrics.clear()
        val item = engine.queue.getOrNull(engine.index)
        if (songId != null || qqMid.isNotBlank() || item?.source in listOf("bilibili", "kugou", "kuwo", "soda") || item?.lyricsText?.isNotBlank() == true) {
            lyricsLoading = true
            val list = withContext(Dispatchers.IO) {
                when {
                    item?.source == "bilibili" -> Bilibili.lyrics(item.extraId)
                    item?.source == "kugou" -> Platforms.kugouLyrics(engine.currentTitle, engine.currentArtist, item.extraId, engine.durationMs)
                    item?.source == "kuwo" -> Platforms.kuwoLyrics(item.extraId, engine.currentTitle, engine.currentArtist)
                    item?.source == "soda" -> Platforms.sodaLyrics(item.extraId)
                    item?.lyricsText?.isNotBlank() == true -> Platforms.parseLrc(item.lyricsText)
                    qqMid.isNotBlank() -> QqMusic.fetchLyrics(qqMid, qqCookie.ifBlank { null })
                    else -> Netease.fetchLyrics(songId!!, cookie.ifBlank { null })
                }
            }
            lyrics.clear()
            lyrics.addAll(list)
            lyricsLoading = false
        }
    }

    fun cyclePlayMode() {
        when {
            engine.repeatOne -> {
                engine.repeatOne = false
                engine.shuffle = false
            }
            engine.shuffle -> {
                engine.shuffle = false
                engine.repeatOne = true
            }
            else -> engine.shuffle = true
        }
    }

    fun copyTitle() {
        if (engine.currentTitle.isNotBlank()) {
            clipboard.setText(AnnotatedString(engine.currentTitle))
            onToast("歌名已复制")
        }
    }

    fun startLyricSelect(index: Int) {
        lyricSelectMode = true
        lyricSelected = listOf(index)
    }

    fun toggleLyricSelect(timeMs: Long) {
        val idx = lyrics.indexOfFirst { it.timeMs == timeMs }
        if (idx < 0) return
        lyricSelected = when {
            idx in lyricSelected -> lyricSelected - idx
            lyricSelected.size >= 8 -> { onToast("最多选 8 句"); lyricSelected }
            else -> lyricSelected + idx
        }
    }

    @Composable
    fun CircleAction(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        description: String,
        tint: Color = playerIconColor,
        onClick: () -> Unit
    ) {
        Surface(color = playerCircleBg, shape = CircleShape, modifier = Modifier.size(42.dp).clickable { onClick() }) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(21.dp))
            }
        }
    }

    @Composable
    fun MoreMenu() {
        CircleAction(Icons.Filled.MoreVert, "更多") { showMoreSheet = true }
    }

    val morph by animateFloatAsState(
        targetValue = if (showLyrics || showQueue) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 280f, visibilityThreshold = 0.0005f),
        label = "cover-to-compact"
    )
    val queueBlend by animateFloatAsState(
        targetValue = if (showQueue) 1f else 0f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "queue-blend"
    )
    val chromeAlpha = ((expansion - 0.12f) / 0.88f).coerceIn(0f, 1f)
    val lyricsBottomPadding by animateDpAsState(
        targetValue = if (showLyrics && !lyricsControlsVisible && !showQueue) 8.dp else 244.dp,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "lyrics-bottom-padding"
    )
    val pauseScale by animateFloatAsState(
        targetValue = if (engine.playing) 1f else 0.86f,
        animationSpec = tween(durationMillis = 320, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "cover-pause-scale"
    )



    @Composable
    fun PosterFullLyricsLayout() {
        val baseColor = coverPalette.vibrant
        Box(modifier = Modifier.fillMaxSize().background(baseColor)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(
                    start = 24.dp, end = 24.dp,
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 14.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 10.dp
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(52.dp).clickable { showLyrics = false }
                    ) {
                        CoverImage(engine.currentCover, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            engine.currentTitle.ifBlank { "未在播放" },
                            color = Color.White.copy(alpha = 0.92f), fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { copyTitle() })
                        )
                        Text(
                            engine.currentArtist, color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    CircleAction(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        if (isFavorite) "取消收藏" else "收藏",
                        tint = if (isFavorite) Color(0xFFE5484D) else playerIconColor
                    ) { onToggleFavorite() }
                    Spacer(Modifier.width(8.dp))
                    MoreMenu()
                }
                Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 22.dp)) {
                    when {
                        lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color.White)
                        }
                        lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("暂无歌词", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                        }
                        else -> {
                            val lyricSongKey = listOf(currentQueueItem?.source.orEmpty(), currentQueueItem?.extraId.orEmpty(), songId?.toString().orEmpty(), qqMid, engine.currentTitle).joinToString("|")
                            LyricKtLyricsView(
                                lyrics = lyrics,
                                songKey = lyricSongKey,
                                positionMs = engine.positionMs + 80,
                                playing = engine.playing,
                                mainTextSizeSp = 28f,
                                focusCenterPx = null,
                                onSeek = { if (lyricSelectMode) toggleLyricSelect(it) else engine.seekTo(it) },
                                lyricAlign = lyricAlign,
                                fontScale = lyricFontScale,
                                mainMode = lyricMainMode,
                                onLongPressLine = { startLyricSelect(it) },
                                selectedBegins = if (lyricSelectMode) lyricSelected.mapNotNull { lyrics.getOrNull(it)?.timeMs }.toSet() else emptySet()
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun PosterMainLayout() {
        val baseColor = coverPalette.vibrant
        val progress = if (dragging) dragFraction
            else if (engine.durationMs > 0) (engine.positionMs.toFloat() / engine.durationMs).coerceIn(0f, 1f)
            else 0f
        var swipeOffsetY by remember { mutableFloatStateOf(0f) }
        var swipeSettling by remember { mutableStateOf(false) }
        val swipeAnim = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(swipeSettling) {
            if (swipeSettling) {
                swipeAnim.snapTo(swipeOffsetY)
                swipeAnim.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 320f)) { swipeOffsetY = value }
                swipeSettling = false
            }
        }
        val prevTitle = engine.queue.getOrNull(engine.index - 1)?.title.orEmpty()
        val nextTitle = engine.queue.getOrNull(engine.index + 1)?.title.orEmpty()
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(baseColor)) {
            val coverHeight = maxHeight * 0.47f
            PlayerCover(Modifier.fillMaxWidth().height(coverHeight).offset { androidx.compose.ui.unit.IntOffset(0, swipeOffsetY.toInt()) }, large = true)
            Box(
                modifier = Modifier.fillMaxWidth().height(coverHeight).offset { androidx.compose.ui.unit.IntOffset(0, swipeOffsetY.toInt()) }.background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.22f),
                        0.42f to Color.Transparent,
                        0.72f to baseColor.copy(alpha = 0.55f),
                        1f to baseColor
                    )
                )
            )
            if (swipeOffsetY > 12f && prevTitle.isNotBlank()) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 30.dp).height(64.dp)
                        .alpha((swipeOffsetY / 110f).coerceIn(0f, 1f)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("上一首", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(prevTitle, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 40.dp))
                }
            }
            if (swipeOffsetY < -12f && nextTitle.isNotBlank()) {
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                        .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 30.dp).height(64.dp)
                        .alpha((-swipeOffsetY / 110f).coerceIn(0f, 1f)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("下一首", color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(nextTitle, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 40.dp))
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth().height(coverHeight - 18.dp).pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { swipeSettling = false },
                        onDragEnd = {
                            if (swipeOffsetY < -110f) engine.next()
                            else if (swipeOffsetY > 110f) engine.previous()
                            swipeSettling = true
                        },
                        onDragCancel = { swipeSettling = true },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            swipeOffsetY = (swipeOffsetY + dragAmount).coerceIn(-280f, 280f)
                        }
                    )
                }
            )
            Column(modifier = Modifier.fillMaxSize().offset { androidx.compose.ui.unit.IntOffset(0, swipeOffsetY.toInt()) }) {
                Spacer(Modifier.height(coverHeight - 18.dp))
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 30.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            engine.currentTitle.ifBlank { "未在播放" },
                            color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 23.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).combinedClickable(onClick = {}, onLongClick = { copyTitle() })
                        )
                        Row(modifier = Modifier.offset(x = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { showMoreSheet = true }, modifier = Modifier.size(42.dp)) {
                                Icon(Icons.Filled.Menu, contentDescription = "更多", tint = Color.White, modifier = Modifier.size(27.dp))
                            }
                            IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.size(42.dp)) {
                                Icon(Icons.Filled.QueueMusic, contentDescription = "播放列表", tint = Color.White, modifier = Modifier.size(27.dp))
                            }
                            IconButton(onClick = { engine.toggle() }, modifier = Modifier.size(42.dp)) {
                                Icon(
                                    if (engine.playing) Icons.Filled.Close else Icons.Filled.PlayArrow,
                                    contentDescription = if (engine.playing) "暂停" else "播放",
                                    tint = Color.White, modifier = Modifier.size(27.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            engine.currentArtist, color = Color.White.copy(alpha = 0.62f), fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(18.dp))
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) "取消收藏" else "收藏",
                            tint = if (isFavorite) Color(0xFFE5484D) else Color.White.copy(alpha = 0.62f),
                            modifier = Modifier.size(17.dp).clickable { onToggleFavorite() }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            engine.currentAlbum.ifBlank { engine.currentTitle },
                            color = Color.White.copy(alpha = 0.62f), fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 14.dp)) {
                        when {
                            lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color.White)
                            }
                            lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("暂无歌词", color = Color.White.copy(alpha = 0.55f), fontSize = 16.sp)
                            }
                            else -> {
                                val lyricSongKey = listOf(currentQueueItem?.source.orEmpty(), currentQueueItem?.extraId.orEmpty(), songId?.toString().orEmpty(), qqMid, engine.currentTitle).joinToString("|")
                                LyricKtLyricsView(
                                    lyrics = lyrics,
                                    songKey = lyricSongKey,
                                    positionMs = engine.positionMs + 80,
                                    playing = engine.playing,
                                    mainTextSizeSp = 23f,
                                    focusCenterPx = null,
                                    onSeek = { if (lyricSelectMode) toggleLyricSelect(it) else engine.seekTo(it) },
                                    lyricAlign = lyricAlign,
                                    fontScale = lyricFontScale,
                                    mainMode = lyricMainMode,
                                    onLongPressLine = { startLyricSelect(it) },
                                selectedBegins = if (lyricSelectMode) lyricSelected.mapNotNull { lyrics.getOrNull(it)?.timeMs }.toSet() else emptySet()
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth().height(64.dp).align(Alignment.BottomCenter).background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.55f to baseColor.copy(alpha = 0.72f),
                                    1f to baseColor
                                )
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.Transparent, shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { showQualitySheet = true }
                        ) {
                            Text(
                                engine.qualityLabel.ifBlank { "音质" },
                                color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = Color.Transparent, shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Text(
                                platformLabel(currentQueueItem?.source.orEmpty()),
                                color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AppleMusicProgress(
                        flow = true, progress = progress, dragging = dragging, translucent = true,
                        onDrag = {
                            dragging = true
                            dragFraction = it
                        },
                        onFinished = {
                            if (engine.durationMs > 0) engine.seekTo((dragFraction * engine.durationMs).toLong())
                            dragging = false
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }

    @Composable
    fun PosterPlayerLayout() {
        var posterDragging by remember { mutableStateOf(false) }
        var posterSettleTarget by remember { mutableStateOf<Float?>(null) }
        val posterAnim = remember { Animatable(if (showLyrics) 1f else 0f) }
        val posterScope = rememberCoroutineScope()
        val showMainPage by remember { derivedStateOf { posterAnim.value < 1f } }
        val showLyricsPage by remember { derivedStateOf { posterAnim.value > 0f } }
        LaunchedEffect(posterSettleTarget) {
            val target = posterSettleTarget ?: return@LaunchedEffect
            posterAnim.animateTo(target, spring(dampingRatio = 0.9f, stiffness = 380f))
            posterSettleTarget = null
        }
        LaunchedEffect(showLyrics) {
            if (!posterDragging) {
                posterSettleTarget = if (showLyrics) 1f else 0f
            }
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                var totalX = 0f
                var startProgress = 0f
                var startInLyrics = false
                var dragValid = false
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        totalX = 0f
                        startProgress = posterAnim.value
                        startInLyrics = showLyrics
                        dragValid = startInLyrics || offset.y < size.height * 0.82f
                        if (dragValid) {
                            posterDragging = true
                            posterSettleTarget = null
                        }
                    },
                    onDragEnd = {
                        if (dragValid) {
                            posterDragging = false
                            val goLyrics = if (startInLyrics) {
                                !(totalX > 90f || posterAnim.value < 0.75f)
                            } else {
                                totalX < -90f || posterAnim.value > 0.25f
                            }
                            if (goLyrics != showLyrics) {
                                showLyrics = goLyrics
                            } else {
                                posterSettleTarget = if (goLyrics) 1f else 0f
                            }
                        }
                        dragValid = false
                    },
                    onDragCancel = {
                        if (dragValid) {
                            posterDragging = false
                            posterSettleTarget = if (showLyrics) 1f else 0f
                        }
                        dragValid = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (dragValid && size.width > 0) {
                            change.consume()
                            totalX += dragAmount
                            val target = (startProgress - totalX / size.width.toFloat()).coerceIn(0f, 1f)
                            posterScope.launch { posterAnim.snapTo(target) }
                        }
                    }
                )
            }
        ) {
            val pageWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.toPx() }
            if (showMainPage) {
                Box(
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        translationX = -posterAnim.value * pageWidthPx
                    }
                ) { PosterMainLayout() }
            }
            if (showLyricsPage) {
                Box(
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        translationX = (1f - posterAnim.value) * pageWidthPx
                    }
                ) { PosterFullLyricsLayout() }
            }
        }
    }

    @Composable
    fun Md3PlayerLayout() {
        val accent by animateColorAsState(
            lerp(coverPalette.vibrant, Color.White, 0.52f), tween(700), label = "md3-accent"
        )
        val onAccent = lerp(coverPalette.vibrant, Color.Black, 0.78f)
        val tonal = Color.White.copy(alpha = 0.10f)
        val progress = if (dragging) dragFraction
            else if (engine.durationMs > 0) (engine.positionMs.toFloat() / engine.durationMs).coerceIn(0f, 1f)
            else 0f

        @Composable
        fun Md3BottomPill() {
            Surface(color = Color.White.copy(alpha = 0.08f), shape = CircleShape) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(onClick = { showLyrics = !showLyrics }, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Filled.Lyrics, contentDescription = "歌词",
                            tint = if (showLyrics) accent else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    IconButton(onClick = { showTimerSheet = true }, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Outlined.Timer, contentDescription = "定时",
                            tint = if (engine.sleepTimerEndMs > 0L) accent else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    IconButton(onClick = { showSpeedSheet = true }, modifier = Modifier.size(44.dp)) {
                        if (engine.playbackSpeed != 1f) {
                            Text(
                                "${engine.playbackSpeed}x".replace(".0x", "x"),
                                color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                Icons.Outlined.Speed, contentDescription = "倍速",
                                tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.size(44.dp)) {
                        Icon(
                            Icons.Filled.QueueMusic, contentDescription = "播放队列",
                            tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(
                start = 24.dp, end = 24.dp,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 44.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 14.dp
            )
        ) {
            val largeCover = minOf(maxWidth, (maxHeight - 352.dp).coerceAtLeast(170.dp))
            val coverTop = ((maxHeight - 352.dp - largeCover) / 2).coerceAtLeast(0.dp)
            if (morph > 0.01f) {
                Column(
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = morph }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 64.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                engine.currentTitle.ifBlank { "未在播放" },
                                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { copyTitle() })
                            )
                            Text(
                                engine.currentArtist, color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onToggleFavorite() }) {
                            Icon(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "收藏",
                                tint = if (isFavorite) Color(0xFFE5484D) else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(onClick = { showMoreSheet = true }) {
                            Icon(
                                Icons.Filled.MoreVert, contentDescription = "更多",
                                tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 20.dp)) {
                        when {
                            lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = accent)
                            }
                            lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("暂无歌词", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                            }
                            else -> {
                                val lyricSongKey = listOf(currentQueueItem?.source.orEmpty(), currentQueueItem?.extraId.orEmpty(), songId?.toString().orEmpty(), qqMid, engine.currentTitle).joinToString("|")
                                LyricKtLyricsView(
                                    lyrics = lyrics,
                                    songKey = lyricSongKey,
                                    positionMs = engine.positionMs + 80,
                                    playing = engine.playing,
                                    mainTextSizeSp = 27f,
                                    focusCenterPx = null,
                                    onSeek = { if (lyricSelectMode) toggleLyricSelect(it) else engine.seekTo(it) },
                                    lyricAlign = lyricAlign,
                                    fontScale = lyricFontScale,
                                    mainMode = lyricMainMode,
                                    onLongPressLine = { startLyricSelect(it) },
                                selectedBegins = if (lyricSelectMode) lyricSelected.mapNotNull { lyrics.getOrNull(it)?.timeMs }.toSet() else emptySet()
                                )
                            }
                        }
                    }
                }
            }
            if (morph < 0.99f) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .offset(y = coverTop + largeCover + 22.dp)
                    .graphicsLayer { alpha = 1f - morph }
            ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    engine.currentTitle.ifBlank { "未在播放" },
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).combinedClickable(onClick = {}, onLongClick = { copyTitle() })
                )
                IconButton(onClick = { onToggleFavorite() }) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "收藏",
                        tint = if (isFavorite) Color(0xFFE5484D) else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(25.dp)
                    )
                }
                IconButton(onClick = { showMoreSheet = true }) {
                    Icon(
                        Icons.Filled.MoreVert, contentDescription = "更多",
                        tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(25.dp)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = accent.copy(alpha = 0.85f), shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.clickable { showQualitySheet = true }
                ) {
                    Text(
                        engine.qualityLabel.ifBlank { "音质" },
                        color = onAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    listOf(engine.currentArtist, engine.currentAlbum).filter { it.isNotBlank() }.joinToString(" - "),
                    color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(16.dp))
            val waveAmp by animateFloatAsState(
                if (engine.playing && !dragging) 1f else 0f, tween(450), label = "md3-wave-amp"
            )
            val waveTransition = rememberInfiniteTransition(label = "md3-wave")
            val wavePhase by waveTransition.animateFloat(
                initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                label = "md3-wave-phase"
            )
            Canvas(
                modifier = Modifier.fillMaxWidth().height(30.dp)
                    .pointerInput(engine.durationMs) {
                        fun frac(x: Float) = (x / size.width).coerceIn(0f, 1f)
                        detectDragGestures(
                            onDragStart = { offset ->
                                dragging = true
                                dragFraction = frac(offset.x)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                dragFraction = frac(change.position.x)
                            },
                            onDragEnd = {
                                if (engine.durationMs > 0) engine.seekTo((dragFraction * engine.durationMs).toLong())
                                dragging = false
                            },
                            onDragCancel = { dragging = false }
                        )
                    }
            ) {
                val cy = size.height / 2f
                val activeX = (size.width * progress).coerceIn(2f, size.width - 2f)
                val ampPx = 3.2.dp.toPx() * waveAmp
                val waveLenPx = 17.dp.toPx()
                if (activeX < size.width - 10.dp.toPx()) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(activeX + 9.dp.toPx(), cy),
                        end = Offset(size.width, cy),
                        strokeWidth = 3.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
                val path = androidx.compose.ui.graphics.Path()
                var x = 0f
                while (x <= activeX) {
                    val y = cy + ampPx * kotlin.math.sin((x / waveLenPx) * 2f * Math.PI.toFloat() - wavePhase)
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += 3f
                }
                drawPath(
                    path, color = accent,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(activeX - 2.dp.toPx(), cy - 8.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(4.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    formatClock(if (dragging) (dragFraction * engine.durationMs).toLong() else engine.positionMs),
                    color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (engine.durationMs > 0) formatClock(engine.durationMs) else "--:--",
                    color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(18.dp))
                        .background(if (engine.shuffle) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable {
                            engine.shuffle = !engine.shuffle
                            if (engine.shuffle) engine.repeatOne = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Shuffle, contentDescription = "随机播放",
                        tint = if (engine.shuffle) accent else Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Box(
                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(24.dp)).background(tonal)
                        .clickable { engine.previous() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "上一首", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                val playMorph by animateFloatAsState(
                    if (engine.playing) 1f else 0f,
                    spring(dampingRatio = 0.72f, stiffness = 320f), label = "md3-play-morph"
                )
                val playShape = remember(playMorph) {
                    object : androidx.compose.ui.graphics.Shape {
                        override fun createOutline(
                            size: androidx.compose.ui.geometry.Size,
                            layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                            density: androidx.compose.ui.unit.Density
                        ): androidx.compose.ui.graphics.Outline {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val path = androidx.compose.ui.graphics.Path()
                            val steps = 160
                            for (i in 0..steps) {
                                val theta = (i.toFloat() / steps) * 2f * Math.PI.toFloat()
                                val cosT = kotlin.math.cos(theta)
                                val sinT = kotlin.math.sin(theta)
                                val flower = 0.94f + 0.055f * kotlin.math.cos(9f * theta)
                                val p = 4.6f
                                val squircle = (Math.pow(
                                    Math.pow(kotlin.math.abs(cosT).toDouble(), p.toDouble()) +
                                        Math.pow(kotlin.math.abs(sinT).toDouble(), p.toDouble()),
                                    -1.0 / p
                                ) * 0.98).toFloat()
                                val r = (flower + (squircle - flower) * playMorph) * cx
                                val px = cx + r * cosT
                                val py = cy + r * sinT
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            path.close()
                            return androidx.compose.ui.graphics.Outline.Generic(path)
                        }
                    }
                }
                Box(
                    modifier = Modifier.size(78.dp).clip(playShape).background(accent)
                        .clickable { engine.toggle() },
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = engine.playing,
                        transitionSpec = {
                            (scaleIn(tween(200), initialScale = 0.7f) + fadeIn(tween(160))) togetherWith
                                (scaleOut(tween(200), targetScale = 1.15f) + fadeOut(tween(140)))
                        },
                        label = "md3-play-icon"
                    ) { playing ->
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) "暂停" else "播放",
                            tint = onAccent, modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(24.dp)).background(tonal)
                        .clickable { engine.next() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "下一首", tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Box(
                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(18.dp))
                        .background(if (engine.repeatOne) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable {
                            engine.repeatOne = !engine.repeatOne
                            if (engine.repeatOne) engine.shuffle = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (engine.repeatOne) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "循环播放",
                        tint = if (engine.repeatOne) accent else Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                when {
                    engine.repeatOne -> "单曲循环"
                    engine.shuffle -> "随机播放"
                    else -> "顺序播放"
                },
                color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Md3BottomPill() }
            }
            }
            var coverSwipeX by remember { mutableFloatStateOf(0f) }
            if (!tileStyle || morph > 0.01f) Surface(
                shape = RoundedCornerShape(28.dp + (12.dp - 28.dp) * morph),
                modifier = Modifier
                    .offset(
                        x = (maxWidth - largeCover) / 2 * (1f - morph),
                        y = coverTop * (1f - morph)
                    )
                    .size(largeCover + (52.dp - largeCover) * morph)
                    .clickable { showLyrics = !showLyrics }
                    .pointerInput(showLyrics) {
                        detectHorizontalDragGestures(
                            onDragStart = { coverSwipeX = 0f },
                            onHorizontalDrag = { change, amount ->
                                change.consume()
                                coverSwipeX += amount
                            },
                            onDragEnd = {
                                if (!showLyrics && coverSwipeX < -80f) showLyrics = true
                                else if (showLyrics && coverSwipeX > 80f) showLyrics = false
                            }
                        )
                    }
            ) {
                PlayerCover(Modifier.fillMaxSize())
            }
        }
    }

    @Composable
    fun LandscapeLyricsLayout() {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val geom = landscapeGeom(
                maxWidth, maxHeight,
                WindowInsets.displayCutout.asPaddingValues()
                    .calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                WindowInsets.displayCutout.asPaddingValues()
                    .calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            )
            val progress = if (dragging) dragFraction
                else if (engine.durationMs > 0) (engine.positionMs.toFloat() / engine.durationMs).coerceIn(0f, 1f)
                else 0f
            Surface(
                shape = RoundedCornerShape(16.dp), shadowElevation = 8.dp,
                modifier = Modifier.offset(x = geom.compactCoverX, y = geom.compactCoverY)
                    .size(geom.compactCoverSize)
                    .clickable { showLyrics = false }
            ) {
                CoverImage(engine.currentCover, Modifier.fillMaxSize())
            }
            Column(
                modifier = Modifier
                    .offset(
                        x = geom.compactCoverX + geom.compactCoverSize + 12.dp,
                        y = geom.compactCoverY + (geom.compactCoverSize - 48.dp) / 2
                    )
                    .width((geom.leftPaneWidth - geom.compactCoverSize - 12.dp).coerceAtLeast(60.dp))
                    .height(48.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    engine.currentTitle.ifBlank { "未在播放" },
                    color = playerTitleColor, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { copyTitle() })
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    engine.currentArtist, color = playerSubColor, fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            val leftCtrlTop = geom.compactCoverY + geom.compactCoverSize + 8.dp
            val leftCtrlHeight = (geom.usableBottom - leftCtrlTop).coerceAtLeast(100.dp)
            val clScale = (leftCtrlHeight.value / 190f).coerceIn(0.60f, 0.88f)
            Column(
                modifier = Modifier.offset(x = geom.leftPaneX, y = leftCtrlTop)
                    .size(geom.leftPaneWidth, leftCtrlHeight)
            ) {
                AppleMusicProgress(
                    flow = flow, progress = progress, dragging = dragging,
                    onDrag = { dragging = true; dragFraction = it },
                    onFinished = {
                        if (engine.durationMs > 0) engine.seekTo((dragFraction * engine.durationMs).toLong())
                        dragging = false
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height((20.dp * clScale.coerceAtLeast(0.84f)).coerceAtLeast(18.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(formatClock(if (dragging) (dragFraction * engine.durationMs).toLong() else engine.positionMs), color = playerSubColor, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text(formatClock(engine.durationMs), color = playerSubColor, fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth().height((58.dp * clScale).coerceIn(46.dp, 64.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { engine.previous() }, modifier = Modifier.size(52.dp)) {
                        Icon(painterResource(R.drawable.ic_player_previous), contentDescription = "上一首", tint = playerIconColor, modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = { engine.toggle() }, modifier = Modifier.size(60.dp)) {
                        Icon(
                            painterResource(if (engine.playing) R.drawable.ic_player_pause else R.drawable.ic_player_play),
                            contentDescription = if (engine.playing) "暂停" else "播放",
                            tint = playerIconColor, modifier = Modifier.size(48.dp)
                        )
                    }
                    IconButton(onClick = { engine.next() }, modifier = Modifier.size(52.dp)) {
                        Icon(painterResource(R.drawable.ic_player_next), contentDescription = "下一首", tint = playerIconColor, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.weight(0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth().height((42.dp * clScale).coerceIn(34.dp, 46.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showLyrics = false }) {
                        Icon(Icons.Filled.Album, contentDescription = "查看封面", tint = playerIconColor, modifier = Modifier.size(26.dp))
                    }
                    IconButton(onClick = { cyclePlayMode() }) {
                        Icon(
                            when {
                                engine.repeatOne -> Icons.Filled.RepeatOne
                                engine.shuffle -> Icons.Filled.Shuffle
                                else -> Icons.Filled.Repeat
                            },
                            contentDescription = "播放模式",
                            tint = if (engine.shuffle || engine.repeatOne) playerIconColor else playerIconDimColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(onClick = { showQueue = !showQueue }) {
                        Icon(Icons.Filled.QueueMusic, contentDescription = "播放队列", tint = if (showQueue) playerIconColor else playerIconDimColor, modifier = Modifier.size(26.dp))
                    }
                }
            }
            Box(
                modifier = Modifier.offset(x = geom.rightPaneX, y = geom.usableTop)
                    .size(geom.rightPaneWidth, geom.usableHeight)
                    .padding(horizontal = 10.dp)
                    .alpha(if (showQueue) 0f else 1f)
            ) {
                when {
                    lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = if (flow) Color.White else VinylOrange)
                    }
                    lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(if (songId == null && qqMid.isBlank() && currentQueueItem?.source !in listOf("bilibili", "kugou", "kuwo", "soda")) "本地歌曲暂无歌词" else "暂无歌词", color = playerSubColor, fontSize = 16.sp)
                    }
                    else -> {
                        val lyricSongKey = listOf(currentQueueItem?.source.orEmpty(), currentQueueItem?.extraId.orEmpty(), songId?.toString().orEmpty(), qqMid, engine.currentTitle).joinToString("|")
                        val lyricDensity = androidx.compose.ui.platform.LocalDensity.current
                        val focusCenterPx = with(lyricDensity) { (geom.usableHeight / 2).toPx() }
                        LyricKtLyricsView(
                            lyrics = lyrics,
                            songKey = lyricSongKey,
                            positionMs = engine.positionMs + 80,
                            playing = engine.playing,
                            mainTextSizeSp = 25f,
                            focusCenterPx = focusCenterPx,
                            onSeek = { if (lyricSelectMode) toggleLyricSelect(it) else engine.seekTo(it) },
                            lyricAlign = lyricAlign,
                            fontScale = lyricFontScale,
                            mainMode = lyricMainMode,
                            onLongPressLine = { startLyricSelect(it) },
                                selectedBegins = if (lyricSelectMode) lyricSelected.mapNotNull { lyrics.getOrNull(it)?.timeMs }.toSet() else emptySet()
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun LandscapePlayerLayout() {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val geom = landscapeGeom(
                maxWidth, maxHeight,
                WindowInsets.displayCutout.asPaddingValues()
                    .calculateLeftPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                WindowInsets.displayCutout.asPaddingValues()
                    .calculateRightPadding(androidx.compose.ui.unit.LayoutDirection.Ltr),
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            )
            val scale = geom.controlsScale
            val progress = if (dragging) dragFraction
                else if (engine.durationMs > 0) (engine.positionMs.toFloat() / engine.durationMs).coerceIn(0f, 1f)
                else 0f
            Surface(
                shape = RoundedCornerShape(24.dp), shadowElevation = 10.dp,
                modifier = Modifier.offset(x = geom.heroCoverX, y = geom.heroCoverY)
                    .size(geom.heroCoverSize)
                    .graphicsLayer(scaleX = pauseScale, scaleY = pauseScale)
                    .clickable { if (showQueue) showQueue = false else showLyrics = true }
            ) {
                PlayerCover(Modifier.fillMaxSize())
            }
            if (!showQueue) Row(
                modifier = Modifier.offset(x = geom.rightPaneX, y = geom.controlStackTop + 12.dp)
                    .size(geom.rightPaneWidth, 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        engine.currentTitle.ifBlank { "未在播放" },
                        color = playerTitleColor, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.combinedClickable(onClick = {}, onLongClick = { copyTitle() })
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        engine.currentArtist, color = playerSubColor, fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                CircleAction(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (isFavorite) "取消收藏" else "收藏",
                    tint = if (isFavorite) Color(0xFFE5484D) else playerIconColor
                ) { onToggleFavorite() }
                Spacer(Modifier.width(8.dp))
                MoreMenu()
            }
            if (!showQueue) Column(
                modifier = Modifier
                    .offset(x = geom.rightPaneX, y = geom.controlStackTop + 68.dp)
                    .size(geom.rightPaneWidth, (geom.controlStackHeight - 56.dp).coerceAtLeast(110.dp))
            ) {
                AppleMusicProgress(
                    flow = flow, progress = progress, dragging = dragging,
                    onDrag = { dragging = true; dragFraction = it },
                    onFinished = {
                        if (engine.durationMs > 0) engine.seekTo((dragFraction * engine.durationMs).toLong())
                        dragging = false
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .height((26.dp * scale.coerceAtLeast(0.88f)).coerceAtLeast(24.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(formatClock(if (dragging) (dragFraction * engine.durationMs).toLong() else engine.positionMs), color = playerSubColor, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Surface(
                        color = if (flow) Color.White.copy(alpha = 0.18f) else ChipBg, shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { showQualitySheet = true }
                    ) {
                        Text(
                            engine.qualityLabel.ifBlank { "音质" },
                            color = if (flow) Color.White.copy(alpha = 0.85f) else Muted, fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(formatClock(engine.durationMs), color = playerSubColor, fontSize = 12.sp)
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth().height((74.dp * scale).coerceIn(54.dp, 82.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { engine.previous() }, modifier = Modifier.size(64.dp)) {
                        Icon(painterResource(R.drawable.ic_player_previous), contentDescription = "上一首", tint = playerIconColor, modifier = Modifier.size((40.dp * scale).coerceIn(32.dp, 44.dp)))
                    }
                    IconButton(onClick = { engine.toggle() }, modifier = Modifier.size(76.dp)) {
                        Icon(
                            painterResource(if (engine.playing) R.drawable.ic_player_pause else R.drawable.ic_player_play),
                            contentDescription = if (engine.playing) "暂停" else "播放",
                            tint = playerIconColor, modifier = Modifier.size((56.dp * scale).coerceIn(44.dp, 60.dp))
                        )
                    }
                    IconButton(onClick = { engine.next() }, modifier = Modifier.size(64.dp)) {
                        Icon(painterResource(R.drawable.ic_player_next), contentDescription = "下一首", tint = playerIconColor, modifier = Modifier.size((40.dp * scale).coerceIn(32.dp, 44.dp)))
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth().height((46.dp * scale).coerceIn(36.dp, 50.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showQueue = false; showLyrics = true }, modifier = Modifier.size((44.dp * scale).coerceIn(34.dp, 48.dp))) {
                        Icon(
                            Icons.Filled.FormatQuote,
                            contentDescription = "查看歌词",
                            tint = playerIconDimColor, modifier = Modifier.size((28.dp * scale).coerceIn(22.dp, 31.dp))
                        )
                    }
                    IconButton(onClick = { cyclePlayMode() }, modifier = Modifier.size((44.dp * scale).coerceIn(34.dp, 48.dp))) {
                        Icon(
                            when {
                                engine.repeatOne -> Icons.Filled.RepeatOne
                                engine.shuffle -> Icons.Filled.Shuffle
                                else -> Icons.Filled.Repeat
                            },
                            contentDescription = when {
                                engine.repeatOne -> "单曲循环"
                                engine.shuffle -> "随机播放"
                                else -> "顺序播放"
                            },
                            tint = if (engine.shuffle || engine.repeatOne) playerIconColor else playerIconDimColor,
                            modifier = Modifier.size((28.dp * scale).coerceIn(22.dp, 31.dp))
                        )
                    }
                    IconButton(onClick = { showLyrics = false; showQueue = !showQueue }, modifier = Modifier.size((44.dp * scale).coerceIn(34.dp, 48.dp))) {
                        Icon(
                            Icons.Filled.QueueMusic, contentDescription = "播放队列",
                            tint = if (showQueue) playerIconColor else playerIconDimColor,
                            modifier = Modifier.size((28.dp * scale).coerceIn(22.dp, 31.dp))
                        )
                    }
                }
            }
        }
    }

    val tileWallAlphaState = animateFloatAsState(
        if (tileStyle && tileWallActive) 1f else 0f,
        tween(650, easing = FastOutSlowInEasing),
        label = "tile-wall-alpha"
    )
    val tileWallAlpha by tileWallAlphaState
    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                if (md3Style || posterStyle || (tileStyle && tileWallActive)) Brush.verticalGradient(
                    listOf(coverPalette.vibrant.copy(alpha = expansion), coverPalette.vibrant.copy(alpha = expansion))
                )
                else if (flow) Brush.verticalGradient(
                    listOf((if (flowTone != "dark") Color(0xFFF4F6FB) else Color(0xFF101216)).copy(alpha = expansion), (if (flowTone != "dark") Color(0xFFF4F6FB) else Color(0xFF101216)).copy(alpha = expansion))
                )
                else Brush.verticalGradient(
                    listOf(ChipBg.copy(alpha = expansion), Paper.copy(alpha = expansion), CardBg.copy(alpha = expansion))
                )
            )
        ) {
            if (tileStyle && (tileWallActive || tileWallAlpha > 0.01f)) {
                TileCoverWall(
                    engine,
                    enabled = !showLyrics && !showQueue && expansion > 0.95f,
                    wallActive = tileWallActive,
                    panXState = tilePanXState,
                    panYState = tilePanYState,
                    interactTick = tileInteractTick,
                    externalDragging = tileExternalDragging,
                    onIdleReturn = { tileWallActive = false },
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = expansion * tileWallAlphaState.value }
                )
            }
            if (flow && !posterStyle && !md3Style && (!tileStyle || tileWallAlpha < 0.99f)) {
                FlowCoverBackground(
                    coverUrl = engine.currentCover,
                    playing = engine.playing,
                    active = active,
                    lightTone = flowTone != "dark",
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = expansion * if (tileStyle) 1f - tileWallAlphaState.value else 1f }
                )
            }
            val playerStatusPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val playerNavPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val handleDensity = androidx.compose.ui.platform.LocalDensity.current
            val handleScreenHeightPx = with(handleDensity) {
                androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx()
            }
            Box(
                modifier = Modifier.align(Alignment.TopCenter)
                    .padding(top = playerStatusPadding + 6.dp)
                    .size(width = 180.dp, height = 36.dp)
                    .alpha(if (posterStyle) 0f else expansion)
                    .zIndex(5f)
                    .pointerInput(Unit) {
                        var totalY = 0f
                        var lastTime = 0L
                        var velocityY = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                totalY = 0f
                                velocityY = 0f
                                lastTime = System.nanoTime()
                            },
                            onDragEnd = { onHandleRelease(velocityY) },
                            onDragCancel = { onHandleRelease(0f) },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                totalY += dragAmount
                                val now = System.nanoTime()
                                val dt = (now - lastTime) / 1e9f
                                if (dt > 0.001f) {
                                    velocityY = velocityY * 0.6f + (dragAmount / dt) * 0.4f
                                }
                                lastTime = now
                                onHandleDrag(
                                    (1f - totalY.coerceAtLeast(0f) / (handleScreenHeightPx * 0.72f))
                                        .coerceIn(0f, 1f)
                                )
                            }
                        )
                    },
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier.size(width = 46.dp, height = 5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (flow) Color.White.copy(alpha = 0.85f) else Muted.copy(alpha = 0.45f))
                )
            }
            val playerLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
                android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val posterPortrait = (posterStyle || md3Style) && !playerLandscape
            Column(
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer { alpha = chromeAlpha }
                    .then(if (chromeAlpha < 1f) Modifier.blur(((1f - chromeAlpha) * 14f).dp) else Modifier)
                    .padding(
                        start = if (playerLandscape || posterPortrait) 0.dp else 24.dp,
                        end = if (playerLandscape || posterPortrait) 0.dp else 24.dp,
                        top = if (playerLandscape || posterPortrait) 0.dp else playerStatusPadding + 14.dp,
                        bottom = if (playerLandscape) 0.dp else if (posterPortrait) playerNavPadding + 12.dp else playerNavPadding + 14.dp
                    )
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isLandscape = maxWidth > maxHeight
                    if (isLandscape) {
                        AnimatedContent(
                            targetState = showLyrics,
                            transitionSpec = {
                                (fadeIn(tween(320)) + slideInHorizontally(tween(360)) { if (targetState) it / 6 else -it / 6 } + scaleIn(tween(360), initialScale = 0.97f)) togetherWith
                                    (fadeOut(tween(240)) + slideOutHorizontally(tween(300)) { if (targetState) -it / 8 else it / 8 } + scaleOut(tween(300), targetScale = 0.98f))
                            },
                            label = "landscape-lyrics-switch",
                            modifier = Modifier.fillMaxSize()
                        ) { lyricsMode ->
                            if (lyricsMode) LandscapeLyricsLayout() else LandscapePlayerLayout()
                        }
                    } else if (posterStyle) {
                        PosterPlayerLayout()
                    } else if (md3Style) {
                        Md3PlayerLayout()
                    } else {
                    val largeCoverSize = minOf(maxWidth, (maxHeight - 312.dp).coerceAtLeast(180.dp))
                    val coverTop = (maxHeight - 334.dp - largeCoverSize).coerceAtLeast(8.dp)
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val morphScale = (56f / largeCoverSize.value) * morph + (1f - morph)
                    val pauseFactor = 1f - (1f - pauseScale) * (1f - morph)
                    val coverScale = morphScale * pauseFactor
                    val pauseCenterOffset = with(density) {
                        (largeCoverSize.toPx() * morphScale * (1f - pauseFactor) / 2f)
                    }
                    val coverTranslationX = pauseCenterOffset
                    val coverTranslationY = with(density) {
                        (coverTop * (1f - morph) + 6.dp * morph).toPx()
                    } + pauseCenterOffset

                    if (morph > 0.01f) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(start = 68.dp)
                                .offset(y = 8.dp)
                                .alpha(morph),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    engine.currentTitle.ifBlank { "未在播放" },
                                    color = playerTitleColor, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {},
                                        onLongClick = { copyTitle() }
                                    )
                                )
                                Text(
                                    engine.currentArtist,
                                    color = playerSubColor, fontSize = 13.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            CircleAction(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                if (isFavorite) "取消收藏" else "收藏",
                                tint = if (isFavorite) Color(0xFFE5484D) else playerIconColor
                            ) { onToggleFavorite() }
                            Spacer(Modifier.width(8.dp))
                            MoreMenu()
                        }

                        if (morph > 0.01f) Box(
                            modifier = Modifier.fillMaxSize()
                                .padding(top = 82.dp, bottom = lyricsBottomPadding)
                                .offset(y = (26 * (1f - morph)).dp)
                                .alpha(if (showQueue || queueBlend > 0.001f) 0f else morph)
                                .pointerInput(showLyrics, showQueue) {
                                    if (!showLyrics || showQueue) return@pointerInput
                                    awaitPointerEventScope {
                                        var downTime = 0L
                                        var downPos = Offset.Zero
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull() ?: continue
                                            when (event.type) {
                                                PointerEventType.Press -> {
                                                    downTime = change.uptimeMillis
                                                    downPos = change.position
                                                }
                                                PointerEventType.Release -> {
                                                    val dt = change.uptimeMillis - downTime
                                                    val dist = (change.position - downPos).getDistance()
                                                    if (dt in 1..350 && dist < 24f) {
                                                        lyricsControlsVisible = !lyricsControlsVisible
                                                        lyricsControlsTick++
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            when {
                                lyricsLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = if (flow) Color.White else VinylOrange)
                                }
                                lyrics.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(if (songId == null && qqMid.isBlank() && currentQueueItem?.source !in listOf("bilibili", "kugou", "kuwo", "soda")) "本地歌曲暂无歌词" else "暂无歌词", color = playerSubColor, fontSize = 16.sp)
                                }
                                else -> {
                                    val lyricSongKey = listOf(currentQueueItem?.source.orEmpty(), currentQueueItem?.extraId.orEmpty(), songId?.toString().orEmpty(), qqMid, engine.currentTitle).joinToString("|")
                                    LyricKtLyricsView(
                                        lyrics = lyrics,
                                        songKey = lyricSongKey,
                                        positionMs = engine.positionMs + 80,
                                        playing = engine.playing,
                                        mainTextSizeSp = 28f,
                                        focusCenterPx = null,
                                        onSeek = { if (lyricSelectMode) toggleLyricSelect(it) else if (showLyrics) engine.seekTo(it) },
                                        lyricAlign = lyricAlign,
                                        fontScale = lyricFontScale,
                                        mainMode = lyricMainMode,
                                        onLongPressLine = { startLyricSelect(it) },
                                selectedBegins = if (lyricSelectMode) lyricSelected.mapNotNull { lyrics.getOrNull(it)?.timeMs }.toSet() else emptySet()
                                    )
                                }
                            }
                        }
                    }

                    if (!(tileStyle && tileWallActive)) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .offset(y = coverTop + largeCoverSize + 36.dp)
                                .graphicsLayer { alpha = (1f - morph) * if (tileStyle) 1f - tileWallAlphaState.value else 1f },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    engine.currentTitle.ifBlank { "未在播放" },
                                    color = playerTitleColor, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.combinedClickable(
                                        onClick = {},
                                        onLongClick = { copyTitle() }
                                    )
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    engine.currentArtist,
                                    color = playerSubColor, fontSize = 15.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            CircleAction(
                                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                if (isFavorite) "取消收藏" else "收藏",
                                tint = if (isFavorite) Color(0xFFE5484D) else playerIconColor
                            ) { onToggleFavorite() }
                            Spacer(Modifier.width(8.dp))
                            MoreMenu()
                        }
                    }

                    if (!tileStyle || !tileWallActive || tileWallAlpha < 0.99f) Surface(
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = if (tileStyle && tileWallActive) 0.dp else 10.dp,
                        modifier = Modifier
                            .size(largeCoverSize)
                            .graphicsLayer {
                                val wallAlpha = if (tileStyle) tileWallAlphaState.value else 0f
                                scaleX = coverScale * if (tileStyle) 0.94f + 0.06f * (1f - wallAlpha) else 1f
                                scaleY = coverScale * if (tileStyle) 0.94f + 0.06f * (1f - wallAlpha) else 1f
                                translationX = coverTranslationX + if (tileStyle) with(density) { largeCoverSize.toPx() } * 0.03f * wallAlpha else 0f
                                translationY = coverTranslationY + if (tileStyle) with(density) { largeCoverSize.toPx() } * 0.03f * wallAlpha else 0f
                                transformOrigin = TransformOrigin(0f, 0f)
                                alpha = if (tileStyle) 1f - wallAlpha else 1f
                            }
                            .then(
                                if (tileStyle && !tileWallActive && !showLyrics && !showQueue) Modifier.pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { tileWallActive = true; tileExternalDragging = true },
                                        onDragEnd = { tileExternalDragging = false; tileInteractTick++ },
                                        onDragCancel = { tileExternalDragging = false; tileInteractTick++ },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            tilePanXState.floatValue += dragAmount.x
                                            tilePanYState.floatValue += dragAmount.y
                                        }
                                    )
                                } else Modifier
                            )
                            .then(if (tileStyle && tileWallActive) Modifier else Modifier.clickable { if (showQueue) showQueue = false else showLyrics = !showLyrics })
                    ) {
                        PlayerCover(Modifier.fillMaxSize())
                    }

                Column(modifier = Modifier.fillMaxWidth().height(236.dp).align(Alignment.BottomCenter)) {
                AnimatedVisibility(
                    visible = !showLyrics || lyricsControlsVisible,
                    enter = fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 3 },
                    exit = fadeOut(tween(260)) + slideOutVertically(tween(300)) { it / 3 }
                ) {
                    Column {
                Spacer(Modifier.height(8.dp))
                val progress = if (dragging) dragFraction
                    else if (engine.durationMs > 0) (engine.positionMs.toFloat() / engine.durationMs).coerceIn(0f, 1f)
                    else 0f
                AppleMusicProgress(
                    flow = flow,
                    progress = progress,
                    dragging = dragging,
                    onDrag = {
                        dragging = true
                        dragFraction = it
                    },
                    onFinished = {
                        if (engine.durationMs > 0) engine.seekTo((dragFraction * engine.durationMs).toLong())
                        dragging = false
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(formatClock(if (dragging) (dragFraction * engine.durationMs).toLong() else engine.positionMs), color = playerSubColor, fontSize = 12.sp)
                    Spacer(Modifier.weight(1f))
                    Surface(
                        color = if (flow) Color.White.copy(alpha = 0.18f) else ChipBg, shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { showQualitySheet = true }
                    ) {
                        Text(
                            engine.qualityLabel.ifBlank { "音质" },
                            color = if (flow) Color.White.copy(alpha = 0.85f) else Muted, fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(formatClock(engine.durationMs), color = playerSubColor, fontSize = 12.sp)
                }
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(onClick = { lyricsControlsTick++; engine.previous() }, modifier = Modifier.size(64.dp)) {
                        Icon(painterResource(R.drawable.ic_player_previous), contentDescription = "上一首", tint = playerIconColor, modifier = Modifier.size(44.dp))
                    }
                    val playScale by animateFloatAsState(if (engine.playing) 1f else 0.94f, spring(), label = "play-scale")
                    IconButton(
                        onClick = { lyricsControlsTick++; engine.toggle() },
                        modifier = Modifier.size(76.dp).graphicsLayer(scaleX = playScale, scaleY = playScale)
                    ) {
                        AnimatedContent(
                            targetState = engine.playing,
                            transitionSpec = {
                                (scaleIn(tween(180), initialScale = 0.72f) + fadeIn(tween(160))) togetherWith
                                    (scaleOut(tween(180), targetScale = 1.18f) + fadeOut(tween(140)))
                            },
                            label = "play-pause-icon"
                        ) { playing ->
                            Icon(
                                painterResource(if (playing) R.drawable.ic_player_pause else R.drawable.ic_player_play),
                                contentDescription = if (playing) "暂停" else "播放",
                                tint = playerIconColor, modifier = Modifier.size(56.dp)
                            )
                        }
                    }
                    IconButton(onClick = { lyricsControlsTick++; engine.next() }, modifier = Modifier.size(64.dp)) {
                        Icon(painterResource(R.drawable.ic_player_next), contentDescription = "下一首", tint = playerIconColor, modifier = Modifier.size(44.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { showQueue = false; showLyrics = !showLyrics }) {
                        Icon(
                            if (showLyrics) Icons.Filled.Album else Icons.Filled.FormatQuote,
                            contentDescription = if (showLyrics) "查看封面" else "查看歌词",
                            tint = if (showLyrics) playerIconColor else playerIconDimColor, modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { cyclePlayMode() }) {
                        Icon(
                            when {
                                engine.repeatOne -> Icons.Filled.RepeatOne
                                engine.shuffle -> Icons.Filled.Shuffle
                                else -> Icons.Filled.Repeat
                            },
                            contentDescription = when {
                                engine.repeatOne -> "单曲循环"
                                engine.shuffle -> "随机播放"
                                else -> "顺序播放"
                            },
                            tint = if (engine.shuffle || engine.repeatOne) playerIconColor else playerIconDimColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    IconButton(onClick = { showLyrics = false; showQueue = !showQueue }) {
                        Icon(
                            Icons.Filled.QueueMusic, contentDescription = "播放队列",
                            tint = if (showQueue) playerIconColor else playerIconDimColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

                    }
                }
                }
                    }
                }


            if (lyricSelectMode) {
                val shareScope = rememberCoroutineScope()
                val shareContext = LocalContext.current
                Surface(
                    color = Color(0xFF1B1B1D).copy(alpha = 0.94f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("已选 " + lyricSelected.size + " 句 · 最多 8 句",
                                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                                modifier = Modifier.weight(1f))
                            TextButton(onClick = { lyricSelectMode = false; lyricSelected = emptyList() }) {
                                Text("取消", color = Color.White)
                            }
                            Surface(
                                color = if (lyricSelected.isEmpty() || lyricGenerating) Color.White.copy(alpha = 0.16f) else VinylOrange,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable(enabled = lyricSelected.isNotEmpty() && !lyricGenerating) {
                                    lyricGenerating = true
                                    val sortedSelected = lyricSelected.sorted()
                                    val highlightIndex = sortedSelected.indexOf(lyricSelected.first()).coerceAtLeast(0)
                                    val lines = sortedSelected
                                        .mapNotNull { lyrics.getOrNull(it)?.text?.trim() }
                                        .filter { it.isNotBlank() }
                                    shareScope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            runCatching {
                                                buildLyricShareImage(
                                                    shareContext.applicationContext, lines,
                                                    engine.currentTitle, engine.currentArtist,
                                                    engine.currentCover, coverPalette,
                                                    flowTone != "dark", highlightIndex
                                                )
                                            }.getOrNull()
                                        }
                                        lyricGenerating = false
                                        if (file == null) onToast("分享图生成失败，请重试")
                                        else lyricShareFile = file
                                    }
                                }
                            ) {
                                Text(if (lyricGenerating) "生成中…" else "分享", color = Color.White,
                                    fontWeight = FontWeight.Bold, fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
                            }
                        }
                    }
                }
            }
            lyricShareFile?.let { shareFile ->
                LyricShareSheet(
                    file = shareFile,
                    title = engine.currentTitle,
                    artist = engine.currentArtist,
                    onDismiss = { lyricShareFile = null },
                    onToast = onToast
                )
            }
            if (showMoreSheet || showThemeSheet || showLyricSheet || showTimerSheet || showAddToSheet || showVocalSheet || showSourceSheet) {
                val moreSheetPage = when {
                    showThemeSheet -> "theme"
                    showLyricSheet -> "lyric"
                    showTimerSheet -> "timer"
                    showAddToSheet -> "add"
                    showVocalSheet -> "vocal"
                    showSourceSheet -> "source"
                    else -> "more"
                }
                ModalBottomSheet(
                    onDismissRequest = {
                        showMoreSheet = false; showThemeSheet = false; showLyricSheet = false
                        showTimerSheet = false; showAddToSheet = false; showVocalSheet = false; showSourceSheet = false
                    },
                    containerColor = Color(0xFF1B1B1D),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    tonalElevation = 0.dp,
                    dragHandle = null
                ) {
                    AnimatedContent(
                        targetState = moreSheetPage,
                        transitionSpec = {
                            if (targetState == "more") {
                                (slideInHorizontally(tween(300)) { -it } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(300)) { it } + fadeOut(tween(180)))
                            } else {
                                (slideInHorizontally(tween(300)) { it } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(300)) { -it } + fadeOut(tween(180)))
                            }
                        },
                        label = "more-sheet-page"
                    ) { page ->
                        when (page) {
                            "theme" -> {
                            Column(modifier = Modifier.padding(top = 18.dp, bottom = 26.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { showThemeSheet = false }) {
                                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                    Text("播放页主题", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { showThemeSheet = false; showMoreSheet = false }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    "选择播放详情页的整体布局，新增主题会自动出现在这里。",
                                    color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 22.dp)
                                )
                                Spacer(Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 22.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    listOf(
                                        Triple("classic", "经典", "theme_classic.jpg.b64"),
                                        Triple("poster", "海报", "theme_poster.jpg.b64"),
                                        Triple("md3", "MD3", "theme_md3.jpg.b64"),
                                        Triple("tile", "平铺封面", "")
                                    ).forEach { (value, label, asset) ->
                                        val selected = playerStyle == value
                                        val preview = remember(asset) {
                                            if (asset.isBlank()) null else runCatching {
                                                val text = context.assets.open(asset).bufferedReader().use { it.readText() }
                                                val bytes = android.util.Base64.decode(text, android.util.Base64.DEFAULT)
                                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                            }.getOrNull()
                                        }
                                        Column(
                                            modifier = Modifier.width(118.dp)
                                                .clickable {
                                                    playerStyle = value
                                                    playerPrefs.edit().putString("player_style", value).apply()
                                                    if (value == "classic") showLyrics = false
                                                }
                                        ) {
                                            Box(modifier = Modifier.fillMaxWidth().height(202.dp).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))) {
                                                if (preview != null) {
                                                    Image(
                                                        bitmap = preview,
                                                        contentDescription = label,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                if (asset.isBlank()) {
                                                    Column(Modifier.fillMaxSize()) { repeat(5) { r -> Row(Modifier.weight(1f)) { repeat(3) { c -> CoverImage(engine.queue.getOrNull((r * 3 + c) % maxOf(1, engine.queue.size))?.coverUrl ?: engine.currentCover, Modifier.weight(1f).fillMaxHeight()) } } } }
                                                }
                                                if (selected) {
                                                    Box(
                                                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                                                            .size(26.dp).clip(CircleShape).background(Color.White),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Filled.Check, contentDescription = "已选", tint = Color.Black, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                            Box(
                                                modifier = Modifier.fillMaxWidth().height(44.dp)
                                                    .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                                                    .background(Color(0xFF2C2C2E)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    label, color = Color.White, fontSize = 15.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            }
                            "lyric" -> {
                            Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("歌词显示", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { showLyricSheet = false; showMoreSheet = false }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                Spacer(Modifier.height(14.dp))
                                Text("歌词位置", color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(
                                        Triple("left", "居左", Icons.Outlined.FormatAlignLeft),
                                        Triple("center", "居中", Icons.Outlined.FormatAlignCenter),
                                        Triple("right", "居右", Icons.Outlined.FormatAlignRight)
                                    ).forEach { (value, label, icon) ->
                                        val selected = lyricAlign == value
                                        Surface(
                                            color = if (selected) Color(0xFF2C2C2E) else Color.Transparent,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f).clickable {
                                                lyricAlign = value
                                                playerPrefs.edit().putString("lyric_align", value).apply()
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 11.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(icon, contentDescription = null, tint = if (selected) VinylOrange else Muted, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(label, color = if (selected) Color.White else Color.White.copy(alpha = 0.62f), fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("歌词字号", color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    Text("${(lyricFontScale * 100).toInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Slider(
                                    value = lyricFontScale,
                                    onValueChange = { lyricFontScale = it },
                                    onValueChangeFinished = { playerPrefs.edit().putFloat("lyric_font_scale", lyricFontScale).apply() },
                                    valueRange = 0.7f..1.5f,
                                    steps = 15,
                                    colors = SliderDefaults.colors(thumbColor = VinylOrange, activeTrackColor = VinylOrange)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("主歌词", color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf("original" to "原文", "translation" to "翻译", "pronunciation" to "音译").forEach { (value, label) ->
                                        val selected = lyricMainMode == value
                                        Surface(
                                            color = if (selected) Color(0xFF2C2C2E) else Color.Transparent,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.weight(1f).clickable {
                                                lyricMainMode = value
                                                playerPrefs.edit().putString("lyric_main_mode", value).apply()
                                            }
                                        ) {
                                            Text(
                                                label,
                                                color = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                                                fontSize = 15.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                modifier = Modifier.padding(vertical = 11.dp),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                            }

                            }
                            "vocal" -> {
                            val appliedModel = VocalSeparation.appliedModel(context)
                            Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { showVocalSheet = false }) {
                                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                    Text("人声分离", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { showVocalSheet = false; showMoreSheet = false }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                if (appliedModel == null || !VocalSeparation.appliedRuntimeInstalled(context)) {
                                    Text(
                                        if (!VocalSeparation.appliedRuntimeInstalled(context))
                                            "还没有安装推理运行库。先到设置-模型下载运行库，再下载并应用模型，回来就能调节人声和伴奏。"
                                        else
                                            "还没有可用的人声分离模型。先到设置-模型下载并应用一个模型，回来就能调节人声和伴奏。",
                                        color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp, lineHeight = 21.sp
                                    )
                                    Spacer(Modifier.height(18.dp))
                                    Surface(
                                        color = VinylOrange, shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            showVocalSheet = false; showMoreSheet = false; onGoModels()
                                        }
                                    ) {
                                        Text(
                                            if (!VocalSeparation.appliedRuntimeInstalled(context)) "去安装运行库" else "去下载模型", color = Color.White, fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 14.dp)
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("开启人声分离", color = Color.White, fontSize = 16.sp)
                                            Text(
                                                "当前模型：${appliedModel.name}，本机处理不上传音频",
                                                color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp
                                            )
                                        }
                                        IosSwitch(checked = VocalSeparation.enabled) {
                                            VocalSeparation.setEnabled(context, it)
                                        }
                                    }
                                    Spacer(Modifier.height(18.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("人声", color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp, modifier = Modifier.weight(1f))
                                        Text("${(VocalSeparation.vocalGain * 100).roundToInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Slider(
                                        value = VocalSeparation.vocalGain,
                                        onValueChange = { VocalSeparation.setGains(context, it, VocalSeparation.accompGain) },
                                        valueRange = 0f..1.5f,
                                        colors = SliderDefaults.colors(thumbColor = VinylOrange, activeTrackColor = VinylOrange)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("伴奏", color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp, modifier = Modifier.weight(1f))
                                        Text("${(VocalSeparation.accompGain * 100).roundToInt()}%", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Slider(
                                        value = VocalSeparation.accompGain,
                                        onValueChange = { VocalSeparation.setGains(context, VocalSeparation.vocalGain, it) },
                                        valueRange = 0f..1.5f,
                                        colors = SliderDefaults.colors(thumbColor = VinylOrange, activeTrackColor = VinylOrange)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        listOf(
                                            Triple("原声", 1f, 1f),
                                            Triple("伴奏", 0f, 1f),
                                            Triple("清唱", 1f, 0f)
                                        ).forEach { (label, vocal, accomp) ->
                                            val selected = VocalSeparation.vocalGain == vocal && VocalSeparation.accompGain == accomp
                                            Surface(
                                                color = if (selected) Color(0xFF2C2C2E) else Color.Transparent,
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier.weight(1f).clickable {
                                                    VocalSeparation.setEnabled(context, true)
                                                    VocalSeparation.setGains(context, vocal, accomp)
                                                }
                                            ) {
                                                Text(
                                                    label,
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                                                    fontSize = 15.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 11.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (VocalSeparation.status.isNotBlank()) {
                                        Spacer(Modifier.height(12.dp))
                                        Text(VocalSeparation.status, color = Color(0xFFFF9F0A), fontSize = 13.sp, lineHeight = 19.sp)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        "开启后播放会先缓冲几秒做分离；跟不上时自动播放原声，不会卡歌。",
                                        color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, lineHeight = 18.sp
                                    )
                                }
                            }
                            }
                            "timer" -> {
                        var showCustomTimerDialog by remember { mutableStateOf(false) }
                        var timerNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                        LaunchedEffect(showTimerSheet) {
                            while (showTimerSheet) {
                                timerNowMs = System.currentTimeMillis()
                                delay(1000)
                            }
                        }
                        val timerRemaining = if (engine.sleepTimerEndMs > timerNowMs) ((engine.sleepTimerEndMs - timerNowMs + 59_999L) / 60_000L).toInt() else 0
                        var customMinutes by remember { mutableIntStateOf(if (engine.sleepTimerMinutes > 0) (((engine.sleepTimerRemainingMinutes() + 4) / 5) * 5).coerceIn(5, 180) else 30) }

                            Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("定时停止播放", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { showTimerSheet = false; showMoreSheet = false }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (engine.sleepTimerMinutes > 0) "剩余 $timerRemaining 分钟后停止播放" else "到时间后自动暂停播放",
                                    color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp
                                )
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { showCustomTimerDialog = true }.padding(vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(18.dp))
                                    Text("自定义", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                listOf(0, 15, 30, 45, 60, 90).forEach { minutes ->
                                    val selected = engine.sleepTimerMinutes == minutes
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            engine.setSleepTimer(minutes)
                                            onToast(if (minutes == 0) "已关闭定时停止" else "将在 $minutes 分钟后停止播放")
                                            showTimerSheet = false; showMoreSheet = false
                                        }.padding(vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.width(18.dp))
                                        Text(if (minutes == 0) "关闭" else "$minutes 分钟后", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                        if (selected) Icon(Icons.Filled.Check, contentDescription = "已选择", tint = VinylOrange)
                                    }
                                }
                                Spacer(Modifier.height(18.dp))
                            }

                        if (showCustomTimerDialog) {
                            ZyAlertDialog(
                                icon = Icons.Outlined.Timer,
                                title = "自定义定时",
                                confirmText = "确定",
                                dismissText = "取消",
                                onConfirm = {
                                    engine.setSleepTimer(customMinutes)
                                    onToast("将在 $customMinutes 分钟后停止播放")
                                    showCustomTimerDialog = false
                                    showTimerSheet = false; showMoreSheet = false
                                },
                                onDismissRequest = { showCustomTimerDialog = false }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    Surface(
                                        color = ChipBg,
                                        shape = CircleShape,
                                        modifier = Modifier.size(44.dp).clickable { customMinutes = (customMinutes - 5).coerceAtLeast(5) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("−", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(Modifier.width(22.dp))
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("$customMinutes", color = Ink, fontSize = 52.sp, fontWeight = FontWeight.Bold)
                                        Text("分钟后停止", color = Muted, fontSize = 13.sp)
                                    }
                                    Spacer(Modifier.width(22.dp))
                                    Surface(
                                        color = ChipBg,
                                        shape = CircleShape,
                                        modifier = Modifier.size(44.dp).clickable { customMinutes = (customMinutes + 5).coerceAtMost(180) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("+", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Slider(
                                    value = customMinutes.toFloat(),
                                    onValueChange = { customMinutes = (it / 5).toInt() * 5 },
                                    valueRange = 5f..180f,
                                    steps = 34,
                                    colors = SliderDefaults.colors(thumbColor = VinylOrange, activeTrackColor = VinylOrange)
                                )
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text("5 分钟", color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text("3 小时", color = Muted, fontSize = 12.sp)
                                }
                            }
                        }

                            }
                            "add" -> {
                        val item = engine.queue.getOrNull(engine.index)
                        var newName by remember { mutableStateOf("") }
                        var showCreateDialog by remember { mutableStateOf(false) }
                        var names by remember { mutableStateOf(loadCustomPlaylistNames(playerPrefs)) }

                            Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("添加到歌单", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text("创建歌单", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { showCreateDialog = true }.padding(vertical = 6.dp))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(engine.currentTitle, color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(14.dp))
                                if (names.isEmpty()) {
                                    Text("还没有本地歌单，点右上角创建歌单", color = Color.White.copy(alpha = 0.62f), fontSize = 14.sp)
                                    Spacer(Modifier.height(10.dp))
                                }
                                names.forEach { name ->
                                    val playlistTracks = loadCustomPlaylistTracks(playerPrefs, name)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            if (item == null) {
                                                onToast("当前没有歌曲")
                                            } else {
                                                val added = addTracksToCustomPlaylist(playerPrefs, name, listOf(item.toSavedTrack()))
                                                UiState.playlistVersion++
                                                onToast(if (added > 0) "已添加到「$name」" else "这首歌已经在「$name」里了")
                                            }
                                            showAddToSheet = false; showMoreSheet = false
                                        }.padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CoverImage(
                                            customPlaylistCoverPath(playerPrefs, name).ifBlank { playlistTracks.firstOrNull()?.coverUrl.orEmpty() },
                                            Modifier.size(58.dp).clip(RoundedCornerShape(12.dp))
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Spacer(Modifier.height(3.dp))
                                            Text("本地歌单 · ${playlistTracks.size} 首", color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(24.dp))
                            }

                        if (showCreateDialog) {
                            ZyAlertDialog(
                                icon = Icons.Outlined.LibraryMusic,
                                title = "创建歌单", hero = true,
                                confirmText = "创建",
                                dismissText = "取消",
                                onDismissRequest = { showCreateDialog = false },
                                onConfirm = {
                                    val trimmed = newName.trim()
                                    if (trimmed.isBlank()) {
                                        onToast("先输入歌单名称")
                                    } else if (item == null) {
                                        onToast("当前没有歌曲")
                                        showCreateDialog = false
                                    } else {
                                        val added = addTracksToCustomPlaylist(playerPrefs, trimmed, listOf(item.toSavedTrack()))
                                        UiState.playlistVersion++
                                        names = loadCustomPlaylistNames(playerPrefs)
                                        showCreateDialog = false
                                        onToast(if (added > 0) "已添加到「$trimmed」" else "这首歌已经在「$trimmed」里了")
                                        showAddToSheet = false; showMoreSheet = false
                                    }
                                }
                            ) {
                                OutlinedTextField(
                                    value = newName, onValueChange = { newName = it },
                                    placeholder = { Text("歌单名称", style = searchFieldTextStyle(16.sp)) }, singleLine = true,
                                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                            }
                            "source" -> {
                            Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { showSourceSheet = false }) {
                                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                    Text("播放音源", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { showSourceSheet = false; showMoreSheet = false }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "决定播放地址从哪里获取，切换后当前歌曲立即按新音源重新获取。",
                                    color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp
                                )
                                Spacer(Modifier.height(14.dp))
                                listOf(
                                    Triple("official", "官方", "用你登录的账号获取播放地址，拿不到时依次用内置、插件兜底"),
                                    Triple("builtin", "内置音源", "优先内置音源（主），拿不到时用内置音源（备），再依次用官方、插件兜底"),
                                    Triple("plugin", "插件", "优先用你安装的洛雪插件获取播放地址，拿不到时依次用官方、内置兜底")
                                ).forEach { (value, label, description) ->
                                    val selected = playSource == value
                                    Surface(
                                        color = if (selected) Color(0xFF2C2C2E) else Color.Transparent,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            if (!selected) onPlaySourceChange(value)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(label, color = Color.White, fontSize = 16.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                                Spacer(Modifier.height(3.dp))
                                                Text(description, color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp, lineHeight = 17.sp)
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Icon(
                                                if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = if (selected) "已选择" else null,
                                                tint = if (selected) VinylOrange else Color.White.copy(alpha = 0.45f)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }

                            }
                            else -> {
                        val item = engine.queue.getOrNull(engine.index)
                        val isLocalSong = item?.localUri != null || item?.source == "local"

                            Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 26.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CoverImage(engine.currentCover, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)))
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(engine.currentTitle.ifBlank { "未在播放" }, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            listOf(engine.currentArtist, engine.currentAlbum).filter { it.isNotBlank() }.joinToString(" · "),
                                            color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { showMoreSheet = false }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                                Spacer(Modifier.height(6.dp))
                                if (!isLocalSong && item != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            val track = NeteaseTrack(
                                                id = item.neteaseId ?: 0L, name = item.title, artists = item.artist,
                                                album = item.album, coverUrl = item.coverUrl, durationMs = engine.durationMs,
                                                source = item.source, qqMid = item.qqMid, qqMediaMid = item.qqMediaMid,
                                                extraId = item.extraId
                                            )
                                            DownloadManager.enqueue(context.applicationContext, listOf(track), cookie, qqCookie)
                                                                                showMoreSheet = false
                                        }.padding(vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                        Spacer(Modifier.width(18.dp))
                                        Text("下载音乐", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        showTimerSheet = true
                                    }.padding(vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(18.dp))
                                    Text("定时停止播放", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        if (engine.sleepTimerMinutes > 0) "剩余 ${engine.sleepTimerRemainingMinutes()} 分钟" else "未开启",
                                        color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp
                                    )
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        showLyricSheet = true
                                    }.padding(vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Lyrics, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(18.dp))
                                    Text("歌词显示", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        when (lyricMainMode) { "translation" -> "翻译"; "pronunciation" -> "音译"; else -> "原文" },
                                        color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp
                                    )
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        showVocalSheet = true
                                    }.padding(vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(18.dp))
                                    Text("人声分离", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        if (VocalSeparation.appliedModel(context) == null) "未下载模型"
                                        else if (VocalSeparation.enabled) "已开启" else "未开启",
                                        color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp
                                    )
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        showThemeSheet = true
                                    }.padding(vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Album, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(18.dp))
                                    Text("播放页主题", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Text(when { posterStyle -> "海报"; md3Style -> "MD3"; tileStyle -> "平铺封面"; else -> "经典" }, color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp)
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        showSourceSheet = true
                                    }.padding(vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.LibraryMusic, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(18.dp))
                                    Text("播放音源", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        when (playSource) { "plugin" -> "插件"; "builtin" -> "内置音源"; else -> "官方" },
                                        color = Color.White.copy(alpha = 0.62f), fontSize = 13.sp
                                    )
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        showAddToSheet = true
                                    }.padding(vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.PlaylistAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(18.dp))
                                    Text("添加到歌单", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f))
                                }
                                Spacer(Modifier.height(18.dp))
                            }

                            }
                        }
                    }
                }
            }

            if (showSpeedSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showSpeedSheet = false },
                    containerColor = CardBg,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("播放速度", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { showSpeedSheet = false }) {
                                Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                                val selected = engine.playbackSpeed == speed
                                Surface(
                                    color = if (selected) lerp(coverPalette.vibrant, Color.White, 0.52f) else ChipBg,
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f).clickable { engine.updatePlaybackSpeed(speed) }
                                ) {
                                    Text(
                                        "${speed}x".replace(".0x", "x"),
                                        color = if (selected) lerp(coverPalette.vibrant, Color.Black, 0.78f) else Ink,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 13.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                    }
                }
            }


            if (showQualitySheet) {
                val isPlugin = engine.qualityLabel.startsWith("插件")
                val isBuiltin = engine.qualityLabel.startsWith("内置音源")
                val isQq = engine.currentQqMid.isNotBlank()
                val currentSource = engine.queue.getOrNull(engine.index)?.source.orEmpty()
                val isBilibili = currentSource == "bilibili"
                val isKugou = currentSource == "kugou"
                val isKuwo = currentSource == "kuwo"
                val isSoda = currentSource == "soda"
                val isWeb = currentSource == "apple" || currentSource == "youtube" || currentSource == "spotify"
                val isLocal = engine.currentNeteaseId == null && engine.currentQqMid.isBlank() &&
                    currentSource !in listOf("bilibili", "kugou", "kuwo", "soda", "apple", "youtube", "spotify")
                val pluginName = engine.qualityLabel.removePrefix("插件 · ").substringBeforeLast(" ").ifBlank { "插件" }
                val sheetTitle = when {
                    isPlugin -> "插件音质选择-$pluginName"
                    isBuiltin -> "内置音质"
                    isBilibili -> "哔哩哔哩音质"
                    isKugou -> "酷狗音质"
                    isKuwo -> "酷我音质"
                    isSoda -> "汽水音乐音质"
                    isWeb -> platformLabel(currentSource) + "音质"
                    isLocal -> "本地音质"
                    isQq -> "QQ音乐音质选择"
                    else -> "音质选择"
                }
                data class QualityOption(val badge: String, val label: String, val value: String, val selected: Boolean)
                val options = when {
                    isPlugin -> listOf(
                        QualityOption("标", "标准音质", "128k", pluginQuality == "128k"),
                        QualityOption("HQ", "高品音质", "320k", pluginQuality == "320k"),
                        QualityOption("SQ", "无损音质", "flac", pluginQuality == "flac"),
                        QualityOption("HR", "高解析度无损(Hi-Res)", "flac24bit", pluginQuality == "flac24bit")
                    )
                    isBuiltin -> listOf(
                        QualityOption("内", engine.qualityLabel.ifBlank { "内置音源（主）" }, "builtin", true)
                    )
                    isBilibili -> listOf(
                        QualityOption("B", engine.qualityLabel.ifBlank { "哔哩哔哩" }, "bilibili", true)
                    )
                    isKugou -> listOf(
                        QualityOption("酷", engine.qualityLabel.ifBlank { "酷狗" }, "kugou", true)
                    )
                    isKuwo -> listOf(
                        QualityOption("我", engine.qualityLabel.ifBlank { "酷我" }, "kuwo", true)
                    )
                    isSoda -> listOf(
                        QualityOption("汽", engine.qualityLabel.ifBlank { "汽水音乐" }, "soda", true)
                    )
                    isWeb -> listOf(
                        QualityOption(
                            when (currentSource) { "apple" -> "A"; "spotify" -> "S"; else -> "Y" },
                            engine.qualityLabel.ifBlank { platformLabel(currentSource) },
                            currentSource,
                            true
                        )
                    )
                    isLocal -> listOf(
                        QualityOption("本", "本地文件原始音质", "local", true)
                    )
                    isQq -> listOf(
                        QualityOption("标", "标准音质", "qq96", qqQuality == "qq96"),
                        QualityOption("HQ", "高品音质", "qq128", qqQuality == "qq128"),
                        QualityOption("极", "极高音质", "qq320", qqQuality == "qq320"),
                        QualityOption("SQ", "无损音质", "qqflac", qqQuality == "qqflac"),
                        QualityOption("HR", "Hi-Res", "qqhires", qqQuality == "qqhires"),
                        QualityOption("母", "臻品母带", "qqmaster", qqQuality == "qqmaster")
                    )
                    else -> listOf(
                        QualityOption("标", "标准音质", "standard", quality == "standard"),
                        QualityOption("HQ", "高品音质", "exhigh", quality == "exhigh"),
                        QualityOption("SQ", "无损音质", "lossless", quality == "lossless"),
                        QualityOption("HR", "高解析度无损(Hi-Res)", "hires", quality == "hires"),
                        QualityOption("DB", "高清臻音", "jyeffect", quality == "jyeffect"),
                        QualityOption("母", "超清母带", "jymaster", quality == "jymaster"),
                        QualityOption("SK", "沉浸环绕声", "sky", quality == "sky")
                    )
                }
                ZyDialog(onDismissRequest = { showQualitySheet = false }) {
                    ZyDialogSurface(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sheetTitle, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        when {
                                            isBuiltin -> "当前播放：${engine.qualityLabel}"
                                            isBilibili || isKugou || isKuwo || isSoda || isWeb -> "当前播放：${engine.qualityLabel.ifBlank { platformLabel(currentSource) }}"
                                            isLocal -> "本地文件按原始音质播放"
                                            isPlugin -> "当前播放：${engine.qualityLabel}，插件不支持所选档时自动降档"
                                            else -> "当前播放：${engine.qualityLabel.ifBlank { "未知" }}，拿不到所选音质时自动降档"
                                        },
                                        color = Muted, fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            options.forEach { option ->
                                Surface(
                                    color = if (option.selected) ChipBg else Color.Transparent,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        showQualitySheet = false
                                        if (!option.selected) {
                                            when {
                                                isPlugin -> onPluginQualityChange(option.value)
                                                isQq && !isBuiltin -> onQqQualityChange(option.value)
                                                !isBuiltin && !isLocal -> onQualityChange(option.value)
                                            }
                                            onToast("已切换到${option.label}")
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier.size(20.dp).clip(CircleShape)
                                                .background(if (option.selected) VinylOrange else Color.Transparent)
                                                .then(
                                                    if (option.selected) Modifier
                                                    else Modifier.background(Color.Transparent, CircleShape)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (option.selected) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(16.dp).clip(CircleShape)
                                                        .background(Muted.copy(alpha = 0.25f))
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            option.label,
                                            color = Ink,
                                            fontSize = 15.sp,
                                            fontWeight = if (option.selected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(option.badge, color = Muted, fontSize = 12.sp)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

            if (showQueueSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showQueueSheet = false },
                    containerColor = CardBg,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("播放列表", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("${engine.queue.size} 首", color = Muted, fontSize = 13.sp)
                            IconButton(onClick = { showQueueSheet = false }) {
                                Icon(Icons.Outlined.Close, contentDescription = "关闭", tint = Muted, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (engine.queue.isEmpty()) {
                            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                                Text("播放队列是空的", color = Muted, fontSize = 15.sp)
                            }
                        } else {
                            val sheetListState = rememberLazyListState(
                                initialFirstVisibleItemIndex = engine.index.coerceIn(0, engine.queue.lastIndex.coerceAtLeast(0))
                            )
                            LazyColumn(state = sheetListState, modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                                itemsIndexed(engine.queue, key = { i, item -> "sheet-$i-${item.title}-${item.neteaseId}-${item.qqMid}" }) { i, item ->
                                    val current = i == engine.index
                                    Row(
                                        modifier = Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (current) ChipBg else Color.Transparent)
                                            .clickable { engine.playAt(i); showQueueSheet = false }
                                            .padding(vertical = 7.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CoverImage(item.coverUrl, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(item.title, color = Ink, fontSize = 15.sp, fontWeight = if (current) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.artist, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (current) {
                                            Icon(
                                                if (engine.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = null, tint = VinylOrange, modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
            if (queueBlend > 0.001f && !posterStyle) {
                val queueLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
                    android.content.res.Configuration.ORIENTATION_LANDSCAPE
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.fillMaxSize()
                        .padding(
                            start = if (queueLandscape) maxWidth * 0.46f else 16.dp, end = 16.dp,
                            top = playerStatusPadding + if (queueLandscape) 16.dp else 96.dp,
                            bottom = playerNavPadding + if (queueLandscape) 16.dp else 252.dp
                        )
                        .graphicsLayer {
                            alpha = morph * queueBlend
                            translationY = (1f - morph) * 24.dp.toPx()
                        }
                        .blur((queueBlend * (1f - queueBlend) * 20f).dp)
                ) {
                    if (engine.queue.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("播放队列是空的", color = playerSubColor, fontSize = 15.sp)
                        }
                    } else {
                        val queueListState = rememberLazyListState(
                            initialFirstVisibleItemIndex = engine.index.coerceIn(0, engine.queue.lastIndex.coerceAtLeast(0))
                        )
                        val queueVersion = engine.queueVersion
                        LazyColumn(
                            state = queueListState,
                            modifier = Modifier.fillMaxSize()
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.08f to Color.White,
                                            0.92f to Color.White,
                                            1f to Color.Transparent
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(
                                engine.queue,
                                key = { i, item -> "$queueVersion-$i-${item.title}-${item.neteaseId}-${item.qqMid}" }
                            ) { i, item ->
                                val current = i == engine.index
                                val rowShape = RoundedCornerShape(14.dp)
                                val rowHighlight = when {
                                    current && flow -> Color.White.copy(alpha = 0.14f)
                                    current && IsDarkTheme -> Color.White.copy(alpha = 0.14f)
                                    current -> Color.White.copy(alpha = 0.38f)
                                    else -> Color.Transparent
                                }
                                val swipeOffset = remember(i, item.title, queueVersion) { Animatable(0f) }
                                val rowScope = rememberCoroutineScope()
                                val rowDensity = androidx.compose.ui.platform.LocalDensity.current
                                val deleteWidthPx = with(rowDensity) { 92.dp.toPx() }
                                val deleteProgress = (-swipeOffset.value / deleteWidthPx).coerceIn(0f, 1f)
                                var reorderAccum by remember(i, queueVersion) { mutableStateOf(0f) }
                                Box(
                                    modifier = Modifier.fillMaxWidth().height(56.dp)
                                        .animateItem(
                                            fadeInSpec = tween(220),
                                            fadeOutSpec = tween(200),
                                            placementSpec = spring(
                                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                                            )
                                        )
                                        .clip(rowShape)
                                ) {
                                    Box(
                                        Modifier.fillMaxSize().background(
                                            playerIconColor.copy(
                                                alpha = if (deleteProgress > 0.001f) 0.08f + deleteProgress * 0.22f else 0f
                                            )
                                        ),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Box(
                                            Modifier.padding(end = 16.dp).size(38.dp)
                                                .graphicsLayer {
                                                    scaleX = 0.72f + 0.28f * deleteProgress
                                                    scaleY = 0.72f + 0.28f * deleteProgress
                                                    alpha = deleteProgress
                                                }
                                                .clip(CircleShape)
                                                .background(playerIconColor.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "删除", tint = playerIconColor, modifier = Modifier.size(21.dp))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth()
                                            .graphicsLayer { translationX = swipeOffset.value }
                                            .clip(rowShape)
                                            .background(rowHighlight, rowShape)
                                            .pointerInput(i, queueVersion) {
                                                detectHorizontalDragGestures(
                                                    onHorizontalDrag = { change, amount ->
                                                        if (amount < 0f || swipeOffset.value < -1f) {
                                                            change.consume()
                                                            rowScope.launch {
                                                                swipeOffset.snapTo(
                                                                    (swipeOffset.value + amount).coerceIn(-deleteWidthPx, 0f)
                                                                )
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        rowScope.launch {
                                                            if (swipeOffset.value <= -deleteWidthPx * 0.78f) {
                                                                swipeOffset.animateTo(-deleteWidthPx, spring(0.78f, 520f))
                                                                engine.removeQueue(i)
                                                            } else {
                                                                swipeOffset.animateTo(0f, spring(0.82f, 380f))
                                                            }
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        rowScope.launch { swipeOffset.animateTo(0f, spring(0.82f, 380f)) }
                                                    }
                                                )
                                            }
                                            .clickable { if (swipeOffset.value > -1f) engine.playAt(i) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CoverImage(item.coverUrl, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                            Text(
                                                item.title, color = playerTitleColor, fontSize = 15.sp,
                                                fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                item.artist, color = playerTitleColor.copy(alpha = 0.66f), fontSize = 12.sp,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier.size(width = 40.dp, height = 44.dp).clip(CircleShape)
                                                .pointerInput(i, queueVersion) {
                                                    detectVerticalDragGestures(
                                                        onDragStart = { reorderAccum = 0f },
                                                        onDragEnd = { reorderAccum = 0f },
                                                        onDragCancel = { reorderAccum = 0f }
                                                    ) { change, amount ->
                                                        change.consume()
                                                        reorderAccum += amount
                                                        val step = with(rowDensity) { 40.dp.toPx() }
                                                        if (reorderAccum > step && i < engine.queue.lastIndex) {
                                                            engine.moveQueue(i, i + 1)
                                                            reorderAccum = 0f
                                                        } else if (reorderAccum < -step && i > 0) {
                                                            engine.moveQueue(i, i - 1)
                                                            reorderAccum = 0f
                                                        }
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.DragHandle, contentDescription = "调整播放顺序",
                                                tint = playerIconColor.copy(alpha = 0.42f), modifier = Modifier.size(22.dp)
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
    }
}

@Composable
private fun AppleMusicProgress(
    flow: Boolean = false,
    progress: Float,
    dragging: Boolean,
    translucent: Boolean = false,
    onDrag: (Float) -> Unit,
    onFinished: () -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val trackHeight by animateFloatAsState(
        targetValue = if (dragging) 9f else 6f,
        animationSpec = tween(180),
        label = "apple-progress-height"
    )
    Box(
        modifier = Modifier.fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(widthPx) {
                detectTapGestures { offset ->
                    onDrag((offset.x / widthPx).coerceIn(0f, 1f))
                    onFinished()
                }
            }
            .pointerInput(widthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { offset -> onDrag((offset.x / widthPx).coerceIn(0f, 1f)) },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onDrag((change.position.x / widthPx).coerceIn(0f, 1f))
                    },
                    onDragEnd = { onFinished() },
                    onDragCancel = { onFinished() }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val fraction = progress.coerceIn(0f, 1f)
            val cy = size.height / 2f
            val thickness = trackHeight.dp.toPx()
            val radius = thickness / 2f
            val trackColor = when {
                translucent -> Color.White.copy(alpha = 0.10f)
                flow -> Color.White.copy(alpha = 0.25f)
                else -> OutlineSoft
            }
            val accent = when {
                translucent -> Color.White.copy(alpha = 0.35f)
                flow -> Color.White
                else -> VinylOrange
            }
            drawRoundRect(
                color = trackColor,
                topLeft = androidx.compose.ui.geometry.Offset(0f, cy - radius),
                size = androidx.compose.ui.geometry.Size(size.width, thickness),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
            )
            val fillWidth = (size.width * fraction).coerceAtLeast(0f)
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = accent,
                    topLeft = androidx.compose.ui.geometry.Offset(0f, cy - radius),
                    size = androidx.compose.ui.geometry.Size(fillWidth, thickness),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                )
            }
        }
    }
}

private fun formatClock(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    return "%02d:%02d".format(totalSec / 60, totalSec % 60)
}
