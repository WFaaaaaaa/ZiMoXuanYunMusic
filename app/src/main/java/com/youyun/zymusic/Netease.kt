package com.youyun.zymusic

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

data class NeteaseProfile(val userId: Long, val nickname: String, val avatarUrl: String, val vipType: Int = 0)
data class NeteasePlaylist(val id: Long, val name: String, val coverUrl: String, val trackCount: Int, val playCount: Long, val subscribed: Boolean = false, val source: String = "netease", val liked: Boolean = false, val extraId: String = "")
data class NeteaseTrack(val id: Long, val name: String, val artists: String, val album: String, val coverUrl: String, val durationMs: Long, val source: String = "netease", val qqMid: String = "", val qqMediaMid: String = "", val extraId: String = "", val localUri: String = "")

sealed class QrState {
    object Waiting : QrState()
    object Scanned : QrState()
    object Expired : QrState()
    data class Success(val cookie: String) : QrState()
    data class Failed(val message: String) : QrState()
}

object Netease {
    private const val EAPI_KEY = "e82ckenh8dichen8"
    private val deviceId = "zymusic_" + UUID.randomUUID().toString().replace("-", "")

    private fun md5Hex(text: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    private fun eapiHeader(cookie: String?, androidClient: Boolean): LinkedHashMap<String, String> {
        val now = System.currentTimeMillis()
        val session = parseCookie(cookie.orEmpty())
        val header = linkedMapOf(
            "osver" to if (androidClient) android.os.Build.VERSION.RELEASE.orEmpty().ifBlank { "14" }
                else "Microsoft-Windows-10-Professional-build-19045-64bit",
            "deviceId" to deviceId,
            "os" to if (androidClient) "android" else "pc",
            "appver" to if (androidClient) "9.5.70" else "3.1.17.204416",
            "versioncode" to if (androidClient) "9005070" else "140",
            "mobilename" to "",
            "buildver" to (now / 1000).toString(),
            "resolution" to "1920x1080",
            "__csrf" to session["__csrf"].orEmpty(),
            "channel" to "netease",
            "requestId" to "${now}_${(0..999).random().toString().padStart(4, '0')}"
        )
        if (androidClient) header["sDeviceId"] = deviceId
        session["MUSIC_U"]?.let { header["MUSIC_U"] = it }
        session["MUSIC_A"]?.let { header["MUSIC_A"] = it }
        return header
    }

    private fun eapiParams(path: String, payload: JSONObject, header: Map<String, String>): String {
        val headerJson = JSONObject()
        header.forEach { (k, v) -> headerJson.put(k, v) }
        val data = JSONObject(payload.toString())
        data.put("e_r", false)
        data.put("header", headerJson)
        val text = data.toString()
        val digest = md5Hex("nobody${path}use${text}md5forencrypt")
        val plain = "$path-36cd479b6b5-$text-36cd479b6b5-$digest"
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(EAPI_KEY.toByteArray(), "AES"))
        return cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it.toInt() and 0xff) }
    }

    private fun parseCookie(cookie: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        cookie.split(';').forEach { segment ->
            val name = segment.substringBefore('=', "").trim()
            if (name.isNotBlank() && '=' in segment) {
                map[name] = segment.substringAfter('=').trim()
            }
        }
        return map
    }

    private data class HttpResult(val body: String, val setCookies: List<String>, val code: Int = 0)

    private fun postForm(url: String, form: Map<String, String>, headers: Map<String, String>): HttpResult {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.doOutput = true
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        val body = form.entries.joinToString("&") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        val httpCode = conn.responseCode
        val stream = if (httpCode in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
        }.orEmpty()
        val cookies = mutableListOf<String>()
        var i = 1
        while (true) {
            val key = conn.getHeaderFieldKey(i) ?: break
            if (key.equals("Set-Cookie", ignoreCase = true)) {
                conn.getHeaderField(i)?.let { cookies.add(it) }
            }
            i++
        }
        conn.disconnect()
        return HttpResult(text, cookies, httpCode)
    }

    private fun getJson(url: String, cookie: String?): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
        conn.setRequestProperty("Referer", "https://music.163.com/")
        if (!cookie.isNullOrBlank()) conn.setRequestProperty("Cookie", cookie)
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
        }.orEmpty()
        conn.disconnect()
        return JSONObject(text.ifBlank { "{}" })
    }

    private fun eapiPost(path: String, payload: JSONObject, cookie: String? = null, androidClient: Boolean = false): HttpResult {
        val header = eapiHeader(cookie, androidClient)
        val params = eapiParams(path, payload, header)
        val cookieHeader = header.entries.joinToString("; ") {
            "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}"
        }
        return postForm(
            "https://interface.music.163.com/eapi/" + path.removePrefix("/api/"),
            mapOf("params" to params),
            mapOf(
                "User-Agent" to if (androidClient)
                    "NeteaseMusic/9.5.70.260826211913(9005070);Dalvik/2.1.0 (Linux; U; Android 14)"
                else
                    "NeteaseMusic 9.0.90/5038 (iPhone; iOS 16.2; zh_CN)",
                "Cookie" to cookieHeader
            )
        )
    }

    fun expandShareLink(text: String): String {
        val raw = Regex("""https?://[^\s，。；、）)】"']+""").find(text)?.value?.trimEnd('.', ',', ';') ?: return text
        val host = runCatching { URL(raw).host.lowercase() }.getOrDefault("")
        val shortHosts = listOf("163cn.tv", "y.music.163.com", "c.y.qq.com", "y.qq.com", "b23.tv", "bili2233.cn", "c.migu.cn", "qishui.douyin.com", "spotify.link", "spotify.app.link", "youtu.be", "apple.co", "t1.kugou.com", "t3.kugou.com", "t4.kugou.com")
        val hasId = Regex("""(?:song|playlist|album|disstid|dissid|songmid|songDetail|track|artist|watch|browse|channel)""").containsMatchIn(raw)
        if (host !in shortHosts && hasId) return text
        if (host.isBlank()) return text
        var current = raw
        repeat(6) {
            val next = runCatching {
                val conn = URL(current).openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.instanceFollowRedirects = false
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (code in 300..399 && !location.isNullOrBlank()) {
                    if (location.startsWith("http")) location else URL(URL(current), location).toString()
                } else null
            }.getOrNull() ?: return current
            if (next == current) return current
            current = next
        }
        return current
    }

    fun createQrKey(): String {
        val payload = JSONObject().put("type", 3)
        val result = eapiPost("/api/login/qrcode/unikey", payload)
        val json = JSONObject(result.body.ifBlank { "{}" })
        val key = json.optString("unikey")
        if (key.isBlank()) throw IllegalStateException("网易云没有返回登录二维码")
        return key
    }

    fun qrContent(key: String): String = "https://music.163.com/login?codekey=$key"

    fun checkQr(key: String): QrState {
        val payload = JSONObject().put("key", key).put("type", 3)
        val result = eapiPost("/api/login/qrcode/client/login", payload)
        val json = JSONObject(result.body.ifBlank { "{}" })
        if (json.optInt("code") !in listOf(801, 802)) {
            AppLog.event(AppLog.LOGIN, "qr_poll", "platform" to "netease",
                "http" to result.code, "code" to json.optInt("code"),
                "message" to json.optString("message"))
        }
        return when (json.optInt("code")) {
            800 -> QrState.Expired
            801 -> QrState.Waiting
            802 -> QrState.Scanned
            803 -> {
                val cookie = extractCookie(json.optString("cookie"), result.setCookies)
                if (cookie.isBlank()) QrState.Failed("登录成功，但没有收到账号凭证")
                else QrState.Success(cookie)
            }
            else -> QrState.Failed(json.optString("message").ifBlank { "登录失败（${json.optInt("code")}）" })
        }
    }

    private fun extractCookie(bodyCookie: String, setCookies: List<String>): String {
        val entries = linkedMapOf<String, String>()
        val attrs = setOf("path", "domain", "expires", "max-age", "secure", "httponly", "samesite")
        fun accept(segment: String) {
            val name = segment.substringBefore('=', "").trim()
            if (name.isBlank() || '=' !in segment) return
            if (name.lowercase() in attrs) return
            entries[name] = segment.substringAfter('=').trim()
        }
        setCookies.forEach { accept(it.substringBefore(';')) }
        bodyCookie.split(';').forEach { accept(it) }
        return entries.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun fetchProfile(cookie: String): NeteaseProfile? {
        val json = getJson("https://music.163.com/api/nuser/account/get?timestamp=${System.currentTimeMillis()}", cookie)
        val profile = json.optJSONObject("profile") ?: return null
        val account = json.optJSONObject("account")
        val userId = profile.optLong("userId", account?.optLong("id", 0) ?: 0)
        if (userId <= 0) return null
        return NeteaseProfile(
            userId = userId,
            nickname = profile.optString("nickname").ifBlank { "网易云用户" },
            avatarUrl = profile.optString("avatarUrl"),
            vipType = profile.optInt("vipType", account?.optInt("vipType", 0) ?: 0)
        )
    }

    fun fetchUserPlaylists(uid: Long, cookie: String): List<NeteasePlaylist> {
        val json = getJson("https://music.163.com/api/user/playlist?uid=$uid&limit=100&offset=0", cookie)
        val arr = json.optJSONArray("playlist") ?: JSONArray()
        val list = mutableListOf<NeteasePlaylist>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            list.add(
                NeteasePlaylist(
                    id = item.optLong("id"),
                    name = item.optString("name"),
                    coverUrl = item.optString("coverImgUrl"),
                    trackCount = item.optInt("trackCount"),
                    playCount = item.optLong("playCount"),
                    subscribed = item.optBoolean("subscribed"),
                    liked = item.optInt("specialType") == 5 || item.optString("name").contains("喜欢的音乐")
                )
            )
        }
        return list
    }

    fun fetchPlaylistCover(playlistId: Long, cookie: String?): String = runCatching {
        val json = getJson("https://music.163.com/api/v6/playlist/detail?id=$playlistId&n=1&s=0", cookie)
        json.optJSONObject("playlist")?.optString("coverImgUrl").orEmpty()
    }.getOrDefault("")

    fun fetchAlbumCover(albumId: Long, cookie: String?): String = runCatching {
        val json = getJson("https://music.163.com/api/album/$albumId", cookie)
        json.optJSONObject("album")?.optString("picUrl").orEmpty()
    }.getOrDefault("")

    fun fetchArtistCover(artistId: Long, cookie: String?): String = runCatching {
        val json = getJson("https://music.163.com/api/artist/top/song?id=$artistId", cookie)
        json.optJSONObject("artist")?.optString("picUrl").orEmpty()
            .ifBlank { json.optJSONObject("artist")?.optString("img1v1Url").orEmpty() }
    }.getOrDefault("")

    fun fetchPlaylistTracks(playlistId: Long, cookie: String): List<NeteaseTrack> {
        val json = getJson("https://music.163.com/api/v6/playlist/detail?id=$playlistId&n=100000&s=0", cookie)
        val playlist = json.optJSONObject("playlist") ?: return emptyList()
        fun parseTrack(item: JSONObject): NeteaseTrack {
            val artists = item.optJSONArray("ar") ?: item.optJSONArray("artists")
            val artistNames = mutableListOf<String>()
            if (artists != null) {
                for (j in 0 until artists.length()) {
                    artists.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let { artistNames.add(it) }
                }
            }
            val album = item.optJSONObject("al") ?: item.optJSONObject("album")
            return NeteaseTrack(
                id = item.optLong("id"),
                name = item.optString("name"),
                artists = artistNames.joinToString(" / "),
                album = album?.optString("name").orEmpty(),
                coverUrl = album?.optString("picUrl").orEmpty(),
                durationMs = item.optLong("dt").takeIf { it > 0 } ?: item.optLong("duration")
            )
        }
        val byId = mutableMapOf<Long, NeteaseTrack>()
        val tracks = playlist.optJSONArray("tracks") ?: JSONArray()
        for (i in 0 until tracks.length()) {
            val item = tracks.optJSONObject(i) ?: continue
            val track = parseTrack(item)
            if (track.id > 0) byId[track.id] = track
        }
        val trackIds = playlist.optJSONArray("trackIds") ?: JSONArray()
        val allIds = mutableListOf<Long>()
        for (i in 0 until trackIds.length()) {
            val id = trackIds.optJSONObject(i)?.optLong("id") ?: 0L
            if (id > 0) allIds.add(id)
        }
        if (allIds.isEmpty()) return byId.values.toList()
        val missing = allIds.distinct().filter { it !in byId }
        for (chunk in missing.chunked(200)) {
            runCatching {
                val detail = getJson(
                    "https://music.163.com/api/song/detail/?ids=[" + chunk.joinToString(",") + "]",
                    cookie
                )
                val songs = detail.optJSONArray("songs") ?: JSONArray()
                for (i in 0 until songs.length()) {
                    val item = songs.optJSONObject(i) ?: continue
                    val track = parseTrack(item)
                    if (track.id > 0) byId[track.id] = track
                }
            }
        }
        return allIds.mapNotNull { byId[it] }
    }

    fun fetchSongDetail(songId: Long, cookie: String?): NeteaseTrack? = runCatching {
        val json = getJson("https://music.163.com/api/song/detail/?id=$songId&ids=[$songId]", cookie)
        val item = json.optJSONArray("songs")?.optJSONObject(0) ?: return null
        val artists = item.optJSONArray("artists")
        val names = mutableListOf<String>()
        if (artists != null) {
            for (j in 0 until artists.length()) {
                artists.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let { names.add(it) }
            }
        }
        val album = item.optJSONObject("album")
        NeteaseTrack(
            id = item.optLong("id", songId),
            name = item.optString("name"),
            artists = names.joinToString(" / "),
            album = album?.optString("name").orEmpty(),
            coverUrl = album?.optString("picUrl").orEmpty(),
            durationMs = item.optLong("duration")
        )
    }.getOrNull()

    val qualityLevels = listOf(
        "sky" to "沉浸环绕声",
        "jymaster" to "超清母带",
        "jyeffect" to "高清臻音",
        "hires" to "Hi-Res",
        "lossless" to "无损 SQ",
        "exhigh" to "极高 HQ",
        "standard" to "标准"
    )

    fun fetchSongUrl(songId: Long, cookie: String?, level: String = "exhigh"): Pair<String, String>? {
        val fetchStartedAt = System.currentTimeMillis()
        AppLog.event(AppLog.PLAY, "url_fetch_start", "platform" to "netease",
            "songId" to songId, "requestedLevel" to level, "loggedIn" to !cookie.isNullOrBlank())
        var trialUrl: String? = null
        val start = qualityLevels.indexOfFirst { it.first == level }.takeIf { it >= 0 } ?: 5
        val candidates = qualityLevels.drop(start)
        val pool = Executors.newFixedThreadPool(candidates.size.coerceAtLeast(1))
        try {
            val completion = ExecutorCompletionService<Triple<Int, String, String>?>(pool)
            candidates.forEachIndexed { index, (candidate, _) ->
                completion.submit {
                    val payload = JSONObject()
                        .put("ids", "[$songId]")
                        .put("level", candidate)
                        .put("encodeType", if (candidate == "sky") "mp3" else "flac")
                    if (candidate == "sky") payload.put("immerseType", "c51")
                    val candidateStartedAt = System.currentTimeMillis()
                    val result = runCatching {
                        eapiPost("/api/song/enhance/player/url/v1", payload, cookie, androidClient = true)
                    }.getOrElse { error ->
                        val interrupted = error is java.io.InterruptedIOException ||
                            error is InterruptedException ||
                            (error.message?.contains("interrupted", true) == true)
                        if (!interrupted) {
                            AppLog.error(AppLog.PLAY, "url_candidate_failed", error,
                                "platform" to "netease", "songId" to songId, "level" to candidate,
                                "elapsedMs" to (System.currentTimeMillis() - candidateStartedAt))
                        }
                        return@submit Triple(index, "", "")
                    }
                    val json = runCatching { JSONObject(result.body.ifBlank { "{}" }) }.getOrNull()
                    val item = json?.optJSONArray("data")?.optJSONObject(0)
                    val url = item?.optString("url").orEmpty()
                        .takeUnless { it.isBlank() || it.equals("null", true) }.orEmpty()
                    val trial = item != null && !item.isNull("freeTrialInfo") &&
                        item.optJSONObject("freeTrialInfo") != null
                    AppLog.event(AppLog.PLAY, "url_candidate", "platform" to "netease",
                        "songId" to songId, "level" to candidate, "http" to result.code,
                        "code" to (json?.optInt("code") ?: -1),
                        "actualLevel" to item?.optString("level").orEmpty(),
                        "fee" to (item?.optInt("fee", -1) ?: -1),
                        "trial" to trial, "hasUrl" to url.isNotBlank(),
                        "elapsedMs" to (System.currentTimeMillis() - candidateStartedAt))
                    if (item == null || url.isBlank()) return@submit Triple(index, "", "")
                    if (trial) return@submit Triple(index, url, "trial")
                    Triple(index, url, item.optString("level").ifBlank { candidate })
                }
            }
            val finishedIndexes = mutableSetOf<Int>()
            var bestComplete: Triple<Int, String, String>? = null
            var bestActualIndex = Int.MAX_VALUE
            while (finishedIndexes.size < candidates.size) {
                val waitMs = if (bestComplete == null) 10000L
                    else (fetchStartedAt + 4000L - System.currentTimeMillis()).coerceAtLeast(0L)
                if (waitMs <= 0L) break
                val finished = runCatching {
                    completion.poll(waitMs, java.util.concurrent.TimeUnit.MILLISECONDS)?.get()
                }.getOrNull() ?: break
                finishedIndexes.add(finished.first)
                if (finished.third == "trial") {
                    if (trialUrl == null) trialUrl = finished.second
                } else if (finished.second.isNotBlank()) {
                    val actualIndex = qualityLevels.indexOfFirst { it.first == finished.third }
                        .takeIf { it >= 0 } ?: (start + finished.first)
                    if (actualIndex < bestActualIndex) {
                        bestActualIndex = actualIndex
                        bestComplete = finished
                    }
                }
                val best = bestComplete
                val higherCandidates = candidates.indices.filter { start + it < bestActualIndex }
                if (best != null && higherCandidates.all { it in finishedIndexes }) {
                    AppLog.event(AppLog.PLAY, "url_fetch_done", "platform" to "netease",
                        "songId" to songId, "requestedLevel" to level,
                        "chosenLevel" to best.third, "trial" to false,
                        "elapsedMs" to (System.currentTimeMillis() - fetchStartedAt))
                    return best.second to best.third
                }
            }
            val bestAfterWait = bestComplete
            if (bestAfterWait != null) {
                AppLog.event(AppLog.PLAY, "url_fetch_done", "platform" to "netease",
                    "songId" to songId, "requestedLevel" to level,
                    "chosenLevel" to bestAfterWait.third, "trial" to false,
                    "elapsedMs" to (System.currentTimeMillis() - fetchStartedAt))
                return bestAfterWait.second to bestAfterWait.third
            }
        } finally {
            pool.shutdownNow()
        }
        val plain = runCatching {
            getJson(
                "https://music.163.com/api/song/enhance/player/url?id=$songId&ids=[$songId]&br=320000",
                cookie
            )
        }.getOrNull() ?: return trialUrl?.let { it to "trial" }
        val item = plain.optJSONArray("data")?.optJSONObject(0) ?: return trialUrl?.let { it to "trial" }
        val url = item.optString("url")
            .takeUnless { it.isBlank() || it.equals("null", true) }.orEmpty()
        val plainTrial = !item.isNull("freeTrialInfo") && item.optJSONObject("freeTrialInfo") != null
        AppLog.event(AppLog.PLAY, "url_fallback_plain", "platform" to "netease",
            "songId" to songId, "code" to plain.optInt("code"), "trial" to plainTrial,
            "hasUrl" to url.isNotBlank(),
            "elapsedMs" to (System.currentTimeMillis() - fetchStartedAt))
        if (plainTrial) {
            val fallback = trialUrl ?: url.takeIf { it.isNotBlank() }
            return fallback?.let { it to "trial" }
        }
        if (url.isNotBlank()) return url to "standard"
        return trialUrl?.let { it to "trial" }
    }

    data class LyricSyllable(val text: String, val startMs: Long, val endMs: Long)

    data class LyricLine(
        val timeMs: Long,
        val text: String,
        val translation: String = "",
        val syllables: List<LyricSyllable> = emptyList(),
        val pronunciation: String = "",
        val durationMs: Long = 0,
        val duetRight: Boolean? = null
    )

    fun parseLrcLines(lrc: String): List<LyricLine> {
        val pattern = Regex("""\[(\d+):(\d+)(?:\.(\d+))?]""")
        val lines = mutableListOf<LyricLine>()
        lrc.lineSequence().forEach { raw ->
            val matches = pattern.findAll(raw).toList()
            if (matches.isEmpty()) return@forEach
            val text = raw.replace(pattern, "").trim()
            if (text.isEmpty()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: 0
                val sec = m.groupValues[2].toLongOrNull() ?: 0
                val frac = m.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0
                lines.add(LyricLine(min * 60000 + sec * 1000 + frac, text))
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    private fun parseYrcLines(yrc: String): List<LyricLine> {
        val linePattern = Regex("""^\[(\d+),(\d+)]""")
        val wordPattern = Regex("""\((\d+),(\d+),\d+\)""")
        val lines = mutableListOf<LyricLine>()
        yrc.lineSequence().forEach { raw ->
            val lineMatch = linePattern.find(raw) ?: return@forEach
            val start = lineMatch.groupValues[1].toLongOrNull() ?: return@forEach
            val duration = lineMatch.groupValues[2].toLongOrNull() ?: 0
            val body = raw.substring(lineMatch.range.last + 1)
            val matches = wordPattern.findAll(body).toList()
            if (matches.isEmpty()) return@forEach
            val syllables = mutableListOf<LyricSyllable>()
            matches.forEachIndexed { i, m ->
                val wordStart = m.groupValues[1].toLongOrNull() ?: start
                val wordDuration = m.groupValues[2].toLongOrNull() ?: 0
                val textEnd = if (i + 1 < matches.size) matches[i + 1].range.first else body.length
                val text = body.substring(m.range.last + 1, textEnd)
                if (text.isNotEmpty()) {
                    syllables.add(LyricSyllable(text, wordStart, wordStart + wordDuration.coerceAtLeast(1)))
                }
            }
            val text = syllables.joinToString("") { it.text }.trim()
            if (text.isEmpty() || syllables.isEmpty()) return@forEach
            lines.add(LyricLine(start, text, syllables = syllables, durationMs = duration))
            if (duration <= 0) return@forEach
        }
        return lines.sortedBy { it.timeMs }
    }

    private fun mergeTranslation(lines: List<LyricLine>, translated: String): List<LyricLine> {
        if (translated.isBlank() || lines.isEmpty()) return lines
        val translations = parseLrcLines(translated)
        if (translations.isEmpty()) return lines
        return lines.map { line ->
            val match = translations.minByOrNull { kotlin.math.abs(it.timeMs - line.timeMs) }
            if (match != null && kotlin.math.abs(match.timeMs - line.timeMs) <= 600 && match.text != line.text) {
                line.copy(translation = match.text)
            } else line
        }
    }


    private fun mergePronunciation(lines: List<LyricLine>, romaLrc: String): List<LyricLine> {
        if (romaLrc.isBlank() || lines.isEmpty()) return lines
        val roma = parseLrcLines(romaLrc).filter { it.text.isNotBlank() }
        if (roma.isEmpty()) return lines
        return lines.map { line ->
            if (line.pronunciation.isNotBlank()) line
            else {
                val match = roma.minByOrNull { kotlin.math.abs(it.timeMs - line.timeMs) }
                if (match != null && kotlin.math.abs(match.timeMs - line.timeMs) <= 800) {
                    line.copy(pronunciation = match.text)
                } else line
            }
        }
    }

    fun fetchLyrics(songId: Long, cookie: String?): List<LyricLine> {
        val json = runCatching {
            getJson("https://music.163.com/api/song/lyric?id=$songId&lv=-1&kv=-1&tv=-1&rv=-1", cookie)
        }.getOrNull()
        val lrc = json?.optJSONObject("lrc")?.optString("lyric").orEmpty()
        val plain = mergePronunciation(
            mergeTranslation(
                parseLrcLines(lrc),
                json?.optJSONObject("tlyric")?.optString("lyric").orEmpty()
            ),
            json?.optJSONObject("romalrc")?.optString("lyric").orEmpty()
        )
        val wordLines = runCatching {
            val payload = JSONObject()
                .put("id", songId)
                .put("cp", false)
                .put("tv", 0).put("lv", 0).put("rv", -1).put("kv", 0)
                .put("yv", 0).put("ytv", 0).put("yrv", -1)
            val result = eapiPost("/api/song/lyric/v1", payload, cookie)
            val root = JSONObject(result.body.ifBlank { "{}" })
            val yrc = root.optJSONObject("yrc")?.optString("lyric").orEmpty()
            val parsed = parseYrcLines(yrc)
            val translated = root.optJSONObject("ytlrc")?.optString("lyric").orEmpty()
                .ifBlank { root.optJSONObject("tlyric")?.optString("lyric").orEmpty() }
            val roma = root.optJSONObject("yromalrc")?.optString("lyric").orEmpty()
                .ifBlank { root.optJSONObject("romalrc")?.optString("lyric").orEmpty() }
                .ifBlank { json?.optJSONObject("romalrc")?.optString("lyric").orEmpty() }
            mergePronunciation(mergeTranslation(parsed, translated), roma)
        }.getOrDefault(emptyList())
        if (wordLines.size >= 3 && wordLines.count { it.syllables.size >= 2 } * 2 >= wordLines.size) {
            return wordLines.map { line ->
                if (line.translation.isNotBlank() && line.pronunciation.isNotBlank()) line
                else {
                    val match = plain.minByOrNull { kotlin.math.abs(it.timeMs - line.timeMs) }
                    if (match != null && kotlin.math.abs(match.timeMs - line.timeMs) <= 600) {
                        line.copy(
                            translation = match.translation,
                            pronunciation = line.pronunciation.ifBlank { match.pronunciation }
                        )
                    } else line
                }
            }
        }
        return plain
    }

    data class SearchAlbum(val id: Long, val name: String, val artist: String, val coverUrl: String, val source: String = "netease", val extraId: String = "", val publishTime: Long = 0L, val trackCount: Int = 0)
    data class SearchArtist(val id: Long, val name: String, val avatarUrl: String, val albumCount: Int, val musicCount: Int, val source: String = "netease", val extraId: String = "")

    private fun parseTrack(item: JSONObject): NeteaseTrack {
        val artists = item.optJSONArray("ar") ?: item.optJSONArray("artists")
        val names = mutableListOf<String>()
        if (artists != null) {
            for (j in 0 until artists.length()) {
                artists.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let { names.add(it) }
            }
        }
        val album = item.optJSONObject("al") ?: item.optJSONObject("album")
        return NeteaseTrack(
            id = item.optLong("id"),
            name = item.optString("name"),
            artists = names.joinToString(" / ").ifBlank { "未知歌手" },
            album = album?.optString("name").orEmpty(),
            coverUrl = album?.optString("picUrl").orEmpty(),
            durationMs = item.optLong("dt", item.optLong("duration"))
        )
    }

    private fun cloudSearch(keyword: String, type: Int, cookie: String?, limit: Int = 30): JSONObject {
        val encoded = URLEncoder.encode(keyword, "UTF-8")
        return runCatching {
            getJson("https://music.163.com/api/cloudsearch/pc?s=$encoded&type=$type&limit=$limit&offset=0", cookie)
        }.getOrElse {
            getJson("https://music.163.com/api/search/get/web?s=$encoded&type=$type&limit=$limit&offset=0", cookie)
        }
    }

    fun searchSongs(keyword: String, cookie: String?): List<NeteaseTrack> {
        val json = runCatching { cloudSearch(keyword, 1, cookie) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONObject("result")?.optJSONArray("songs") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseTrack) }
    }

    fun similarSongs(songId: Long, cookie: String?, limit: Int = 6): List<NeteaseTrack> {
        if (songId <= 0) return emptyList()
        val payload = JSONObject().put("songid", songId).put("offset", 0).put("limit", limit)
        val result = runCatching { eapiPost("/api/v1/discovery/simiSong", payload, cookie) }.getOrNull()
            ?: return emptyList()
        val json = runCatching { JSONObject(result.body.ifBlank { "{}" }) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONArray("songs") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseTrack) }
            .filter { it.id > 0 && it.name.isNotBlank() }
    }

    fun searchAlbums(keyword: String, cookie: String?): List<SearchAlbum> {
        val json = runCatching { cloudSearch(keyword, 10, cookie, 24) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONObject("result")?.optJSONArray("albums") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            SearchAlbum(
                id = item.optLong("id"),
                name = item.optString("name"),
                artist = item.optJSONObject("artist")?.optString("name").orEmpty(),
                coverUrl = item.optString("picUrl")
            )
        }
    }

    fun searchArtists(keyword: String, cookie: String?): List<SearchArtist> {
        val json = runCatching { cloudSearch(keyword, 100, cookie, 24) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONObject("result")?.optJSONArray("artists") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            SearchArtist(
                id = item.optLong("id"),
                name = item.optString("name"),
                avatarUrl = item.optString("picUrl"),
                albumCount = item.optInt("albumSize"),
                musicCount = item.optInt("musicSize")
            )
        }
    }

    fun fetchAlbumTracks(albumId: Long, cookie: String?): List<NeteaseTrack> {
        val json = runCatching {
            getJson("https://music.163.com/api/album/$albumId", cookie)
        }.getOrNull() ?: return emptyList()
        val album = json.optJSONObject("album") ?: return emptyList()
        val arr = album.optJSONArray("songs") ?: return emptyList()
        val albumCover = album.optString("picUrl")
        val albumName = album.optString("name")
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { item ->
                val track = parseTrack(item)
                track.copy(
                    album = track.album.ifBlank { albumName },
                    coverUrl = track.coverUrl.ifBlank { albumCover }
                )
            }
        }
    }

    fun searchPlaylists(keyword: String, cookie: String?): List<NeteasePlaylist> {
        val json = runCatching { cloudSearch(keyword, 1000, cookie, 24) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONObject("result")?.optJSONArray("playlists") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            NeteasePlaylist(
                id = item.optLong("id"),
                name = item.optString("name"),
                coverUrl = item.optString("coverImgUrl"),
                trackCount = item.optInt("trackCount"),
                playCount = item.optLong("playCount"),
                subscribed = item.optBoolean("subscribed")
            )
        }
    }

    fun fetchArtistTopSongs(artistId: Long, cookie: String?): List<NeteaseTrack> {
        val json = runCatching {
            getJson("https://music.163.com/api/artist/top/song?id=$artistId", cookie)
        }.getOrNull() ?: return emptyList()
        val arr = json.optJSONArray("songs") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::parseTrack) }
    }

    fun fetchAlbumInfo(albumId: Long, cookie: String?): SearchAlbum? = runCatching {
        val json = getJson("https://music.163.com/api/album/$albumId", cookie)
        val album = json.optJSONObject("album") ?: return@runCatching null
        val name = album.optString("name")
        if (name.isBlank()) return@runCatching null
        val artists = album.optJSONArray("artists")
        val artistName = album.optJSONObject("artist")?.optString("name").orEmpty().ifBlank {
            if (artists == null) "" else (0 until artists.length())
                .mapNotNull { artists.optJSONObject(it)?.optString("name")?.takeIf { n -> n.isNotBlank() } }
                .joinToString(" / ")
        }
        SearchAlbum(
            id = album.optLong("id", albumId),
            name = name,
            artist = artistName,
            coverUrl = album.optString("picUrl").ifBlank { album.optString("blurPicUrl") },
            source = "netease",
            publishTime = album.optLong("publishTime"),
            trackCount = album.optInt("size").takeIf { it > 0 }
                ?: (album.optJSONArray("songs")?.length() ?: 0)
        )
    }.getOrNull()

    fun fetchPlaylistInfo(playlistId: Long, cookie: String?): NeteasePlaylist? = runCatching {
        val json = getJson(
            "https://music.163.com/api/v6/playlist/detail?id=$playlistId&n=1&s=0", cookie
        )
        val playlist = json.optJSONObject("playlist") ?: return@runCatching null
        val name = playlist.optString("name")
        if (name.isBlank()) return@runCatching null
        NeteasePlaylist(
            id = playlist.optLong("id", playlistId),
            name = name,
            coverUrl = playlist.optString("coverImgUrl"),
            trackCount = playlist.optInt("trackCount"),
            playCount = playlist.optLong("playCount"),
            source = "netease"
        )
    }.getOrNull()

    private fun radioProgramTrack(program: JSONObject): NeteaseTrack? {
        val song = program.optJSONObject("mainSong") ?: return null
        val track = parseTrack(song)
        val cover = program.optString("coverUrl").ifBlank { program.optString("blurCoverUrl") }
        val name = program.optString("name")
        return track.copy(
            name = name.ifBlank { track.name },
            artists = track.artists.ifBlank {
                program.optJSONObject("dj")?.optString("nickname").orEmpty()
            }.ifBlank { "网易云电台" },
            album = program.optJSONObject("radio")?.optString("name").orEmpty()
                .ifBlank { track.album },
            coverUrl = cover.ifBlank { track.coverUrl },
            durationMs = track.durationMs.takeIf { it > 0 }
                ?: program.optLong("duration")
        ).takeIf { it.id > 0 && it.name.isNotBlank() }
    }

    fun fetchRadioInfo(radioId: Long, cookie: String?): NeteasePlaylist? = runCatching {
        val json = getJson("https://music.163.com/api/dj/detail?rid=$radioId", cookie)
        val radio = json.optJSONObject("djRadio") ?: json.optJSONObject("radio")
            ?: json.optJSONObject("data") ?: return@runCatching null
        val name = radio.optString("name")
        if (name.isBlank()) return@runCatching null
        NeteasePlaylist(
            id = radio.optLong("id", radioId),
            name = name,
            coverUrl = radio.optString("picUrl").ifBlank { radio.optString("interPicUrl") },
            trackCount = radio.optInt("programCount"),
            playCount = radio.optLong("playCount"),
            source = "netease"
        )
    }.getOrNull()

    fun fetchRadioTracks(radioId: Long, cookie: String?): List<NeteaseTrack> {
        val out = mutableListOf<NeteaseTrack>()
        var offset = 0
        while (offset < 1000) {
            val json = runCatching {
                getJson(
                    "https://music.163.com/api/dj/program/byradio?radioId=$radioId" +
                        "&limit=100&offset=$offset&asc=false",
                    cookie
                )
            }.getOrNull() ?: break
            val arr = json.optJSONArray("programs") ?: break
            if (arr.length() == 0) break
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { radioProgramTrack(it) }?.let { out.add(it) }
            }
            val total = json.optInt("count")
            offset += arr.length()
            if (arr.length() < 100 || (total > 0 && offset >= total)) break
        }
        return out.distinctBy { it.id }
    }

    fun fetchRadioProgram(programId: Long, cookie: String?): NeteaseTrack? = runCatching {
        val json = getJson("https://music.163.com/api/dj/program/detail?id=$programId", cookie)
        val program = json.optJSONObject("program") ?: json.optJSONObject("data")
            ?: return@runCatching null
        radioProgramTrack(program)
    }.getOrNull()

    data class ArtistDetail(
        val name: String = "",
        val avatarUrl: String = "",
        val briefDesc: String = "",
        val albumCount: Int = 0,
        val musicCount: Int = 0
    )

    fun fetchArtistDetail(artistId: Long, cookie: String?): ArtistDetail {
        val json = runCatching {
            getJson("https://music.163.com/api/v1/artist/$artistId", cookie)
        }.getOrNull() ?: return ArtistDetail()
        val artist = json.optJSONObject("artist") ?: return ArtistDetail()
        return ArtistDetail(
            name = artist.optString("name"),
            avatarUrl = artist.optString("picUrl").ifBlank { artist.optString("img1v1Url") },
            briefDesc = artist.optString("briefDesc"),
            albumCount = artist.optInt("albumSize"),
            musicCount = artist.optInt("musicSize")
        )
    }

    fun fetchArtistDesc(artistId: Long, cookie: String?): String {
        val json = runCatching {
            getJson("https://music.163.com/api/artist/desc?id=$artistId", cookie)
        }.getOrNull() ?: return ""
        val brief = json.optString("briefDesc").trim()
        if (brief.isNotBlank()) return brief
        val arr = json.optJSONArray("introduction") ?: return ""
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = item.optString("ti").trim()
            val text = item.optString("txt").trim()
            when {
                text.isBlank() -> null
                title.isBlank() -> text
                else -> title + "\n" + text
            }
        }.joinToString("\n\n")
    }

    fun fetchArtistAlbums(artistId: Long, cookie: String?): List<SearchAlbum> {
        val json = runCatching {
            getJson("https://music.163.com/api/artist/albums/$artistId?limit=60&offset=0", cookie)
        }.getOrNull() ?: return emptyList()
        val arr = json.optJSONArray("hotAlbums") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = item.optString("name")
            if (name.isBlank()) return@mapNotNull null
            SearchAlbum(
                id = item.optLong("id"),
                name = name,
                artist = item.optJSONObject("artist")?.optString("name").orEmpty(),
                coverUrl = item.optString("picUrl"),
                source = "netease",
                publishTime = item.optLong("publishTime"),
                trackCount = item.optInt("size")
            )
        }.sortedByDescending { it.publishTime }
    }

    fun fetchRecommendedPlaylists(cookie: String?, limit: Int = 30): List<NeteasePlaylist> {
        val json = runCatching {
            getJson("https://music.163.com/api/personalized/playlist?limit=$limit", cookie)
        }.getOrNull() ?: return emptyList()
        val arr = json.optJSONArray("result") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            NeteasePlaylist(
                id = item.optLong("id"),
                name = item.optString("name"),
                coverUrl = item.optString("picUrl"),
                trackCount = item.optInt("trackCount"),
                playCount = item.optLong("playCount")
            )
        }
    }

    fun fetchHotSearch(cookie: String?): List<String> {
        val json = runCatching {
            getJson("https://music.163.com/api/search/hot?type=1111", cookie)
        }.getOrNull() ?: return emptyList()
        val arr = json.optJSONObject("result")?.optJSONArray("hots") ?: return emptyList()
        return (0 until arr.length()).mapNotNull {
            arr.optJSONObject(it)?.optString("first")?.takeIf { word -> word.isNotBlank() }
        }
    }

    private fun parseHubPlaylist(item: JSONObject): NeteasePlaylist? {
        val id = item.optLong("id")
        val name = item.optString("name")
        if (id <= 0 || name.isBlank()) return null
        return NeteasePlaylist(
            id = id,
            name = name,
            coverUrl = item.optString("coverImgUrl").ifBlank { item.optString("picUrl") },
            trackCount = item.optInt("trackCount"),
            playCount = item.optLong("playCount", item.optLong("playcount")),
            subscribed = item.optBoolean("subscribed"),
            source = "netease"
        )
    }

    private fun parseHubPlaylists(arr: JSONArray?, limit: Int): List<NeteasePlaylist> {
        if (arr == null) return emptyList()
        return (0 until minOf(arr.length(), limit))
            .mapNotNull { arr.optJSONObject(it)?.let(::parseHubPlaylist) }
    }

    private fun parseHubTracks(arr: JSONArray?): List<NeteaseTrack> {
        if (arr == null) return emptyList()
        return (0 until arr.length())
            .mapNotNull { arr.optJSONObject(it)?.let(::parseTrack) }
            .filter { it.id > 0 && it.name.isNotBlank() }
    }

    fun homeSections(cookie: String?): List<Pair<String, List<NeteasePlaylist>>> {
        val sections = mutableListOf<Pair<String, List<NeteasePlaylist>>>()
        fun addSection(title: String, block: () -> List<NeteasePlaylist>) {
            runCatching(block).getOrNull()?.takeIf { it.isNotEmpty() }
                ?.let { sections.add(title to it) }
        }
        addSection("网易云 · 排行榜") {
            val json = getJson("https://music.163.com/api/toplist", cookie)
            parseHubPlaylists(json.optJSONArray("list"), 20).ifEmpty {
                val detail = getJson("https://music.163.com/api/toplist/detail", cookie)
                parseHubPlaylists(detail.optJSONArray("list"), 20)
            }
        }
        listOf("华语", "流行", "摇滚", "民谣", "电子", "轻音乐", "说唱", "ACG").forEach { cat ->
            addSection("网易云 · $cat") {
                val encoded = URLEncoder.encode(cat, "UTF-8")
                val json = getJson(
                    "https://music.163.com/api/playlist/list?cat=$encoded&order=hot&limit=12&offset=0",
                    cookie
                )
                parseHubPlaylists(json.optJSONArray("playlists"), 12)
            }
        }
        addSection("网易云 · 精品歌单") {
            val encoded = URLEncoder.encode("全部", "UTF-8")
            val json = getJson(
                "https://music.163.com/api/playlist/highquality/list?cat=$encoded&limit=20&before=0",
                cookie
            )
            parseHubPlaylists(json.optJSONArray("playlists"), 20)
        }
        if (!cookie.isNullOrBlank()) {
            addSection("网易云 · 每日推荐歌单") {
                val json = getJson("https://music.163.com/api/v1/discovery/recommend/resource", cookie)
                parseHubPlaylists(json.optJSONArray("recommend"), 30).ifEmpty {
                    val legacy = getJson("https://music.163.com/api/discovery/recommend/resource", cookie)
                    parseHubPlaylists(legacy.optJSONArray("recommend"), 30)
                }
            }
            runCatching {
                val dailyTracks = runCatching { hubTracks("hub:daily-songs", cookie) }
                    .getOrDefault(emptyList())
                val fmTracks = runCatching { hubTracks("hub:fm", cookie) }
                    .getOrDefault(emptyList())
                sections.add(
                    "网易云 · 每日推荐" to listOf(
                        NeteasePlaylist(
                            id = -1,
                            name = "每日推荐歌曲",
                            coverUrl = dailyTracks.firstOrNull()?.coverUrl.orEmpty(),
                            trackCount = dailyTracks.size,
                            playCount = 0,
                            source = "netease",
                            extraId = "hub:daily-songs"
                        ),
                        NeteasePlaylist(
                            id = -2,
                            name = "私人 FM",
                            coverUrl = fmTracks.firstOrNull()?.coverUrl.orEmpty(),
                            trackCount = fmTracks.size,
                            playCount = 0,
                            source = "netease",
                            extraId = "hub:fm"
                        )
                    )
                )
            }
        }
        addSection("网易云 · 推荐歌单") { fetchRecommendedPlaylists(cookie, 20) }
        return sections
    }

    fun hubTracks(extraId: String, cookie: String?): List<NeteaseTrack> = runCatching {
        when (extraId.trim()) {
            "hub:daily-songs" -> {
                var result = emptyList<NeteaseTrack>()
                val urls = listOf(
                    "https://music.163.com/api/v3/discovery/recommend/songs",
                    "https://music.163.com/api/v1/discovery/recommend/songs",
                    "https://music.163.com/api/discovery/recommend/songs"
                )
                for (url in urls) {
                    val json = runCatching { getJson(url, cookie) }.getOrNull() ?: continue
                    val arr = json.optJSONObject("data")?.optJSONArray("dailySongs")
                        ?: json.optJSONArray("recommend")
                        ?: json.optJSONObject("data")?.optJSONArray("recommend")
                        ?: json.optJSONArray("dailySongs")
                        ?: json.optJSONArray("songs")
                    result = parseHubTracks(arr)
                    if (result.isNotEmpty()) break
                }
                result
            }
            "hub:fm" -> {
                var result = emptyList<NeteaseTrack>()
                val urls = listOf(
                    "https://music.163.com/api/radio/get",
                    "https://music.163.com/api/v1/radio/get"
                )
                for (url in urls) {
                    val json = runCatching { getJson(url, cookie) }.getOrNull() ?: continue
                    val arr = json.optJSONArray("data")
                        ?: json.optJSONObject("data")?.optJSONArray("data")
                        ?: json.optJSONArray("songs")
                    result = parseHubTracks(arr)
                    if (result.isNotEmpty()) break
                }
                result
            }
            else -> emptyList()
        }
    }.getOrDefault(emptyList())
    fun searchMvs(keyword: String, cookie: String?): List<MusicMv> {
        val json = runCatching { cloudSearch(keyword, 1004, cookie, 30) }.getOrNull() ?: return emptyList()
        val arr = json.optJSONObject("result")?.optJSONArray("mvs") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = item.optLong("id")
            if (id <= 0) return@mapNotNull null
            val artists = item.optJSONArray("artists")
            val names = mutableListOf<String>()
            if (artists != null) for (j in 0 until artists.length()) {
                artists.optJSONObject(j)?.optString("name")?.takeIf { it.isNotBlank() }?.let { names.add(it) }
            }
            MusicMv(
                id = id.toString(), source = "netease",
                title = item.optString("name"),
                artist = names.joinToString(" / ").ifBlank { item.optString("artistName") },
                coverUrl = item.optString("cover").replace("http://", "https://"),
                durationMs = item.optLong("duration"),
                playCount = item.optLong("playCount")
            )
        }
    }

    fun songMvId(songId: Long, cookie: String?): Long {
        if (songId <= 0) return 0L
        val json = runCatching {
            getJson("https://music.163.com/api/song/detail/?id=$songId&ids=[$songId]", cookie)
        }.getOrNull() ?: return 0L
        return json.optJSONArray("songs")?.optJSONObject(0)?.optLong("mvid") ?: 0L
    }

    fun fetchMvUrl(mvId: Long, cookie: String?): String {
        if (mvId <= 0) return ""
        val json = runCatching {
            getJson("https://music.163.com/api/mv/detail?id=$mvId", cookie)
        }.getOrNull() ?: return ""
        val brs = json.optJSONObject("data")?.optJSONObject("brs") ?: return ""
        for (key in listOf("1080", "720", "480", "240")) {
            val url = brs.optString(key)
            if (url.isNotBlank()) return url.replace("http://", "https://")
        }
        val keys = brs.keys()
        while (keys.hasNext()) {
            val url = brs.optString(keys.next())
            if (url.isNotBlank()) return url.replace("http://", "https://")
        }
        return ""
    }

}
