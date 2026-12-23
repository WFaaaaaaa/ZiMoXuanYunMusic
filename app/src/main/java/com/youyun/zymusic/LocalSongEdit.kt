package com.youyun.zymusic

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

internal const val CLEARED_LYRICS = "\u0001cleared"

internal data class LocalSongOverride(
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String,
    val lyricsText: String,
    val albumArtist: String = "",
    val year: String = "",
    val genre: String = "",
    val trackNumber: String = "",
    val discNumber: String = "",
    val composer: String = "",
    val lyricist: String = "",
    val comment: String = ""
)

internal data class LocalEditInitial(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val coverUrl: String,
    val lyricsText: String,
    val durationMs: Long = 0L
)

internal object LocalSongOverrides {
    private const val KEY = "local_song_overrides"

    fun load(context: Context): Map<String, LocalSongOverride> {
        val raw = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val map = mutableMapOf<String, LocalSongOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = root.optJSONObject(key) ?: continue
                map[key] = LocalSongOverride(
                    title = item.optString("title"),
                    artist = item.optString("artist"),
                    album = item.optString("album"),
                    coverUrl = item.optString("coverUrl"),
                    lyricsText = item.optString("lyricsText"),
                    albumArtist = item.optString("albumArtist"), year = item.optString("year"),
                    genre = item.optString("genre"), trackNumber = item.optString("trackNumber"),
                    discNumber = item.optString("discNumber"), composer = item.optString("composer"),
                    lyricist = item.optString("lyricist"), comment = item.optString("comment")
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun get(context: Context, uriText: String): LocalSongOverride? = load(context)[uriText]

    fun save(context: Context, uriText: String, override: LocalSongOverride) {
        val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        val root = runCatching { JSONObject(prefs.getString(KEY, "").orEmpty()) }
            .getOrDefault(JSONObject())
        root.put(
            uriText,
            JSONObject()
                .put("title", override.title)
                .put("artist", override.artist)
                .put("album", override.album)
                .put("coverUrl", override.coverUrl)
                .put("lyricsText", override.lyricsText)
                .put("albumArtist", override.albumArtist).put("year", override.year)
                .put("genre", override.genre).put("trackNumber", override.trackNumber)
                .put("discNumber", override.discNumber).put("composer", override.composer)
                .put("lyricist", override.lyricist).put("comment", override.comment)
        )
        prefs.edit().putString(KEY, root.toString()).apply()
    }

    fun apply(context: Context, song: LocalSong): LocalSong {
        val override = get(context, song.uri.toString()) ?: return song
        return song.copy(
            title = override.title.ifBlank { song.title },
            artist = override.artist,
            album = override.album,
            coverUrl = override.coverUrl,
            lyricsText = override.lyricsText
        )
    }

    fun applyAll(context: Context, songs: List<LocalSong>): List<LocalSong> {
        val overrides = load(context)
        if (overrides.isEmpty()) return songs
        return songs.map { song ->
            val override = overrides[song.uri.toString()] ?: return@map song
            song.copy(
                title = override.title.ifBlank { song.title },
                artist = override.artist,
                album = override.album,
                coverUrl = override.coverUrl,
                lyricsText = override.lyricsText
            )
        }
    }

    fun apply(context: Context, track: NeteaseTrack): NeteaseTrack {
        if (track.localUri.isBlank()) return track
        val override = get(context, track.localUri) ?: return track
        return track.copy(
            name = override.title.ifBlank { track.name },
            artists = override.artist,
            album = override.album,
            coverUrl = override.coverUrl
        )
    }
}

internal data class LocalEditResult(
    val override: LocalSongOverride,
    val tagWritten: Boolean,
    val message: String
)

internal object LocalSongEditor {
    private fun coverBytesFor(context: Context, coverUrl: String, uri: Uri): ByteArray? {
        return when {
            coverUrl.isBlank() -> null
            coverUrl.startsWith("embedded:") || coverUrl.startsWith("content://") ->
                AudioTags.embeddedCover(context, uri)
            coverUrl.startsWith("/") && File(coverUrl).exists() ->
                runCatching { File(coverUrl).readBytes() }.getOrNull()
            coverUrl.startsWith("http") -> runCatching {
                val conn = java.net.URL(coverUrl).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.inputStream.use { it.readBytes() }
            }.getOrNull()?.takeIf { it.isNotEmpty() && it.size <= 8 * 1024 * 1024 }
            else -> AudioTags.embeddedCover(context, uri)
        }
    }

    private fun saveCoverFile(context: Context, uri: Uri, bytes: ByteArray): String {
        val dir = File(context.filesDir, "local_covers").apply { mkdirs() }
        val name = "cover_" + uri.toString().hashCode().toString().replace("-", "m") +
            "_" + System.currentTimeMillis() + ".jpg"
        val file = File(dir, name)
        file.writeBytes(bytes)
        return file.absolutePath
    }

    private fun updateSavedTracks(context: Context, uriText: String, override: LocalSongOverride) {
        val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        val keys = mutableListOf("favorite_tracks", "recent_tracks")
        loadCustomPlaylistNames(prefs).forEach { keys.add(customPlaylistKey(it)) }
        keys.distinct().forEach { key ->
            val tracks = loadSavedTracks(prefs, key)
            var changed = false
            val updated = tracks.map { track ->
                if (track.localUri == uriText) {
                    changed = true
                    track.copy(
                        title = override.title.ifBlank { track.title },
                        artist = override.artist,
                        album = override.album,
                        coverUrl = override.coverUrl
                    )
                } else track
            }
            if (changed) saveSavedTracks(prefs, key, updated)
        }
    }

    private fun updateLocalCache(context: Context, uriText: String, override: LocalSongOverride) {
        val prefs = context.getSharedPreferences("zymusic", Context.MODE_PRIVATE)
        val raw = prefs.getString("local_songs_cache", "").orEmpty()
        if (raw.isBlank()) return
        runCatching {
            val arr = org.json.JSONArray(raw)
            var changed = false
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (item.optString("uri") == uriText) {
                    item.put("title", override.title)
                    item.put("artist", override.artist)
                    item.put("album", override.album)
                    item.put("coverUrl", override.coverUrl)
                    item.put("lyricsText", override.lyricsText)
                    changed = true
                }
            }
            if (changed) prefs.edit().putString("local_songs_cache", arr.toString()).apply()
        }
    }

    fun save(
        context: Context,
        engine: PlayerEngine,
        initial: LocalEditInitial,
        title: String,
        artist: String,
        album: String,
        lyricsText: String,
        pickedCoverBytes: ByteArray?,
        coverRemoved: Boolean,
        coverUrl: String,
        albumArtist: String = "", year: String = "", genre: String = "",
        trackNumber: String = "", discNumber: String = "", composer: String = "",
        lyricist: String = "", comment: String = ""
    ): LocalEditResult {
        val uriText = initial.uri.toString()
        val cleanTitle = title.trim().ifBlank { initial.title }
        val cleanArtist = artist.trim()
        val cleanAlbum = album.trim()
        val cleanLyrics = lyricsText.trim()
        val storedLyrics = if (cleanLyrics.isBlank()) CLEARED_LYRICS else cleanLyrics
        val finalCoverUrl = when {
            pickedCoverBytes != null && pickedCoverBytes.isNotEmpty() ->
                runCatching { saveCoverFile(context, initial.uri, pickedCoverBytes) }
                    .getOrDefault(coverUrl)
            coverRemoved -> ""
            else -> coverUrl
        }
        val coverBytes = when {
            pickedCoverBytes != null && pickedCoverBytes.isNotEmpty() -> pickedCoverBytes
            coverRemoved -> null
            else -> coverBytesFor(context, finalCoverUrl, initial.uri)
        }
        val tagResult = runCatching {
            AudioTags.embed(
                context, initial.uri, cleanTitle, cleanArtist, cleanAlbum,
                coverBytes, cleanLyrics
            )
        }.getOrDefault(-1L)
        val tagWritten = tagResult > 0
        if (tagWritten) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, cleanTitle)
                    put(MediaStore.Audio.Media.ARTIST, cleanArtist)
                    put(MediaStore.Audio.Media.ALBUM, cleanAlbum)
                }
                context.contentResolver.update(initial.uri, values, null, null)
            }
        }
        val override = LocalSongOverride(
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
            coverUrl = finalCoverUrl,
            lyricsText = storedLyrics,
            albumArtist = albumArtist.trim(), year = year.trim(), genre = genre.trim(),
            trackNumber = trackNumber.trim(), discNumber = discNumber.trim(),
            composer = composer.trim(), lyricist = lyricist.trim(), comment = comment.trim()
        )
        LocalSongOverrides.save(context, uriText, override)
        updateSavedTracks(context, uriText, override)
        updateLocalCache(context, uriText, override)
        LocalLyrics.clearCache(context, initial.title, initial.artist, initial.durationMs)
        LocalLyrics.clearCache(context, cleanTitle, cleanArtist, initial.durationMs)
        engine.updateLocalItem(
            uriText, cleanTitle, cleanArtist, cleanAlbum, finalCoverUrl, storedLyrics
        )
        UiState.localEditVersion++
        UiState.playlistVersion++
        val message = if (tagWritten) {
            "已保存，文件标签和本地信息都更新了"
        } else {
            "已保存到本地信息（文件标签没写进去：格式不支持或系统没给写入权限）"
        }
        return LocalEditResult(override, tagWritten, message)
    }

    fun decodeCoverBytes(context: Context, uri: Uri): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        var sample = 1
        while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(
                it, null, BitmapFactory.Options().apply { inSampleSize = sample }
            )
        } ?: return@runCatching null
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        out.toByteArray()
    }.getOrNull()

    fun initialLyrics(context: Context, initial: LocalEditInitial): String {
        if (initial.lyricsText == CLEARED_LYRICS) return ""
        if (initial.lyricsText.isNotBlank()) return initial.lyricsText
        val override = LocalSongOverrides.get(context, initial.uri.toString())
        if (override != null) {
            return if (override.lyricsText == CLEARED_LYRICS) "" else override.lyricsText
        }
        val embedded = AudioTags.embeddedLyrics(context, initial.uri)
        if (embedded.isNotBlank()) return embedded
        val cached = LocalLyrics.cached(
            context, initial.title, initial.artist, initial.durationMs
        )
        if (cached.isEmpty()) return ""
        return cached.joinToString("\n") { line ->
            "[%02d:%02d.%02d]%s".format(
                line.timeMs / 60000, (line.timeMs / 1000) % 60,
                (line.timeMs % 1000) / 10, line.text
            )
        }
    }
}

@Composable
internal fun EditLocalSongDialog(
    initial: LocalEditInitial,
    engine: PlayerEngine,
    onDismiss: () -> Unit,
    onSaved: (LocalEditResult) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember(initial.uri) { mutableStateOf(initial.title) }
    var artist by remember(initial.uri) { mutableStateOf(initial.artist) }
    var album by remember(initial.uri) { mutableStateOf(initial.album) }
    var lyrics by remember(initial.uri) {
        mutableStateOf(if (initial.lyricsText == CLEARED_LYRICS) "" else initial.lyricsText)
    }
    var coverUrl by remember(initial.uri) { mutableStateOf(initial.coverUrl) }
    var pickedCoverBytes by remember(initial.uri) { mutableStateOf<ByteArray?>(null) }
    var coverRemoved by remember(initial.uri) { mutableStateOf(false) }
    val savedOverride = remember(initial.uri) { LocalSongOverrides.get(context, initial.uri.toString()) }
    var albumArtist by remember(initial.uri) { mutableStateOf(savedOverride?.albumArtist.orEmpty()) }
    var year by remember(initial.uri) { mutableStateOf(savedOverride?.year.orEmpty()) }
    var genre by remember(initial.uri) { mutableStateOf(savedOverride?.genre.orEmpty()) }
    var trackNumber by remember(initial.uri) { mutableStateOf(savedOverride?.trackNumber.orEmpty()) }
    var discNumber by remember(initial.uri) { mutableStateOf(savedOverride?.discNumber.orEmpty()) }
    var composer by remember(initial.uri) { mutableStateOf(savedOverride?.composer.orEmpty()) }
    var lyricist by remember(initial.uri) { mutableStateOf(savedOverride?.lyricist.orEmpty()) }
    var comment by remember(initial.uri) { mutableStateOf(savedOverride?.comment.orEmpty()) }
    var saving by remember(initial.uri) { mutableStateOf(false) }
    LaunchedEffect(initial.uri) {
        if (lyrics.isBlank() && initial.lyricsText != CLEARED_LYRICS) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching { LocalSongEditor.initialLyrics(context, initial) }
                    .getOrDefault("")
            }
            if (loaded.isNotBlank() && lyrics.isBlank()) lyrics = loaded
        }
    }
    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    LocalSongEditor.decodeCoverBytes(context, uri)
                }
                if (bytes != null && bytes.isNotEmpty()) {
                    pickedCoverBytes = bytes
                    coverRemoved = false
                } else {
                    onToast("这张图片读不了，换一张试试")
                }
            }
        }
    }
    ZyAlertDialog(
        icon = Icons.Outlined.Edit,
        title = "编辑歌曲",
        confirmText = if (saving) "保存中…" else "保存",
        dismissText = "取消",
        confirmEnabled = !saving && title.isNotBlank(),
        onDismissRequest = { if (!saving) onDismiss() },
        onConfirm = {
            if (saving) return@ZyAlertDialog
            saving = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        LocalSongEditor.save(
                            context, engine, initial, title, artist, album,
                            lyrics, pickedCoverBytes, coverRemoved, coverUrl, albumArtist, year, genre, trackNumber, discNumber, composer, lyricist, comment
                        )
                    }.getOrNull()
                }
                saving = false
                if (result == null) {
                    onToast("保存失败，再试一次")
                } else {
                    onToast(result.message)
                    onSaved(result)
                    onDismiss()
                }
            }
        }
    ) {
        Column(
            modifier = Modifier.heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val picked = pickedCoverBytes
                when {
                    picked != null -> {
                        val bitmap = remember(picked) {
                            BitmapFactory.decodeByteArray(picked, 0, picked.size)
                        }
                        if (bitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = bitmap.toComposeImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        } else {
                            Box(
                                Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
                                    .background(ChipBg)
                            )
                        }
                    }
                    coverRemoved || coverUrl.isBlank() -> Box(
                        Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
                            .background(ChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("无封面", color = Muted, fontSize = 12.sp)
                    }
                    else -> CoverImage(
                        coverUrl,
                        Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        "更换封面",
                        color = VinylOrange,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { coverPicker.launch("image/*") }
                            .padding(vertical = 6.dp)
                    )
                    if (!coverRemoved && (coverUrl.isNotBlank() || pickedCoverBytes != null)) {
                        Text(
                            "移除封面",
                            color = Color(0xFFE5484D),
                            fontSize = 15.sp,
                            modifier = Modifier.clickable {
                                pickedCoverBytes = null
                                coverRemoved = true
                            }.padding(vertical = 6.dp)
                        )
                    }
                    if (coverRemoved && initial.coverUrl.isNotBlank()) {
                        Text(
                            "恢复原封面",
                            color = VinylOrange,
                            fontSize = 15.sp,
                            modifier = Modifier.clickable {
                                coverRemoved = false
                                coverUrl = initial.coverUrl
                            }.padding(vertical = 6.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            EditField("歌名", title) { title = it }
            Spacer(Modifier.height(12.dp))
            EditField("歌手", artist) { artist = it }
            Spacer(Modifier.height(12.dp))
            EditField("专辑", album) { album = it }
            Spacer(Modifier.height(12.dp))
            EditField("专辑歌手", albumArtist) { albumArtist = it }
            Spacer(Modifier.height(12.dp))
            EditField("年份", year) { year = it }
            Spacer(Modifier.height(12.dp))
            EditField("流派", genre) { genre = it }
            Spacer(Modifier.height(12.dp))
            EditField("音轨号", trackNumber) { trackNumber = it }
            Spacer(Modifier.height(12.dp))
            EditField("碟号", discNumber) { discNumber = it }
            Spacer(Modifier.height(12.dp))
            EditField("作曲", composer) { composer = it }
            Spacer(Modifier.height(12.dp))
            EditField("作词", lyricist) { lyricist = it }
            Spacer(Modifier.height(12.dp))
            EditField("备注", comment) { comment = it }
            Spacer(Modifier.height(12.dp))
            Text("歌词（LRC 格式，清空则移除歌词）", color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = lyrics,
                onValueChange = { lyrics = it },
                placeholder = {
                    Text("[00:00.00]歌词", style = searchFieldTextStyle(14.sp))
                },
                textStyle = searchFieldTextStyle(14.sp).copy(color = Ink),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 220.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "保存后列表和播放页立即更新；MP3/FLAC 会尽量写回文件标签，其它格式保存在本地信息里",
                color = Muted, fontSize = 12.sp, lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun EditField(label: String, value: String, onChange: (String) -> Unit) {
    Column {
        Text(label, color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            textStyle = searchFieldTextStyle(15.sp).copy(color = Ink),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun Bitmap.toComposeImageBitmap(): androidx.compose.ui.graphics.ImageBitmap =
    asImageBitmap()
